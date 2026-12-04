package com.example.pulsesense.data.sensor

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Cảm biến giả lập: sinh sóng PPG (đỉnh tâm thu + khấc dicrotic) giống hình
 * dạng thật, cùng tốc độ 25 Hz và cùng định dạng gói tin với ESP32.
 * Dùng khi demo không có phần cứng, và cho test UI ổn định.
 */
class DemoSensorSource(
    private val baseBpm: Int = 76,
    private val random: Random = Random.Default,
    private val batchMs: Long = 200,
) : SensorSource {

    override val transport = Transport.DEMO

    override fun stream(): Flow<SensorUpdate> = flow {
        var seq = 0L
        var phase = 0.0
        var t = 0.0
        while (true) {
            // nhịp dao động nhẹ (biến thiên nhịp tim tự nhiên)
            val bpm = (baseBpm + 4 * sin(t / 7.0) + random.nextDouble(-1.5, 1.5)).roundToInt()
            val samplesPerBatch = (25 * batchMs / 1000).toInt()
            val wave = List(samplesPerBatch) {
                phase = (phase + bpm / 60.0 / 25.0) % 1.0
                seq++
                (ppg(phase) * 900 + random.nextDouble(-25.0, 25.0)).roundToInt()
            }
            emit(
                SensorUpdate.Frame(
                    SensorFrame(bpm, 96 + random.nextInt(0, 3), true, seq, wave, System.currentTimeMillis())
                )
            )
            t += batchMs / 1000.0
            delay(batchMs)
        }
    }

    companion object {
        /** Hình dạng một nhịp PPG chuẩn hoá theo pha 0..1. */
        fun ppg(p: Double): Double =
            0.95 * exp(-((p - 0.22) * (p - 0.22)) / 0.0032) +
                0.35 * exp(-((p - 0.42) * (p - 0.42)) / 0.006) -
                0.25 * exp(-((p - 0.12) * (p - 0.12)) / 0.002)
    }
}
