package com.placediary.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles WHERE id = :id")
    fun observe(id: String): Flow<ProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(profiles: List<ProfileEntity>)

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun get(id: String): ProfileEntity?

    @Query("SELECT * FROM user_settings WHERE userId = :userId")
    fun observeSettings(userId: String): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE userId = :userId")
    suspend fun getSettings(userId: String): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: UserSettingsEntity)
}

@Dao
interface PlaceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(place: PlaceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(places: List<PlaceEntity>)

    @Query("SELECT * FROM places WHERE id = :id")
    suspend fun get(id: String): PlaceEntity?

    @Query("SELECT * FROM places WHERE LOWER(name) = LOWER(:name)")
    suspend fun findByName(name: String): List<PlaceEntity>
}

@Dao
interface CheckInDao {
    /** Mọi check-in đang hiển thị: của mình và của các nhóm mình tham gia (máy chỉ chứa dữ liệu của người dùng hiện tại). */
    @Transaction
    @Query(
        """SELECT * FROM check_ins WHERE syncState != ${SyncState.PENDING_DELETE}
           ORDER BY visitedAt DESC, createdAt DESC"""
    )
    fun observeAll(): Flow<List<CheckInDetail>>

    @Transaction
    @Query(
        """SELECT * FROM check_ins
           WHERE groupId = :groupId AND syncState != ${SyncState.PENDING_DELETE}
           ORDER BY visitedAt DESC, createdAt DESC"""
    )
    fun observeByGroup(groupId: String): Flow<List<CheckInDetail>>

    @Transaction
    @Query(
        """SELECT * FROM check_ins
           WHERE userId = :userId AND syncState != ${SyncState.PENDING_DELETE}
           ORDER BY visitedAt DESC, createdAt DESC LIMIT :limit"""
    )
    fun observeRecent(userId: String, limit: Int): Flow<List<CheckInDetail>>

    @Transaction
    @Query("SELECT * FROM check_ins WHERE id = :id AND syncState != ${SyncState.PENDING_DELETE}")
    fun observeDetail(id: String): Flow<CheckInDetail?>

    @Query("SELECT * FROM check_ins WHERE id = :id")
    suspend fun get(id: String): CheckInEntity?

    @Query(
        """SELECT COUNT(DISTINCT placeId) FROM check_ins
           WHERE userId = :userId AND syncState != ${SyncState.PENDING_DELETE}"""
    )
    fun observePlaceCount(userId: String): Flow<Int>

    @Query(
        """SELECT COUNT(*) FROM check_ins
           WHERE userId = :userId AND syncState != ${SyncState.PENDING_DELETE}"""
    )
    fun observeVisitCount(userId: String): Flow<Int>

    @Query(
        """SELECT COALESCE(SUM(cost), 0) FROM check_ins
           WHERE userId = :userId AND syncState != ${SyncState.PENDING_DELETE}
             AND visitedAt >= :fromMillis AND visitedAt < :toMillis"""
    )
    fun observeCostBetween(userId: String, fromMillis: Long, toMillis: Long): Flow<Long>

    @Query("SELECT * FROM check_ins WHERE syncState != ${SyncState.SYNCED}")
    suspend fun getUnsynced(): List<CheckInEntity>

    @Query("SELECT COUNT(*) FROM check_ins WHERE syncState != ${SyncState.SYNCED}")
    fun observeUnsyncedCount(): Flow<Int>

    @Query("SELECT id FROM check_ins WHERE syncState = ${SyncState.SYNCED}")
    suspend fun getSyncedIds(): List<String>

    @Query(
        """SELECT COUNT(*) FROM check_ins
           WHERE userId = :userId AND placeId = :placeId AND id != :excludeId
             AND visitedAt >= :fromMillis AND visitedAt < :toMillis
             AND syncState != ${SyncState.PENDING_DELETE}"""
    )
    suspend fun countAtPlaceBetween(userId: String, placeId: String, excludeId: String, fromMillis: Long, toMillis: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(checkIn: CheckInEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(checkIns: List<CheckInEntity>)

    /** Đánh dấu đã đồng bộ, chỉ khi bản ghi không bị sửa trong lúc đang gửi lên. */
    @Query(
        "UPDATE check_ins SET syncState = ${SyncState.SYNCED}, syncAttempts = 0, syncError = NULL WHERE id = :id AND updatedAt = :updatedAt"
    )
    suspend fun markSynced(id: String, updatedAt: Long): Int

    @Query("UPDATE check_ins SET syncAttempts = syncAttempts + 1, syncError = :error WHERE id = :id")
    suspend fun recordFailure(id: String, error: String?)

    /** Ghi lý do chưa gửi được nhưng không tính vào số lần thử (vd mất mạng). */
    @Query("UPDATE check_ins SET syncError = :error WHERE id = :id")
    suspend fun recordError(id: String, error: String?)

    @Query("UPDATE check_ins SET syncState = :state WHERE id = :id")
    suspend fun setSyncState(id: String, state: Int)

    @Query("DELETE FROM check_ins WHERE id IN (:ids)")
    suspend fun deleteAll(ids: List<String>)

    @Query("SELECT * FROM check_in_photos WHERE checkInId = :checkInId ORDER BY position")
    suspend fun getPhotos(checkInId: String): List<CheckInPhotoEntity>

    @Query("SELECT * FROM check_in_photos WHERE checkInId IN (:checkInIds)")
    suspend fun getPhotosOf(checkInIds: List<String>): List<CheckInPhotoEntity>

    @Query("SELECT * FROM check_in_photos WHERE localPath IS NOT NULL")
    suspend fun getPhotosWithLocalFile(): List<CheckInPhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhotos(photos: List<CheckInPhotoEntity>)

    @Query("DELETE FROM check_in_photos WHERE checkInId = :checkInId")
    suspend fun deletePhotos(checkInId: String)

    @Query("DELETE FROM check_in_photos WHERE checkInId IN (:checkInIds)")
    suspend fun deletePhotosOf(checkInIds: List<String>)

    @Query("UPDATE check_in_photos SET remotePath = :remotePath WHERE id = :id")
    suspend fun setPhotoRemotePath(id: String, remotePath: String)

    @Query("UPDATE check_in_photos SET localPath = :localPath WHERE id = :id")
    suspend fun setPhotoLocalPath(id: String, localPath: String?)

    /** Xóa đường dẫn local của các ảnh đã có trên máy chủ (dùng khi xóa bộ nhớ đệm). */
    @Query("UPDATE check_in_photos SET localPath = NULL WHERE remotePath IS NOT NULL")
    suspend fun clearLocalPathsOfUploaded()
}

@Dao
interface GroupDao {
    @Query(
        """SELECT g.*,
             (SELECT COUNT(*) FROM group_members m WHERE m.groupId = g.id) AS memberCount,
             (SELECT COUNT(DISTINCT c.placeId) FROM check_ins c WHERE c.groupId = g.id
                AND c.syncState != ${SyncState.PENDING_DELETE}) AS placeCount
           FROM groups g ORDER BY g.name COLLATE NOCASE"""
    )
    fun observeAll(): Flow<List<GroupWithCount>>

    @Query(
        """SELECT g.*,
             (SELECT COUNT(*) FROM group_members m WHERE m.groupId = g.id) AS memberCount,
             (SELECT COUNT(DISTINCT c.placeId) FROM check_ins c WHERE c.groupId = g.id
                AND c.syncState != ${SyncState.PENDING_DELETE}) AS placeCount
           FROM groups g WHERE g.id = :id"""
    )
    fun observe(id: String): Flow<GroupWithCount?>

    @Transaction
    @Query("SELECT * FROM group_members ORDER BY joinedAt")
    fun observeAllMembers(): Flow<List<MemberWithProfile>>

    @Transaction
    @Query("SELECT * FROM group_members WHERE groupId = :groupId ORDER BY joinedAt")
    fun observeMembers(groupId: String): Flow<List<MemberWithProfile>>

    @Query("SELECT id FROM groups")
    suspend fun getIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: GroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(groups: List<GroupEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<GroupMemberEntity>)

    @Query("DELETE FROM groups WHERE id IN (:ids)")
    suspend fun deleteAll(ids: List<String>)

    @Query("DELETE FROM group_members")
    suspend fun clearMembers()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<NotificationEntity>>

    @Query(
        """SELECT * FROM notifications
           WHERE userId = :userId AND isRead = 0 AND createdAt > :sinceMillis AND type != 'checkin_suggestion'
           ORDER BY createdAt"""
    )
    suspend fun getUnreadSince(userId: String, sinceMillis: Long): List<NotificationEntity>

    @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId AND isRead = 0")
    fun observeUnreadCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notifications: List<NotificationEntity>)

    /** Giữ nguyên bản ghi cũ (kể cả trạng thái đã đọc) nếu id đã tồn tại. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: String)
}
