package com.example.pulsesense.domain

/**
 * Ngữ cảnh người dùng gắn cho mỗi phiên đo. Lưu vào Room bằng [name]
 * (ổn định khi đổi thứ tự enum), hiển thị bằng [label].
 */
enum class ActivityTag(val label: String) {
    RESTING("Resting"),
    WALKING("Walking"),
    EXERCISE("Exercise"),
    AFTER_COFFEE("After coffee"),
    STRESSED("Stressed"),
    WAKING_UP("Waking up");

    companion object {
        fun fromName(name: String?): ActivityTag = entries.firstOrNull { it.name == name } ?: RESTING
    }
}

/** Nguồn dữ liệu của phiên đo – hiển thị ở dòng phụ trong History. */
enum class SessionSource(val label: String) {
    SENSOR("ESP32"),
    DEMO("Demo"),
    MANUAL("Manual entry");

    companion object {
        fun fromName(name: String?): SessionSource = entries.firstOrNull { it.name == name } ?: SENSOR
    }
}
