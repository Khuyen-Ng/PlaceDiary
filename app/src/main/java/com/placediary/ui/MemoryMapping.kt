package com.placediary.ui

import com.placediary.data.local.CheckInDetail
import com.placediary.data.local.SyncState
import com.placediary.ui.components.ChipKind

/** Nhãn chip: tên nhóm hoặc "Cá nhân". */
fun CheckInDetail.chipText(): String = group?.name ?: "Cá nhân"

fun CheckInDetail.chipKind(): ChipKind = if (group != null) ChipKind.Group else ChipKind.Personal

fun CheckInDetail.placeName(): String = place?.name ?: "Địa điểm không xác định"

fun CheckInDetail.authorName(): String = author?.fullName?.takeIf { it.isNotBlank() } ?: "Thành viên cũ"

fun CheckInDetail.firstPhotoPath(): String? = sortedPhotos.firstOrNull()?.localPath

/** Khu vực hiển thị dưới tên quán: Quận 1, Hội An... lấy từ địa chỉ; không có thì dùng loại địa điểm. */
fun CheckInDetail.areaText(): String {
    val p = place ?: return ""
    val parts = p.address.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val admin = parts.firstOrNull { part ->
        listOf("Quận", "Huyện", "Thành phố", "Thị xã", "TP").any { part.startsWith(it, ignoreCase = true) }
    }
    return admin ?: parts.getOrNull(parts.size - 2) ?: parts.firstOrNull() ?: p.category
}

fun CheckInDetail.isPendingSync(): Boolean = checkIn.syncState == SyncState.PENDING
