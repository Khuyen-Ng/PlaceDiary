package com.placediary.ui.auth

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.placediary.R
import com.placediary.data.SessionStore
import com.placediary.ui.appViewModel
import com.placediary.ui.components.ButtonStyle
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdCard
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.launch

class PermissionsViewModel(private val session: SessionStore) : ViewModel() {
    fun finish() {
        viewModelScope.launch { session.setOnboardingDone() }
    }
}

@Composable
fun PermissionsScreen() {
    val vm = appViewModel { PermissionsViewModel(it.sessionStore) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // Dù người dùng chọn gì, app vẫn dùng được; trạng thái quyền xem lại trong Cài đặt.
        vm.finish()
    }

    ScreenColumn {
        Column(Modifier.weight(1f).padding(horizontal = 24.dp)) {
            Text("Bước 2/2", style = PdText.BodySemiBold.copy(color = BrandPrimary), modifier = Modifier.padding(top = 32.dp))
            Text(
                "Cho phép để PlaceDiary tự điền giúp bạn",
                style = PdText.H1,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                "Bạn vẫn dùng được app nếu từ chối. Có thể bật lại bất cứ lúc nào trong Cài đặt.",
                style = PdText.Body.copy(color = TextSecondary),
                modifier = Modifier.padding(top = 12.dp),
            )
            Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PermissionCard(
                    R.drawable.ic_locate_fixed,
                    "Vị trí",
                    "Gợi ý địa điểm gần bạn khi check-in và hiện vị trí của bạn trên bản đồ.",
                )
                PermissionCard(
                    R.drawable.ic_bell,
                    "Thông báo",
                    "Báo khi nhóm có check-in mới và gợi ý lưu kỷ niệm khi bạn đến một địa điểm.",
                )
                PermissionCard(
                    R.drawable.ic_camera,
                    "Ảnh & camera",
                    "Chụp hoặc chọn ảnh kỷ niệm. Ngày đi được lấy tự động từ ảnh.",
                )
            }
        }
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PdButton("Cho phép", {
                val permissions = buildList {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                    add(Manifest.permission.CAMERA)
                    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                }
                launcher.launch(permissions.toTypedArray())
            }, Modifier.fillMaxWidth())
            PdButton("Để sau", { vm.finish() }, Modifier.fillMaxWidth(), style = ButtonStyle.Outline)
        }
    }
}

@Composable
private fun PermissionCard(iconRes: Int, title: String, description: String) {
    PdCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(BrandPrimarySoft), contentAlignment = Alignment.Center) {
                PdIcon(iconRes, tint = BrandPrimary, size = 22.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = PdText.H3)
                Text(description, style = PdText.Body.copy(color = TextSecondary))
            }
        }
    }
}
