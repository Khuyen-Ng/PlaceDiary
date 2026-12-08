package com.placediary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.room.withTransaction

@Database(
    entities = [
        ProfileEntity::class,
        UserSettingsEntity::class,
        PlaceEntity::class,
        GroupEntity::class,
        GroupMemberEntity::class,
        CheckInEntity::class,
        CheckInPhotoEntity::class,
        NotificationEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun placeDao(): PlaceDao
    abstract fun checkInDao(): CheckInDao
    abstract fun groupDao(): GroupDao
    abstract fun notificationDao(): NotificationDao

    suspend fun <T> transaction(block: suspend () -> T): T = withTransaction(block)

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "placediary.db")
                .addMigrations(MIGRATION_1_2)
                .build()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE check_ins ADD COLUMN syncError TEXT")
            }
        }
    }
}
