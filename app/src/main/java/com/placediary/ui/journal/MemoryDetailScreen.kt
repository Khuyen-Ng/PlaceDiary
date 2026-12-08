package com.placediary.ui.journal

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.local.CheckInDetail
import com.placediary.data.local.PlaceEntity
import com.placediary.ui.Fmt
import com.placediary.ui.appViewModel
import com.placediary.ui.areaText
import com.placediary.ui.chipKind
import com.placediary.ui.chipText
import com.placediary.ui.components.ButtonStyle
import com.placediary.ui.components.EmptyState
import com.placediary.ui.components.IconAction
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdCard
import com.placediary.ui.components.PdChip
import com.placediary.ui.components.PdDialog
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.PhotoThumb
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.components.StarRow
import com.placediary.ui.components.BottomActionBar
import com.placediary.ui.placeName
import com.placediary.ui.theme.BgMuted
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.StatusDangerSoft
import com.placediary.ui.theme.TextPrimary
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MemoryDetailViewModel(private val c: AppContainer, private val id: String) : ViewModel() {
    val userId: StateFlow<String?> = c.sessionStore.userId.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val detail: StateFlow<CheckInDetail?> = c.diaryRepository.detail(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Đây là lần ghé thứ mấy của mình tại quán này (tính đến ngày của kỷ niệm). */
    val visitNumber: StateFlow<Int> = combine(c.diaryRepository.all(), detail, userId) { all, current, me ->
        if (current == null || me == null) 1
        else all.count {
            it.checkIn.userId == me && it.checkIn.placeId == current.checkIn.placeId &&
                it.checkIn.visitedAt <= current.checkIn.visitedAt
        }.coerceAtLeast(1)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1)

    /** Lưu các ảnh vào thư viện điện thoại. [onDone] nhận (số ảnh lưu được, tổng số ảnh). */
    fun download(paths: List<String?>, baseName: String, onDone: (saved: Int, total: Int) -> Unit) {
        viewModelScope.launch {
            val stamp = System.currentTimeMillis()
            var saved = 0
            paths.forEachIndexed { index, path ->
                if (path != null && c.photoStorage.saveToGallery(path, "PlaceDiary_${baseName}_${stamp}_${index + 1}")) saved++
            }
            onDone(saved, paths.size)
        }
    }

    /** Ẩn kỷ niệm ngay; trả về trạng thái cũ để màn gốc cho phép hoàn tác. */
    fun delete(onDone: (previousState: Int?) -> Unit) {
        viewModelScope.launch { onDone(c.diaryRepository.markDeleted(id)) }
    }
}

@Composable
fun MemoryDetailScreen(
    id: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDeleted: (id: String, previousState: Int) -> Unit,
) {
    val vm = appViewModel(key = "memory-$id") { MemoryDetailViewModel(it, id) }
    val detail by vm.detail.collectAsStateWithLifecycle()
    val me by vm.userId.collectAsStateWithLifecycle()
    val visitNumber by vm.visitNumber.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var selectedPhoto by remember { mutableIntStateOf(0) }
    var showAllThumbs by remember { mutableStateOf(false) }
    var downloadMenu by remember { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<List<String?>?>(null) }

    fun startDownload(paths: List<String?>) {
        val name = detail?.placeName()?.filter { it.isLetterOrDigit() }?.take(20).orEmpty().ifEmpty { "kyniem" }
        vm.download(paths, name) { saved, total ->
            val message = when {
                saved == 0 -> "Ảnh chưa có trên máy. Hãy thử lại khi có mạng."
                saved < total -> "Đã lưu $saved/$total ảnh vào thư viện (Pictures/PlaceDiary)"
                else -> "Đã lưu $saved ảnh vào thư viện (Pictures/PlaceDiary)"
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
    // Android 9 cần cấp quyền ghi bộ nhớ trước khi lưu ảnh; Android 10 trở lên không cần
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val paths = pendingDownload
        pendingDownload = null
        if (granted && paths != null) startDownload(paths)
        else Toast.makeText(context, "Cần cấp quyền lưu ảnh để tải về máy.", Toast.LENGTH_LONG).show()
    }
    fun requestDownload(paths: List<String?>) {
        val needsPermission = Build.VERSION.SDK_INT < 29 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingDownload = paths
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            startDownload(paths)
        }
    }

    val item = detail
    val mine = item != null && item.checkIn.userId == me

    ScreenColumn {
        PdTopBar("Chi tiết kỷ niệm", onBack = onBack, actions = {
            if (mine) {
                Box {
                    IconAction(R.drawable.ic_ellipsis, { menuOpen = true }, tint = TextPrimary)
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Sửa", style = PdText.Body) }, onClick = { menuOpen = false; onEdit(id) })
                        DropdownMenuItem(
                            text = { Text("Xóa", style = PdText.Body.copy(color = StatusDanger)) },
                            onClick = { menuOpen = false; confirmDelete = true },
                        )
                    }
                }
            }
        })

        if (item == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(R.drawable.ic_map_pin, "Không tìm thấy kỷ niệm", "Kỷ niệm này có thể đã bị xóa.")
            }
        } else {
            val photos = item.sortedPhotos
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box {
                    PhotoPager(photos.map { it.localPath }, selectedPhoto) { selectedPhoto = it }
                    if (photos.isNotEmpty()) {
                        Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                            Box(
                                Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(TextPrimary.copy(alpha = 0.55f)).clickable { downloadMenu = true },
                                contentAlignment = Alignment.Center,
                            ) { PdIcon(R.drawable.ic_download, tint = androidx.compose.ui.graphics.Color.White, size = 20.dp) }
                            DropdownMenu(expanded = downloadMenu, onDismissRequest = { downloadMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Tải ảnh này về máy", style = PdText.Body) },
                                    onClick = {
                                        downloadMenu = false
                                        requestDownload(listOf(photos.getOrNull(selectedPhoto)?.localPath))
                                    },
                                )
                                if (photos.size > 1) DropdownMenuItem(
                                    text = { Text("Tải tất cả ${photos.size} ảnh", style = PdText.Body) },
                                    onClick = {
                                        downloadMenu = false
                                        requestDownload(photos.map { it.localPath })
                                    },
                                )
                            }
                        }
                    }
                }
                if (photos.size > 1) {
                    ThumbStrip(photos.map { it.localPath }, selectedPhoto, showAllThumbs, { selectedPhoto = it }, { showAllThumbs = true })
                }

                Text(item.placeName(), style = PdText.DisplayNumber)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdChip(item.chipText(), item.chipKind())
                    // Chạm vào địa chỉ để mở vị trí trên Google Maps
                    Row(
                        Modifier.weight(1f).then(
                            item.place?.let { place -> Modifier.clickable { openInMaps(context, place) } } ?: Modifier,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PdIcon(R.drawable.ic_map_pin, tint = BrandPrimary, size = 18.dp)
                        Text(
                            item.place?.address?.ifBlank { null } ?: item.areaText(),
                            style = PdText.Body.copy(color = BrandPrimary),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StarRow(item.checkIn.rating, size = 20.dp)
                    Text(
                        "${Fmt.ratingText(item.checkIn.rating)} · ${Fmt.ratingDetailLabel(item.checkIn.rating)}",
                        style = PdText.BodySemiBold,
                    )
                }

                PdCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        InfoRow(R.drawable.ic_calendar, "Ngày đi: ${Fmt.dateLong(item.checkIn.visitedAt)}")
                        if (item.checkIn.cost > 0) InfoRow(R.drawable.ic_wallet, "Chi phí: ${Fmt.money(item.checkIn.cost)}")
                        InfoRow(R.drawable.ic_heart, "Lần ghé thứ $visitNumber tại đây")
                    }
                }

                if (item.checkIn.note.isNotBlank()) {
                    Text("Cảm nhận", style = PdText.H2, modifier = Modifier.padding(top = 4.dp))
                    Text(item.checkIn.note, style = PdText.Input.copy(color = TextPrimary), modifier = Modifier.padding(bottom = 16.dp))
                }
            }

            BottomActionBar {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PdButton(
                        "Chia sẻ", { shareMemory(context, item) }, Modifier.weight(1f), style = ButtonStyle.Soft,
                    )
                    if (mine) PdButton("Sửa", { onEdit(id) }, Modifier.weight(1f), style = ButtonStyle.Outline)
                }
            }
        }
    }

    if (confirmDelete) {
        PdDialog(
            iconRes = R.drawable.ic_trash_2,
            iconBackground = StatusDangerSoft,
            iconTint = StatusDanger,
            title = "Xóa kỷ niệm này?",
            message = "Ảnh, đánh giá và chi phí sẽ bị xóa khỏi nhật ký. Bạn có 5 giây để hoàn tác sau khi xóa.",
            primaryLabel = "Xóa kỷ niệm",
            primaryStyle = ButtonStyle.Danger,
            onPrimary = {
                confirmDelete = false
                vm.delete { previous -> if (previous != null) onDeleted(id, previous) else onBack() }
            },
            secondaryLabel = "Hủy",
            onSecondary = { confirmDelete = false },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun ThumbStrip(
    paths: List<String?>,
    selected: Int,
    showAll: Boolean,
    onSelect: (Int) -> Unit,
    onShowAll: () -> Unit,
) {
    val collapsed = !showAll && paths.size > 4
    val visible = if (collapsed) paths.take(3) else paths
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(visible) { index, path ->
            PhotoThumb(
                path,
                Modifier.size(width = 72.dp, height = 56.dp).clickable { onSelect(index) }
                    .then(if (index == selected) Modifier.border(2.dp, BrandPrimary, RoundedCornerShape(12.dp)) else Modifier),
                tintIndex = index, radius = 12.dp,
            )
        }
        if (collapsed) {
            item {
                Box(
                    Modifier.size(width = 72.dp, height = 56.dp).clip(RoundedCornerShape(12.dp)).background(BgMuted).clickable(onClick = onShowAll),
                    contentAlignment = Alignment.Center,
                ) { Text("+${paths.size - 3}", style = PdText.H3.copy(color = TextSecondary)) }
            }
        }
    }
}

@Composable
private fun InfoRow(iconRes: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PdIcon(iconRes, tint = BrandPrimary, size = 20.dp)
        Text(text, style = PdText.Input.copy(color = TextPrimary))
    }
}

private fun shareMemory(context: android.content.Context, item: CheckInDetail) {
    val text = buildString {
        append("${item.placeName()} · ★ ${Fmt.ratingText(item.checkIn.rating)} · ${Fmt.date(item.checkIn.visitedAt)}")
        item.place?.address?.takeIf { it.isNotBlank() }?.let { append("\n$it") }
        if (item.checkIn.note.isNotBlank()) append("\n\n${item.checkIn.note}")
        append("\n\nChia sẻ từ PlaceDiary")
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Chia sẻ kỷ niệm"))
}

/** Ảnh lớn có thể vuốt trái/phải; [selected] đồng bộ với dãy ảnh nhỏ bên dưới. */
@Composable
private fun PhotoPager(paths: List<String?>, selected: Int, onPageChanged: (Int) -> Unit) {
    val pageCount = maxOf(paths.size, 1)
    val pagerState = rememberPagerState(initialPage = selected.coerceIn(0, pageCount - 1), pageCount = { pageCount })
    LaunchedEffect(selected) {
        if (selected in 0 until pageCount && pagerState.currentPage != selected) pagerState.animateScrollToPage(selected)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { onPageChanged(it) }
    }
    Box(Modifier.fillMaxWidth().aspectRatio(328f / 196f)) {
        HorizontalPager(pagerState, Modifier.fillMaxSize(), pageSpacing = 8.dp) { page ->
            PhotoThumb(paths.getOrNull(page), Modifier.fillMaxSize(), tintIndex = page, radius = 16.dp, iconSize = 28.dp)
        }
        if (paths.size > 1) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(paths.size) { i ->
                    Box(
                        Modifier.size(if (i == pagerState.currentPage) 8.dp else 6.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(if (i == pagerState.currentPage) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.55f)),
                    )
                }
            }
        }
    }
}

/** Mở địa điểm trong Google Maps (hoặc trình duyệt nếu máy chưa cài Maps). */
private fun openInMaps(context: android.content.Context, place: PlaceEntity) {
    val query = if (place.latitude != null && place.longitude != null) {
        "${place.latitude},${place.longitude}"
    } else {
        Uri.encode("${place.name} ${place.address}".trim())
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$query"))
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Máy không có ứng dụng nào mở được liên kết: không có gì để làm
    }
}
