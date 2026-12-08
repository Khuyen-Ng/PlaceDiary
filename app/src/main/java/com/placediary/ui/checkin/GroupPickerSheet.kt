package com.placediary.ui.checkin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.placediary.R
import com.placediary.data.local.GroupWithCount
import com.placediary.ui.components.Avatar
import com.placediary.ui.components.IconAction
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdIcon
import com.placediary.ui.theme.BgSurface
import com.placediary.ui.theme.BorderDefault
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.TextOnPrimary
import com.placediary.ui.theme.TextSecondary

/** Bottom sheet "Đăng check-in vào": chọn nhật ký cá nhân hoặc một nhóm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupPickerSheet(
    groups: List<GroupWithCount>,
    userName: String,
    selectedGroupId: String?,
    onConfirm: (groupId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var choice by remember { mutableStateOf(selectedGroupId) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BgSurface,
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Đăng check-in vào", style = PdText.H2, modifier = Modifier.weight(1f))
                IconAction(R.drawable.ic_x, onDismiss)
            }
            Text(
                "Kỷ niệm nhóm sẽ hiện với mọi thành viên trong nhóm.",
                style = PdText.Body.copy(color = TextSecondary),
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SpaceOption(
                    name = userName.ifBlank { "Bạn" },
                    title = "Cá nhân (${userName.ifBlank { "Bạn" }})",
                    subtitle = "Nhật ký riêng, chỉ mình bạn thấy",
                    selected = choice == null,
                    onClick = { choice = null },
                )
                groups.forEach { g ->
                    SpaceOption(
                        name = g.group.name,
                        title = g.group.name,
                        subtitle = "${g.memberCount} thành viên · ${g.placeCount} địa điểm",
                        selected = choice == g.group.id,
                        onClick = { choice = g.group.id },
                    )
                }
            }
            PdButton("Tiếp tục", { onConfirm(choice) }, Modifier.fillMaxWidth().padding(top = 20.dp))
        }
    }
}

@Composable
private fun SpaceOption(name: String, title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) BrandPrimarySoft else BgSurface)
            .border(if (selected) 2.dp else 1.dp, if (selected) BrandPrimary else BorderDefault, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(name, null, size = 44.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = PdText.H3, maxLines = 1)
            Text(subtitle, style = PdText.Body.copy(color = TextSecondary))
        }
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (selected) BrandPrimary else BgSurface)
                .border(2.dp, if (selected) BrandPrimary else BorderDefault, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) PdIcon(R.drawable.ic_check, tint = TextOnPrimary, size = 16.dp) }
    }
}
