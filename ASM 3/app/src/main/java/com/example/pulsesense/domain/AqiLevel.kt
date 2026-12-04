package com.example.pulsesense.domain

/**
 * Các mức European AQI do Open-Meteo trả về (thang 0–100+), theo
 * European Environment Agency. [colorRes] được ánh xạ ở tầng UI.
 */
enum class AqiLevel(val label: String, val upper: Int) {
    GOOD("Good", 20),
    FAIR("Fair", 40),
    MODERATE("Moderate", 60),
    POOR("Poor", 80),
    VERY_POOR("Very poor", 100),
    EXTREMELY_POOR("Extremely poor", Int.MAX_VALUE);

    companion object {
        fun of(aqi: Int): AqiLevel = entries.first { aqi <= it.upper }
    }
}
