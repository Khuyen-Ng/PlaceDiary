package com.placediary.data

import com.placediary.data.remote.NotConfiguredException
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/** Chuyển lỗi kỹ thuật thành câu thông báo tiếng Việt cho người dùng. */
fun Throwable.toUserMessage(): String {
    val text = message.orEmpty()
    return when {
        this is NotConfiguredException -> "Ứng dụng chưa được cấu hình máy chủ."
        this is IOException || this is HttpRequestTimeoutException ->
            "Không có kết nối mạng. Vui lòng thử lại khi có mạng."
        "invalid_code" in text -> "Mã mời không đúng. Vui lòng kiểm tra lại."
        "not_authenticated" in text -> "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
        "invalid_name" in text -> "Tên nhóm không hợp lệ."
        else -> {
            val detail = "${this::class.simpleName}: ${text.lineSequence().firstOrNull().orEmpty().take(140)}"
            "Đã có lỗi xảy ra. Vui lòng thử lại.\n($detail)"
        }
    }
}

/** Giống runCatching nhưng không nuốt CancellationException của coroutine. */
inline fun <T> safeCall(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
