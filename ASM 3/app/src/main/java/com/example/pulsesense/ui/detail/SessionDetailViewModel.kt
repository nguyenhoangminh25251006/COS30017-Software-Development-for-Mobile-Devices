package com.example.pulsesense.ui.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.pulsesense.data.local.SessionEntity
import com.example.pulsesense.data.repository.SessionRepository
import com.example.pulsesense.data.repository.SettingsRepository
import com.example.pulsesense.domain.HeartZone
import com.example.pulsesense.ui.common.Event
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Quan sát một phiên theo id. Vì là Flow từ Room, sau khi người dùng sửa ở
 * EditSessionFragment và quay lại, màn hình này tự cập nhật mà không cần reload.
 */
class SessionDetailViewModel(
    private val sessionId: Long,
    private val repository: SessionRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    data class Ui(val session: SessionEntity, val zone: HeartZone)

    val session: LiveData<Ui?> = repository.observe(sessionId)
        .map { s -> s?.let { Ui(it, HeartZone.classify(it.avgBpm, settings.current.age)) } }
        .asLiveData()

    private val _deleted = MutableLiveData<Event<Unit>>()
    val deleted: LiveData<Event<Unit>> = _deleted

    fun delete() = viewModelScope.launch {
        repository.get(sessionId)?.let { repository.delete(it) }
        _deleted.value = Event(Unit)
    }
}
