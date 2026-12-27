package com.marley.kepler.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

val keplerJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Serializable
data class OutgoingMessage(
    val type: String,
    val text: String? = null,
    val quiet: Boolean? = null,
    val id: Int? = null,
    val allow: Boolean? = null,
    val nonce: String? = null,
    val reason: String? = null,
    val provider: String? = null,
    val model: String? = null,
    val retry: Boolean? = null,
    val action: String? = null,
    val ok: Boolean? = null,
    val detail: String? = null,
    val query: String? = null,
    val pair_id: String? = null,
    val pin: String? = null,
    val code: String? = null,
    val proof: String? = null,
    val device_id: String? = null,
    val device_name: String? = null,
)

@Serializable
data class OutgoingConversationAction(
    val type: String,
    val id: String,
)

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

sealed interface ChatItem {
    val id: String

    data class UserMessage(override val id: String, val text: String) : ChatItem
    data class AssistantMessage(override val id: String, val text: String, val streaming: Boolean = false) : ChatItem
    data class ToolStep(override val id: String, val name: String, val detail: String, val ok: Boolean) : ChatItem
    data class NoticeCard(override val id: String, val text: String, val style: String) : ChatItem
}

data class PendingAsk(
    val id: Int,
    val label: String,
    val detail: String,
    val level: Int = 1,
    val nonce: String = "",
    val diffPreview: String = "",
)

data class BrowserStepState(
    val runId: String = "",
    val step: Int = 0,
    val maxSteps: Int = 10,
    val url: String = "",
    val title: String = "",
    val action: String = "",
    val summary: String = "",
)

data class DesktopState(
    val assistantName: String = "Kepler",
    val brainLabel: String = "Desconectado",
    val brainName: String = "local",
    val mode: String = "texto",
    val offline: Boolean = false,
    val busy: Boolean = false,
    val statusLabel: String = "",
)

data class BrainProviderInfo(
    val name: String,
    val label: String,
    val company: String,
    val model: String,
    val models: List<String>,
    val configured: Boolean,
    val paused: Boolean,
)

data class ConversationSummary(
    val id: String,
    val title: String,
    val updated: String,
    val questions: Int,
    val current: Boolean,
)

data class RemoteDeviceLog(
    val id: String,
    val direction: String,
    val summary: String,
)

data class PairingQrData(
    val wsUrl: String,
    val pairUrl: String = "",
    val token: String = "",
    val pairId: String = "",
    val salt: String = "",
    val pin: String = "",
    val code: String = "",
    val hostName: String = "",
) {
    val usesKdeStylePair: Boolean get() = pairUrl.isNotBlank() && pin.isNotBlank()
}

object PairingCrypto {
    fun derivePairingKey(pin: String, salt: String, pairId: String): ByteArray {
        val cleanPin = pin.trim().replace("-", "")
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = javax.crypto.spec.PBEKeySpec(
            cleanPin.toCharArray(),
            "$salt:$pairId".toByteArray(Charsets.UTF_8),
            10_000,
            256,
        )
        return factory.generateSecret(spec).encoded
    }

    fun computeProof(key: ByteArray, pairId: String, nonce: String, deviceId: String): String {
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")
        mac.init(javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"))
        val digest = mac.doFinal("pair:$pairId:$nonce:$deviceId".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun decryptToken(key: ByteArray, nonce: String, encB64: String, expectedMacHex: String): String? {
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")
        mac.init(javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"))
        val actualMac = mac.doFinal("mac:$encB64".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        if (!java.security.MessageDigest.isEqual(
                actualMac.toByteArray(Charsets.UTF_8),
                expectedMacHex.lowercase().toByteArray(Charsets.UTF_8),
            )
        ) {
            return null
        }
        val cipher = runCatching {
            android.util.Base64.decode(encB64, android.util.Base64.URL_SAFE)
        }.getOrNull() ?: return null
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val stream = ByteArray(cipher.size)
        var offset = 0
        var counter = 0
        while (offset < cipher.size) {
            md.reset()
            md.update(key)
            md.update(":enc:$nonce:$counter".toByteArray(Charsets.UTF_8))
            val block = md.digest()
            val take = minOf(block.size, cipher.size - offset)
            System.arraycopy(block, 0, stream, offset, take)
            offset += take
            counter++
        }
        val plain = ByteArray(cipher.size) { i -> (cipher[i].toInt() xor stream[i].toInt()).toByte() }
        return plain.toString(Charsets.UTF_8)
    }
}

sealed interface IncomingEvent {
    data class State(val brain: String, val brainName: String, val mode: String, val offline: Boolean) : IncomingEvent
    data class Busy(val value: Boolean) : IncomingEvent
    data class Status(val activity: String, val label: String) : IncomingEvent
    data class User(val text: String) : IncomingEvent
    data class ReplyStart(val note: String) : IncomingEvent
    data class TextDelta(val delta: String) : IncomingEvent
    data class Tool(val title: String, val detail: String, val ok: Boolean) : IncomingEvent
    data class Notice(val text: String, val style: String, val quiet: Boolean) : IncomingEvent
    data class Ask(
        val id: Int,
        val label: String,
        val detail: String,
        val level: Int = 1,
        val nonce: String = "",
        val diffPreview: String = "",
    ) : IncomingEvent
    data object AskEnd : IncomingEvent
    data class BrowserStep(
        val runId: String,
        val step: Int,
        val maxSteps: Int,
        val url: String,
        val title: String,
        val action: String,
        val summary: String,
    ) : IncomingEvent
    data class DeviceAction(val action: String, val value: String, val title: String) : IncomingEvent
    data class RemoteDetails(
        val activeBrain: String,
        val localModel: String,
        val localModels: List<String>,
        val brains: List<BrainProviderInfo>,
        val conversations: List<ConversationSummary>,
    ) : IncomingEvent
    data class ConversationsList(val items: List<ConversationSummary>) : IncomingEvent
    data object Clear : IncomingEvent
    data object Unknown : IncomingEvent
}

private fun parseConversationList(raw: kotlinx.serialization.json.JsonElement?): List<ConversationSummary> {
    val arr = runCatching { raw?.jsonArray }.getOrNull() ?: return emptyList()
    return arr.mapNotNull { el ->
        val o = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
        val id = o["id"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (id.isBlank()) return@mapNotNull null
        ConversationSummary(
            id = id,
            title = o["title"]?.jsonPrimitive?.contentOrNull ?: "Conversa",
            updated = o["updated"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            questions = o["questions"]?.jsonPrimitive?.intOrNull ?: 0,
            current = o["current"]?.jsonPrimitive?.booleanOrNull ?: false,
        )
    }
}

const val MAX_INCOMING_CHARS = 512_000

private fun isPrivateOrTailscaleHost(hostRaw: String): Boolean {
    val host = hostRaw.trim().trimStart('[').trimEnd(']').lowercase()
    if (host.isEmpty()) return false
    if (host == "localhost" || host == "::1" || host.endsWith(".local") || host.endsWith(".ts.net")) {
        return true
    }
    if (host.startsWith("fd7a:115c:a1e0:")) {
        return true
    }
    val ipv4Parts = host.split(".")
    if (ipv4Parts.size == 4 && ipv4Parts.all { it.toIntOrNull() in 0..255 }) {
        val a = ipv4Parts[0].toInt()
        val b = ipv4Parts[1].toInt()
        return when {
            a == 127 -> true
            a == 10 -> true
            a == 172 && b in 16..31 -> true
            a == 192 && b == 168 -> true
            a == 100 && b in 64..127 -> true
            else -> false
        }
    }
    return false
}

fun isAllowedWsUrl(rawUrl: String): Boolean {
    val clean = rawUrl.trim()
    val uri = runCatching { java.net.URI(clean) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase().orEmpty()
    if (scheme != "ws" && scheme != "wss") return false
    if (uri.rawUserInfo != null) return false
    val host = uri.host?.trim().orEmpty()
    if (host.isEmpty()) return false
    if (uri.port != -1 && uri.port !in 1..65535) return false
    return if (scheme == "wss") true else isPrivateOrTailscaleHost(host)
}

fun sameWsOrigin(urlA: String, urlB: String): Boolean {
    val a = runCatching { java.net.URI(urlA.trim()) }.getOrNull() ?: return false
    val b = runCatching { java.net.URI(urlB.trim()) }.getOrNull() ?: return false
    val portA = if (a.port != -1) a.port else if (a.scheme.equals("wss", true)) 443 else 80
    val portB = if (b.port != -1) b.port else if (b.scheme.equals("wss", true)) 443 else 80
    return a.scheme.equals(b.scheme, ignoreCase = true) &&
        a.host.equals(b.host, ignoreCase = true) &&
        portA == portB
}

fun isSafeExternalUrl(rawUrl: String): Boolean {
    val clean = rawUrl.trim()
    if (clean.isEmpty() || clean.any { it.isISOControl() || it.isWhitespace() }) return false
    val uri = runCatching { java.net.URI(clean) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase().orEmpty()
    if (scheme != "https" && scheme != "http") return false
    if (uri.rawUserInfo != null) return false
    return !uri.host.isNullOrBlank()
}

fun parseIncomingEvent(raw: String): IncomingEvent {
    if (raw.length > MAX_INCOMING_CHARS) return IncomingEvent.Unknown
    val obj = runCatching { keplerJson.decodeFromString<JsonObject>(raw) }.getOrNull() ?: return IncomingEvent.Unknown
    val kind = obj["type"]?.jsonPrimitive?.contentOrNull.orEmpty()
    return when (kind) {
        "state" -> IncomingEvent.State(
            brain = obj["brain"]?.jsonPrimitive?.contentOrNull ?: obj["model"]?.jsonPrimitive?.contentOrNull ?: "",
            brainName = obj["brain_name"]?.jsonPrimitive?.contentOrNull ?: "local",
            mode = obj["mode"]?.jsonPrimitive?.contentOrNull ?: "texto",
            offline = obj["offline"]?.jsonPrimitive?.booleanOrNull ?: false,
        )
        "busy" -> IncomingEvent.Busy(obj["value"]?.jsonPrimitive?.booleanOrNull ?: false)
        "status" -> IncomingEvent.Status(
            activity = obj["activity"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            label = obj["label"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
        "user" -> IncomingEvent.User(obj["text"]?.jsonPrimitive?.contentOrNull.orEmpty())
        "reply" -> IncomingEvent.ReplyStart(obj["note"]?.jsonPrimitive?.contentOrNull.orEmpty())
        "text" -> IncomingEvent.TextDelta(obj["delta"]?.jsonPrimitive?.contentOrNull.orEmpty())
        "tool" -> IncomingEvent.Tool(
            title = obj["title"]?.jsonPrimitive?.contentOrNull ?: obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            detail = obj["detail"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            ok = obj["ok"]?.jsonPrimitive?.booleanOrNull ?: true,
        )
        "notice" -> IncomingEvent.Notice(
            text = obj["text"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            style = obj["style"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            quiet = obj["quiet"]?.jsonPrimitive?.booleanOrNull ?: false,
        )
        "ask" -> IncomingEvent.Ask(
            id = obj["id"]?.jsonPrimitive?.intOrNull ?: 0,
            label = obj["label"]?.jsonPrimitive?.contentOrNull ?: "Autorização",
            detail = obj["detail"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            level = obj["level"]?.jsonPrimitive?.intOrNull ?: 1,
            nonce = obj["nonce"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            diffPreview = obj["diff_preview"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
        "ask_end" -> IncomingEvent.AskEnd
        "browser_step" -> IncomingEvent.BrowserStep(
            runId = obj["run_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            step = obj["step"]?.jsonPrimitive?.intOrNull ?: 0,
            maxSteps = obj["max_steps"]?.jsonPrimitive?.intOrNull ?: 10,
            url = obj["url"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            title = obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            action = obj["action"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            summary = obj["summary"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
        "device_action" -> IncomingEvent.DeviceAction(
            action = obj["action"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            value = obj["value"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            title = obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
        "remote_details" -> {
            val localModels = runCatching { obj["local_models"]?.jsonArray }
                .getOrNull()
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                .orEmpty()
            val brains = runCatching { obj["brains"]?.jsonArray }
                .getOrNull()
                ?.mapNotNull { el ->
                    val b = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                    val bName = b["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (bName.isBlank()) return@mapNotNull null
                    val bModels = runCatching { b["models"]?.jsonArray }
                        .getOrNull()
                        ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                        .orEmpty()
                    BrainProviderInfo(
                        name = bName,
                        label = b["label"]?.jsonPrimitive?.contentOrNull ?: bName,
                        company = b["company"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        model = b["model"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        models = bModels,
                        configured = b["configured"]?.jsonPrimitive?.booleanOrNull ?: false,
                        paused = b["paused"]?.jsonPrimitive?.booleanOrNull ?: false,
                    )
                }.orEmpty()
            IncomingEvent.RemoteDetails(
                activeBrain = obj["brain"]?.jsonPrimitive?.contentOrNull ?: "local",
                localModel = obj["local_model"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                localModels = localModels,
                brains = brains,
                conversations = parseConversationList(obj["conversations"]),
            )
        }
        "conversations_list" -> IncomingEvent.ConversationsList(parseConversationList(obj["items"]))
        "clear" -> IncomingEvent.Clear
        else -> IncomingEvent.Unknown
    }
}

fun parsePairingQr(raw: String): PairingQrData? {
    val clean = raw.trim()
    if (clean.isEmpty()) return null
    if (clean.startsWith("kepler://pair", ignoreCase = true)) {
        val uri = runCatching { java.net.URI(clean) }.getOrNull() ?: return null
        val params = uri.rawQuery.orEmpty().split("&").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null
            else {
                val k = java.net.URLDecoder.decode(part.substring(0, idx), "UTF-8")
                val v = java.net.URLDecoder.decode(part.substring(idx + 1), "UTF-8")
                k to v
            }
        }.toMap()
        val wsUrl = params["url"]?.trim().orEmpty()
        if (!isAllowedWsUrl(wsUrl)) return null
        val pairUrl = params["pair_url"]?.trim().orEmpty()
        if (pairUrl.isNotBlank() && (!isAllowedWsUrl(pairUrl) || !sameWsOrigin(wsUrl, pairUrl))) return null
        return PairingQrData(
            wsUrl = wsUrl,
            pairUrl = pairUrl,
            token = params["token"]?.trim().orEmpty(),
            pairId = params["pair_id"]?.trim().orEmpty(),
            salt = params["salt"]?.trim().orEmpty(),
            pin = params["pin"]?.trim().orEmpty(),
            code = params["code"]?.trim().orEmpty(),
            hostName = params["host"]?.trim().orEmpty(),
        )
    }
    if (clean.startsWith("{")) {
        val obj = runCatching { keplerJson.decodeFromString<JsonObject>(clean) }.getOrNull() ?: return null
        val wsUrl = obj["url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (!isAllowedWsUrl(wsUrl)) return null
        val pairUrl = obj["pair_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (pairUrl.isNotBlank() && (!isAllowedWsUrl(pairUrl) || !sameWsOrigin(wsUrl, pairUrl))) return null
        return PairingQrData(
            wsUrl = wsUrl,
            pairUrl = pairUrl,
            token = obj["token"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            pairId = obj["pair_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            pin = obj["pin"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            code = obj["code"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            hostName = obj["host"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
        )
    }
    if (clean.startsWith("ws://") || clean.startsWith("wss://")) {
        return if (isAllowedWsUrl(clean)) PairingQrData(wsUrl = clean) else null
    }
    return null
}

fun parsePairingPayload(raw: String): Pair<String, String>? {
    val parsed = parsePairingQr(raw) ?: return null
    return parsed.wsUrl to parsed.token
}
