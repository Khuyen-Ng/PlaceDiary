package com.placediary.data.repository

import android.net.Uri
import com.placediary.data.PhotoStorage
import com.placediary.data.SessionStore
import com.placediary.data.local.AppDatabase
import com.placediary.data.local.GroupWithCount
import com.placediary.data.local.MemberWithProfile
import com.placediary.data.remote.GroupDto
import com.placediary.data.remote.GroupPreviewDto
import com.placediary.data.remote.RemoteDataSource
import com.placediary.data.safeCall
import com.placediary.data.sync.SyncManager
import kotlinx.coroutines.flow.Flow

/** Tạo / tham gia / quản lý nhóm cần mạng; dữ liệu nhóm đã tải về vẫn xem được khi offline. */
class GroupRepository(
    private val db: AppDatabase,
    private val remote: RemoteDataSource,
    private val sync: SyncManager,
    private val session: SessionStore,
    private val photoStorage: PhotoStorage,
) {
    private val groups get() = db.groupDao()

    fun groups(): Flow<List<GroupWithCount>> = groups.observeAll()

    fun group(id: String): Flow<GroupWithCount?> = groups.observe(id)

    fun allMembers(): Flow<List<MemberWithProfile>> = groups.observeAllMembers()

    fun members(groupId: String): Flow<List<MemberWithProfile>> = groups.observeMembers(groupId)

    /** Xem trước nhóm theo mã mời; null nếu mã không tồn tại. */
    suspend fun preview(code: String): Result<GroupPreviewDto?> = safeCall { remote.previewGroup(code) }

    suspend fun create(name: String, description: String, cover: Uri?): Result<String> = safeCall {
        val dto = remote.createGroup(name.trim(), description.trim(), null)
        // Ảnh bìa là phần phụ: lỗi tải ảnh không làm hỏng việc tạo nhóm (có thể đổi lại trong Cài đặt nhóm).
        val withCover = if (cover != null) safeCall { uploadCover(dto.id, cover) }.getOrNull() else null
        if (withCover != null) remote.updateGroup(dto.id, dto.name, dto.description, withCover)
        onGroupChanged(dto.copy(coverUrl = withCover))
    }

    suspend fun join(code: String): Result<String> = safeCall {
        onGroupChanged(remote.joinGroup(code.trim().uppercase()))
    }

    suspend fun leave(groupId: String): Result<Unit> = safeCall {
        remote.leaveGroup(groupId)
        sync.sync()
    }.map { }

    suspend fun delete(groupId: String): Result<Unit> = safeCall {
        remote.deleteGroup(groupId)
        sync.sync()
    }.map { }

    suspend fun removeMember(memberId: String): Result<Unit> = safeCall {
        remote.removeMember(memberId)
        sync.refreshGroups()
    }

    suspend fun transferOwnership(groupId: String, userId: String): Result<Unit> = safeCall {
        remote.transferOwnership(groupId, userId)
        sync.refreshGroups()
    }

    suspend fun regenerateInviteCode(groupId: String): Result<Unit> = safeCall {
        remote.regenerateInviteCode(groupId)
        sync.refreshGroups()
    }

    /** [newCover] = null giữ nguyên ảnh bìa hiện tại. */
    suspend fun update(group: GroupWithCount, name: String, description: String, newCover: Uri?): Result<Unit> =
        safeCall {
            val coverUrl = if (newCover != null) uploadCover(group.group.id, newCover) else group.group.coverUrl
            remote.updateGroup(group.group.id, name.trim(), description.trim(), coverUrl)
            sync.refreshGroups()
        }

    private suspend fun uploadCover(groupId: String, uri: Uri): String {
        val userId = session.currentUserId() ?: error("not_authenticated")
        // Thêm mốc thời gian vào tên file để ảnh mới không bị cache đè bởi ảnh cũ cùng URL.
        val path = "$userId/$groupId-${System.currentTimeMillis()}.jpg"
        return remote.uploadCover(path, photoStorage.compress(uri))
    }

    private suspend fun onGroupChanged(dto: GroupDto): String {
        groups.upsert(dto.toEntity())
        // Lỗi làm mới thành viên không được làm hỏng thao tác đã thành công trên máy chủ.
        safeCall { sync.refreshGroups() }
        return dto.id
    }
}
