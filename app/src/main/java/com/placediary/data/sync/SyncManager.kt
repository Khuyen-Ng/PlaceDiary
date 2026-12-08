package com.placediary.data.sync

import com.placediary.data.PhotoStorage
import com.placediary.data.SessionStore
import com.placediary.data.local.AppDatabase
import com.placediary.data.local.CheckInEntity
import com.placediary.data.local.SyncState
import com.placediary.data.remote.PhotoDto
import com.placediary.data.remote.RemoteDataSource
import com.placediary.data.remote.SupabaseProvider
import com.placediary.data.remote.toDto
import com.placediary.data.safeCall
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val SQL_CHUNK = 500

/**
 * Đồng bộ hai chiều giữa Room (nguồn dữ liệu của giao diện) và Supabase.
 * Gửi các thay đổi chờ trước, sau đó kéo dữ liệu mới về.
 */
class SyncManager(
    private val db: AppDatabase,
    private val remote: RemoteDataSource,
    private val photoStorage: PhotoStorage,
    private val session: SessionStore,
    private val provider: SupabaseProvider,
) {
    private val mutex = Mutex()

    /** Trả về true nếu mọi bước đều thành công (hoặc không có gì để làm). */
    suspend fun sync(): Boolean = mutex.withLock {
        val userId = session.currentUserId() ?: return true
        if (!provider.isConfigured) return true
        val pushed = pushPending()
        val profilePushed = safeCall { pushProfileAndSettings(userId) }.isSuccess
        val pulled = safeCall { pullAll(userId) }.isSuccess
        pushed && profilePushed && pulled
    }

    /** Làm mới danh sách nhóm và thành viên (sau khi tạo, vào hoặc quản lý nhóm). */
    suspend fun refreshGroups() = mutex.withLock { pullGroups() }

    private fun Throwable.describe(): String =
        "${this::class.simpleName}: ${message?.lineSequence()?.firstOrNull().orEmpty()}".take(200)

    // ------------------------------------------------------------------ GỬI LÊN

    private suspend fun pushPending(): Boolean {
        val dao = db.checkInDao()
        var allOk = true
        for (checkIn in dao.getUnsynced()) {
            val result = safeCall {
                if (checkIn.syncState == SyncState.PENDING_DELETE) pushDelete(checkIn) else pushUpsert(checkIn)
            }
            if (result.isFailure) {
                allOk = false
                val cause = result.exceptionOrNull()
                // Mất mạng không phải lỗi của kỷ niệm: ghi lý do nhưng không tính vào số lần thử
                if (cause is java.io.IOException) dao.recordError(checkIn.id, cause.describe())
                else dao.recordFailure(checkIn.id, cause?.describe())
            }
        }
        return allOk
    }

    private suspend fun pushUpsert(checkIn: CheckInEntity) {
        val dao = db.checkInDao()
        val place = db.placeDao().get(checkIn.placeId) ?: error("Thiếu địa điểm của check-in ${checkIn.id}")
        remote.ensurePlace(place.toDto())
        remote.upsertCheckIn(checkIn.toDto())

        val previousPaths = remote.fetchPhotos(listOf(checkIn.id)).map { it.storagePath }
        val photos = dao.getPhotos(checkIn.id).mapNotNull { photo ->
            when {
                photo.remotePath != null -> photo
                !photoStorage.exists(photo.localPath) -> null // file đã mất, bỏ qua
                else -> {
                    val path = "${checkIn.userId}/${checkIn.id}/${photo.id}.jpg"
                    remote.uploadPhoto(path, photoStorage.read(photo.localPath!!))
                    dao.setPhotoRemotePath(photo.id, path)
                    photo.copy(remotePath = path)
                }
            }
        }
        remote.replacePhotos(
            checkIn.id,
            photos.map { PhotoDto(it.id, checkIn.id, it.remotePath!!, it.position) },
        )
        remote.deletePhotos(previousPaths - photos.map { it.remotePath!! }.toSet())
        dao.markSynced(checkIn.id, checkIn.updatedAt)
    }

    private suspend fun pushDelete(checkIn: CheckInEntity) {
        val dao = db.checkInDao()
        val photos = dao.getPhotos(checkIn.id)
        remote.deleteCheckIn(checkIn.id)
        remote.deletePhotos(photos.mapNotNull { it.remotePath })
        photos.forEach { photoStorage.delete(it.localPath) }
        db.transaction {
            dao.deletePhotos(checkIn.id)
            dao.deleteAll(listOf(checkIn.id))
        }
    }

    private suspend fun pushProfileAndSettings(userId: String) {
        val profileDao = db.profileDao()
        if (session.isProfileDirty()) {
            profileDao.get(userId)?.let { remote.upsertProfile(it.toDto()) }
            session.setProfileDirty(false)
        }
        if (session.isSettingsDirty()) {
            profileDao.getSettings(userId)?.let { remote.upsertSettings(it.toDto()) }
            session.setSettingsDirty(false)
        }
    }

    // ------------------------------------------------------------------ KÉO VỀ

    private suspend fun pullAll(userId: String) {
        val profileDao = db.profileDao()
        remote.fetchProfile(userId)?.let { if (!session.isProfileDirty()) profileDao.upsert(it.toEntity()) }
        remote.fetchSettings(userId)?.let { if (!session.isSettingsDirty()) profileDao.upsertSettings(it.toEntity()) }

        pullGroups()
        pullCheckIns()
        db.notificationDao().upsertAll(remote.fetchNotifications().map { it.toEntity() })
    }

    private suspend fun pullGroups() {
        val groups = remote.fetchGroups()
        val members = remote.fetchGroupMembers()
        val profiles = remote.fetchProfiles(members.map { it.userId })
        val groupDao = db.groupDao()
        db.transaction {
            db.profileDao().upsertAll(profiles.map { it.toEntity() })
            groupDao.upsertAll(groups.map { it.toEntity() })
            val removed = groupDao.getIds() - groups.map { it.id }.toSet()
            removed.chunked(SQL_CHUNK).forEach { groupDao.deleteAll(it) }
            groupDao.clearMembers()
            groupDao.upsertMembers(members.map { it.toEntity() })
        }
    }

    private suspend fun pullCheckIns() {
        val dao = db.checkInDao()
        val remoteCheckIns = remote.fetchCheckIns()
        val pendingIds = dao.getUnsynced().map { it.id }.toSet()
        val fresh = remoteCheckIns.filter { it.id !in pendingIds }
        val freshIds = fresh.map { it.id }

        val places = remote.fetchPlaces(fresh.map { it.placeId })
        val photos = remote.fetchPhotos(freshIds)
        val knownLocalPaths = freshIds.chunked(SQL_CHUNK)
            .flatMap { dao.getPhotosOf(it) }
            .associate { it.id to it.localPath }
        val removedIds = dao.getSyncedIds() - remoteCheckIns.map { it.id }.toSet()
        val removedPhotos = removedIds.chunked(SQL_CHUNK).flatMap { dao.getPhotosOf(it) }

        db.transaction {
            db.placeDao().upsertAll(places.map { it.toEntity() })
            dao.upsertAll(fresh.map { it.toEntity() })
            freshIds.chunked(SQL_CHUNK).forEach { dao.deletePhotosOf(it) }
            dao.upsertPhotos(photos.map { it.toEntity(knownLocalPaths[it.id]) })
            removedIds.chunked(SQL_CHUNK).forEach {
                dao.deletePhotosOf(it)
                dao.deleteAll(it)
            }
        }
        removedPhotos.forEach { photoStorage.delete(it.localPath) }
        downloadMissingPhotos(photos)
    }

    /** Tải ảnh chưa có trên máy để xem được khi offline. Lỗi từng ảnh không làm hỏng cả lượt đồng bộ. */
    private suspend fun downloadMissingPhotos(photos: List<PhotoDto>) {
        val dao = db.checkInDao()
        val current = photos.chunked(SQL_CHUNK).flatMap { chunk ->
            dao.getPhotosOf(chunk.map { it.checkInId }.distinct())
        }.associateBy { it.id }
        for (photo in photos) {
            if (photoStorage.exists(current[photo.id]?.localPath)) continue
            safeCall {
                val bytes = remote.downloadPhoto(photo.storagePath)
                dao.setPhotoLocalPath(photo.id, photoStorage.write(photo.id, bytes))
            }
        }
    }
}
