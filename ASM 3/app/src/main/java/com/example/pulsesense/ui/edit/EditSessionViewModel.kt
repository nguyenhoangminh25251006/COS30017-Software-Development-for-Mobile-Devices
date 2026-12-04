package com.example.pulsesense.ui.edit

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulsesense.data.local.SessionEntity
import com.example.pulsesense.data.repository.EnvironmentRepository
import com.example.pulsesense.data.repository.SessionRepository
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.domain.SessionSource
import com.example.pulsesense.domain.SessionValidator
import com.example.pulsesense.ui.common.Event
import kotlinx.coroutines.launch

/**
 * Form dùng chung cho **Create (manual)** và **Update**.
 * `sessionId == -1` → tạo mới; ngược lại nạp bản ghi cũ để sửa.
 *
 * Trạng thái form nằm trong ViewModel nên không mất khi xoay màn hình;
 * Fragment chỉ đẩy text vào và hiển thị lỗi trả về.
 */
class EditSessionViewModel(
    private val sessionId: Long,
    private val repository: SessionRepository,
    private val environment: EnvironmentRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    data class Form(
        val bpm: String = "",
        val spo2: String = "",
        val note: String = "",
        val tag: ActivityTag = ActivityTag.RESTING,
        val timestamp: Long = 0,
    )

    val isEdit = sessionId != NEW

    private val _form = MutableLiveData<Form>()
    val form: LiveData<Form> = _form

    private val _errors = MutableLiveData(SessionValidator.Result())
    val errors: LiveData<SessionValidator.Result> = _errors

    private val _canSave = MutableLiveData(false)
    val canSave: LiveData<Boolean> = _canSave

    private val _done = MutableLiveData<Event<Long>>()
    val done: LiveData<Event<Long>> = _done

    private var original: SessionEntity? = null
    private var touched = false

    init {
        if (isEdit) {
            viewModelScope.launch {
                repository.get(sessionId)?.let { s ->
                    original = s
                    _form.value = Form(s.avgBpm.toString(), s.spo2?.toString().orEmpty(), s.note, s.activity, s.startedAt)
                    validate()
                }
            }
        } else {
            _form.value = Form(timestamp = clock())
        }
    }

    fun update(transform: (Form) -> Form) {
        val current = _form.value ?: return
        _form.value = transform(current)
        touched = true
        validate()
    }

    private fun validate(): SessionValidator.Result {
        val f = _form.value ?: return SessionValidator.Result()
        val result = SessionValidator.validate(f.bpm, f.spo2, f.note, f.timestamp, clock())
        // Chỉ hiện lỗi sau khi người dùng đã chạm vào form (tránh màn hình đỏ ngay khi mở)
        _errors.value = if (touched || isEdit) result else SessionValidator.Result()
        _canSave.value = result.isValid
        return result
    }

    fun save() {
        touched = true
        val f = _form.value ?: return
        if (!validate().isValid) return
        val bpm = f.bpm.trim().toInt()
        val spo2 = f.spo2.trim().toIntOrNull()
        viewModelScope.launch {
            val old = original
            val id = if (old != null) {
                // Phiên từ cảm biến: giữ min/max/mẫu gốc, chỉ cập nhật trường người dùng sửa.
                val manual = old.source == SessionSource.MANUAL
                repository.update(
                    old.copy(
                        avgBpm = bpm,
                        minBpm = if (manual) bpm else minOf(old.minBpm, bpm),
                        maxBpm = if (manual) bpm else maxOf(old.maxBpm, bpm),
                        spo2 = spo2, note = f.note.trim(), activity = f.tag, startedAt = f.timestamp,
                    )
                )
                old.id
            } else {
                val env = environment.latest.value
                repository.save(
                    SessionEntity(
                        startedAt = f.timestamp, durationSec = 0, avgBpm = bpm, minBpm = bpm, maxBpm = bpm,
                        spo2 = spo2, activity = f.tag, source = SessionSource.MANUAL, note = f.note.trim(),
                        temperatureC = env?.temperatureC, humidity = env?.humidity, aqi = env?.aqi,
                        pm25 = env?.pm25, locationName = env?.locationName,
                    )
                )
            }
            _done.value = Event(id)
        }
    }

    companion object {
        const val NEW = -1L
    }
}
