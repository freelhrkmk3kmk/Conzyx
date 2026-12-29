package com.codeair.mhe.model

/** One question per setup screen, in order. */
enum class SetupStep(val title: String) {
    AGENT("Choose agent"),
    PROVIDER("Connect AI"),
    TOOLS("Choose tools"),
    SUMMARY("Review setup"),
    LOGIN("Finish login"),
}

/**
 * One setup flow, asked once: agent, provider, tools, summary, login.
 * No step repeats an earlier question, installed or not.
 */
fun setupSteps(needsInstall: Boolean): List<SetupStep> = SetupStep.entries

/** Tools are multi select checkboxes, never a single choice radio. */
fun toggleOptionalTool(selected: Set<DevStack>, tool: DevStack): Set<DevStack> =
    if (tool == DevStack.WEB || tool == DevStack.BROWSER) selected
    else if (tool in selected) selected - tool else selected + tool

fun resumeSetupStep(saved: Int, needsInstall: Boolean): Int =
    saved.coerceIn(1, setupSteps(needsInstall).size)

/** Optional tools never start checked. Web is part of Core, not optional. */
fun defaultOptionalTools(): Set<DevStack> = emptySet()

fun agentDownloadMb(agent: AgentKind): Int = when (agent) {
    AgentKind.CLAUDE_CODE -> 72
    AgentKind.DEEPSEEK_HARNESS -> 27
    AgentKind.ANTIGRAVITY -> 40
    AgentKind.CODEX -> 150
    AgentKind.CUSTOM -> 0
}

fun toolDownloadMb(tool: DevStack): Int = when (tool) {
    DevStack.PYTHON -> 55
    DevStack.ANDROID -> 570
    DevStack.CPP -> 86
    DevStack.PHP -> 26
    DevStack.WEB, DevStack.BROWSER -> 0
}

fun setupDownloadMb(agent: AgentKind, tools: Set<DevStack>): Int =
    // 69 MB core plus 13 MB Blood Browser download for public page reading.
    82 + agentDownloadMb(agent) + tools.sumOf(::toolDownloadMb)

/** Every button label used in setup. Audit test keeps each at 1 or 2 words. */
val SETUP_BUTTON_LABELS = listOf(
    "Back", "Continue", "Install Conzyx", "Not supported", "Skip", "Google sign-in",
    "Copy URL", "Complete sign-in", "Models", "Checking", "Allow", "Open settings",
)
