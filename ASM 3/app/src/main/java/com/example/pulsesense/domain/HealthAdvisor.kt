package com.example.pulsesense.domain

import com.example.pulsesense.R

/**
 * Kết hợp nhịp tim gần nhất với thời tiết + chất lượng không khí để đưa ra
 * một câu gợi ý ngắn. Đây là điểm "mobile" của app: dữ liệu cảm biến cá nhân
 * được đặt trong bối cảnh môi trường nơi người dùng đang đứng.
 *
 * Hàm thuần (không phụ thuộc Android) nên được unit test đầy đủ.
 */
object HealthAdvisor {

    data class Input(
        val latestBpm: Int?,
        val zone: HeartZone?,
        val aqi: Int?,
        val temperatureC: Double?,
        val uvIndex: Double? = null,
    )

    fun advise(input: Input): UiText {
        val aqiLevel = input.aqi?.let(AqiLevel::of)
        val temp = input.temperatureC

        // Ưu tiên cảnh báo an toàn trước
        if (aqiLevel != null && aqiLevel >= AqiLevel.POOR) {
            return UiText(R.string.advice_poor_air, UiText(aqiLevel.labelRes).inSentence(), input.aqi!!)
        }
        if (temp != null && temp >= 35) {
            return UiText(R.string.advice_heat, temp.toInt())
        }
        if (input.zone == HeartZone.HARD || input.zone == HeartZone.PEAK) {
            return UiText(R.string.advice_high_hr, input.latestBpm ?: 0)
        }
        if (input.zone == HeartZone.LOW) {
            return UiText(R.string.advice_low_hr)
        }
        if (temp != null && temp <= 5) {
            return UiText(R.string.advice_cold, temp.toInt())
        }
        if ((input.uvIndex ?: 0.0) >= 8) {
            return UiText(R.string.advice_uv)
        }
        if (aqiLevel == AqiLevel.MODERATE) {
            return UiText(R.string.advice_moderate_air)
        }
        if (aqiLevel != null) {
            return UiText(R.string.advice_good_air, UiText(aqiLevel.labelRes).inSentence())
        }
        return UiText(R.string.advice_habit)
    }
}
