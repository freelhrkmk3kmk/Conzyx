package com.codeair.mhe.runtime

import com.codeair.mhe.model.ChatMessage
import com.codeair.mhe.model.ProjectKind
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderProfile
import com.codeair.mhe.model.RuntimeEvent
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bash auto run: a model bash block executes by itself, its output is
 * shown in chat and returned to the model, and the model continues.
 * No manual Enter or Send anywhere.
 */
class CustomAgentBridgeBashLoopTest {

    @Test
    fun `bash block auto executes output returns and agent continues`() {
        val serverSocket = ServerSocket(0, 0, InetAddress.getByName("127.0.0.1"))
        val port = serverSocket.localPort
        val requestBodies = mutableListOf<String>()
        thread(isDaemon = true, name = "bash-loop-test-server") {
            try {
                repeat(2) { index ->
                    serverSocket.accept().use { socket ->
                        val reader = socket.getInputStream().bufferedReader()
                        var contentLength = 0
                        var line: String?
                        do {
                            line = reader.readLine()
                            if (line != null && line.startsWith("Content-Length: ")) {
                                contentLength = line.removePrefix("Content-Length: ").trim().toIntOrNull() ?: 0
                            }
                        } while (line != null && line.isNotEmpty())
                        val buf = CharArray(contentLength)
                        var read = 0
                        while (read < contentLength) {
                            val n = reader.read(buf, read, contentLength - read)
                            if (n < 0) break
                            read += n
                        }
                        synchronized(requestBodies) { requestBodies.add(String(buf, 0, read)) }
                        val content = if (index == 0) {
                            "Running it now.\\n```bash\\necho hello-conzyx\\n```"
                        } else {
                            "Output seen, task done."
                        }
                        val body = "{\"choices\":[{\"message\":{\"content\":\"$content\"}}]}"
                        val out = socket.getOutputStream()
                        out.write(
                            ("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\n" +
                                "Content-Length: ${body.length}\r\nConnection: close\r\n\r\n$body").toByteArray(),
                        )
                        out.flush()
                    }
                }
            } catch (_: Exception) {
                // Client went away: nothing to do.
            }
        }
        try {
            val ranCommands = mutableListOf<String>()
            val provider = ProviderProfile(
                kind = ProviderKind.CUSTOM,
                baseUrl = "http://127.0.0.1:$port",
                model = "test-model",
                dshApi = "openai-completions",
            )
            val bridge = CustomAgentBridge(
                secretFor = { "key1" },
                shellRunner = { command ->
                    synchronized(ranCommands) { ranCommands.add(command) }
                    "exit=0\nhello-conzyx"
                },
            )
            val terminalRef = AtomicReference<RuntimeEvent>()
            val text = StringBuilder()
            val toolEvents = mutableListOf<String>()
            val doneLatch = CountDownLatch(1)
            thread(isDaemon = true) {
                runBlocking {
                    bridge.events.collect { event ->
                        when (event) {
                            is RuntimeEvent.AssistantDelta -> text.append(event.text)
                            is RuntimeEvent.ToolStarted -> synchronized(toolEvents) {
                                toolEvents.add("started:${event.toolName}")
                            }
                            is RuntimeEvent.ToolCompleted -> synchronized(toolEvents) {
                                toolEvents.add("completed:${event.toolName}")
                            }
                            is RuntimeEvent.SessionCompleted,
                            is RuntimeEvent.SessionFailed -> {
                                terminalRef.set(event)
                                doneLatch.countDown()
                            }
                            else -> Unit
                        }
                    }
                }
            }
            val sessionThread = thread {
                runBlocking {
                    bridge.startSession(
                        projectId = "p1",
                        projectSlug = "p1",
                        projectKind = ProjectKind.PROJECT,
                        prompt = "run echo",
                        conversationHistory = listOf(ChatMessage(fromUser = true, text = "run echo")),
                        provider = provider,
                    )
                }
            }
            assertTrue("session never finished", doneLatch.await(15, TimeUnit.SECONDS))
            assertTrue(
                "expected SessionCompleted, got ${terminalRef.get()}",
                terminalRef.get() is RuntimeEvent.SessionCompleted,
            )
            assertEquals(listOf("echo hello-conzyx"), synchronized(ranCommands) { ranCommands.toList() })
            assertEquals(
                listOf("started:bash", "completed:bash"),
                synchronized(toolEvents) { toolEvents.toList() },
            )
            assertTrue("output not shown in chat: $text", text.toString().contains("Terminal output:"))
            assertTrue("output missing in chat: $text", text.toString().contains("hello-conzyx"))
            assertTrue("agent did not continue: $text", text.toString().contains("Output seen, task done."))
            val bodies = synchronized(requestBodies) { requestBodies.toList() }
            assertEquals(2, bodies.size)
            assertTrue(
                "terminal output not returned to model: ${bodies.getOrNull(1)}",
                bodies[1].contains("hello-conzyx"),
            )
            sessionThread.join(10_000)
            assertTrue("session thread still alive", !sessionThread.isAlive)
        } finally {
            runCatching { serverSocket.close() }
        }
    }

    @Test
    fun `extracts only bash sh and shell blocks`() {
        val text = "a\n```bash\necho one\n```\nb\n```kotlin\nval x = 1\n```\nc\n```sh\necho two\n```"
        assertEquals(listOf("echo one", "echo two"), extractBashCommands(text))
    }
}
