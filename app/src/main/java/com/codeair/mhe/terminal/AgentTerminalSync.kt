package com.codeair.mhe.terminal

/**
 * One agent terminal per project.
 *
 * Assignment rule, plain: a project id owns exactly one agent terminal
 * session, id `agent-<projectId>`, created on its first bash tool call
 * and reused for every later call in that project. Another project gets
 * its own session. Commands, output and running state are keyed by
 * project id, so two projects can run at once and never mix output.
 *
 * Navigation rule: a bash call in the project on screen jumps to that
 * project's terminal. A bash call in another project never yanks the
 * screen; it only marks that project running. On completion, focus
 * returns to chat only when the user is looking at that project's
 * terminal; otherwise the project is marked done for its badge.
 */
enum class AgentTerminalNav { SHOW_TERMINAL, BADGE_ONLY, RETURN_CHAT }

data class AgentTerminalState(
    val projectId: String,
    val sessionId: String = sessionIdFor(projectId),
    val command: String = "",
    val output: String = "",
    val running: Boolean = false,
    val doneUnread: Boolean = false,
) {
    companion object {
        fun sessionIdFor(projectId: String): String = "agent-$projectId"
    }
}

class AgentTerminalSync {
    private val states = mutableMapOf<String, AgentTerminalState>()

    fun stateFor(projectId: String): AgentTerminalState =
        states.getOrPut(projectId) { AgentTerminalState(projectId) }

    fun runningProjects(): Set<String> =
        states.values.filter { it.running }.map { it.projectId }.toSet()

    fun doneProjects(): Set<String> =
        states.values.filter { it.doneUnread }.map { it.projectId }.toSet()

    fun onCommandStarted(
        projectId: String,
        command: String,
        activeProjectId: String?,
    ): AgentTerminalNav {
        states[projectId] = stateFor(projectId).copy(
            command = command,
            output = "",
            running = true,
            doneUnread = false,
        )
        return if (projectId == activeProjectId) {
            AgentTerminalNav.SHOW_TERMINAL
        } else {
            AgentTerminalNav.BADGE_ONLY
        }
    }

    fun onOutput(projectId: String, output: String) {
        states[projectId] = stateFor(projectId).copy(output = output)
    }

    fun onCompleted(
        projectId: String,
        activeProjectId: String?,
        viewingTerminal: Boolean,
    ): AgentTerminalNav {
        val returnToChat = projectId == activeProjectId && viewingTerminal
        states[projectId] = stateFor(projectId).copy(
            running = false,
            doneUnread = !returnToChat,
        )
        return if (returnToChat) AgentTerminalNav.RETURN_CHAT else AgentTerminalNav.BADGE_ONLY
    }

    fun markSeen(projectId: String) {
        states[projectId]?.let { states[projectId] = it.copy(doneUnread = false) }
    }
}
