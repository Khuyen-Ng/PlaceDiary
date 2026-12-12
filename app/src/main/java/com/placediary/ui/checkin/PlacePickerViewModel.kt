package com.placediary.ui.checkin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.placediary.AppContainer
import com.placediary.data.place.PlaceCandidate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class LocationStatus { Loading, Ready, NoPermission, Disabled }

sealed interface ListState {
    data object Idle : ListState
    data object Loading : ListState
    data class Success(val items: List<PlaceCandidate>) : ListState
    data object Error : ListState
}

data class MapPoint(val latitude: Double, val longitude: Double)

class PlacePickerViewModel(private val c: AppContainer) : ViewModel() {

    var query by mutableStateOf("")
        private set
    var locationStatus by mutableStateOf(LocationStatus.Loading)
        private set
    /** Vị trí thật của người dùng. */
    var myLocation by mutableStateOf<MapPoint?>(null)
        private set
    /** Tâm bản đồ — người dùng kéo bản đồ để ghim chỗ khác. */
    var center by mutableStateOf<MapPoint?>(null)
        private set
    var district by mutableStateOf("")
        private set
    var nearby by mutableStateOf<ListState>(ListState.Idle)
        private set
    var search by mutableStateOf<ListState>(ListState.Idle)
        private set

    private var nearbyJob: Job? = null
    private var searchJob: Job? = null

    private var locateJob: Job? = null

    /** Đã có vị trí thì giữ nguyên (không tải lại bản đồ khi quay về màn hình). */
    fun locate() {
        if (locationStatus == LocationStatus.Ready && myLocation != null) return
        locateJob?.cancel()
        locateJob = viewModelScope.launch {
            locationStatus = when {
                !c.locationProvider.hasPermission() -> LocationStatus.NoPermission
                !c.locationProvider.isEnabled() -> LocationStatus.Disabled
                else -> LocationStatus.Loading
            }
            if (locationStatus != LocationStatus.Loading) return@launch
            val here = c.locationProvider.current()
            if (here == null) {
                locationStatus = LocationStatus.Disabled
                return@launch
            }
            val point = MapPoint(here.latitude, here.longitude)
            myLocation = point
            center = point
            locationStatus = LocationStatus.Ready
            loadNearby(point, immediately = true)
        }
    }

    /** Gọi mỗi khi bản đồ dừng kéo. Tải lại danh sách sau một nhịp để không gọi mạng liên tục. */
    fun onMapSettled(latitude: Double, longitude: Double) {
        val point = MapPoint(latitude, longitude)
        if (center == point) return
        center = point
        loadNearby(point, immediately = false)
    }

    private fun loadNearby(point: MapPoint, immediately: Boolean) {
        nearbyJob?.cancel()
        nearbyJob = viewModelScope.launch {
            if (!immediately) delay(500)
            nearby = ListState.Loading
            launch {
                c.placeSearch.reverse(point.latitude, point.longitude).onSuccess { district = it.district }
            }
            nearby = c.placeSearch.nearby(point.latitude, point.longitude).fold(
                onSuccess = { ListState.Success(it) },
                onFailure = { ListState.Error },
            )
        }
    }

    fun onQueryChange(text: String) {
        query = text
        searchJob?.cancel()
        if (text.isBlank()) {
            search = ListState.Idle
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            search = ListState.Loading
            val near = myLocation
            search = c.placeSearch.search(text, near?.latitude, near?.longitude).fold(
                onSuccess = { ListState.Success(it) },
                onFailure = { ListState.Error },
            )
        }
    }
}
