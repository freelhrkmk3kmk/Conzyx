package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Chat hub navigation: the message list stays the root; the plan and a
 * pending approval open their own screens and come back to the chat.
 * The live process stays inline, with no separate run route.
 */
class ChatSubScreenTest {

    @Test
    fun `chat has no parent`() {
        assertNull(chatSubScreenParent(ChatSubScreen.CHAT))
    }

    @Test
    fun `plan and approvals go back to chat`() {
        assertEquals(ChatSubScreen.CHAT, chatSubScreenParent(ChatSubScreen.PLAN))
        assertEquals(ChatSubScreen.CHAT, chatSubScreenParent(ChatSubScreen.APPROVALS))
    }
}
