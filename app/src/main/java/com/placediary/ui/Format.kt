package com.placediary.ui

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Định dạng hiển thị theo thói quen người Việt: ngày dd/MM/yyyy, tiền 120.000đ. */
object Fmt {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val dotSymbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '.' }
    private val moneyFormat = DecimalFormat("#,###", dotSymbols)
    private val commaSymbols = DecimalFormatSymbols(Locale.US).apply { decimalSeparator = ',' }

    fun localDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun date(millis: Long): String = dateFormat.format(localDate(millis))

    fun dateLong(millis: Long): String {
        val d = localDate(millis)
        val day = when (d.dayOfWeek) {
            DayOfWeek.MONDAY -> "Thứ hai"
            DayOfWeek.TUESDAY -> "Thứ ba"
            DayOfWeek.WEDNESDAY -> "Thứ tư"
            DayOfWeek.THURSDAY -> "Thứ năm"
            DayOfWeek.FRIDAY -> "Thứ sáu"
            DayOfWeek.SATURDAY -> "Thứ bảy"
            DayOfWeek.SUNDAY -> "Chủ nhật"
        }
        return "$day, ${dateFormat.format(d)}"
    }

    fun monthTitle(millis: Long): String {
        val d = localDate(millis)
        return "Tháng ${d.monthValue}, ${d.year}"
    }

    /** 120.000đ */
    fun money(value: Long): String = if (value <= 0) "0đ" else moneyFormat.format(value) + "đ"

    /** Gọn cho ô thống kê: 3,45tr / 450k. */
    fun moneyShort(value: Long): String = when {
        value >= 1_000_000 -> DecimalFormat("0.##", commaSymbols).format(value / 1_000_000.0) + "tr"
        value >= 1_000 -> DecimalFormat("0.#", commaSymbols).format(value / 1_000.0) + "k"
        else -> "${value}đ"
    }

    fun distance(meters: Int): String =
        if (meters < 1000) "$meters m" else DecimalFormat("0.0", commaSymbols).format(meters / 1000.0) + " km"

    /** "10 phút trước", "Hôm qua", "2 ngày trước"... */
    fun relativeTime(millis: Long, now: Long = System.currentTimeMillis()): String {
        val minutes = ChronoUnit.MINUTES.between(Instant.ofEpochMilli(millis), Instant.ofEpochMilli(now))
        val days = ChronoUnit.DAYS.between(localDate(millis), localDate(now))
        return when {
            minutes < 1 -> "Vừa xong"
            minutes < 60 -> "$minutes phút trước"
            days == 0L -> "${minutes / 60} giờ trước"
            days == 1L -> "Hôm qua"
            days < 7 -> "$days ngày trước"
            days < 14 -> "Tuần trước"
            else -> date(millis)
        }
    }

    /** "Hôm nay" cho ngày hiện tại, ngược lại dd/MM/yyyy. */
    fun dateOrToday(millis: Long): String =
        if (localDate(millis) == LocalDate.now(zone)) "Hôm nay" else date(millis)

    fun initials(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            words.isEmpty() -> "?"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> (words.first().take(1) + words.last().take(1)).uppercase()
        }
    }

    fun ratingText(rating: Int): String = "$rating.0"

    /** Nhãn khi chấm sao ở màn Tạo check-in. */
    fun ratingInputLabel(rating: Int): String = when (rating) {
        1 -> "Tệ"
        2 -> "Tạm được"
        3 -> "Bình thường"
        4 -> "Rất thích"
        5 -> "Tuyệt vời"
        else -> ""
    }

    /** Nhãn ở màn Chi tiết kỷ niệm. */
    fun ratingDetailLabel(rating: Int): String = when (rating) {
        1 -> "Không đáng quay lại"
        2 -> "Tạm được"
        3 -> "Có thể quay lại"
        4 -> "Rất đáng quay lại"
        5 -> "Nhất định quay lại"
        else -> ""
    }
}
