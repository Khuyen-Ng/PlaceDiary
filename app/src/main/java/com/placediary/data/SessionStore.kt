package com.placediary.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "session")

/** Dữ liệu nhỏ cần nhớ giữa các lần mở app: người dùng hiện tại, đã xem màn xin quyền chưa, cờ chờ đồng bộ. */
class SessionStore(private val context: Context) {

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val SETTINGS_DIRTY = booleanPreferencesKey("settings_dirty")
        val PROFILE_DIRTY = booleanPreferencesKey("profile_dirty")
        val LAST_NOTIFIED_AT = longPreferencesKey("last_notified_at")
    }

    private val store get() = context.dataStore.data

    /** null = chưa đăng nhập. */
    val userId: Flow<String?> = store.map { it[Keys.USER_ID] }
    val onboardingDone: Flow<Boolean> = store.map { it[Keys.ONBOARDING_DONE] ?: false }

    suspend fun currentUserId(): String? = userId.first()
    suspend fun isSettingsDirty(): Boolean = store.first()[Keys.SETTINGS_DIRTY] ?: false
    suspend fun isProfileDirty(): Boolean = store.first()[Keys.PROFILE_DIRTY] ?: false

    /** Mốc thời gian thông báo gần nhất đã hiện ra hệ thống; null nếu chưa từng. */
    suspend fun lastNotifiedAt(): Long? = store.first()[Keys.LAST_NOTIFIED_AT]
    suspend fun setLastNotifiedAt(millis: Long) = context.dataStore.edit { it[Keys.LAST_NOTIFIED_AT] = millis }

    suspend fun setUserId(id: String) = context.dataStore.edit { it[Keys.USER_ID] = id }
    suspend fun setOnboardingDone() = context.dataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    suspend fun setSettingsDirty(dirty: Boolean) = context.dataStore.edit { it[Keys.SETTINGS_DIRTY] = dirty }
    suspend fun setProfileDirty(dirty: Boolean) = context.dataStore.edit { it[Keys.PROFILE_DIRTY] = dirty }

    /** Đăng xuất: xóa người dùng và cờ chờ đồng bộ, giữ trạng thái đã xem màn xin quyền. */
    suspend fun clearUser() = context.dataStore.edit {
        it.remove(Keys.USER_ID)
        it.remove(Keys.SETTINGS_DIRTY)
        it.remove(Keys.PROFILE_DIRTY)
        it.remove(Keys.LAST_NOTIFIED_AT)
    }
}
