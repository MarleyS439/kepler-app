package com.marley.kepler.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val http = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(8, TimeUnit.SECONDS)
        .build()

    private var socket: WebSocket? = null
    private var pairSocket: WebSocket? = null

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    private val _events = MutableSharedFlow<IncomingEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<IncomingEvent> = _events.asSharedFlow()

    fun connect(serverUrl: String, token: String) {
        disconnect()
        val url = serverUrl.trim()
        if (!url.startsWith("ws://") && !url.startsWith("wss://")) {
            _connectionState.value = ConnectionState.ERROR
            _errorMessage.value = "Use um endereço ws:// ou wss:// válido."
            return
        }
        _errorMessage.value = ""
        _connectionState.value = ConnectionState.CONNECTING

        val reqBuilder = Request.Builder().url(url)
        if (token.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer ${token.trim()}")
        }
        socket = http.newWebSocket(
            reqBuilder.build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    _connectionState.value = ConnectionState.CONNECTED
                    _errorMessage.value = ""
                    send(OutgoingMessage(type = "get_details"))
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    _events.tryEmit(parseIncomingEvent(text))
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(code, reason)
                    _connectionState.value = ConnectionState.DISCONNECTED
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    _connectionState.value = ConnectionState.DISCONNECTED
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    _connectionState.value = ConnectionState.ERROR
                    _errorMessage.value = t.message ?: "Falha de conexão com o Desktop"
                }
            },
        )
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
        if (!target.startsWith("ws://") && !target.startsWith("wss://")) {
            onRejected("Endereço de pareamento inválido.")
            return
        }
        val req = Request.Builder().url(target).build()
        var settled = false
        pairSocket = http.newWebSocket(
            req,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val payload = keplerJson.encodeToString(
                        OutgoingMessage.serializer(),
                        OutgoingMessage(
                            type = "pair_request",
                            device_id = deviceId,
                            device_name = deviceName,
                            pair_id = pairId,
                            pin = pin.trim().replace("-", ""),
                            code = code,
                        ),
                    )
                    webSocket.send(payload)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val obj = runCatching { keplerJson.decodeFromString<JsonObject>(text) }.getOrNull() ?: return
                    val kind = obj["type"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (kind == "pair_accepted" && !settled) {
                        settled = true
                        val token = obj["token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val host = obj["host_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        webSocket.close(1000, "Pareado")
                        onAccepted(token, host)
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
        socket?.close(1000, "Desconectado pelo usuário")
        socket = null
        pairSocket?.close(1000, "Desconectado")
        pairSocket = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }
}
