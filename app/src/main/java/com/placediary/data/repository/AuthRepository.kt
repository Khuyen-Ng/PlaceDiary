package com.placediary.data.repository

import com.placediary.data.PhotoStorage
import com.placediary.data.SessionStore
import com.placediary.data.local.AppDatabase
import com.placediary.data.remote.RemoteDataSource
import com.placediary.data.remote.SupabaseProvider
import com.placediary.data.safeCall
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

sealed interface AuthState {
    data object SignedOut : AuthState
    data class SignedIn(val userId: String) : AuthState
}

/**
 * Đăng nhập Google qua Supabase Auth. Mã người dùng được nhớ trên máy
 * để app vẫn dùng được khi mất mạng.
 */
class AuthRepository(
    private val provider: SupabaseProvider,
    private val remote: RemoteDataSource,
    private val session: SessionStore,
    private val db: AppDatabase,
    private val photoStorage: PhotoStorage,
) {
    val state: Flow<AuthState> = session.userId.map { id ->
        if (id == null) AuthState.SignedOut else AuthState.SignedIn(id)
    }

    suspend fun currentUserId(): String? = session.currentUserId()

    suspend fun signInWithGoogle(idToken: String, rawNonce: String): Result<Unit> = safeCall {
        val auth = provider.client.auth
        auth.signInWith(IDToken) {
            this.idToken = idToken
            this.provider = Google
            this.nonce = rawNonce
        }
        val user = auth.currentUserOrNull() ?: error("not_authenticated")
        remote.fetchProfile(user.id)?.let { db.profileDao().upsert(it.toEntity()) }
        remote.fetchSettings(user.id)?.let { db.profileDao().upsertSettings(it.toEntity()) }
        session.setUserId(user.id)
    }

    /**
     * Kiểm tra phiên khi mở app. Chỉ đăng xuất khi máy chủ xác nhận phiên không còn hợp lệ;
     * mất mạng thì giữ nguyên để người dùng tiếp tục dùng offline.
     */
    suspend fun validateSession() {
        if (session.currentUserId() == null || !provider.isConfigured) return
        val auth = provider.client.auth
        auth.awaitInitialization()
        if (auth.sessionStatus.value is SessionStatus.NotAuthenticated) clearLocalUser()
    }

    suspend fun signOut() {
        if (provider.isConfigured) safeCall { provider.client.auth.signOut() }
        clearLocalUser()
    }

    /**
     * Xóa vĩnh viễn tài khoản trên máy chủ rồi dọn dữ liệu trên máy.
     * Lỗi "owner_must_transfer": còn là trưởng nhóm có thành viên khác, cần chuyển quyền trước.
     */
    suspend fun deleteAccount(): Result<Unit> = safeCall {
        remote.deleteMyAccount()
        signOut()
    }

    private suspend fun clearLocalUser() {
        withContext(Dispatchers.IO) { db.clearAllTables() }
        photoStorage.clearAll()
        session.clearUser()
    }
}
