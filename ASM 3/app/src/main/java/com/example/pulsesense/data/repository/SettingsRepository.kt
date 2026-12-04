package com.example.pulsesense.data.repository

import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.pulsesense.data.remote.City
import com.example.pulsesense.data.sensor.Transport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val deviceAddress: String = "pulsesense.local",
    val transport: Transport = Transport.HTTP_POLLING,
    val demoMode: Boolean = false,
    val age: Int = 21,
    val cityIndex: Int = 0,
    val soundOn: Boolean = true,
) {
    val city: City get() = City.PRESETS.getOrElse(cityIndex) { City.PRESETS.first() }

    /** Transport thực sự dùng: demo mode ghi đè lựa chọn mạng. */
    val effectiveTransport: Transport get() = if (demoMode) Transport.DEMO else transport
}

/**
 * Cài đặt nhỏ, dạng key-value → SharedPreferences là đủ (Room dành cho dữ liệu
 * có cấu trúc). Bọc trong StateFlow để mọi ViewModel quan sát được thay đổi.
 */
class SettingsRepository(private val prefs: SharedPreferences) {

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val current: AppSettings get() = _settings.value

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        prefs.edit {
            putString(KEY_ADDRESS, next.deviceAddress)
            putString(KEY_TRANSPORT, next.transport.name)
            putBoolean(KEY_DEMO, next.demoMode)
            putInt(KEY_AGE, next.age)
            putInt(KEY_CITY, next.cityIndex)
            putBoolean(KEY_SOUND, next.soundOn)
        }
        _settings.value = next
    }

    private fun read(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            deviceAddress = prefs.getString(KEY_ADDRESS, d.deviceAddress) ?: d.deviceAddress,
            transport = runCatching { Transport.valueOf(prefs.getString(KEY_TRANSPORT, null) ?: "") }
                .getOrDefault(d.transport).takeIf { it != Transport.DEMO } ?: d.transport,
            demoMode = prefs.getBoolean(KEY_DEMO, d.demoMode),
            age = prefs.getInt(KEY_AGE, d.age),
            cityIndex = prefs.getInt(KEY_CITY, d.cityIndex),
            soundOn = prefs.getBoolean(KEY_SOUND, d.soundOn),
        )
    }

    private companion object {
        const val KEY_ADDRESS = "device_address"
        const val KEY_TRANSPORT = "transport"
        const val KEY_DEMO = "demo_mode"
        const val KEY_AGE = "age"
        const val KEY_CITY = "city_index"
        const val KEY_SOUND = "sound_on"
    }
}
