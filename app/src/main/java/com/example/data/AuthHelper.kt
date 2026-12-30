package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private val REGISTERED_SHA1_SET = setOf(
    "40:D1:74:BF:44:72:28:0B:21:34:DD:54:E1:04:10:9F:22:33:37:0D",
    "F1:9B:45:34:06:7C:AA:B4:5D:66:B1:AA:F9:CD:20:FD:73:87:26:3F",
)

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Reads the installed APK's signing SHA-1 fingerprint so we can immediately detect
 * keystore mismatches on real devices (e.g. Redmi 9C installing a GitHub Actions APK).
 */
@Suppress("DEPRECATION")
fun getInstalledSigningSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val pkgName = context.packageName
        val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            val sig = if (signingInfo?.hasMultipleSigners() == true) {
                signingInfo.apkContentsSigners.firstOrNull()
            } else {
                signingInfo?.signingCertificateHistory?.firstOrNull()
            }
            sig?.toByteArray()
        } else {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
        }
        if (certBytes == null) return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    } catch (_: Exception) {
        null
    }
}

private fun isSha1MismatchError(msg: String): Boolean =
    msg.contains("28444") ||
        msg.contains("developer", ignoreCase = true) ||
        msg.contains("config", ignoreCase = true) ||
        msg.contains("reauth", ignoreCase = true) ||
        msg.contains("caller", ignoreCase = true) ||
        msg.contains("sha", ignoreCase = true)

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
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
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private suspend fun exchangeGoogleCredential(
    credentialManager: CredentialManager,
    activity: Activity,
    request: GetCredentialRequest,
): Result<Unit> {
    val cred = credentialManager.getCredential(activity, request).credential
    return if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        Result.success(Unit)
    } else {
        Result.failure(IllegalStateException("Tipe kredensial Google tidak dikenali."))
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Tidak dapat membuka login Google tanpa konteks Activity.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Konfigurasi login Google belum ditemukan (default_web_client_id).")
        return
    }

    val installedSha1 = getInstalledSigningSha1(context)
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = clientId).build())
        .build()
    val fallbackRequest = GetCredentialRequest.Builder()
        .addCredentialOption(
            GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .setServerClientId(clientId)
                .build()
        )
        .build()

    scope.launch {
        try {
            exchangeGoogleCredential(credentialManager, activity, primaryRequest).getOrThrow()
            onAuthSuccess()
        } catch (primaryErr: CancellationException) {
            // Do not swallow coroutine cancellation
            throw primaryErr
        } catch (primaryErr: Exception) {
            val primaryMsg = when (primaryErr) {
                is GetCredentialException -> primaryErr.errorMessage?.toString().orEmpty()
                else -> primaryErr.localizedMessage.orEmpty()
            }
            Log.w("Auth", "Primary GetSignInWithGoogleOption failed ($primaryMsg); checking SHA-1 & trying fallback", primaryErr)

            // If installed APK SHA-1 does not match Firebase's registered SHA-1, explain clearly right away
            if (!installedSha1.isNullOrBlank() && REGISTERED_SHA1_SET.none { it.equals(installedSha1, ignoreCase = true) }) {
                onAuthError(
                    "Sidik jari SHA-1 APK ini berbeda dari Firebase.\n\n" +
                        "SHA-1 APK: $installedSha1\n\n" +
                        "Tambahkan SHA-1 tersebut ke Firebase Console → Project Settings → Your Android App."
                )
                return@launch
            }
            if (isSha1MismatchError(primaryMsg)) {
                onAuthError(
                    "Konfigurasi SHA-1 aplikasi belum cocok di Firebase." +
                        (installedSha1?.let { "\nSHA-1 APK: $it" } ?: "") +
                        "\n($primaryMsg)"
                )
                return@launch
            }

            // MIUI / Android 10 (Redmi 9C) often cancels GetSignInWithGoogleOption spuriously.
            // Automatically retry once with GetGoogleIdOption(filterByAuthorizedAccounts = false).
            try {
                exchangeGoogleCredential(credentialManager, activity, fallbackRequest).getOrThrow()
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (fallbackErr: GetCredentialCancellationException) {
                val fbMsg = fallbackErr.errorMessage?.toString().orEmpty()
                Log.w("Auth", "Fallback Google Sign-In also cancelled: $fbMsg", fallbackErr)
                onAuthError(
                    "Login Google belum selesai. Pastikan:\n" +
                        "• Akun $AUTHORIZED_EMAIL sudah login di Pengaturan HP → Akun Google\n" +
                        "• Tanggal & jam HP otomatis & internet stabil\n" +
                        "• Jangan tekan Kembali saat jendela pilih akun muncul"
                )
            } catch (fallbackErr: GetCredentialException) {
                val fbMsg = fallbackErr.errorMessage?.toString() ?: fallbackErr.localizedMessage ?: fallbackErr.type
                Log.e("Auth", "Fallback Google Sign-In error (${fallbackErr.type}): $fbMsg", fallbackErr)
                onAuthError(
                    if (isSha1MismatchError(fbMsg)) {
                        "Konfigurasi SHA-1 aplikasi belum cocok di Firebase." +
                            (installedSha1?.let { "\nSHA-1 APK: $it" } ?: "")
                    } else {
                        "Gagal login Google: $fbMsg"
                    }
                )
            } catch (fallbackErr: Exception) {
                Log.e("Auth", "Fallback Google Sign-In failed", fallbackErr)
                onAuthError("Gagal masuk dengan Google: ${fallbackErr.localizedMessage ?: fallbackErr.javaClass.simpleName}")
            }
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
