package com.placediary.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Trạng thái đồng bộ của một check-in so với máy chủ. */
object SyncState {
    const val SYNCED = 0
    const val PENDING = 1          // mới tạo hoặc đã sửa, cần gửi lên
    const val PENDING_DELETE = 2   // đã xóa trên máy, cần xóa trên máy chủ
}

object MemberRole {
    const val OWNER = "owner"
    const val MEMBER = "member"
}

object NotificationType {
    const val GROUP_CHECKIN = "group_checkin"
    const val MEMBER_JOINED = "member_joined"
    const val CHECKIN_SUGGESTION = "checkin_suggestion"
}

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String?,
    val avatarUrl: String?,
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val userId: String,
    val checkInReminder: Boolean = true,
    val groupNotifications: Boolean = true,
)

@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val address: String,
    val latitude: Double?,
    val longitude: Double?,
)

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverUrl: String?,
    val inviteCode: String,
    val createdBy: String,
)

@Entity(
    tableName = "group_members",
    indices = [Index("groupId"), Index("userId")],
)
data class GroupMemberEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val userId: String,
    val role: String,
    val joinedAt: Long,
)

@Entity(
    tableName = "check_ins",
    indices = [Index("userId"), Index("groupId"), Index("placeId"), Index("syncState")],
)
data class CheckInEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val groupId: String?,
    val placeId: String,
    val rating: Int,
    val note: String,
    val visitedAt: Long,
    val cost: Long,
    val syncState: Int,
    val createdAt: Long,
    /** Đổi mỗi lần sửa; dùng để biết bản ghi có bị sửa trong lúc đang đồng bộ không. */
    val updatedAt: Long,
    /** Số lần gửi lên máy chủ thất bại liên tiếp (chỉ có trên máy). */
    val syncAttempts: Int = 0,
    /** Lý do lần gửi lên máy chủ gần nhất thất bại (chỉ có trên máy). */
    val syncError: String? = null,
)

@Entity(tableName = "check_in_photos", indices = [Index("checkInId")])
data class CheckInPhotoEntity(
    @PrimaryKey val id: String,
    val checkInId: String,
    /** Đường dẫn file trong bộ nhớ app; null nếu ảnh chỉ có trên máy chủ. */
    val localPath: String?,
    /** Đường dẫn trong Supabase Storage; null nếu chưa tải lên. */
    val remotePath: String?,
    val position: Int,
)

@Entity(tableName = "notifications", indices = [Index("userId")])
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val content: String,
    val detail: String,
    val type: String,
    val isRead: Boolean,
    val createdAt: Long,
    val refId: String?,
)
