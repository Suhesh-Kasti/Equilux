package com.equilux.core.data.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import java.io.IOException

class PocketBaseHttpException(
    val status: Int,
    val kind: Kind,
) : Exception("PocketBase request failed") {
    enum class Kind { UNAVAILABLE, UNAUTHORIZED, SERVER }
}

class PocketBaseHttp(
    private val client: HttpClient,
) {
    suspend fun request(
        method: HttpMethod,
        baseUrl: String,
        path: String,
        token: String? = null,
        body: JsonElement? = null,
        query: Map<String, String> = emptyMap(),
    ): JsonElement {
        val response = try {
            client.request(baseUrl.trimEnd('/') + path) {
                this.method = method
                if (token != null) header(HttpHeaders.Authorization, token)
                query.forEach { (key, value) -> url.parameters.append(key, value) }
                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body.toString())
                }
            }
        } catch (_: HttpRequestTimeoutException) {
            fail(0, PocketBaseHttpException.Kind.UNAVAILABLE)
        } catch (_: IOException) {
            fail(0, PocketBaseHttpException.Kind.UNAVAILABLE)
        }
        val status = response.status.value
        val text = response.bodyAsText()
        if (status == 401) fail(status, PocketBaseHttpException.Kind.UNAUTHORIZED)
        if (!response.status.isSuccess()) fail(status, PocketBaseHttpException.Kind.SERVER)
        if (text.isBlank()) return JsonNull
        return parseJson(text)
    }

    private fun parseJson(text: String): JsonElement =
        try {
            Json.parseToJsonElement(text)
        } catch (_: IllegalArgumentException) {
            fail(0, PocketBaseHttpException.Kind.SERVER)
        }

    private fun fail(
        status: Int,
        kind: PocketBaseHttpException.Kind,
    ): Nothing = throw PocketBaseHttpException(status, kind)
}
