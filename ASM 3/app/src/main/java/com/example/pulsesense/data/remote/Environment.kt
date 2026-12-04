package com.example.pulsesense.data.remote

import androidx.annotation.StringRes
import com.example.pulsesense.R
import com.example.pulsesense.domain.AqiLevel
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Mô hình gộp thời tiết + không khí mà UI dùng (không lộ DTO ra ngoài tầng data). */
data class EnvironmentSnapshot(
    val locationName: String,
    val temperatureC: Double,
    val feelsLikeC: Double?,
    val humidity: Int?,
    val weatherCode: Int,
    val windKmh: Double?,
    val uvIndex: Double?,
    val aqi: Int?,
    val pm25: Double?,
    val pm10: Double?,
    val ozone: Double?,
    val no2: Double?,
    val hourly: List<HourForecast>,
    val fetchedAt: Long,
) {
    val aqiLevel: AqiLevel? get() = aqi?.let(AqiLevel::of)
    @get:StringRes val conditionRes: Int get() = WeatherCode.describe(weatherCode)
}

data class HourForecast(
    /** Giờ địa phương "HH" của thành phố; [isNow] = mốc hiện tại (UI hiển thị "Bây giờ"/"Now"). */
    val hourLabel: String,
    val isNow: Boolean = false,
    val temperatureC: Double?,
    val weatherCode: Int,
    val aqi: Int?,
)

/** Bảng mã WMO mà Open-Meteo dùng, rút gọn thành nhóm hiển thị. */
object WeatherCode {
    @StringRes
    fun describe(code: Int): Int = when (code) {
        0 -> R.string.wx_clear
        1, 2 -> R.string.wx_partly_cloudy
        3 -> R.string.wx_overcast
        45, 48 -> R.string.wx_fog
        in 51..57 -> R.string.wx_drizzle
        in 61..67, in 80..82 -> R.string.wx_rain
        in 71..77, 85, 86 -> R.string.wx_snow
        in 95..99 -> R.string.wx_thunderstorm
        else -> R.string.wx_unknown
    }

    fun isSunny(code: Int) = code <= 1
}

/**
 * Vị trí lấy thời tiết/không khí. Hoặc là một thành phố preset, hoặc vị trí thật
 * của máy ([fromDevice] = true, lấy qua [com.example.pulsesense.data.repository.LocationRepository]).
 */
data class City(val name: String, val lat: Double, val lon: Double, val fromDevice: Boolean = false) {
    companion object {
        /** Việt Nam trước (người dùng chính), sau đó là cơ sở Swinburne ở Úc. */
        val PRESETS = listOf(
            City("Hà Nội", 21.0285, 105.8542),
            City("TP. Hồ Chí Minh", 10.8231, 106.6297),
            City("Đà Nẵng", 16.0544, 108.2022),
            City("Hải Phòng", 20.8449, 106.6881),
            City("Huế", 16.4637, 107.5909),
            City("Cần Thơ", 10.0452, 105.7469),
            City("Nha Trang", 12.2388, 109.1967),
            City("Hawthorn, VIC", -37.8226, 145.0354),
            City("Melbourne", -37.8136, 144.9631),
            City("Sydney", -33.8688, 151.2093),
        )

        /**
         * Mặc định trước khi người dùng chọn / cho phép định vị: đoán theo múi giờ
         * của máy để người ở Việt Nam không thấy thời tiết nước Úc.
         */
        /** Thành phố preset gần nhất trong [maxKm] (công thức haversine), dùng làm tên khi không reverse-geocode được. */
        fun nearestPreset(lat: Double, lon: Double, maxKm: Double = 60.0): City? =
            PRESETS.map { it to distanceKm(lat, lon, it.lat, it.lon) }
                .filter { it.second <= maxKm }
                .minByOrNull { it.second }?.first

        fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            return 6371.0 * 2 * atan2(sqrt(a), sqrt(1 - a))
        }

        fun defaultFor(timeZoneId: String): City = when {
            timeZoneId.startsWith("Australia/Sydney") -> PRESETS.first { it.name == "Sydney" }
            timeZoneId.startsWith("Australia/") -> PRESETS.first { it.name.startsWith("Hawthorn") }
            timeZoneId == "Asia/Ho_Chi_Minh" || timeZoneId == "Asia/Saigon" -> PRESETS.first()
            else -> PRESETS.first()
        }
    }
}
