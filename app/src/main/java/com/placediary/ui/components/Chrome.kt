package com.placediary.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.placediary.R
import com.placediary.ui.theme.BgCanvas
import com.placediary.ui.theme.BgSurface
import com.placediary.ui.theme.BorderDefault
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimaryDark
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.TextOnPrimary
import com.placediary.ui.theme.TextPrimary
import com.placediary.ui.theme.TextSecondary

/** Nền canvas + chừa chỗ cho thanh trạng thái. Mọi màn hình bắt đầu từ đây. */
@Composable
fun ScreenColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().background(BgCanvas).statusBarsPadding()) { content() }
}

/** Thanh tiêu đề: mũi tên quay lại + tiêu đề + các nút bên phải. */
@Composable
fun PdTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconAction(R.drawable.ic_arrow_left, onBack, tint = TextPrimary)
            Box(Modifier.width(8.dp))
        }
        Text(title, style = PdText.Title, modifier = Modifier.weight(1f), maxLines = 1)
        actions()
    }
}

@Composable
fun IconAction(iconRes: Int, onClick: () -> Unit, tint: Color = TextPrimary, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { PdIcon(iconRes, tint = tint) }
}

enum class MainTab { Home, Groups, Profile }

@Composable
fun BottomNavBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(BgSurface)
            .navigationBarsPadding(),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderDefault))
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            NavItem(MainTab.Home, "Home", R.drawable.ic_house, selected, onSelect)
            NavItem(MainTab.Groups, "Nhóm", R.drawable.ic_users, selected, onSelect)
            NavItem(MainTab.Profile, "Hồ sơ", R.drawable.ic_user, selected, onSelect)
        }
    }
}

@Composable
private fun RowScope.NavItem(
    tab: MainTab,
    label: String,
    iconRes: Int,
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
) {
    val isSelected = tab == selected
    Column(
        Modifier
            .weight(1f)
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(tab) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .width(54.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(if (isSelected) BrandPrimarySoft else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { PdIcon(iconRes, tint = if (isSelected) BrandPrimaryDark else TextSecondary) }
        Text(
            label,
            style = PdText.LabelNav.copy(
                color = if (isSelected) BrandPrimaryDark else TextSecondary,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** Dải đen báo ngoại tuyến phía trên danh sách. */
@Composable
fun OfflineBanner(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(TextPrimary)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PdIcon(R.drawable.ic_wifi_off, tint = Color.White, size = 18.dp)
        Text(text, style = PdText.BodyMedium.copy(color = Color.White))
    }
}

/** Màn hình / vùng trống: icon tròn + tiêu đề + mô tả + nút tuỳ chọn. */
@Composable
fun EmptyState(
    iconRes: Int,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(96.dp).clip(CircleShape).background(BrandPrimarySoft),
            contentAlignment = Alignment.Center,
        ) { PdIcon(iconRes, tint = BrandPrimary, size = 44.dp) }
        Text(title, style = PdText.Title, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 24.dp))
        Text(
            message,
            style = PdText.Body.copy(color = TextSecondary),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (actionLabel != null && onAction != null) {
            PdButton(actionLabel, onAction, Modifier.padding(top = 24.dp).width(200.dp))
        }
    }
}

/** Hộp thoại xác nhận theo mẫu của Figma: icon tròn, tiêu đề, mô tả, hai nút xếp dọc. */
@Composable
fun PdDialog(
    iconRes: Int,
    iconBackground: Color,
    iconTint: Color,
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
    onDismiss: () -> Unit,
    primaryStyle: ButtonStyle = ButtonStyle.Primary,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(BgSurface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(iconBackground), contentAlignment = Alignment.Center) {
                PdIcon(iconRes, tint = iconTint, size = 28.dp)
            }
            Text(title, style = PdText.Title, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
            Text(
                message,
                style = PdText.Body.copy(color = TextSecondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
            )
            PdButton(primaryLabel, onPrimary, Modifier.fillMaxWidth(), style = primaryStyle)
            PdButton(secondaryLabel, onSecondary, Modifier.fillMaxWidth().padding(top = 12.dp), style = ButtonStyle.Outline)
        }
    }
}

/** Thanh thông báo ngắn màu đen có nút hành động ("OK", "Hoàn tác"). */
@Composable
fun PdSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data: SnackbarData ->
        Snackbar(
            modifier = Modifier.padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            containerColor = TextPrimary,
            contentColor = TextOnPrimary,
            actionContentColor = TextOnPrimary,
            action = data.visuals.actionLabel?.let { label ->
                {
                    Text(
                        label,
                        style = PdText.BodySemiBold.copy(color = TextOnPrimary),
                        modifier = Modifier.clickable { data.performAction() }.padding(12.dp),
                    )
                }
            },
        ) { Text(data.visuals.message, style = PdText.BodyMedium.copy(color = TextOnPrimary)) }
    }
}

suspend fun SnackbarHostState.showShort(message: String, actionLabel: String? = "OK") =
    showSnackbar(message, actionLabel, duration = SnackbarDuration.Short)

/** Dòng cảnh báo vàng / đỏ ở Nhật ký khi có dữ liệu chờ đồng bộ. */
@Composable
fun NoticeStrip(
    iconRes: Int,
    text: String,
    background: Color,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PdIcon(iconRes, tint = tint, size = 20.dp)
        Text(text, style = PdText.BodyMedium.copy(color = TextPrimary))
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = PdText.H2, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                style = PdText.CaptionSemiBold.copy(color = BrandPrimary),
                modifier = Modifier.clickable(onClick = onAction).padding(vertical = 4.dp),
            )
        }
    }
}

@Composable
fun BottomActionBar(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().background(BgSurface).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderDefault))
        Box(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun InfoBox(iconRes: Int, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BrandPrimarySoft)
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PdIcon(iconRes, tint = BrandPrimaryDark, size = 20.dp)
        Text(text, style = PdText.Body.copy(color = BrandPrimaryDark))
    }
}

@Composable
fun BorderedRow(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
