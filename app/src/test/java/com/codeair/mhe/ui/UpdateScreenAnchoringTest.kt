package com.codeair.mhe.ui

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Issue 9 anchoring: the App update screen anchors every line to the
 * start edge, full width and left aligned, and its buttons share one
 * height with centred 1-2 word labels. Source audit, same style as
 * ButtonLabelAuditTest.
 */
class UpdateScreenAnchoringTest {

    @Test
    fun `update screen text anchors left and buttons share height`() {
        val source = File("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt").readText()
        val start = source.indexOf("ProjectSubScreen.UPDATE -> {")
        val end = source.indexOf("ProjectSubScreen.LIST -> {}", start)
        assertTrue("update screen not found", start >= 0 && end > start)
        val screen = source.substring(start, end)

        assertTrue(screen.contains("horizontalAlignment = Alignment.Start"))
        assertTrue(screen.contains("Download size:"))
        // Size line, notes and error are left anchored, never right stuck.
        assertFalse(screen.contains("TextAlign.End"))
        assertFalse(screen.contains("Alignment.End"))
        val leftAnchored = Regex("textAlign = TextAlign.Start").findAll(screen).count()
        assertTrue("expected left anchored lines, got $leftAnchored", leftAnchored >= 6)
        // Later, Cancel and the primary action: equal height, equal width.
        val equalButtons = Regex("Modifier.weight\\(1f\\).height\\(52.dp\\)").findAll(screen).count()
        assertTrue("expected 3 equal buttons, got $equalButtons", equalButtons >= 3)
        assertTrue(screen.contains("Text(\"Later\", textAlign = TextAlign.Center)"))
        assertFalse(screen.contains("Download and install"))
    }
}
