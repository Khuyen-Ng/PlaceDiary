package com.placediary.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.local.NotificationEntity
import com.placediary.data.local.NotificationType
import com.placediary.ui.Fmt
import com.placediary.ui.appViewModel
import com.placediary.ui.components.EmptyState
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.theme.BgSurface
import com.placediary.ui.theme.BrandGroup
import com.placediary.ui.theme.BrandGroupSoft
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusStar
import com.placediary.ui.theme.StatusWarningSoft
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModel(private val c: AppContainer) : ViewModel() {
    val items: StateFlow<List<NotificationEntity>?> = c.sessionStore.userId.filterNotNull()
        .flatMapLatest { c.notificationRepository.notifications(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun open(item: NotificationEntity) {
        viewModelScope.launch { c.notificationRepository.markRead(item) }
    }

    fun markAllRead() {
        viewModelScope.launch { c.sessionStore.currentUserId()?.let { c.notificationRepository.markAllRead(it) } }
    }
}

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onOpenMemory: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onCheckInAt: (placeId: String) -> Unit,
) {
    val vm = appViewModel { NotificationsViewModel(it) }
    val items by vm.items.collectAsStateWithLifecycle()

    ScreenColumn {
        PdTopBar("Thông báo", onBack = onBack, actions = {
            if (items.orEmpty().any { !it.isRead }) {
                Text(
                    "Đọc hết",
                    style = PdText.BodySemiBold.copy(color = BrandPrimary),
                    modifier = Modifier.clickable(onClick = vm::markAllRead).padding(8.dp),
                )
            }
        })
        val list = items
        when {
            list == null -> Unit
            list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    R.drawable.ic_bell, "Chưa có thông báo",
                    "Hoạt động mới của nhóm và gợi ý lưu kỷ niệm sẽ hiện ở đây.",
                )
            }
            else -> {
                val today = LocalDate.now()
                val (recent, earlier) = list.partition { Fmt.localDate(it.createdAt) == today }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    if (recent.isNotEmpty()) {
                        item { Header("Hôm nay") }
                        items(recent, key = { it.id }) { NotificationRow(it, vm, onOpenMemory, onOpenGroup, onCheckInAt) }
                    }
                    if (earlier.isNotEmpty()) {
                        item { Header("Trước đó") }
                        items(earlier, key = { it.id }) { NotificationRow(it, vm, onOpenMemory, onOpenGroup, onCheckInAt) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(text, style = PdText.BodySemiBold.copy(color = TextSecondary), modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
}

@Composable
private fun NotificationRow(
    item: NotificationEntity,
    vm: NotificationsViewModel,
    onOpenMemory: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onCheckInAt: (String) -> Unit,
) {
    val (iconRes, bg, fg) = when (item.type) {
        NotificationType.MEMBER_JOINED -> Triple(R.drawable.ic_users, BrandGroupSoft, BrandGroup)
        NotificationType.CHECKIN_SUGGESTION -> Triple(R.drawable.ic_map_pin, StatusWarningSoft, StatusStar)
        else -> Triple(R.drawable.ic_map_pin, BrandPrimarySoft, BrandPrimary)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (item.isRead) Color.Transparent else BgSurface)
            .clickable {
                vm.open(item)
                val ref = item.refId
                if (ref != null) when (item.type) {
                    NotificationType.GROUP_CHECKIN -> onOpenMemory(ref)
                    NotificationType.MEMBER_JOINED -> onOpenGroup(ref)
                    NotificationType.CHECKIN_SUGGESTION -> onCheckInAt(ref)
                }
            }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            PdIcon(iconRes, tint = fg, size = 20.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.content, style = PdText.H3.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium))
            if (item.detail.isNotBlank()) Text(item.detail, style = PdText.Body.copy(color = TextSecondary))
            Text(Fmt.relativeTime(item.createdAt), style = PdText.Body.copy(color = TextSecondary))
        }
        if (!item.isRead) Box(Modifier.padding(top = 4.dp).size(8.dp).clip(CircleShape).background(BrandPrimary))
    }
}
