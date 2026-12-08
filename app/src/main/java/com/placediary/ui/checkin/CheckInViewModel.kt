package com.placediary.ui.checkin

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.data.local.GroupWithCount
import com.placediary.data.local.PlaceEntity
import com.placediary.data.repository.CheckInDraft
import com.placediary.data.repository.DraftPhoto
import com.placediary.ui.Fmt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.LocalDate
import java.time.ZoneId

const val MAX_PHOTOS = 10
const val MAX_NOTE_LENGTH = 500

data class CheckInForm(
    val editId: String? = null,
    /** null = nhật ký cá nhân. */
    val groupId: String? = null,
    val place: PlaceEntity? = null,
    val photos: List<DraftPhoto> = emptyList(),
    val rating: Int = 0,
    val note: String = "",
    val visitedAt: Long = todayMillis(),
    val dateFromPhoto: Boolean = false,
    /** Chỉ gồm chữ số. */
    val costDigits: String = "",
) {
    val isEdit: Boolean get() = editId != null
}

/** Vị trí người dùng ghim để tạo địa điểm mới (màn "Đặt tên địa điểm"). */
data class PlacePin(val latitude: Double?, val longitude: Double?, val address: String)

fun todayMillis(): Long = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

/**
 * Trạng thái của cả luồng Check-in (tạo, chọn nơi lưu, chọn địa điểm, đặt tên, lưu thành công).
 * ViewModel gắn với nav graph của luồng nên các màn hình dùng chung một biểu mẫu.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CheckInViewModel(private val c: AppContainer) : ViewModel() {

    var form by mutableStateOf(CheckInForm())
        private set
    var showErrors by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
    var savedId by mutableStateOf<String?>(null)
        private set
    var savedOffline by mutableStateOf(false)
        private set
    var pin by mutableStateOf<PlacePin?>(null)
    /** Đã có check-in cùng địa điểm trong ngày: hỏi lại trước khi lưu. */
    var duplicateWarning by mutableStateOf(false)
        private set

    private var started = false

    val groups: StateFlow<List<GroupWithCount>> =
        c.groupRepository.groups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val userName: StateFlow<String> = c.sessionStore.userId.filterNotNull()
        .flatMapLatest { c.profileRepository.profile(it) }
        .map { it?.fullName.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    /** Chỉ chạy lần đầu của một luồng; quay lại các màn trong luồng không đặt lại biểu mẫu. */
    fun start(editId: String?, groupId: String?, placeId: String?) {
        if (started) return
        started = true
        viewModelScope.launch {
            when {
                editId != null -> c.diaryRepository.detail(editId).first()?.let { d ->
                    form = CheckInForm(
                        editId = editId,
                        groupId = d.checkIn.groupId,
                        place = d.place,
                        photos = d.sortedPhotos.map { DraftPhoto(it.id, it.localPath, it.remotePath) },
                        rating = d.checkIn.rating,
                        note = d.checkIn.note,
                        visitedAt = d.checkIn.visitedAt,
                        costDigits = if (d.checkIn.cost > 0) d.checkIn.cost.toString() else "",
                    )
                }
                else -> {
                    val place = placeId?.let { c.diaryRepository.getPlace(it) }
                    form = form.copy(groupId = groupId, place = place)
                }
            }
        }
    }

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val room = MAX_PHOTOS - form.photos.size
            val accepted = uris.take(room)
            var next = form.copy(photos = form.photos + accepted.map { DraftPhoto(sourceUri = it) })
            // Ngày đi lấy từ ảnh đầu tiên có thông tin EXIF, trừ khi người dùng đã tự chọn ngày
            if (!form.dateFromPhoto && !form.isEdit) {
                accepted.firstNotNullOfOrNull { c.photoStorage.readTakenDate(it) }?.let { taken ->
                    next = next.copy(
                        visitedAt = Fmt.localDate(taken).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                        dateFromPhoto = true,
                    )
                }
            }
            form = next
        }
    }

    fun removePhoto(id: String) {
        form = form.copy(photos = form.photos.filterNot { it.id == id })
    }

    fun setGroup(groupId: String?) { form = form.copy(groupId = groupId) }
    fun setPlace(place: PlaceEntity) { form = form.copy(place = place) }
    fun setRating(rating: Int) { form = form.copy(rating = rating) }
    fun setNote(note: String) { form = form.copy(note = note.take(MAX_NOTE_LENGTH)) }
    fun setCost(text: String) { form = form.copy(costDigits = text.filter { it.isDigit() }.take(10).trimStart('0')) }
    fun setDate(millis: Long) { form = form.copy(visitedAt = millis, dateFromPhoto = false) }

    fun dismissDuplicateWarning() { duplicateWarning = false }

    /** [confirmedDuplicate] = người dùng đã chọn "Vẫn lưu" sau cảnh báo trùng. */
    fun save(confirmedDuplicate: Boolean = false) {
        val f = form
        showErrors = true
        if (f.place == null || f.rating < 1 || saving) return
        saving = true
        errorMessage = null
        duplicateWarning = false
        viewModelScope.launch {
            try {
                val userId = c.sessionStore.currentUserId() ?: error("not_authenticated")
                if (!confirmedDuplicate && !f.isEdit &&
                    c.diaryRepository.hasVisitOnDay(userId, f.place.id, f.visitedAt, f.editId)
                ) {
                    duplicateWarning = true
                    saving = false
                    return@launch
                }
                savedOffline = !c.networkMonitor.isOnline.value
                savedId = c.diaryRepository.save(
                    userId,
                    CheckInDraft(
                        id = f.editId,
                        groupId = f.groupId,
                        place = f.place,
                        rating = f.rating,
                        note = f.note,
                        visitedAt = f.visitedAt,
                        cost = f.costDigits.toLongOrNull() ?: 0L,
                        photos = f.photos,
                    ),
                )
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = "Không thể lưu kỷ niệm. Vui lòng thử lại."
            }
            saving = false
        }
    }
}
