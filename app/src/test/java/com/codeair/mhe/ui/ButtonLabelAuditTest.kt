package com.codeair.mhe.ui

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Global button rule: every button in the app is 1 or 2 words, in
 * every screen and panel. This audit reads the real UI sources and
 * fails if any button label grows past two words again.
 */
class ButtonLabelAuditTest {

    @Test
    fun `no button label is longer than two words`() {
        val root = File("src/main/java")
        assertTrue("UI sources not found from ${File(".").absolutePath}", root.isDirectory)
        val buttonStart = Regex("""\b(Button|TextButton|OutlinedButton|FilledTonalButton|ElevatedButton)\s*\(""")
        val textLabel = Regex("""Text\(\s*"([^"]*)"""")
        var labelsFound = 0
        val offenders = mutableListOf<String>()

        root.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            val source = file.readText()
            buttonStart.findAll(source).forEach { match ->
                var index = match.range.last + 1
                var depth = 1
                while (index < source.length && depth > 0) {
                    when (source[index]) {
                        '(' -> depth++
                        ')' -> depth--
                    }
                    index++
                }
                while (index < source.length && source[index].isWhitespace()) index++
                if (index >= source.length || source[index] != '{') return@forEach
                var end = index
                depth = 0
                var inString = false
                var escaped = false
                while (end < source.length) {
                    val char = source[end]
                    if (inString) {
                        when {
                            escaped -> escaped = false
                            char == '\\' -> escaped = true
                            char == '"' -> inString = false
                        }
                    } else {
                        when (char) {
                            '"' -> inString = true
                            '{' -> depth++
                            '}' -> {
                                depth--
                                if (depth == 0) break
                            }
                        }
                    }
                    end++
                }
                val block = source.substring(index, minOf(end, source.length))
                textLabel.findAll(block).forEach { labelMatch ->
                    labelsFound++
                    val label = labelMatch.groupValues[1]
                    val clean = label
                        .replace(Regex("""\$\{[^}]*\}"""), "")
                        .replace(Regex("""\$\w+"""), "")
                    val words = clean.split(Regex("""\s+"""))
                        .filter { word -> word.any { it.isLetterOrDigit() } }
                    if (words.size > 2) {
                        val line = source.substring(0, match.range.first).count { it == '\n' } + 1
                        offenders.add("${file.path}:$line \"${label}\" (${words.size} words)")
                    }
                }
            }
        }

        assertTrue(
            "Button audit found only $labelsFound labels; the parser is broken",
            labelsFound > 200,
        )
        assertTrue(
            "Buttons over 2 words:\n" + offenders.joinToString("\n"),
            offenders.isEmpty(),
        )
    }
}
