package com.example.pulsesense.domain

import com.example.pulsesense.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeartZoneTest {
    @Test fun `tanaka max heart rate`() {
        assertEquals(193, HeartZone.maxHeartRate(21)) // 208 - 14.7 = 193.3
        assertEquals(173, HeartZone.maxHeartRate(50))
    }

    @Test fun `age is clamped to a sane range`() {
        assertEquals(HeartZone.maxHeartRate(10), HeartZone.maxHeartRate(-5))
        assertEquals(HeartZone.maxHeartRate(100), HeartZone.maxHeartRate(400))
    }

    @Test fun `resting boundaries follow AHA 60-100`() {
        assertEquals(HeartZone.LOW, HeartZone.classify(59, 21))
        assertEquals(HeartZone.NORMAL, HeartZone.classify(60, 21))
        assertEquals(HeartZone.NORMAL, HeartZone.classify(100, 21))
        assertEquals(HeartZone.LIGHT, HeartZone.classify(101, 21))
    }

    @Test fun `exercise zones scale with age`() {
        // max 193 at 21: 70% = 135, 80% = 154, 90% = 174
        assertEquals(HeartZone.MODERATE, HeartZone.classify(140, 21))
        assertEquals(HeartZone.HARD, HeartZone.classify(160, 21))
        assertEquals(HeartZone.PEAK, HeartZone.classify(180, 21))
        // same 140 bpm is HARD for a 60-year-old (max 166)
        assertEquals(HeartZone.HARD, HeartZone.classify(140, 60))
    }
}

class SessionStatsTest {
    @Test fun `computes min avg max`() {
        val s = SessionStats.of(listOf(70, 80, 90))
        assertEquals(SessionStats(70, 80, 90, 3), s)
    }

    @Test fun `ignores non-physiological noise`() {
        val s = SessionStats.of(listOf(0, 12, 75, 77, 255))
        assertEquals(75, s.min)
        assertEquals(77, s.max)
        assertEquals(2, s.count)
    }

    @Test fun `empty input gives EMPTY`() {
        assertEquals(SessionStats.EMPTY, SessionStats.of(emptyList()))
        assertEquals(SessionStats.EMPTY, SessionStats.of(listOf(0, 0)))
    }
}

class SessionValidatorTest {
    private val now = 1_700_000_000_000L

    @Test fun `valid form`() {
        val r = SessionValidator.validate("78", "97", "ok", now - 1000, now)
        assertTrue(r.isValid)
    }

    @Test fun `bpm required numeric and in range`() {
        val range = UiText(R.string.err_bpm_range, 30, 220)
        assertEquals(UiText(R.string.err_bpm_required), SessionValidator.validate("", "", "", now, now).bpmError)
        assertEquals(UiText(R.string.err_numbers_only), SessionValidator.validate("7a", "", "", now, now).bpmError)
        assertEquals(range, SessionValidator.validate("300", "", "", now, now).bpmError)
        assertEquals(range, SessionValidator.validate("29", "", "", now, now).bpmError)
        assertNull(SessionValidator.validate("30", "", "", now, now).bpmError)
        assertNull(SessionValidator.validate(" 220 ", "", "", now, now).bpmError)
    }

    @Test fun `spo2 optional but bounded`() {
        assertNull(SessionValidator.validate("70", "", "", now, now).spo2Error)
        assertFalse(SessionValidator.validate("70", "101", "", now, now).isValid)
        assertFalse(SessionValidator.validate("70", "6x", "", now, now).isValid)
    }

    @Test fun `note length and future timestamps rejected`() {
        assertFalse(SessionValidator.validate("70", "", "x".repeat(201), now, now).isValid)
        assertFalse(SessionValidator.validate("70", "", "", now + 5 * 60_000, now).isValid)
        assertTrue(SessionValidator.validate("70", "", "", now + 30_000, now).isValid) // 1-minute tolerance
    }
}

class AqiLevelTest {
    @Test fun `european aqi bands`() {
        assertEquals(AqiLevel.GOOD, AqiLevel.of(0))
        assertEquals(AqiLevel.GOOD, AqiLevel.of(20))
        assertEquals(AqiLevel.FAIR, AqiLevel.of(21))
        assertEquals(AqiLevel.MODERATE, AqiLevel.of(60))
        assertEquals(AqiLevel.POOR, AqiLevel.of(61))
        assertEquals(AqiLevel.VERY_POOR, AqiLevel.of(100))
        assertEquals(AqiLevel.EXTREMELY_POOR, AqiLevel.of(150))
    }
}

class HealthAdvisorTest {
    private fun advise(bpm: Int? = 75, aqi: Int? = 30, temp: Double? = 22.0, uv: Double? = 2.0, age: Int = 21) =
        HealthAdvisor.advise(HealthAdvisor.Input(bpm, bpm?.let { HeartZone.classify(it, age) }, aqi, temp, uv))

    @Test fun `poor air beats every other rule`() {
        // AQI 85 = "very poor", chèn giữa câu nên viết thường
        assertEquals(
            UiText(R.string.advice_poor_air, UiText(R.string.aqi_very_poor).inSentence(), 85),
            advise(bpm = 170, aqi = 85, temp = 40.0),
        )
        assertEquals(R.string.advice_poor_air, advise(aqi = 70).res)
    }

    @Test fun `heat warning`() = assertEquals(UiText(R.string.advice_heat, 36), advise(temp = 36.0))

    @Test fun `high heart rate suggests rest`() = assertEquals(UiText(R.string.advice_high_hr, 165), advise(bpm = 165))

    @Test fun `low heart rate note`() = assertEquals(R.string.advice_low_hr, advise(bpm = 52).res)

    @Test fun `cold and uv`() {
        assertEquals(UiText(R.string.advice_cold, 2), advise(temp = 2.0))
        assertEquals(R.string.advice_uv, advise(uv = 9.0).res)
    }

    @Test fun `good air encourages a walk`() =
        assertEquals(UiText(R.string.advice_good_air, UiText(R.string.aqi_good).inSentence()), advise(aqi = 15))

    @Test fun `no data falls back to habit tip`() =
        assertEquals(R.string.advice_habit, advise(bpm = null, aqi = null, temp = null, uv = null).res)
}

class ActivityTagTest {
    @Test fun `unknown names fall back safely`() {
        assertEquals(ActivityTag.RESTING, ActivityTag.fromName("DANCING"))
        assertEquals(ActivityTag.EXERCISE, ActivityTag.fromName("EXERCISE"))
        assertEquals(SessionSource.SENSOR, SessionSource.fromName(null))
    }
}

class LinkMeterTest {
    private var now = 0L
    private val meter = LinkMeter { now }.also { it.reset() }

    @Test fun `gaps payload and empty polls are measured`() {
        // 4 poll: 250 ms mỗi lần, lần thứ 3 không có mẫu mới
        listOf(5 to 5L, 5 to 10L, 0 to 10L, 6 to 16L).forEach { (n, seq) ->
            now += 250
            meter.onMessage(payloadBytes = 100, seq = seq, waveSize = n)
        }
        meter.onError()
        val s = meter.snapshot()
        assertEquals(4, s.messages)
        assertEquals(1, s.emptyMessages)
        assertEquals(1, s.errors)
        assertEquals(400L, s.payloadBytes)
        assertEquals(250L, s.meanGapMs)
        assertEquals(0L, s.lostSamples)
        assertEquals(4.0, s.messagesPerSec, 0.01) // 4 msgs over 1000 ms
    }

    @Test fun `seq jump larger than received wave counts as lost samples`() {
        now = 100; meter.onMessage(50, seq = 5, waveSize = 5)
        now = 300; meter.onMessage(50, seq = 20, waveSize = 5) // firmware sinh 15 mẫu, nhận 5
        val s = meter.snapshot()
        assertEquals(10L, s.lostSamples)
        assertEquals(50.0, s.lossPercent, 0.01)
    }

    @Test fun `p95 picks the slow tail not the mean`() {
        repeat(39) { now += 200; meter.onMessage(10, 0, 5) } // 38 gap 200 ms + 1 gap 2 s
        now += 2_000; meter.onMessage(10, 0, 5)
        val s = meter.snapshot()
        assertEquals(200L, s.p95GapMs)
        assertEquals(2_000L, s.maxGapMs)
    }
}
