package com.equilux.core.data.network

import com.equilux.core.domain.account.AuthRepository
import com.equilux.core.domain.account.AuthResult
import com.equilux.core.domain.account.AuthSession
import com.equilux.core.domain.account.ServerSettingsRepository
import com.equilux.core.domain.security.SecretStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class PocketBaseAuthRepository(
    private val secretStore: SecretStore,
    private val serverSettings: ServerSettingsRepository,
    private val api: PocketBaseAuthApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AuthRepository {
    override suspend fun signInWithPassword(
        email: String,
        password: String,
    ): AuthResult<AuthSession> =
        authenticate(isGoogle = false) { baseUrl ->
            api.signInWithPassword(baseUrl, email.trim().lowercase(), password)
        }

    override suspend fun signInWithGoogle(
        idToken: String,
        nonce: String,
    ): AuthResult<AuthSession> =
        authenticate(isGoogle = true) { baseUrl ->
            api.signInWithGoogle(baseUrl, idToken, nonce)
        }

    override suspend fun signUpWithPassword(
        email: String,
        password: String,
    ): AuthResult<AuthSession> =
        withContext(ioDispatcher) {
            val normalized = email.trim().lowercase()
            when {
                normalized.isBlank() || "@" !in normalized -> {
                    return@withContext AuthResult.Failure("Enter a valid email address.")
                }

                password.length < 8 -> {
                    return@withContext AuthResult.Failure("Use at least 8 characters for your password.")
                }
            }
            val baseUrl = serverSettings.serverUrl.first()
                ?: return@withContext AuthResult.Failure("Add your server URL first.")
            try {
                api.signUpWithPassword(baseUrl, normalized, password)
                val dto = api.signInWithPassword(baseUrl, normalized, password)
                if (dto.token.isBlank() || dto.userId.isBlank()) {
                    AuthResult.Failure("Sign-up failed.")
                } else {
                    val session = AuthSession(dto.token, dto.userId, dto.email.ifBlank { normalized })
                    persistSession(session)
                    serverSettings.setLastUserEmail(session.email)
                    AuthResult.Success(session)
                }
            } catch (error: PocketBaseHttpException) {
                AuthResult.Failure(signUpErrorMessage(error))
            }
        }

    private fun signUpErrorMessage(error: PocketBaseHttpException): String =
        when {
            error.kind == PocketBaseHttpException.Kind.UNAVAILABLE -> {
                "Couldn't reach the server."
            }

            error.status == 403 || error.status == 404 -> {
                "Sign-up is closed right now. Continue with Google or ask for an invite."
            }

            error.status == 400 -> {
                "Couldn't create the account. This email may already be in use."
            }

            else -> {
                "Sign-up failed."
            }
        }

    override suspend fun restoreSession(): AuthSession? =
        withContext(ioDispatcher) {
            val token = secretStore.get(NAME_TOKEN)?.decodeToString()?.takeIf { it.isNotBlank() }
            val userId = secretStore.get(NAME_USER_ID)?.decodeToString()?.takeIf { it.isNotBlank() }
            val email = secretStore.get(NAME_EMAIL)?.decodeToString().orEmpty()
            if (token == null || userId == null) null else AuthSession(token, userId, email)
        }

    override suspend fun refreshSession(): AuthResult<AuthSession> =
        withContext(ioDispatcher) {
            val current = restoreSession() ?: return@withContext signInAgain()
            val baseUrl = serverSettings.serverUrl.first()
                ?: return@withContext AuthResult.Failure("Add your server URL first.")
            try {
                val dto = api.refresh(baseUrl, current.token)
                val next = AuthSession(
                    token = dto.token,
                    userId = dto.userId.ifBlank { current.userId },
                    email = dto.email.ifBlank { current.email },
                )
                persistSession(next)
                AuthResult.Success(next)
            } catch (error: PocketBaseHttpException) {
                when {
                    error.kind == PocketBaseHttpException.Kind.UNAVAILABLE -> {
                        AuthResult.Failure("Couldn't reach the server.")
                    }

                    error.status == 401 || error.status == 403 -> {
                        clearSession()
                        signInAgain()
                    }

                    else -> {
                        AuthResult.Failure("Couldn't refresh your session.")
                    }
                }
            }
        }

    override suspend fun requestPasswordReset(email: String): AuthResult<Unit> =
        withContext(ioDispatcher) {
            val normalized = email.trim().lowercase()
            if (normalized.isBlank() || "@" !in normalized) {
                return@withContext AuthResult.Failure("Enter the email for your account.")
            }
            val baseUrl = serverSettings.serverUrl.first()
                ?: return@withContext AuthResult.Failure("Add your server URL first.")
            try {
                api.requestPasswordReset(baseUrl, normalized)
                AuthResult.Success(Unit)
            } catch (error: PocketBaseHttpException) {
                if (error.kind == PocketBaseHttpException.Kind.UNAVAILABLE) {
                    AuthResult.Failure("Couldn't reach the server.")
                } else {
                    // Keep the response generic so account existence is never revealed.
                    AuthResult.Success(Unit)
                }
            }
        }

    override suspend fun signOut() {
        withContext(ioDispatcher) { clearSession() }
    }

    private suspend fun authenticate(
        isGoogle: Boolean,
        call: suspend (String) -> PocketBaseAuthDto,
    ): AuthResult<AuthSession> =
        withContext(ioDispatcher) {
            val baseUrl = serverSettings.serverUrl.first()
                ?: return@withContext AuthResult.Failure("Add your server URL first.")
            try {
                val dto = call(baseUrl)
                if (dto.token.isBlank() || dto.userId.isBlank()) {
                    return@withContext AuthResult.Failure("Sign-in failed.")
                }
                val session = AuthSession(dto.token, dto.userId, dto.email)
                persistSession(session)
                serverSettings.setLastUserEmail(session.email)
                AuthResult.Success(session)
            } catch (error: PocketBaseHttpException) {
                AuthResult.Failure(authErrorMessage(error, isGoogle))
            }
        }

    private fun authErrorMessage(
        error: PocketBaseHttpException,
        isGoogle: Boolean,
    ): String =
        when {
            error.kind == PocketBaseHttpException.Kind.UNAVAILABLE -> "Couldn't reach the server."
            error.status == 403 -> "Sign-up is not available for this account."
            error.status == 400 && !isGoogle -> "Email or password is incorrect."
            else -> "Sign-in failed."
        }

    private fun signInAgain(): AuthResult.Failure = AuthResult.Failure("Sign in again.", needsSignIn = true)

    private suspend fun persistSession(session: AuthSession) {
        secretStore.put(NAME_TOKEN, session.token.encodeToByteArray())
        secretStore.put(NAME_USER_ID, session.userId.encodeToByteArray())
        secretStore.put(NAME_EMAIL, session.email.encodeToByteArray())
    }

    private suspend fun clearSession() {
        secretStore.delete(NAME_TOKEN)
        secretStore.delete(NAME_USER_ID)
        secretStore.delete(NAME_EMAIL)
    }

    private companion object {
        const val NAME_TOKEN = "pb_token"
        const val NAME_USER_ID = "pb_user_id"
        const val NAME_EMAIL = "pb_email"
    }
}
