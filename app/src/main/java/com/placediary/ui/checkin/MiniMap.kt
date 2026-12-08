package com.placediary.ui.checkin

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.placediary.R
import com.placediary.ui.components.PdIcon
import com.placediary.ui.theme.BgSurface
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.PdText
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

private const val DEFAULT_ZOOM = 17.0

/**
 * Bản đồ OpenStreetMap thu nhỏ. Ghim cố định ở giữa; người dùng kéo bản đồ để chọn vị trí.
 * [recenterTo] đổi giá trị thì bản đồ bay về vị trí mới.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun MiniMap(
    initial: MapPoint,
    recenterTo: MapPoint,
    recenterToken: Int,
    onSettled: (latitude: Double, longitude: Double) -> Unit,
    onRecenterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 19.5
            controller.setZoom(DEFAULT_ZOOM)
            controller.setCenter(GeoPoint(initial.latitude, initial.longitude))
            // Bản đồ nằm trong màn hình cuộn dọc: giữ cử chỉ kéo cho bản đồ
            setOnTouchListener { v, event ->
                v.parent.requestDisallowInterceptTouchEvent(
                    event.action != MotionEvent.ACTION_UP && event.action != MotionEvent.ACTION_CANCEL,
                )
                false
            }
        }
    }

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    DisposableEffect(mapView) {
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean { report(); return false }
            override fun onZoom(event: ZoomEvent?): Boolean { report(); return false }
            fun report() {
                val c = mapView.mapCenter
                onSettled(c.latitude, c.longitude)
            }
        }
        mapView.addMapListener(listener)
        onDispose { mapView.removeMapListener(listener) }
    }

    LaunchedEffect(recenterToken) {
        if (recenterToken > 0) mapView.controller.animateTo(GeoPoint(recenterTo.latitude, recenterTo.longitude), DEFAULT_ZOOM, 400L)
    }

    Box(modifier.clip(RoundedCornerShape(16.dp))) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        // Ghim cố định ở tâm bản đồ
        Box(
            Modifier
                .align(Alignment.Center)
                .size(44.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(BrandPrimary)
                .border(3.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) { PdIcon(R.drawable.ic_map_pin, tint = Color.White, size = 22.dp) }

        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(BgSurface)
                .clickable(onClick = onRecenterClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PdIcon(R.drawable.ic_locate_fixed, tint = com.placediary.ui.theme.BrandPrimaryDark, size = 18.dp)
            Text("Vị trí của tôi", style = PdText.BodySemiBold)
        }
    }
}
