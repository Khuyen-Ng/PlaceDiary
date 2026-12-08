package com.placediary.data.place

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Lấy vị trí hiện tại của thiết bị. */
class LocationProvider(private val context: Context) {

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Dịch vụ định vị của thiết bị có đang bật không. */
    fun isEnabled(): Boolean = context.getSystemService(LocationManager::class.java).isLocationEnabled

    /** Trả về null nếu thiếu quyền, tắt định vị hoặc không lấy được vị trí. */
    @SuppressLint("MissingPermission")
    suspend fun current(): Location? {
        if (!hasPermission() || !isEnabled()) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { cont ->
            val cancel = CancellationTokenSource()
            cont.invokeOnCancellation { cancel.cancel() }
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancel.token)
                .addOnSuccessListener { location ->
                    if (location != null) cont.resume(location)
                    else client.lastLocation
                        .addOnSuccessListener { cont.resume(it) }
                        .addOnFailureListener { cont.resume(null) }
                }
                .addOnFailureListener { cont.resume(null) }
        }
    }
}
