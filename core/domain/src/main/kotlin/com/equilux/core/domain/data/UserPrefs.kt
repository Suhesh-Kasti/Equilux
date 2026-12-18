package com.equilux.core.domain.data

import kotlinx.coroutines.flow.Flow

data class UserPrefs(
    val id: String,
    val prefsJson: String,
    val clientUpdated: Long = 0L,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
    val serverUpdated: String? = null,
)

interface UserPrefsRepository {
    fun observePrefs(): Flow<UserPrefs?>

    suspend fun getPrefs(): UserPrefs?

    suspend fun savePrefs(prefs: UserPrefs): UserPrefs

    suspend fun deletePrefs(id: String)
}
