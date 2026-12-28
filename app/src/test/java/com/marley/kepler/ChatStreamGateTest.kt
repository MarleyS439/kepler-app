package com.marley.kepler.ui

import com.marley.kepler.data.IncomingEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatStreamGateTest {
    @Test
    fun dropsOrphanStreamingEventsAfterNewConversationWhileBusy() {
        val gate = ChatStreamGate()
        gate.onLeaveChat(wasBusy = true, expectReplay = false)

        // Even after PC echoes Clear, stray deltas from cancelled turn must be dropped
        gate.onClearReceived()
        assertTrue(gate.shouldDrop(IncomingEvent.TextDelta("resto da resposta antiga")))
        assertTrue(gate.shouldDrop(IncomingEvent.ReplyStart("")))
        assertTrue(gate.shouldDrop(IncomingEvent.Tool("browser", "ok", true)))
        assertTrue(gate.shouldDrop(IncomingEvent.Status("thinking", "Pensando")))
        assertTrue(gate.shouldDrop(IncomingEvent.Busy(true)))

        // Non-quiet errors stay visible
        assertFalse(gate.shouldDrop(IncomingEvent.Notice("erro", "error", quiet = false)))
        // Once the cancelled turn reports Busy(false), streaming is unlocked again
        assertFalse(gate.shouldDrop(IncomingEvent.Busy(false)))
        assertFalse(gate.shouldDrop(IncomingEvent.TextDelta("nova resposta")))
    }

    @Test
    fun allowsHistoryReplayAfterClearWhenOpeningConversation() {
        val gate = ChatStreamGate()
        gate.onLeaveChat(wasBusy = true, expectReplay = true)

        // Before Clear, leftover deltas from previous chat are dropped
        assertTrue(gate.shouldDrop(IncomingEvent.TextDelta("delta antigo")))
        // Clear marks the start of the opened conversation's history replay
        gate.onClearReceived()
        assertFalse(gate.shouldDrop(IncomingEvent.ReplyStart("")))
        assertFalse(gate.shouldDrop(IncomingEvent.TextDelta("mensagem salva")))
    }

    @Test
    fun sendPromptImmediatelyUnlocksStreamAndIdleNewChatDropsNothing() {
        val gate = ChatStreamGate()
        gate.onLeaveChat(wasBusy = false, expectReplay = false)
        assertFalse(gate.shouldDrop(IncomingEvent.TextDelta("ok")))

        gate.onLeaveChat(wasBusy = true, expectReplay = false)
        assertTrue(gate.shouldDrop(IncomingEvent.TextDelta("lixo")))
        gate.onSendNewPrompt()
        assertFalse(gate.shouldDrop(IncomingEvent.TextDelta("resposta nova")))
    }
}
