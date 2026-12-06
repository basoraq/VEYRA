package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.security.MessageDigest

private const val TAG = "VeyraAuth"
private const val FIREBASE_SIGN_IN_TIMEOUT_MS = 30_000L

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

internal fun isValidWebClientId(clientId: String?): Boolean {
    val trimmed = clientId?.trim().orEmpty()
    return trimmed.isNotEmpty() &&
        trimmed.endsWith(".apps.googleusercontent.com") &&
        !trimmed.contains("YOUR_", ignoreCase = true) &&
        !trimmed.contains("PLACEHOLDER", ignoreCase = true)
}

internal fun extractGoogleIdToken(credential: Credential): String? {
    val googleCred = when {
        credential is GoogleIdTokenCredential -> credential
        credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
            GoogleIdTokenCredential.createFrom(credential.data)
        }
        else -> null
    }
    return googleCred?.idToken?.takeIf { it.isNotBlank() }
}

internal fun isConfigurationCancellation(message: String?): Boolean {
    if (message.isNullOrBlank()) return false
    val lower = message.lowercase()
    return lower.contains("[16]") ||
        lower.contains("[28444]") ||
        lower.contains("developer_error") ||
        lower.contains("reauth failed") ||
        lower.contains("temporarily blocked") ||
        lower.contains("not set up correctly")
}

internal fun mapFirebaseAuthErrorMessage(errorCode: String?, localizedMessage: String?): String {
    return when (errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Firebase Console üzerinde Google ile giriş sağlayıcısı etkin değil ($errorCode)."
        "ERROR_INVALID_CREDENTIAL" ->
            "Google kimlik doğrulama bilgisi Firebase tarafından doğrulanamadı; Web Client ID ve SHA-1 ayarlarını kontrol edin ($errorCode)."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Firebase kimlik doğrulaması sırasında ağ hatası oluştu; internet bağlantınızı kontrol edin ($errorCode)."
        "ERROR_USER_DISABLED" ->
            "Bu Google hesabı Firebase üzerinde devre dışı bırakılmış ($errorCode)."
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
            "Bu e-posta farklı bir giriş yöntemiyle kayıtlı ($errorCode)."
        else -> localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Firebase kimlik doğrulaması tamamlanamadı${errorCode?.let { " ($it)" } ?: ""}."
    }
}

internal fun mapCredentialErrorMessage(exception: Throwable): String {
    val msg = exception.message.orEmpty()
    return when {
        exception is NoCredentialException ->
            "Cihazda uygun Google hesabı bulunamadı veya bu APK imza sertifikası (SHA-1/SHA-256) Firebase projesine eklenmemiş."
        exception is GetCredentialProviderConfigurationException ->
            "Google Credential Manager yapılandırma hatası: Play Services veya SHA-1 / Web Client ID ayarlarını kontrol edin."
        exception is GetCredentialUnsupportedException ->
            "Bu cihazda Google Credential Manager desteklenmiyor veya Play Services güncel değil."
        isConfigurationCancellation(msg) ->
            "Google Play Services kimlik doğrulamayı reddetti (OAuth/SHA-1 yapılandırma hatası). Lütfen Firebase Console'daki SHA-1/SHA-256 ve Web Client ID ayarlarını doğrulayın."
        exception is GetCredentialException ->
            "Google hesap seçimi başarısız (${exception.type}): ${exception.localizedMessage ?: "Bilinmeyen hata"}"
        else ->
            exception.localizedMessage?.takeIf { it.isNotBlank() } ?: "Google ile giriş yapılamadı."
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun getAppSigningSha1Summary(context: Context): String {
    return try {
        val pm = context.packageManager
        val pkg = context.packageName
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return "none"
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return "none"
        val sha1 = MessageDigest.getInstance("SHA-1").digest(certBytes)
            .joinToString(":") { "%02X".format(it) }
        sha1
    } catch (e: Exception) {
        "unavailable(${e.javaClass.simpleName})"
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (FirebaseUser?) -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val existingUser = Firebase.auth.currentUser
    if (existingUser != null) {
        Log.i(TAG, "SilentCheck: Existing Firebase session found (uidPresent=true)")
        onAuthSuccess(existingUser)
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (e: Exception) {
        Log.w(TAG, "SilentCheck: default_web_client_id resource missing (${e.javaClass.simpleName})")
        onUnauthenticated()
        return
    }
    if (!isValidWebClientId(clientId)) {
        Log.w(TAG, "SilentCheck: default_web_client_id is invalid")
        onUnauthenticated()
        return
    }

    val hostContext: Context = context.findActivity() ?: context
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            Log.d(TAG, "SilentCheck: Checking authorized Google credentials")
            val cred = credentialManager.getCredential(hostContext, request).credential
            val token = extractGoogleIdToken(cred)
            if (token != null) {
                Log.d(TAG, "SilentCheck: ID token received, signing in to Firebase")
                val result = withContext(NonCancellable) {
                    withTimeout(FIREBASE_SIGN_IN_TIMEOUT_MS) {
                        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    }
                }
                val user = result.user ?: Firebase.auth.currentUser
                Log.i(TAG, "SilentCheck: Firebase sign-in succeeded (uidPresent=${user != null})")
                onAuthSuccess(user)
            } else {
                Log.d(TAG, "SilentCheck: Credential received without Google ID token (${cred.type})")
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Log.w(TAG, "SilentCheck: Timed out waiting for Firebase Auth")
                onUnauthenticated()
            } else {
                throw e
            }
        } catch (e: Exception) {
            Log.d(TAG, "SilentCheck: No silent session (${e.javaClass.simpleName})")
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (FirebaseUser?) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (e: Exception) {
        Log.e(TAG, "Stage 1 Failed: default_web_client_id resource not found", e)
        onAuthError("Google Giriş yapılandırması eksik: default_web_client_id bulunamadı.")
        return
    }

    if (!isValidWebClientId(clientId)) {
        Log.e(TAG, "Stage 1 Failed: Invalid default_web_client_id format")
        onAuthError("Google OAuth Web Client ID geçersiz. google-services.json dosyasını kontrol edin.")
        return
    }

    val activityContext = context.findActivity()
    if (activityContext == null) {
        Log.e(TAG, "Stage 1 Failed: Could not unwrap Activity from Context (${context.javaClass.simpleName})")
        onAuthError("Giriş ekranı başlatılamadı (Activity bağlamı bulunamadı).")
        return
    }

    val signingSha1 = getAppSigningSha1Summary(context)
    Log.i(
        TAG,
        "Stage 1 Ready: package=${context.packageName}, webClientConfigured=true, apkSha1=$signingSha1"
    )

    scope.launch {
        try {
            Log.d(TAG, "Stage 2: Launching Credential Manager account picker (GetSignInWithGoogleOption)")
            val primaryRequest = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = clientId).build())
                .build()

            val credential = try {
                credentialManager.getCredential(activityContext, primaryRequest).credential
            } catch (primaryErr: Exception) {
                if (primaryErr is NoCredentialException ||
                    primaryErr is GetCredentialUnsupportedException ||
                    primaryErr is GetCredentialProviderConfigurationException
                ) {
                    Log.w(
                        TAG,
                        "Stage 2 Fallback: Primary GetSignInWithGoogleOption failed (${primaryErr.javaClass.simpleName}: ${primaryErr.message}); retrying with GetGoogleIdOption(filterByAuthorizedAccounts=false)"
                    )
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(activityContext, fallbackRequest).credential
                } else {
                    throw primaryErr
                }
            }

            Log.d(
                TAG,
                "Stage 3: Credential selected (class=${credential.javaClass.simpleName}, type=${credential.type})"
            )
            val idToken = extractGoogleIdToken(credential)
            if (idToken == null) {
                Log.e(TAG, "Stage 3 Failed: ID Token is missing or blank for type=${credential.type}")
                onAuthError("Google hesabından geçerli kimlik doğrulama bilgisi (ID Token) alınamadı.")
                return@launch
            }
            Log.d(TAG, "Stage 3 OK: Google ID Token extracted (idTokenPresent=true)")

            Log.d(TAG, "Stage 4: Authenticating credential with FirebaseAuth.signInWithCredential")
            val authResult = withContext(NonCancellable) {
                withTimeout(FIREBASE_SIGN_IN_TIMEOUT_MS) {
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(idToken, null)
                    ).await()
                }
            }

            val firebaseUser = authResult.user ?: Firebase.auth.currentUser
            if (firebaseUser == null || firebaseUser.uid.isBlank()) {
                Log.e(TAG, "Stage 5 Failed: FirebaseAuth returned null user after signInWithCredential")
                onAuthError("Firebase oturumu oluşturulamadı. Lütfen tekrar deneyin.")
                return@launch
            }

            Log.i(
                TAG,
                "Stage 5 OK: Firebase Auth completed (uidPresent=true, providers=${firebaseUser.providerData.size})"
            )
            onAuthSuccess(firebaseUser)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Stage 2 Cancelled/Interrupted: ${e.message}", e)
            if (isConfigurationCancellation(e.message)) {
                onAuthError(mapCredentialErrorMessage(e))
            } else {
                onAuthCancelled()
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Stage 4 Timeout: Firebase Auth did not respond within ${FIREBASE_SIGN_IN_TIMEOUT_MS}ms", e)
            onAuthError("Firebase kimlik doğrulaması zaman aşımına uğradı. İnternet bağlantınızı kontrol edip tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.e(TAG, "Stage 4/5 FirebaseAuthException: code=${e.errorCode}, msg=${e.message}", e)
            onAuthError(mapFirebaseAuthErrorMessage(e.errorCode, e.localizedMessage))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Stage 2 GetCredentialException: type=${e.type}, msg=${e.message}", e)
            onAuthError(mapCredentialErrorMessage(e))
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed unexpectedly (${e.javaClass.simpleName})", e)
            onAuthError(mapCredentialErrorMessage(e))
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
