package com.example.pulsesense.domain

import androidx.annotation.StringRes
import com.example.pulsesense.R
import kotlin.math.roundToInt

/**
 * Vùng nhịp tim dùng để tô màu và gắn nhãn khắp app (gauge, list row, chip).
 *
 * Ngưỡng nghỉ (60–100 bpm) theo khuyến nghị American Heart Association;
 * các vùng gắng sức tính theo % nhịp tối đa ước lượng bằng công thức Tanaka
 * (208 − 0.7 × tuổi), chính xác hơn công thức 220 − tuổi ở người trẻ.
 */
enum class HeartZone(@StringRes val labelRes: Int) {
    LOW(R.string.zone_low),
    NORMAL(R.string.zone_normal),
    LIGHT(R.string.zone_light),
    MODERATE(R.string.zone_moderate),
    HARD(R.string.zone_hard),
    PEAK(R.string.zone_peak);

    companion object {
        /** Nhịp tối đa ước lượng (Tanaka et al., 2001). */
        fun maxHeartRate(age: Int): Int = (208 - 0.7 * age.coerceIn(10, 100)).roundToInt()

        fun classify(bpm: Int, age: Int): HeartZone {
            val max = maxHeartRate(age)
            return when {
                bpm < 60 -> LOW
                bpm <= 100 -> NORMAL
                bpm < max * 0.70 -> LIGHT
                bpm < max * 0.80 -> MODERATE
                bpm < max * 0.90 -> HARD
                else -> PEAK
            }
        }
    }
}
