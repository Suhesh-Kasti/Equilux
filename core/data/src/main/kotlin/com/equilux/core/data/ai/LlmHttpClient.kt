package com.equilux.core.data.ai

import com.equilux.core.domain.wellness.LlmResponseParser
import com.equilux.core.domain.wellness.LlmValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL

class LlmHttpClient {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun chat(
        protocol: String,
        baseUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int = 1800,
        imageBase64: String? = null,
        imageMimeType: String? = null,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            val endpoint = LlmValidator.validateEndpoint(protocol, baseUrl, allowInsecureLocal = true).getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid AI endpoint"))
            val cleanModel = LlmValidator.normalizeModelId(model)
            val local = LlmValidator.isLocalEndpoint(baseUrl)
            if (cleanModel.isBlank() || (apiKey.isBlank() && !local)) {
                return@withContext Result.failure(IllegalArgumentException("Add your API key and model"))
            }
            val gemini = endpoint.chatUrl.contains("generativelanguage.googleapis.com") ||
                cleanModel.contains("gemini", true)
            val body = if (endpoint.protocol == "anthropic") {
                buildJsonObject {
                    put("model", cleanModel)
                    put("max_tokens", maxTokens)
                    put("system", LlmResponseParser.redact(systemPrompt))
                    put(
                        "messages",
                        buildJsonArray { add(userMessage(userPrompt, imageBase64, imageMimeType, "anthropic")) },
                    )
                }
            } else {
                openAiBody(
                    model = cleanModel,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    maxTokens = maxTokens,
                    imageBase64 = imageBase64,
                    imageMimeType = imageMimeType,
                    responseFormat = !gemini,
                    temperature = true,
                    maxCompletion = false,
                    reasoningEffort = if (gemini) reasoningEffortFor(cleanModel) else null,
                )
            }
            var result = requestWithRetry(endpoint.chatUrl, endpoint.protocol, apiKey, body)
            if (result.isFailure && is400(result)) {
                val minimal = JsonObject(
                    body.filterKeys {
                        it != "response_format" && it != "temperature" && it != "reasoning_effort"
                    },
                )
                result = requestWithRetry(endpoint.chatUrl, endpoint.protocol, apiKey, minimal)
            }
            if (result.isFailure && is400(result) && body.containsKey("max_tokens")) {
                val alt = JsonObject(
                    body.filterKeys {
                        it != "max_tokens" && it != "response_format" && it != "temperature" && it != "reasoning_effort"
                    } +
                        ("max_completion_tokens" to JsonPrimitive(maxTokens)),
                )
                result = requestWithRetry(endpoint.chatUrl, endpoint.protocol, apiKey, alt)
            }
            result.mapCatching { raw ->
                val content = LlmResponseParser.stripEmoji(extractContent(endpoint.protocol, raw))
                if (content.isBlank()) error(emptyResponseMessage(raw))
                content
            }
        }

    private fun reasoningEffortFor(model: String): String =
        when {
            model.contains("gemini-helium", true) -> "minimal"
            model.contains("gemini-2.5", true) -> "none"
            else -> "low"
        }

    private fun userMessage(
        prompt: String,
        imageBase64: String?,
        imageMimeType: String?,
        protocol: String,
    ): JsonObject =
        buildJsonObject {
            put("role", "user")
            put(
                "content",
                if (protocol == "anthropic") {
                    anthropicUserContent(prompt, imageBase64, imageMimeType)
                } else {
                    openAiUserContent(prompt, imageBase64, imageMimeType)
                },
            )
        }

    private fun openAiBody(
        model: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
        imageBase64: String?,
        imageMimeType: String?,
        responseFormat: Boolean,
        temperature: Boolean,
        maxCompletion: Boolean,
        reasoningEffort: String?,
    ): JsonObject =
        buildJsonObject {
            put("model", model)
            if (temperature) put("temperature", 0.1)
            if (reasoningEffort != null) put("reasoning_effort", reasoningEffort)
            if (maxCompletion) put("max_completion_tokens", maxTokens) else put("max_tokens", maxTokens)
            if (responseFormat) put("response_format", buildJsonObject { put("type", "json_object") })
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "system")
                            put("content", LlmResponseParser.redact(systemPrompt))
                        },
                    )
                    add(userMessage(userPrompt, imageBase64, imageMimeType, "openai"))
                },
            )
        }

    suspend fun fetchModels(
        protocol: String,
        baseUrl: String,
        apiKey: String,
    ): Result<List<String>> =
        withContext(Dispatchers.IO) {
            val endpoint = LlmValidator.validateEndpoint(protocol, baseUrl, allowInsecureLocal = true).getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid AI endpoint"))
            val local = LlmValidator.isLocalEndpoint(baseUrl)
            if (apiKey.isBlank() && !local) {
                return@withContext Result.failure(IllegalArgumentException("Add an API key first."))
            }
            runCatching {
                val connection = (URL(endpoint.modelsUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 25000
                    applyAuth(this, endpoint.protocol, apiKey)
                }
                try {
                    val code = connection.responseCode
                    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                    val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    if (code !in 200..299) error(httpError(code, text))
                    if (text.length > 1_000_000) error("Response too large")
                    val root = json.parseToJsonElement(text).jsonObject
                    root["data"]
                        ?.jsonArray
                        ?.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.contentOrNull }
                        ?.map { LlmValidator.normalizeModelId(it) }
                        ?.filter { it.isNotBlank() && !isNonChatModel(it) }
                        ?.distinct()
                        ?.take(60)
                        .orEmpty()
                } finally {
                    connection.disconnect()
                }
            }
        }

    private fun applyAuth(
        connection: HttpURLConnection,
        protocol: String,
        apiKey: String,
    ) {
        if (apiKey.isBlank()) {
            if (protocol == "anthropic") connection.setRequestProperty("anthropic-version", "2023-06-01")
            return
        }
        if (protocol == "anthropic") {
            connection.setRequestProperty("x-api-key", apiKey)
            connection.setRequestProperty("anthropic-version", "2023-06-01")
        } else {
            connection.setRequestProperty("Authorization", "Bearer $apiKey")
        }
    }

    private fun isNonChatModel(id: String): Boolean {
        val lower = id.lowercase()
        val blocked = listOf(
            "embedding",
            "embed",
            "tts",
            "image",
            "imagen",
            "veo",
            "audio",
            "live",
            "realtime",
            "transcribe",
            "whisper",
            "speech",
            "robotics",
            "computer-use",
            "deep-research",
            "native-audio",
            "search-preview",
        )
        return blocked.any { lower.contains(it) }
    }

    private fun httpError(
        code: Int,
        body: String,
    ): String {
        val detail = LlmResponseParser
            .redact(body)
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(240)
        return when (code) {
            401, 403 -> "API key rejected (HTTP $code). Check your API key in AI settings."
            404 -> "Model or endpoint not found (404). Tap Models and choose one, or check the base URL."
            408 -> "AI request timed out (408). Please retry."
            429 -> "429 rate limit or daily quota reached. $detail"
            in 500..599 -> "HTTP $code: AI provider is busy right now. Try again shortly."
            else -> "HTTP $code: $detail"
        }
    }

    private fun is400(result: Result<String>): Boolean = result.exceptionOrNull()?.message?.contains("HTTP 400") == true

    private suspend fun requestWithRetry(
        url: String,
        protocol: String,
        apiKey: String,
        body: JsonObject,
    ): Result<String> = request(url, protocol, apiKey, body.toString())

    private fun openAiUserContent(
        prompt: String,
        imageBase64: String?,
        imageMimeType: String?,
    ): JsonElement {
        if (imageBase64.isNullOrBlank()) return JsonPrimitive(LlmResponseParser.redact(prompt))
        val mime = imageMimeType ?: "image/jpeg"
        return buildJsonArray {
            add(
                buildJsonObject {
                    put("type", "text")
                    put("text", LlmResponseParser.redact(prompt))
                },
            )
            add(
                buildJsonObject {
                    put("type", "image_url")
                    put("image_url", buildJsonObject { put("url", "data:$mime;base64,$imageBase64") })
                },
            )
        }
    }

    private fun anthropicUserContent(
        prompt: String,
        imageBase64: String?,
        imageMimeType: String?,
    ): JsonElement {
        if (imageBase64.isNullOrBlank()) return JsonPrimitive(LlmResponseParser.redact(prompt))
        return buildJsonArray {
            add(
                buildJsonObject {
                    put("type", "image")
                    put(
                        "source",
                        buildJsonObject {
                            put("type", "base64")
                            put("media_type", imageMimeType ?: "image/jpeg")
                            put("data", imageBase64)
                        },
                    )
                },
            )
            add(
                buildJsonObject {
                    put("type", "text")
                    put("text", LlmResponseParser.redact(prompt))
                },
            )
        }
    }

    private fun request(
        url: String,
        protocol: String,
        apiKey: String,
        body: String,
    ): Result<String> =
        runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 25000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                applyAuth(this, protocol, apiKey)
            }
            try {
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) error(httpError(code, text))
                if (text.length > 1_000_000) error("Response too large")
                text
            } finally {
                connection.disconnect()
            }
        }

    private fun extractContent(
        protocol: String,
        raw: String,
    ): String {
        val root = json.parseToJsonElement(raw).jsonObject
        if (protocol == "anthropic") {
            return root["content"]
                ?.jsonArray
                ?.mapNotNull { block ->
                    val obj = block.jsonObject
                    if (obj["type"]?.jsonPrimitive?.contentOrNull == "text") {
                        obj["text"]?.jsonPrimitive?.contentOrNull
                    } else {
                        null
                    }
                }.orEmpty()
                .joinToString("")
        }
        val choice = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
        val content = choice?.get("message")?.jsonObject?.get("content")
        return when (content) {
            is JsonPrimitive -> {
                content.contentOrNull.orEmpty()
            }

            is JsonArray -> {
                content.joinToString("") { part ->
                    when (part) {
                        is JsonPrimitive -> part.contentOrNull.orEmpty()
                        is JsonObject -> part["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        else -> ""
                    }
                }
            }

            else -> {
                choice
                    ?.get("text")
                    ?.jsonPrimitive
                    ?.contentOrNull
                    .orEmpty()
            }
        }
    }

    private fun emptyResponseMessage(raw: String): String {
        val finish = runCatching {
            json
                .parseToJsonElement(raw)
                .jsonObject["choices"]
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?.get("finish_reason")
                ?.jsonPrimitive
                ?.contentOrNull
        }.getOrNull()
        return if (finish == "length") {
            "The AI response was cut off. Please try again."
        } else {
            "The AI returned an empty answer. Check the model name and try again."
        }
    }
}
