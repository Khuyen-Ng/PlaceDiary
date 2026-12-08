package com.placediary.data.repository

import com.placediary.data.local.AppDatabase
import com.placediary.data.local.NotificationEntity
import com.placediary.data.local.NotificationType
import com.placediary.data.local.PlaceEntity
import com.placediary.data.remote.RemoteDataSource
import com.placediary.data.safeCall
import kotlinx.coroutines.flow.Flow
import java.util.UUID

private const val SUGGESTION_WINDOW_MS = 12 * 60 * 60 * 1000L

class NotificationRepository(
    private val db: AppDatabase,
    private val remote: RemoteDataSource,
) {
    private val dao get() = db.notificationDao()

    fun notifications(userId: String): Flow<List<NotificationEntity>> = dao.observeAll(userId)

    suspend fun unreadSince(userId: String, sinceMillis: Long): List<NotificationEntity> =
        dao.getUnreadSince(userId, sinceMillis)

    fun unreadCount(userId: String): Flow<Int> = dao.observeUnreadCount(userId)

    /**
     * Thông báo gợi ý ghi lại trải nghiệm khi người dùng đang ở gần một địa điểm.
     * Cùng một địa điểm chỉ gợi ý một lần trong mỗi nửa ngày.
     */
    suspend fun suggestCheckIn(userId: String, place: PlaceEntity) {
        val window = System.currentTimeMillis() / SUGGESTION_WINDOW_MS
        val id = UUID.nameUUIDFromBytes("suggest:$userId:${place.id}:$window".toByteArray()).toString()
        db.placeDao().upsert(place)
        dao.insertIfAbsent(
            NotificationEntity(
                id = id,
                userId = userId,
                content = "Đã đến ${place.name} chưa?",
                detail = "Lưu ảnh và cảm nhận của chuyến đi vào nhật ký.",
                type = NotificationType.CHECKIN_SUGGESTION,
                isRead = false,
                createdAt = System.currentTimeMillis(),
                refId = place.id,
            ),
        )
    }

    /** Đánh dấu đã đọc trên máy ngay; đồng bộ lên máy chủ khi có thể. */
    suspend fun markRead(notification: NotificationEntity) {
        if (notification.isRead) return
        dao.markRead(notification.id)
        safeCall { remote.markNotificationRead(notification.id) }
    }

    suspend fun markAllRead(userId: String) {
        dao.markAllRead(userId)
        safeCall { remote.markAllNotificationsRead(userId) }
    }
}
