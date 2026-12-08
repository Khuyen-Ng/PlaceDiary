package com.placediary.ui.groups

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.toUserMessage
import com.placediary.ui.appViewModel
import com.placediary.ui.components.BottomActionBar
import com.placediary.ui.components.FieldLabel
import com.placediary.ui.components.InfoBox
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdTextField
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val MAX_GROUP_NAME = 40
private const val MAX_GROUP_DESCRIPTION = 120

/** Dùng chung cho "Tạo nhóm" ([editId] = null) và "Đổi tên, ảnh bìa nhóm". */
class GroupFormViewModel(private val c: AppContainer, private val editId: String?) : ViewModel() {
    var name by mutableStateOf("")
        private set
    var description by mutableStateOf("")
        private set
    var newCover by mutableStateOf<Uri?>(null)
    var existingCoverUrl by mutableStateOf<String?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var showNameError by mutableStateOf(false)
        private set
    var resultGroupId by mutableStateOf<String?>(null)
        private set

    init {
        if (editId != null) viewModelScope.launch {
            c.groupRepository.group(editId).first()?.let {
                name = it.group.name
                description = it.group.description
                existingCoverUrl = it.group.coverUrl
            }
        }
    }

    fun onName(value: String) { name = value.take(MAX_GROUP_NAME) }
    fun onDescription(value: String) { description = value.take(MAX_GROUP_DESCRIPTION) }

    fun submit() {
        if (saving) return
        if (name.isBlank()) { showNameError = true; return }
        saving = true
        error = null
        viewModelScope.launch {
            val result = if (editId == null) {
                c.groupRepository.create(name, description, newCover)
            } else {
                val group = c.groupRepository.group(editId).first()
                if (group == null) Result.failure(IllegalStateException("not_found"))
                else c.groupRepository.update(group, name, description, newCover).map { editId }
            }
            result.onSuccess { resultGroupId = it }.onFailure { error = it.toUserMessage() }
            saving = false
        }
    }
}

@Composable
fun GroupFormScreen(editId: String?, onBack: () -> Unit, onDone: (groupId: String) -> Unit) {
    val vm = appViewModel(key = "group-form-${editId ?: "new"}") { GroupFormViewModel(it, editId) }
    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.newCover = uri }
    val editing = editId != null

    LaunchedEffect(vm.resultGroupId) { vm.resultGroupId?.let(onDone) }

    ScreenColumn(Modifier.imePadding()) {
        PdTopBar(if (editing) "Đổi tên, ảnh bìa nhóm" else "Tạo nhóm", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CoverPicker(vm.newCover, vm.existingCoverUrl) {
                pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            FieldLabel("Tên nhóm", Modifier.padding(top = 12.dp), required = true)
            PdTextField(vm.name, vm::onName, placeholder = "Ví dụ: Hội Ăn Sập SG")
            Text(
                if (vm.showNameError && vm.name.isBlank()) "Vui lòng nhập tên nhóm" else "${vm.name.length}/$MAX_GROUP_NAME ký tự",
                style = PdText.Body.copy(color = if (vm.showNameError && vm.name.isBlank()) StatusDanger else TextSecondary),
            )
            FieldLabel("Mô tả (không bắt buộc)", Modifier.padding(top = 8.dp))
            PdTextField(vm.description, vm::onDescription, placeholder = "Nhóm của bạn dành cho điều gì?")
            if (!editing) {
                InfoBox(
                    R.drawable.ic_lock,
                    "Bạn sẽ là Trưởng nhóm. Sau khi tạo, app cấp mã mời 6 ký tự để mời bạn bè vào nhóm.",
                    Modifier.padding(top = 8.dp),
                )
            }
            vm.error?.let { Text(it, style = PdText.Caption.copy(color = StatusDanger), modifier = Modifier.padding(top = 4.dp)) }
        }
        BottomActionBar { PdButton(if (editing) "Lưu thay đổi" else "Tạo nhóm", vm::submit, Modifier.fillMaxWidth(), loading = vm.saving) }
    }
}

@Composable
private fun CoverPicker(newCover: Uri?, existingUrl: String?, onClick: () -> Unit) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(shape)
            .background(androidx.compose.ui.graphics.Color(0xFFF3F8F4))
            .clickable(onClick = onClick)
            .drawBehind {
                if (newCover == null && existingUrl == null) {
                    drawRoundRect(
                        color = BrandPrimary,
                        cornerRadius = CornerRadius(20.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val model: Any? = newCover ?: existingUrl
        if (model != null) {
            AsyncImage(model, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(140.dp))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PdIcon(R.drawable.ic_camera, tint = BrandPrimary, size = 28.dp)
                Text("Thêm ảnh bìa nhóm", style = PdText.BodySemiBold.copy(color = BrandPrimary))
            }
        }
    }
}
