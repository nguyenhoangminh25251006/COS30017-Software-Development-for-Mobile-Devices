package com.example.pulsesense.domain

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

    fun advise(input: Input): String {
        val aqiLevel = input.aqi?.let(AqiLevel::of)
        val temp = input.temperatureC

        // Ưu tiên cảnh báo an toàn trước
        if (aqiLevel != null && aqiLevel >= AqiLevel.POOR) {
            return "Air quality is ${aqiLevel.label.lowercase()} (AQI ${input.aqi}). Prefer indoor activity today."
        }
        if (temp != null && temp >= 35) {
            return "It's ${temp.toInt()}°C outside — heat raises heart rate. Hydrate and avoid hard exercise."
        }
        if (input.zone == HeartZone.HARD || input.zone == HeartZone.PEAK) {
            return "Your last reading (${input.latestBpm} bpm) was high. Rest for a few minutes and measure again."
        }
        if (input.zone == HeartZone.LOW) {
            return "Your last reading was below 60 bpm. Normal for athletes — see a doctor if you feel dizzy."
        }
        if (temp != null && temp <= 5) {
            return "Cold air (${temp.toInt()}°C) narrows blood vessels. Warm up indoors before going out."
        }
        if ((input.uvIndex ?: 0.0) >= 8) {
            return "UV is very high. If you walk outside, go early morning or late afternoon."
        }
        if (aqiLevel == AqiLevel.MODERATE) {
            return "Air is moderate. Light outdoor activity is fine; skip long runs if you are sensitive."
        }
        if (aqiLevel != null) {
            return "Air is ${aqiLevel.label.lowercase()} — a good time for a light outdoor walk."
        }
        return "Measure your heart rate at the same time each day for the most useful trends."
    }
}
