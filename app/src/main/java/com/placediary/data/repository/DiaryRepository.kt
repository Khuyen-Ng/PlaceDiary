package com.placediary.data.repository

import android.net.Uri
import com.placediary.data.PhotoStorage
import com.placediary.data.local.AppDatabase
import com.placediary.data.local.CheckInDetail
import com.placediary.data.local.CheckInEntity
import com.placediary.data.local.CheckInPhotoEntity
import com.placediary.data.local.PlaceEntity
import com.placediary.data.local.SyncState
import com.placediary.data.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

/** Ảnh trong bản nháp check-in: ảnh đã lưu (có id, đường dẫn) hoặc ảnh mới chọn (có sourceUri). */
data class DraftPhoto(
    val id: String = UUID.randomUUID().toString(),
    val localPath: String? = null,
    val remotePath: String? = null,
    val sourceUri: Uri? = null,
)

data class CheckInDraft(
    /** null = tạo mới. */
    val id: String?,
    val groupId: String?,
    val place: PlaceEntity,
    val rating: Int,
    val note: String,
    val visitedAt: Long,
    val cost: Long,
    val photos: List<DraftPhoto>,
)

private const val SAME_PLACE_RADIUS_M = 100f

class DiaryRepository(
    private val db: AppDatabase,
    private val photoStorage: PhotoStorage,
    private val scheduler: SyncScheduler,
) {
    private val checkIns get() = db.checkInDao()

    fun all(): Flow<List<CheckInDetail>> = checkIns.observeAll()

    fun recent(userId: String, limit: Int): Flow<List<CheckInDetail>> = checkIns.observeRecent(userId, limit)

    fun byGroup(groupId: String): Flow<List<CheckInDetail>> = checkIns.observeByGroup(groupId)

    fun detail(id: String): Flow<CheckInDetail?> = checkIns.observeDetail(id)

    fun placeCount(userId: String): Flow<Int> = checkIns.observePlaceCount(userId)

    fun visitCount(userId: String): Flow<Int> = checkIns.observeVisitCount(userId)

    fun costInMonth(userId: String, month: YearMonth): Flow<Long> {
        val zone = ZoneId.systemDefault()
        val from = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return checkIns.observeCostBetween(userId, from, to)
    }

    fun unsyncedCount(): Flow<Int> = checkIns.observeUnsyncedCount()

    suspend fun getPlace(id: String): PlaceEntity? = db.placeDao().get(id)

    /** Người dùng đã check-in tại địa điểm này trong cùng ngày chưa (bỏ qua chính kỷ niệm [excludeId]). */
    suspend fun hasVisitOnDay(userId: String, placeId: String, visitedAt: Long, excludeId: String?): Boolean {
        val zone = ZoneId.systemDefault()
        val day = java.time.Instant.ofEpochMilli(visitedAt).atZone(zone).toLocalDate()
        val from = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return checkIns.countAtPlaceBetween(userId, placeId, excludeId ?: "", from, to) > 0
    }

    /** Tìm địa điểm đã có cùng tên (và ở gần nếu có toạ độ) để dùng lại thay vì tạo bản trùng. */
    suspend fun findSamePlace(name: String, latitude: Double?, longitude: Double?): PlaceEntity? =
        db.placeDao().findByName(name.trim()).firstOrNull { p ->
            if (latitude == null || longitude == null || p.latitude == null || p.longitude == null) {
                true
            } else {
                val out = FloatArray(1)
                android.location.Location.distanceBetween(latitude, longitude, p.latitude, p.longitude, out)
                out[0] <= SAME_PLACE_RADIUS_M
            }
        }

    /** Lưu check-in vào máy trước (dùng được khi offline), rồi xếp lịch gửi lên máy chủ. */
    suspend fun save(userId: String, draft: CheckInDraft): String {
        val id = draft.id ?: UUID.randomUUID().toString()
        val existing = draft.id?.let { checkIns.get(it) }
        require(existing == null || existing.userId == userId) { "Chỉ tác giả mới được sửa check-in" }

        val photos = draft.photos.mapIndexed { index, photo ->
            val path = photo.sourceUri?.let { photoStorage.import(it, photo.id) } ?: photo.localPath
            CheckInPhotoEntity(photo.id, id, path, photo.remotePath, index)
        }
        val keptIds = photos.map { it.id }.toSet()
        checkIns.getPhotos(id).filter { it.id !in keptIds }.forEach { photoStorage.delete(it.localPath) }

        val now = System.currentTimeMillis()
        val entity = CheckInEntity(
            id = id,
            userId = userId,
            groupId = existing?.groupId ?: draft.groupId,
            placeId = draft.place.id,
            rating = draft.rating,
            note = draft.note.trim(),
            visitedAt = draft.visitedAt,
            cost = draft.cost,
            syncState = SyncState.PENDING,
            createdAt = existing?.createdAt ?: now,
            updatedAt = maxOf(now, (existing?.updatedAt ?: 0L) + 1),
            syncAttempts = 0,
        )
        db.transaction {
            db.placeDao().upsert(draft.place)
            checkIns.upsert(entity)
            checkIns.deletePhotos(id)
            checkIns.upsertPhotos(photos)
        }
        scheduler.schedule()
        return id
    }

    /**
     * Ẩn check-in khỏi nhật ký ngay. Chưa xóa thật nên vẫn hoàn tác được; gọi [commitDelete]
     * khi hết thời gian hoàn tác để đồng bộ việc xóa lên máy chủ. Trả về trạng thái cũ để [undoDelete].
     */
    suspend fun markDeleted(id: String): Int? {
        val existing = checkIns.get(id) ?: return null
        checkIns.setSyncState(id, SyncState.PENDING_DELETE)
        return existing.syncState
    }

    suspend fun undoDelete(id: String, previousState: Int) = checkIns.setSyncState(id, previousState)

    fun commitDelete() = scheduler.schedule()

    /** Gửi lại ngay các check-in đang chờ đồng bộ (nút "Thử lại"). */
    fun retrySync() = scheduler.schedule()
}
