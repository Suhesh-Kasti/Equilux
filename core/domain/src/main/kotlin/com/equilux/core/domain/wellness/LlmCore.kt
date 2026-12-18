package com.equilux.core.domain.wellness

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.net.URI

data class LlmEndpoint(
    val protocol: String,
    val chatUrl: String,
    val modelsUrl: String,
)

object LlmValidator {
    fun validateEndpoint(
        protocol: String,
        baseUrl: String,
        allowInsecureLocal: Boolean = false,
    ): Result<LlmEndpoint> {
        val trimmed = baseUrl.trim().trimEnd('/')
        val uri = runCatching { URI(trimmed) }.getOrNull()
        val error = endpointError(uri, allowInsecureLocal)
        if (error != null) return Result.failure(IllegalArgumentException(error))
        val normalizedProtocol = if (protocol == "anthropic") "anthropic" else "openai"
        val chatUrl = if (normalizedProtocol == "anthropic") {
            if (trimmed.endsWith("/v1")) "$trimmed/messages" else "$trimmed/v1/messages"
        } else {
            "$trimmed/chat/completions"
        }
        val modelsUrl = if (normalizedProtocol == "anthropic") {
            if (trimmed.endsWith("/v1")) "$trimmed/models" else "$trimmed/v1/models"
        } else {
            "$trimmed/models"
        }
        return Result.success(LlmEndpoint(normalizedProtocol, chatUrl, modelsUrl))
    }
}

private fun endpointError(
    uri: URI?,
    allowInsecureLocal: Boolean,
): String? {
    val scheme = uri?.scheme?.lowercase()
    return when {
        uri == null -> "Enter a valid URL."
        scheme != "https" && scheme != "http" -> "Use a full http or https URL."
        scheme == "http" && !allowInsecureLocal -> "Use https for your endpoint."
        uri.userInfo != null -> "Remove credentials from the URL."
        uri.host.isNullOrBlank() -> "Enter a valid URL."
        else -> null
    }
}

object LlmResponseParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val emojiRegex = Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE0F}\\x{200D}]")

    fun stripEmoji(text: String): String = emojiRegex.replace(text, "").trim()

    fun extractJson(raw: String): JsonObject? {
        val cleaned = stripEmoji(raw)
            .replace("```json", "")
            .replace("```", "")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching {
            json.parseToJsonElement(cleaned.substring(start, end + 1)).jsonObject
        }.getOrNull()
    }

    fun redact(text: String): String =
        text.replace(Regex("(?i)(sk-[a-z0-9_-]{6,}|bearer\\s+[a-z0-9._-]+)"), "[redacted]")
}
