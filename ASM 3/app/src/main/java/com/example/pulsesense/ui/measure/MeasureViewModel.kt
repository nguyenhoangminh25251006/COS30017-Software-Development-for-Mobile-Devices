package com.example.pulsesense.ui.measure

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulsesense.data.local.SessionEntity
import com.example.pulsesense.data.repository.DeviceRepository
import com.example.pulsesense.data.repository.EnvironmentRepository
import com.example.pulsesense.data.repository.SessionRepository
import com.example.pulsesense.data.repository.SettingsRepository
import com.example.pulsesense.data.sensor.SensorFrame
import com.example.pulsesense.data.sensor.SensorSource
import com.example.pulsesense.data.sensor.SensorUpdate
import com.example.pulsesense.data.sensor.Transport
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.domain.LinkMeter
import com.example.pulsesense.domain.LinkStats
import com.example.pulsesense.domain.SessionSource
import com.example.pulsesense.domain.SessionStats
import com.example.pulsesense.ui.common.Event
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Điều phối một phiên đo 30 giây.
 *
 *  - Thu [SensorSource.stream] trong viewModelScope → phiên đo sống sót khi xoay
 *    màn hình, và tự huỷ kết nối khi người dùng rời màn hình (onCleared).
 *  - Tiến độ chỉ tăng khi có ngón tay trên cảm biến (nhấc tay = tạm dừng), đúng
 *    với thông điệp "Keep your finger on the sensor".
 *  - Phát LiveData riêng cho mẫu sóng ([waveSamples]) để WaveformView vẽ
 *    liên tục mà không phải rebind toàn bộ UI state.
 */
class MeasureViewModel(
    private val deviceRepository: DeviceRepository,
    private val sessionRepository: SessionRepository,
    private val environmentRepository: EnvironmentRepository,
    private val settingsRepository: SettingsRepository,
    private val sourceFactory: () -> SensorSource = deviceRepository::createSource,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    enum class Phase { CONNECTING, MEASURING, OFFLINE, COMPLETED }

    data class UiState(
        val phase: Phase = Phase.CONNECTING,
        val bpm: Int = 0,
        val spo2: Int = 0,
        val finger: Boolean = false,
        val progress: Float = 0f,
        val transport: Transport = Transport.HTTP_POLLING,
        val error: String? = null,
        val address: String = "",
        val result: Result? = null,
        val saving: Boolean = false,
    )

    data class Result(
        val stats: SessionStats,
        val spo2: Int?,
        val samples: List<Int>,
        val durationSec: Int,
        val link: LinkStats? = null,
    )

    private val _state = MutableLiveData(UiState())
    val state: LiveData<UiState> = _state

    private val _waveSamples = MutableLiveData<List<Int>>()
    val waveSamples: LiveData<List<Int>> = _waveSamples

    private val _waveHistory = ArrayDeque<Int>(WAVE_HISTORY_CAP)
    val waveHistory: List<Int> get() = _waveHistory.toList()

    private val _saved = MutableLiveData<Event<Long>>()
    val saved: LiveData<Event<Long>> = _saved

    private var job: Job? = null
    private val bpmSamples = mutableListOf<Int>()
    private val spo2Samples = mutableListOf<Int>()
    private var fingerTimeMs = 0L
    private var lastFrameAt = 0L
    private var lastSampleAt = 0L
    private var consecutiveErrors = 0
    private var transport = Transport.HTTP_POLLING
    private val linkMeter = LinkMeter(clock)

    init {
        start()
    }

    fun start() {
        job?.cancel()
        bpmSamples.clear(); spo2Samples.clear()
        _waveHistory.clear()
        _waveSamples.value = emptyList()
        fingerTimeMs = 0; lastFrameAt = 0; lastSampleAt = 0; consecutiveErrors = 0
        val source = sourceFactory()
        transport = source.transport
        linkMeter.reset()
        _state.value = UiState(Phase.CONNECTING, transport = transport, address = settingsRepository.current.deviceAddress)

        // Lấy thời tiết song song để kịp đính kèm vào phiên đo khi lưu.
        viewModelScope.launch { environmentRepository.refresh(settingsRepository.current.city) }

        job = viewModelScope.launch {
            source.stream().collect { update ->
                when (update) {
                    is SensorUpdate.Frame -> onFrame(update.frame)
                    is SensorUpdate.Error -> onError(update.message)
                }
            }
        }
    }

    fun retry() = start()

    /** Chuyển sang cảm biến giả lập khi không có phần cứng (nút trên màn hình offline). */
    fun useDemoSensor() {
        settingsRepository.update { it.copy(demoMode = true) }
        start()
    }

    private fun onFrame(frame: SensorFrame) {
        consecutiveErrors = 0
        linkMeter.onMessage(frame.payloadBytes, frame.seq, frame.wave.size)
        val now = clock()
        if (frame.finger && lastFrameAt != 0L) {
            // giới hạn 1 s để một gói trễ không làm nhảy cóc tiến độ
            fingerTimeMs += (now - lastFrameAt).coerceAtMost(1_000)
        }
        lastFrameAt = now

        val validBpm = frame.finger && frame.bpm in 30..220
        if (validBpm && now - lastSampleAt >= SAMPLE_INTERVAL_MS) {
            bpmSamples += frame.bpm
            if (frame.spo2 in 70..100) spo2Samples += frame.spo2
            lastSampleAt = now
        }
        if (frame.wave.isNotEmpty()) {
            for (sample in frame.wave) {
                if (_waveHistory.size == WAVE_HISTORY_CAP) _waveHistory.removeFirst()
                _waveHistory.addLast(sample)
            }
            _waveSamples.value = frame.wave
        }

        val progress = (fingerTimeMs.toFloat() / DURATION_MS).coerceIn(0f, 1f)
        _state.value = _state.value!!.copy(
            phase = Phase.MEASURING, bpm = if (frame.finger) frame.bpm else 0, spo2 = frame.spo2,
            finger = frame.finger, progress = progress, error = null,
        )
        if (progress >= 1f && bpmSamples.isNotEmpty()) complete()
    }

    private fun onError(message: String) {
        consecutiveErrors++
        linkMeter.onError()
        // WebSocket lỗi là kết nối đã đóng; HTTP cho phép vài lần trượt (Wi-Fi chập chờn)
        if (transport == Transport.WEBSOCKET || consecutiveErrors >= MAX_ERRORS) {
            job?.cancel()
            _state.value = _state.value!!.copy(phase = Phase.OFFLINE, error = message)
        }
    }

    private fun complete() {
        job?.cancel()
        val spo2 = if (spo2Samples.isEmpty()) null else spo2Samples.average().toInt()
        val link = linkMeter.snapshot()
        // Tag "PulseLink": lọc bằng `adb logcat -s PulseLink` khi chạy thí nghiệm
        Log.i("PulseLink", link.toLogLine(transport.name))
        val result = Result(SessionStats.of(bpmSamples), spo2, bpmSamples.toList(), (DURATION_MS / 1000).toInt(), link)
        _state.value = _state.value!!.copy(phase = Phase.COMPLETED, progress = 1f, result = result)
    }

    fun save(tag: ActivityTag, note: String) {
        val result = _state.value?.result ?: return
        _state.value = _state.value!!.copy(saving = true)
        val env = environmentRepository.latest.value
        val session = SessionEntity(
            startedAt = clock() - result.durationSec * 1000L,
            durationSec = result.durationSec,
            avgBpm = result.stats.avg,
            minBpm = result.stats.min,
            maxBpm = result.stats.max,
            spo2 = result.spo2,
            activity = tag,
            source = if (transport == Transport.DEMO) SessionSource.DEMO else SessionSource.SENSOR,
            note = note.trim(),
            samples = result.samples,
            temperatureC = env?.temperatureC,
            humidity = env?.humidity,
            aqi = env?.aqi,
            pm25 = env?.pm25,
            locationName = env?.locationName,
        )
        viewModelScope.launch {
            val id = sessionRepository.save(session)
            _saved.value = Event(id)
        }
    }

    override fun onCleared() {
        job?.cancel()
        super.onCleared()
    }

    companion object {
        const val DURATION_MS = 30_000L
        const val SAMPLE_INTERVAL_MS = 1_000L
        const val MAX_ERRORS = 3
        const val WAVE_HISTORY_CAP = 125
    }
}
