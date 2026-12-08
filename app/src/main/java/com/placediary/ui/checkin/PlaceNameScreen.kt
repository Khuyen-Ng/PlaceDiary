package com.placediary.ui.checkin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.placediary.data.local.PlaceEntity
import com.placediary.data.place.PlaceSearchRepository
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdSearchField
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.rememberContainer
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.TextSecondary
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background

/** Người dùng tự đặt tên cho địa điểm tại vị trí đã ghim (khi tìm không thấy quán). */
@Composable
fun PlaceNameScreen(pin: PlacePin?, onBack: () -> Unit, onConfirm: (PlaceEntity) -> Unit) {
    val container = rememberContainer()
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf(pin?.address.orEmpty()) }
    var resolving by remember { mutableStateOf(false) }

    // Đổi toạ độ ghim thành địa chỉ đọc được; mất mạng thì vẫn lưu được với toạ độ.
    LaunchedEffect(pin) {
        if (pin?.latitude != null && pin.longitude != null && address.isBlank()) {
            resolving = true
            container.placeSearch.reverse(pin.latitude, pin.longitude).onSuccess { address = it.full }
            resolving = false
        }
    }

    val scope = rememberCoroutineScope()
    fun submit() {
        if (name.isBlank()) return
        scope.launch {
            // Dùng lại địa điểm đã có cùng tên và vị trí để không tạo bản trùng
            val existing = container.diaryRepository.findSamePlace(name, pin?.latitude, pin?.longitude)
            onConfirm(
                existing ?: PlaceEntity(
                    id = PlaceSearchRepository.newManualId(),
                    name = name.trim(),
                    category = "Địa điểm",
                    address = address,
                    latitude = pin?.latitude,
                    longitude = pin?.longitude,
                ),
            )
        }
    }

    ScreenColumn(Modifier.imePadding()) {
        PdTopBar("Đặt tên địa điểm", onBack = onBack)
        Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp).padding(top = 12.dp)) {
            PdSearchField(
                value = name,
                onValueChange = { name = it.take(80) },
                placeholder = "Nhà của tôi",
                showSearchIcon = false,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            Text("Vị trí hiện tại", style = PdText.H2, modifier = Modifier.padding(top = 20.dp))
            Text(
                when {
                    address.isNotBlank() -> address
                    resolving -> "Đang xác định địa chỉ..."
                    pin?.latitude == null -> "Không xác định được vị trí"
                    else -> "Không xác định được địa chỉ"
                },
                style = PdText.H3.copy(color = if (address.isBlank()) TextSecondary else com.placediary.ui.theme.TextPrimary),
                modifier = Modifier.padding(top = 12.dp),
            )
            PdButton("Dùng địa điểm này", ::submit, Modifier.fillMaxWidth().padding(top = 16.dp), enabled = name.isNotBlank())
        }
    }
}
