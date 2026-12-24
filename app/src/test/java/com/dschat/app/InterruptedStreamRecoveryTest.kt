package com.dschat.app

import com.dschat.app.data.ChatMessage
import com.dschat.app.data.ReplyBlock
import com.dschat.app.data.Session
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InterruptedStreamRecoveryTest {
    private fun sessionOf(vararg messages: ChatMessage) = Session(
        id = "s", title = "t", createdAt = 1L, updatedAt = 1L, messages = messages.toList(),
    )

    @Test
    fun emptyStreamingPlaceholderBecomesRetryableError() {
        val empty = ChatMessage(
            id = "a", role = "assistant", createdAt = 1L, status = "streaming",
        )
        val healed = sessionOf(empty).recoveringInterruptedStream()
        val m = healed.messages.single()
        assertEquals("error", m.status)
        assertTrue(m.errorRetryable)
        assertTrue(m.errorText.orEmpty().isNotEmpty())
    }

    @Test
    fun partiallyWrittenStreamingReplyBecomesStopped() {
        val partial = ChatMessage(
            id = "a", role = "assistant", createdAt = 1L, status = "streaming",
            blocks = listOf(ReplyBlock.Text("already shown")),
        )
        val m = sessionOf(partial).recoveringInterruptedStream().messages.single()
        assertEquals("stopped", m.status)
        assertFalse(m.errorRetryable)
        assertNull(m.errorText)
    }

    @Test
    fun completedRepliesAndUserMessagesAreUntouched() {
        val user = ChatMessage(id = "u", role = "user", createdAt = 1L, content = "hi")
        val done = ChatMessage(
            id = "a", role = "assistant", createdAt = 2L, status = "done",
            blocks = listOf(ReplyBlock.Text("hello")),
        )
        val original = sessionOf(user, done)
        assertEquals(original, original.recoveringInterruptedStream())
    }
}
