package com.placediary.data.remote

import com.placediary.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import kotlinx.serialization.json.Json

/** Thông tin cấu hình chưa được điền trong local.properties. */
class NotConfiguredException : IllegalStateException("Chưa cấu hình Supabase (SUPABASE_URL / SUPABASE_ANON_KEY).")

/** Tạo Supabase client một lần, khi cần dùng. */
class SupabaseProvider {
    val isConfigured: Boolean =
        BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    val client: SupabaseClient by lazy {
        if (!isConfigured) throw NotConfiguredException()
        createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) {
            // Phải gửi cả giá trị mặc định (vd position = 0, note rỗng) để upsert ghi đè đúng cột
            defaultSerializer = KotlinXSerializer(Json { encodeDefaults = true; ignoreUnknownKeys = true })
            install(Auth)
            install(Postgrest)
            install(Storage)
        }
    }
}
