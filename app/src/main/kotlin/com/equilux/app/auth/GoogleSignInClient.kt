package com.equilux.app.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.equilux.app.BuildConfig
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
        return try {
            val option = GetSignInWithGoogleOption
                .Builder(webClientId)
                .setNonce(nonce)
                .build()
            val request = GetCredentialRequest
                .Builder()
                .addCredentialOption(option)
                .build()
            val response = CredentialManager.create(context).getCredential(activityContext, request)
            val credential = response.credential
            val googleCredential = if (credential is GoogleIdTokenCredential) {
                credential
            } else {
                try {
                    GoogleIdTokenCredential.createFrom(credential.data)
                } catch (_: GoogleIdTokenParsingException) {
                    null
                }
            }
            if (googleCredential != null &&
                googleCredential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleSignInOutcome.Success(idToken = googleCredential.idToken, nonce = nonce)
            } else {
                GoogleSignInOutcome.Failure("Google sign-in failed.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Failure("Sign-in cancelled.")
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.Failure("No Google account is available on this phone.")
        } catch (_: GetCredentialException) {
            GoogleSignInOutcome.Failure("Google sign-in is unavailable right now.")
        }
    }

    companion object {
        internal fun createNonce(): String {
            val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }
    }
}
