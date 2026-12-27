package com.equilux.app.feature.account

import android.content.Context
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equilux.app.profile.ProfilePhotoStore
import com.equilux.core.domain.account.AuthRepository
import com.equilux.core.domain.account.AuthResult
import com.equilux.core.domain.account.AuthSession
import com.equilux.core.domain.account.OnboardingRepository
import com.equilux.core.domain.account.ServerSettingsRepository
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.sync.SyncEngine
import com.equilux.core.domain.sync.SyncResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AccountViewModel
    @Inject
    constructor(
        private val authRepository: AuthRepository,
        private val serverSettings: ServerSettingsRepository,
        private val onboardingRepository: OnboardingRepository,
        private val profileRepository: ProfileRepository,
        private val syncEngine: SyncEngine,
        @ApplicationContext private val appContext: Context,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AccountUiState())
        val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                if (serverSettings.serverUrl.first().isNullOrBlank()) {
                    runCatching { serverSettings.setServerUrl(DEFAULT_SERVER_URL) }
                }
                val dismissed = onboardingRepository.welcomeDismissed.first()
                val done = onboardingRepository.onboardingDone.first()
                val session = authRepository.restoreSession()
                val url = serverSettings.serverUrl.first() ?: DEFAULT_SERVER_URL
                _uiState.value = _uiState.value.copy(
                    initialized = true,
                    welcomeDismissed = dismissed,
                    onboardingDone = done,
                    signedIn = session != null,
                    email = session?.email,
                    serverUrl = url,
                )
            }
            viewModelScope.launch {
                onboardingRepository.welcomeDismissed.collect { dismissed ->
                    _uiState.value = _uiState.value.copy(welcomeDismissed = dismissed)
                }
            }
            viewModelScope.launch {
                onboardingRepository.onboardingDone.collect { done ->
                    _uiState.value = _uiState.value.copy(onboardingDone = done)
                }
            }
            viewModelScope.launch {
                serverSettings.serverUrl.collect { url ->
                    if (!url.isNullOrBlank()) _uiState.value = _uiState.value.copy(serverUrl = url)
                }
            }
        }

        fun signInWithPassword(
            email: String,
            password: String,
        ) {
            if (_uiState.value.busy) return
            if (email.isBlank() || password.isBlank()) {
                _uiState.value = _uiState.value.copy(error = "Enter your email and password.", notice = null)
                return
            }
            authenticate { authRepository.signInWithPassword(email, password) }
        }

        fun signInWithGoogle(
            idToken: String,
            nonce: String,
        ) {
            if (_uiState.value.busy) return
            val picture = extractGooglePicture(idToken)
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(busy = true, error = null, notice = null)
                when (val result = authRepository.signInWithGoogle(idToken, nonce)) {
                    is AuthResult.Success -> {
                        if (picture != null) {
                            ProfilePhotoStore.saveGooglePhotoUrl(appContext, picture)
                            runCatching { ProfilePhotoStore.downloadGooglePhoto(appContext, picture) }
                        }
                        finishSignIn(result.value)
                    }

                    is AuthResult.Failure -> {
                        _uiState.value = _uiState.value.copy(busy = false, error = result.message)
                    }
                }
            }
        }

        private fun extractGooglePicture(idToken: String): String? =
            idToken
                .split(".")
                .takeIf { it.size >= 2 }
                ?.get(1)
                ?.let { part ->
                    runCatching {
                        val bytes = Base64.decode(part, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
                        val payload = String(bytes, Charsets.UTF_8)
                        org.json
                            .JSONObject(payload)
                            .optString("picture")
                            .takeIf { it.startsWith("https://") }
                    }.getOrNull()
                }

        fun signUpWithPassword(
            email: String,
            password: String,
            confirmPassword: String,
        ) {
            if (_uiState.value.busy) return
            val problem = when {
                email.isBlank() || "@" !in email -> "Enter a valid email address."
                password.length < 8 -> "Use at least 8 characters for your password."
                password != confirmPassword -> "Passwords do not match."
                else -> null
            }
            if (problem != null) {
                _uiState.value = _uiState.value.copy(error = problem, notice = null)
                return
            }
            authenticate { authRepository.signUpWithPassword(email, password) }
        }

        fun requestPasswordReset(email: String) {
            if (_uiState.value.busy) return
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(busy = true, error = null, notice = null)
                when (val result = authRepository.requestPasswordReset(email)) {
                    is AuthResult.Success -> {
                        _uiState.value = _uiState.value.copy(busy = false, notice = AccountNotice.RESET_SENT)
                    }

                    is AuthResult.Failure -> {
                        _uiState.value = _uiState.value.copy(busy = false, error = result.message, notice = null)
                    }
                }
            }
        }

        fun continueOffline() {
            viewModelScope.launch {
                onboardingRepository.setWelcomeDismissed(true)
                _uiState.value = _uiState.value.copy(welcomeDismissed = true, error = null, notice = null)
            }
        }

        fun openAuth() {
            viewModelScope.launch {
                onboardingRepository.setWelcomeDismissed(false)
                _uiState.value = _uiState.value.copy(
                    welcomeDismissed = false,
                    error = null,
                    notice = null,
                    syncMessage = null,
                )
            }
        }

        fun signOut() {
            viewModelScope.launch {
                authRepository.signOut()
                com.equilux.app.feature.settings.ChatSync
                    .reset(appContext)
                _uiState.value = _uiState.value.copy(
                    signedIn = false,
                    email = null,
                    syncing = false,
                    error = null,
                    notice = null,
                    syncMessage = null,
                )
            }
        }

        fun syncNow() {
            if (_uiState.value.syncing || !_uiState.value.signedIn) return
            viewModelScope.launch { runSync(showNotice = true) }
        }

        fun updateServerUrl(raw: String) {
            viewModelScope.launch {
                try {
                    val normalized = serverSettings.setServerUrl(raw)
                    _uiState.value = _uiState.value.copy(
                        serverUrl = normalized,
                        error = null,
                        notice = AccountNotice.SERVER_UPDATED,
                    )
                } catch (error: IllegalArgumentException) {
                    _uiState.value = _uiState.value.copy(
                        error = error.message ?: "Enter an https server URL.",
                        notice = null,
                    )
                }
            }
        }

        fun showError(message: String) {
            _uiState.value = _uiState.value.copy(error = message, notice = null)
        }

        fun clearFeedback() {
            _uiState.value = _uiState.value.copy(error = null, notice = null)
        }

        private fun authenticate(call: suspend () -> AuthResult<AuthSession>) {
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(busy = true, error = null, notice = null)
                when (val result = call()) {
                    is AuthResult.Success -> {
                        finishSignIn(result.value)
                    }

                    is AuthResult.Failure -> {
                        _uiState.value = _uiState.value.copy(busy = false, error = result.message)
                    }
                }
            }
        }

        private suspend fun finishSignIn(session: AuthSession) {
            serverSettings.setLastUserEmail(session.email)
            _uiState.value = _uiState.value.copy(
                signedIn = true,
                email = session.email,
                syncing = true,
                error = null,
                notice = null,
            )
            runSync(showNotice = false)
        }

        private suspend fun runSync(showNotice: Boolean) {
            _uiState.value = _uiState.value.copy(syncing = true, error = null)
            val result = runCatching { syncEngine.sync() }
                .getOrElse { SyncResult.Failed(it.message ?: "Sync failed.") }
            when (result) {
                is SyncResult.Synced -> {
                    onboardingRepository.setWelcomeDismissed(true)
                    if (profileRepository.getProfile() != null) {
                        onboardingRepository.setOnboardingDone(true)
                    }
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        syncing = false,
                        welcomeDismissed = true,
                        notice = if (showNotice) AccountNotice.SYNC_DONE else null,
                        syncMessage = null,
                    )
                }

                SyncResult.NeedsSignIn -> {
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        syncing = false,
                        signedIn = false,
                        email = null,
                        welcomeDismissed = false,
                        error = "Sign in again.",
                    )
                }

                is SyncResult.Failed -> {
                    onboardingRepository.setWelcomeDismissed(true)
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        syncing = false,
                        welcomeDismissed = true,
                        syncMessage = result.message,
                    )
                }
            }
        }

        companion object {
            fun AccountUiState.toSummary(): AccountSummary =
                AccountSummary(
                    signedIn = signedIn,
                    email = email,
                    serverUrl = serverUrl,
                    syncing = syncing,
                )
        }
    }
