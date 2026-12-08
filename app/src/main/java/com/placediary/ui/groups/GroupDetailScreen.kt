package com.placediary.ui.groups

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.local.CheckInDetail
import com.placediary.data.local.GroupWithCount
import com.placediary.data.local.MemberWithProfile
import com.placediary.ui.Fmt
import com.placediary.ui.SyncOnResume
import com.placediary.ui.appViewModel
import com.placediary.ui.authorName
import com.placediary.ui.chipKind
import com.placediary.ui.chipText
import com.placediary.ui.components.ButtonStyle
import com.placediary.ui.components.EmptyState
import com.placediary.ui.components.IconAction
import com.placediary.ui.components.MemoryRow
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.PhotoThumb
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.firstPhotoPath
import com.placediary.ui.isPendingSync
import com.placediary.ui.placeName
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.TextPrimary
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

class GroupDetailViewModel(c: AppContainer, id: String) : ViewModel() {
    val group: StateFlow<GroupWithCount?> =
        c.groupRepository.group(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val members: StateFlow<List<MemberWithProfile>> =
        c.groupRepository.members(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val checkIns: StateFlow<List<CheckInDetail>?> =
        c.diaryRepository.byGroup(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun GroupDetailScreen(
    groupId: String,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onOpenMemory: (String) -> Unit,
    onCheckIn: () -> Unit,
) {
    val vm = appViewModel(key = "group-$groupId") { GroupDetailViewModel(it, groupId) }
    val group by vm.group.collectAsStateWithLifecycle()
    val members by vm.members.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val g = group
    SyncOnResume()

    ScreenColumn {
        PdTopBar(g?.group?.name ?: "Nhóm", onBack = onBack, actions = {
            IconAction(R.drawable.ic_ellipsis, onSettings, tint = TextPrimary)
        })
        if (g == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(R.drawable.ic_users, "Không tìm thấy nhóm", "Bạn có thể đã rời khỏi nhóm này.")
            }
            return@ScreenColumn
        }

        val list = checkIns
        val sections = list.orEmpty().groupBy { YearMonth.from(Fmt.localDate(it.checkIn.visitedAt)) }
            .toSortedMap(compareByDescending { it })
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PhotoThumb(null, Modifier.fillMaxWidth().height(112.dp), tintIndex = 2, radius = 16.dp, iconSize = 28.dp, url = g.group.coverUrl)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AvatarStack(members, size = 36.dp)
                        Text("${g.memberCount} thành viên · ${g.placeCount} địa điểm", style = PdText.Body.copy(color = TextSecondary), modifier = Modifier.weight(1f))
                        PdButton(
                            "+ Mời", { shareInvite(context, g.group.name, g.group.inviteCode) },
                            Modifier.height(40.dp), style = ButtonStyle.Soft,
                        )
                    }
                }
            }
            if (list != null && list.isEmpty()) {
                item {
                    EmptyState(
                        R.drawable.ic_users, "Nhóm chưa có kỷ niệm nào",
                        "Cùng check-in nơi cả nhóm vừa ghé để bắt đầu nhật ký chung.",
                        Modifier.padding(top = 32.dp), "Check-in ngay", onCheckIn,
                    )
                }
            }
            sections.forEach { (month, items) ->
                item(key = "h-$month") {
                    Text("Tháng ${month.monthValue}, ${month.year}", style = PdText.BodySemiBold.copy(color = TextSecondary), modifier = Modifier.padding(top = 8.dp))
                }
                items(items, key = { it.checkIn.id }) { item ->
                    MemoryRow(
                        title = item.placeName(),
                        chipText = item.chipText(),
                        chipKind = item.chipKind(),
                        dateText = Fmt.date(item.checkIn.visitedAt),
                        rating = item.checkIn.rating,
                        subText = if (item.isPendingSync()) "Chờ đồng bộ" else item.authorName(),
                        photoPath = item.firstPhotoPath(),
                        tintIndex = item.checkIn.id.hashCode(),
                        onClick = { onOpenMemory(item.checkIn.id) },
                    )
                }
            }
        }
    }
}

fun shareInvite(context: android.content.Context, groupName: String, code: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "Tham gia nhóm \"$groupName\" trên PlaceDiary bằng mã mời: $code")
    }
    context.startActivity(Intent.createChooser(send, "Chia sẻ mã mời"))
}
