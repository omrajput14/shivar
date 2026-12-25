package com.shivar.krishimitra.core.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.shivar.krishimitra.BuildConfig
import com.shivar.krishimitra.core.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.io.IOException

class ShivarAuthException(
    val kind: AuthFailureKind,
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Manages Firebase Authentication + Android Credential Manager Google Sign-In.
 *
 * Safely degrades to `isFirebaseConfigured = false` when `google-services.json`
 * has not been placed yet so local/CI builds remain clean and never crash on startup.
 */
class ShivarAuthManager(context: Context) {
    private val appContext = context.applicationContext
    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val auth: FirebaseAuth? = runCatching {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        if (FirebaseApp.getApps(appContext).isNotEmpty()) Firebase.auth else null
    }.getOrNull()

    val isFirebaseConfigured: Boolean
        get() = auth != null && resolveWebClientId().isNotBlank()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val current = firebaseAuth.currentUser
        _authState.value = if (current != null) {
            AuthState.SignedIn(current.toShivarUser())
        } else {
            AuthState.SignedOut
        }
    }

    init {
        if (auth != null) {
            val current = auth.currentUser
            _authState.value = if (current != null) {
                AuthState.SignedIn(current.toShivarUser())
            } else {
                AuthState.SignedOut
            }
            auth.addAuthStateListener(authStateListener)
        } else {
            _authState.value = AuthState.SignedOut
        }
    }

    fun resolveWebClientId(): String {
        val resId = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName,
        )
        if (resId != 0) {
            val fromRes = runCatching { appContext.getString(resId) }.getOrNull().orEmpty().trim()
            if (fromRes.isNotBlank()) return fromRes
        }
        return BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
    }

    suspend fun signInWithGoogle(
        activityContext: Context,
        lang: AppLanguage,
    ): Result<ShivarUser> {
        val firebaseAuth = auth
        val webClientId = resolveWebClientId()
        if (firebaseAuth == null || webClientId.isBlank()) {
            return Result.failure(
                ShivarAuthException(
                    kind = AuthFailureKind.NOT_CONFIGURED,
                    message = AuthErrorMapper.localizedMessage(AuthFailureKind.NOT_CONFIGURED, lang),
                ),
            )
        }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()

            val response = credentialManager.getCredential(
                context = activityContext,
                request = request,
            )

            val credential = response.credential
            val isGoogleId = credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            if (!isGoogleId) {
                return Result.failure(
                    ShivarAuthException(
                        kind = AuthFailureKind.UNKNOWN,
                        message = AuthErrorMapper.localizedMessage(AuthFailureKind.UNKNOWN, lang),
                    ),
                )
            }

            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = firebaseAuth.signInWithCredential(firebaseCred).await()
            val user = authResult.user?.toShivarUser()
                ?: return Result.failure(
                    ShivarAuthException(
                        kind = AuthFailureKind.UNKNOWN,
                        message = AuthErrorMapper.localizedMessage(AuthFailureKind.UNKNOWN, lang),
                    ),
                )
            _authState.value = AuthState.SignedIn(user)
            Result.success(user)
        } catch (e: GetCredentialCancellationException) {
            Result.failure(
                ShivarAuthException(
                    kind = AuthFailureKind.CANCELLED,
                    message = AuthErrorMapper.localizedMessage(AuthFailureKind.CANCELLED, lang),
                    cause = e,
                ),
            )
        } catch (e: NoCredentialException) {
            Result.failure(
                ShivarAuthException(
                    kind = AuthFailureKind.NO_GOOGLE_ACCOUNT,
                    message = AuthErrorMapper.localizedMessage(AuthFailureKind.NO_GOOGLE_ACCOUNT, lang),
                    cause = e,
                ),
            )
        } catch (e: FirebaseNetworkException) {
            Result.failure(
                ShivarAuthException(
                    kind = AuthFailureKind.NETWORK,
                    message = AuthErrorMapper.localizedMessage(AuthFailureKind.NETWORK, lang),
                    cause = e,
                ),
            )
        } catch (e: IOException) {
            Result.failure(
                ShivarAuthException(
                    kind = AuthFailureKind.NETWORK,
                    message = AuthErrorMapper.localizedMessage(AuthFailureKind.NETWORK, lang),
                    cause = e,
                ),
            )
        } catch (e: GetCredentialException) {
            Result.failure(
                ShivarAuthException(
                    kind = AuthFailureKind.UNKNOWN,
                    message = AuthErrorMapper.localizedMessage(AuthFailureKind.UNKNOWN, lang),
                    cause = e,
                ),
            )
        } catch (e: Exception) {
            Result.failure(
                ShivarAuthException(
                    kind = AuthFailureKind.UNKNOWN,
                    message = AuthErrorMapper.localizedMessage(AuthFailureKind.UNKNOWN, lang),
                    cause = e,
                ),
            )
        }
    }

    suspend fun signOut(activityContext: Context) {
        runCatching { auth?.signOut() }
        runCatching {
            CredentialManager.create(activityContext)
                .clearCredentialState(ClearCredentialStateRequest())
        }
        _authState.value = AuthState.SignedOut
    }

    private fun FirebaseUser.toShivarUser(): ShivarUser = ShivarUser(
        uid = uid,
        displayName = displayName.orEmpty(),
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString(),
    )
}
