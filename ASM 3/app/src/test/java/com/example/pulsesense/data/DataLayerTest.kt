package com.example.pulsesense.data

import org.junit.Assert.assertFalse
import com.example.pulsesense.data.repository.AppSettings
import com.example.pulsesense.data.local.Converters
import com.example.pulsesense.data.remote.City
import com.example.pulsesense.data.repository.DeviceRepository
import com.example.pulsesense.data.repository.EnvironmentRepository
import com.example.pulsesense.data.repository.SettingsRepository
import com.example.pulsesense.data.sensor.DemoSensorSource
import com.example.pulsesense.data.sensor.HttpPollingSensorSource
import com.example.pulsesense.data.sensor.SensorFrameParser
import com.example.pulsesense.data.sensor.SensorUpdate
import com.example.pulsesense.data.sensor.Transport
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.fakes.FakeAirApi
import com.example.pulsesense.fakes.FakeForecastApi
import com.example.pulsesense.fakes.InMemoryPrefs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SensorFrameParserTest {
    private val sample = """{"bpm":78,"instantBpm":80,"spo2":97,"finger":true,"ir":120000,"seq":512,"hz":25,"wave":[10,-4,33]}"""

    @Test fun `parses firmware payload`() {
        val f = SensorFrameParser.parse(sample, now = 42)!!
        assertEquals(78, f.bpm)
        assertEquals(97, f.spo2)
        assertTrue(f.finger)
        assertEquals(512L, f.seq)
        assertEquals(listOf(10, -4, 33), f.wave)
        assertEquals(42L, f.receivedAt)
    }

    @Test fun `missing fields default safely`() {
        val f = SensorFrameParser.parse("{}")!!
        assertEquals(0, f.bpm)
        assertEquals(false, f.finger)
        assertTrue(f.wave.isEmpty())
    }

    @Test fun `malformed json returns null instead of crashing`() {
        assertNull(SensorFrameParser.parse("<html>Not found</html>"))
        assertNull(SensorFrameParser.parse("{\"bpm\":"))
    }

    @Test fun `parses device info`() {
        val info = SensorFrameParser.parseInfo("""{"device":"PulseSense-ESP32","fw":"1.0.0","rssi":-58,"ip":"192.168.1.50"}""")
        assertEquals("1.0.0", info!!.fw)
        assertEquals(-58, info.rssi)
    }
}

class ConvertersTest {
    private val c = Converters()

    @Test fun `samples round trip`() {
        val s = listOf(70, 71, 72)
        assertEquals(s, c.stringToSamples(c.samplesToString(s)))
        assertEquals(emptyList<Int>(), c.stringToSamples(""))
        assertEquals(listOf(1, 3), c.stringToSamples("1, x ,3"))
    }

    @Test fun `enum round trip`() {
        ActivityTag.entries.forEach { assertEquals(it, c.stringToActivity(c.activityToString(it))) }
    }
}

class DeviceRepositoryTest {
    @Test fun `normalises user typed addresses`() {
        assertEquals("192.168.1.50", DeviceRepository.normaliseHost(" http://192.168.1.50/ "))
        assertEquals("pulsesense.local", DeviceRepository.normaliseHost("ws://pulsesense.local"))
    }

    @Test fun `creates source matching settings`() {
        val settings = SettingsRepository(InMemoryPrefs())
        val repo = DeviceRepository(OkHttpClient(), settings)
        assertEquals(Transport.HTTP_POLLING, repo.createSource().transport)
        settings.update { it.copy(transport = Transport.WEBSOCKET) }
        assertEquals(Transport.WEBSOCKET, repo.createSource().transport)
        settings.update { it.copy(demoMode = true) }
        assertEquals(Transport.DEMO, repo.createSource().transport) // demo overrides network choice
    }

    @Test fun `test connection reads api info`() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"device":"PulseSense-ESP32","fw":"1.0.0","rssi":-60}"""))
            server.start()
            val repo = DeviceRepository(OkHttpClient(), SettingsRepository(InMemoryPrefs()))
            val result = repo.testConnection("${server.hostName}:${server.port}")
            assertEquals("1.0.0", result.getOrThrow().fw)
            assertEquals("/api/info", server.takeRequest().path)
        }
    }
}

class SettingsRepositoryTest {
    @Test fun `persists and restores settings`() {
        val prefs = InMemoryPrefs()
        SettingsRepository(prefs).update {
            it.copy(deviceAddress = "10.0.0.7", age = 35, transport = Transport.WEBSOCKET, city = City("Cầu Giấy, Hà Nội", 21.03, 105.79, fromDevice = true))
        }
        val restored = SettingsRepository(prefs).current
        assertEquals("10.0.0.7", restored.deviceAddress)
        assertEquals(35, restored.age)
        assertEquals(Transport.WEBSOCKET, restored.transport)
        assertEquals(City("Cầu Giấy, Hà Nội", 21.03, 105.79, fromDevice = true), restored.city)
    }

    @Test fun `corrupt stored coordinates fall back to default city`() {
        val prefs = InMemoryPrefs()
        SettingsRepository(prefs).update { it.copy(city = City("Nowhere", 999.0, 0.0)) }
        assertEquals(AppSettings().city, SettingsRepository(prefs).current.city)
    }

    @Test fun `default city follows the device time zone`() {
        assertEquals("Hà Nội", City.defaultFor("Asia/Ho_Chi_Minh").name)
        assertEquals("Hawthorn, VIC", City.defaultFor("Australia/Melbourne").name)
        assertEquals("Sydney", City.defaultFor("Australia/Sydney").name)
        assertEquals(City.PRESETS.first(), City.defaultFor("Europe/London"))
    }
}

class HttpPollingSensorSourceTest {
    @Test fun `polls with since cursor and reports errors`() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"bpm":70,"finger":true,"seq":25,"wave":[1,2]}"""))
            server.enqueue(MockResponse().setBody("""{"bpm":72,"finger":true,"seq":30,"wave":[3]}"""))
            server.enqueue(MockResponse().setResponseCode(500))
            server.start()
            val source = HttpPollingSensorSource(OkHttpClient(), "http://${server.hostName}:${server.port}", intervalMs = 1)
            val updates = source.stream().take(3).toList()

            assertEquals(70, (updates[0] as SensorUpdate.Frame).frame.bpm)
            assertEquals(72, (updates[1] as SensorUpdate.Frame).frame.bpm)
            assertTrue(updates[2] is SensorUpdate.Error)
            assertEquals("/api/live?since=0", server.takeRequest().path)
            assertEquals("/api/live?since=25", server.takeRequest().path) // only new samples requested
        }
    }
}

class DemoSensorSourceTest {
    @Test fun `emits 5 samples per 200ms batch in a plausible range`() = runTest {
        val frames = DemoSensorSource(random = Random(1)).stream().take(5).toList()
        frames.forEach {
            val f = (it as SensorUpdate.Frame).frame
            assertEquals(5, f.wave.size)
            assertTrue(f.bpm in 65..90)
            assertTrue(f.finger)
        }
        assertEquals(25L, (frames.last() as SensorUpdate.Frame).frame.seq)
    }

    @Test fun `ppg shape peaks at systole`() {
        val peak = (0 until 100).maxByOrNull { DemoSensorSource.ppg(it / 100.0) }!!
        assertTrue(peak in 18..26)
    }
}

class EnvironmentRepositoryTest {
    private val city = City.PRESETS.first()

    @Test fun `merges weather and air into one snapshot`() = runTest {
        val repo = EnvironmentRepository(FakeForecastApi(), FakeAirApi(), clock = { 1000L })
        val snap = repo.refresh(city).getOrThrow()
        assertEquals(24.0, snap.temperatureC, 0.0)
        assertEquals(42, snap.aqi)
        assertEquals(3, snap.hourly.size)
        assertTrue(snap.hourly[0].isNow)
        assertFalse(snap.hourly[1].isNow)
        assertEquals("19", snap.hourly[1].hourLabel)
        assertEquals(30, snap.hourly[1].aqi)
        assertNotNull(repo.latest.first())
    }

    @Test fun `cache avoids repeat network calls for 10 minutes`() = runTest {
        var now = 0L
        val weather = FakeForecastApi()
        val air = FakeAirApi()
        val repo = EnvironmentRepository(weather, air, clock = { now })
        repo.refresh(city)
        now += 5 * 60_000
        repo.refresh(city)
        assertEquals(1, weather.calls)
        now += 6 * 60_000
        repo.refresh(city)
        assertEquals(2, weather.calls)
        repo.refresh(city, force = true)
        assertEquals(3, air.calls)
    }

    @Test fun `changing city bypasses cache`() = runTest {
        val weather = FakeForecastApi()
        val repo = EnvironmentRepository(weather, FakeAirApi(), clock = { 0L })
        repo.refresh(City.PRESETS[0])
        repo.refresh(City.PRESETS[3])
        assertEquals(2, weather.calls)
    }

    @Test fun `failure is returned as Result and keeps previous snapshot`() = runTest {
        val air = FakeAirApi()
        val repo = EnvironmentRepository(FakeForecastApi(), air, clock = { 0L })
        repo.refresh(city)
        air.fail = true
        val r = repo.refresh(city, force = true)
        assertTrue(r.isFailure)
        assertEquals(42, repo.latest.value!!.aqi)
    }
}

class CityTest {
    @Test fun `nearest preset within 60 km names a GPS fix`() {
        assertEquals("Hà Nội", City.nearestPreset(21.0362, 105.7938)!!.name) // Cầu Giấy ≈ 7 km
        assertEquals("TP. Hồ Chí Minh", City.nearestPreset(10.85, 106.77)!!.name) // Thủ Đức
        assertNull(City.nearestPreset(48.85, 2.35)) // Paris: no preset nearby
    }

    @Test fun `haversine distance is about right`() {
        val km = City.distanceKm(21.0285, 105.8542, 10.8231, 106.6297) // Hà Nội → TP.HCM ≈ 1,140 km
        assertTrue(km in 1100.0..1180.0)
    }
}
