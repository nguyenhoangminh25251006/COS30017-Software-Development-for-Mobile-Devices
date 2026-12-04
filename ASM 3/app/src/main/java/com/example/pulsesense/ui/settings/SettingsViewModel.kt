package com.example.pulsesense.ui.settings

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
) : ViewModel() {

    sealed interface TestResult {
        data object Running : TestResult
        data class Ok(val text: String) : TestResult
        data class Failed(val text: String) : TestResult
    }

    val state: LiveData<AppSettings> = settings.settings.asLiveData()

    private val _test = MutableLiveData<TestResult?>()
    val test: LiveData<TestResult?> = _test

    private val _message = MutableLiveData<Event<String>>()
    val message: LiveData<Event<String>> = _message

    fun maxHr(age: Int) = HeartZone.maxHeartRate(age)

    fun setAddress(address: String) {
        val clean = DeviceRepository.normaliseHost(address)
        if (clean.isNotEmpty() && clean != settings.current.deviceAddress) settings.update { it.copy(deviceAddress = clean) }
    }

    fun setTransport(t: Transport) = settings.update { it.copy(transport = t) }
    fun setDemo(on: Boolean) = settings.update { it.copy(demoMode = on) }
    fun setAge(age: Int) = settings.update { it.copy(age = age) }
    fun setCity(index: Int) = settings.update { it.copy(cityIndex = index) }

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
        _message.value = Event("All sessions deleted")
    }
}
