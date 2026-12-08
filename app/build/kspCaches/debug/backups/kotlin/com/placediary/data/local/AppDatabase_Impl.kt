package com.placediary.`data`.local

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AppDatabase_Impl : AppDatabase() {
  private val _profileDao: Lazy<ProfileDao> = lazy {
    ProfileDao_Impl(this)
  }

  private val _placeDao: Lazy<PlaceDao> = lazy {
    PlaceDao_Impl(this)
  }

  private val _checkInDao: Lazy<CheckInDao> = lazy {
    CheckInDao_Impl(this)
  }

  private val _groupDao: Lazy<GroupDao> = lazy {
    GroupDao_Impl(this)
  }

  private val _notificationDao: Lazy<NotificationDao> = lazy {
    NotificationDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(2, "93d21a2c97e48c468c646c995255eca6", "5ad16d104e55b4bb969182dd0043e192") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `profiles` (`id` TEXT NOT NULL, `fullName` TEXT NOT NULL, `email` TEXT, `avatarUrl` TEXT, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `user_settings` (`userId` TEXT NOT NULL, `checkInReminder` INTEGER NOT NULL, `groupNotifications` INTEGER NOT NULL, PRIMARY KEY(`userId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `places` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `address` TEXT NOT NULL, `latitude` REAL, `longitude` REAL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `groups` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `coverUrl` TEXT, `inviteCode` TEXT NOT NULL, `createdBy` TEXT NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `group_members` (`id` TEXT NOT NULL, `groupId` TEXT NOT NULL, `userId` TEXT NOT NULL, `role` TEXT NOT NULL, `joinedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_group_members_groupId` ON `group_members` (`groupId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_group_members_userId` ON `group_members` (`userId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `check_ins` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `groupId` TEXT, `placeId` TEXT NOT NULL, `rating` INTEGER NOT NULL, `note` TEXT NOT NULL, `visitedAt` INTEGER NOT NULL, `cost` INTEGER NOT NULL, `syncState` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `syncAttempts` INTEGER NOT NULL, `syncError` TEXT, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_check_ins_userId` ON `check_ins` (`userId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_check_ins_groupId` ON `check_ins` (`groupId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_check_ins_placeId` ON `check_ins` (`placeId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_check_ins_syncState` ON `check_ins` (`syncState`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `check_in_photos` (`id` TEXT NOT NULL, `checkInId` TEXT NOT NULL, `localPath` TEXT, `remotePath` TEXT, `position` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_check_in_photos_checkInId` ON `check_in_photos` (`checkInId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `notifications` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `content` TEXT NOT NULL, `detail` TEXT NOT NULL, `type` TEXT NOT NULL, `isRead` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `refId` TEXT, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_userId` ON `notifications` (`userId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '93d21a2c97e48c468c646c995255eca6')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `profiles`")
        connection.execSQL("DROP TABLE IF EXISTS `user_settings`")
        connection.execSQL("DROP TABLE IF EXISTS `places`")
        connection.execSQL("DROP TABLE IF EXISTS `groups`")
        connection.execSQL("DROP TABLE IF EXISTS `group_members`")
        connection.execSQL("DROP TABLE IF EXISTS `check_ins`")
        connection.execSQL("DROP TABLE IF EXISTS `check_in_photos`")
        connection.execSQL("DROP TABLE IF EXISTS `notifications`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsProfiles: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsProfiles.put("id", TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProfiles.put("fullName", TableInfo.Column("fullName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProfiles.put("email", TableInfo.Column("email", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProfiles.put("avatarUrl", TableInfo.Column("avatarUrl", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysProfiles: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesProfiles: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoProfiles: TableInfo = TableInfo("profiles", _columnsProfiles, _foreignKeysProfiles, _indicesProfiles)
        val _existingProfiles: TableInfo = read(connection, "profiles")
        if (!_infoProfiles.equals(_existingProfiles)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |profiles(com.placediary.data.local.ProfileEntity).
              | Expected:
              |""".trimMargin() + _infoProfiles + """
              |
              | Found:
              |""".trimMargin() + _existingProfiles)
        }
        val _columnsUserSettings: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsUserSettings.put("userId", TableInfo.Column("userId", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsUserSettings.put("checkInReminder", TableInfo.Column("checkInReminder", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsUserSettings.put("groupNotifications", TableInfo.Column("groupNotifications", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysUserSettings: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesUserSettings: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoUserSettings: TableInfo = TableInfo("user_settings", _columnsUserSettings, _foreignKeysUserSettings, _indicesUserSettings)
        val _existingUserSettings: TableInfo = read(connection, "user_settings")
        if (!_infoUserSettings.equals(_existingUserSettings)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |user_settings(com.placediary.data.local.UserSettingsEntity).
              | Expected:
              |""".trimMargin() + _infoUserSettings + """
              |
              | Found:
              |""".trimMargin() + _existingUserSettings)
        }
        val _columnsPlaces: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPlaces.put("id", TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaces.put("name", TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaces.put("category", TableInfo.Column("category", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaces.put("address", TableInfo.Column("address", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaces.put("latitude", TableInfo.Column("latitude", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlaces.put("longitude", TableInfo.Column("longitude", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPlaces: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesPlaces: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoPlaces: TableInfo = TableInfo("places", _columnsPlaces, _foreignKeysPlaces, _indicesPlaces)
        val _existingPlaces: TableInfo = read(connection, "places")
        if (!_infoPlaces.equals(_existingPlaces)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |places(com.placediary.data.local.PlaceEntity).
              | Expected:
              |""".trimMargin() + _infoPlaces + """
              |
              | Found:
              |""".trimMargin() + _existingPlaces)
        }
        val _columnsGroups: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsGroups.put("id", TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGroups.put("name", TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGroups.put("description", TableInfo.Column("description", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGroups.put("coverUrl", TableInfo.Column("coverUrl", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGroups.put("inviteCode", TableInfo.Column("inviteCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGroups.put("createdBy", TableInfo.Column("createdBy", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysGroups: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesGroups: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoGroups: TableInfo = TableInfo("groups", _columnsGroups, _foreignKeysGroups, _indicesGroups)
        val _existingGroups: TableInfo = read(connection, "groups")
        if (!_infoGroups.equals(_existingGroups)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |groups(com.placediary.data.local.GroupEntity).
              | Expected:
              |""".trimMargin() + _infoGroups + """
              |
              | Found:
              |""".trimMargin() + _existingGroups)
        }
        val _columnsGroupMembers: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsGroupMembers.put("id", TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGroupMembers.put("groupId", TableInfo.Column("groupId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGroupMembers.put("userId", TableInfo.Column("userId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGroupMembers.put("role", TableInfo.Column("role", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGroupMembers.put("joinedAt", TableInfo.Column("joinedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysGroupMembers: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesGroupMembers: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesGroupMembers.add(TableInfo.Index("index_group_members_groupId", false, listOf("groupId"), listOf("ASC")))
        _indicesGroupMembers.add(TableInfo.Index("index_group_members_userId", false, listOf("userId"), listOf("ASC")))
        val _infoGroupMembers: TableInfo = TableInfo("group_members", _columnsGroupMembers, _foreignKeysGroupMembers, _indicesGroupMembers)
        val _existingGroupMembers: TableInfo = read(connection, "group_members")
        if (!_infoGroupMembers.equals(_existingGroupMembers)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |group_members(com.placediary.data.local.GroupMemberEntity).
              | Expected:
              |""".trimMargin() + _infoGroupMembers + """
              |
              | Found:
              |""".trimMargin() + _existingGroupMembers)
        }
        val _columnsCheckIns: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCheckIns.put("id", TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("userId", TableInfo.Column("userId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("groupId", TableInfo.Column("groupId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("placeId", TableInfo.Column("placeId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("rating", TableInfo.Column("rating", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("note", TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("visitedAt", TableInfo.Column("visitedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("cost", TableInfo.Column("cost", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("syncState", TableInfo.Column("syncState", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("syncAttempts", TableInfo.Column("syncAttempts", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckIns.put("syncError", TableInfo.Column("syncError", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCheckIns: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesCheckIns: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesCheckIns.add(TableInfo.Index("index_check_ins_userId", false, listOf("userId"), listOf("ASC")))
        _indicesCheckIns.add(TableInfo.Index("index_check_ins_groupId", false, listOf("groupId"), listOf("ASC")))
        _indicesCheckIns.add(TableInfo.Index("index_check_ins_placeId", false, listOf("placeId"), listOf("ASC")))
        _indicesCheckIns.add(TableInfo.Index("index_check_ins_syncState", false, listOf("syncState"), listOf("ASC")))
        val _infoCheckIns: TableInfo = TableInfo("check_ins", _columnsCheckIns, _foreignKeysCheckIns, _indicesCheckIns)
        val _existingCheckIns: TableInfo = read(connection, "check_ins")
        if (!_infoCheckIns.equals(_existingCheckIns)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |check_ins(com.placediary.data.local.CheckInEntity).
              | Expected:
              |""".trimMargin() + _infoCheckIns + """
              |
              | Found:
              |""".trimMargin() + _existingCheckIns)
        }
        val _columnsCheckInPhotos: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCheckInPhotos.put("id", TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckInPhotos.put("checkInId", TableInfo.Column("checkInId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckInPhotos.put("localPath", TableInfo.Column("localPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckInPhotos.put("remotePath", TableInfo.Column("remotePath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCheckInPhotos.put("position", TableInfo.Column("position", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCheckInPhotos: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesCheckInPhotos: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesCheckInPhotos.add(TableInfo.Index("index_check_in_photos_checkInId", false, listOf("checkInId"), listOf("ASC")))
        val _infoCheckInPhotos: TableInfo = TableInfo("check_in_photos", _columnsCheckInPhotos, _foreignKeysCheckInPhotos, _indicesCheckInPhotos)
        val _existingCheckInPhotos: TableInfo = read(connection, "check_in_photos")
        if (!_infoCheckInPhotos.equals(_existingCheckInPhotos)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |check_in_photos(com.placediary.data.local.CheckInPhotoEntity).
              | Expected:
              |""".trimMargin() + _infoCheckInPhotos + """
              |
              | Found:
              |""".trimMargin() + _existingCheckInPhotos)
        }
        val _columnsNotifications: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsNotifications.put("id", TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotifications.put("userId", TableInfo.Column("userId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotifications.put("content", TableInfo.Column("content", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotifications.put("detail", TableInfo.Column("detail", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotifications.put("type", TableInfo.Column("type", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotifications.put("isRead", TableInfo.Column("isRead", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotifications.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotifications.put("refId", TableInfo.Column("refId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysNotifications: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesNotifications: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesNotifications.add(TableInfo.Index("index_notifications_userId", false, listOf("userId"), listOf("ASC")))
        val _infoNotifications: TableInfo = TableInfo("notifications", _columnsNotifications, _foreignKeysNotifications, _indicesNotifications)
        val _existingNotifications: TableInfo = read(connection, "notifications")
        if (!_infoNotifications.equals(_existingNotifications)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |notifications(com.placediary.data.local.NotificationEntity).
              | Expected:
              |""".trimMargin() + _infoNotifications + """
              |
              | Found:
              |""".trimMargin() + _existingNotifications)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "profiles", "user_settings", "places", "groups", "group_members", "check_ins", "check_in_photos", "notifications")
  }

  public override fun clearAllTables() {
    super.performClear(false, "profiles", "user_settings", "places", "groups", "group_members", "check_ins", "check_in_photos", "notifications")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(ProfileDao::class, ProfileDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(PlaceDao::class, PlaceDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(CheckInDao::class, CheckInDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(GroupDao::class, GroupDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(NotificationDao::class, NotificationDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun profileDao(): ProfileDao = _profileDao.value

  public override fun placeDao(): PlaceDao = _placeDao.value

  public override fun checkInDao(): CheckInDao = _checkInDao.value

  public override fun groupDao(): GroupDao = _groupDao.value

  public override fun notificationDao(): NotificationDao = _notificationDao.value
}
