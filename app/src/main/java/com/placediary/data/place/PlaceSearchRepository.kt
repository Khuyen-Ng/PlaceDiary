package com.placediary.data.place

import android.location.Location
import com.placediary.data.local.PlaceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/** Một địa điểm tìm được từ OpenStreetMap, chưa lưu vào nhật ký. */
data class PlaceCandidate(
    val id: String,
    val name: String,
    val category: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Int?,
) {
    fun toEntity() = PlaceEntity(id, name, category, address, latitude, longitude)
}

data class ResolvedAddress(val full: String, val district: String)

/**
 * Tìm địa điểm bằng OpenStreetMap: Overpass cho "gần bạn", Nominatim cho tìm theo tên / địa chỉ.
 * Mọi hàm trả về Result để giao diện hiển thị lỗi và cho phép nhập tay.
 */
class PlaceSearchRepository {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val NOMINATIM = "https://nominatim.openstreetmap.org"
        private const val OVERPASS = "https://overpass-api.de/api/interpreter"
        private const val USER_AGENT = "PlaceDiary/1.0 (Android student project)"
        private const val NEARBY_RADIUS_M = 600
        private const val NEARBY_LIMIT = 15

        private val NEARBY_FILTER = listOf(
            "amenity~\"^(cafe|restaurant|fast_food|bar|pub|food_court|ice_cream)$\"",
            "tourism~\"^(attraction|museum|viewpoint|gallery|zoo|theme_park)$\"",
            "leisure~\"^(park|garden)$\"",
        )

        fun categoryLabel(key: String?, value: String?): String = when (value) {
            "cafe" -> "Cà phê"
            "restaurant", "food_court" -> "Nhà hàng"
            "fast_food", "ice_cream" -> "Quán ăn"
            "bar", "pub" -> "Quán bar"
            "park", "garden" -> "Công viên"
            "attraction", "museum", "viewpoint", "gallery", "zoo", "theme_park" -> "Tham quan"
            "hotel", "hostel", "guest_house" -> "Lưu trú"
            else -> if (key == "shop") "Cửa hàng" else "Địa điểm"
        }

        /** Cùng một địa điểm OSM luôn có cùng id để không bị lưu trùng. */
        fun osmId(type: String, id: Long): String =
            UUID.nameUUIDFromBytes("osm:$type:$id".toByteArray()).toString()

        fun newManualId(): String = UUID.randomUUID().toString()
    }

    // ---- Gần một toạ độ
    suspend fun nearby(lat: Double, lon: Double): Result<List<PlaceCandidate>> = runCatchingIo {
        val around = "(around:$NEARBY_RADIUS_M,$lat,$lon)"
        val body = NEARBY_FILTER.joinToString("") { "nwr$around[name][$it];" }
        val query = "[out:json][timeout:10];($body);out center 60;"
        val response = post(OVERPASS, "data=" + URLEncoder.encode(query, "UTF-8"))
        json.decodeFromString<OverpassResponse>(response).elements
            .mapNotNull { it.toCandidate(lat, lon) }
            .sortedBy { it.distanceMeters }
            .take(NEARBY_LIMIT)
    }

    // ---- Theo tên / địa chỉ
    suspend fun search(query: String, nearLat: Double?, nearLon: Double?): Result<List<PlaceCandidate>> =
        runCatchingIo {
            val params = buildString {
                append("q=").append(URLEncoder.encode(query.trim(), "UTF-8"))
                append("&format=jsonv2&addressdetails=1&limit=10&accept-language=vi")
                if (nearLat != null && nearLon != null) {
                    // viewbox chỉ để ưu tiên kết quả gần người dùng, không giới hạn cứng
                    val d = 0.25
                    append("&viewbox=${nearLon - d},${nearLat + d},${nearLon + d},${nearLat - d}")
                }
            }
            json.decodeFromString<List<NominatimPlace>>(get("$NOMINATIM/search?$params"))
                .map { it.toCandidate(nearLat, nearLon) }
        }

    // ---- Từ toạ độ ra địa chỉ
    suspend fun reverse(lat: Double, lon: Double): Result<ResolvedAddress> = runCatchingIo {
        val place = json.decodeFromString<NominatimPlace>(
            get("$NOMINATIM/reverse?lat=$lat&lon=$lon&format=jsonv2&addressdetails=1&zoom=18&accept-language=vi"),
        )
        ResolvedAddress(place.shortAddress(), place.address?.district().orEmpty())
    }

    // ---- HTTP
    private suspend fun <T> runCatchingIo(block: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun get(url: String): String = request(url, null)

    private fun post(url: String, body: String): String = request(url, body)

    private fun request(url: String, body: String?): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("User-Agent", USER_AGENT)
            if (body != null) {
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                conn.outputStream.use { it.write(body.toByteArray()) }
            }
            if (conn.responseCode !in 200..299) throw java.io.IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun distance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val out = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, out)
        return out[0].toInt()
    }

    // ---- DTO
    @Serializable
    private data class OverpassResponse(val elements: List<OverpassElement> = emptyList())

    @Serializable
    private data class OverpassElement(
        val type: String,
        val id: Long,
        val lat: Double? = null,
        val lon: Double? = null,
        val center: Center? = null,
        val tags: Map<String, String> = emptyMap(),
    ) {
        @Serializable
        data class Center(val lat: Double, val lon: Double)
    }

    private fun OverpassElement.toCandidate(fromLat: Double, fromLon: Double): PlaceCandidate? {
        val name = tags["name:vi"] ?: tags["name"] ?: return null
        val pLat = lat ?: center?.lat ?: return null
        val pLon = lon ?: center?.lon ?: return null
        val kind = listOf("amenity", "tourism", "leisure").firstOrNull { it in tags }
        val street = listOfNotNull(tags["addr:housenumber"], tags["addr:street"]).joinToString(" ")
        return PlaceCandidate(
            id = osmId(type, id),
            name = name,
            category = categoryLabel(kind, kind?.let { tags[it] }),
            address = street,
            latitude = pLat,
            longitude = pLon,
            distanceMeters = distance(fromLat, fromLon, pLat, pLon),
        )
    }

    @Serializable
    private data class NominatimPlace(
        @SerialName("osm_type") val osmType: String = "",
        @SerialName("osm_id") val osmId: Long = 0,
        val lat: String = "0",
        val lon: String = "0",
        val name: String = "",
        @SerialName("display_name") val displayName: String = "",
        val category: String? = null,
        val type: String? = null,
        val address: Address? = null,
    ) {
        @Serializable
        data class Address(
            val road: String? = null,
            @SerialName("house_number") val houseNumber: String? = null,
            val suburb: String? = null,
            @SerialName("city_district") val cityDistrict: String? = null,
            val quarter: String? = null,
            val county: String? = null,
            val town: String? = null,
            val city: String? = null,
            val state: String? = null,
        ) {
            fun district(): String = cityDistrict ?: county ?: suburb ?: quarter ?: town ?: city ?: state.orEmpty()
        }

        fun shortAddress(): String {
            val a = address ?: return displayName
            val parts = listOfNotNull(
                listOfNotNull(a.houseNumber, a.road).joinToString(" ").ifBlank { null },
                a.suburb ?: a.quarter,
                a.cityDistrict ?: a.county,
                a.city ?: a.town,
            ).distinct()
            return parts.joinToString(", ").ifBlank { displayName }
        }
    }

    private fun NominatimPlace.toCandidate(fromLat: Double?, fromLon: Double?): PlaceCandidate {
        val pLat = lat.toDoubleOrNull() ?: 0.0
        val pLon = lon.toDoubleOrNull() ?: 0.0
        return PlaceCandidate(
            id = osmId(osmType, osmId),
            name = name.ifBlank { displayName.substringBefore(",") },
            category = categoryLabel(category, type),
            address = shortAddress(),
            latitude = pLat,
            longitude = pLon,
            distanceMeters = if (fromLat != null && fromLon != null) distance(fromLat, fromLon, pLat, pLon) else null,
        )
    }
}
