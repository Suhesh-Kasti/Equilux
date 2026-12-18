package com.equilux.core.domain.security

interface SecretStore {
    suspend fun put(
        name: String,
        value: ByteArray,
    )

    suspend fun get(name: String): ByteArray?

    suspend fun delete(name: String)
}
