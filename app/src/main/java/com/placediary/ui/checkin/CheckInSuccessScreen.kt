package com.placediary.ui.checkin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.placediary.R
import com.placediary.data.local.CheckInDetail
import com.placediary.ui.Fmt
import com.placediary.ui.areaText
import com.placediary.ui.chipKind
import com.placediary.ui.chipText
import com.placediary.ui.components.ButtonStyle
import com.placediary.ui.components.MemoryRow
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdSnackbarHost
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.components.showShort
import com.placediary.ui.firstPhotoPath
import com.placediary.ui.placeName
import com.placediary.ui.rememberContainer
import com.placediary.ui.theme.BgMuted
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimaryDark
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.TextSecondary

@Composable
fun CheckInSuccessScreen(
    checkInId: String,
    savedOffline: Boolean,
    onViewMemory: (String) -> Unit,
    onHome: () -> Unit,
) {
    val container = rememberContainer()
    val detail by remember(checkInId) { container.diaryRepository.detail(checkInId) }.collectAsStateWithLifecycle(null)
    val all by remember { container.diaryRepository.all() }.collectAsStateWithLifecycle(emptyList())
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(savedOffline) { if (savedOffline) snackbar.showShort("Đã lưu bản nháp trên máy") }

    val item: CheckInDetail? = detail
    val groupName = item?.group?.name
    // Số địa điểm khác nhau của nhóm (hoặc của cá nhân) tính cả kỷ niệm vừa lưu
    val placeTotal = item?.let { current ->
        all.filter { it.checkIn.groupId == current.checkIn.groupId && (current.checkIn.groupId != null || it.checkIn.userId == current.checkIn.userId) }
            .map { it.checkIn.placeId }.distinct().size
    } ?: 0

    ScreenColumn {
        Box(Modifier.weight(1f)) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(104.dp).clip(CircleShape).background(BrandPrimarySoft), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(BrandPrimary), contentAlignment = Alignment.Center) {
                        PdIcon(R.drawable.ic_check, tint = androidx.compose.ui.graphics.Color.White, size = 34.dp)
                    }
                }
                Text("Đã lưu kỷ niệm!", style = PdText.H1, modifier = Modifier.padding(top = 24.dp))
                Text(
                    if (groupName != null) "Kỷ niệm đã được thêm vào nhật ký của $groupName. Cả nhóm sẽ thấy kỷ niệm này."
                    else "Kỷ niệm đã được thêm vào nhật ký cá nhân của bạn.",
                    style = PdText.Body.copy(color = TextSecondary),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (item != null) {
                    MemoryRow(
                        title = item.placeName(),
                        chipText = item.chipText(),
                        chipKind = item.chipKind(),
                        dateText = Fmt.date(item.checkIn.visitedAt),
                        rating = item.checkIn.rating,
                        subText = if (item.checkIn.cost > 0) Fmt.money(item.checkIn.cost) else item.areaText(),
                        photoPath = item.firstPhotoPath(),
                        tintIndex = 0,
                        onClick = { onViewMemory(checkInId) },
                        modifier = Modifier.padding(top = 24.dp),
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).background(BgMuted).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PdIcon(R.drawable.ic_chart_column, tint = BrandPrimaryDark, size = 20.dp)
                        Text(
                            if (groupName != null) "Nhóm đã ghé $placeTotal địa điểm" else "Bạn đã ghé $placeTotal địa điểm",
                            style = PdText.BodySemiBold,
                        )
                    }
                }
            }
            PdSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
        }
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PdButton("Xem kỷ niệm", { onViewMemory(checkInId) }, Modifier.fillMaxWidth())
            PdButton("Về trang chủ", onHome, Modifier.fillMaxWidth(), style = ButtonStyle.Outline)
        }
    }
}
