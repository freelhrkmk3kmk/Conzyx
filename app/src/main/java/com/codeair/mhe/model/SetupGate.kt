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
