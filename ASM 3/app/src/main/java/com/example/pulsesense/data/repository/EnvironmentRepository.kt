package com.example.pulsesense.data.repository

import com.example.pulsesense.data.remote.AirQualityApi
import com.example.pulsesense.data.remote.City
import com.example.pulsesense.data.remote.EnvironmentSnapshot
import com.example.pulsesense.data.remote.ForecastApi
import com.example.pulsesense.data.remote.HourForecast
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Lấy thời tiết + không khí từ Open-Meteo.
 *
 *  - Hai request chạy SONG SONG bằng async/await (giảm ~một nửa độ trễ).
 *  - Cache 10 phút trong bộ nhớ: Home, Air và Measure dùng chung một snapshot,
 *    tránh gọi mạng lặp lại khi đổi tab (tiết kiệm pin và dữ liệu di động).
 *  - Mutex ngăn hai màn hình cùng lúc gửi hai request giống nhau.
 */
class EnvironmentRepository(
    private val forecastApi: ForecastApi,
    private val airApi: AirQualityApi,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()
    private val _latest = MutableStateFlow<EnvironmentSnapshot?>(null)
    val latest: StateFlow<EnvironmentSnapshot?> = _latest.asStateFlow()

    suspend fun refresh(city: City, force: Boolean = false): Result<EnvironmentSnapshot> = mutex.withLock {
        val cached = _latest.value
        if (!force && cached != null && cached.locationName == city.name && clock() - cached.fetchedAt < CACHE_MS) {
            return Result.success(cached)
        }
        runCatching {
            coroutineScope {
                val weatherCall = async { forecastApi.forecast(city.lat, city.lon) }
                val airCall = async { airApi.airQuality(city.lat, city.lon) }
                merge(city, weatherCall.await(), airCall.await())
            }
        }.onSuccess { _latest.value = it }
    }

    private fun merge(
        city: City,
        weather: com.example.pulsesense.data.remote.ForecastResponse,
        air: com.example.pulsesense.data.remote.AirQualityResponse,
    ): EnvironmentSnapshot {
        val cur = weather.current
        val times = weather.hourly?.time.orEmpty()
        val hourly = times.indices.map { i ->
            HourForecast(
                hourLabel = times[i].substringAfter('T').take(2),
                isNow = i == 0,
                temperatureC = weather.hourly?.temperature?.getOrNull(i),
                weatherCode = weather.hourly?.weatherCode?.getOrNull(i) ?: 0,
                aqi = air.hourly?.aqi?.getOrNull(i),
            )
        }
        return EnvironmentSnapshot(
            locationName = city.name,
            temperatureC = cur?.temperature ?: 0.0,
            feelsLikeC = cur?.feelsLike,
            humidity = cur?.humidity,
            weatherCode = cur?.weatherCode ?: 0,
            windKmh = cur?.windSpeed,
            uvIndex = cur?.uvIndex,
            aqi = air.current?.aqi,
            pm25 = air.current?.pm25,
            pm10 = air.current?.pm10,
            ozone = air.current?.ozone,
            no2 = air.current?.no2,
            hourly = hourly,
            fetchedAt = clock(),
        )
    }

    companion object {
        const val CACHE_MS = 10 * 60 * 1000L
    }
}
