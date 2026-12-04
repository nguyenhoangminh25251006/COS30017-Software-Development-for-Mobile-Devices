package com.example.pulsesense

import android.content.Context
import com.example.pulsesense.data.local.AppDatabase
import com.example.pulsesense.data.remote.AirQualityApi
import com.example.pulsesense.data.remote.ForecastApi
import com.example.pulsesense.data.repository.DeviceRepository
import com.example.pulsesense.data.repository.LocationRepository
import com.example.pulsesense.data.repository.EnvironmentRepository
import com.example.pulsesense.data.repository.RoomSessionRepository
import com.example.pulsesense.data.repository.SessionRepository
import com.example.pulsesense.data.repository.SettingsRepository
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Dependency injection thủ công (theo hướng dẫn "Manual DI" của Android).
 * Với ~6 phụ thuộc, Hilt/Dagger là quá mức; container này giữ một instance
 * duy nhất cho database, HTTP client và các repository.
 */
class AppContainer(context: Context) {

    // Timeout ngắn: ESP32 nằm trong mạng LAN, nếu 3 s chưa trả lời thì coi như mất kết nối.
    private val sensorClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .pingInterval(10, TimeUnit.SECONDS)
        .build()

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun retrofit(baseUrl: String) = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(apiClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val database = AppDatabase.create(context)

    val settingsRepository = SettingsRepository(
        context.getSharedPreferences("pulsesense_settings", Context.MODE_PRIVATE)
    )

    val sessionRepository: SessionRepository = RoomSessionRepository(database.sessionDao())

    val environmentRepository = EnvironmentRepository(
        forecastApi = retrofit("https://api.open-meteo.com/").create(ForecastApi::class.java),
        airApi = retrofit("https://air-quality-api.open-meteo.com/").create(AirQualityApi::class.java),
    )

    val deviceRepository = DeviceRepository(sensorClient, settingsRepository)

    val locationRepository = LocationRepository(context.applicationContext)
}
