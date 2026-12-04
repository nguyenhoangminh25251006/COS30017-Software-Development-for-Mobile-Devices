package com.example.pulsesense.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.pulsesense.data.remote.City
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Vị trí thật của máy để lấy thời tiết + không khí đúng nơi người dùng đang ở.
 *
 * Chỉ cần quyền COARSE (≈ vài km là đủ cho dự báo thời tiết) → tôn trọng quyền
 * riêng tư; dùng LocationManager của nền tảng nên không cần Google Play Services.
 * Toạ độ chỉ gửi cho Open-Meteo, không lưu lịch sử vị trí.
 */
class LocationRepository(private val context: Context) {

    /** Trả về null nếu chưa có quyền, tắt định vị, hoặc quá 10 s không có fix. */
    @SuppressLint("MissingPermission") // caller đã kiểm tra quyền qua ActivityResult
    suspend fun currentCity(fallbackName: String): City? {
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) return null

        val fix = withTimeoutOrNull(10_000) { freshFix(lm, providers.first()) }
            ?: providers.mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
            ?: return null

        val name = placeName(fix.latitude, fix.longitude)
            ?: City.nearestPreset(fix.latitude, fix.longitude)?.name // máy không có Geocoder (vd. emulator)
            ?: fallbackName
        return City(name, fix.latitude, fix.longitude, fromDevice = true)
    }

    @SuppressLint("MissingPermission")
    private suspend fun freshFix(lm: LocationManager, provider: String): Location? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            suspendCancellableCoroutine { cont ->
                val signal = android.os.CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                lm.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { cont.resume(it) }
            }
        } else {
            lm.getLastKnownLocation(provider)
        }

    /** "Cầu Giấy, Hà Nội" … theo ngôn ngữ hiện tại; null nếu máy không có Geocoder. */
    private suspend fun placeName(lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(5_000) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) { cont.resume(addresses.firstOrNull()) }
                        override fun onError(errorMessage: String?) { cont.resume(null) }
                    })
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocation(lat, lon, 1)?.firstOrNull() }.getOrNull()
            }
        }
        return address?.let { a ->
            listOfNotNull(a.subAdminArea ?: a.locality, a.adminArea).distinct().joinToString(", ").ifBlank { null }
        }
    }
}
