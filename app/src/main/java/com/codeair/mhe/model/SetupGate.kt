package com.codeair.mhe.model

/** Pure setup gate so boot behaviour is unit tested without Android. */
fun shouldSkipSetup(
    onboardingComplete: Boolean,
    hasSavedProvider: Boolean,
    antigravitySignedIn: Boolean,
    appTourCompleted: Boolean,
    backgroundSetupComplete: Boolean,
    hasProjects: Boolean,
): Boolean = onboardingComplete || hasSavedProvider || antigravitySignedIn ||
    appTourCompleted || backgroundSetupComplete || hasProjects

/** Internal setup steps: 1 is Connect your AI, 2 is provider details. */
fun resumeOnboardingStep(savedStep: Int, onboardingComplete: Boolean): Int =
    if (onboardingComplete) 1 else savedStep.coerceIn(1, 5)

/** App entry gate: no dashboard, chat, terminal or project before setup. */
fun canEnterApp(onboardingComplete: Boolean): Boolean = onboardingComplete

/** Project creation gate: blocked until setup is complete. */
fun canCreateProject(onboardingComplete: Boolean): Boolean = onboardingComplete
