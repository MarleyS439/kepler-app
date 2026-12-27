package com.marley.kepler.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

class KeplerSocketClient {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val http = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .connectTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(true)
        .build()

    @Volatile
    private var socket: WebSocket? = null
    @Volatile
    private var pairSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var lastUrl: String = ""
    private var lastToken: String = ""
    private var manualDisconnect: Boolean = true
    private var reconnectAttempt: Int = 0

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    private val _events = MutableSharedFlow<IncomingEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<IncomingEvent> = _events.asSharedFlow()

    fun connect(serverUrl: String, token: String) {
        val url = serverUrl.trim()
        if (!isAllowedWsUrl(url)) {
            _connectionState.value = ConnectionState.ERROR
            _errorMessage.value = "Use wss:// para hosts externos ou ws:// apenas na rede local / Tailscale."
            return
        }
        reconnectJob?.cancel()
        reconnectAttempt = 0
        lastUrl = url
        lastToken = token.trim()
        manualDisconnect = false
        openSocket(url, lastToken)
    }

    fun reconnectIfNeeded() {
        if (manualDisconnect || lastUrl.isBlank() || lastToken.isBlank()) return
        val st = _connectionState.value
        if (st == ConnectionState.DISCONNECTED || st == ConnectionState.ERROR) {
            reconnectJob?.cancel()
            openSocket(lastUrl, lastToken)
        }
    }

    private fun openSocket(url: String, token: String) {
        val old = socket
        socket = null
        old?.close(1000, "Reconectando")

        _errorMessage.value = ""
        _connectionState.value = ConnectionState.CONNECTING

        val reqBuilder = Request.Builder().url(url)
        if (token.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer $token")
        }
        lateinit var created: WebSocket
        created = http.newWebSocket(
            reqBuilder.build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    if (webSocket !== socket) return
                    reconnectAttempt = 0
                    _connectionState.value = ConnectionState.CONNECTED
                    _errorMessage.value = ""
                    send(OutgoingMessage(type = "get_details"))
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (webSocket !== socket) return
                    if (text.length > MAX_INCOMING_CHARS) return
                    _events.tryEmit(parseIncomingEvent(text))
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    if (webSocket !== socket) return
                    webSocket.close(code, reason)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (webSocket !== socket) return
                    socket = null
                    _connectionState.value = ConnectionState.DISCONNECTED
                    if (!manualDisconnect && code != 1000) {
                        scheduleReconnect()
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (webSocket !== socket) return
                    socket = null
                    _connectionState.value = ConnectionState.ERROR
                    _errorMessage.value = t.message ?: "Falha de conexão com o Desktop"
                    if (!manualDisconnect && response?.code != 401) {
                        scheduleReconnect()
                    }
                }
            },
        )
        socket = created
    }

    private fun scheduleReconnect() {
        if (manualDisconnect || lastUrl.isBlank() || lastToken.isBlank()) return
        reconnectJob?.cancel()
        val delayMs = minOf(15_000L, 1_500L shl minOf(reconnectAttempt, 4))
        reconnectAttempt++
        reconnectJob = scope.launch {
            delay(delayMs)
            if (!manualDisconnect && _connectionState.value != ConnectionState.CONNECTED) {
                openSocket(lastUrl, lastToken)
            }
        }
    }

    fun pairWithDesktop(
        pairUrl: String,
        deviceId: String,
        deviceName: String,
        pairId: String,
        pin: String,
        code: String,
        onAccepted: (token: String, hostName: String) -> Unit,
        onRejected: (reason: String) -> Unit,
    ) {
        pairSocket?.close(1000, "Novo pareamento")
        val target = pairUrl.trim()
        if (!isAllowedWsUrl(target)) {
            onRejected("Endereço de pareamento bloqueado: use wss:// fora da LAN/Tailscale.")
            return
        }
        val usesTls = target.startsWith("wss://", ignoreCase = true)
        val req = Request.Builder().url(target).build()
        var settled = false
        var derivedKey: ByteArray? = null
        var sessionNonce = ""
        var sentRequest = false

        fun sendProofRequest(ws: WebSocket, srvPairId: String, salt: String, nonce: String) {
            if (sentRequest) return
            val effectivePairId = pairId.ifBlank { srvPairId }
            val hasChallenge = salt.isNotBlank() && nonce.isNotBlank()
            if (!hasChallenge && !usesTls) {
                settled = true
                ws.close(1000, "Sem desafio criptográfico")
                onRejected("Servidor não enviou desafio criptográfico (salt/nonce) em conexão ws://.")
                return
            }
            sentRequest = true
            val proof = if (hasChallenge) {
                val key = PairingCrypto.derivePairingKey(pin, salt, effectivePairId)
                derivedKey = key
                sessionNonce = nonce
                PairingCrypto.computeProof(key, effectivePairId, nonce, deviceId)
            } else {
                null
            }
            val payload = keplerJson.encodeToString(
                OutgoingMessage.serializer(),
                OutgoingMessage(
                    type = "pair_request",
                    device_id = deviceId,
                    device_name = deviceName,
                    pair_id = effectivePairId,
                    pin = if (proof == null && usesTls) pin.trim().replace("-", "") else null,
                    code = code.ifBlank { null },
                    proof = proof,
                ),
            )
            ws.send(payload)
        }

        pairSocket = http.newWebSocket(
            req,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    // Aguarda pair_info do servidor com sal e nonce para derivar prova criptográfica do PIN
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val obj = runCatching { keplerJson.decodeFromString<JsonObject>(text) }.getOrNull() ?: return
                    val kind = obj["type"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (kind == "pair_info" && !sentRequest) {
                        val srvPairId = obj["pair_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val salt = obj["salt"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val nonce = obj["nonce"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        sendProofRequest(webSocket, srvPairId, salt, nonce)
                    } else if (kind == "pair_accepted" && !settled) {
                        settled = true
                        val encTok = obj["encrypted_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val mac = obj["token_mac"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val nonce = obj["nonce"]?.jsonPrimitive?.contentOrNull ?: sessionNonce
                        val plainTok = obj["token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val finalToken = if (encTok.isNotBlank() && mac.isNotBlank() && derivedKey != null) {
                            PairingCrypto.decryptToken(derivedKey!!, nonce, encTok, mac).orEmpty()
                        } else if (usesTls) {
                            plainTok
                        } else {
                            ""
                        }
                        val host = obj["host_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        webSocket.close(1000, "Pareado")
                        if (finalToken.isNotBlank()) {
                            onAccepted(finalToken, host)
                        } else {
                            onRejected("Falha na verificação criptográfica do token.")
                        }
                    } else if (kind == "pair_rejected" && !settled) {
                        settled = true
                        val reason = obj["reason"]?.jsonPrimitive?.contentOrNull ?: "Pareamento negado."
                        webSocket.close(1000, "Rejeitado")
                        onRejected(reason)
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (!settled) {
                        settled = true
                        onRejected(t.message ?: "Não foi possível conectar ao PC para parear.")
                    }
                }
            },
        )
    }

    fun send(msg: OutgoingMessage): Boolean {
        val raw = keplerJson.encodeToString(OutgoingMessage.serializer(), msg)
        return socket?.send(raw) ?: false
    }

    fun sendRaw(rawJson: String): Boolean {
        return socket?.send(rawJson) ?: false
    }

    fun disconnect() {
        manualDisconnect = true
        reconnectJob?.cancel()
        reconnectJob = null
        val old = socket
        socket = null
        old?.close(1000, "Desconectado pelo usuário")
        pairSocket?.close(1000, "Desconectado")
        pairSocket = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }
}
