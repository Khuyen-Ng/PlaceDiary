package com.placediary.ui.profile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.local.UserSettingsEntity
import com.placediary.ui.appViewModel
import com.placediary.ui.components.PdCard
import com.placediary.ui.components.PdDialog
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdSnackbarHost
import com.placediary.ui.components.PdSwitch
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.components.showShort
import com.placediary.ui.openAppSettings
import com.placediary.ui.theme.BgMuted
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimaryDark
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.StatusDangerSoft
import com.placediary.ui.theme.TextPrimary
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DecimalFormat

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<UserSettingsEntity?> = c.sessionStore.userId.filterNotNull()
        .flatMapLatest { c.profileRepository.settings(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var cacheBytes by mutableLongStateOf(0L)
        private set

    fun refreshCacheSize() {
        viewModelScope.launch { cacheBytes = c.profileRepository.cacheSizeBytes() }
    }

    fun update(transform: (UserSettingsEntity) -> UserSettingsEntity) {
        val current = settings.value ?: return
        viewModelScope.launch { c.profileRepository.updateSettings(transform(current)) }
    }

    fun clearCache(onDone: () -> Unit) {
        viewModelScope.launch {
            c.profileRepository.clearCache()
            cacheBytes = c.profileRepository.cacheSizeBytes()
            onDone()
        }
    }
}

private fun granted(context: Context, permission: String) =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val vm = appViewModel { SettingsViewModel(it) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var locationGranted by remember { mutableStateOf(granted(context, Manifest.permission.ACCESS_FINE_LOCATION) || granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)) }
    var cameraGranted by remember { mutableStateOf(granted(context, Manifest.permission.CAMERA)) }
    var confirmClear by remember { mutableStateOf(false) }

    // Quyền có thể được đổi ở Cài đặt hệ thống rồi quay lại app
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        locationGranted = granted(context, Manifest.permission.ACCESS_FINE_LOCATION) || granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        cameraGranted = granted(context, Manifest.permission.CAMERA)
        vm.refreshCacheSize()
    }

    ScreenColumn {
        PdTopBar("Cài đặt", onBack = onBack)
        Box(Modifier.weight(1f)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("THÔNG BÁO")
                PdCard(Modifier.fillMaxWidth()) {
                    Column {
                        SwitchRow(R.drawable.ic_map_pin, "Nhắc lưu kỷ niệm sau chuyến đi", settings?.checkInReminder ?: true) { on ->
                            vm.update { it.copy(checkInReminder = on) }
                        }
                        SwitchRow(R.drawable.ic_users, "Nhóm có kỷ niệm mới", settings?.groupNotifications ?: true) { on ->
                            vm.update { it.copy(groupNotifications = on) }
                        }
                    }
                }
                SectionLabel("QUYỀN TRUY CẬP", Modifier.padding(top = 8.dp))
                PdCard(Modifier.fillMaxWidth()) {
                    Column {
                        PermissionRow(R.drawable.ic_locate_fixed, "Vị trí", locationGranted) { openAppSettings(context) }
                        PermissionRow(R.drawable.ic_camera, "Camera", cameraGranted) { openAppSettings(context) }
                    }
                }
                SectionLabel("DỮ LIỆU", Modifier.padding(top = 8.dp))
                PdCard(Modifier.fillMaxWidth(), onClick = { confirmClear = true }) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PdIcon(R.drawable.ic_trash_2, tint = TextSecondary, size = 22.dp)
                        Text("Xóa bộ nhớ đệm ảnh", style = PdText.Input.copy(color = TextPrimary), modifier = Modifier.weight(1f))
                        Text(formatSize(vm.cacheBytes), style = PdText.Body.copy(color = TextSecondary))
                    }
                }
            }
            PdSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 8.dp))
        }
    }

    if (confirmClear) {
        PdDialog(
            iconRes = R.drawable.ic_trash_2,
            iconBackground = StatusDangerSoft,
            iconTint = StatusDanger,
            title = "Xóa bộ nhớ đệm ảnh?",
            message = "Ảnh đã đồng bộ sẽ được xóa khỏi máy và tải lại khi có mạng. Ảnh chưa đồng bộ được giữ nguyên.",
            primaryLabel = "Xóa",
            primaryStyle = com.placediary.ui.components.ButtonStyle.Danger,
            onPrimary = {
                confirmClear = false
                vm.clearCache { scope.launch { snackbar.showShort("Đã xóa bộ nhớ đệm") } }
            },
            secondaryLabel = "Hủy",
            onSecondary = { confirmClear = false },
            onDismiss = { confirmClear = false },
        )
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "0 MB"
    bytes < 1024 * 1024 -> "${DecimalFormat("0").format(bytes / 1024.0)} KB"
    else -> "${DecimalFormat("0.#").format(bytes / (1024.0 * 1024.0))} MB"
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = PdText.CaptionSemiBold.copy(color = TextSecondary), modifier = modifier.padding(start = 4.dp, top = 4.dp))
}

@Composable
private fun SwitchRow(iconRes: Int, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PdIcon(iconRes, tint = TextSecondary, size = 22.dp)
        Text(label, style = PdText.Input.copy(color = TextPrimary), modifier = Modifier.weight(1f))
        PdSwitch(checked, onChange)
    }
}

@Composable
private fun PermissionRow(iconRes: Int, label: String, isGranted: Boolean, onOpenSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PdIcon(iconRes, tint = TextSecondary, size = 22.dp)
        Text(label, style = PdText.Input.copy(color = TextPrimary), modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Box(
                Modifier.clip(CircleShape).background(if (isGranted) BrandPrimarySoft else BgMuted).padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    if (isGranted) "Đã cho phép" else "Đã từ chối",
                    style = PdText.CaptionSemiBold.copy(color = if (isGranted) BrandPrimaryDark else TextSecondary),
                )
            }
            if (!isGranted) {
                Text(
                    "Mở cài đặt",
                    style = PdText.BodySemiBold.copy(color = BrandPrimary),
                    modifier = Modifier.clickable(onClick = onOpenSettings).padding(top = 4.dp),
                )
            }
        }
    }
}
