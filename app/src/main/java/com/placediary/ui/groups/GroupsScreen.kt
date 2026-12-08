package com.placediary.ui.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.local.GroupWithCount
import com.placediary.data.local.MemberWithProfile
import com.placediary.ui.SyncOnResume
import com.placediary.ui.appViewModel
import com.placediary.ui.components.ChipKind
import com.placediary.ui.components.EmptyState
import com.placediary.ui.components.IconAction
import com.placediary.ui.components.PdCard
import com.placediary.ui.components.PdChip
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PhotoThumb
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.components.SectionHeader
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class GroupRow(val group: GroupWithCount, val members: List<MemberWithProfile>, val isOwner: Boolean)

class GroupsViewModel(c: AppContainer) : ViewModel() {
    val rows: StateFlow<List<GroupRow>?> = combine(
        c.groupRepository.groups(), c.groupRepository.allMembers(), c.sessionStore.userId,
    ) { groups, members, me ->
        groups.map { g ->
            val mine = members.filter { it.member.groupId == g.group.id }
            GroupRow(g, mine, mine.isOwner(me))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun GroupsScreen(onCreate: () -> Unit, onJoin: () -> Unit, onOpenGroup: (String) -> Unit) {
    val vm = appViewModel { GroupsViewModel(it) }
    val rows by vm.rows.collectAsStateWithLifecycle()
    SyncOnResume()

    ScreenColumn {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Nhóm", style = PdText.H1, modifier = Modifier.weight(1f))
            IconAction(R.drawable.ic_plus, onCreate)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionCard(R.drawable.ic_plus, "Tạo nhóm mới", "Bạn là trưởng nhóm", onCreate, Modifier.weight(1f))
                ActionCard(R.drawable.ic_qr_code, "Tham gia nhóm", "Nhập mã hoặc quét QR", onJoin, Modifier.weight(1f))
            }
            val list = rows
            if (list != null) {
                SectionHeader("Nhóm của bạn (${list.size})")
                if (list.isEmpty()) {
                    EmptyState(
                        R.drawable.ic_users,
                        "Bạn chưa tham gia nhóm nào",
                        "Tạo nhóm mới hoặc nhập mã mời từ bạn bè để cùng lưu kỷ niệm.",
                        Modifier.padding(top = 24.dp),
                    )
                } else list.forEachIndexed { index, row -> GroupCard(row, index) { onOpenGroup(row.group.group.id) } }
            }
        }
    }
}

@Composable
private fun ActionCard(iconRes: Int, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PdCard(modifier, onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(BrandPrimarySoft), contentAlignment = Alignment.Center) {
                PdIcon(iconRes, tint = BrandPrimary, size = 22.dp)
            }
            Text(title, style = PdText.H3, modifier = Modifier.padding(top = 8.dp))
            Text(subtitle, style = PdText.Caption.copy(color = TextSecondary), maxLines = 1)
        }
    }
}

@Composable
private fun GroupCard(row: GroupRow, index: Int, onClick: () -> Unit) {
    val g = row.group
    PdCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                PhotoThumb(null, Modifier.size(60.dp), tintIndex = if (index % 2 == 0) 2 else 0, radius = 16.dp, url = g.group.coverUrl)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(g.group.name, style = PdText.H3, maxLines = 1)
                    Text("${g.memberCount} thành viên · ${g.placeCount} địa điểm", style = PdText.Body.copy(color = TextSecondary), maxLines = 1)
                    PdChip(if (row.isOwner) "Trưởng nhóm" else "Thành viên", if (row.isOwner) ChipKind.Group else ChipKind.Neutral)
                }
                PdIcon(R.drawable.ic_chevron_right, size = 20.dp)
            }
            AvatarStack(row.members, size = 30.dp)
        }
    }
}
