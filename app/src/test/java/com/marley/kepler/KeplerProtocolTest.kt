package com.marley.kepler

import com.marley.kepler.data.IncomingEvent
import com.marley.kepler.data.OutgoingMessage
import com.marley.kepler.data.keplerJson
import com.marley.kepler.data.parseIncomingEvent
import com.marley.kepler.data.parsePairingPayload
import org.junit.Assert.assertEquals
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
}
