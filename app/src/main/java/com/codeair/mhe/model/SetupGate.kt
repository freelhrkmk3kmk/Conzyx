package com.codeair.mhe.model

/** Pure setup gate so boot behaviour is unit tested without Android.
 *
 * Background (battery) setup is deliberately NOT proof of a finished
 * setup: it is the first screen, before agent, provider, tools and
 * login. Treating it as proof sent a user who had only done the
 * battery step straight to the dashboard with no provider saved, and
 * skipped step 5 after the runtime download finished.
 */
fun shouldSkipSetup(
    onboardingComplete: Boolean,
    hasSavedProvider: Boolean,
    antigravitySignedIn: Boolean,
    appTourCompleted: Boolean,
    hasProjects: Boolean,
): Boolean = onboardingComplete || hasSavedProvider || antigravitySignedIn ||
    appTourCompleted || hasProjects

/** Where a cold boot goes. A finished setup never re-enters onboarding. */
enum class BootRoute { DASHBOARD, REPAIR_RUNTIME, RESUME_SETUP }

/**
 * Runtime missing after an update (new rootfs or core-tools marker,
 * stripped exec bits) is a repair download with the saved agent and
 * tools, never the onboarding questions again. Only a setup that was
 * never finished resumes, at its saved step.
 */
fun bootRoute(onboardingComplete: Boolean, runtimeInstalled: Boolean): BootRoute = when {
    onboardingComplete && runtimeInstalled -> BootRoute.DASHBOARD
    onboardingComplete -> BootRoute.REPAIR_RUNTIME
    else -> BootRoute.RESUME_SETUP
}

/**
 * The account login screen gates only a setup that was never finished.
 * A finished setup goes straight to the dashboard even when the
 * account session expired or the user chose guest; signing in again
 * happens from Settings, or when the user explicitly asks for it.
 */
fun shouldGateWithAuth(
    onboardingComplete: Boolean,
    guestDismissed: Boolean,
    unauthenticated: Boolean,
    explicitRequest: Boolean,
): Boolean = explicitRequest ||
    (!onboardingComplete && !guestDismissed && unauthenticated)

/** Internal setup steps: 1 is Connect your AI, 2 is provider details. */
fun resumeOnboardingStep(savedStep: Int, onboardingComplete: Boolean): Int =
    if (onboardingComplete) 1 else savedStep.coerceIn(1, 5)

/** App entry gate: no dashboard, chat, terminal or project before setup. */
fun canEnterApp(onboardingComplete: Boolean): Boolean = onboardingComplete

/** Project creation gate: blocked until setup is complete. */
fun canCreateProject(onboardingComplete: Boolean): Boolean = onboardingComplete
