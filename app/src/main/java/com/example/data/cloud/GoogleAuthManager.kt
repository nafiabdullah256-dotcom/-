package com.example.data.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Unwrap ContextWrapper (e.g., Compose AlertDialog / ModalBottomSheet ContextThemeWrapper) to host Activity.
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface GoogleSignInResult {
    data class Success(val user: AuthUserInfo) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Error(val kind: SyncErrorKind, val message: String) : GoogleSignInResult
}

object GoogleAuthManager {

    private const val TAG = "Auth"

    fun currentUserInfo(auth: FirebaseAuth = Firebase.auth): AuthUserInfo? {
        return auth.currentUser?.toAuthUserInfo()
    }

    fun observeAuthState(auth: FirebaseAuth = Firebase.auth): Flow<AuthUserInfo?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toAuthUserInfo())
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * Interactive Google Sign-In using Jetpack Credential Manager with GetSignInWithGoogleOption.
     * Single credential option per GetCredentialRequest for API 36 bottom-sheet responsiveness.
     */
    suspend fun signInInteractive(
        context: Context,
        auth: FirebaseAuth = Firebase.auth
    ): GoogleSignInResult {
        val activity = context.findActivity() ?: return GoogleSignInResult.Error(
            SyncErrorKind.AUTH_FAILED,
            "Unable to launch Google Sign-In without an Activity context."
        )
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return GoogleSignInResult.Error(
                SyncErrorKind.AUTH_CONFIG_MISSING,
                "Google Sign-In configuration missing: default_web_client_id not found."
            )
        }

        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val response = credentialManager.getCredential(activity, request)
            val cred = response.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user?.toAuthUserInfo()
                if (user != null) {
                    GoogleSignInResult.Success(user)
                } else {
                    GoogleSignInResult.Error(SyncErrorKind.AUTH_FAILED, "Sign-in succeeded without a user account.")
                }
            } else {
                GoogleSignInResult.Error(SyncErrorKind.AUTH_FAILED, "Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            GoogleSignInResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            GoogleSignInResult.Error(
                SyncErrorKind.AUTH_FAILED,
                e.localizedMessage ?: "Google Sign-In failed."
            )
        }
    }

    /**
     * Silent auto sign-in using GetGoogleIdOption in a dedicated single-option request.
     * Used only when no user is signed in and the user previously authorized this app.
     */
    suspend fun attemptSilentSignIn(
        context: Context,
        auth: FirebaseAuth = Firebase.auth
    ): AuthUserInfo? {
        auth.currentUser?.let { return it.toAuthUserInfo() }
        val activity = context.findActivity() ?: return null
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return null
        }

        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                result.user?.toAuthUserInfo()
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Clears Credential Manager state and signs out from Firebase Auth inside NonCancellable
     * so UI unmount cannot interrupt session teardown.
     */
    suspend fun signOut(
        context: Context,
        auth: FirebaseAuth = Firebase.auth,
        beforeSignOut: suspend () -> Unit = {}
    ) {
        withContext(NonCancellable) {
            try {
                beforeSignOut()
            } catch (e: Exception) {
                Log.w(TAG, "Cleanup before sign-out failed: ${e.message}")
            }
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    private fun FirebaseUser.toAuthUserInfo(): AuthUserInfo = AuthUserInfo(
        uid = uid,
        displayName = displayName.orEmpty(),
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString()
    )
}
