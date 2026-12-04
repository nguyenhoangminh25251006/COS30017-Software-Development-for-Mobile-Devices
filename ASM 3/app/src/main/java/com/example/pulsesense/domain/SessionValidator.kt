package com.example.pulsesense.domain

import com.example.pulsesense.R

/**
 * Kiểm tra dữ liệu form Add/Edit. Trả về lỗi theo từng field để Fragment
 * hiển thị dưới TextInputLayout tương ứng (ViewModel giữ trạng thái qua xoay màn hình).
 */
object SessionValidator {

    const val MIN_BPM = 30
    const val MAX_BPM = 220
    const val MAX_NOTE = 200

    data class Result(
        val bpmError: UiText? = null,
        val spo2Error: UiText? = null,
        val noteError: UiText? = null,
        val timeError: UiText? = null,
    ) {
        val isValid get() = bpmError == null && spo2Error == null && noteError == null && timeError == null
    }

    fun validate(bpmText: String, spo2Text: String, note: String, timestamp: Long, now: Long): Result {
        val bpm = bpmText.trim().toIntOrNull()
        val bpmError = when {
            bpmText.isBlank() -> UiText(R.string.err_bpm_required)
            bpm == null -> UiText(R.string.err_numbers_only)
            bpm !in MIN_BPM..MAX_BPM -> UiText(R.string.err_bpm_range, MIN_BPM, MAX_BPM)
            else -> null
        }
        val spo2Error = if (spo2Text.isBlank()) null else {
            val spo2 = spo2Text.trim().toIntOrNull()
            if (spo2 == null || spo2 !in 70..100) UiText(R.string.err_spo2_range, 70, 100) else null
        }
        val noteError = if (note.length > MAX_NOTE) UiText(R.string.err_note_length, MAX_NOTE) else null
        // cho phép lệch 1 phút để tránh lỗi đồng hồ khi chọn "bây giờ"
        val timeError = if (timestamp > now + 60_000) UiText(R.string.err_future) else null
        return Result(bpmError, spo2Error, noteError, timeError)
    }
}
