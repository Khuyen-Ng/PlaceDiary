package com.placediary.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max

/**
 * Lưu ảnh kỷ niệm trong bộ nhớ riêng của app. Ảnh được thu nhỏ trước khi lưu
 * để tiết kiệm dung lượng và băng thông khi đồng bộ.
 */
class PhotoStorage(private val context: Context) {

    private val dir: File get() = File(context.filesDir, "photos").apply { mkdirs() }

    companion object {
        private const val MAX_EDGE = 1600
        private const val JPEG_QUALITY = 85
        private val EXIF_FORMAT = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")
    }

    fun fileFor(photoId: String): File = File(dir, "$photoId.jpg")

    /** Đọc ảnh người dùng chọn, thu nhỏ rồi nén thành JPEG. */
    suspend fun compress(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        val bitmap = decode(uri)
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        bitmap.recycle()
        out.toByteArray()
    }

    /** Đọc ảnh người dùng chọn rồi ghi thành file trong bộ nhớ app. Trả về đường dẫn tuyệt đối. */
    suspend fun import(uri: Uri, photoId: String): String = write(photoId, compress(uri))

    /** Thời điểm chụp ảnh (theo EXIF); null nếu ảnh không có thông tin này. */
    suspend fun readTakenDate(uri: Uri): Long? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                raw?.let { LocalDateTime.parse(it.trim(), EXIF_FORMAT).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
            }
        } catch (e: Exception) {
            null // ảnh không đọc được EXIF thì dùng ngày hiện tại
        }
    }

    /** Lưu một ảnh vào thư viện ảnh của điện thoại (Pictures/PlaceDiary). Trả về false nếu không lưu được. */
    suspend fun saveToGallery(path: String, displayName: String): Boolean = withContext(Dispatchers.IO) {
        val source = File(path)
        if (!source.exists()) return@withContext false
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PlaceDiary")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
        try {
            val out = resolver.openOutputStream(uri) ?: error("Không mở được tệp đích")
            out.use { source.inputStream().use { input -> input.copyTo(it) } }
            if (Build.VERSION.SDK_INT >= 29) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            false
        }
    }

    suspend fun write(photoId: String, bytes: ByteArray): String = withContext(Dispatchers.IO) {
        val file = fileFor(photoId)
        file.writeBytes(bytes)
        file.absolutePath
    }

    suspend fun read(path: String): ByteArray = withContext(Dispatchers.IO) { File(path).readBytes() }

    suspend fun exists(path: String?): Boolean =
        path != null && withContext(Dispatchers.IO) { File(path).exists() }

    suspend fun delete(path: String?) {
        if (path != null) withContext(Dispatchers.IO) { File(path).delete() }
    }

    suspend fun sizeOf(path: String?): Long =
        if (path == null) 0L else withContext(Dispatchers.IO) { File(path).length() }

    suspend fun clearAll() = withContext(Dispatchers.IO) { dir.listFiles()?.forEach { it.delete() } }

    /** ImageDecoder tự xoay ảnh theo EXIF và thu nhỏ ngay khi giải mã nên không tốn RAM. */
    private fun decode(uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val longest = max(info.size.width, info.size.height)
            if (longest > MAX_EDGE) {
                val ratio = MAX_EDGE.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * ratio).toInt().coerceAtLeast(1),
                    (info.size.height * ratio).toInt().coerceAtLeast(1),
                )
            }
        }
    }
}
