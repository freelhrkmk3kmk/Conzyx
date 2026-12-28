package com.codeair.mhe.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupGateTest {
    @Test fun savedProviderSkipsSetup() {
        assertTrue(shouldSkipSetup(false, true, false, false, false, false))
    }

    @Test fun completeFlagSkipsSetup() {
        assertTrue(shouldSkipSetup(true, false, false, false, false, false))
    }

    @Test fun nothingSavedShowsSetup() {
        assertFalse(shouldSkipSetup(false, false, false, false, false, false))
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
        org.junit.Assert.assertEquals(3, setupSteps(needsInstall = false).size)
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
