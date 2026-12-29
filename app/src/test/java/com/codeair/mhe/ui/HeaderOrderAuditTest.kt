package com.codeair.mhe.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Papa order 29 Dec 2026: in every header right cluster back is first
 * from the left. Chat screens show exactly back, chat plus, three-dot
 * menu in the right cluster. Scratchpad pill, working spinner and
 * Workspace grid stay in the left cluster beside the page name. Other
 * screens show existing actions after back, three-dot menu last.
 * The chat Working row carries no Live or Done status pill.
 */
class HeaderOrderAuditTest {

    private val pocket = File("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt").readText()

    @Test
    fun `chat right cluster is exactly back chat plus three dot`() {
        val headerStart = pocket.indexOf("fun ConzyxHeader(")
        val headerEnd = pocket.indexOf("private fun HeaderPageTitle(", headerStart)
        assertTrue(headerStart >= 0 && headerEnd > headerStart)
        val header = pocket.substring(headerStart, headerEnd)

        val leftStart = header.indexOf("// LEFT CLUSTER")
        val rightStart = header.indexOf("// RIGHT CLUSTER")
        assertTrue(leftStart >= 0 && rightStart > leftStart)
        val left = header.substring(leftStart, rightStart)
        val right = header.substring(rightStart)

        // Left cluster holds the other actions beside the title, then
        // empty space before the right cluster begins.
        assertTrue(left.contains("otherActions()"))
        assertTrue(left.indexOf("otherActions()") < left.indexOf("Spacer(Modifier.weight(1f))"))

        // Right cluster order is back, chat plus, three-dot menu.
        val backIndex = right.indexOf("contentDescription = \"Back\"")
        val chatPlusIndex = right.indexOf("contentDescription = \"Project chats\"")
        val threeDotIndex = right.indexOf("contentDescription = \"More options\"")
        assertTrue(backIndex >= 0 && chatPlusIndex > backIndex)
        assertTrue(threeDotIndex > chatPlusIndex)

        // No spinner, Workspace grid, scratchpad action or New chat
        // text button may sit in the right cluster code. Other actions
        // render there only in the non-chat branch, after back.
        assertFalse(right.contains("CircularProgressIndicator"))
        assertFalse(right.contains("Icons.Default.Dashboard"))
        assertFalse(right.contains("headerAction()"))
        assertFalse(right.contains("\"New chat\""))
        val otherIndex = right.indexOf("otherActions()")
        assertTrue(otherIndex > chatPlusIndex)
        assertTrue(right.substring(0, otherIndex).contains("} else {"))
    }

    @Test
    fun `every ConzyxHeader call site uses the audited shared header`() {
        val root = File("src/main/java")
        var callSites = 0
        root.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            callSites += Regex("ConzyxHeader\\(").findAll(file.readText()).count()
        }
        // 21 call sites plus the ConzyxHeader definition itself.
        assertEquals(22, callSites)
    }

    @Test
    fun `top app bar actions put back before theme`() {
        val startupStart = pocket.indexOf("private fun StartupErrorScreen(")
        val startup = pocket.substring(startupStart, pocket.indexOf("private fun", startupStart + 10))
        assertTrue(
            startup.indexOf("contentDescription = \"Back to setup\"") <
                startup.indexOf("contentDescription = \"Toggle theme\""),
        )

        val providerStart = pocket.indexOf("private fun ProviderSetupScreen(")
        val provider = pocket.substring(providerStart, pocket.indexOf("Scaffold(", providerStart + 10) + 4000)
        assertTrue(
            provider.indexOf("Icons.AutoMirrored.Filled.ArrowBack, \"Back\"") <
                provider.indexOf("contentDescription = \"Toggle theme\""),
        )

        val diagnostics = File(
            "src/main/java/com/codeair/mhe/diagnostics/ui/DiagnosticsLogScreen.kt",
        ).readText()
        assertEquals(1, Regex("contentDescription = \"Back\"").findAll(diagnostics).count())
    }

    @Test
    fun `working row has no live or done pill`() {
        val start = pocket.indexOf("private fun LiveClaudeProcess(")
        val end = pocket.indexOf("private fun WorkBlockCard(", start)
        assertTrue(start >= 0 && end > start)
        val segment = pocket.substring(start, end)
        assertTrue(segment.contains("Working for"))
        assertFalse(segment.contains("\"Live\""))
        assertFalse(segment.contains("\"Done\""))
        assertTrue(pocket.contains("Text(\"Stop run\""))
    }
}
