package com.example.pulsesense.ui.history

import androidx.annotation.StringRes
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.pulsesense.R
import com.example.pulsesense.data.local.SessionEntity
import com.example.pulsesense.data.repository.SessionRepository
import com.example.pulsesense.data.repository.SettingsRepository
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.domain.HeartZone
import com.example.pulsesense.domain.SessionSource
import com.example.pulsesense.ui.common.Event
import com.example.pulsesense.ui.common.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Phần tử của RecyclerView History: tiêu đề ngày hoặc một phiên đo. */
sealed interface HistoryItem {
    val key: String

    /** [daysAgo] 0 = hôm nay, 1 = hôm qua; Adapter định dạng theo ngôn ngữ đang dùng. */
    data class Header(val dayStart: Long, val daysAgo: Long) : HistoryItem {
        override val key = "h_$dayStart"
    }

    data class Row(val session: SessionEntity, val zone: HeartZone) : HistoryItem {
        override val key = "s_${session.id}"
    }
}

enum class HistoryFilter(@StringRes val labelRes: Int) {
    ALL(R.string.filter_all),
    RESTING(R.string.tag_resting),
    EXERCISE(R.string.tag_exercise),
    MANUAL(R.string.filter_manual),
    THIS_WEEK(R.string.filter_this_week),
}

/** Hàm thuần: lọc + nhóm theo ngày. Tách khỏi ViewModel để unit test dễ. */
object HistoryGrouping {
    fun build(
        sessions: List<SessionEntity>,
        filter: HistoryFilter,
        query: String,
        age: Int,
        now: Long = System.currentTimeMillis(),
        /** Nhãn tag theo ngôn ngữ hiện tại, để tìm "tập luyện" cũng ra phiên Exercise. */
        tagLabel: (ActivityTag) -> String = { it.name.replace('_', ' ') },
    ): List<HistoryItem> {
        val q = query.trim().lowercase()
        val weekStart = Formatters.startOfDay(now) - 6 * Formatters.DAY_MS
        val filtered = sessions.filter { s ->
            val passFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.RESTING -> s.activity == ActivityTag.RESTING
                HistoryFilter.EXERCISE -> s.activity == ActivityTag.EXERCISE || s.activity == ActivityTag.WALKING
                HistoryFilter.MANUAL -> s.source == SessionSource.MANUAL
                HistoryFilter.THIS_WEEK -> s.startedAt >= weekStart
            }
            val passQuery = q.isEmpty() || s.note.lowercase().contains(q) || tagLabel(s.activity).lowercase().contains(q) ||
                s.activity.name.replace('_', ' ').lowercase().contains(q) ||
                s.avgBpm.toString() == q
            passFilter && passQuery
        }
        val out = ArrayList<HistoryItem>(filtered.size + 8)
        var lastDay: Long? = null
        for (s in filtered.sortedByDescending { it.startedAt }) {
            val day = Formatters.startOfDay(s.startedAt)
            if (day != lastDay) {
                out += HistoryItem.Header(day, Formatters.daysAgo(s.startedAt, now))
                lastDay = day
            }
            out += HistoryItem.Row(s, HeartZone.classify(s.avgBpm, age))
        }
        return out
    }
}

/**
 * **Read + Delete** của CRUD.
 * Kết hợp (combine) 3 luồng: dữ liệu Room, bộ lọc chip, ô tìm kiếm (debounce 250 ms
 * để không lọc lại sau mỗi phím). Việc lọc/nhóm chạy trên Dispatchers.Default,
 * main thread chỉ nhận danh sách đã sẵn sàng → cuộn mượt kể cả khi có nhiều phiên.
 */
class HistoryViewModel(
    private val repository: SessionRepository,
    private val settings: SettingsRepository,
    private val tagLabel: (ActivityTag) -> String = { it.name },
) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter.ALL)
    private val query = MutableStateFlow("")

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    val items: LiveData<List<HistoryItem>> = combine(
        repository.observeAll(), filter, query.debounce(250), settings.settings,
    ) { sessions, f, q, s -> HistoryGrouping.build(sessions, f, q, s.age, tagLabel = tagLabel) }
        .flowOn(Dispatchers.Default)
        .asLiveData()

    /** (số phiên, BPM trung bình) cho dòng tóm tắt dưới tiêu đề. */
    val summary: LiveData<Pair<Int, Int>> = repository.observeAll().map { all ->
        all.size to (if (all.isEmpty()) 0 else all.sumOf { it.avgBpm } / all.size)
    }.asLiveData()

    private val _undo = MutableLiveData<Event<SessionEntity>>()
    val undo: LiveData<Event<SessionEntity>> = _undo

    val currentFilter: HistoryFilter get() = filter.value

    fun setFilter(f: HistoryFilter) { filter.value = f }
    fun setQuery(q: String) { query.value = q }

    fun delete(session: SessionEntity) = viewModelScope.launch {
        repository.delete(session)
        _undo.value = Event(session)
    }

    /** Chèn lại đúng bản ghi (cùng id) → hàng xuất hiện lại đúng vị trí. */
    fun restore(session: SessionEntity) = viewModelScope.launch { repository.save(session) }
}
