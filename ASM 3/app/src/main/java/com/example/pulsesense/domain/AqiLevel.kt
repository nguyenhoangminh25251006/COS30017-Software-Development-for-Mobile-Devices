package com.example.pulsesense.domain

import androidx.annotation.StringRes
import com.example.pulsesense.R

/**
 * Các mức European AQI do Open-Meteo trả về (thang 0–100+), theo
 * European Environment Agency. [colorRes] được ánh xạ ở tầng UI.
 */
enum class AqiLevel(@StringRes val labelRes: Int, val upper: Int) {
    GOOD(R.string.aqi_good, 20),
    FAIR(R.string.aqi_fair, 40),
    MODERATE(R.string.aqi_moderate, 60),
    POOR(R.string.aqi_poor, 80),
    VERY_POOR(R.string.aqi_very_poor, 100),
    EXTREMELY_POOR(R.string.aqi_extremely_poor, Int.MAX_VALUE);

    companion object {
        fun of(aqi: Int): AqiLevel = entries.first { aqi <= it.upper }
    }
}
