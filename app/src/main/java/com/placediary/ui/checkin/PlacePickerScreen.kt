package com.placediary.ui.checkin

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.placediary.R
import com.placediary.data.local.PlaceEntity
import com.placediary.data.place.PlaceCandidate
import com.placediary.ui.Fmt
import com.placediary.ui.appViewModel
import com.placediary.ui.components.ButtonStyle
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdDialog
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdSearchField
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.openAppSettings
import com.placediary.ui.theme.BorderDefault
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimaryDark
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusStar
import com.placediary.ui.theme.StatusWarningSoft
import com.placediary.ui.theme.TextSecondary

private val LOCATION_PERMISSIONS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

@Composable
fun PlacePickerScreen(
    onBack: () -> Unit,
    onPlaceChosen: (PlaceEntity) -> Unit,
    onCreatePlace: (MapPoint?) -> Unit,
) {
    val vm = appViewModel { PlacePickerViewModel(it) }
    val context = LocalContext.current
    var deniedDialog by remember { mutableStateOf(false) }
    var recenterToken by remember { mutableIntStateOf(0) }
    var askedPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        vm.locate()
        val activity = context as? Activity
        // Từ chối và hệ thống không hỏi lại nữa: hướng dẫn người dùng mở Cài đặt
        if (result.values.none { it } && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
        ) deniedDialog = true
    }

    // Kiểm tra lại mỗi lần màn hình hiện lại (vd. vừa bật định vị trong Cài đặt rồi quay về)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.locate() }
    LaunchedEffect(vm.locationStatus) {
        if (vm.locationStatus == LocationStatus.NoPermission && !askedPermission) {
            askedPermission = true
            permissionLauncher.launch(LOCATION_PERMISSIONS)
        }
    }

    ScreenColumn {
        PdTopBar("Chọn địa điểm", onBack = onBack)
        PdSearchField(vm.query, vm::onQueryChange, "Tìm tên quán, địa chỉ...", Modifier.padding(horizontal = 16.dp))
        Box(Modifier.weight(1f).fillMaxWidth().background(Color.White).padding(top = 12.dp)) {
            if (vm.query.isNotBlank()) {
                SearchResults(vm.search, { onPlaceChosen(it.toEntity()) }) { onCreatePlace(vm.center) }
            } else {
                NearbyContent(
                    vm = vm,
                    recenterToken = recenterToken,
                    onRecenter = { recenterToken++ },
                    onPick = { onPlaceChosen(it.toEntity()) },
                    onCreate = { onCreatePlace(vm.center) },
                    onEnableLocation = {
                        if (vm.locationStatus == LocationStatus.Disabled) {
                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } else {
                            permissionLauncher.launch(LOCATION_PERMISSIONS)
                        }
                    },
                )
            }
        }
    }

    if (deniedDialog) {
        PdDialog(
            iconRes = R.drawable.ic_locate_fixed,
            iconBackground = StatusWarningSoft,
            iconTint = StatusStar,
            title = "PlaceDiary chưa có quyền vị trí",
            message = "Bạn đã chọn “Không hỏi lại”. Vẫn check-in được bằng cách tìm tên hoặc ghim trên bản đồ, hoặc bật lại quyền trong Cài đặt.",
            primaryLabel = "Mở cài đặt",
            onPrimary = { deniedDialog = false; openAppSettings(context) },
            secondaryLabel = "Tìm thủ công",
            onSecondary = { deniedDialog = false },
            onDismiss = { deniedDialog = false },
        )
    }
}

@Composable
private fun NearbyContent(
    vm: PlacePickerViewModel,
    recenterToken: Int,
    onRecenter: () -> Unit,
    onPick: (PlaceCandidate) -> Unit,
    onCreate: () -> Unit,
    onEnableLocation: () -> Unit,
) {
    when (vm.locationStatus) {
        LocationStatus.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            CircularProgressIndicator(Modifier.padding(top = 48.dp).size(28.dp), color = BrandPrimary, strokeWidth = 3.dp)
        }
        LocationStatus.NoPermission, LocationStatus.Disabled -> Column(Modifier.padding(horizontal = 16.dp)) {
            Text("Chưa bật định vị", style = PdText.H3)
            Text("Bật vị trí để xem quán gần bạn.", style = PdText.H3, modifier = Modifier.padding(top = 16.dp))
            Text(
                "Bật vị trí",
                style = PdText.BodySemiBold.copy(color = BrandPrimary),
                modifier = Modifier.padding(top = 12.dp).clickable(onClick = onEnableLocation).padding(vertical = 8.dp),
            )
        }
        LocationStatus.Ready -> Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            val mine = vm.myLocation
            if (mine != null) {
                MiniMap(
                    initial = mine,
                    recenterTo = mine,
                    recenterToken = recenterToken,
                    onSettled = vm::onMapSettled,
                    onRecenterClick = onRecenter,
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Gần bạn", style = PdText.H2, modifier = Modifier.weight(1f))
                if (vm.district.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        PdIcon(R.drawable.ic_locate_fixed, tint = BrandPrimary, size = 18.dp)
                        Text(vm.district, style = PdText.BodySemiBold.copy(color = BrandPrimary), maxLines = 1)
                    }
                }
            }
            when (val state = vm.nearby) {
                ListState.Loading, ListState.Idle -> Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = BrandPrimary, strokeWidth = 3.dp)
                }
                ListState.Error -> Text(
                    "Không tải được địa điểm gần bạn. Kiểm tra mạng, tìm theo tên hoặc tạo địa điểm thủ công.",
                    style = PdText.Body.copy(color = TextSecondary),
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                is ListState.Success -> if (state.items.isEmpty()) {
                    Text(
                        "Chưa thấy quán nào quanh đây. Kéo bản đồ sang chỗ khác hoặc tạo địa điểm mới.",
                        style = PdText.Body.copy(color = TextSecondary),
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else state.items.forEach { PlaceRow(it, onPick) }
            }
            PdButton("+ Tạo địa điểm tại vị trí hiện tại", onCreate, Modifier.fillMaxWidth().padding(vertical = 16.dp), style = ButtonStyle.Outline)
        }
    }
}

@Composable
private fun SearchResults(state: ListState, onPick: (PlaceCandidate) -> Unit, onCreate: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        when (state) {
            ListState.Idle, ListState.Loading -> Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(24.dp), color = BrandPrimary, strokeWidth = 3.dp)
            }
            ListState.Error -> {
                Text("Không tìm được lúc này", style = PdText.H3)
                Text("Kiểm tra kết nối mạng hoặc tạo địa điểm thủ công.", style = PdText.H3, modifier = Modifier.padding(top = 16.dp))
                PdButton("+ Tạo địa điểm tại vị trí hiện tại", onCreate, Modifier.fillMaxWidth().padding(top = 16.dp), style = ButtonStyle.Outline)
            }
            is ListState.Success -> if (state.items.isEmpty()) {
                Text("Không tìm thấy quán nào", style = PdText.H3)
                Text("Thử tìm theo tên quán hoặc địa chỉ khác.", style = PdText.H3, modifier = Modifier.padding(top = 16.dp))
                PdButton("+ Tạo địa điểm tại vị trí hiện tại", onCreate, Modifier.fillMaxWidth().padding(top = 16.dp), style = ButtonStyle.Outline)
            } else {
                Text("Kết quả tìm kiếm", style = PdText.H2, modifier = Modifier.padding(bottom = 4.dp))
                state.items.forEach { PlaceRow(it, onPick) }
            }
        }
    }
}

@Composable
private fun PlaceRow(place: PlaceCandidate, onClick: (PlaceCandidate) -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { onClick(place) }) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(BrandPrimarySoft), contentAlignment = Alignment.Center) {
                PdIcon(R.drawable.ic_map_pin, tint = BrandPrimaryDark, size = 20.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(place.name, style = PdText.H3.copy(fontWeight = FontWeight.Medium), maxLines = 1)
                val sub = listOfNotNull(place.category, place.distanceMeters?.let { Fmt.distance(it) }).joinToString(" · ")
                Text(sub, style = PdText.Body.copy(color = TextSecondary), maxLines = 1)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderDefault))
    }
}
