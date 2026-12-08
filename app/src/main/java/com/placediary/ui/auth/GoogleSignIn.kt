package com.placediary.ui.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.placediary.BuildConfig
import java.security.MessageDigest
import java.util.UUID

class GoogleToken(val idToken: String, val rawNonce: String)

sealed interface GoogleSignInResult {
    data class Success(val token: GoogleToken) : GoogleSignInResult
    data class Cancelled(val detail: String?) : GoogleSignInResult
    data class Failure(val message: String) : GoogleSignInResult
}

/** Lấy Google ID token bằng Credential Manager. [context] phải là Activity để hiện được hộp chọn tài khoản. */
suspend fun requestGoogleToken(context: Context): GoogleSignInResult {
    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
        return GoogleSignInResult.Failure("Ứng dụng chưa được cấu hình đăng nhập Google.")
    }
    val rawNonce = UUID.randomUUID().toString()
    val hashedNonce = MessageDigest.getInstance("SHA-256")
        .digest(rawNonce.toByteArray())
        .joinToString("") { "%02x".format(it) }
    val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID)
        .setNonce(hashedNonce)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            GoogleSignInResult.Success(GoogleToken(google.idToken, rawNonce))
        } else {
            GoogleSignInResult.Failure("Không lấy được tài khoản Google.")
        }
    } catch (e: GetCredentialCancellationException) {
        GoogleSignInResult.Cancelled(e.message)
    } catch (e: androidx.credentials.exceptions.GetCredentialException) {
        val detail = "${e.type.substringAfterLast('.')}: ${e.message?.take(140)}"
        GoogleSignInResult.Failure("Không thể đăng nhập bằng Google. Vui lòng kiểm tra kết nối mạng và thử lại.\n($detail)")
    }
}
