package com.placediary.ui.groups

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.placediary.data.local.MemberWithProfile
import com.placediary.data.local.MemberRole
import com.placediary.ui.Fmt
import com.placediary.ui.components.ButtonStyle
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdDialog
import com.placediary.ui.theme.BgSurface
import com.placediary.ui.theme.BrandPrimaryDark
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.TextSecondary

fun MemberWithProfile.displayName(): String = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Thành viên"

fun List<MemberWithProfile>.isOwner(userId: String?): Boolean =
    any { it.member.userId == userId && it.member.role == MemberRole.OWNER }

/** Dãy avatar chồng lên nhau; quá [max] thì hiện "+N". */
@Composable
fun AvatarStack(members: List<MemberWithProfile>, modifier: Modifier = Modifier, max: Int = 4, size: Dp = 28.dp) {
    val shown = if (members.size > max) members.take(max - 1) else members
    Row(modifier, horizontalArrangement = Arrangement.spacedBy((-8).dp), verticalAlignment = Alignment.CenterVertically) {
        shown.forEach { m ->
            Box(Modifier.size(size).clip(CircleShape).background(BrandPrimarySoft).border(2.dp, BgSurface, CircleShape), contentAlignment = Alignment.Center) {
                Text(Fmt.initials(m.displayName()), style = PdText.LabelNav.copy(color = BrandPrimaryDark))
            }
        }
        if (members.size > max) {
            Box(Modifier.size(size).clip(CircleShape).background(BrandPrimarySoft).border(2.dp, BgSurface, CircleShape), contentAlignment = Alignment.Center) {
                Text("+${members.size - shown.size}", style = PdText.LabelNav.copy(color = BrandPrimaryDark))
            }
        }
    }
}

/** Mã QR chứa mã mời của nhóm. */
@Composable
fun QrDialog(code: String, groupName: String, onDismiss: () -> Unit) {
    val bitmap = remember(code) { qrBitmap(code, 640) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(BgSurface).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(groupName, style = PdText.Title, textAlign = TextAlign.Center)
            Text("Quét mã này để tham gia nhóm", style = PdText.Body.copy(color = TextSecondary), modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
            Image(bitmap.asImageBitmap(), contentDescription = "Mã QR mời vào nhóm", modifier = Modifier.size(220.dp))
            Text(code, style = PdText.H2.copy(color = BrandPrimaryDark, letterSpacing = androidx.compose.ui.unit.TextUnit(4f, androidx.compose.ui.unit.TextUnitType.Sp)), modifier = Modifier.padding(top = 12.dp))
            PdButton("Đóng", onDismiss, Modifier.fillMaxWidth().padding(top = 16.dp), style = ButtonStyle.Outline)
        }
    }
}

private fun qrBitmap(text: String, size: Int): Bitmap {
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
    val pixels = IntArray(size * size) { i -> if (matrix.get(i % size, i / size)) AndroidColor.BLACK else AndroidColor.WHITE }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

/** Hộp thoại xác nhận chung cho các thao tác nhóm. */
@Composable
fun ConfirmDialog(
    iconRes: Int,
    danger: Boolean,
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    PdDialog(
        iconRes = iconRes,
        iconBackground = if (danger) com.placediary.ui.theme.StatusDangerSoft else BrandPrimarySoft,
        iconTint = if (danger) com.placediary.ui.theme.StatusDanger else BrandPrimaryDark,
        title = title,
        message = message,
        primaryLabel = confirmLabel,
        primaryStyle = if (danger) ButtonStyle.Danger else ButtonStyle.Primary,
        onPrimary = onConfirm,
        secondaryLabel = "Hủy",
        onSecondary = onDismiss,
        onDismiss = onDismiss,
    )
}
