package com.codeair.mhe.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupGateTest {
    @Test fun savedProviderSkipsSetup() {
        assertTrue(shouldSkipSetup(false, true, false, false, false))
    }

    @Test fun completeFlagSkipsSetup() {
        assertTrue(shouldSkipSetup(true, false, false, false, false))
    }

    @Test fun nothingSavedShowsSetup() {
        assertFalse(shouldSkipSetup(false, false, false, false, false))
    }

    @Test fun batteryStepAloneIsNotProofOfFinishedSetup() {
        // Battery is the first screen. Only that done, nothing else
        // saved, setup must resume, never jump to the dashboard.
        assertFalse(shouldSkipSetup(false, false, false, false, false))
        assertEquals(BootRoute.RESUME_SETUP, bootRoute(false, runtimeInstalled = false))
    }

    @Test fun finishedSetupReopensOnDashboard() {
        assertEquals(BootRoute.DASHBOARD, bootRoute(true, runtimeInstalled = true))
    }

    @Test fun updateBreakingRuntimeCheckRepairsNeverReonboards() {
        // New rootfs or core tools marker after an update makes the
        // runtime check fail on a finished setup: repair download
        // with saved choices, onboarding questions never again.
        assertEquals(BootRoute.REPAIR_RUNTIME, bootRoute(true, runtimeInstalled = false))
    }

    @Test fun savedProviderWithoutFlagGoesToDashboard() {
        val complete = shouldSkipSetup(false, true, false, false, false)
        assertTrue(complete)
        assertEquals(BootRoute.DASHBOARD, bootRoute(complete, runtimeInstalled = true))
        assertEquals(BootRoute.REPAIR_RUNTIME, bootRoute(complete, runtimeInstalled = false))
    }

    @Test fun loginFailureAfterSetupNeverGatesAgain() {
        assertFalse(shouldGateWithAuth(true, guestDismissed = false, unauthenticated = true, explicitRequest = false))
        assertFalse(shouldGateWithAuth(true, guestDismissed = true, unauthenticated = true, explicitRequest = false))
        // Explicit sign in from Settings still opens it.
        assertTrue(shouldGateWithAuth(true, guestDismissed = false, unauthenticated = true, explicitRequest = true))
        // Unfinished setup still sees login once, guest choice sticks.
        assertTrue(shouldGateWithAuth(false, guestDismissed = false, unauthenticated = true, explicitRequest = false))
        assertFalse(shouldGateWithAuth(false, guestDismissed = true, unauthenticated = true, explicitRequest = false))
    }

    @Test fun unfinishedSetupResumesFinishedNeverResumes() {
        assertEquals(BootRoute.RESUME_SETUP, bootRoute(false, runtimeInstalled = true))
        assertEquals(3, resumeOnboardingStep(3, false))
        assertEquals(1, resumeOnboardingStep(3, true))
    }

    @Test fun stepResumes() {
        assertEquals(1, resumeOnboardingStep(0, false))
        assertEquals(1, resumeOnboardingStep(1, false))
        assertEquals(2, resumeOnboardingStep(2, false))
        assertEquals(5, resumeOnboardingStep(9, false))
    }

    @Test fun noEntryOrProjectBeforeSetupComplete() {
        assertFalse(canEnterApp(false))
        assertFalse(canCreateProject(false))
        assertTrue(canEnterApp(true))
        assertTrue(canCreateProject(true))
    }

    @Test fun swipeAndSkipCannotBypassOnboarding() {
        fun source(path: String): String {
            val candidates = listOf(java.io.File(path), java.io.File("app/$path"))
            return candidates.firstOrNull { it.isFile }?.readText().orEmpty()
        }
        val tour = source("src/main/java/com/codeair/mhe/ui/ProductOnboardingScreen.kt")
        val pocket = source("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt")
        assertTrue(tour.contains("userScrollEnabled = false"))
        assertFalse(tour.contains("Skip for now"))
        assertFalse(pocket.contains("skipAiSetup"))
        assertFalse(pocket.contains("Text(\"Skip\""))
    }

    @Test fun incompleteSetupResumesSameStep() {
        assertEquals(3, resumeOnboardingStep(3, false))
        assertEquals(4, resumeOnboardingStep(4, false))
        assertEquals(5, resumeOnboardingStep(5, false))
    }

    @Test fun allNineProvidersListed() {
        assertEquals(9, allProviderChoices().size)
        assertEquals(ProviderKind.entries.toSet(), allProviderChoices().toSet())
        assertEquals(
            setOf(
                "Custom API", "Anthropic API", "OpenRouter", "Claude subscription",
                "DeepSeek", "Kimi", "OpenCode Zen", "NVIDIA NIM", "OpenAI API",
            ),
            allProviderChoices().map { it.title }.toSet(),
        )
    }

    @Test fun oneListHasAllAgentsAndProviders() {
        assertEquals(5, allAgentChoices().size)
        assertEquals(14, connectListNames().size)
        assertTrue(connectListNames().containsAll(allAgentChoices().map { it.title }))
        assertTrue(connectListNames().containsAll(allProviderChoices().map { it.title }))
    }

    @Test fun noSeparateAnotherAgentButton() {
        val candidates = listOf(
            java.io.File("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt"),
            java.io.File("app/src/main/java/com/codeair/mhe/ui/PocketDevApp.kt"),
        )
        val source = candidates.firstOrNull { it.isFile }?.readText().orEmpty()
        assertTrue(source.isNotEmpty())
        assertFalse(source.contains("Use another coding agent"))
    }

    @Test fun incompatibleProviderSwitchesAgent() {
        assertEquals(AgentKind.CODEX, agentForProvider(ProviderKind.OPENAI, AgentKind.CUSTOM))
        assertEquals(AgentKind.DEEPSEEK_HARNESS, agentForProvider(ProviderKind.OPENCODE_ZEN, AgentKind.CUSTOM))
        assertEquals(AgentKind.CLAUDE_CODE, agentForProvider(ProviderKind.CLAUDE, AgentKind.CUSTOM))
        assertEquals(AgentKind.CUSTOM, agentForProvider(ProviderKind.CUSTOM, AgentKind.CUSTOM))
    }
}

class SetupFlowTest {
    @org.junit.Test fun oneQuestionPerStepInOrder() {
        org.junit.Assert.assertEquals(
            listOf(SetupStep.AGENT, SetupStep.PROVIDER, SetupStep.TOOLS, SetupStep.SUMMARY, SetupStep.LOGIN),
            setupSteps(needsInstall = true),
        )
        org.junit.Assert.assertEquals(setupSteps(needsInstall = true), setupSteps(needsInstall = false))
    }
    @org.junit.Test fun optionalToolsDefaultUnchecked() {
        org.junit.Assert.assertTrue(defaultOptionalTools().isEmpty())
    }
    @org.junit.Test fun downloadTotalIsExact() {
        org.junit.Assert.assertEquals(154, setupDownloadMb(AgentKind.CLAUDE_CODE, emptySet()))
        org.junit.Assert.assertEquals(82, setupDownloadMb(AgentKind.CUSTOM, emptySet()))
        org.junit.Assert.assertEquals(846, setupDownloadMb(AgentKind.DEEPSEEK_HARNESS, setOf(DevStack.ANDROID, DevStack.PYTHON, DevStack.PHP, DevStack.CPP)))
    }
    @org.junit.Test fun setupButtonsAreShort() {
        org.junit.Assert.assertTrue(SETUP_BUTTON_LABELS.all { it.split(" ").size <= 2 })
    }
}

class SetupNoRepeatTest {
    @org.junit.Test fun everyQuestionAskedOnce() {
        val steps = setupSteps(needsInstall = true)
        org.junit.Assert.assertEquals(steps.size, steps.toSet().size)
        org.junit.Assert.assertEquals(1, steps.count { it == SetupStep.AGENT })
        org.junit.Assert.assertEquals(1, steps.count { it == SetupStep.PROVIDER })
        org.junit.Assert.assertEquals(1, steps.count { it == SetupStep.LOGIN })
    }
    @org.junit.Test fun toolsMultiSelectCheckbox() {
        var selected = defaultOptionalTools()
        selected = toggleOptionalTool(selected, DevStack.PYTHON)
        selected = toggleOptionalTool(selected, DevStack.ANDROID)
        selected = toggleOptionalTool(selected, DevStack.CPP)
        selected = toggleOptionalTool(selected, DevStack.PHP)
        org.junit.Assert.assertEquals(4, selected.size)
        val before = setupDownloadMb(AgentKind.CUSTOM, selected)
        selected = toggleOptionalTool(selected, DevStack.ANDROID)
        org.junit.Assert.assertEquals(3, selected.size)
        org.junit.Assert.assertTrue(setupDownloadMb(AgentKind.CUSTOM, selected) < before)
    }
    @org.junit.Test fun everyAgentTapSelectsOnSetupScreen() {
        // Regression: setup renders onboardingAgentKind first, so a tap
        // that only moved agentKind left Claude Code visibly selected
        // and no other row ever lit up.
        assertEquals(5, allAgentChoices().size)
        for (tapped in allAgentChoices()) {
            val selection = selectAgentState(tapped)
            assertEquals(tapped, selection.agentKind)
            assertEquals(tapped, selection.onboardingAgentKind)
        }
        // The wiring must use the transition and persist it, including
        // the already active agent path that used to return early.
        val candidates = listOf(
            java.io.File("src/main/java/com/codeair/mhe/ui/MainViewModel.kt"),
            java.io.File("app/src/main/java/com/codeair/mhe/ui/MainViewModel.kt"),
        )
        val source = candidates.firstOrNull { it.isFile }?.readText().orEmpty()
        assertTrue(source.isNotEmpty())
        val selectAgent = source.substringAfter("fun selectAgent(kind: AgentKind)")
            .substringBefore("fun runAgent(kind: AgentKind)")
        assertTrue(selectAgent.contains("selectAgentState(kind)"))
        assertTrue(selectAgent.contains("preferences.onboardingAgentKind = selection.onboardingAgentKind"))
        assertTrue(selectAgent.contains("onboardingAgentKind = selection.onboardingAgentKind"))
    }
    @org.junit.Test fun onboardingLoginNeverRecreatesAgentOrProvider() {
        val candidates = listOf(
            java.io.File("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt"),
            java.io.File("app/src/main/java/com/codeair/mhe/ui/PocketDevApp.kt"),
        )
        val source = candidates.firstOrNull { it.isFile }?.readText().orEmpty()
        org.junit.Assert.assertTrue(source.isNotEmpty())
        org.junit.Assert.assertFalse(source.contains("AgentChoiceStep"))
        org.junit.Assert.assertTrue(source.contains("STEP 5 OF 5"))
        org.junit.Assert.assertTrue(source.contains("RoundedCornerShape(6.dp)"))
    }
}
