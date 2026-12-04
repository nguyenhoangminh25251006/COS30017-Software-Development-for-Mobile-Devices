package com.example.pulsesense.ui.settings

import com.example.pulsesense.data.repository.EnvironmentRepository
import com.example.pulsesense.data.repository.LocationRepository
import com.example.pulsesense.data.remote.City
import com.example.pulsesense.R
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.pulsesense.data.repository.AppSettings
import com.example.pulsesense.data.repository.DeviceRepository
import com.example.pulsesense.data.repository.SessionRepository
import com.example.pulsesense.data.repository.SettingsRepository
import com.example.pulsesense.data.sensor.Transport
import com.example.pulsesense.domain.HeartZone
import com.example.pulsesense.ui.common.Event
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val device: DeviceRepository,
    private val sessions: SessionRepository,
    private val location: LocationRepository? = null,
    private val environment: EnvironmentRepository? = null,
) : ViewModel() {

    sealed interface TestResult {
        data object Running : TestResult
        data class Ok(val text: String) : TestResult
        data class Failed(val text: String) : TestResult
    }

    val state: LiveData<AppSettings> = settings.settings.asLiveData()

    private val _test = MutableLiveData<TestResult?>()
    val test: LiveData<TestResult?> = _test

    private val _message = MutableLiveData<Event<Int>>()
    val message: LiveData<Event<Int>> = _message

    fun maxHr(age: Int) = HeartZone.maxHeartRate(age)

    fun setAddress(address: String) {
        val clean = DeviceRepository.normaliseHost(address)
        if (clean.isNotEmpty() && clean != settings.current.deviceAddress) settings.update { it.copy(deviceAddress = clean) }
    }

    fun setTransport(t: Transport) = settings.update { it.copy(transport = t) }
    fun setDemo(on: Boolean) = settings.update { it.copy(demoMode = on) }
    fun setAge(age: Int) = settings.update { it.copy(age = age) }
    fun setCity(city: City) {
        settings.update { it.copy(city = city) }
        viewModelScope.launch { environment?.refresh(city) }
    }

    private val _locating = MutableLiveData(false)
    val locating: LiveData<Boolean> = _locating

    /** Gọi sau khi người dùng đã cấp quyền vị trí (Fragment xử lý hộp thoại quyền). */
    fun useDeviceLocation(fallbackName: String) {
        val repo = location ?: return
        if (_locating.value == true) return
        _locating.value = true
        viewModelScope.launch {
            val city = repo.currentCity(fallbackName)
            if (city != null) setCity(city) else _message.value = Event(R.string.msg_location_failed)
            _locating.value = false
        }
    }

    fun testConnection(address: String) {
        setAddress(address)
        _test.value = TestResult.Running
        viewModelScope.launch {
            device.testConnection(DeviceRepository.normaliseHost(address))
                .onSuccess { _test.value = TestResult.Ok("fw ${it.fw ?: "?"} · RSSI ${it.rssi ?: "?"} dBm · ${it.ip ?: ""}") }
                .onFailure { _test.value = TestResult.Failed(it.message ?: "Unreachable") }
        }
    }

    fun deleteAll() = viewModelScope.launch {
        sessions.deleteAll()
        _message.value = Event(R.string.msg_all_deleted)
    }
}
