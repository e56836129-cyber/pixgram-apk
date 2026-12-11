package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class AuthErrorResult(
    val message: String,
    val isAccountDisabled: Boolean = false,
    val isSessionExpired: Boolean = false,
    val isNoAccountsFound: Boolean = false
)

object AuthManager {
    private const val TAG = "Auth"

    const val ACCOUNT_DISABLED_MESSAGE =
        "Your account has been disabled for violating our terms. Learn how you may be able to restore your account."

    const val SESSION_EXPIRED_TITLE = "Session Expired"
    const val SESSION_EXPIRED_MESSAGE = "Please log in again."

    const val NO_ACCOUNTS_FOUND_MESSAGE =
        "No accounts found on this device. Add a Google account in device Settings, create a Pixgram account, or try again."

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun launchAddGoogleAccountSettings(context: Context): Boolean {
        val addAccountIntent = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
            putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val candidates = listOf(
            addAccountIntent,
            Intent(Settings.ACTION_ADD_ACCOUNT).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Settings.ACTION_SYNC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        for (intent in candidates) {
            val resolved = runCatching {
                intent.resolveActivity(context.packageManager)
            }.getOrNull()
            if (resolved != null) {
                val started = runCatching { context.startActivity(intent) }.isSuccess
                if (started) return true
            }
        }
        return false
    }

    internal fun isNoCredentialError(throwable: Throwable?): Boolean {
        var current = throwable
        var depth = 0
        while (current != null && depth < 8) {
            if (current is NoCredentialException) return true
            val msg = (current.localizedMessage ?: current.message ?: "").lowercase()
            if (msg.contains("no accounts found") ||
                msg.contains("no account found") ||
                msg.contains("no credentials available") ||
                msg.contains("cannot find a matching credential") ||
                msg.contains("no_credential")
            ) {
                return true
            }
            current = current.cause
            depth += 1
        }
        return false
    }

    internal fun isAccountDisabledError(throwable: Throwable?): Boolean {
        var current = throwable
        var depth = 0
        while (current != null && depth < 8) {
            if (current is FirebaseAuthInvalidUserException &&
                current.errorCode.equals("ERROR_USER_DISABLED", ignoreCase = true)
            ) {
                return true
            }
            val msg = (current.localizedMessage ?: current.message ?: "").lowercase()
            if (msg.contains("error_user_disabled") ||
                msg.contains("user_disabled") ||
                msg.contains("account has been disabled") ||
                msg.contains("disabled for violating") ||
                msg.contains("violating our terms") ||
                msg.contains("account is disabled") ||
                msg.contains("account disabled") ||
                msg.contains("we suspended your account") ||
                msg.contains("account has been suspended") ||
                msg.contains("account is suspended") ||
                msg.contains("permanently disabled") ||
                msg.contains("community guidelines")
            ) {
                return true
            }
            current = current.cause
            depth += 1
        }
        return false
    }

    internal fun isSessionExpiredError(throwable: Throwable?): Boolean {
        if (throwable == null || isAccountDisabledError(throwable)) return false
        var current = throwable
        var depth = 0
        while (current != null && depth < 8) {
            if (current is FirebaseAuthException) {
                val code = current.errorCode.uppercase()
                if (code == "ERROR_USER_TOKEN_EXPIRED" ||
                    code == "ERROR_INVALID_USER_TOKEN" ||
                    code == "ERROR_REQUIRES_RECENT_LOGIN" ||
                    code == "ERROR_SESSION_EXPIRED" ||
                    code == "ERROR_USER_NOT_FOUND"
                ) {
                    return true
                }
            }
            if (current is FirebaseFirestoreException &&
                current.code == FirebaseFirestoreException.Code.UNAUTHENTICATED
            ) {
                return true
            }
            val msg = (current.localizedMessage ?: current.message ?: "").lowercase()
            if (msg.contains("session expired") ||
                msg.contains("session has expired") ||
                msg.contains("please log in again") ||
                msg.contains("error_user_token_expired") ||
                msg.contains("user_token_expired") ||
                msg.contains("error_invalid_user_token") ||
                msg.contains("invalid_user_token") ||
                msg.contains("token expired") ||
                msg.contains("token has expired") ||
                msg.contains("requires recent login") ||
                msg.contains("error_requires_recent_login") ||
                msg.contains("credential is no longer valid") ||
                msg.contains("unauthenticated")
            ) {
                return true
            }
            current = current.cause
            depth += 1
        }
        return false
    }

    internal fun classifySignInError(throwable: Throwable): AuthErrorResult {
        if (isAccountDisabledError(throwable)) {
            return AuthErrorResult(
                message = ACCOUNT_DISABLED_MESSAGE,
                isAccountDisabled = true
            )
        }
        if (isSessionExpiredError(throwable)) {
            return AuthErrorResult(
                message = SESSION_EXPIRED_MESSAGE,
                isSessionExpired = true
            )
        }
        if (isNoCredentialError(throwable)) {
            return AuthErrorResult(
                message = NO_ACCOUNTS_FOUND_MESSAGE,
                isNoAccountsFound = true
            )
        }
        val raw = throwable.localizedMessage?.trim().orEmpty()
        val message = when {
            throwable is FirebaseNetworkException || raw.contains("network", ignoreCase = true) ->
                "Network error while signing in with Google. Check your connection and please try again."
            raw.contains("Something went wrong", ignoreCase = true) ||
                raw.contains("reauth", ignoreCase = true) ||
                raw.contains("40039", ignoreCase = true) ||
                raw.contains("16:", ignoreCase = true) ->
                "Google Sign-In hit a temporary account error. Please try again or open Google Account Help."
            raw.isNotEmpty() -> raw
            else -> "Something went wrong signing in with Google. Please try again."
        }
        return AuthErrorResult(message = message, isAccountDisabled = false)
    }

    internal fun formatSignInError(throwable: Throwable): String {
        return classifySignInError(throwable).message
    }

    suspend fun verifyActiveSessionNotDisabled(
        auth: FirebaseAuth,
        onAccountDisabled: (String) -> Unit
    ) {
        verifyActiveSessionStatus(
            auth = auth,
            onAccountDisabled = onAccountDisabled,
            onSessionExpired = {}
        )
    }

    suspend fun verifyActiveSessionStatus(
        auth: FirebaseAuth,
        onAccountDisabled: (String) -> Unit,
        onSessionExpired: (String) -> Unit
    ) {
        val user = runCatching { auth.currentUser }.getOrNull() ?: return
        try {
            user.reload().await()
            user.getIdToken(false).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            when {
                isAccountDisabledError(t) -> {
                    Log.w(TAG, "Active Firebase user account is disabled; signing out safely", t)
                    runCatching { auth.signOut() }
                    onAccountDisabled(ACCOUNT_DISABLED_MESSAGE)
                }
                isSessionExpiredError(t) -> {
                    Log.w(TAG, "Active Firebase session expired; signing out safely", t)
                    runCatching { auth.signOut() }
                    onSessionExpired(SESSION_EXPIRED_MESSAGE)
                }
            }
        }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager?,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope,
        onAccountDisabled: (String) -> Unit = {}
    ) {
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (currentUser != null) {
            onAuthSuccess()
            return
        }
        if (credentialManager == null) {
            onUnauthenticated()
            return
        }
        val activityOrContext = context.findActivity() ?: context
        val request = try {
            val clientId = context.getString(R.string.default_web_client_id)
            if (clientId.isBlank()) {
                onUnauthenticated()
                return
            }
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()

            GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
        } catch (t: Throwable) {
            Log.w(TAG, "Auto sign-in setup skipped", t)
            onUnauthenticated()
            return
        }

        scope.launch {
            try {
                val result = credentialManager.getCredential(activityOrContext, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    Firebase.auth.signInWithCredential(authCredential).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: NoCredentialException) {
                onUnauthenticated()
            } catch (t: Throwable) {
                Log.w(TAG, "Auto sign-in unavailable", t)
                if (isAccountDisabledError(t)) {
                    runCatching { Firebase.auth.signOut() }
                    onAccountDisabled(ACCOUNT_DISABLED_MESSAGE)
                }
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager?,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {},
        onAccountDisabled: (String) -> Unit = {},
        onNoAccountsFound: () -> Unit = {}
    ) {
        if (credentialManager == null) {
            onAuthError("Google Sign-In is unavailable on this device. Please create a Pixgram account or check Google Play services.")
            return
        }

        val activity = context.findActivity()
        if (activity == null) {
            onAuthError("Unable to launch Google Sign-In from non-Activity context")
            return
        }

        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to read default_web_client_id", t)
            onAuthError(formatSignInError(t))
            return
        }
        if (clientId.isBlank()) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id is empty")
            return
        }

        val primaryRequest = try {
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize GetSignInWithGoogleOption request", t)
            null
        }

        val fallbackRequest = try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()
            GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize GetGoogleIdOption request", t)
            null
        }

        if (primaryRequest == null && fallbackRequest == null) {
            onAuthError("Google Sign-In is unavailable on this device.")
            return
        }

        scope.launch {
            try {
                val result = if (primaryRequest != null) {
                    try {
                        credentialManager.getCredential(activity, primaryRequest)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (cancel: GetCredentialCancellationException) {
                        throw cancel
                    } catch (primaryError: GetCredentialException) {
                        if (fallbackRequest != null) {
                            Log.w(TAG, "Primary Google Sign-In sheet failed; trying Credential Manager Google ID fallback", primaryError)
                            credentialManager.getCredential(activity, fallbackRequest)
                        } else {
                            throw primaryError
                        }
                    }
                } else {
                    credentialManager.getCredential(activity, checkNotNull(fallbackRequest))
                }

                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    Firebase.auth.signInWithCredential(authCredential).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected credential type. Please try again.")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (t: Throwable) {
                Log.e(TAG, "Google Sign-In failed", t)
                val classified = classifySignInError(t)
                if (classified.isAccountDisabled) {
                    runCatching { Firebase.auth.signOut() }
                    onAccountDisabled(classified.message)
                } else if (classified.isNoAccountsFound) {
                    onNoAccountsFound()
                }
                onAuthError(classified.message)
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager?,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager?.clearCredentialState(ClearCredentialStateRequest())
                } catch (t: Throwable) {
                    Log.w(TAG, "Failed to clear credential state: ${t.message}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                        .onFailure { e -> Log.w(TAG, "Failed to sign out FirebaseAuth", e) }
                    onSignOutComplete()
                }
            }
        }
    }
}
