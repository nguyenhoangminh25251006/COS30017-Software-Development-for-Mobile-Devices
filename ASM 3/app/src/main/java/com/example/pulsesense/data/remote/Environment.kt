package com.example.pulsesense.data.remote

import com.example.pulsesense.domain.AqiLevel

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
    val condition: String get() = WeatherCode.describe(weatherCode)
}

data class HourForecast(
    val hourLabel: String,
    val temperatureC: Double?,
    val weatherCode: Int,
    val aqi: Int?,
)

/** Bảng mã WMO mà Open-Meteo dùng, rút gọn thành nhóm hiển thị. */
object WeatherCode {
    fun describe(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        in 51..57 -> "Drizzle"
        in 61..67, in 80..82 -> "Rain"
        in 71..77, 85, 86 -> "Snow"
        in 95..99 -> "Thunderstorm"
        else -> "—"
    }

    fun isSunny(code: Int) = code <= 1
}

/** Toạ độ preset cho phần Settings (tránh xin quyền GPS chỉ để xem thời tiết). */
data class City(val name: String, val lat: Double, val lon: Double) {
    companion object {
        val PRESETS = listOf(
            City("Hawthorn, VIC", -37.8226, 145.0354),
            City("Melbourne CBD", -37.8136, 144.9631),
            City("Sydney, NSW", -33.8688, 151.2093),
            City("Hà Nội", 21.0285, 105.8542),
            City("TP. Hồ Chí Minh", 10.8231, 106.6297),
            City("Đà Nẵng", 16.0544, 108.2022),
        )
    }
}
