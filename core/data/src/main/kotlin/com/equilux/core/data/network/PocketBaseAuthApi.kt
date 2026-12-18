package com.equilux.core.data.network

import io.ktor.http.HttpMethod
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

data class PocketBaseAuthDto(
    val token: String,
    val userId: String,
    val email: String,
)

interface PocketBaseAuthApi {
    suspend fun signInWithPassword(
        baseUrl: String,
        email: String,
        password: String,
    ): PocketBaseAuthDto

    suspend fun signInWithGoogle(
        baseUrl: String,
        idToken: String,
        nonce: String,
    ): PocketBaseAuthDto

    suspend fun refresh(
        baseUrl: String,
        token: String,
    ): PocketBaseAuthDto

    suspend fun requestPasswordReset(
        baseUrl: String,
        email: String,
    )

    suspend fun signUpWithPassword(
        baseUrl: String,
        email: String,
        password: String,
    )
}

class KtorPocketBaseAuthApi(
    private val http: PocketBaseHttp,
) : PocketBaseAuthApi {
    override suspend fun signInWithPassword(
        baseUrl: String,
        email: String,
        password: String,
    ): PocketBaseAuthDto =
        postAuth(
            baseUrl = baseUrl,
            path = "/api/collections/users/auth-with-password",
            body = buildJsonObject {
                put("identity", email)
                put("password", password)
            },
        )

    override suspend fun signInWithGoogle(
        baseUrl: String,
        idToken: String,
        nonce: String,
    ): PocketBaseAuthDto =
        postAuth(
            baseUrl = baseUrl,
            path = "/api/equilux/google-signin",
            body = buildJsonObject {
                put("id_token", idToken)
                put("nonce", nonce)
            },
        )

    override suspend fun refresh(
        baseUrl: String,
        token: String,
    ): PocketBaseAuthDto =
        postAuth(
            baseUrl = baseUrl,
            path = "/api/collections/users/auth-refresh",
            token = token,
        )

    override suspend fun signUpWithPassword(
        baseUrl: String,
        email: String,
        password: String,
    ) {
        http.request(
            method = HttpMethod.Post,
            baseUrl = baseUrl,
            path = "/api/collections/users/records",
            body = buildJsonObject {
                put("email", email.trim().lowercase())
                put("password", password)
                put("passwordConfirm", password)
                put("emailVisibility", false)
            },
        )
    }

    override suspend fun requestPasswordReset(
        baseUrl: String,
        email: String,
    ) {
        http.request(
            method = HttpMethod.Post,
            baseUrl = baseUrl,
            path = "/api/collections/users/request-password-reset",
            body = buildJsonObject { put("email", email.trim().lowercase()) },
        )
    }

    private suspend fun postAuth(
        baseUrl: String,
        path: String,
        body: JsonObject? = null,
        token: String? = null,
    ): PocketBaseAuthDto {
        val json = http.request(HttpMethod.Post, baseUrl, path, token = token, body = body).jsonObject
        val tokenValue = json["token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: throw PocketBaseHttpException(0, PocketBaseHttpException.Kind.SERVER)
        val record = json["record"]?.jsonObject
            ?: throw PocketBaseHttpException(0, PocketBaseHttpException.Kind.SERVER)
        return PocketBaseAuthDto(
            token = tokenValue,
            userId = record["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            email = record["email"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
    }
}
