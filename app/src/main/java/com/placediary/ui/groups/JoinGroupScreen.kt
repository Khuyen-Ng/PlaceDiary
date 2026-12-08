package com.placediary.ui.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.remote.GroupPreviewDto
import com.placediary.data.toUserMessage
import com.placediary.ui.appViewModel
import com.placediary.ui.components.BottomActionBar
import com.placediary.ui.components.ButtonStyle
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.PhotoThumb
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.theme.BorderDefault
import com.placediary.ui.theme.BrandGroupSoft
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.TextPrimary
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private const val CODE_LENGTH = 6

sealed interface PreviewState {
    data object None : PreviewState
    data object Loading : PreviewState
    data class Found(val group: GroupPreviewDto) : PreviewState
    data object NotFound : PreviewState
    data class Failed(val message: String) : PreviewState
}

class JoinGroupViewModel(private val c: AppContainer, initialCode: String) : ViewModel() {
    var code by mutableStateOf("")
        private set
    var preview by mutableStateOf<PreviewState>(PreviewState.None)
        private set
    var joining by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var joinedGroupId by mutableStateOf<String?>(null)
        private set

    init { if (initialCode.isNotEmpty()) onCode(initialCode) }

    fun onCode(raw: String) {
        code = raw.uppercase().filter { it.isLetterOrDigit() }.take(CODE_LENGTH)
        error = null
        if (code.length < CODE_LENGTH) {
            preview = PreviewState.None
            return
        }
        preview = PreviewState.Loading
        val requested = code
        viewModelScope.launch {
            val result = c.groupRepository.preview(requested)
            if (requested != code) return@launch // người dùng đã đổi mã trong lúc chờ
            preview = result.fold(
                onSuccess = { it?.let(PreviewState::Found) ?: PreviewState.NotFound },
                onFailure = { PreviewState.Failed(it.toUserMessage()) },
            )
        }
    }

    fun join() {
        if (code.length < CODE_LENGTH || joining) return
        joining = true
        error = null
        viewModelScope.launch {
            c.groupRepository.join(code).onSuccess { joinedGroupId = it }.onFailure { error = it.toUserMessage() }
            joining = false
        }
    }
}

@Composable
fun JoinGroupScreen(initialCode: String, onBack: () -> Unit, onJoined: (String) -> Unit) {
    val vm = appViewModel(key = "join-$initialCode") { JoinGroupViewModel(it, initialCode) }
    val context = LocalContext.current
    val focus = remember { FocusRequester() }
    var scanError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(vm.joinedGroupId) { vm.joinedGroupId?.let(onJoined) }
    LaunchedEffect(Unit) { if (initialCode.isEmpty()) focus.requestFocus() }

    fun scanQr() {
        scanError = null
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { barcode ->
                val found = Regex("[A-Za-z0-9]{$CODE_LENGTH}").findAll(barcode.rawValue.orEmpty()).lastOrNull()?.value
                if (found != null) vm.onCode(found) else scanError = "Mã QR này không phải mã mời của PlaceDiary."
            }
            .addOnFailureListener { e ->
                // Người dùng đóng màn quét không phải là lỗi
                if (e !is com.google.android.gms.common.api.ApiException || e.statusCode != 13) {
                    scanError = "Không mở được máy quét QR. Bạn có thể nhập mã bằng tay."
                }
            }
    }

    ScreenColumn(Modifier.imePadding()) {
        PdTopBar("Tham gia nhóm", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.padding(top = 8.dp).size(72.dp).clip(CircleShape).background(BrandPrimarySoft), contentAlignment = Alignment.Center) {
                PdIcon(R.drawable.ic_qr_code, tint = BrandPrimary, size = 32.dp)
            }
            Text("Nhập mã mời", style = PdText.H1, modifier = Modifier.padding(top = 16.dp))
            Text(
                "Mã gồm 6 ký tự, lấy từ trưởng nhóm hoặc thành viên trong nhóm.",
                style = PdText.Body.copy(color = TextSecondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            CodeInput(vm.code, vm::onCode, focus, Modifier.padding(top = 24.dp))

            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.weight(1f).height(1.dp).background(BorderDefault))
                Text("hoặc", style = PdText.Body.copy(color = TextSecondary))
                Box(Modifier.weight(1f).height(1.dp).background(BorderDefault))
            }
            PdButton("Quét mã QR", ::scanQr, Modifier.fillMaxWidth(), style = ButtonStyle.Outline)
            scanError?.let { Text(it, style = PdText.Caption.copy(color = StatusDanger), modifier = Modifier.padding(top = 8.dp)) }

            when (val p = vm.preview) {
                PreviewState.None -> Unit
                PreviewState.Loading -> Text("Đang tìm nhóm...", style = PdText.Body.copy(color = TextSecondary), modifier = Modifier.padding(top = 20.dp))
                PreviewState.NotFound -> Text("Không tìm thấy nhóm với mã này.", style = PdText.BodyMedium.copy(color = StatusDanger), modifier = Modifier.padding(top = 20.dp))
                is PreviewState.Failed -> Text(p.message, style = PdText.BodyMedium.copy(color = StatusDanger), modifier = Modifier.padding(top = 20.dp))
                is PreviewState.Found -> GroupPreviewCard(p.group, Modifier.padding(top = 20.dp))
            }
            vm.error?.let { Text(it, style = PdText.BodyMedium.copy(color = StatusDanger), modifier = Modifier.padding(top = 12.dp)) }
        }
        BottomActionBar {
            PdButton(
                "Tham gia nhóm", vm::join, Modifier.fillMaxWidth(),
                enabled = vm.preview is PreviewState.Found, loading = vm.joining,
            )
        }
    }
}

@Composable
private fun GroupPreviewCard(group: GroupPreviewDto, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BrandGroupSoft).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PhotoThumb(null, Modifier.size(44.dp), tintIndex = 2, radius = 12.dp, url = group.coverUrl)
        Column {
            Text(group.name, style = PdText.H3, maxLines = 1)
            Text("${group.memberCount} thành viên · Trưởng nhóm: ${group.ownerName}", style = PdText.Body.copy(color = TextSecondary))
        }
    }
}

/** 6 ô nhập mã; một ô nhập ẩn nhận ký tự từ bàn phím. */
@Composable
private fun CodeInput(code: String, onChange: (String) -> Unit, focus: FocusRequester, modifier: Modifier = Modifier) {
    BasicTextField(
        value = code,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        cursorBrush = SolidColor(androidx.compose.ui.graphics.Color.Transparent),
        textStyle = PdText.H3.copy(color = androidx.compose.ui.graphics.Color.Transparent),
        modifier = modifier.focusRequester(focus),
        decorationBox = { inner ->
            Box {
                Box(Modifier.size(1.dp)) { inner() }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(CODE_LENGTH) { i ->
                        val active = i == code.length || (code.length == CODE_LENGTH && i == CODE_LENGTH - 1)
                        Box(
                            Modifier
                                .size(width = 46.dp, height = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(androidx.compose.ui.graphics.Color.White)
                                .border(if (code.length > i || active) 2.dp else 1.dp, if (code.length > i || active) BrandPrimary else BorderDefault, RoundedCornerShape(14.dp))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { focus.requestFocus() },
                            contentAlignment = Alignment.Center,
                        ) { Text(code.getOrNull(i)?.toString() ?: "", style = PdText.H1.copy(color = TextPrimary)) }
                    }
                }
            }
        },
    )
}
