package com.equilux.app.feature.account

import com.equilux.core.domain.preferences.CompanionStyle

const val DEFAULT_SERVER_URL: String = "https://equilux.suhesh.com.np"

enum class AuthMode { SIGN_IN, SIGN_UP }

enum class AccountNotice {
    RESET_SENT,
    SYNC_DONE,
    SERVER_UPDATED,
}

data class AccountUiState(
    val initialized: Boolean = false,
    val signedIn: Boolean = false,
    val email: String? = null,
    val serverUrl: String = DEFAULT_SERVER_URL,
    val welcomeDismissed: Boolean = false,
    val onboardingDone: Boolean = false,
    val busy: Boolean = false,
    val syncing: Boolean = false,
    val notice: AccountNotice? = null,
    val error: String? = null,
    val syncMessage: String? = null,
)

data class AccountSummary(
    val signedIn: Boolean,
    val email: String?,
    val serverUrl: String,
    val syncing: Boolean,
)

data class WelcomeAppearance(
    val companionName: String,
    val companionStyle: CompanionStyle,
    val companionBeard: Boolean = true,
)
