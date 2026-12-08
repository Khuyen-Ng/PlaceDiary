package com.placediary.`data`.local

import androidx.collection.ArrayMap
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.appendPlaceholders
import androidx.room.util.getColumnIndex
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.getTotalChangedRows
import androidx.room.util.performSuspending
import androidx.room.util.recursiveFetchArrayMap
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Double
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
public class CheckInDao_Impl(
  __db: RoomDatabase,
) : CheckInDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfCheckInEntity: EntityInsertAdapter<CheckInEntity>

  private val __insertAdapterOfCheckInPhotoEntity: EntityInsertAdapter<CheckInPhotoEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfCheckInEntity = object : EntityInsertAdapter<CheckInEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `check_ins` (`id`,`userId`,`groupId`,`placeId`,`rating`,`note`,`visitedAt`,`cost`,`syncState`,`createdAt`,`updatedAt`,`syncAttempts`,`syncError`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CheckInEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.userId)
        val _tmpGroupId: String? = entity.groupId
        if (_tmpGroupId == null) {
          statement.bindNull(3)
        } else {
          statement.bindText(3, _tmpGroupId)
        }
        statement.bindText(4, entity.placeId)
        statement.bindLong(5, entity.rating.toLong())
        statement.bindText(6, entity.note)
        statement.bindLong(7, entity.visitedAt)
        statement.bindLong(8, entity.cost)
        statement.bindLong(9, entity.syncState.toLong())
        statement.bindLong(10, entity.createdAt)
        statement.bindLong(11, entity.updatedAt)
        statement.bindLong(12, entity.syncAttempts.toLong())
        val _tmpSyncError: String? = entity.syncError
        if (_tmpSyncError == null) {
          statement.bindNull(13)
        } else {
          statement.bindText(13, _tmpSyncError)
        }
      }
    }
    this.__insertAdapterOfCheckInPhotoEntity = object : EntityInsertAdapter<CheckInPhotoEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `check_in_photos` (`id`,`checkInId`,`localPath`,`remotePath`,`position`) VALUES (?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CheckInPhotoEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.checkInId)
        val _tmpLocalPath: String? = entity.localPath
        if (_tmpLocalPath == null) {
          statement.bindNull(3)
        } else {
          statement.bindText(3, _tmpLocalPath)
        }
        val _tmpRemotePath: String? = entity.remotePath
        if (_tmpRemotePath == null) {
          statement.bindNull(4)
        } else {
          statement.bindText(4, _tmpRemotePath)
        }
        statement.bindLong(5, entity.position.toLong())
      }
    }
  }

  public override suspend fun upsert(checkIn: CheckInEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfCheckInEntity.insert(_connection, checkIn)
  }

  public override suspend fun upsertAll(checkIns: List<CheckInEntity>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfCheckInEntity.insert(_connection, checkIns)
  }

  public override suspend fun upsertPhotos(photos: List<CheckInPhotoEntity>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfCheckInPhotoEntity.insert(_connection, photos)
  }

  public override fun observeAll(): Flow<List<CheckInDetail>> {
    val _sql: String = """
        |SELECT * FROM check_ins WHERE syncState != 2
        |           ORDER BY visitedAt DESC, createdAt DESC
        """.trimMargin()
    return createFlow(__db, true, arrayOf("places", "check_in_photos", "profiles", "groups", "check_ins")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfGroupId: Int = getColumnIndexOrThrow(_stmt, "groupId")
        val _columnIndexOfPlaceId: Int = getColumnIndexOrThrow(_stmt, "placeId")
        val _columnIndexOfRating: Int = getColumnIndexOrThrow(_stmt, "rating")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfVisitedAt: Int = getColumnIndexOrThrow(_stmt, "visitedAt")
        val _columnIndexOfCost: Int = getColumnIndexOrThrow(_stmt, "cost")
        val _columnIndexOfSyncState: Int = getColumnIndexOrThrow(_stmt, "syncState")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfSyncAttempts: Int = getColumnIndexOrThrow(_stmt, "syncAttempts")
        val _columnIndexOfSyncError: Int = getColumnIndexOrThrow(_stmt, "syncError")
        val _collectionPlace: ArrayMap<String, PlaceEntity?> = ArrayMap<String, PlaceEntity?>()
        val _collectionPhotos: ArrayMap<String, MutableList<CheckInPhotoEntity>> = ArrayMap<String, MutableList<CheckInPhotoEntity>>()
        val _collectionAuthor: ArrayMap<String, ProfileEntity?> = ArrayMap<String, ProfileEntity?>()
        val _collectionGroup: ArrayMap<String, GroupEntity?> = ArrayMap<String, GroupEntity?>()
        while (_stmt.step()) {
          val _tmpKey: String
          _tmpKey = _stmt.getText(_columnIndexOfPlaceId)
          _collectionPlace.put(_tmpKey, null)
          val _tmpKey_1: String
          _tmpKey_1 = _stmt.getText(_columnIndexOfId)
          if (!_collectionPhotos.containsKey(_tmpKey_1)) {
            _collectionPhotos.put(_tmpKey_1, mutableListOf())
          }
          val _tmpKey_2: String
          _tmpKey_2 = _stmt.getText(_columnIndexOfUserId)
          _collectionAuthor.put(_tmpKey_2, null)
          val _tmpKey_3: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpKey_3 = null
          } else {
            _tmpKey_3 = _stmt.getText(_columnIndexOfGroupId)
          }
          if (_tmpKey_3 != null) {
            _collectionGroup.put(_tmpKey_3, null)
          }
        }
        _stmt.reset()
        __fetchRelationshipplacesAscomPlacediaryDataLocalPlaceEntity(_connection, _collectionPlace)
        __fetchRelationshipcheckInPhotosAscomPlacediaryDataLocalCheckInPhotoEntity(_connection, _collectionPhotos)
        __fetchRelationshipprofilesAscomPlacediaryDataLocalProfileEntity(_connection, _collectionAuthor)
        __fetchRelationshipgroupsAscomPlacediaryDataLocalGroupEntity(_connection, _collectionGroup)
        val _result: MutableList<CheckInDetail> = mutableListOf()
        while (_stmt.step()) {
          val _item: CheckInDetail
          val _tmpCheckIn: CheckInEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpGroupId: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpGroupId = null
          } else {
            _tmpGroupId = _stmt.getText(_columnIndexOfGroupId)
          }
          val _tmpPlaceId: String
          _tmpPlaceId = _stmt.getText(_columnIndexOfPlaceId)
          val _tmpRating: Int
          _tmpRating = _stmt.getLong(_columnIndexOfRating).toInt()
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpVisitedAt: Long
          _tmpVisitedAt = _stmt.getLong(_columnIndexOfVisitedAt)
          val _tmpCost: Long
          _tmpCost = _stmt.getLong(_columnIndexOfCost)
          val _tmpSyncState: Int
          _tmpSyncState = _stmt.getLong(_columnIndexOfSyncState).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpSyncAttempts: Int
          _tmpSyncAttempts = _stmt.getLong(_columnIndexOfSyncAttempts).toInt()
          val _tmpSyncError: String?
          if (_stmt.isNull(_columnIndexOfSyncError)) {
            _tmpSyncError = null
          } else {
            _tmpSyncError = _stmt.getText(_columnIndexOfSyncError)
          }
          _tmpCheckIn = CheckInEntity(_tmpId,_tmpUserId,_tmpGroupId,_tmpPlaceId,_tmpRating,_tmpNote,_tmpVisitedAt,_tmpCost,_tmpSyncState,_tmpCreatedAt,_tmpUpdatedAt,_tmpSyncAttempts,_tmpSyncError)
          val _tmpPlace: PlaceEntity?
          val _tmpKey_4: String
          _tmpKey_4 = _stmt.getText(_columnIndexOfPlaceId)
          _tmpPlace = _collectionPlace.get(_tmpKey_4)
          val _tmpPhotosCollection: MutableList<CheckInPhotoEntity>
          val _tmpKey_5: String
          _tmpKey_5 = _stmt.getText(_columnIndexOfId)
          _tmpPhotosCollection = _collectionPhotos.getValue(_tmpKey_5)
          val _tmpAuthor: ProfileEntity?
          val _tmpKey_6: String
          _tmpKey_6 = _stmt.getText(_columnIndexOfUserId)
          _tmpAuthor = _collectionAuthor.get(_tmpKey_6)
          val _tmpGroup: GroupEntity?
          val _tmpKey_7: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpKey_7 = null
          } else {
            _tmpKey_7 = _stmt.getText(_columnIndexOfGroupId)
          }
          if (_tmpKey_7 != null) {
            _tmpGroup = _collectionGroup.get(_tmpKey_7)
          } else {
            _tmpGroup = null
          }
          _item = CheckInDetail(_tmpCheckIn,_tmpPlace,_tmpPhotosCollection,_tmpAuthor,_tmpGroup)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeByGroup(groupId: String): Flow<List<CheckInDetail>> {
    val _sql: String = """
        |SELECT * FROM check_ins
        |           WHERE groupId = ? AND syncState != 2
        |           ORDER BY visitedAt DESC, createdAt DESC
        """.trimMargin()
    return createFlow(__db, true, arrayOf("places", "check_in_photos", "profiles", "groups", "check_ins")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, groupId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfGroupId: Int = getColumnIndexOrThrow(_stmt, "groupId")
        val _columnIndexOfPlaceId: Int = getColumnIndexOrThrow(_stmt, "placeId")
        val _columnIndexOfRating: Int = getColumnIndexOrThrow(_stmt, "rating")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfVisitedAt: Int = getColumnIndexOrThrow(_stmt, "visitedAt")
        val _columnIndexOfCost: Int = getColumnIndexOrThrow(_stmt, "cost")
        val _columnIndexOfSyncState: Int = getColumnIndexOrThrow(_stmt, "syncState")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfSyncAttempts: Int = getColumnIndexOrThrow(_stmt, "syncAttempts")
        val _columnIndexOfSyncError: Int = getColumnIndexOrThrow(_stmt, "syncError")
        val _collectionPlace: ArrayMap<String, PlaceEntity?> = ArrayMap<String, PlaceEntity?>()
        val _collectionPhotos: ArrayMap<String, MutableList<CheckInPhotoEntity>> = ArrayMap<String, MutableList<CheckInPhotoEntity>>()
        val _collectionAuthor: ArrayMap<String, ProfileEntity?> = ArrayMap<String, ProfileEntity?>()
        val _collectionGroup: ArrayMap<String, GroupEntity?> = ArrayMap<String, GroupEntity?>()
        while (_stmt.step()) {
          val _tmpKey: String
          _tmpKey = _stmt.getText(_columnIndexOfPlaceId)
          _collectionPlace.put(_tmpKey, null)
          val _tmpKey_1: String
          _tmpKey_1 = _stmt.getText(_columnIndexOfId)
          if (!_collectionPhotos.containsKey(_tmpKey_1)) {
            _collectionPhotos.put(_tmpKey_1, mutableListOf())
          }
          val _tmpKey_2: String
          _tmpKey_2 = _stmt.getText(_columnIndexOfUserId)
          _collectionAuthor.put(_tmpKey_2, null)
          val _tmpKey_3: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpKey_3 = null
          } else {
            _tmpKey_3 = _stmt.getText(_columnIndexOfGroupId)
          }
          if (_tmpKey_3 != null) {
            _collectionGroup.put(_tmpKey_3, null)
          }
        }
        _stmt.reset()
        __fetchRelationshipplacesAscomPlacediaryDataLocalPlaceEntity(_connection, _collectionPlace)
        __fetchRelationshipcheckInPhotosAscomPlacediaryDataLocalCheckInPhotoEntity(_connection, _collectionPhotos)
        __fetchRelationshipprofilesAscomPlacediaryDataLocalProfileEntity(_connection, _collectionAuthor)
        __fetchRelationshipgroupsAscomPlacediaryDataLocalGroupEntity(_connection, _collectionGroup)
        val _result: MutableList<CheckInDetail> = mutableListOf()
        while (_stmt.step()) {
          val _item: CheckInDetail
          val _tmpCheckIn: CheckInEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpGroupId: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpGroupId = null
          } else {
            _tmpGroupId = _stmt.getText(_columnIndexOfGroupId)
          }
          val _tmpPlaceId: String
          _tmpPlaceId = _stmt.getText(_columnIndexOfPlaceId)
          val _tmpRating: Int
          _tmpRating = _stmt.getLong(_columnIndexOfRating).toInt()
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpVisitedAt: Long
          _tmpVisitedAt = _stmt.getLong(_columnIndexOfVisitedAt)
          val _tmpCost: Long
          _tmpCost = _stmt.getLong(_columnIndexOfCost)
          val _tmpSyncState: Int
          _tmpSyncState = _stmt.getLong(_columnIndexOfSyncState).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpSyncAttempts: Int
          _tmpSyncAttempts = _stmt.getLong(_columnIndexOfSyncAttempts).toInt()
          val _tmpSyncError: String?
          if (_stmt.isNull(_columnIndexOfSyncError)) {
            _tmpSyncError = null
          } else {
            _tmpSyncError = _stmt.getText(_columnIndexOfSyncError)
          }
          _tmpCheckIn = CheckInEntity(_tmpId,_tmpUserId,_tmpGroupId,_tmpPlaceId,_tmpRating,_tmpNote,_tmpVisitedAt,_tmpCost,_tmpSyncState,_tmpCreatedAt,_tmpUpdatedAt,_tmpSyncAttempts,_tmpSyncError)
          val _tmpPlace: PlaceEntity?
          val _tmpKey_4: String
          _tmpKey_4 = _stmt.getText(_columnIndexOfPlaceId)
          _tmpPlace = _collectionPlace.get(_tmpKey_4)
          val _tmpPhotosCollection: MutableList<CheckInPhotoEntity>
          val _tmpKey_5: String
          _tmpKey_5 = _stmt.getText(_columnIndexOfId)
          _tmpPhotosCollection = _collectionPhotos.getValue(_tmpKey_5)
          val _tmpAuthor: ProfileEntity?
          val _tmpKey_6: String
          _tmpKey_6 = _stmt.getText(_columnIndexOfUserId)
          _tmpAuthor = _collectionAuthor.get(_tmpKey_6)
          val _tmpGroup: GroupEntity?
          val _tmpKey_7: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpKey_7 = null
          } else {
            _tmpKey_7 = _stmt.getText(_columnIndexOfGroupId)
          }
          if (_tmpKey_7 != null) {
            _tmpGroup = _collectionGroup.get(_tmpKey_7)
          } else {
            _tmpGroup = null
          }
          _item = CheckInDetail(_tmpCheckIn,_tmpPlace,_tmpPhotosCollection,_tmpAuthor,_tmpGroup)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeRecent(userId: String, limit: Int): Flow<List<CheckInDetail>> {
    val _sql: String = """
        |SELECT * FROM check_ins
        |           WHERE userId = ? AND syncState != 2
        |           ORDER BY visitedAt DESC, createdAt DESC LIMIT ?
        """.trimMargin()
    return createFlow(__db, true, arrayOf("places", "check_in_photos", "profiles", "groups", "check_ins")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfGroupId: Int = getColumnIndexOrThrow(_stmt, "groupId")
        val _columnIndexOfPlaceId: Int = getColumnIndexOrThrow(_stmt, "placeId")
        val _columnIndexOfRating: Int = getColumnIndexOrThrow(_stmt, "rating")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfVisitedAt: Int = getColumnIndexOrThrow(_stmt, "visitedAt")
        val _columnIndexOfCost: Int = getColumnIndexOrThrow(_stmt, "cost")
        val _columnIndexOfSyncState: Int = getColumnIndexOrThrow(_stmt, "syncState")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfSyncAttempts: Int = getColumnIndexOrThrow(_stmt, "syncAttempts")
        val _columnIndexOfSyncError: Int = getColumnIndexOrThrow(_stmt, "syncError")
        val _collectionPlace: ArrayMap<String, PlaceEntity?> = ArrayMap<String, PlaceEntity?>()
        val _collectionPhotos: ArrayMap<String, MutableList<CheckInPhotoEntity>> = ArrayMap<String, MutableList<CheckInPhotoEntity>>()
        val _collectionAuthor: ArrayMap<String, ProfileEntity?> = ArrayMap<String, ProfileEntity?>()
        val _collectionGroup: ArrayMap<String, GroupEntity?> = ArrayMap<String, GroupEntity?>()
        while (_stmt.step()) {
          val _tmpKey: String
          _tmpKey = _stmt.getText(_columnIndexOfPlaceId)
          _collectionPlace.put(_tmpKey, null)
          val _tmpKey_1: String
          _tmpKey_1 = _stmt.getText(_columnIndexOfId)
          if (!_collectionPhotos.containsKey(_tmpKey_1)) {
            _collectionPhotos.put(_tmpKey_1, mutableListOf())
          }
          val _tmpKey_2: String
          _tmpKey_2 = _stmt.getText(_columnIndexOfUserId)
          _collectionAuthor.put(_tmpKey_2, null)
          val _tmpKey_3: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpKey_3 = null
          } else {
            _tmpKey_3 = _stmt.getText(_columnIndexOfGroupId)
          }
          if (_tmpKey_3 != null) {
            _collectionGroup.put(_tmpKey_3, null)
          }
        }
        _stmt.reset()
        __fetchRelationshipplacesAscomPlacediaryDataLocalPlaceEntity(_connection, _collectionPlace)
        __fetchRelationshipcheckInPhotosAscomPlacediaryDataLocalCheckInPhotoEntity(_connection, _collectionPhotos)
        __fetchRelationshipprofilesAscomPlacediaryDataLocalProfileEntity(_connection, _collectionAuthor)
        __fetchRelationshipgroupsAscomPlacediaryDataLocalGroupEntity(_connection, _collectionGroup)
        val _result: MutableList<CheckInDetail> = mutableListOf()
        while (_stmt.step()) {
          val _item: CheckInDetail
          val _tmpCheckIn: CheckInEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpGroupId: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpGroupId = null
          } else {
            _tmpGroupId = _stmt.getText(_columnIndexOfGroupId)
          }
          val _tmpPlaceId: String
          _tmpPlaceId = _stmt.getText(_columnIndexOfPlaceId)
          val _tmpRating: Int
          _tmpRating = _stmt.getLong(_columnIndexOfRating).toInt()
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpVisitedAt: Long
          _tmpVisitedAt = _stmt.getLong(_columnIndexOfVisitedAt)
          val _tmpCost: Long
          _tmpCost = _stmt.getLong(_columnIndexOfCost)
          val _tmpSyncState: Int
          _tmpSyncState = _stmt.getLong(_columnIndexOfSyncState).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpSyncAttempts: Int
          _tmpSyncAttempts = _stmt.getLong(_columnIndexOfSyncAttempts).toInt()
          val _tmpSyncError: String?
          if (_stmt.isNull(_columnIndexOfSyncError)) {
            _tmpSyncError = null
          } else {
            _tmpSyncError = _stmt.getText(_columnIndexOfSyncError)
          }
          _tmpCheckIn = CheckInEntity(_tmpId,_tmpUserId,_tmpGroupId,_tmpPlaceId,_tmpRating,_tmpNote,_tmpVisitedAt,_tmpCost,_tmpSyncState,_tmpCreatedAt,_tmpUpdatedAt,_tmpSyncAttempts,_tmpSyncError)
          val _tmpPlace: PlaceEntity?
          val _tmpKey_4: String
          _tmpKey_4 = _stmt.getText(_columnIndexOfPlaceId)
          _tmpPlace = _collectionPlace.get(_tmpKey_4)
          val _tmpPhotosCollection: MutableList<CheckInPhotoEntity>
          val _tmpKey_5: String
          _tmpKey_5 = _stmt.getText(_columnIndexOfId)
          _tmpPhotosCollection = _collectionPhotos.getValue(_tmpKey_5)
          val _tmpAuthor: ProfileEntity?
          val _tmpKey_6: String
          _tmpKey_6 = _stmt.getText(_columnIndexOfUserId)
          _tmpAuthor = _collectionAuthor.get(_tmpKey_6)
          val _tmpGroup: GroupEntity?
          val _tmpKey_7: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpKey_7 = null
          } else {
            _tmpKey_7 = _stmt.getText(_columnIndexOfGroupId)
          }
          if (_tmpKey_7 != null) {
            _tmpGroup = _collectionGroup.get(_tmpKey_7)
          } else {
            _tmpGroup = null
          }
          _item = CheckInDetail(_tmpCheckIn,_tmpPlace,_tmpPhotosCollection,_tmpAuthor,_tmpGroup)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDetail(id: String): Flow<CheckInDetail?> {
    val _sql: String = "SELECT * FROM check_ins WHERE id = ? AND syncState != 2"
    return createFlow(__db, true, arrayOf("places", "check_in_photos", "profiles", "groups", "check_ins")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfGroupId: Int = getColumnIndexOrThrow(_stmt, "groupId")
        val _columnIndexOfPlaceId: Int = getColumnIndexOrThrow(_stmt, "placeId")
        val _columnIndexOfRating: Int = getColumnIndexOrThrow(_stmt, "rating")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfVisitedAt: Int = getColumnIndexOrThrow(_stmt, "visitedAt")
        val _columnIndexOfCost: Int = getColumnIndexOrThrow(_stmt, "cost")
        val _columnIndexOfSyncState: Int = getColumnIndexOrThrow(_stmt, "syncState")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfSyncAttempts: Int = getColumnIndexOrThrow(_stmt, "syncAttempts")
        val _columnIndexOfSyncError: Int = getColumnIndexOrThrow(_stmt, "syncError")
        val _collectionPlace: ArrayMap<String, PlaceEntity?> = ArrayMap<String, PlaceEntity?>()
        val _collectionPhotos: ArrayMap<String, MutableList<CheckInPhotoEntity>> = ArrayMap<String, MutableList<CheckInPhotoEntity>>()
        val _collectionAuthor: ArrayMap<String, ProfileEntity?> = ArrayMap<String, ProfileEntity?>()
        val _collectionGroup: ArrayMap<String, GroupEntity?> = ArrayMap<String, GroupEntity?>()
        while (_stmt.step()) {
          val _tmpKey: String
          _tmpKey = _stmt.getText(_columnIndexOfPlaceId)
          _collectionPlace.put(_tmpKey, null)
          val _tmpKey_1: String
          _tmpKey_1 = _stmt.getText(_columnIndexOfId)
          if (!_collectionPhotos.containsKey(_tmpKey_1)) {
            _collectionPhotos.put(_tmpKey_1, mutableListOf())
          }
          val _tmpKey_2: String
          _tmpKey_2 = _stmt.getText(_columnIndexOfUserId)
          _collectionAuthor.put(_tmpKey_2, null)
          val _tmpKey_3: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpKey_3 = null
          } else {
            _tmpKey_3 = _stmt.getText(_columnIndexOfGroupId)
          }
          if (_tmpKey_3 != null) {
            _collectionGroup.put(_tmpKey_3, null)
          }
        }
        _stmt.reset()
        __fetchRelationshipplacesAscomPlacediaryDataLocalPlaceEntity(_connection, _collectionPlace)
        __fetchRelationshipcheckInPhotosAscomPlacediaryDataLocalCheckInPhotoEntity(_connection, _collectionPhotos)
        __fetchRelationshipprofilesAscomPlacediaryDataLocalProfileEntity(_connection, _collectionAuthor)
        __fetchRelationshipgroupsAscomPlacediaryDataLocalGroupEntity(_connection, _collectionGroup)
        val _result: CheckInDetail?
        if (_stmt.step()) {
          val _tmpCheckIn: CheckInEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpGroupId: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpGroupId = null
          } else {
            _tmpGroupId = _stmt.getText(_columnIndexOfGroupId)
          }
          val _tmpPlaceId: String
          _tmpPlaceId = _stmt.getText(_columnIndexOfPlaceId)
          val _tmpRating: Int
          _tmpRating = _stmt.getLong(_columnIndexOfRating).toInt()
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpVisitedAt: Long
          _tmpVisitedAt = _stmt.getLong(_columnIndexOfVisitedAt)
          val _tmpCost: Long
          _tmpCost = _stmt.getLong(_columnIndexOfCost)
          val _tmpSyncState: Int
          _tmpSyncState = _stmt.getLong(_columnIndexOfSyncState).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpSyncAttempts: Int
          _tmpSyncAttempts = _stmt.getLong(_columnIndexOfSyncAttempts).toInt()
          val _tmpSyncError: String?
          if (_stmt.isNull(_columnIndexOfSyncError)) {
            _tmpSyncError = null
          } else {
            _tmpSyncError = _stmt.getText(_columnIndexOfSyncError)
          }
          _tmpCheckIn = CheckInEntity(_tmpId,_tmpUserId,_tmpGroupId,_tmpPlaceId,_tmpRating,_tmpNote,_tmpVisitedAt,_tmpCost,_tmpSyncState,_tmpCreatedAt,_tmpUpdatedAt,_tmpSyncAttempts,_tmpSyncError)
          val _tmpPlace: PlaceEntity?
          val _tmpKey_4: String
          _tmpKey_4 = _stmt.getText(_columnIndexOfPlaceId)
          _tmpPlace = _collectionPlace.get(_tmpKey_4)
          val _tmpPhotosCollection: MutableList<CheckInPhotoEntity>
          val _tmpKey_5: String
          _tmpKey_5 = _stmt.getText(_columnIndexOfId)
          _tmpPhotosCollection = _collectionPhotos.getValue(_tmpKey_5)
          val _tmpAuthor: ProfileEntity?
          val _tmpKey_6: String
          _tmpKey_6 = _stmt.getText(_columnIndexOfUserId)
          _tmpAuthor = _collectionAuthor.get(_tmpKey_6)
          val _tmpGroup: GroupEntity?
          val _tmpKey_7: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpKey_7 = null
          } else {
            _tmpKey_7 = _stmt.getText(_columnIndexOfGroupId)
          }
          if (_tmpKey_7 != null) {
            _tmpGroup = _collectionGroup.get(_tmpKey_7)
          } else {
            _tmpGroup = null
          }
          _result = CheckInDetail(_tmpCheckIn,_tmpPlace,_tmpPhotosCollection,_tmpAuthor,_tmpGroup)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun `get`(id: String): CheckInEntity? {
    val _sql: String = "SELECT * FROM check_ins WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfGroupId: Int = getColumnIndexOrThrow(_stmt, "groupId")
        val _columnIndexOfPlaceId: Int = getColumnIndexOrThrow(_stmt, "placeId")
        val _columnIndexOfRating: Int = getColumnIndexOrThrow(_stmt, "rating")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfVisitedAt: Int = getColumnIndexOrThrow(_stmt, "visitedAt")
        val _columnIndexOfCost: Int = getColumnIndexOrThrow(_stmt, "cost")
        val _columnIndexOfSyncState: Int = getColumnIndexOrThrow(_stmt, "syncState")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfSyncAttempts: Int = getColumnIndexOrThrow(_stmt, "syncAttempts")
        val _columnIndexOfSyncError: Int = getColumnIndexOrThrow(_stmt, "syncError")
        val _result: CheckInEntity?
        if (_stmt.step()) {
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpGroupId: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpGroupId = null
          } else {
            _tmpGroupId = _stmt.getText(_columnIndexOfGroupId)
          }
          val _tmpPlaceId: String
          _tmpPlaceId = _stmt.getText(_columnIndexOfPlaceId)
          val _tmpRating: Int
          _tmpRating = _stmt.getLong(_columnIndexOfRating).toInt()
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpVisitedAt: Long
          _tmpVisitedAt = _stmt.getLong(_columnIndexOfVisitedAt)
          val _tmpCost: Long
          _tmpCost = _stmt.getLong(_columnIndexOfCost)
          val _tmpSyncState: Int
          _tmpSyncState = _stmt.getLong(_columnIndexOfSyncState).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpSyncAttempts: Int
          _tmpSyncAttempts = _stmt.getLong(_columnIndexOfSyncAttempts).toInt()
          val _tmpSyncError: String?
          if (_stmt.isNull(_columnIndexOfSyncError)) {
            _tmpSyncError = null
          } else {
            _tmpSyncError = _stmt.getText(_columnIndexOfSyncError)
          }
          _result = CheckInEntity(_tmpId,_tmpUserId,_tmpGroupId,_tmpPlaceId,_tmpRating,_tmpNote,_tmpVisitedAt,_tmpCost,_tmpSyncState,_tmpCreatedAt,_tmpUpdatedAt,_tmpSyncAttempts,_tmpSyncError)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observePlaceCount(userId: String): Flow<Int> {
    val _sql: String = """
        |SELECT COUNT(DISTINCT placeId) FROM check_ins
        |           WHERE userId = ? AND syncState != 2
        """.trimMargin()
    return createFlow(__db, false, arrayOf("check_ins")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeVisitCount(userId: String): Flow<Int> {
    val _sql: String = """
        |SELECT COUNT(*) FROM check_ins
        |           WHERE userId = ? AND syncState != 2
        """.trimMargin()
    return createFlow(__db, false, arrayOf("check_ins")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeCostBetween(
    userId: String,
    fromMillis: Long,
    toMillis: Long,
  ): Flow<Long> {
    val _sql: String = """
        |SELECT COALESCE(SUM(cost), 0) FROM check_ins
        |           WHERE userId = ? AND syncState != 2
        |             AND visitedAt >= ? AND visitedAt < ?
        """.trimMargin()
    return createFlow(__db, false, arrayOf("check_ins")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, fromMillis)
        _argIndex = 3
        _stmt.bindLong(_argIndex, toMillis)
        val _result: Long
        if (_stmt.step()) {
          val _tmp: Long
          _tmp = _stmt.getLong(0)
          _result = _tmp
        } else {
          _result = 0L
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getUnsynced(): List<CheckInEntity> {
    val _sql: String = "SELECT * FROM check_ins WHERE syncState != 0"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfUserId: Int = getColumnIndexOrThrow(_stmt, "userId")
        val _columnIndexOfGroupId: Int = getColumnIndexOrThrow(_stmt, "groupId")
        val _columnIndexOfPlaceId: Int = getColumnIndexOrThrow(_stmt, "placeId")
        val _columnIndexOfRating: Int = getColumnIndexOrThrow(_stmt, "rating")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfVisitedAt: Int = getColumnIndexOrThrow(_stmt, "visitedAt")
        val _columnIndexOfCost: Int = getColumnIndexOrThrow(_stmt, "cost")
        val _columnIndexOfSyncState: Int = getColumnIndexOrThrow(_stmt, "syncState")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfSyncAttempts: Int = getColumnIndexOrThrow(_stmt, "syncAttempts")
        val _columnIndexOfSyncError: Int = getColumnIndexOrThrow(_stmt, "syncError")
        val _result: MutableList<CheckInEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CheckInEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpUserId: String
          _tmpUserId = _stmt.getText(_columnIndexOfUserId)
          val _tmpGroupId: String?
          if (_stmt.isNull(_columnIndexOfGroupId)) {
            _tmpGroupId = null
          } else {
            _tmpGroupId = _stmt.getText(_columnIndexOfGroupId)
          }
          val _tmpPlaceId: String
          _tmpPlaceId = _stmt.getText(_columnIndexOfPlaceId)
          val _tmpRating: Int
          _tmpRating = _stmt.getLong(_columnIndexOfRating).toInt()
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpVisitedAt: Long
          _tmpVisitedAt = _stmt.getLong(_columnIndexOfVisitedAt)
          val _tmpCost: Long
          _tmpCost = _stmt.getLong(_columnIndexOfCost)
          val _tmpSyncState: Int
          _tmpSyncState = _stmt.getLong(_columnIndexOfSyncState).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpSyncAttempts: Int
          _tmpSyncAttempts = _stmt.getLong(_columnIndexOfSyncAttempts).toInt()
          val _tmpSyncError: String?
          if (_stmt.isNull(_columnIndexOfSyncError)) {
            _tmpSyncError = null
          } else {
            _tmpSyncError = _stmt.getText(_columnIndexOfSyncError)
          }
          _item = CheckInEntity(_tmpId,_tmpUserId,_tmpGroupId,_tmpPlaceId,_tmpRating,_tmpNote,_tmpVisitedAt,_tmpCost,_tmpSyncState,_tmpCreatedAt,_tmpUpdatedAt,_tmpSyncAttempts,_tmpSyncError)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeUnsyncedCount(): Flow<Int> {
    val _sql: String = "SELECT COUNT(*) FROM check_ins WHERE syncState != 0"
    return createFlow(__db, false, arrayOf("check_ins")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getSyncedIds(): List<String> {
    val _sql: String = "SELECT id FROM check_ins WHERE syncState = 0"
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

  public override suspend fun countAtPlaceBetween(
    userId: String,
    placeId: String,
    excludeId: String,
    fromMillis: Long,
    toMillis: Long,
  ): Int {
    val _sql: String = """
        |SELECT COUNT(*) FROM check_ins
        |           WHERE userId = ? AND placeId = ? AND id != ?
        |             AND visitedAt >= ? AND visitedAt < ?
        |             AND syncState != 2
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        _argIndex = 2
        _stmt.bindText(_argIndex, placeId)
        _argIndex = 3
        _stmt.bindText(_argIndex, excludeId)
        _argIndex = 4
        _stmt.bindLong(_argIndex, fromMillis)
        _argIndex = 5
        _stmt.bindLong(_argIndex, toMillis)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getPhotos(checkInId: String): List<CheckInPhotoEntity> {
    val _sql: String = "SELECT * FROM check_in_photos WHERE checkInId = ? ORDER BY position"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, checkInId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCheckInId: Int = getColumnIndexOrThrow(_stmt, "checkInId")
        val _columnIndexOfLocalPath: Int = getColumnIndexOrThrow(_stmt, "localPath")
        val _columnIndexOfRemotePath: Int = getColumnIndexOrThrow(_stmt, "remotePath")
        val _columnIndexOfPosition: Int = getColumnIndexOrThrow(_stmt, "position")
        val _result: MutableList<CheckInPhotoEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CheckInPhotoEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpCheckInId: String
          _tmpCheckInId = _stmt.getText(_columnIndexOfCheckInId)
          val _tmpLocalPath: String?
          if (_stmt.isNull(_columnIndexOfLocalPath)) {
            _tmpLocalPath = null
          } else {
            _tmpLocalPath = _stmt.getText(_columnIndexOfLocalPath)
          }
          val _tmpRemotePath: String?
          if (_stmt.isNull(_columnIndexOfRemotePath)) {
            _tmpRemotePath = null
          } else {
            _tmpRemotePath = _stmt.getText(_columnIndexOfRemotePath)
          }
          val _tmpPosition: Int
          _tmpPosition = _stmt.getLong(_columnIndexOfPosition).toInt()
          _item = CheckInPhotoEntity(_tmpId,_tmpCheckInId,_tmpLocalPath,_tmpRemotePath,_tmpPosition)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getPhotosOf(checkInIds: List<String>): List<CheckInPhotoEntity> {
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT * FROM check_in_photos WHERE checkInId IN (")
    val _inputSize: Int = checkInIds.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        for (_item: String in checkInIds) {
          _stmt.bindText(_argIndex, _item)
          _argIndex++
        }
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCheckInId: Int = getColumnIndexOrThrow(_stmt, "checkInId")
        val _columnIndexOfLocalPath: Int = getColumnIndexOrThrow(_stmt, "localPath")
        val _columnIndexOfRemotePath: Int = getColumnIndexOrThrow(_stmt, "remotePath")
        val _columnIndexOfPosition: Int = getColumnIndexOrThrow(_stmt, "position")
        val _result: MutableList<CheckInPhotoEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item_1: CheckInPhotoEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpCheckInId: String
          _tmpCheckInId = _stmt.getText(_columnIndexOfCheckInId)
          val _tmpLocalPath: String?
          if (_stmt.isNull(_columnIndexOfLocalPath)) {
            _tmpLocalPath = null
          } else {
            _tmpLocalPath = _stmt.getText(_columnIndexOfLocalPath)
          }
          val _tmpRemotePath: String?
          if (_stmt.isNull(_columnIndexOfRemotePath)) {
            _tmpRemotePath = null
          } else {
            _tmpRemotePath = _stmt.getText(_columnIndexOfRemotePath)
          }
          val _tmpPosition: Int
          _tmpPosition = _stmt.getLong(_columnIndexOfPosition).toInt()
          _item_1 = CheckInPhotoEntity(_tmpId,_tmpCheckInId,_tmpLocalPath,_tmpRemotePath,_tmpPosition)
          _result.add(_item_1)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getPhotosWithLocalFile(): List<CheckInPhotoEntity> {
    val _sql: String = "SELECT * FROM check_in_photos WHERE localPath IS NOT NULL"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCheckInId: Int = getColumnIndexOrThrow(_stmt, "checkInId")
        val _columnIndexOfLocalPath: Int = getColumnIndexOrThrow(_stmt, "localPath")
        val _columnIndexOfRemotePath: Int = getColumnIndexOrThrow(_stmt, "remotePath")
        val _columnIndexOfPosition: Int = getColumnIndexOrThrow(_stmt, "position")
        val _result: MutableList<CheckInPhotoEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CheckInPhotoEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpCheckInId: String
          _tmpCheckInId = _stmt.getText(_columnIndexOfCheckInId)
          val _tmpLocalPath: String?
          if (_stmt.isNull(_columnIndexOfLocalPath)) {
            _tmpLocalPath = null
          } else {
            _tmpLocalPath = _stmt.getText(_columnIndexOfLocalPath)
          }
          val _tmpRemotePath: String?
          if (_stmt.isNull(_columnIndexOfRemotePath)) {
            _tmpRemotePath = null
          } else {
            _tmpRemotePath = _stmt.getText(_columnIndexOfRemotePath)
          }
          val _tmpPosition: Int
          _tmpPosition = _stmt.getLong(_columnIndexOfPosition).toInt()
          _item = CheckInPhotoEntity(_tmpId,_tmpCheckInId,_tmpLocalPath,_tmpRemotePath,_tmpPosition)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun markSynced(id: String, updatedAt: Long): Int {
    val _sql: String = "UPDATE check_ins SET syncState = 0, syncAttempts = 0, syncError = NULL WHERE id = ? AND updatedAt = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        _argIndex = 2
        _stmt.bindLong(_argIndex, updatedAt)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun recordFailure(id: String, error: String?) {
    val _sql: String = "UPDATE check_ins SET syncAttempts = syncAttempts + 1, syncError = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        if (error == null) {
          _stmt.bindNull(_argIndex)
        } else {
          _stmt.bindText(_argIndex, error)
        }
        _argIndex = 2
        _stmt.bindText(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun recordError(id: String, error: String?) {
    val _sql: String = "UPDATE check_ins SET syncError = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        if (error == null) {
          _stmt.bindNull(_argIndex)
        } else {
          _stmt.bindText(_argIndex, error)
        }
        _argIndex = 2
        _stmt.bindText(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setSyncState(id: String, state: Int) {
    val _sql: String = "UPDATE check_ins SET syncState = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, state.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAll(ids: List<String>) {
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("DELETE FROM check_ins WHERE id IN (")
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

  public override suspend fun deletePhotos(checkInId: String) {
    val _sql: String = "DELETE FROM check_in_photos WHERE checkInId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, checkInId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deletePhotosOf(checkInIds: List<String>) {
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("DELETE FROM check_in_photos WHERE checkInId IN (")
    val _inputSize: Int = checkInIds.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        for (_item: String in checkInIds) {
          _stmt.bindText(_argIndex, _item)
          _argIndex++
        }
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setPhotoRemotePath(id: String, remotePath: String) {
    val _sql: String = "UPDATE check_in_photos SET remotePath = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, remotePath)
        _argIndex = 2
        _stmt.bindText(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setPhotoLocalPath(id: String, localPath: String?) {
    val _sql: String = "UPDATE check_in_photos SET localPath = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        if (localPath == null) {
          _stmt.bindNull(_argIndex)
        } else {
          _stmt.bindText(_argIndex, localPath)
        }
        _argIndex = 2
        _stmt.bindText(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearLocalPathsOfUploaded() {
    val _sql: String = "UPDATE check_in_photos SET localPath = NULL WHERE remotePath IS NOT NULL"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  private fun __fetchRelationshipplacesAscomPlacediaryDataLocalPlaceEntity(_connection: SQLiteConnection, _map: ArrayMap<String, PlaceEntity?>) {
    val __mapKeySet: Set<String> = _map.keys
    if (__mapKeySet.isEmpty()) {
      return
    }
    if (_map.size > 999) {
      recursiveFetchArrayMap(_map, false) { _tmpMap ->
        __fetchRelationshipplacesAscomPlacediaryDataLocalPlaceEntity(_connection, _tmpMap)
      }
      return
    }
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT `id`,`name`,`category`,`address`,`latitude`,`longitude` FROM `places` WHERE `id` IN (")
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
      val _columnIndexOfName: Int = 1
      val _columnIndexOfCategory: Int = 2
      val _columnIndexOfAddress: Int = 3
      val _columnIndexOfLatitude: Int = 4
      val _columnIndexOfLongitude: Int = 5
      while (_stmt.step()) {
        val _tmpKey: String
        _tmpKey = _stmt.getText(_itemKeyIndex)
        if (_map.containsKey(_tmpKey)) {
          val _item_1: PlaceEntity?
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpCategory: String
          _tmpCategory = _stmt.getText(_columnIndexOfCategory)
          val _tmpAddress: String
          _tmpAddress = _stmt.getText(_columnIndexOfAddress)
          val _tmpLatitude: Double?
          if (_stmt.isNull(_columnIndexOfLatitude)) {
            _tmpLatitude = null
          } else {
            _tmpLatitude = _stmt.getDouble(_columnIndexOfLatitude)
          }
          val _tmpLongitude: Double?
          if (_stmt.isNull(_columnIndexOfLongitude)) {
            _tmpLongitude = null
          } else {
            _tmpLongitude = _stmt.getDouble(_columnIndexOfLongitude)
          }
          _item_1 = PlaceEntity(_tmpId,_tmpName,_tmpCategory,_tmpAddress,_tmpLatitude,_tmpLongitude)
          _map.put(_tmpKey, _item_1)
        }
      }
    } finally {
      _stmt.close()
    }
  }

  private fun __fetchRelationshipcheckInPhotosAscomPlacediaryDataLocalCheckInPhotoEntity(_connection: SQLiteConnection, _map: ArrayMap<String, MutableList<CheckInPhotoEntity>>) {
    val __mapKeySet: Set<String> = _map.keys
    if (__mapKeySet.isEmpty()) {
      return
    }
    if (_map.size > 999) {
      recursiveFetchArrayMap(_map, true) { _tmpMap ->
        __fetchRelationshipcheckInPhotosAscomPlacediaryDataLocalCheckInPhotoEntity(_connection, _tmpMap)
      }
      return
    }
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT `id`,`checkInId`,`localPath`,`remotePath`,`position` FROM `check_in_photos` WHERE `checkInId` IN (")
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
      val _itemKeyIndex: Int = getColumnIndex(_stmt, "checkInId")
      if (_itemKeyIndex == -1) {
        return
      }
      val _columnIndexOfId: Int = 0
      val _columnIndexOfCheckInId: Int = 1
      val _columnIndexOfLocalPath: Int = 2
      val _columnIndexOfRemotePath: Int = 3
      val _columnIndexOfPosition: Int = 4
      while (_stmt.step()) {
        val _tmpKey: String
        _tmpKey = _stmt.getText(_itemKeyIndex)
        val _tmpRelation: MutableList<CheckInPhotoEntity>? = _map.get(_tmpKey)
        if (_tmpRelation != null) {
          val _item_1: CheckInPhotoEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpCheckInId: String
          _tmpCheckInId = _stmt.getText(_columnIndexOfCheckInId)
          val _tmpLocalPath: String?
          if (_stmt.isNull(_columnIndexOfLocalPath)) {
            _tmpLocalPath = null
          } else {
            _tmpLocalPath = _stmt.getText(_columnIndexOfLocalPath)
          }
          val _tmpRemotePath: String?
          if (_stmt.isNull(_columnIndexOfRemotePath)) {
            _tmpRemotePath = null
          } else {
            _tmpRemotePath = _stmt.getText(_columnIndexOfRemotePath)
          }
          val _tmpPosition: Int
          _tmpPosition = _stmt.getLong(_columnIndexOfPosition).toInt()
          _item_1 = CheckInPhotoEntity(_tmpId,_tmpCheckInId,_tmpLocalPath,_tmpRemotePath,_tmpPosition)
          _tmpRelation.add(_item_1)
        }
      }
    } finally {
      _stmt.close()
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

  private fun __fetchRelationshipgroupsAscomPlacediaryDataLocalGroupEntity(_connection: SQLiteConnection, _map: ArrayMap<String, GroupEntity?>) {
    val __mapKeySet: Set<String> = _map.keys
    if (__mapKeySet.isEmpty()) {
      return
    }
    if (_map.size > 999) {
      recursiveFetchArrayMap(_map, false) { _tmpMap ->
        __fetchRelationshipgroupsAscomPlacediaryDataLocalGroupEntity(_connection, _tmpMap)
      }
      return
    }
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT `id`,`name`,`description`,`coverUrl`,`inviteCode`,`createdBy` FROM `groups` WHERE `id` IN (")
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
      val _columnIndexOfName: Int = 1
      val _columnIndexOfDescription: Int = 2
      val _columnIndexOfCoverUrl: Int = 3
      val _columnIndexOfInviteCode: Int = 4
      val _columnIndexOfCreatedBy: Int = 5
      while (_stmt.step()) {
        val _tmpKey: String
        _tmpKey = _stmt.getText(_itemKeyIndex)
        if (_map.containsKey(_tmpKey)) {
          val _item_1: GroupEntity?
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
          _item_1 = GroupEntity(_tmpId,_tmpName,_tmpDescription,_tmpCoverUrl,_tmpInviteCode,_tmpCreatedBy)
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
