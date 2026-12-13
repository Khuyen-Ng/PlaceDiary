package com.placediary.data.remote

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage

/** Mọi lời gọi tới Supabase Database / Storage. RLS phía server đảm bảo phân quyền. */
class RemoteDataSource(private val provider: SupabaseProvider) {

    private val db get() = provider.client.postgrest

    companion object {
        const val PHOTO_BUCKET = "checkin-photos"
        const val COVER_BUCKET = "covers"
        private const val ID_CHUNK = 40
    }

    /** Xóa tài khoản đang đăng nhập. Máy chủ từ chối (owner_must_transfer) nếu còn là trưởng nhóm có thành viên khác. */
    suspend fun deleteMyAccount() {
        db.rpc("delete_my_account")
    }

    // ---- Hồ sơ & cài đặt
    suspend fun fetchProfile(userId: String): ProfileDto? =
        db.from("profiles").select { filter { eq("id", userId) } }.decodeSingleOrNull()

    suspend fun fetchProfiles(ids: List<String>): List<ProfileDto> =
        ids.distinct().chunked(ID_CHUNK).flatMap { chunk ->
            db.from("profiles").select { filter { isIn("id", chunk) } }.decodeList<ProfileDto>()
        }

    suspend fun upsertProfile(profile: ProfileDto) {
        db.from("profiles").upsert(profile)
    }

    suspend fun fetchSettings(userId: String): SettingsDto? =
        db.from("user_settings").select { filter { eq("user_id", userId) } }.decodeSingleOrNull()

    suspend fun upsertSettings(settings: SettingsDto) {
        db.from("user_settings").upsert(settings)
    }

    // ---- Nhóm
    suspend fun fetchGroups(): List<GroupDto> = db.from("groups").select().decodeList()

    suspend fun fetchGroupMembers(): List<GroupMemberDto> = db.from("group_members").select().decodeList()

    suspend fun createGroup(name: String, description: String, coverUrl: String?): GroupDto =
        db.rpc("create_group", CreateGroupArgs(name, description, coverUrl)).decodeAs()

    suspend fun joinGroup(code: String): GroupDto = db.rpc("join_group", JoinGroupArgs(code)).decodeAs()

    suspend fun previewGroup(code: String): GroupPreviewDto? =
        db.rpc("preview_group", JoinGroupArgs(code)).decodeList<GroupPreviewDto>().firstOrNull()

    suspend fun leaveGroup(groupId: String) {
        db.rpc("leave_group", GroupIdArgs(groupId))
    }

    suspend fun deleteGroup(groupId: String) {
        db.rpc("delete_group", GroupIdArgs(groupId))
    }

    suspend fun transferOwnership(groupId: String, userId: String) {
        db.rpc("transfer_ownership", TransferArgs(groupId, userId))
    }

    suspend fun regenerateInviteCode(groupId: String): String =
        db.rpc("regenerate_invite_code", GroupIdArgs(groupId)).decodeAs()

    suspend fun removeMember(memberId: String) {
        db.from("group_members").delete { filter { eq("id", memberId) } }
    }

    suspend fun updateGroup(groupId: String, name: String, description: String, coverUrl: String?) {
        db.from("groups").update({
            set("name", name)
            set("description", description)
            set("cover_url", coverUrl)
        }) { filter { eq("id", groupId) } }
    }

    // ---- Check-in
    suspend fun fetchCheckIns(): List<CheckInDto> =
        db.from("check_ins").select { order("visited_at", Order.DESCENDING) }.decodeList()

    suspend fun fetchPhotos(checkInIds: List<String>): List<PhotoDto> =
        checkInIds.chunked(ID_CHUNK).flatMap { chunk ->
            db.from("check_in_photos").select { filter { isIn("check_in_id", chunk) } }.decodeList<PhotoDto>()
        }

    suspend fun fetchPlaces(ids: List<String>): List<PlaceDto> =
        ids.distinct().chunked(ID_CHUNK).flatMap { chunk ->
            db.from("places").select { filter { isIn("id", chunk) } }.decodeList<PlaceDto>()
        }

    /**
     * Thêm địa điểm nếu chưa có. Địa điểm OpenStreetMap có mã cố định dùng chung nhiều người nên không
     * ghi đè bản của người khác; làm qua hàm phía máy chủ để không vướng chính sách phân quyền từng dòng.
     */
    suspend fun ensurePlace(place: PlaceDto) {
        db.rpc(
            "ensure_place",
            EnsurePlaceArgs(place.id, place.name, place.category, place.address, place.latitude, place.longitude),
        )
    }

    suspend fun upsertCheckIn(checkIn: CheckInDto) {
        db.from("check_ins").upsert(checkIn)
    }

    suspend fun replacePhotos(checkInId: String, photos: List<PhotoDto>) {
        db.from("check_in_photos").delete { filter { eq("check_in_id", checkInId) } }
        if (photos.isNotEmpty()) db.from("check_in_photos").upsert(photos)
    }

    suspend fun deleteCheckIn(checkInId: String) {
        db.from("check_ins").delete { filter { eq("id", checkInId) } }
    }

    // ---- Thông báo
    suspend fun fetchNotifications(): List<NotificationDto> =
        db.from("notifications").select { order("created_at", Order.DESCENDING) }.decodeList()

    suspend fun markNotificationRead(id: String) {
        db.from("notifications").update({ set("is_read", true) }) { filter { eq("id", id) } }
    }

    suspend fun markAllNotificationsRead(userId: String) {
        db.from("notifications").update({ set("is_read", true) }) { filter { eq("user_id", userId) } }
    }

    // ---- Storage (ảnh)
    suspend fun uploadPhoto(path: String, bytes: ByteArray) {
        provider.client.storage.from(PHOTO_BUCKET).upload(path, bytes) { upsert = true }
    }

    suspend fun downloadPhoto(path: String): ByteArray =
        provider.client.storage.from(PHOTO_BUCKET).downloadAuthenticated(path)

    /** Tải ảnh bìa lên bucket công khai "covers" và trả về URL công khai. */
    suspend fun uploadCover(path: String, bytes: ByteArray): String {
        val bucket = provider.client.storage.from(COVER_BUCKET)
        bucket.upload(path, bytes) { upsert = true }
        return bucket.publicUrl(path)
    }

    suspend fun deletePhotos(paths: List<String>) {
        if (paths.isNotEmpty()) provider.client.storage.from(PHOTO_BUCKET).delete(paths)
    }
}
