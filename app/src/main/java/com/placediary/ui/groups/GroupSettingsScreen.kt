package com.placediary.ui.groups

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.local.GroupWithCount
import com.placediary.data.local.MemberRole
import com.placediary.data.local.MemberWithProfile
import com.placediary.data.toUserMessage
import com.placediary.ui.Fmt
import com.placediary.ui.SyncOnResume
import com.placediary.ui.appViewModel
import com.placediary.ui.components.Avatar
import com.placediary.ui.components.ButtonStyle
import com.placediary.ui.components.ChipKind
import com.placediary.ui.components.IconAction
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdChip
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdSnackbarHost
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.components.showShort
import com.placediary.ui.theme.BorderDefault
import com.placediary.ui.theme.BrandPrimaryDark
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.TextPrimary
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Thao tác đang chờ người dùng xác nhận. */
private sealed interface Pending {
    data object Leave : Pending
    data object Delete : Pending
    data object Regenerate : Pending
    data object MustTransfer : Pending
    data class Remove(val member: MemberWithProfile) : Pending
    data class Transfer(val member: MemberWithProfile) : Pending
}

class GroupSettingsViewModel(private val c: AppContainer, private val id: String) : ViewModel() {
    val group: StateFlow<GroupWithCount?> =
        c.groupRepository.group(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val members: StateFlow<List<MemberWithProfile>> =
        c.groupRepository.members(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val userId: StateFlow<String?> = c.sessionStore.userId.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var busy by mutableStateOf(false)
        private set

    /** Chạy một thao tác cần mạng; trả về thông báo lỗi (null nếu thành công). */
    fun run(action: suspend () -> Result<Unit>, onDone: (error: String?) -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            val result = action()
            busy = false
            onDone(result.exceptionOrNull()?.let { if ("owner_must_transfer" in it.message.orEmpty()) OWNER_MUST_TRANSFER else it.toUserMessage() })
        }
    }

    fun leave() = c.groupRepository.let { repo -> suspend { repo.leave(id) } }
    fun delete() = c.groupRepository.let { repo -> suspend { repo.delete(id) } }
    fun regenerate() = c.groupRepository.let { repo -> suspend { repo.regenerateInviteCode(id) } }
    fun remove(member: MemberWithProfile) = c.groupRepository.let { repo -> suspend { repo.removeMember(member.member.id) } }
    fun transfer(member: MemberWithProfile) = c.groupRepository.let { repo -> suspend { repo.transferOwnership(id, member.member.userId) } }

    companion object {
        const val OWNER_MUST_TRANSFER = "owner_must_transfer"
    }
}

@Composable
fun GroupSettingsScreen(groupId: String, onBack: () -> Unit, onEdit: () -> Unit, onLeftGroup: () -> Unit) {
    val vm = appViewModel(key = "group-settings-$groupId") { GroupSettingsViewModel(it, groupId) }
    val group by vm.group.collectAsStateWithLifecycle()
    val members by vm.members.collectAsStateWithLifecycle()
    val me by vm.userId.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Pending?>(null) }
    var qr by remember { mutableStateOf(false) }

    val g = group
    val isOwner = members.isOwner(me)
    SyncOnResume()

    fun perform(action: suspend () -> Result<Unit>, success: String?, leaves: Boolean = false) {
        pending = null
        vm.run(action) { error ->
            when {
                error == GroupSettingsViewModel.OWNER_MUST_TRANSFER -> pending = Pending.MustTransfer
                error != null -> scope.launch { snackbar.showShort(error) }
                leaves -> onLeftGroup()
                success != null -> scope.launch { snackbar.showShort(success) }
            }
        }
    }

    ScreenColumn {
        PdTopBar("Cài đặt nhóm", onBack = onBack)
        if (g == null) return@ScreenColumn
        Box(Modifier.weight(1f)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                InviteCard(
                    code = g.group.inviteCode,
                    onCopy = {
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                            .setPrimaryClip(ClipData.newPlainText("Mã mời", g.group.inviteCode))
                        scope.launch { snackbar.showShort("Đã sao chép mã mời") }
                    },
                    onQr = { qr = true },
                    onShare = { shareInvite(context, g.group.name, g.group.inviteCode) },
                )
                Text("Thành viên (${members.size})", style = PdText.H2, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
                members.forEach { m ->
                    MemberRow(m, isMe = m.member.userId == me, canManage = isOwner && m.member.userId != me,
                        onTransfer = { pending = Pending.Transfer(m) }, onRemove = { pending = Pending.Remove(m) })
                }
                if (isOwner) {
                    SettingRow(R.drawable.ic_square_pen, "Đổi tên, ảnh bìa nhóm", onEdit)
                    SettingRow(R.drawable.ic_lock, "Tạo lại mã mời") { pending = Pending.Regenerate }
                }
                Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PdButton("Rời nhóm", { pending = if (isOwner && members.size > 1) Pending.MustTransfer else Pending.Leave }, Modifier.weight(1f), style = ButtonStyle.Outline)
                    if (isOwner) PdButton("Xóa nhóm", { pending = Pending.Delete }, Modifier.weight(1f), style = ButtonStyle.Danger)
                }
                if (isOwner) {
                    Text(
                        "Trưởng nhóm cần chuyển quyền cho người khác trước khi rời nhóm.",
                        style = PdText.Caption.copy(color = TextSecondary),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
                    )
                }
            }
            PdSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 8.dp))
        }
    }

    if (qr && g != null) QrDialog(g.group.inviteCode, g.group.name) { qr = false }

    when (val p = pending) {
        null -> Unit
        Pending.Leave -> ConfirmDialog(
            R.drawable.ic_log_out, true, "Rời nhóm này?",
            "Bạn sẽ không còn xem được nhật ký chung. Kỷ niệm bạn đã đăng vẫn được giữ trong nhật ký cá nhân.",
            "Rời nhóm", { perform(vm.leave(), null, leaves = true) }, { pending = null },
        )
        Pending.Delete -> ConfirmDialog(
            R.drawable.ic_trash_2, true, "Xóa nhóm này?",
            "Nhóm sẽ bị xóa với mọi thành viên. Kỷ niệm của mỗi người được giữ lại trong nhật ký cá nhân.",
            "Xóa nhóm", { perform(vm.delete(), null, leaves = true) }, { pending = null },
        )
        Pending.Regenerate -> ConfirmDialog(
            R.drawable.ic_lock, false, "Tạo lại mã mời?",
            "Mã mời cũ sẽ không còn dùng được. Thành viên hiện tại không bị ảnh hưởng.",
            "Tạo lại mã", { perform(vm.regenerate(), "Đã tạo mã mời mới") }, { pending = null },
        )
        Pending.MustTransfer -> ConfirmDialog(
            R.drawable.ic_crown, false, "Chuyển quyền trước khi rời",
            "Bạn là trưởng nhóm. Hãy chuyển quyền cho một thành viên khác (nút ⋮ cạnh tên họ) rồi mới rời nhóm.",
            "Đã hiểu", { pending = null }, { pending = null },
        )
        is Pending.Remove -> ConfirmDialog(
            R.drawable.ic_trash_2, true, "Xóa ${p.member.displayName()} khỏi nhóm?",
            "Họ sẽ không còn xem được nhật ký chung. Kỷ niệm họ đã đăng được giữ trong nhật ký cá nhân của họ.",
            "Xóa khỏi nhóm", { perform(vm.remove(p.member), "Đã xóa thành viên") }, { pending = null },
        )
        is Pending.Transfer -> ConfirmDialog(
            R.drawable.ic_crown, false, "Chuyển quyền trưởng nhóm?",
            "${p.member.displayName()} sẽ trở thành trưởng nhóm, bạn trở thành thành viên.",
            "Chuyển quyền", { perform(vm.transfer(p.member), "Đã chuyển quyền trưởng nhóm") }, { pending = null },
        )
    }
}

@Composable
private fun InviteCard(code: String, onCopy: () -> Unit, onQr: () -> Unit, onShare: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(BrandPrimarySoft).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Mã mời nhóm", style = PdText.BodySemiBold.copy(color = BrandPrimaryDark))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                code,
                style = PdText.H1.copy(fontSize = androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp), color = BrandPrimaryDark, letterSpacing = androidx.compose.ui.unit.TextUnit(4f, androidx.compose.ui.unit.TextUnitType.Sp)),
                modifier = Modifier.weight(1f),
            )
            RoundIcon(R.drawable.ic_copy, onCopy)
            RoundIcon(R.drawable.ic_qr_code, onQr)
        }
        PdButton("Chia sẻ mã mời", onShare, Modifier.fillMaxWidth())
    }
}

@Composable
private fun RoundIcon(iconRes: Int, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        PdIcon(iconRes, tint = BrandPrimaryDark, size = 20.dp)
    }
}

@Composable
private fun MemberRow(member: MemberWithProfile, isMe: Boolean, canManage: Boolean, onTransfer: () -> Unit, onRemove: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val owner = member.member.role == MemberRole.OWNER
    Column {
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(member.displayName(), member.profile?.avatarUrl, size = 36.dp)
            Column(Modifier.weight(1f)) {
                Text(member.displayName() + if (isMe) " (Bạn)" else "", style = PdText.H3.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), maxLines = 1)
                Text("Tham gia ${Fmt.date(member.member.joinedAt)}", style = PdText.Body.copy(color = TextSecondary))
            }
            PdChip(if (owner) "Trưởng nhóm" else "Thành viên", if (owner) ChipKind.Group else ChipKind.Neutral)
            if (canManage) {
                Box {
                    IconAction(R.drawable.ic_ellipsis, { menu = true }, tint = TextSecondary)
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Chuyển quyền trưởng nhóm", style = PdText.Body) }, onClick = { menu = false; onTransfer() })
                        DropdownMenuItem(text = { Text("Xóa khỏi nhóm", style = PdText.Body.copy(color = StatusDanger)) }, onClick = { menu = false; onRemove() })
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderDefault))
    }
}

@Composable
private fun SettingRow(iconRes: Int, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PdIcon(iconRes, tint = TextSecondary, size = 22.dp)
            Text(label, style = PdText.Input.copy(color = TextPrimary), modifier = Modifier.weight(1f))
            PdIcon(R.drawable.ic_chevron_right, size = 20.dp)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderDefault))
    }
}
