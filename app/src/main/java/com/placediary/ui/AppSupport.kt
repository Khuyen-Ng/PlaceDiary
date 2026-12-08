package com.placediary.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.placediary.AppContainer
import com.placediary.PlaceDiaryApp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner

@Composable
fun rememberContainer(): AppContainer = (LocalContext.current.applicationContext as PlaceDiaryApp).container

/** Tạo ViewModel có truyền AppContainer; [owner] dùng để chia sẻ ViewModel giữa các màn hình trong một luồng. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    owner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
    crossinline create: (AppContainer) -> VM,
): VM {
    val container = rememberContainer()
    return viewModel(
        viewModelStoreOwner = owner,
        key = key,
        factory = viewModelFactory { initializer { create(container) } },
    )
}

/** Mở màn hình thông tin ứng dụng trong Cài đặt hệ thống (để bật lại quyền đã từ chối). */
fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

/** Mỗi lần màn hình hiện lại, xếp lịch đồng bộ để thấy thay đổi từ thành viên khác (cần mạng). */
@Composable
fun SyncOnResume() {
    val container = rememberContainer()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { container.syncScheduler.schedule() }
}
