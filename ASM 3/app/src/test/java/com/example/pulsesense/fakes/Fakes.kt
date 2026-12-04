package com.example.pulsesense.fakes

import android.content.SharedPreferences
import com.example.pulsesense.data.local.SessionEntity
import com.example.pulsesense.data.remote.AirQualityApi
import com.example.pulsesense.data.remote.AirQualityResponse
import com.example.pulsesense.data.remote.CurrentAir
import com.example.pulsesense.data.remote.CurrentWeather
import com.example.pulsesense.data.remote.ForecastApi
import com.example.pulsesense.data.remote.ForecastResponse
import com.example.pulsesense.data.remote.HourlyAir
import com.example.pulsesense.data.remote.HourlyWeather
import com.example.pulsesense.data.repository.SessionRepository
import com.example.pulsesense.data.sensor.SensorFrame
import com.example.pulsesense.data.sensor.SensorSource
import com.example.pulsesense.data.sensor.SensorUpdate
import com.example.pulsesense.data.sensor.Transport
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.domain.SessionSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow

/** Repository trong bộ nhớ thay cho Room khi unit test ViewModel. */
class FakeSessionRepository(initial: List<SessionEntity> = emptyList()) : SessionRepository {
    val data = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

    override fun observeAll() = data.map { list -> list.sortedByDescending { it.startedAt } }
    override fun observe(id: Long) = data.map { list -> list.firstOrNull { it.id == id } }
    override fun observeSince(from: Long) = data.map { list -> list.filter { it.startedAt >= from } }
    override fun observeRecent(limit: Int) = observeAll().map { it.take(limit) }
    override suspend fun get(id: Long) = data.value.firstOrNull { it.id == id }
    override suspend fun save(session: SessionEntity): Long {
        val id = if (session.id == 0L) nextId++ else session.id
        data.value = data.value.filterNot { it.id == id } + session.copy(id = id)
        return id
    }
    override suspend fun update(session: SessionEntity) {
        data.value = data.value.map { if (it.id == session.id) session else it }
    }
    override suspend fun delete(session: SessionEntity) {
        data.value = data.value.filterNot { it.id == session.id }
    }
    override suspend fun deleteAll() {
        data.value = emptyList()
    }
}

/** Nguồn cảm biến điều khiển bằng tay: test đẩy từng gói vào [send]. */
class FakeSensorSource(override val transport: Transport = Transport.HTTP_POLLING) : SensorSource {
    private val channel = Channel<SensorUpdate>(Channel.UNLIMITED)
    var collected = 0
        private set

    override fun stream(): Flow<SensorUpdate> {
        collected++
        return channel.receiveAsFlow()
    }

    fun frame(bpm: Int, finger: Boolean = true, spo2: Int = 97, seq: Long = 0, wave: List<Int> = listOf(1, 2, 3)) =
        channel.trySend(SensorUpdate.Frame(SensorFrame(bpm, spo2, finger, seq, wave, 0)))

    fun error(msg: String = "timeout") = channel.trySend(SensorUpdate.Error(msg))
}

class FakeForecastApi(var temp: Double = 24.0) : ForecastApi {
    var calls = 0
    override suspend fun forecast(lat: Double, lon: Double, current: String, hourly: String, hours: Int, timezone: String): ForecastResponse {
        calls++
        return ForecastResponse(
            CurrentWeather("2026-12-04T18:00", temp, 62, temp - 1, 0, 12.0, 3.0),
            HourlyWeather(listOf("2026-12-04T18:00", "2026-12-04T19:00", "2026-12-04T20:00"), listOf(temp, 22.0, 20.0), listOf(0, 1, 3)),
        )
    }
}

class FakeAirApi(var aqi: Int = 42, var hourly: List<Int?> = listOf(42, 30, 55)) : AirQualityApi {
    var calls = 0
    var fail = false
    override suspend fun airQuality(lat: Double, lon: Double, current: String, hourly: String, hours: Int, timezone: String): AirQualityResponse {
        calls++
        if (fail) throw java.io.IOException("offline")
        return AirQualityResponse(
            CurrentAir("2026-12-04T18:00", aqi, 8.1, 14.2, 61.0, 12.0),
            HourlyAir(listOf("2026-12-04T18:00", "2026-12-04T19:00", "2026-12-04T20:00"), this.hourly),
        )
    }
}

fun session(
    id: Long = 0,
    at: Long = 1_700_000_000_000,
    avg: Int = 75,
    tag: ActivityTag = ActivityTag.RESTING,
    source: SessionSource = SessionSource.SENSOR,
    note: String = "",
) = SessionEntity(
    id = id, startedAt = at, durationSec = 30, avgBpm = avg, minBpm = avg - 3, maxBpm = avg + 3,
    spo2 = 97, activity = tag, source = source, note = note, samples = listOf(avg - 1, avg, avg + 1),
)

/** SharedPreferences tối giản trong bộ nhớ (JVM test không có Android framework). */
class InMemoryPrefs : SharedPreferences {
    private val map = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = map
    override fun getString(key: String, def: String?) = map[key] as? String ?: def
    override fun getStringSet(key: String, def: MutableSet<String>?) = def
    override fun getInt(key: String, def: Int) = map[key] as? Int ?: def
    override fun getLong(key: String, def: Long) = map[key] as? Long ?: def
    override fun getFloat(key: String, def: Float) = map[key] as? Float ?: def
    override fun getBoolean(key: String, def: Boolean) = map[key] as? Boolean ?: def
    override fun contains(key: String) = map.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        override fun putString(k: String, v: String?) = apply { pending[k] = v }
        override fun putStringSet(k: String, v: MutableSet<String>?) = apply { pending[k] = v }
        override fun putInt(k: String, v: Int) = apply { pending[k] = v }
        override fun putLong(k: String, v: Long) = apply { pending[k] = v }
        override fun putFloat(k: String, v: Float) = apply { pending[k] = v }
        override fun putBoolean(k: String, v: Boolean) = apply { pending[k] = v }
        override fun remove(k: String) = apply { pending[k] = null }
        override fun clear() = apply { map.clear() }
        override fun commit(): Boolean { apply(); return true }
        override fun apply() { map.putAll(pending) }
    }
}
