package com.example.pulsesense.domain

/**
 * Kiểm tra dữ liệu form Add/Edit. Trả về lỗi theo từng field để Fragment
 * hiển thị dưới TextInputLayout tương ứng (ViewModel giữ trạng thái qua xoay màn hình).
 */
object SessionValidator {

    const val MIN_BPM = 30
    const val MAX_BPM = 220
    const val MAX_NOTE = 200

    data class Result(
        val bpmError: String? = null,
        val spo2Error: String? = null,
        val noteError: String? = null,
        val timeError: String? = null,
    ) {
        val isValid get() = bpmError == null && spo2Error == null && noteError == null && timeError == null
    }

    fun validate(bpmText: String, spo2Text: String, note: String, timestamp: Long, now: Long): Result {
        val bpm = bpmText.trim().toIntOrNull()
        val bpmError = when {
            bpmText.isBlank() -> "Heart rate is required"
            bpm == null -> "Numbers only"
            bpm !in MIN_BPM..MAX_BPM -> "Enter a value between $MIN_BPM and $MAX_BPM bpm"
            else -> null
        }
        val spo2Error = if (spo2Text.isBlank()) null else {
            val spo2 = spo2Text.trim().toIntOrNull()
            if (spo2 == null || spo2 !in 70..100) "SpO₂ must be between 70 and 100 %" else null
        }
        val noteError = if (note.length > MAX_NOTE) "Keep notes under $MAX_NOTE characters" else null
        // cho phép lệch 1 phút để tránh lỗi đồng hồ khi chọn "bây giờ"
        val timeError = if (timestamp > now + 60_000) "Readings can't be in the future" else null
        return Result(bpmError, spo2Error, noteError, timeError)
    }
}
