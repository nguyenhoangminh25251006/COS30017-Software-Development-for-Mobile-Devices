package com.example.pulsesense.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Open-Meteo (https://open-meteo.com) – miễn phí, không cần API key, CC BY 4.0.
 * Chọn vì: không phải giấu key trong APK, hỗ trợ cả thời tiết và chất lượng
 * không khí với cùng toạ độ, và trả JSON gọn (phù hợp mạng di động).
 *
 * Hai dịch vụ có host khác nhau nên dùng hai interface / hai Retrofit instance.
 */
interface ForecastApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,uv_index",
        @Query("hourly") hourly: String = "temperature_2m,weather_code",
        @Query("forecast_hours") hours: Int = 12,
        @Query("timezone") timezone: String = "auto",
    ): ForecastResponse
}

interface AirQualityApi {
    @GET("v1/air-quality")
    suspend fun airQuality(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("current") current: String = "european_aqi,pm2_5,pm10,ozone,nitrogen_dioxide",
        @Query("hourly") hourly: String = "european_aqi",
        @Query("forecast_hours") hours: Int = 12,
        @Query("timezone") timezone: String = "auto",
    ): AirQualityResponse
}

// ---------------------------------------------------------------- DTOs

data class ForecastResponse(
    val current: CurrentWeather?,
    val hourly: HourlyWeather?,
)

data class CurrentWeather(
    val time: String?,
    @SerializedName("temperature_2m") val temperature: Double?,
    @SerializedName("relative_humidity_2m") val humidity: Int?,
    @SerializedName("apparent_temperature") val feelsLike: Double?,
    @SerializedName("weather_code") val weatherCode: Int?,
    @SerializedName("wind_speed_10m") val windSpeed: Double?,
    @SerializedName("uv_index") val uvIndex: Double?,
)

data class HourlyWeather(
    val time: List<String>?,
    @SerializedName("temperature_2m") val temperature: List<Double?>?,
    @SerializedName("weather_code") val weatherCode: List<Int?>?,
)

data class AirQualityResponse(
    val current: CurrentAir?,
    val hourly: HourlyAir?,
)

data class CurrentAir(
    val time: String?,
    @SerializedName("european_aqi") val aqi: Int?,
    @SerializedName("pm2_5") val pm25: Double?,
    val pm10: Double?,
    val ozone: Double?,
    @SerializedName("nitrogen_dioxide") val no2: Double?,
)

data class HourlyAir(
    val time: List<String>?,
    @SerializedName("european_aqi") val aqi: List<Int?>?,
)
