package com.placediary.ui.checkin

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.placediary.R
import com.placediary.data.repository.DraftPhoto
import com.placediary.ui.Fmt
import com.placediary.ui.components.BottomActionBar
import com.placediary.ui.components.FieldLabel
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdTextField
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.PhotoThumb
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.components.StarRow
import com.placediary.ui.theme.BgSurface
import com.placediary.ui.theme.BorderDefault
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.TextPrimary
import com.placediary.ui.theme.TextSecondary
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInScreen(
    vm: CheckInViewModel,
    onBack: () -> Unit,
    onPickPlace: () -> Unit,
    onSaved: (id: String, isEdit: Boolean) -> Unit,
) {
    val form = vm.form
    val context = LocalContext.current
    var groupSheet by remember { mutableStateOf(false) }
    var datePicker by remember { mutableStateOf(false) }
    var cameraDenied by remember { mutableStateOf(false) }
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val pickPhotos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS)) {
        vm.addPhotos(it)
    }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) cameraUri?.let { vm.addPhotos(listOf(it)) }
    }
    fun launchCamera() {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(dir, "IMG_${System.currentTimeMillis()}.jpg"))
        cameraUri = uri
        takePicture.launch(uri)
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera() else cameraDenied = true
    }

    LaunchedEffect(vm.savedId) { vm.savedId?.let { onSaved(it, form.isEdit) } }

    val groups by vm.groups.collectAsStateWithLifecycle()
    val userName by vm.userName.collectAsStateWithLifecycle()
    val groupName = groups.firstOrNull { it.group.id == form.groupId }?.group?.name

    ScreenColumn(Modifier.imePadding()) {
        PdTopBar(if (form.isEdit) "Sửa kỷ niệm" else "Tạo check-in", onBack = onBack)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FieldLabel("Đăng vào")
            SelectField(
                text = if (form.groupId == null) "Cá nhân" else "${groupName ?: "Nhóm"} · Nhóm",
                placeholder = "",
                enabled = !form.isEdit,
                onClick = { groupSheet = true },
            )

            FieldLabel("Địa điểm", Modifier.padding(top = 8.dp), required = true)
            SelectField(
                text = form.place?.let { p -> listOf(p.name, areaOf(p.address)).filter { it.isNotBlank() }.joinToString(" · ") },
                placeholder = "Chọn địa điểm",
                onClick = onPickPlace,
            )
            if (vm.showErrors && form.place == null) ErrorText("Vui lòng chọn địa điểm")

            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                FieldLabel("Ảnh (${form.photos.size}/$MAX_PHOTOS)", Modifier.weight(1f))
                if (form.photos.size < MAX_PHOTOS) {
                    Text(
                        "Chọn từ thư viện",
                        style = PdText.BodySemiBold.copy(color = BrandPrimary),
                        modifier = Modifier.clickable {
                            pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    )
                }
            }
            PhotoRow(
                photos = form.photos,
                canAdd = form.photos.size < MAX_PHOTOS,
                onCamera = { cameraPermission.launch(Manifest.permission.CAMERA) },
                onRemove = vm::removePhoto,
            )
            if (form.dateFromPhoto) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdIcon(R.drawable.ic_check, tint = BrandPrimary, size = 18.dp)
                    Text("Đã lấy ngày đi ${Fmt.date(form.visitedAt)} từ ảnh", style = PdText.BodyMedium.copy(color = BrandPrimary))
                }
            }

            FieldLabel("Đánh giá", Modifier.padding(top = 8.dp), required = true)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StarRow(form.rating, size = 34.dp, onSelect = vm::setRating)
                if (form.rating > 0) Text(Fmt.ratingInputLabel(form.rating), style = PdText.H3.copy(color = TextSecondary))
            }
            if (vm.showErrors && form.rating < 1) ErrorText("Vui lòng chấm sao")

            FieldLabel("Cảm nhận", Modifier.padding(top = 8.dp))
            PdTextField(
                value = form.note,
                onValueChange = vm::setNote,
                placeholder = "Bạn thấy nơi này thế nào?",
                singleLine = false,
                minLines = 3,
                footer = {
                    Text(
                        "${form.note.length}/$MAX_NOTE_LENGTH",
                        style = PdText.Caption.copy(color = TextSecondary),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                },
            )

            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel("Ngày đi")
                    SelectField(Fmt.date(form.visitedAt), "", onClick = { datePicker = true }, showChevron = false)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel("Chi phí (không bắt buộc)")
                    PdTextField(
                        value = form.costDigits.toLongOrNull()?.let { Fmt.money(it).removeSuffix("đ") } ?: "",
                        onValueChange = vm::setCost,
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailing = { Text("đ", style = PdText.Input) },
                    )
                }
            }
            vm.errorMessage?.let { ErrorText(it) }
            Box(Modifier.size(8.dp))
        }

        BottomActionBar { PdButton(if (form.isEdit) "Lưu thay đổi" else "Lưu kỷ niệm", { vm.save() }, Modifier.fillMaxWidth(), loading = vm.saving) }
    }

    if (vm.duplicateWarning) {
        com.placediary.ui.components.PdDialog(
            iconRes = R.drawable.ic_map_pin,
            iconBackground = com.placediary.ui.theme.StatusWarningSoft,
            iconTint = com.placediary.ui.theme.StatusStar,
            title = "Bạn đã check-in tại đây rồi",
            message = "Hôm đó bạn đã có một kỷ niệm tại ${form.place?.name.orEmpty()}. Bạn vẫn muốn lưu thêm một kỷ niệm nữa?",
            primaryLabel = "Vẫn lưu",
            onPrimary = { vm.save(confirmedDuplicate = true) },
            secondaryLabel = "Quay lại chỉnh sửa",
            onSecondary = vm::dismissDuplicateWarning,
            onDismiss = vm::dismissDuplicateWarning,
        )
    }

    if (groupSheet) {
        GroupPickerSheet(
            groups = groups,
            userName = userName,
            selectedGroupId = form.groupId,
            onConfirm = { vm.setGroup(it); groupSheet = false },
            onDismiss = { groupSheet = false },
        )
    }

    if (datePicker) {
        val zone = ZoneId.systemDefault()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = Fmt.localDate(form.visitedAt).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(LocalDate.now(zone))
            },
        )
        DatePickerDialog(
            onDismissRequest = { datePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { utc ->
                        val day = Instant.ofEpochMilli(utc).atZone(ZoneOffset.UTC).toLocalDate()
                        vm.setDate(day.atStartOfDay(zone).toInstant().toEpochMilli())
                    }
                    datePicker = false
                }) { Text("Chọn", style = PdText.BodySemiBold.copy(color = BrandPrimary)) }
            },
            dismissButton = { TextButton(onClick = { datePicker = false }) { Text("Hủy", style = PdText.BodySemiBold.copy(color = TextSecondary)) } },
        ) { DatePicker(state) }
    }

    if (cameraDenied) {
        com.placediary.ui.components.PdDialog(
            iconRes = R.drawable.ic_camera,
            iconBackground = com.placediary.ui.theme.StatusWarningSoft,
            iconTint = com.placediary.ui.theme.StatusStar,
            title = "PlaceDiary chưa có quyền camera",
            message = "Bạn vẫn có thể chọn ảnh từ thư viện, hoặc bật lại quyền camera trong Cài đặt.",
            primaryLabel = "Mở cài đặt",
            onPrimary = { cameraDenied = false; com.placediary.ui.openAppSettings(context) },
            secondaryLabel = "Chọn từ thư viện",
            onSecondary = {
                cameraDenied = false
                pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = { cameraDenied = false },
        )
    }
}

/** Phần khu vực ngắn gọn (quận/huyện) của địa chỉ, như "Quận 3". */
private fun areaOf(address: String): String {
    val parts = address.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    return parts.firstOrNull { p -> listOf("Quận", "Huyện", "Thành phố", "Thị xã", "TP").any { p.startsWith(it, ignoreCase = true) } }
        ?: parts.getOrNull(parts.size - 2) ?: ""
}

@Composable
private fun ErrorText(text: String) {
    Text(text, style = PdText.Caption.copy(color = StatusDanger))
}

@Composable
private fun SelectField(
    text: String?,
    placeholder: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    showChevron: Boolean = true,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(BgSurface)
            .border(1.dp, BorderDefault, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text ?: placeholder,
            style = PdText.Input.copy(color = if (text == null) TextSecondary else TextPrimary),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        if (showChevron && enabled) PdIcon(R.drawable.ic_chevron_right, size = 20.dp)
    }
}

@Composable
private fun PhotoRow(photos: List<DraftPhoto>, canAdd: Boolean, onCamera: () -> Unit, onRemove: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canAdd) item(key = "camera") {
            val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BgSurface)
                    .clickable(onClick = onCamera)
                    .drawBehind {
                        drawRoundRect(
                            color = BrandPrimary,
                            cornerRadius = CornerRadius(12.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) { PdIcon(R.drawable.ic_camera, tint = BrandPrimary) }
        }
        items(photos, key = { it.id }) { photo ->
            Box(Modifier.size(72.dp)) {
                PhotoPreview(photo, Modifier.size(72.dp))
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(TextPrimary.copy(alpha = 0.7f))
                        .clickable { onRemove(photo.id) },
                    contentAlignment = Alignment.Center,
                ) { PdIcon(R.drawable.ic_x, tint = androidx.compose.ui.graphics.Color.White, size = 14.dp) }
            }
        }
    }
}

/** Ảnh đã lưu (đường dẫn file) hoặc ảnh vừa chọn (Uri). */
@Composable
private fun PhotoPreview(photo: DraftPhoto, modifier: Modifier) {
    if (photo.sourceUri != null) {
        coil3.compose.AsyncImage(
            model = photo.sourceUri,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(12.dp)),
        )
    } else {
        PhotoThumb(photo.localPath, modifier, tintIndex = photo.id.hashCode(), radius = 12.dp)
    }
}
