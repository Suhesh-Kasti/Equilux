package com.equilux.core.domain.account

import kotlinx.coroutines.flow.Flow
import java.net.URI

data class AuthSession(
    val token: String,
    val userId: String,
    val email: String,
)

sealed interface AuthResult<out T> {
    data class Success<T>(
        val value: T,
    ) : AuthResult<T>

    data class Failure(
        val message: String,
        val needsSignIn: Boolean = false,
    ) : AuthResult<Nothing>
}

interface AuthRepository {
    suspend fun signInWithPassword(
        email: String,
        password: String,
    ): AuthResult<AuthSession>

    suspend fun signInWithGoogle(
        idToken: String,
        nonce: String,
    ): AuthResult<AuthSession>

    suspend fun signUpWithPassword(
        email: String,
        password: String,
    ): AuthResult<AuthSession>

    suspend fun restoreSession(): AuthSession?

    suspend fun refreshSession(): AuthResult<AuthSession>

    suspend fun requestPasswordReset(email: String): AuthResult<Unit>

    suspend fun signOut()
}

interface ServerSettingsRepository {
    val serverUrl: Flow<String?>

    val lastUserEmail: Flow<String?>

    suspend fun setServerUrl(url: String): String

    suspend fun setLastUserEmail(email: String)
}

fun normalizeServerUrl(raw: String): String? {
    val trimmed = raw.trim().trimEnd('/')
    val uri = trimmed.takeIf { it.isNotEmpty() }?.let { runCatching { URI(it) }.getOrNull() }
    val scheme = uri?.scheme?.lowercase()
    val host = uri?.host?.lowercase()
    val loopback = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
    val valid = uri != null &&
        host != null &&
        (scheme == "https" || (scheme == "http" && loopback)) &&
        uri.userInfo == null &&
        uri.query == null &&
        uri.fragment == null
    return if (valid) trimmed else null
}
