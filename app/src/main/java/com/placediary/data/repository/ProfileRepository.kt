package com.placediary.data.repository

import com.placediary.data.PhotoStorage
import com.placediary.data.SessionStore
import com.placediary.data.local.AppDatabase
import com.placediary.data.local.ProfileEntity
import com.placediary.data.local.UserSettingsEntity
import com.placediary.data.remote.RemoteDataSource
import com.placediary.data.remote.toDto
import com.placediary.data.safeCall
import kotlinx.coroutines.flow.Flow

class ProfileRepository(
    private val db: AppDatabase,
    private val remote: RemoteDataSource,
    private val session: SessionStore,
    private val photoStorage: PhotoStorage,
) {
    private val dao get() = db.profileDao()

    fun profile(userId: String): Flow<ProfileEntity?> = dao.observe(userId)

    fun settings(userId: String): Flow<UserSettingsEntity?> = dao.observeSettings(userId)

    /** Lưu trên máy trước; nếu chưa gửi được thì đánh dấu để đồng bộ gửi sau. */
    suspend fun updateName(userId: String, fullName: String) {
        val current = dao.get(userId) ?: return
        val updated = current.copy(fullName = fullName.trim())
        dao.upsert(updated)
        session.setProfileDirty(true)
        if (safeCall { remote.upsertProfile(updated.toDto()) }.isSuccess) session.setProfileDirty(false)
    }

    suspend fun updateSettings(settings: UserSettingsEntity) {
        dao.upsertSettings(settings)
        session.setSettingsDirty(true)
        if (safeCall { remote.upsertSettings(settings.toDto()) }.isSuccess) session.setSettingsDirty(false)
    }

    // ---- Bộ nhớ đệm (ảnh đã tải về máy)
    /** Ảnh đã có trên máy chủ nên có thể xóa khỏi máy. Ảnh chưa đồng bộ là bản duy nhất nên không tính. */
    private suspend fun cachedPhotoPaths(): List<String?> =
        db.checkInDao().getPhotosWithLocalFile().filter { it.remotePath != null }.map { it.localPath }

    suspend fun cacheSizeBytes(): Long = cachedPhotoPaths().sumOf { photoStorage.sizeOf(it) }

    suspend fun clearCache() {
        cachedPhotoPaths().forEach { photoStorage.delete(it) }
        db.checkInDao().clearLocalPathsOfUploaded()
    }
}
