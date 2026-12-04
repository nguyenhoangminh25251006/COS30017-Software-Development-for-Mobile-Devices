package com.example.pulsesense.ui.home

import com.example.pulsesense.domain.UiText
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.pulsesense.data.local.SessionEntity
import com.example.pulsesense.data.remote.EnvironmentSnapshot
import com.example.pulsesense.data.repository.DeviceRepository
import com.example.pulsesense.data.repository.EnvironmentRepository
import com.example.pulsesense.data.repository.SessionRepository
import com.example.pulsesense.data.repository.SettingsRepository
import com.example.pulsesense.data.sensor.Transport
import com.example.pulsesense.domain.HealthAdvisor
import com.example.pulsesense.domain.HeartZone
import com.example.pulsesense.domain.SessionStats
import com.example.pulsesense.ui.common.Formatters
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Dashboard gộp 3 nguồn: Room (phiên đo), Open-Meteo (môi trường), ESP32 (trạng thái).
 * `combine` tạo ra MỘT UiState nhất quán → không có khoảnh khắc UI hiển thị
 * nửa dữ liệu cũ, nửa dữ liệu mới.
 */
class HomeViewModel(
    private val sessions: SessionRepository,
    private val environment: EnvironmentRepository,
    private val device: DeviceRepository,
    private val settings: SettingsRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    data class UiState(
        val latest: SessionEntity?,
        val zone: HeartZone?,
        val today: SessionStats,
        val recent: List<Int>,
        val environment: EnvironmentSnapshot?,
        val advice: UiText,
    )

    enum class DeviceStatus { CHECKING, ONLINE, OFFLINE, DEMO }

    val state: LiveData<UiState> = combine(
        sessions.observeRecent(14),
        sessions.observeSince(Formatters.startOfDay(clock())),
        environment.latest,
        settings.settings,
    ) { recent, today, env, s ->
        val latest = recent.firstOrNull()
        val zone = latest?.let { HeartZone.classify(it.avgBpm, s.age) }
        UiState(
            latest = latest,
            zone = zone,
            // min/max thật của các phiên trong ngày, không chỉ của giá trị trung bình
            today = if (today.isEmpty()) SessionStats.EMPTY else SessionStats(
                today.minOf { it.minBpm }, today.sumOf { it.avgBpm } / today.size, today.maxOf { it.maxBpm }, today.size,
            ),
            recent = recent.map { it.avgBpm }.reversed(),
            environment = env,
            advice = HealthAdvisor.advise(
                HealthAdvisor.Input(latest?.avgBpm, zone, env?.aqi, env?.temperatureC, env?.uvIndex)
            ),
        )
    }.asLiveData()

    private val _deviceStatus = MutableLiveData(DeviceStatus.CHECKING)
    val deviceStatus: LiveData<DeviceStatus> = _deviceStatus

    private val _envError = MutableLiveData<String?>()
    val envError: LiveData<String?> = _envError

    fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            environment.refresh(settings.current.city, force)
                .onSuccess { _envError.value = null }
                .onFailure { _envError.value = it.message ?: "Network error" }
        }
        viewModelScope.launch {
            if (settings.current.effectiveTransport == Transport.DEMO) {
                _deviceStatus.value = DeviceStatus.DEMO
            } else {
                _deviceStatus.value = DeviceStatus.CHECKING
                _deviceStatus.value = if (device.testConnection().isSuccess) DeviceStatus.ONLINE else DeviceStatus.OFFLINE
            }
        }
    }
}
