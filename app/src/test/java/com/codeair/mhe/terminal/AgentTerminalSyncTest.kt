package com.codeair.mhe.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentTerminalSyncTest {

    @Test
    fun `two projects get separate sessions and never mix output`() {
        val sync = AgentTerminalSync()
        sync.onCommandStarted("project-a", "echo a", activeProjectId = "project-a")
        sync.onCommandStarted("project-b", "echo b", activeProjectId = "project-a")
        sync.onOutput("project-a", "output-a")
        sync.onOutput("project-b", "output-b")

        assertEquals("agent-project-a", sync.stateFor("project-a").sessionId)
        assertEquals("agent-project-b", sync.stateFor("project-b").sessionId)
        assertEquals("echo a", sync.stateFor("project-a").command)
        assertEquals("output-a", sync.stateFor("project-a").output)
        assertEquals("echo b", sync.stateFor("project-b").command)
        assertEquals("output-b", sync.stateFor("project-b").output)
        assertEquals(setOf("project-a", "project-b"), sync.runningProjects())
    }

    @Test
    fun `same project reuses one session`() {
        val sync = AgentTerminalSync()
        sync.onCommandStarted("project-a", "echo 1", activeProjectId = "project-a")
        val first = sync.stateFor("project-a").sessionId
        sync.onCompleted("project-a", "project-a", viewingTerminal = true)
        sync.onCommandStarted("project-a", "echo 2", activeProjectId = "project-a")
        assertEquals(first, sync.stateFor("project-a").sessionId)
        assertEquals("echo 2", sync.stateFor("project-a").command)
    }

    @Test
    fun `bash in active project jumps to terminal and completion returns to chat`() {
        val sync = AgentTerminalSync()
        val nav = sync.onCommandStarted("project-a", "ls", activeProjectId = "project-a")
        assertEquals(AgentTerminalNav.SHOW_TERMINAL, nav)
        val done = sync.onCompleted("project-a", "project-a", viewingTerminal = true)
        assertEquals(AgentTerminalNav.RETURN_CHAT, done)
        assertFalse(sync.stateFor("project-a").running)
        assertFalse(sync.stateFor("project-a").doneUnread)
    }

    @Test
    fun `bash in another project badges only and never yanks screen`() {
        val sync = AgentTerminalSync()
        val nav = sync.onCommandStarted("project-b", "ls", activeProjectId = "project-a")
        assertEquals(AgentTerminalNav.BADGE_ONLY, nav)
        val done = sync.onCompleted("project-b", "project-a", viewingTerminal = false)
        assertEquals(AgentTerminalNav.BADGE_ONLY, done)
        assertTrue(sync.stateFor("project-b").doneUnread)
        assertEquals(setOf("project-b"), sync.doneProjects())
        sync.markSeen("project-b")
        assertTrue(sync.doneProjects().isEmpty())
    }
}
