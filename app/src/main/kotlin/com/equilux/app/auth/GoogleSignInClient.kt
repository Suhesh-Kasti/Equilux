package com.equilux.app.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialOption
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.equilux.app.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.SecureRandom
import java.util.Base64

sealed interface GoogleSignInOutcome {
    data class Success(
        val idToken: String,
        val nonce: String,
    ) : GoogleSignInOutcome

    data class Failure(
        val message: String,
    ) : GoogleSignInOutcome
}

class GoogleSignInClient(
    private val context: Context,
    private val webClientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID,
) {
    suspend fun signIn(activityContext: Context): GoogleSignInOutcome {
        if (webClientId.isBlank()) return GoogleSignInOutcome.Failure("Google sign-in is not configured.")
        val nonce = createNonce()
        val manager = CredentialManager.create(context)
        val accountPicker = GetGoogleIdOption
            .Builder()
            .setServerClientId(webClientId)
            .setNonce(nonce)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()
        return try {
            val credential = requestCredential(manager, activityContext, accountPicker)
            credential.toOutcome(nonce)
        } catch (cancel: GetCredentialCancellationException) {
            Log.w(TAG, "Google account picker cancelled: type=${cancel.type}")
            GoogleSignInOutcome.Failure("Google sign-in was cancelled before an account was returned.")
        } catch (error: GetCredentialException) {
            Log.w(TAG, "Google account picker failed: type=${error.type} message=${error.message}")
            fallbackButtonFlow(manager, activityContext, nonce, error)
        }
    }

    private suspend fun fallbackButtonFlow(
        manager: CredentialManager,
        activityContext: Context,
        nonce: String,
        firstError: GetCredentialException,
    ): GoogleSignInOutcome {
        if (firstError is NoCredentialException) {
            return GoogleSignInOutcome.Failure("No Google account is available on this phone.")
        }
        val buttonOption = GetSignInWithGoogleOption
            .Builder(webClientId)
            .setNonce(nonce)
            .build()
        return try {
            requestCredential(manager, activityContext, buttonOption).toOutcome(nonce)
        } catch (cancel: GetCredentialCancellationException) {
            Log.w(TAG, "Google sign-in flow cancelled: type=${cancel.type}")
            GoogleSignInOutcome.Failure("Google sign-in was cancelled before an account was returned.")
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.Failure("No Google account is available on this phone.")
        } catch (error: GetCredentialException) {
            Log.w(TAG, "Google sign-in failed: type=${error.type} message=${error.message}")
            GoogleSignInOutcome.Failure("Google sign-in is unavailable right now.")
        }
    }

    private suspend fun requestCredential(
        manager: CredentialManager,
        activityContext: Context,
        option: CredentialOption,
    ) = manager
        .getCredential(
            context = activityContext,
            request = GetCredentialRequest.Builder().addCredentialOption(option).build(),
        ).credential

    private fun androidx.credentials.Credential.toOutcome(nonce: String): GoogleSignInOutcome {
        val googleCredential = if (this is GoogleIdTokenCredential) {
            this
        } else {
            try {
                GoogleIdTokenCredential.createFrom(data)
            } catch (_: GoogleIdTokenParsingException) {
                null
            }
        }
        return if (googleCredential != null &&
            googleCredential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            GoogleSignInOutcome.Success(idToken = googleCredential.idToken, nonce = nonce)
        } else {
            GoogleSignInOutcome.Failure("Google sign-in failed.")
        }
    }

    companion object {
        private const val TAG = "EquiluxGoogleSignIn"

        internal fun createNonce(): String {
            val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }
    }
}
