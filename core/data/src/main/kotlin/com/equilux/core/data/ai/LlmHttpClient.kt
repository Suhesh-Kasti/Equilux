package com.equilux.core.data.ai

import com.equilux.core.domain.wellness.LlmResponseParser
import com.equilux.core.domain.wellness.LlmValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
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
        maxTokens: Int = 1500,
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
            val body = if (endpoint.protocol == "anthropic") {
                buildJsonObject {
                    put("model", cleanModel)
                    put("max_tokens", maxTokens)
                    put("system", LlmResponseParser.redact(systemPrompt))
                    put(
                        "messages",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("role", "user")
                                    put(
                                        "content",
                                        anthropicUserContent(userPrompt, imageBase64, imageMimeType),
                                    )
                                },
                            )
                        },
                    )
                }
            } else {
                buildJsonObject {
                    put("model", cleanModel)
                    put("temperature", 0.1)
                    put("max_tokens", maxTokens)
                    if (endpoint.chatUrl.contains("generativelanguage.googleapis.com") ||
                        cleanModel.contains("gemini", true)
                    ) {
                        put("reasoning_effort", "none")
                        put("thinking", buildJsonObject { put("type", "disabled") })
                    }
                    if (!endpoint.chatUrl.contains("generativelanguage.googleapis.com")) {
                        put("response_format", buildJsonObject { put("type", "json_object") })
                    }
                    put(
                        "messages",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("role", "system")
                                    put("content", LlmResponseParser.redact(systemPrompt))
                                },
                            )
                            add(
                                buildJsonObject {
                                    put("role", "user")
                                    put(
                                        "content",
                                        openAiUserContent(userPrompt, imageBase64, imageMimeType),
                                    )
                                },
                            )
                        },
                    )
                }
            }
            var first = request(endpoint.chatUrl, endpoint.protocol, apiKey, body.toString())
            var attempt = 0
            while (first.isFailure && shouldRetry(first.exceptionOrNull()?.message.orEmpty()) && attempt < 2) {
                delay(800L * (attempt + 1))
                first = request(endpoint.chatUrl, endpoint.protocol, apiKey, body.toString())
                attempt++
            }
            val result = if (first.isFailure && first.exceptionOrNull()?.message?.contains("400") == true) {
                request(endpoint.chatUrl, endpoint.protocol, apiKey, stripCompatFields(body).toString())
            } else {
                first
            }
            result.mapCatching { raw ->
                val content = LlmResponseParser.stripEmoji(extractContent(endpoint.protocol, raw))
                if (content.isBlank()) error("The AI returned an empty answer")
                content
            }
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
                    if (apiKey.isNotBlank()) {
                        if (endpoint.protocol == "anthropic") {
                            setRequestProperty("x-api-key", apiKey)
                            setRequestProperty("anthropic-version", "2023-06-01")
                        } else {
                            setRequestProperty("Authorization", "Bearer $apiKey")
                        }
                    } else if (endpoint.protocol == "anthropic") {
                        setRequestProperty("anthropic-version", "2023-06-01")
                    }
                }
                try {
                    val code = connection.responseCode
                    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                    val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    if (code !in 200..299) error(friendlyHttpError(code))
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

    private fun friendlyHttpError(code: Int): String =
        when (code) {
            401, 403 -> "Check your API key in AI settings."
            404 -> "Model or endpoint not found (404). Tap Models and choose one, or check the base URL."
            408 -> "AI request timed out. Please retry."
            429 -> "AI rate limit reached. Wait a moment and try again."
            in 500..599 -> "AI provider is busy right now (HTTP $code). Try again shortly."
            else -> "HTTP $code"
        }

    private fun shouldRetry(message: String): Boolean =
        message.contains("HTTP 408") || message.contains("HTTP 429") || message.contains("HTTP 5") ||
            message.contains("busy right now") || message.contains("rate limit") || message.contains("timed out")

    private fun openAiUserContent(
        prompt: String,
        imageBase64: String?,
        imageMimeType: String?,
    ): kotlinx.serialization.json.JsonElement {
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
    ): kotlinx.serialization.json.JsonElement {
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

    private fun stripCompatFields(body: JsonObject): JsonObject =
        JsonObject(
            body.filterKeys {
                it != "response_format" && it != "temperature" && it != "reasoning_effort" &&
                    it != "thinking"
            },
        )

    private fun request(
        url: String,
        protocol: String,
        apiKey: String,
        body: String,
    ): Result<String> =
        runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (apiKey.isNotBlank()) {
                    if (protocol == "anthropic") {
                        setRequestProperty("x-api-key", apiKey)
                        setRequestProperty("anthropic-version", "2023-06-01")
                    } else {
                        setRequestProperty("Authorization", "Bearer $apiKey")
                    }
                } else if (protocol == "anthropic") {
                    setRequestProperty("anthropic-version", "2023-06-01")
                }
            }
            try {
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) error(friendlyHttpError(code))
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
        return if (protocol == "anthropic") {
            root["content"]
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
        } else {
            root["choices"]
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?.get("message")
                ?.jsonObject
                ?.get("content")
                ?.jsonPrimitive
                ?.contentOrNull
                .orEmpty()
        }
    }
}
