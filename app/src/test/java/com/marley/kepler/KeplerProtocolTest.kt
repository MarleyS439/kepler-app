package com.marley.kepler

import com.marley.kepler.data.IncomingEvent
import com.marley.kepler.data.MAX_INCOMING_CHARS
import com.marley.kepler.data.OutgoingMessage
import com.marley.kepler.data.isAllowedWsUrl
import com.marley.kepler.data.isSafeExternalUrl
import com.marley.kepler.data.keplerJson
import com.marley.kepler.data.parseIncomingEvent
import com.marley.kepler.data.parsePairingPayload
import com.marley.kepler.data.parsePairingQr
import com.marley.kepler.data.sameWsOrigin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeplerProtocolTest {
    @Test
    fun parsesPairingUriAndJson() {
        val fromUri = parsePairingPayload("kepler://pair?url=ws%3A%2F%2F192.168.1.50%3A8765%2Fws&token=abc_123")
        assertEquals("ws://192.168.1.50:8765/ws" to "abc_123", fromUri)

        val fromJson = parsePairingPayload("""{"url":"wss://pc.ts.net:8765/ws","token":"tok99"}""")
        assertEquals("wss://pc.ts.net:8765/ws" to "tok99", fromJson)

        assertNull(parsePairingPayload("https://invalid.example.com"))
    }
    @Test
    fun parsesStateAndDeviceActionEvents() {
        val state = parseIncomingEvent("""{"type":"state","brain":"gemini-3.5-flash-lite · Gemini","brain_name":"gemini","mode":"texto","offline":false}""")
        assertTrue(state is IncomingEvent.State)
        state as IncomingEvent.State
        assertEquals("gemini", state.brainName)

        val dev = parseIncomingEvent("""{"type":"device_action","action":"open_url","value":"https://kde.org","title":"KDE"}""")
        assertTrue(dev is IncomingEvent.DeviceAction)
        dev as IncomingEvent.DeviceAction
        assertEquals("open_url", dev.action)
        assertEquals("https://kde.org", dev.value)
    }

    @Test
    fun encodesOutgoingMessage() {
        val raw = keplerJson.encodeToString(OutgoingMessage.serializer(), OutgoingMessage(type = "message", text = "oi", quiet = false))
        assertTrue(raw.contains("\"type\":\"message\""))
        assertTrue(raw.contains("\"text\":\"oi\""))
    }

    @Test
    fun enforcesWsSecurityRules() {
        assertTrue(isAllowedWsUrl("ws://192.168.1.113:8765/ws"))
        assertTrue(isAllowedWsUrl("ws://100.127.243.73:8765/ws"))
        assertTrue(isAllowedWsUrl("ws://10.0.0.5:8765/ws"))
        assertTrue(isAllowedWsUrl("ws://127.0.0.1:8765/ws"))
        assertTrue(isAllowedWsUrl("wss://kepler.example.com/ws"))

        assertFalse(isAllowedWsUrl("ws://example.com:8765/ws"))
        assertFalse(isAllowedWsUrl("ws://8.8.8.8:8765/ws"))
        assertFalse(isAllowedWsUrl("wss://user:pass@kepler.example.com/ws"))
        assertFalse(isAllowedWsUrl("http://192.168.1.113:8765/ws"))

        assertTrue(sameWsOrigin("ws://192.168.1.113:8765/ws", "ws://192.168.1.113:8765/pair"))
        assertFalse(sameWsOrigin("ws://192.168.1.113:8765/ws", "ws://192.168.1.200:8765/pair"))

        // QR with mismatched pair_url or public ws:// must be rejected
        assertNull(parsePairingQr("kepler://pair?url=ws%3A%2F%2F192.168.1.10%3A8765%2Fws&pair_url=ws%3A%2F%2F192.168.1.99%3A8765%2Fpair"))
        assertNull(parsePairingQr("kepler://pair?url=ws%3A%2F%2Fevil.example.com%3A8765%2Fws&token=abc"))
    }

    @Test
    fun validatesExternalUrlsAndFrameSizeLimit() {
        assertTrue(isSafeExternalUrl("https://kde.org"))
        assertTrue(isSafeExternalUrl("http://192.168.1.1/status"))
        assertFalse(isSafeExternalUrl("javascript:alert(1)"))
        assertFalse(isSafeExternalUrl("file:///etc/passwd"))
        assertFalse(isSafeExternalUrl("https://user:pass@example.com"))
        assertFalse(isSafeExternalUrl("https://example.com/\nfoo"))

        val huge = "{\"type\":\"text\",\"delta\":\"" + "a".repeat(MAX_INCOMING_CHARS + 10) + "\"}"
        assertTrue(parseIncomingEvent(huge) is IncomingEvent.Unknown)
    }
}
