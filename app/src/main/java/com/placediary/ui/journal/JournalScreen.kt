package com.placediary.ui.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.R
import com.placediary.data.local.CheckInDetail
import com.placediary.data.local.GroupWithCount
import com.placediary.data.local.SyncState
import com.placediary.ui.Fmt
import com.placediary.ui.SyncOnResume
import com.placediary.ui.appViewModel
import com.placediary.ui.areaText
import com.placediary.ui.authorName
import com.placediary.ui.chipKind
import com.placediary.ui.chipText
import com.placediary.ui.components.EmptyState
import com.placediary.ui.components.FilterPill
import com.placediary.ui.components.IconAction
import com.placediary.ui.components.MemoryRow
import com.placediary.ui.components.NoticeStrip
import com.placediary.ui.components.OfflineBanner
import com.placediary.ui.components.PdSearchField
import com.placediary.ui.components.PdTopBar
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.components.SegmentedControl
import com.placediary.ui.firstPhotoPath
import com.placediary.ui.placeName
import com.placediary.ui.theme.BorderDefault
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.StatusDangerSoft
import com.placediary.ui.theme.StatusStar
import com.placediary.ui.theme.StatusWarningSoft
import com.placediary.ui.theme.TextPrimary
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.YearMonth

/** Tab trong Nhật ký. */
enum class JournalTab(val label: String) { All("Tất cả"), Personal("Cá nhân"), Group("Nhóm") }

data class JournalFilters(
    val tab: JournalTab = JournalTab.All,
    val month: YearMonth? = null,
    val minStars: Int = 0,
    val groupId: String? = null,
    val query: String = "",
)

data class MonthSection(val month: YearMonth, val placeCount: Int, val items: List<CheckInDetail>)

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModel(private val c: AppContainer, initialTab: JournalTab) : ViewModel() {
    private val filters = MutableStateFlow(JournalFilters(tab = initialTab))
    val currentFilters: StateFlow<JournalFilters> = filters

    private val all = c.diaryRepository.all()

    val groups: StateFlow<List<GroupWithCount>> =
        c.groupRepository.groups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Các tháng có kỷ niệm, mới nhất trước — dùng cho bộ lọc tháng. */
    val availableMonths: StateFlow<List<YearMonth>> = all
        .combine(filters) { list, _ -> list.map { YearMonth.from(Fmt.localDate(it.checkIn.visitedAt)) }.distinct() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sections: StateFlow<List<MonthSection>?> = combine(all, filters) { list, f ->
        list.filter { it.matches(f) }
            .groupBy { YearMonth.from(Fmt.localDate(it.checkIn.visitedAt)) }
            .map { (month, items) -> MonthSection(month, items.map { it.checkIn.placeId }.distinct().size, items) }
            .sortedByDescending { it.month }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Còn bao nhiêu check-in của mình chưa gửi được (để hiện cảnh báo). */
    val isOnline: StateFlow<Boolean> = c.networkMonitor.isOnline

    val userId: StateFlow<String?> =
        c.sessionStore.userId.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun update(transform: (JournalFilters) -> JournalFilters) = filters.value.let { filters.value = transform(it) }

    fun retrySync() = c.diaryRepository.retrySync()

    private fun CheckInDetail.matches(f: JournalFilters): Boolean {
        if (f.tab == JournalTab.Personal && checkIn.groupId != null) return false
        if (f.tab == JournalTab.Group && checkIn.groupId == null) return false
        if (f.groupId != null && checkIn.groupId != f.groupId) return false
        if (checkIn.rating < f.minStars) return false
        if (f.month != null && YearMonth.from(Fmt.localDate(checkIn.visitedAt)) != f.month) return false
        val q = f.query.trim()
        if (q.isNotEmpty()) {
            val haystack = listOf(placeName(), place?.address.orEmpty(), authorName(), checkIn.note).joinToString(" ")
            if (!haystack.contains(q, ignoreCase = true)) return false
        }
        return true
    }
}

private const val MAX_SYNC_ATTEMPTS_BEFORE_ERROR = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    initialTab: JournalTab,
    onBack: () -> Unit,
    onOpenMemory: (String) -> Unit,
    onCheckIn: () -> Unit,
) {
    val vm = appViewModel(key = "journal-$initialTab") { JournalViewModel(it, initialTab) }
    val filters by vm.currentFilters.collectAsStateWithLifecycle()
    val sections by vm.sections.collectAsStateWithLifecycle()
    val months by vm.availableMonths.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val online by vm.isOnline.collectAsStateWithLifecycle()
    val userId by vm.userId.collectAsStateWithLifecycle()
    SyncOnResume()

    var searching by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<FilterSheet?>(null) }
    val focus = remember { FocusRequester() }

    ScreenColumn {
        if (searching) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(56.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconAction(R.drawable.ic_arrow_left, { searching = false; vm.update { it.copy(query = "") } })
                PdSearchField(
                    filters.query, { q -> vm.update { it.copy(query = q) } },
                    "Tìm theo tên quán, địa chỉ...", Modifier.weight(1f).focusRequester(focus),
                )
            }
            androidx.compose.runtime.LaunchedEffect(Unit) { focus.requestFocus() }
        } else {
            PdTopBar("Nhật ký của bạn", onBack = onBack, actions = {
                IconAction(R.drawable.ic_search, { searching = true })
            })
        }

        if (!online) OfflineBanner("Đang ngoại tuyến · Hiện dữ liệu đã lưu")

        Column(Modifier.padding(horizontal = 16.dp).padding(top = if (online) 4.dp else 12.dp)) {
            SegmentedControl(
                JournalTab.entries.map { it.label }, filters.tab.ordinal,
                { i -> vm.update { it.copy(tab = JournalTab.entries[i]) } },
            )
            LazyRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterPill(
                        filters.month?.let { "Tháng ${it.monthValue}" } ?: "Tất cả tháng",
                        R.drawable.ic_calendar, { sheet = FilterSheet.Month }, active = filters.month != null,
                    )
                }
                item {
                    FilterPill(
                        if (filters.minStars == 0) "Mọi mức sao" else "Từ ${filters.minStars} sao",
                        R.drawable.ic_star, { sheet = FilterSheet.Stars }, active = filters.minStars > 0,
                    )
                }
                item {
                    FilterPill(
                        groups.firstOrNull { it.group.id == filters.groupId }?.group?.name ?: "Bộ lọc",
                        R.drawable.ic_list_filter, { sheet = FilterSheet.Group }, active = filters.groupId != null,
                    )
                }
            }
        }

        val list = sections
        when {
            list == null -> Unit
            list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                JournalEmpty(filters, onCheckIn)
            }
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                list.forEach { section ->
                    item(key = "h-${section.month}") {
                        Text(
                            "Tháng ${section.month.monthValue}, ${section.month.year} · ${section.placeCount} nơi",
                            style = PdText.BodySemiBold.copy(color = TextSecondary),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(section.items, key = { it.checkIn.id }) { item ->
                        JournalItem(item, userId, online, onOpenMemory, vm::retrySync)
                    }
                }
            }
        }
    }

    sheet?.let { current ->
        val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { sheet = null }, sheetState = state, containerColor = com.placediary.ui.theme.BgSurface) {
            when (current) {
                FilterSheet.Month -> OptionList(
                    "Chọn tháng",
                    listOf("Tất cả tháng" to null) + months.map { "Tháng ${it.monthValue}, ${it.year}" to it },
                    filters.month,
                ) { month -> vm.update { it.copy(month = month) }; sheet = null }
                FilterSheet.Stars -> OptionList(
                    "Mức sao",
                    listOf("Mọi mức sao" to 0) + (5 downTo 1).map { "Từ $it sao" to it },
                    filters.minStars,
                ) { stars -> vm.update { it.copy(minStars = stars) }; sheet = null }
                FilterSheet.Group -> OptionList(
                    "Lọc theo nhóm",
                    listOf("Tất cả" to null) + groups.map { it.group.name to it.group.id },
                    filters.groupId,
                ) { id -> vm.update { it.copy(groupId = id) }; sheet = null }
            }
        }
    }
}

private enum class FilterSheet { Month, Stars, Group }

@Composable
private fun JournalItem(
    item: CheckInDetail,
    userId: String?,
    online: Boolean,
    onOpen: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val c = item.checkIn
    val pending = c.syncState == SyncState.PENDING
    val mine = c.userId == userId
    val subText = when {
        pending -> "Chờ đồng bộ"
        item.group != null -> if (mine) "Bạn" else item.authorName()
        else -> item.areaText()
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MemoryRow(
            title = item.placeName(),
            chipText = item.chipText(),
            chipKind = item.chipKind(),
            dateText = Fmt.dateOrToday(c.visitedAt),
            rating = c.rating,
            subText = subText,
            photoPath = item.firstPhotoPath(),
            tintIndex = item.checkIn.id.hashCode(),
            onClick = { onOpen(c.id) },
        )
        if (pending && mine) {
            val waitingPhotos = item.photos.count { it.remotePath == null }
            if (c.syncAttempts >= MAX_SYNC_ATTEMPTS_BEFORE_ERROR || (online && c.syncError != null)) {
                // Có lý do cụ thể thì hiện ngay để biết vì sao chưa gửi được
                SyncErrorCard(c.syncAttempts, item.placeName(), c.syncError, onRetry)
            } else if (waitingPhotos > 0) {
                NoticeStrip(
                    R.drawable.ic_clock,
                    if (online) "Đang gửi $waitingPhotos ảnh lên máy chủ..."
                    else "$waitingPhotos ảnh đang chờ tải lên, sẽ tự gửi khi có mạng",
                    StatusWarningSoft, StatusStar,
                )
            }
        }
    }
}

@Composable
private fun SyncErrorCard(attempts: Int, placeName: String, reason: String?, onRetry: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .background(StatusDangerSoft)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(com.placediary.ui.theme.BgSurface),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) { PdIcon(R.drawable.ic_image, tint = StatusDanger, size = 20.dp) }
        Column(Modifier.weight(1f)) {
            Text("Tải ảnh thất bại", style = PdText.H3.copy(color = StatusDanger))
            Text(
                if (attempts > 0) "Đã thử $attempts lần · $placeName" else placeName,
                style = PdText.Caption.copy(color = TextSecondary), maxLines = 1,
            )
            if (!reason.isNullOrBlank()) Text(reason, style = PdText.Caption.copy(color = TextSecondary), maxLines = 3)
        }
        Text(
            "Thử lại",
            style = PdText.BodySemiBold.copy(color = StatusDanger),
            modifier = Modifier.clickable(onClick = onRetry).padding(8.dp),
        )
    }
}

@Composable
private fun JournalEmpty(filters: JournalFilters, onCheckIn: () -> Unit) {
    val filtered = filters.month != null || filters.minStars > 0 || filters.groupId != null || filters.query.isNotBlank()
    when {
        filtered -> EmptyState(R.drawable.ic_search, "Không có kỷ niệm phù hợp", "Thử đổi hoặc bỏ bớt bộ lọc để xem thêm.")
        filters.tab == JournalTab.Group -> EmptyState(
            R.drawable.ic_users, "Nhóm chưa có kỷ niệm nào",
            "Cùng check-in nơi cả nhóm vừa ghé để bắt đầu nhật ký chung.", actionLabel = "Check-in ngay", onAction = onCheckIn,
        )
        filters.tab == JournalTab.Personal -> EmptyState(
            R.drawable.ic_map_pin, "Nhật ký cá nhân còn trống",
            "Lưu lại những nơi bạn đã ghé, chỉ mình bạn thấy.", actionLabel = "Check-in ngay", onAction = onCheckIn,
        )
        else -> EmptyState(
            R.drawable.ic_map_pin, "Chưa có kỷ niệm nào",
            "Check-in nơi bạn vừa ghé để bắt đầu nhật ký của mình.", actionLabel = "Check-in ngay", onAction = onCheckIn,
        )
    }
}

@Composable
private fun <T> OptionList(title: String, options: List<Pair<String, T>>, selected: T, onSelect: (T) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding()) {
        Text(title, style = PdText.Title, modifier = Modifier.padding(bottom = 8.dp))
        options.forEach { (label, value) ->
            Row(
                Modifier.fillMaxWidth().height(48.dp).clickable { onSelect(value) },
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text(label, style = PdText.Input.copy(color = TextPrimary), modifier = Modifier.weight(1f))
                if (value == selected) PdIcon(R.drawable.ic_check, tint = BrandPrimary)
            }
        }
    }
}
