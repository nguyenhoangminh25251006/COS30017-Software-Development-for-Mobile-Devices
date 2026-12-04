package com.example.pulsesense.ui.air

import com.example.pulsesense.R
import com.example.pulsesense.domain.UiText
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.pulsesense.data.remote.EnvironmentSnapshot
import com.example.pulsesense.data.repository.EnvironmentRepository
import com.example.pulsesense.data.repository.SessionRepository
import com.example.pulsesense.data.repository.SettingsRepository
import com.example.pulsesense.domain.HealthAdvisor
import com.example.pulsesense.domain.HeartZone
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class AirViewModel(
    private val environment: EnvironmentRepository,
    private val sessions: SessionRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    data class Ui(val env: EnvironmentSnapshot, val tip: UiText)

    val ui: LiveData<Ui?> = combine(environment.latest, sessions.observeRecent(1)) { env, recent ->
        env?.let {
            val latest = recent.firstOrNull()
            val zone = latest?.let { s -> HeartZone.classify(s.avgBpm, settings.current.age) }
            Ui(it, tipFor(it, latest?.avgBpm, zone))
        }
    }.asLiveData()

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    init {
        refresh(false)
    }

    fun refresh(force: Boolean = true) {
        viewModelScope.launch {
            _loading.value = true
            environment.refresh(settings.current.city, force)
                .onSuccess { _error.value = null }
                .onFailure { _error.value = it.message ?: "Network error" }
            _loading.value = false
        }
    }

    companion object {
        /**
         * Gợi ý thông minh hơn Home: nhìn trước dự báo AQI 12 giờ để chọn giờ
         * vận động ngoài trời tốt nhất.
         */
        fun tipFor(env: EnvironmentSnapshot, bpm: Int?, zone: HeartZone?): UiText {
            val base = HealthAdvisor.advise(HealthAdvisor.Input(bpm, zone, env.aqi, env.temperatureC, env.uvIndex))
            val best = env.hourly.filter { it.aqi != null }.minByOrNull { it.aqi!! } ?: return base
            val now = env.aqi ?: return base
            return if (best.aqi!! + 10 < now && !best.isNow) {
                UiText(R.string.tip_cleanest_hour, base, best.hourLabel, best.aqi)
            } else base
        }
    }
}
