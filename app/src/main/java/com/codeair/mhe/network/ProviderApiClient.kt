package com.codeair.mhe.network

import com.codeair.mhe.model.ProviderProtocol
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DiscoveredModel(val id: String, val displayName: String = id, val isFree: Boolean = false)

sealed interface ModelDiscoveryResult {
    data class Success(val models: List<DiscoveredModel>, val endpoint: String) : ModelDiscoveryResult
    data class Failure(val message: String, val providerMessage: String? = null) : ModelDiscoveryResult
}

sealed interface ConnectionValidation {
    data class Success(val message: String) : ConnectionValidation
    data class Failure(
        val message: String,
        val providerMessage: String? = null,
        val label: String = "Thất bại",
    ) : ConnectionValidation
}

class ProviderApiClient {
    suspend fun discoverModels(
        baseUrl: String,
        apiKey: String,
        protocol: ProviderProtocol,
        customHeaders: Map<String, String> = emptyMap(),
    ): ModelDiscoveryResult = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank()) {
            return@withContext ModelDiscoveryResult.Failure("Vui lòng nhập Base URL trước.")
        }

        var authError = false
        var lastMessage = "Nhà cung cấp này không cung cấp danh sách model. Bạn có thể nhập tên model tùy chỉnh."
        var lastProviderMessage: String? = null
        for (endpoint in modelEndpoints(baseUrl, protocol)) {
            // OpenRouter's complete catalog is public. Fetch it anonymously even when
            // OpenRouter is configured through Custom API so an account-scoped key does
            // not reduce discovery to the models allowed by that key's preferences.
            // The saved key is still used for validation and all inference requests.
            val discoveryKey = if (isOpenRouterCatalogEndpoint(endpoint)) "" else apiKey
            val response = request(endpoint, "GET", discoveryKey, protocol = protocol, customHeaders = customHeaders)
            when {
                response.code == 401 || response.code == 403 -> {
                    authError = true
                    lastProviderMessage = providerErrorMessage(response.body)
                }
                response.code in 200..299 -> {
                    val models = ModelResponseParser.parse(response.body)
                    if (models.isNotEmpty()) return@withContext ModelDiscoveryResult.Success(models, endpoint)
                    lastMessage = "Nhà cung cấp đã phản hồi, nhưng danh sách model trống hoặc không được hỗ trợ."
                }
                response.code > 0 && response.code != 404 -> {
                    lastMessage = friendlyHttpError(response.code)
                    lastProviderMessage = providerErrorMessage(response.body)
                }
                response.error != null -> lastMessage = friendlyNetworkError(response.error)
            }
        }
        ModelDiscoveryResult.Failure(
            if (authError) "Kiểm tra lại API Key đã lưu rồi thử làm mới." else lastMessage,
            lastProviderMessage,
        )
    }

    suspend fun validate(
        baseUrl: String,
        model: String,
        apiKey: String,
        protocol: ProviderProtocol,
        discoveredModels: List<DiscoveredModel>,
        openRouterProviderOrder: String = "",
        openRouterAllowFallbacks: Boolean = true,
        customHeaders: Map<String, String> = emptyMap(),
    ): ConnectionValidation = withContext(Dispatchers.IO) {
        val keylessAllowed = baseUrl.contains("api.kilo.ai", ignoreCase = true)
        if (baseUrl.isBlank() || model.isBlank() || (apiKey.isBlank() && !keylessAllowed)) {
            return@withContext ConnectionValidation.Failure("Cần nhập Base URL, model và API key.")
        }
        val endpoint = messagesEndpoint(baseUrl, protocol)
        val body = validationBody(model, protocol, openRouterProviderOrder, openRouterAllowFallbacks)
        // Gateways may need to cold-start a model before returning the first token.
        // A ten-second validation timeout produced false "network" failures even
        // though discovery and the endpoint itself were healthy.
        val response = request(endpoint, "POST", apiKey, body, protocol, connectTimeoutMs = 12_000, readTimeoutMs = 45_000, customHeaders = customHeaders)
        when {
            response.code in 200..299 -> ConnectionValidation.Success(
                if (protocol == ProviderProtocol.ANTHROPIC || protocol == ProviderProtocol.ANTHROPIC_GATEWAY || protocol == ProviderProtocol.OPENROUTER) {
                    "Đã xác minh endpoint Anthropic Messages. Cấu hình Claude Code đã sẵn sàng."
                } else {
                    "Kết nối thành công. Cấu hình Claude Code đã sẵn sàng."
                },
            )
            response.code == 401 || response.code == 403 -> ConnectionValidation.Failure(
                "Kiểm tra lại API Key này hoặc chọn key đã lưu khác.",
                providerErrorMessage(response.body),
                "Bị từ chối",
            )
            response.code == 404 -> classifyNotFound(model, discoveredModels, response.body)
            response.code == 400 && response.body.contains("model", ignoreCase = true) ->
                ConnectionValidation.Failure(
                    "Làm mới danh sách model hoặc chọn model khác.",
                    providerErrorMessage(response.body),
                    "Lỗi model",
                )
            response.code == 429 -> ConnectionValidation.Failure(
                "Chờ một lát rồi thử lại hoặc dùng API Key khác.",
                providerErrorMessage(response.body),
                "Giới hạn tốc độ",
            )
            response.code in 500..599 -> ConnectionValidation.Failure(
                "Nhà cung cấp tạm thời không khả dụng. Vui lòng thử lại sau.",
                providerErrorMessage(response.body),
                "Lỗi nhà cung cấp",
            )
            response.code > 0 -> ConnectionValidation.Failure(
                "Kiểm tra lại model, giao thức và cấu hình endpoint.",
                providerErrorMessage(response.body),
                "Yêu cầu thất bại",
            )
            response.error?.contains("timeout", ignoreCase = true) == true ||
                response.error?.contains("timed out", ignoreCase = true) == true ->
                ConnectionValidation.Failure("Kiểm tra kết nối mạng và thử lại.", null, "Hết thời gian chờ")
            else -> ConnectionValidation.Failure(
                friendlyNetworkError(response.error),
                null,
                "Lỗi mạng",
            )
        }
    }

    /**
     * One-shot text completion against the configured provider (system +
     * user prompt in, model text out) — the non-agent counterpart of the
     * chat bridges, for features that need a single structured answer. Throws IllegalStateException with a
     * user-readable reason on any failure; never fabricates a reply.
     */
    suspend fun complete(
        baseUrl: String,
        model: String,
        apiKey: String,
        protocol: ProviderProtocol,
        systemPrompt: String,
        userPrompt: String,
        openRouterProviderOrder: String = "",
        openRouterAllowFallbacks: Boolean = true,
        customHeaders: Map<String, String> = emptyMap(),
    ): String = withContext(Dispatchers.IO) {
        require(baseUrl.isNotBlank() && model.isNotBlank() && apiKey.isNotBlank()) {
            "Cần có Base URL, model và API Key."
        }
        require(protocol != ProviderProtocol.CLAUDE_LOGIN) {
            "Nhà cung cấp đăng nhập theo gói thuê bao không hỗ trợ API hoàn thành văn bản."
        }
        val endpoint = messagesEndpoint(baseUrl, protocol)
        val body = completionBody(model, protocol, systemPrompt, userPrompt, openRouterProviderOrder, openRouterAllowFallbacks)
        val response = request(endpoint, "POST", apiKey, body, protocol, connectTimeoutMs = 15_000, readTimeoutMs = 120_000, customHeaders = customHeaders)
        when {
            response.code in 200..299 -> parseCompletionText(response.body, protocol)?.trim()?.takeIf { it.isNotEmpty() }
                ?: throw IllegalStateException("Nhà cung cấp trả về phản hồi trống. Vui lòng thử lại.")
            response.code == 401 || response.code == 403 ->
                throw IllegalStateException("Nhà cung cấp đã từ chối API Key đã lưu. Kiểm tra lại trong Cài đặt.")
            response.code == 429 ->
                throw IllegalStateException("Đã chạm giới hạn tốc độ của nhà cung cấp. Chờ một lát rồi thử lại.")
            response.code > 0 -> throw IllegalStateException(
                "Yêu cầu tới nhà cung cấp thất bại (HTTP ${response.code})." +
                    (providerErrorMessage(response.body)?.let { " $it" } ?: "")
            )
            else -> throw IllegalStateException(
                friendlyNetworkError(response.error)
            )
        }
    }

    internal fun completionBody(
        model: String,
        protocol: ProviderProtocol,
        systemPrompt: String,
        userPrompt: String,
        openRouterProviderOrder: String = "",
        openRouterAllowFallbacks: Boolean = true,
    ): String = when (protocol) {
        ProviderProtocol.OPENAI_CHAT -> JSONObject()
            .put("model", model)
            .put("temperature", 0.4)
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", systemPrompt))
                    .put(JSONObject().put("role", "user").put("content", userPrompt)),
            )
            .toString()
        ProviderProtocol.OPENAI_RESPONSES -> JSONObject()
            .put("model", model)
            .put("instructions", systemPrompt)
            .put("input", userPrompt)
            .toString()
        else -> JSONObject()
            .put("model", model)
            .put("max_tokens", 8192)
            .put("system", systemPrompt)
            .put(
                "messages",
                JSONArray().put(JSONObject().put("role", "user").put("content", userPrompt)),
            )
            .also { body ->
                val providers = openRouterProviderOrder.split(',')
                    .map(String::trim)
                    .filter(String::isNotBlank)
                    .distinct()
                if (protocol == ProviderProtocol.OPENROUTER && providers.isNotEmpty()) {
                    body.put(
                        "provider",
                        JSONObject()
                            .put("order", JSONArray(providers))
                            .put("allow_fallbacks", openRouterAllowFallbacks),
                    )
                }
            }
            .toString()
    }

    /**
     * Splits the old single 404 message into two specific ones (v3.5.11).
     * A model already seen in discovery cannot be the missing piece, so a
     * 404 for it means the request path is not served for the selected
     * gateway protocol. A 404 whose provider body complains about the model,
     * for a model never seen in discovery, means the model itself is unknown
     * to the provider. Any other 404 (generic body, no discovery data) is
     * treated as a path problem, because a wrong path is the failure that
     * used to hide behind this code.
     */
    internal fun classifyNotFound(
        model: String,
        discoveredModels: List<DiscoveredModel>,
        responseBody: String,
    ): ConnectionValidation.Failure {
        val providerMessage = providerErrorMessage(responseBody)
        val modelDiscovered = discoveredModels.any { it.id == model }
        val bodyMentionsModel = responseBody.contains("model", ignoreCase = true)
        return if (!modelDiscovered && bodyMentionsModel) {
            ConnectionValidation.Failure(
                "Không tìm thấy model này trên nhà cung cấp. Vui lòng chọn một model từ danh sách khả dụng.",
                providerMessage,
                "Lỗi model",
            )
        } else {
            ConnectionValidation.Failure(
                "Đường dẫn endpoint này không được hỗ trợ bởi giao thức cổng đã chọn. Hãy đổi giao thức cổng (endpoint tương thích OpenAI dùng openai-completions).",
                providerMessage,
                "Lỗi endpoint",
            )
        }
    }

    /** Extracts the assistant text from a completion response per [protocol]. */
    internal fun parseCompletionText(body: String, protocol: ProviderProtocol): String? = runCatching {
        val root = JSONObject(body)
        when (protocol) {
            ProviderProtocol.OPENAI_CHAT -> root.optJSONArray("choices")
                ?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
            ProviderProtocol.OPENAI_RESPONSES -> {
                root.optString("output_text").takeIf { it.isNotBlank() } ?: run {
                    val out = StringBuilder()
                    val output = root.optJSONArray("output") ?: return@run null
                    for (i in 0 until output.length()) {
                        val content = output.optJSONObject(i)?.optJSONArray("content") ?: continue
                        for (j in 0 until content.length()) {
                            content.optJSONObject(j)?.optString("text")?.let { out.append(it) }
                        }
                    }
                    out.toString().takeIf { it.isNotEmpty() }
                }
            }
            else -> {
                val out = StringBuilder()
                val content = root.optJSONArray("content") ?: return@runCatching null
                for (i in 0 until content.length()) {
                    val part = content.optJSONObject(i) ?: continue
                    if (part.optString("type") == "text" || part.has("text")) {
                        out.append(part.optString("text"))
                    }
                }
                out.toString().takeIf { it.isNotEmpty() }
            }
        }
    }.getOrNull()

    private fun request(
        endpoint: String,
        method: String,
        apiKey: String,
        body: String? = null,
        protocol: ProviderProtocol,
        connectTimeoutMs: Int = 12_000,
        readTimeoutMs: Int = 20_000,
        customHeaders: Map<String, String> = emptyMap(),
    ): HttpResult {
        // QA Medium: one transient 429/5xx used to be final. Retry with
        // backoff, honoring the server's Retry-After header.
        var attempt = 0
        while (true) {
            val result = runCatching {
                attemptRequest(endpoint, method, apiKey, body, protocol, connectTimeoutMs, readTimeoutMs, customHeaders)
            }.getOrElse {
                return HttpResult(0, "", it.message ?: "Kết nối mạng thất bại")
            }
            if (!HttpRetry.isRetryable(result.code) || attempt >= HttpRetry.MAX_ATTEMPTS - 1) {
                return HttpResult(result.code, result.body)
            }
            HttpRetry.sleepBeforeRetry(attempt, result.retryAfter)
            attempt++
        }
    }

    private data class AttemptResult(val code: Int, val body: String, val retryAfter: String?)

    private fun attemptRequest(
        endpoint: String,
        method: String,
        apiKey: String,
        body: String?,
        protocol: ProviderProtocol,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        customHeaders: Map<String, String> = emptyMap(),
    ): AttemptResult {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            if (apiKey.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            if (endpoint.startsWith("https://opencode.ai/zen/")) {
                // OpenCode Zen expects requests to identify the OpenCode client and session.
                setRequestProperty("User-Agent", "opencode/1.18.20")
                setRequestProperty("x-session-id", "session-${UUID.randomUUID()}")
            }
            if (apiKey.isNotBlank() && protocol != ProviderProtocol.OPENROUTER && protocol != ProviderProtocol.OPENAI_CHAT && protocol != ProviderProtocol.OPENAI_RESPONSES) {
                setRequestProperty("x-api-key", apiKey)
                setRequestProperty("anthropic-version", "2023-06-01")
            }
            customHeaders.forEach { (name, value) -> setRequestProperty(name, value) }
            if (body != null) doOutput = true
        }
        if (body != null) connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val responseBody = stream?.use { readCappedBody(it) }.orEmpty()
        val retryAfter = connection.getHeaderField("Retry-After")
        connection.disconnect()
        return AttemptResult(code, responseBody, retryAfter)
    }

    private fun modelEndpoints(baseUrl: String, protocol: ProviderProtocol): List<String> {
        val base = baseUrl.trim().trimEnd('/')
        val withoutAnthropic = base.removeSuffix("/anthropic")
        val candidates = when (protocol) {
            ProviderProtocol.OPENROUTER -> listOf("$base/v1/models")
            ProviderProtocol.OPENAI_CHAT, ProviderProtocol.OPENAI_RESPONSES -> listOf("$base/models")
            else -> listOf("$base/v1/models", "$base/models", "$withoutAnthropic/models", "$withoutAnthropic/v1/models")
        }
        return candidates.distinct()
    }

    private fun messagesEndpoint(baseUrl: String, protocol: ProviderProtocol): String {
        val base = baseUrl.trim().trimEnd('/')
        return when (protocol) {
            ProviderProtocol.OPENROUTER -> "$base/v1/messages"
            ProviderProtocol.OPENAI_CHAT -> "$base/chat/completions"
            ProviderProtocol.OPENAI_RESPONSES -> "$base/responses"
            else -> if (base.endsWith("/v1")) "$base/messages" else "$base/v1/messages"
        }
    }

    private fun isOpenRouterCatalogEndpoint(endpoint: String): Boolean = runCatching {
        val url = URL(endpoint)
        url.host.equals("openrouter.ai", ignoreCase = true) &&
            url.path.trimEnd('/').endsWith("/models")
    }.getOrDefault(false)

    internal fun validationBody(
        model: String,
        protocol: ProviderProtocol,
        openRouterProviderOrder: String = "",
        openRouterAllowFallbacks: Boolean = true,
    ): String = when (protocol) {
        ProviderProtocol.OPENAI_RESPONSES -> JSONObject()
            .put("model", model)
            .put(
                "input",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put(
                            "content",
                            JSONArray().put(
                                JSONObject()
                                    .put("type", "input_text")
                                    .put("text", "Hello, reply with 1 word."),
                            ),
                        ),
                ),
            )
            .toString()
        ProviderProtocol.OPENAI_CHAT -> JSONObject()
            .put("model", model)
            .put("max_tokens", 1)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "Reply OK")))
            .toString()
        else -> JSONObject()
            .put("model", model)
            .put("max_tokens", 1)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "Reply OK")))
            .also { body ->
                val providers = openRouterProviderOrder.split(',')
                    .map(String::trim)
                    .filter(String::isNotBlank)
                    .distinct()
                if (protocol == ProviderProtocol.OPENROUTER && providers.isNotEmpty()) {
                    body.put(
                        "provider",
                        JSONObject()
                            .put("order", JSONArray(providers))
                            .put("allow_fallbacks", openRouterAllowFallbacks),
                    )
                }
            }
            .toString()
    }

    internal fun friendlyNetworkError(raw: String?): String {
        val value = raw.orEmpty().lowercase()
        return when {
            "unable to resolve host" in value || "no address associated" in value || "unknownhost" in value ->
                "Không tìm thấy máy chủ. Kiểm tra lại Base URL."
            "timeout" in value || "timed out" in value -> "Máy chủ phản hồi quá lâu. Vui lòng thử lại."
            "connection refused" in value -> "Máy chủ từ chối kết nối. Kiểm tra lại Base URL."
            else -> "Không thể kết nối máy chủ. Kiểm tra mạng và Base URL."
        }
    }

    private fun friendlyHttpError(code: Int): String = when (code) {
        429 -> "Đã chạm giới hạn tốc độ của nhà cung cấp. Chờ một lát rồi thử lại."
        in 500..599 -> "Nhà cung cấp tạm thời không khả dụng (HTTP $code)."
        else -> "Nhà cung cấp trả về lỗi HTTP $code. Kiểm tra URL và quyền truy cập tài khoản."
    }

    private fun providerErrorMessage(body: String): String? {
        if (body.isBlank()) return null
        val extracted = runCatching {
            val root = JSONObject(body)
            when (val error = root.opt("error")) {
                is JSONObject -> error.optString("message").ifBlank { error.optString("detail") }
                is String -> error
                else -> root.optString("message").ifBlank { root.optString("detail") }
            }
        }.getOrNull().orEmpty()
        if (extracted.isBlank()) return null
        return extracted
            .replace(Regex("(?i)bearer\\s+\\S+"), "Bearer ••••")
            .replace(Regex("(?i)sk-[a-z0-9_-]{8,}"), "sk-••••")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(280)
    }

    private data class HttpResult(val code: Int, val body: String, val error: String? = null)

    private fun readCappedBody(stream: java.io.InputStream): String {
        val reader = stream.bufferedReader(Charsets.UTF_8)
        val sb = StringBuilder()
        val buffer = CharArray(8192)
        var total = 0
        while (total < MAX_RESPONSE_CHARS) {
            val read = reader.read(buffer, 0, minOf(buffer.size, MAX_RESPONSE_CHARS - total))
            if (read <= 0) break
            sb.append(buffer, 0, read)
            total += read
        }
        return sb.toString()
    }

    companion object {
        const val MAX_RESPONSE_CHARS = 10 * 1024 * 1024
    }
}

object ModelResponseParser {
    fun parse(json: String): List<DiscoveredModel> = runCatching {
        val trimmed = json.trim()
        val array = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            else -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("data") ?: root.optJSONArray("models") ?: JSONArray()
            }
        }
        buildList {
            for (index in 0 until array.length()) {
                when (val item = array.opt(index)) {
                    is String -> add(DiscoveredModel(item))
                    is JSONObject -> {
                        val id = item.optString("id").ifBlank { item.optString("name") }
                        if (id.isNotBlank()) {
                            val label = item.optString("display_name").ifBlank { item.optString("displayName") }.ifBlank { id }
                            val pricing = item.optJSONObject("pricing")
                            val free = id.endsWith(":free", ignoreCase = true) || pricing?.let {
                                listOf("prompt", "completion", "request").all { field ->
                                    it.optString(field, "0").toDoubleOrNull() == 0.0
                                }
                            } == true
                            add(DiscoveredModel(id, label, free))
                        }
                    }
                }
            }
        }.distinctBy { it.id }.sortedWith(compareByDescending<DiscoveredModel> { it.isFree }.thenBy { it.displayName.lowercase() })
    }.getOrDefault(emptyList())
}
