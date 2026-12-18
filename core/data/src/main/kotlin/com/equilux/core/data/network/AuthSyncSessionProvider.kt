package com.equilux.core.data.network

import com.equilux.core.domain.account.AuthRepository
import com.equilux.core.domain.account.AuthResult
import com.equilux.core.domain.sync.SyncSessionProvider

class AuthSyncSessionProvider(
    private val authRepository: AuthRepository,
) : SyncSessionProvider {
    override suspend fun currentToken(): String? = authRepository.restoreSession()?.token

    override suspend fun currentUserId(): String? = authRepository.restoreSession()?.userId

    override suspend fun refreshToken(): String? =
        when (val result = authRepository.refreshSession()) {
            is AuthResult.Success -> result.value.token
            is AuthResult.Failure -> null
        }
}
