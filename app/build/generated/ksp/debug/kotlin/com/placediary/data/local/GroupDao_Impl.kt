package com.placediary.`data`.local

import androidx.collection.ArrayMap
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.appendPlaceholders
import androidx.room.util.getColumnIndex
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.room.util.recursiveFetchArrayMap
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlin.text.StringBuilder
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class GroupDao_Impl(
  __db: RoomDatabase,
) : GroupDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfGroupEntity: EntityInsertAdapter<GroupEntity>

  private val __insertAdapterOfGroupMemberEntity: EntityInsertAdapter<GroupMemberEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfGroupEntity = object : EntityInsertAdapter<GroupEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `groups` (`id`,`name`,`description`,`coverUrl`,`inviteCode`,`createdBy`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: GroupEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.description)
        val _tmpCoverUrl: String? = entity.coverUrl
        if (_tmpCoverUrl == null) {
          statement.bindNull(4)
        } else {
          statement.bindText(4, _tmpCoverUrl)
        }
        statement.bindText(5, entity.inviteCode)
        statement.bindText(6, entity.createdBy)
      }
    }
    this.__insertAdapterOfGroupMemberEntity = object : EntityInsertAdapter<GroupMemberEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `group_members` (`id`,`groupId`,`userId`,`role`,`joinedAt`) VALUES (?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: GroupMemberEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.groupId)
        statement.bindText(3, entity.userId)
        statement.bindText(4, entity.role)
        statement.bindLong(5, entity.joinedAt)
      }
    }
  }

  public override suspend fun upsert(group: GroupEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfGroupEntity.insert(_connection, group)
  }

  public override suspend fun upsertAll(groups: List<GroupEntity>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfGroupEntity.insert(_connection, groups)
  }

  public override suspend fun upsertMembers(members: List<GroupMemberEntity>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfGroupMemberEntity.insert(_connection, members)
  }

  public override fun observeAll(): Flow<List<GroupWithCount>> {
    val _sql: String = """
        |SELECT g.*,
        |             (SELECT COUNT(*) FROM group_members m WHERE m.groupId = g.id) AS memberCount,
        |             (SELECT COUNT(DISTINCT c.placeId) FROM check_ins c WHERE c.groupId = g.id
        |                AND c.syncState != 2) AS placeCount
        |           FROM groups g ORDER BY g.name COLLATE NOCASE
        """.trimMargin()
    return createFlow(__db, false, arrayOf("group_members", "check_ins", "groups")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfDescription: Int = getColumnIndexOrThrow(_stmt, "description")
        val _columnIndexOfCoverUrl: Int = getColumnIndexOrThrow(_stmt, "coverUrl")
        val _columnIndexOfInviteCode: Int = getColumnIndexOrThrow(_stmt, "inviteCode")
        val _columnIndexOfCreatedBy: Int = getColumnIndexOrThrow(_stmt, "createdBy")
        val _columnIndexOfMemberCount: Int = getColumnIndexOrThrow(_stmt, "memberCount")
        val _columnIndexOfPlaceCount: Int = getColumnIndexOrThrow(_stmt, "placeCount")
        val _result: MutableList<GroupWithCount> = mutableListOf()
        while (_stmt.step()) {
          val _item: GroupWithCount
          val _tmpMemberCount: Int
          _tmpMemberCount = _stmt.getLong(_columnIndexOfMemberCount).toInt()
          val _tmpPlaceCount: Int
          _tmpPlaceCount = _stmt.getLong(_columnIndexOfPlaceCount).toInt()
          val _tmpGroup: GroupEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpDescription: String
          _tmpDescription = _stmt.getText(_columnIndexOfDescription)
          val _tmpCoverUrl: String?
          if (_stmt.isNull(_columnIndexOfCoverUrl)) {
            _tmpCoverUrl = null
          } else {
            _tmpCoverUrl = _stmt.getText(_columnIndexOfCoverUrl)
          }
          val _tmpInviteCode: String
          _tmpInviteCode = _stmt.getText(_columnIndexOfInviteCode)
          val _tmpCreatedBy: String
          _tmpCreatedBy = _stmt.getText(_columnIndexOfCreatedBy)
          _tmpGroup = GroupEntity(_tmpId,_tmpName,_tmpDescription,_tmpCoverUrl,_tmpInviteCode,_tmpCreatedBy)
          _item = GroupWithCount(_tmpGroup,_tmpMemberCount,_tmpPlaceCount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observe(id: String): Flow<GroupWithCount?> {
    val _sql: String = """
        |SELECT g.*,
        |             (SELECT COUNT(*) FROM group_members m WHERE m.groupId = g.id) AS memberCount,
        |             (SELECT COUNT(DISTINCT c.placeId) FROM check_ins c WHERE c.groupId = g.id
        |                AND c.syncState != 2) AS placeCount
        |           FROM groups g WHERE g.id = ?
        """.trimMargin()
    return createFlow(__db, false, arrayOf("group_members", "check_ins", "groups")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfDescription: Int = getColumnIndexOrThrow(_stmt, "description")
        val _columnIndexOfCoverUrl: Int = getColumnIndexOrThrow(_stmt, "coverUrl")
        val _columnIndexOfInviteCode: Int = getColumnIndexOrThrow(_stmt, "inviteCode")
        val _columnIndexOfCreatedBy: Int = getColumnIndexOrThrow(_stmt, "createdBy")
        val _columnIndexOfMemberCount: Int = getColumnIndexOrThrow(_stmt, "memberCount")
        val _columnIndexOfPlaceCount: Int = getColumnIndexOrThrow(_stmt, "placeCount")
        val _result: GroupWithCount?
        if (_stmt.step()) {
          val _tmpMemberCount: Int
          _tmpMemberCount = _stmt.getLong(_columnIndexOfMemberCount).toInt()
          val _tmpPlaceCount: Int
          _tmpPlaceCount = _stmt.getLong(_columnIndexOfPlaceCount).toInt()
          val _tmpGroup: GroupEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpDescription: String
          _tmpDescription = _stmt.getText(_columnIndexOfDescription)
          val _tmpCoverUrl: String?
          if (_stmt.isNull(_columnIndexOfCoverUrl)) {
            _tmpCoverUrl = null
          } else {
            _tmpCoverUrl = _stmt.getText(_columnIndexOfCoverUrl)
          }
          val _tmpInviteCode: String
          _tmpInviteCode = _stmt.getText(_columnIndexOfInviteCode)
          val _tmpCreatedBy: String
          _tmpCreatedBy = _stmt.getText(_columnIndexOfCreatedBy)
          _tmpGroup = GroupEntity(_tmpId,_tmpName,_tmpDescription,_tmpCoverUrl,_tmpInviteCode,_tmpCreatedBy)
          _result = GroupWithCount(_tmpGroup,_tmpMemberCount,_tmpPlaceCount)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAllMembers(): Flow<List<MemberWithProfile>> {
    val _sql: String = "SELECT * FROM group_members ORDER BY joinedAt"
    return createFlow(__db, true, arrayOf("profiles", "group_members")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfGroupId: Int = getColumnIndexOrThrow(_stmt, "groupId")
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfRole: Int = getColumnIndexOrThrow(_stmt, "role")
        val _columnIndexOfJoinedAt: Int = getColumnIndexOrThrow(_stmt, "joinedAt")
        val _collectionProfile: ArrayMap<String, ProfileEntity?> = ArrayMap<String, ProfileEntity?>()
        while (_stmt.step()) {
          val _tmpKey: String
          _tmpKey = _stmt.getText(_columnIndexOfUserId)
          _collectionProfile.put(_tmpKey, null)
        }
        _stmt.reset()
        __fetchRelationshipprofilesAscomPlacediaryDataLocalProfileEntity(_connection, _collectionProfile)
        val _result: MutableList<MemberWithProfile> = mutableListOf()
        while (_stmt.step()) {
          val _item: MemberWithProfile
          val _tmpMember: GroupMemberEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpGroupId: String
          _tmpGroupId = _stmt.getText(_columnIndexOfGroupId)
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpRole: String
          _tmpRole = _stmt.getText(_columnIndexOfRole)
          val _tmpJoinedAt: Long
          _tmpJoinedAt = _stmt.getLong(_columnIndexOfJoinedAt)
          _tmpMember = GroupMemberEntity(_tmpId,_tmpGroupId,_tmpUserId,_tmpRole,_tmpJoinedAt)
          val _tmpProfile: ProfileEntity?
          val _tmpKey_1: String
          _tmpKey_1 = _stmt.getText(_columnIndexOfUserId)
          _tmpProfile = _collectionProfile.get(_tmpKey_1)
          _item = MemberWithProfile(_tmpMember,_tmpProfile)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeMembers(groupId: String): Flow<List<MemberWithProfile>> {
    val _sql: String = "SELECT * FROM group_members WHERE groupId = ? ORDER BY joinedAt"
    return createFlow(__db, true, arrayOf("profiles", "group_members")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, groupId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfGroupId: Int = getColumnIndexOrThrow(_stmt, "groupId")
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfRole: Int = getColumnIndexOrThrow(_stmt, "role")
        val _columnIndexOfJoinedAt: Int = getColumnIndexOrThrow(_stmt, "joinedAt")
        val _collectionProfile: ArrayMap<String, ProfileEntity?> = ArrayMap<String, ProfileEntity?>()
        while (_stmt.step()) {
          val _tmpKey: String
          _tmpKey = _stmt.getText(_columnIndexOfUserId)
          _collectionProfile.put(_tmpKey, null)
        }
        _stmt.reset()
        __fetchRelationshipprofilesAscomPlacediaryDataLocalProfileEntity(_connection, _collectionProfile)
        val _result: MutableList<MemberWithProfile> = mutableListOf()
        while (_stmt.step()) {
          val _item: MemberWithProfile
          val _tmpMember: GroupMemberEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpGroupId: String
          _tmpGroupId = _stmt.getText(_columnIndexOfGroupId)
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpRole: String
          _tmpRole = _stmt.getText(_columnIndexOfRole)
          val _tmpJoinedAt: Long
          _tmpJoinedAt = _stmt.getLong(_columnIndexOfJoinedAt)
          _tmpMember = GroupMemberEntity(_tmpId,_tmpGroupId,_tmpUserId,_tmpRole,_tmpJoinedAt)
          val _tmpProfile: ProfileEntity?
          val _tmpKey_1: String
          _tmpKey_1 = _stmt.getText(_columnIndexOfUserId)
          _tmpProfile = _collectionProfile.get(_tmpKey_1)
          _item = MemberWithProfile(_tmpMember,_tmpProfile)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getIds(): List<String> {
    val _sql: String = "SELECT id FROM groups"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _result: MutableList<String> = mutableListOf()
        while (_stmt.step()) {
          val _item: String
          _item = _stmt.getText(0)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAll(ids: List<String>) {
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("DELETE FROM groups WHERE id IN (")
    val _inputSize: Int = ids.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        for (_item: String in ids) {
          _stmt.bindText(_argIndex, _item)
          _argIndex++
        }
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearMembers() {
    val _sql: String = "DELETE FROM group_members"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  private fun __fetchRelationshipprofilesAscomPlacediaryDataLocalProfileEntity(_connection: SQLiteConnection, _map: ArrayMap<String, ProfileEntity?>) {
    val __mapKeySet: Set<String> = _map.keys
    if (__mapKeySet.isEmpty()) {
      return
    }
    if (_map.size > 999) {
      recursiveFetchArrayMap(_map, false) { _tmpMap ->
        __fetchRelationshipprofilesAscomPlacediaryDataLocalProfileEntity(_connection, _tmpMap)
      }
      return
    }
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT `id`,`fullName`,`email`,`avatarUrl` FROM `profiles` WHERE `id` IN (")
    val _inputSize: Int = __mapKeySet.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    val _stmt: SQLiteStatement = _connection.prepare(_sql)
    var _argIndex: Int = 1
    for (_item: String in __mapKeySet) {
      _stmt.bindText(_argIndex, _item)
      _argIndex++
    }
    try {
      val _itemKeyIndex: Int = getColumnIndex(_stmt, "id")
      if (_itemKeyIndex == -1) {
        return
      }
      val _columnIndexOfId: Int = 0
      val _columnIndexOfFullName: Int = 1
      val _columnIndexOfEmail: Int = 2
      val _columnIndexOfAvatarUrl: Int = 3
      while (_stmt.step()) {
        val _tmpKey: String
        _tmpKey = _stmt.getText(_itemKeyIndex)
        if (_map.containsKey(_tmpKey)) {
          val _item_1: ProfileEntity?
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpFullName: String
          _tmpFullName = _stmt.getText(_columnIndexOfFullName)
          val _tmpEmail: String?
          if (_stmt.isNull(_columnIndexOfEmail)) {
            _tmpEmail = null
          } else {
            _tmpEmail = _stmt.getText(_columnIndexOfEmail)
          }
          val _tmpAvatarUrl: String?
          if (_stmt.isNull(_columnIndexOfAvatarUrl)) {
            _tmpAvatarUrl = null
          } else {
            _tmpAvatarUrl = _stmt.getText(_columnIndexOfAvatarUrl)
          }
          _item_1 = ProfileEntity(_tmpId,_tmpFullName,_tmpEmail,_tmpAvatarUrl)
          _map.put(_tmpKey, _item_1)
        }
      }
    } finally {
      _stmt.close()
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
