package com.example.pulsesense.ui

import com.example.pulsesense.domain.UiText
import com.example.pulsesense.R
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.pulsesense.data.remote.City
import com.example.pulsesense.data.repository.DeviceRepository
import com.example.pulsesense.data.repository.EnvironmentRepository
import com.example.pulsesense.data.repository.SettingsRepository
import com.example.pulsesense.data.sensor.Transport
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.domain.HeartZone
import com.example.pulsesense.domain.SessionSource
import com.example.pulsesense.fakes.FakeAirApi
import com.example.pulsesense.fakes.FakeForecastApi
import com.example.pulsesense.fakes.FakeSensorSource
import com.example.pulsesense.fakes.FakeSessionRepository
import com.example.pulsesense.fakes.InMemoryPrefs
import com.example.pulsesense.fakes.session
import com.example.pulsesense.ui.air.AirViewModel
import com.example.pulsesense.ui.common.Formatters
import com.example.pulsesense.ui.edit.EditSessionViewModel
import com.example.pulsesense.ui.history.HistoryFilter
import com.example.pulsesense.ui.history.HistoryGrouping
import com.example.pulsesense.ui.history.HistoryItem
import com.example.pulsesense.ui.measure.MeasureViewModel
import com.example.pulsesense.ui.measure.MeasureViewModel.Phase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
abstract class MainDispatcherTest {
    @get:Rule val instant = InstantTaskExecutorRule()

    @Before fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun resetMain() = Dispatchers.resetMain()
}

class MeasureViewModelTest : MainDispatcherTest() {
    private var now = 1_000_000L
    private lateinit var repo: FakeSessionRepository
    private lateinit var settings: SettingsRepository
    private lateinit var env: EnvironmentRepository

    private fun vm(source: FakeSensorSource): MeasureViewModel {
        repo = FakeSessionRepository()
        settings = SettingsRepository(InMemoryPrefs())
        env = EnvironmentRepository(FakeForecastApi(), FakeAirApi(), clock = { now })
        return MeasureViewModel(DeviceRepository(OkHttpClient(), settings), repo, env, settings, { source }, { now })
    }

    /** Gửi gói mỗi 250 ms trong [seconds] giây (≈ 4 Hz như HTTP polling). */
    private fun FakeSensorSource.feed(seconds: Int, bpm: Int = 75, finger: Boolean = true) {
        repeat(seconds * 4) {
            now += 250
            frame(bpm, finger)
        }
    }

    @Test fun `starts connecting then measures on first frame`() {
        val source = FakeSensorSource()
        val vm = vm(source)
        assertEquals(Phase.CONNECTING, vm.state.value!!.phase)
        source.frame(76)
        assertEquals(Phase.MEASURING, vm.state.value!!.phase)
        assertEquals(76, vm.state.value!!.bpm)
        assertEquals(listOf(1, 2, 3), vm.waveSamples.value)
    }

    @Test fun `progress pauses while finger is lifted`() {
        val source = FakeSensorSource()
        val vm = vm(source)
        source.feed(6)
        val before = vm.state.value!!.progress
        source.feed(10, bpm = 0, finger = false)
        assertEquals(before, vm.state.value!!.progress, 0.02f)
        assertFalse(vm.state.value!!.finger)
        assertEquals(0, vm.state.value!!.bpm)
    }

    @Test fun `completes after 30 s of contact and saves with environment snapshot`() {
        val source = FakeSensorSource()
        val vm = vm(source)
        source.feed(31, bpm = 80)
        val s = vm.state.value!!
        assertEquals(Phase.COMPLETED, s.phase)
        assertEquals(80, s.result!!.stats.avg)
        assertTrue(s.result!!.samples.size in 28..31) // ~1 sample per second

        vm.save(ActivityTag.AFTER_COFFEE, "  espresso  ")
        val saved = repo.data.value.single()
        assertEquals(ActivityTag.AFTER_COFFEE, saved.activity)
        assertEquals("espresso", saved.note)
        assertEquals(SessionSource.SENSOR, saved.source)
        assertEquals(42, saved.aqi) // snapshot from Open-Meteo fake
        assertEquals(saved.id, vm.saved.value!!.consume())
        assertTrue(vm.state.value!!.saving)
    }

    @Test fun `http tolerates two errors then goes offline on the third`() {
        val source = FakeSensorSource(Transport.HTTP_POLLING)
        val vm = vm(source)
        source.error(); source.error()
        assertEquals(Phase.CONNECTING, vm.state.value!!.phase)
        source.frame(70) // recovers, error counter resets
        source.error(); source.error()
        assertEquals(Phase.MEASURING, vm.state.value!!.phase)
        source.error("timeout")
        assertEquals(Phase.OFFLINE, vm.state.value!!.phase)
        assertEquals("timeout", vm.state.value!!.error)
    }

    @Test fun `websocket failure is immediately offline`() {
        val source = FakeSensorSource(Transport.WEBSOCKET)
        val vm = vm(source)
        source.error("closed")
        assertEquals(Phase.OFFLINE, vm.state.value!!.phase)
    }

    @Test fun `use demo sensor enables demo mode and restarts`() {
        val source = FakeSensorSource()
        val vm = vm(source)
        source.error(); source.error(); source.error()
        vm.useDemoSensor()
        assertTrue(settings.current.demoMode)
        assertEquals(2, source.collected)
        assertEquals(Phase.CONNECTING, vm.state.value!!.phase)
    }

    @Test fun `out of range bpm is not recorded`() {
        val source = FakeSensorSource()
        val vm = vm(source)
        source.feed(31, bpm = 250)
        // progress reaches 100% but no valid samples → not completed, keeps measuring
        assertEquals(Phase.MEASURING, vm.state.value!!.phase)
    }

    @Test fun `wave history retains bounded samples across rotation and clears on retry`() {
        val source = FakeSensorSource()
        val vm = vm(source)
        source.feed(12) // 48 frames * 3 samples = 144 samples > WAVE_HISTORY_CAP (125)
        assertEquals(MeasureViewModel.WAVE_HISTORY_CAP, vm.waveHistory.size)
        vm.retry()
        assertTrue(vm.waveHistory.isEmpty())
    }
}

class EditSessionViewModelTest : MainDispatcherTest() {
    private val now = 1_700_000_000_000L
    private val env = EnvironmentRepository(FakeForecastApi(), FakeAirApi())

    @Test fun `new reading is invalid until bpm entered and errors hidden before touch`() {
        val repo = FakeSessionRepository()
        val vm = EditSessionViewModel(EditSessionViewModel.NEW, repo, env) { now }
        assertFalse(vm.canSave.value!!)
        assertNull(vm.errors.value!!.bpmError)
        vm.update { it.copy(bpm = "300") }
        assertEquals(UiText(R.string.err_bpm_range, 30, 220), vm.errors.value!!.bpmError)
        vm.save()
        assertTrue(repo.data.value.isEmpty())
    }

    @Test fun `creates manual reading`() {
        val repo = FakeSessionRepository()
        val vm = EditSessionViewModel(EditSessionViewModel.NEW, repo, env) { now }
        vm.update { it.copy(bpm = "68", spo2 = "98", note = "watch", tag = ActivityTag.WAKING_UP) }
        assertTrue(vm.canSave.value!!)
        vm.save()
        val s = repo.data.value.single()
        assertEquals(SessionSource.MANUAL, s.source)
        assertEquals(68, s.minBpm)
        assertEquals(98, s.spo2)
        assertEquals(ActivityTag.WAKING_UP, s.activity)
        assertNotNull(vm.done.value!!.consume())
    }

    @Test fun `editing a sensor session keeps samples and widens min max`() = runBlocking {
        val repo = FakeSessionRepository(listOf(session(id = 5, avg = 75, note = "old")))
        val vm = EditSessionViewModel(5, repo, env) { now }
        assertTrue(vm.isEdit)
        assertEquals("75", vm.form.value!!.bpm)
        vm.update { it.copy(bpm = "90", note = "fixed") }
        vm.save()
        val s = repo.get(5)!!
        assertEquals(90, s.avgBpm)
        assertEquals(72, s.minBpm)
        assertEquals(90, s.maxBpm)
        assertEquals("fixed", s.note)
        assertEquals(listOf(74, 75, 76), s.samples)
    }
}

class HistoryGroupingTest {
    private val now = Formatters.startOfDay(System.currentTimeMillis()) + 12 * 3600_000L
    private val day = Formatters.DAY_MS
    private val sessions = listOf(
        session(id = 1, at = now - 1000, avg = 72, tag = ActivityTag.RESTING, note = "calm"),
        session(id = 2, at = now - 2000, avg = 130, tag = ActivityTag.EXERCISE),
        session(id = 3, at = now - day, avg = 68, source = SessionSource.MANUAL),
        session(id = 4, at = now - 10 * day, avg = 90, tag = ActivityTag.STRESSED, note = "deadline"),
    )

    @Test fun `groups by day with headers`() {
        val items = HistoryGrouping.build(sessions, HistoryFilter.ALL, "", 21, now)
        assertEquals(0L, (items[0] as HistoryItem.Header).daysAgo) // "Hôm nay" / "Today"
        assertEquals(1L, (items[1] as HistoryItem.Row).session.id)
        assertEquals(1L, (items[3] as HistoryItem.Header).daysAgo)
        assertEquals(7, items.size) // 3 headers + 4 rows
    }

    @Test fun `filters by chip`() {
        fun ids(f: HistoryFilter) = HistoryGrouping.build(sessions, f, "", 21, now)
            .filterIsInstance<HistoryItem.Row>().map { it.session.id }
        assertEquals(listOf(1L, 3L), ids(HistoryFilter.RESTING)) // manual entry defaults to Resting
        assertEquals(listOf(2L), ids(HistoryFilter.EXERCISE))
        assertEquals(listOf(3L), ids(HistoryFilter.MANUAL))
        assertEquals(listOf(1L, 2L, 3L), ids(HistoryFilter.THIS_WEEK))
    }

    @Test fun `search matches the translated tag label`() {
        val vi = mapOf(ActivityTag.EXERCISE to "Tập luyện", ActivityTag.RESTING to "Nghỉ ngơi")
        val ids = HistoryGrouping.build(sessions, HistoryFilter.ALL, "tập", 21, now, tagLabel = { vi[it] ?: it.name })
            .filterIsInstance<HistoryItem.Row>().map { it.session.id }
        assertEquals(listOf(2L), ids)
    }

    @Test fun `search matches note tag or bpm`() {
        fun ids(q: String) = HistoryGrouping.build(sessions, HistoryFilter.ALL, q, 21, now)
            .filterIsInstance<HistoryItem.Row>().map { it.session.id }
        assertEquals(listOf(4L), ids("DEAD"))
        assertEquals(listOf(2L), ids("exercise"))
        assertEquals(listOf(3L), ids("68"))
        assertTrue(ids("zzz").isEmpty())
    }

    @Test fun `rows carry zone for colouring`() {
        val rows = HistoryGrouping.build(sessions, HistoryFilter.ALL, "", 21, now).filterIsInstance<HistoryItem.Row>()
        assertEquals(HeartZone.NORMAL, rows.first { it.session.id == 1L }.zone)
        assertEquals(HeartZone.LIGHT, rows.first { it.session.id == 2L }.zone)
    }
}

class AirTipTest {
    @Test fun `suggests the cleanest upcoming hour`() = runBlocking {
        val repo = EnvironmentRepository(FakeForecastApi(), FakeAirApi(aqi = 45, hourly = listOf(45, 20, 50)))
        val env = repo.refresh(City.PRESETS.first()).getOrThrow()
        val tip = AirViewModel.tipFor(env, 75, HeartZone.NORMAL)
        assertEquals(R.string.tip_cleanest_hour, tip.res)
        assertEquals(listOf("19", 20), tip.args.drop(1))
    }

    @Test fun `no extra hint when now is already cleanest`() = runBlocking {
        val repo = EnvironmentRepository(FakeForecastApi(), FakeAirApi(aqi = 15, hourly = listOf(15, 20, 25)))
        val env = repo.refresh(City.PRESETS.first()).getOrThrow()
        assertFalse(AirViewModel.tipFor(env, 75, HeartZone.NORMAL).res == R.string.tip_cleanest_hour)
    }
}
