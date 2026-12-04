package com.example.pulsesense.domain

import androidx.annotation.StringRes
import com.example.pulsesense.R

/**
 * Ngữ cảnh người dùng gắn cho mỗi phiên đo. Lưu vào Room bằng [name]
 * (ổn định khi đổi thứ tự enum), hiển thị bằng [labelRes] (dịch theo ngôn ngữ app).
 */
enum class ActivityTag(@StringRes val labelRes: Int) {
    RESTING(R.string.tag_resting),
    WALKING(R.string.tag_walking),
    EXERCISE(R.string.tag_exercise),
    AFTER_COFFEE(R.string.tag_after_coffee),
    STRESSED(R.string.tag_stressed),
    WAKING_UP(R.string.tag_waking_up);

    companion object {
        fun fromName(name: String?): ActivityTag = entries.firstOrNull { it.name == name } ?: RESTING
    }
}

/** Nguồn dữ liệu của phiên đo – hiển thị ở dòng phụ trong History. */
enum class SessionSource(@StringRes val labelRes: Int) {
    SENSOR(R.string.src_esp32),
    DEMO(R.string.src_demo),
    MANUAL(R.string.src_manual);

    companion object {
        fun fromName(name: String?): SessionSource = entries.firstOrNull { it.name == name } ?: SENSOR
    }
}
