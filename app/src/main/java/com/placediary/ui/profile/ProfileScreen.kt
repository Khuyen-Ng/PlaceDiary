package com.placediary.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.local.ProfileEntity
import com.placediary.data.toUserMessage
import com.placediary.ui.appViewModel
import com.placediary.ui.components.Avatar
import com.placediary.ui.components.ButtonStyle
import com.placediary.ui.components.IconAction
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdCard
import com.placediary.ui.components.PdDialog
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdTextField
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.theme.BgSurface
import com.placediary.ui.theme.BorderDefault
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimaryDark
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.StatusDangerSoft
import com.placediary.ui.theme.StatusWarningSoft
import com.placediary.ui.theme.StatusStar
import com.placediary.ui.theme.TextPrimary
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(private val c: AppContainer) : ViewModel() {
    private val userId = c.sessionStore.userId.filterNotNull()
    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val profile: StateFlow<ProfileEntity?> = userId.flatMapLatest { c.profileRepository.profile(it) }.state(null)
    val placeCount: StateFlow<Int> = userId.flatMapLatest { c.diaryRepository.placeCount(it) }.state(0)
    val visitCount: StateFlow<Int> = userId.flatMapLatest { c.diaryRepository.visitCount(it) }.state(0)
    val groupCount: StateFlow<Int> = c.groupRepository.groups().map { it.size }.state(0)
    val unsyncedCount: StateFlow<Int> = c.diaryRepository.unsyncedCount().state(0)

    fun rename(name: String) {
        viewModelScope.launch { c.sessionStore.currentUserId()?.let { c.profileRepository.updateName(it, name) } }
    }

    fun signOut() {
        viewModelScope.launch { c.authRepository.signOut() }
    }

    var deleting by mutableStateOf(false)
        private set

    /** Xóa tài khoản; trả về mã lỗi / thông báo lỗi (null nếu thành công, khi đó app tự về màn đăng nhập). */
    fun deleteAccount(onDone: (error: String?) -> Unit) {
        if (deleting) return
        deleting = true
        viewModelScope.launch {
            val result = c.authRepository.deleteAccount()
            deleting = false
            onDone(result.exceptionOrNull()?.let { if (OWNER_MUST_TRANSFER in it.message.orEmpty()) OWNER_MUST_TRANSFER else it.toUserMessage() })
        }
    }

    companion object {
        const val OWNER_MUST_TRANSFER = "owner_must_transfer"
    }
}

@Composable
fun ProfileScreen(onOpenGroups: () -> Unit, onOpenJournal: () -> Unit, onOpenSettings: () -> Unit) {
    val vm = appViewModel { ProfileViewModel(it) }
    val profile by vm.profile.collectAsStateWithLifecycle()
    val places by vm.placeCount.collectAsStateWithLifecycle()
    val visits by vm.visitCount.collectAsStateWithLifecycle()
    val groups by vm.groupCount.collectAsStateWithLifecycle()
    val unsynced by vm.unsyncedCount.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    val name = profile?.fullName?.ifBlank { null } ?: "Bạn"

    ScreenColumn {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Hồ sơ", style = PdText.H1, modifier = Modifier.weight(1f))
            IconAction(R.drawable.ic_sliders_vertical, onOpenSettings, tint = TextPrimary)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Avatar(name, profile?.avatarUrl, size = 88.dp)
            Text(name, style = PdText.H2, modifier = Modifier.padding(top = 12.dp))
            Text(profile?.email.orEmpty(), style = PdText.Body.copy(color = TextSecondary), modifier = Modifier.padding(top = 2.dp))
            Text(
                "Chỉnh sửa hồ sơ",
                style = PdText.BodySemiBold.copy(color = BrandPrimary),
                modifier = Modifier.padding(top = 4.dp).clickable { editing = true }.padding(8.dp),
            )

            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat(places.toString(), "Địa điểm", Modifier.weight(1f))
                Stat(groups.toString(), "Nhóm", Modifier.weight(1f))
                Stat(visits.toString(), "Lượt ghé", Modifier.weight(1f))
            }

            PdCard(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Column {
                    MenuRow(R.drawable.ic_users, "Quản lý nhóm", onOpenGroups)
                    MenuRow(R.drawable.ic_calendar, "Nhật ký của tôi", onOpenJournal)
                    MenuRow(R.drawable.ic_sliders_vertical, "Cài đặt", onOpenSettings)
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(StatusDangerSoft)
                    .clickable { confirmSignOut = true }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PdIcon(R.drawable.ic_log_out, tint = StatusDanger, size = 22.dp)
                Text("Đăng xuất", style = PdText.H3.copy(color = StatusDanger, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium))
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, BorderDefault, RoundedCornerShape(16.dp))
                    .clickable { confirmDelete = true }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PdIcon(R.drawable.ic_trash_2, tint = StatusDanger, size = 22.dp)
                Text("Xóa tài khoản", style = PdText.H3.copy(color = StatusDanger, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium))
            }
        }
    }

    if (editing) EditNameDialog(name, onSave = { vm.rename(it); editing = false }, onDismiss = { editing = false })

    if (confirmSignOut) {
        PdDialog(
            iconRes = R.drawable.ic_log_out,
            iconBackground = StatusDangerSoft,
            iconTint = StatusDanger,
            title = "Đăng xuất?",
            message = if (unsynced > 0) "Còn $unsynced kỷ niệm chưa được đồng bộ lên máy chủ. Nếu đăng xuất bây giờ, các kỷ niệm đó sẽ bị mất."
            else "Dữ liệu đã lưu trên máy sẽ được xóa. Bạn có thể đăng nhập lại để tải về.",
            primaryLabel = "Đăng xuất",
            primaryStyle = ButtonStyle.Danger,
            onPrimary = { confirmSignOut = false; vm.signOut() },
            secondaryLabel = "Hủy",
            onSecondary = { confirmSignOut = false },
            onDismiss = { confirmSignOut = false },
        )
    }

    if (confirmDelete) {
        PdDialog(
            iconRes = R.drawable.ic_trash_2,
            iconBackground = StatusDangerSoft,
            iconTint = StatusDanger,
            title = "Xóa tài khoản?",
            message = "Hồ sơ, kỷ niệm, ảnh và thông báo của bạn sẽ bị xóa vĩnh viễn và không thể khôi phục." +
                if (unsynced > 0) " Còn $unsynced kỷ niệm chưa đồng bộ cũng sẽ mất." else "",
            primaryLabel = "Xóa tài khoản",
            primaryStyle = ButtonStyle.Danger,
            onPrimary = {
                confirmDelete = false
                vm.deleteAccount { error -> deleteError = error }
            },
            secondaryLabel = "Hủy",
            onSecondary = { confirmDelete = false },
            onDismiss = { confirmDelete = false },
        )
    }

    deleteError?.let { error ->
        if (error == ProfileViewModel.OWNER_MUST_TRANSFER) {
            PdDialog(
                iconRes = R.drawable.ic_crown,
                iconBackground = BrandPrimarySoft,
                iconTint = BrandPrimary,
                title = "Chuyển quyền trước khi xóa",
                message = "Bạn đang là trưởng nhóm của nhóm còn thành viên khác. Hãy chuyển quyền trưởng nhóm cho người khác (nút ⋮ cạnh tên họ trong cài đặt nhóm) rồi mới xóa tài khoản.",
                primaryLabel = "Đến quản lý nhóm",
                onPrimary = { deleteError = null; onOpenGroups() },
                secondaryLabel = "Đóng",
                onSecondary = { deleteError = null },
                onDismiss = { deleteError = null },
            )
        } else {
            PdDialog(
                iconRes = R.drawable.ic_trash_2,
                iconBackground = StatusDangerSoft,
                iconTint = StatusDanger,
                title = "Không xóa được tài khoản",
                message = error,
                primaryLabel = "Đã hiểu",
                onPrimary = { deleteError = null },
                secondaryLabel = "Đóng",
                onSecondary = { deleteError = null },
                onDismiss = { deleteError = null },
            )
        }
    }

    if (vm.deleting) {
        Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
            Column(
                Modifier.clip(RoundedCornerShape(24.dp)).background(BgSurface).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CircularProgressIndicator(color = BrandPrimary)
                Text("Đang xóa tài khoản...", style = PdText.Body.copy(color = TextSecondary))
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    PdCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = PdText.DisplayNumber.copy(color = BrandPrimaryDark))
            Text(label, style = PdText.Caption.copy(color = TextSecondary))
        }
    }
}

@Composable
private fun MenuRow(iconRes: Int, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp).height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PdIcon(iconRes, tint = BrandPrimary, size = 22.dp)
        Text(label, style = PdText.Input.copy(color = TextPrimary), modifier = Modifier.weight(1f))
        PdIcon(R.drawable.ic_chevron_right, size = 20.dp)
    }
}

@Composable
private fun EditNameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(24.dp)).background(BgSurface).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Chỉnh sửa hồ sơ", style = PdText.Title)
            PdTextField(text, { text = it.take(50) }, placeholder = "Họ và tên")
            PdButton("Lưu", { onSave(text) }, Modifier.fillMaxWidth(), enabled = text.isNotBlank())
            PdButton("Hủy", onDismiss, Modifier.fillMaxWidth(), style = ButtonStyle.Outline)
        }
    }
}
