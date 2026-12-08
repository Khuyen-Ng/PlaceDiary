package com.placediary.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ProfileDao_Impl(
  __db: RoomDatabase,
) : ProfileDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfProfileEntity: EntityInsertAdapter<ProfileEntity>

  private val __insertAdapterOfUserSettingsEntity: EntityInsertAdapter<UserSettingsEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfProfileEntity = object : EntityInsertAdapter<ProfileEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `profiles` (`id`,`fullName`,`email`,`avatarUrl`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ProfileEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.fullName)
        val _tmpEmail: String? = entity.email
        if (_tmpEmail == null) {
          statement.bindNull(3)
        } else {
          statement.bindText(3, _tmpEmail)
        }
        val _tmpAvatarUrl: String? = entity.avatarUrl
        if (_tmpAvatarUrl == null) {
          statement.bindNull(4)
        } else {
          statement.bindText(4, _tmpAvatarUrl)
        }
      }
    }
    this.__insertAdapterOfUserSettingsEntity = object : EntityInsertAdapter<UserSettingsEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `user_settings` (`userId`,`checkInReminder`,`groupNotifications`) VALUES (?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: UserSettingsEntity) {
        statement.bindText(1, entity.userId)
        val _tmp: Int = if (entity.checkInReminder) 1 else 0
        statement.bindLong(2, _tmp.toLong())
        val _tmp_1: Int = if (entity.groupNotifications) 1 else 0
        statement.bindLong(3, _tmp_1.toLong())
      }
    }
  }

  public override suspend fun upsert(profile: ProfileEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfProfileEntity.insert(_connection, profile)
  }

  public override suspend fun upsertAll(profiles: List<ProfileEntity>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfProfileEntity.insert(_connection, profiles)
  }

  public override suspend fun upsertSettings(settings: UserSettingsEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfUserSettingsEntity.insert(_connection, settings)
  }

  public override fun observe(id: String): Flow<ProfileEntity?> {
    val _sql: String = "SELECT * FROM profiles WHERE id = ?"
    return createFlow(__db, false, arrayOf("profiles")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfFullName: Int = getColumnIndexOrThrow(_stmt, "fullName")
        val _columnIndexOfEmail: Int = getColumnIndexOrThrow(_stmt, "email")
        val _columnIndexOfAvatarUrl: Int = getColumnIndexOrThrow(_stmt, "avatarUrl")
        val _result: ProfileEntity?
        if (_stmt.step()) {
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
          _result = ProfileEntity(_tmpId,_tmpFullName,_tmpEmail,_tmpAvatarUrl)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun `get`(id: String): ProfileEntity? {
    val _sql: String = "SELECT * FROM profiles WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfFullName: Int = getColumnIndexOrThrow(_stmt, "fullName")
        val _columnIndexOfEmail: Int = getColumnIndexOrThrow(_stmt, "email")
        val _columnIndexOfAvatarUrl: Int = getColumnIndexOrThrow(_stmt, "avatarUrl")
        val _result: ProfileEntity?
        if (_stmt.step()) {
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
          _result = ProfileEntity(_tmpId,_tmpFullName,_tmpEmail,_tmpAvatarUrl)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeSettings(userId: String): Flow<UserSettingsEntity?> {
    val _sql: String = "SELECT * FROM user_settings WHERE userId = ?"
    return createFlow(__db, false, arrayOf("user_settings")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfCheckInReminder: Int = getColumnIndexOrThrow(_stmt, "checkInReminder")
        val _columnIndexOfGroupNotifications: Int = getColumnIndexOrThrow(_stmt, "groupNotifications")
        val _result: UserSettingsEntity?
        if (_stmt.step()) {
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpCheckInReminder: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfCheckInReminder).toInt()
          _tmpCheckInReminder = _tmp != 0
          val _tmpGroupNotifications: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfGroupNotifications).toInt()
          _tmpGroupNotifications = _tmp_1 != 0
          _result = UserSettingsEntity(_tmpUserId,_tmpCheckInReminder,_tmpGroupNotifications)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getSettings(userId: String): UserSettingsEntity? {
    val _sql: String = "SELECT * FROM user_settings WHERE userId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfCheckInReminder: Int = getColumnIndexOrThrow(_stmt, "checkInReminder")
        val _columnIndexOfGroupNotifications: Int = getColumnIndexOrThrow(_stmt, "groupNotifications")
        val _result: UserSettingsEntity?
        if (_stmt.step()) {
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpCheckInReminder: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfCheckInReminder).toInt()
          _tmpCheckInReminder = _tmp != 0
          val _tmpGroupNotifications: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfGroupNotifications).toInt()
          _tmpGroupNotifications = _tmp_1 != 0
          _result = UserSettingsEntity(_tmpUserId,_tmpCheckInReminder,_tmpGroupNotifications)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
