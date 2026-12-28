package com.marley.kepler.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.marley.kepler.data.BrainProviderInfo
import com.marley.kepler.data.BrowserStepState
import com.marley.kepler.data.ChatItem
import com.marley.kepler.data.ConnectionState
import com.marley.kepler.data.ConversationSummary
import com.marley.kepler.data.DesktopState
import com.marley.kepler.data.DeviceActionExecutor
import com.marley.kepler.data.IncomingEvent
import com.marley.kepler.data.KeplerSocketClient
import com.marley.kepler.data.OutgoingConversationAction
import com.marley.kepler.data.OutgoingMessage
import com.marley.kepler.data.PairingConfig
import com.marley.kepler.data.PairingQrData
import com.marley.kepler.data.PendingAsk
import com.marley.kepler.data.RemoteDeviceLog
import com.marley.kepler.data.SettingsStore
import com.marley.kepler.data.keplerJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

internal class ChatStreamGate {
    private var ignoreOrphanStream = false
    private var awaitingHistoryReplay = false

    fun onLeaveChat(wasBusy: Boolean, expectReplay: Boolean) {
        awaitingHistoryReplay = expectReplay
        ignoreOrphanStream = wasBusy
    }

    fun onCancelRequested() {
        ignoreOrphanStream = true
        awaitingHistoryReplay = false
    }

    fun onSendNewPrompt() {
        ignoreOrphanStream = false
        awaitingHistoryReplay = false
    }

    fun onClearReceived() {
        if (awaitingHistoryReplay) {
            awaitingHistoryReplay = false
            ignoreOrphanStream = false
        }
    }

    fun shouldDrop(ev: IncomingEvent): Boolean = when (ev) {
        is IncomingEvent.Busy -> {
            if (!ev.value) {
                ignoreOrphanStream = false
                false
            } else {
                ignoreOrphanStream
            }
        }
        is IncomingEvent.Status,
        is IncomingEvent.ReplyStart,
        is IncomingEvent.TextDelta,
        is IncomingEvent.Tool,
        is IncomingEvent.Ask,
        is IncomingEvent.BrowserStep,
        -> ignoreOrphanStream
        is IncomingEvent.Notice -> ignoreOrphanStream && ev.quiet
        else -> false
    }
}

class KeplerViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = SettingsStore(app)
    private val socket = KeplerSocketClient()
    private val deviceExecutor = DeviceActionExecutor(app)
    private val tts = KeplerTtsManager(app)

    val connectionState: StateFlow<ConnectionState> = socket.connectionState
    val connectionError: StateFlow<String> = socket.errorMessage
    val isSpeaking: StateFlow<Boolean> = tts.isSpeaking

    private val _pairing = MutableStateFlow(PairingConfig())
    val pairing: StateFlow<PairingConfig> = _pairing.asStateFlow()

    private val _pairingStatus = MutableStateFlow("")
    val pairingStatus: StateFlow<String> = _pairingStatus.asStateFlow()

    private val _desktop = MutableStateFlow(DesktopState())
    val desktop: StateFlow<DesktopState> = _desktop.asStateFlow()

    private val _chat = MutableStateFlow<List<ChatItem>>(emptyList())
    val chat: StateFlow<List<ChatItem>> = _chat.asStateFlow()

    private val _pendingAsk = MutableStateFlow<PendingAsk?>(null)
    val pendingAsk: StateFlow<PendingAsk?> = _pendingAsk.asStateFlow()

    private val _browserStep = MutableStateFlow<BrowserStepState?>(null)
    val browserStep: StateFlow<BrowserStepState?> = _browserStep.asStateFlow()

    private val _remoteLog = MutableStateFlow<List<RemoteDeviceLog>>(emptyList())
    val remoteLog: StateFlow<List<RemoteDeviceLog>> = _remoteLog.asStateFlow()

    private val _localModel = MutableStateFlow("")
    val localModel: StateFlow<String> = _localModel.asStateFlow()

    private val _localModels = MutableStateFlow<List<String>>(emptyList())
    val localModels: StateFlow<List<String>> = _localModels.asStateFlow()

    private val _brains = MutableStateFlow<List<BrainProviderInfo>>(emptyList())
    val brains: StateFlow<List<BrainProviderInfo>> = _brains.asStateFlow()

    private val _conversations = MutableStateFlow<List<ConversationSummary>>(emptyList())
    val conversations: StateFlow<List<ConversationSummary>> = _conversations.asStateFlow()

    private var lastSpokenId: String = ""
    private val streamGate = ChatStreamGate()

    init {
        viewModelScope.launch {
            settings.ensureDeviceId()
            settings.migrateLegacyTokenIfNeeded()
            val cfg = settings.configFlow.first()
            _pairing.value = cfg
            if (cfg.autoConnect && cfg.serverUrl.isNotBlank() && cfg.token.isNotBlank()) {
                socket.connect(cfg.serverUrl, cfg.token)
            }
        }
        viewModelScope.launch {
            settings.configFlow.collect { _pairing.value = it }
        }
        viewModelScope.launch {
            socket.events.collect(::handleEvent)
        }
    }

    private fun handleEvent(ev: IncomingEvent) {
        if (streamGate.shouldDrop(ev)) return
        when (ev) {
            is IncomingEvent.State -> {
                _desktop.value = _desktop.value.copy(
                    brainLabel = ev.brain.ifBlank { "Kepler" },
                    brainName = ev.brainName,
                    mode = ev.mode,
                    offline = ev.offline,
                )
            }
            is IncomingEvent.Busy -> {
                val updated = if (!ev.value) {
                    _chat.value.map {
                        if (it is ChatItem.AssistantMessage && it.streaming) it.copy(streaming = false) else it
                    }
                } else {
                    _chat.value
                }
                _chat.value = updated
                _desktop.value = _desktop.value.copy(
                    busy = ev.value,
                    statusLabel = if (ev.value) _desktop.value.statusLabel else "",
                )
                if (!ev.value && _pairing.value.ttsEnabled) {
                    val last = updated.lastOrNull() as? ChatItem.AssistantMessage
                    if (last != null && last.text.isNotBlank() && last.id != lastSpokenId) {
                        lastSpokenId = last.id
                        tts.speak(last.text)
                    }
                }
            }
            is IncomingEvent.Status -> {
                _desktop.value = _desktop.value.copy(statusLabel = ev.label)
            }
            is IncomingEvent.User -> {
                if (ev.text.isNotBlank()) {
                    _chat.value = _chat.value + ChatItem.UserMessage(UUID.randomUUID().toString(), ev.text)
                }
            }
            is IncomingEvent.ReplyStart -> {
                _chat.value = _chat.value + ChatItem.AssistantMessage(UUID.randomUUID().toString(), "", streaming = true)
            }
            is IncomingEvent.TextDelta -> {
                if (ev.delta.isEmpty()) return
                val list = _chat.value.toMutableList()
                val last = list.lastOrNull()
                if (last is ChatItem.AssistantMessage) {
                    list[list.lastIndex] = last.copy(text = last.text + ev.delta, streaming = true)
                } else {
                    list += ChatItem.AssistantMessage(UUID.randomUUID().toString(), ev.delta, streaming = true)
                }
                _chat.value = list
            }
            is IncomingEvent.Tool -> {
                _chat.value = _chat.value + ChatItem.ToolStep(UUID.randomUUID().toString(), ev.title, ev.detail, ev.ok)
            }
            is IncomingEvent.Notice -> {
                if (!ev.quiet && ev.text.isNotBlank()) {
                    _chat.value = _chat.value + ChatItem.NoticeCard(UUID.randomUUID().toString(), ev.text, ev.style)
                }
            }
            is IncomingEvent.Ask -> {
                _pendingAsk.value = PendingAsk(
                    id = ev.id,
                    label = ev.label,
                    detail = ev.detail,
                    level = ev.level,
                    nonce = ev.nonce,
                    diffPreview = ev.diffPreview,
                )
            }
            IncomingEvent.AskEnd -> {
                _pendingAsk.value = null
            }
            is IncomingEvent.BrowserStep -> {
                _browserStep.value = if (ev.action == "cancelled") {
                    null
                } else {
                    BrowserStepState(ev.runId, ev.step, ev.maxSteps, ev.url, ev.title, ev.action, ev.summary)
                }
            }
            is IncomingEvent.DeviceAction -> {
                val (ok, detail) = deviceExecutor.execute(ev.action, ev.value, ev.title)
                _remoteLog.value = (listOf(RemoteDeviceLog(UUID.randomUUID().toString(), "PC → Celular", detail)) + _remoteLog.value).take(30)
                socket.send(OutgoingMessage(type = "device_action_result", action = ev.action, ok = ok, detail = detail))
            }
            is IncomingEvent.RemoteDetails -> {
                _localModel.value = ev.localModel
                _localModels.value = ev.localModels
                _brains.value = ev.brains
                _conversations.value = ev.conversations
            }
            is IncomingEvent.ConversationsList -> {
                _conversations.value = ev.items
            }
            IncomingEvent.Clear -> {
                streamGate.onClearReceived()
                resetVisibleChatState()
            }
            IncomingEvent.Unknown -> Unit
        }
    }

    fun connect(serverUrl: String, token: String, autoConnect: Boolean) {
        viewModelScope.launch {
            _pairingStatus.value = ""
            settings.save(serverUrl, token, autoConnect)
            socket.connect(serverUrl, token)
        }
    }

    fun pairWithQr(qr: PairingQrData) {
        if (!qr.usesKdeStylePair) {
            connect(qr.wsUrl, qr.token, true)
            return
        }
        startPairingHandshake(
            wsUrl = qr.wsUrl,
            pairUrl = qr.pairUrl,
            pairId = qr.pairId,
            pin = qr.pin,
            code = qr.code,
        )
    }

    fun pairWithPin(wsUrlInput: String, pinInput: String) {
        val raw = wsUrlInput.trim()
        val cleanWs = when {
            raw.startsWith("ws://") || raw.startsWith("wss://") -> raw
            raw.contains(":") -> "ws://$raw/ws"
            raw.isNotBlank() -> "ws://$raw:8765/ws"
            else -> ""
        }
        val pairUrl = cleanWs.replace(Regex("/ws(\\?.*)?$"), "/pair")
        val cleanPin = pinInput.trim().replace("-", "")
        if (cleanWs.isBlank() || cleanPin.length != 6) {
            _pairingStatus.value = "Informe o IP/endereço do PC e o PIN de 6 dígitos."
            return
        }
        startPairingHandshake(
            wsUrl = cleanWs,
            pairUrl = pairUrl,
            pairId = "",
            pin = cleanPin,
            code = "",
        )
    }

    fun onAppResumed() {
        if (_pairing.value.autoConnect) {
            socket.reconnectIfNeeded()
        }
    }

    private fun startPairingHandshake(
        wsUrl: String,
        pairUrl: String,
        pairId: String,
        pin: String,
        code: String,
    ) {
        viewModelScope.launch {
            val deviceId = settings.ensureDeviceId()
            val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
            val fmtPin = if (pin.length == 6) "${pin.substring(0, 3)}-${pin.substring(3)}" else pin
            _pairingStatus.value = "Confirme no computador: abra a janela do Kepler Desktop e clique em Autorizar para o PIN $fmtPin."
            socket.pairWithDesktop(
                pairUrl = pairUrl,
                deviceId = deviceId,
                deviceName = deviceName,
                pairId = pairId,
                pin = pin,
                code = code,
                onAccepted = { newToken, hostName ->
                    viewModelScope.launch {
                        _pairingStatus.value = "Pareado com ${hostName.ifBlank { "Desktop" }}!"
                        settings.save(wsUrl, newToken, true, hostName)
                        socket.connect(wsUrl, newToken)
                    }
                },
                onRejected = { reason ->
                    _pairingStatus.value = reason
                },
            )
        }
    }

    fun disconnect() {
        _pairingStatus.value = ""
        socket.disconnect()
    }

    private fun resetVisibleChatState() {
        tts.stop()
        lastSpokenId = ""
        _chat.value = emptyList()
        _pendingAsk.value = null
        _browserStep.value = null
        _desktop.value = _desktop.value.copy(busy = false, statusLabel = "")
    }

    fun sendPrompt(rawText: String, appendLocalIfOffline: Boolean = true) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        tts.stop()
        streamGate.onSendNewPrompt()
        val sent = socket.send(OutgoingMessage(type = "message", text = text, quiet = false))
        _remoteLog.value = (listOf(RemoteDeviceLog(UUID.randomUUID().toString(), "Celular → PC", text)) + _remoteLog.value).take(30)
        if (!sent && appendLocalIfOffline) {
            _chat.value = _chat.value + ChatItem.NoticeCard(
                UUID.randomUUID().toString(),
                "Conecte ao Kepler Desktop na aba Parear para enviar comandos.",
                "warn",
            )
        }
    }

    fun refreshDetails() {
        socket.send(OutgoingMessage(type = "get_details"))
    }

    fun refreshConnection() {
        val cfg = _pairing.value
        if (cfg.serverUrl.isNotBlank() && cfg.token.isNotBlank()) {
            if (connectionState.value == ConnectionState.CONNECTED) {
                refreshDetails()
            } else {
                socket.connect(cfg.serverUrl, cfg.token)
            }
        }
    }

    fun deleteConversation(id: String) {
        val raw = keplerJson.encodeToString(
            OutgoingConversationAction.serializer(),
            OutgoingConversationAction(type = "delete_conversation", id = id),
        )
        socket.sendRaw(raw)
    }

    fun switchBrain(provider: String, model: String = "") {
        socket.send(OutgoingMessage(type = "switch_brain", provider = provider, model = model.ifBlank { null }))
    }

    fun listConversations(query: String = "") {
        socket.send(OutgoingMessage(type = "list_conversations", query = query))
    }

    fun openConversation(id: String) {
        val wasBusy = _desktop.value.busy
        resetVisibleChatState()
        streamGate.onLeaveChat(wasBusy = wasBusy, expectReplay = true)
        if (wasBusy) {
            socket.send(OutgoingMessage(type = "cancel"))
        }
        val raw = keplerJson.encodeToString(
            OutgoingConversationAction.serializer(),
            OutgoingConversationAction(type = "open_conversation", id = id),
        )
        socket.sendRaw(raw)
    }

    fun newConversation() {
        val wasBusy = _desktop.value.busy
        resetVisibleChatState()
        streamGate.onLeaveChat(wasBusy = wasBusy, expectReplay = false)
        if (wasBusy) {
            socket.send(OutgoingMessage(type = "cancel"))
        }
        socket.send(OutgoingMessage(type = "new_conversation"))
    }

    fun clearConversation() {
        val wasBusy = _desktop.value.busy
        resetVisibleChatState()
        streamGate.onLeaveChat(wasBusy = wasBusy, expectReplay = false)
        if (wasBusy) {
            socket.send(OutgoingMessage(type = "cancel"))
        }
        socket.send(OutgoingMessage(type = "clear_conversation"))
    }

    fun toggleTts() {
        viewModelScope.launch {
            val next = !_pairing.value.ttsEnabled
            if (!next) tts.stop()
            settings.setTtsEnabled(next)
        }
    }

    fun speakMessage(text: String) = tts.speak(text)

    fun stopSpeaking() = tts.stop()

    fun cancelDesktop() {
        streamGate.onCancelRequested()
        socket.send(OutgoingMessage(type = "cancel"))
    }

    fun pauseBrowser(reason: String = "paused") {
        socket.send(OutgoingMessage(type = "browser_pause", reason = reason))
    }

    fun resumeBrowser() {
        socket.send(OutgoingMessage(type = "browser_resume"))
    }

    fun takeoverBrowser() {
        socket.send(OutgoingMessage(type = "browser_takeover"))
    }

    fun answerConfirm(id: Int, allow: Boolean) {
        val current = _pendingAsk.value
        val blockedLevel2 = allow && current != null && current.id == id && current.level >= 2
        if (blockedLevel2) {
            return
        }
        val nonce = if (current != null && current.id == id) current.nonce.ifBlank { null } else null
        socket.send(OutgoingMessage(type = "answer", id = id, allow = allow, nonce = nonce))
        _pendingAsk.value = null
    }

    override fun onCleared() {
        tts.shutdown()
        super.onCleared()
    }
}
