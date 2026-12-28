package com.codeair.mhe.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OnboardingLogoTest {

    private fun source(path: String): String {
        var dir: File? = File(System.getProperty("user.dir"))
        while (dir != null) {
            val candidate = File(dir, path)
            if (candidate.isFile) return candidate.readText()
            dir = dir.parentFile
        }
        error("Source file not found: $path")
    }

    @Test
    fun `every onboarding step shows the real Conzyx logo`() {
        val pocket = source("app/src/main/java/com/codeair/mhe/ui/PocketDevApp.kt")
        val tour = source("app/src/main/java/com/codeair/mhe/ui/ProductOnboardingScreen.kt")
        // Runtime setup steps 1 to 4, provider login step 5, Antigravity login.
        assertTrue(pocket.split("OnboardingLogo()").size - 1 >= 3)
        assertTrue(pocket.contains("R.drawable.conzyx_logo"))
        // Welcome, permissions and setup complete slides.
        assertTrue(tour.split("R.drawable.conzyx_logo").size - 1 >= 3)
    }

    @Test
    fun `no letter placeholder remains in onboarding`() {
        val pocket = source("app/src/main/java/com/codeair/mhe/ui/PocketDevApp.kt")
        val tour = source("app/src/main/java/com/codeair/mhe/ui/ProductOnboardingScreen.kt")
        assertFalse(pocket.contains("val mark = when"))
        assertFalse(pocket.contains("Text(mark"))
        assertFalse(pocket.contains("Text(\"C\""))
        assertFalse(tour.contains("Text(\"C\""))
    }

    @Test
    fun `onboarding has battery and tools and no github connect`() {
        val tour = source("app/src/main/java/com/codeair/mhe/ui/ProductOnboardingScreen.kt")
        val pocket = source("app/src/main/java/com/codeair/mhe/ui/PocketDevApp.kt")
        assertFalse(tour.contains("GitHub"))
        assertTrue(tour.contains("Battery"))
        assertTrue(tour.contains("Unrestricted"))
        assertFalse(tour.contains("Skip for now"))
        assertTrue(tour.contains("userScrollEnabled = false"))
        // Tools step stays in setup, optional tools listed.
        assertTrue(pocket.contains("Choose tools"))
        assertTrue(pocket.contains("Optional tools start off"))
        assertTrue(pocket.contains("Review setup"))
        assertTrue(pocket.contains("Total download"))
    }
}
