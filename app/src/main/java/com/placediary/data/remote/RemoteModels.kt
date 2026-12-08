package com.placediary.data.remote

import com.placediary.data.local.CheckInEntity
import com.placediary.data.local.CheckInPhotoEntity
import com.placediary.data.local.GroupEntity
import com.placediary.data.local.GroupMemberEntity
import com.placediary.data.local.NotificationEntity
import com.placediary.data.local.PlaceEntity
import com.placediary.data.local.ProfileEntity
import com.placediary.data.local.SyncState
import com.placediary.data.local.UserSettingsEntity
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.OffsetDateTime

private fun String.toMillis(): Long = OffsetDateTime.parse(this).toInstant().toEpochMilli()
private fun Long.toIso(): String = Instant.ofEpochMilli(this).toString()

@Serializable
data class ProfileDto(
    val id: String,
    @SerialName("full_name") val fullName: String = "",
    val email: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
) {
    fun toEntity() = ProfileEntity(id, fullName, email, avatarUrl)
}

fun ProfileEntity.toDto() = ProfileDto(id, fullName, email, avatarUrl)

@Serializable
data class SettingsDto(
    @SerialName("user_id") val userId: String,
    @SerialName("check_in_reminder") val checkInReminder: Boolean = true,
    @SerialName("group_notifications") val groupNotifications: Boolean = true,
) {
    fun toEntity() = UserSettingsEntity(userId, checkInReminder, groupNotifications)
}

fun UserSettingsEntity.toDto() = SettingsDto(userId, checkInReminder, groupNotifications)

@Serializable
data class PlaceDto(
    val id: String,
    val name: String,
    val category: String = "",
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    fun toEntity() = PlaceEntity(id, name, category, address, latitude, longitude)
}

fun PlaceEntity.toDto() = PlaceDto(id, name, category, address, latitude, longitude)

@Serializable
data class GroupDto(
    val id: String,
    val name: String,
    val description: String = "",
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("created_by") val createdBy: String,
) {
    fun toEntity() = GroupEntity(id, name, description, coverUrl, inviteCode, createdBy)
}

@Serializable
data class GroupMemberDto(
    val id: String,
    @SerialName("group_id") val groupId: String,
    @SerialName("user_id") val userId: String,
    val role: String,
    @SerialName("joined_at") val joinedAt: String,
) {
    fun toEntity() = GroupMemberEntity(id, groupId, userId, role, joinedAt.toMillis())
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CheckInDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("group_id") val groupId: String? = null,
    @SerialName("place_id") val placeId: String,
    val rating: Int,
    val note: String = "",
    @SerialName("visited_at") val visitedAt: String,
    val cost: Long = 0,
    /** Chỉ đọc từ máy chủ; không gửi lên (để cột created_at tự lấy giờ hiện tại). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toEntity() = CheckInEntity(
        id = id,
        userId = userId,
        groupId = groupId,
        placeId = placeId,
        rating = rating,
        note = note,
        visitedAt = visitedAt.toMillis(),
        cost = cost,
        syncState = SyncState.SYNCED,
        createdAt = createdAt?.toMillis() ?: System.currentTimeMillis(),
        updatedAt = 0L,
    )
}

fun CheckInEntity.toDto() = CheckInDto(
    id = id,
    userId = userId,
    groupId = groupId,
    placeId = placeId,
    rating = rating,
    note = note,
    visitedAt = visitedAt.toIso(),
    cost = cost,
)

@Serializable
data class PhotoDto(
    val id: String,
    @SerialName("check_in_id") val checkInId: String,
    @SerialName("storage_path") val storagePath: String,
    val position: Int = 0,
) {
    fun toEntity(localPath: String?) = CheckInPhotoEntity(id, checkInId, localPath, storagePath, position)
}

@Serializable
data class NotificationDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val content: String,
    val detail: String = "",
    val type: String,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("ref_id") val refId: String? = null,
    @SerialName("created_at") val createdAt: String,
) {
    fun toEntity() = NotificationEntity(id, userId, content, detail, type, isRead, createdAt.toMillis(), refId)
}

@Serializable
data class CreateGroupArgs(
    @SerialName("p_name") val name: String,
    @SerialName("p_description") val description: String,
    @SerialName("p_cover_url") val coverUrl: String? = null,
)

@Serializable
data class EnsurePlaceArgs(
    @SerialName("p_id") val id: String,
    @SerialName("p_name") val name: String,
    @SerialName("p_category") val category: String,
    @SerialName("p_address") val address: String,
    @SerialName("p_latitude") val latitude: Double?,
    @SerialName("p_longitude") val longitude: Double?,
)

@Serializable
data class JoinGroupArgs(@SerialName("p_code") val code: String)

@Serializable
data class GroupIdArgs(@SerialName("p_group_id") val groupId: String)

@Serializable
data class TransferArgs(
    @SerialName("p_group_id") val groupId: String,
    @SerialName("p_user_id") val userId: String,
)

@Serializable
data class GroupPreviewDto(
    val id: String,
    val name: String,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("owner_name") val ownerName: String = "",
)
