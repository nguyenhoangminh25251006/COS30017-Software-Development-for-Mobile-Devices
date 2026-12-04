package com.example.pulsesense.domain

import kotlin.math.ceil

/**
 * Đo chất lượng đường truyền ESP32 → app trong một phiên đo, phục vụ phần
 * Investigation (HTTP polling vs WebSocket push).
 *
 * Chỉ dựa vào thời điểm nhận gói phía app và số thứ tự `seq` của firmware
 * nên không cần đồng bộ đồng hồ hai thiết bị:
 *  - gap giữa hai gói liên tiếp → độ "tươi" của dữ liệu (p95 quan trọng hơn trung bình)
 *  - gói rỗng (poll trả về không có mẫu mới) → request lãng phí
 *  - seq nhảy cóc lớn hơn số mẫu nhận được → mẫu sóng bị mất
 */
class LinkMeter(private val clock: () -> Long = System::currentTimeMillis) {

    private var startedAt = -1L
    private var lastAt = 0L
    private var lastSeq = -1L
    private val gaps = mutableListOf<Long>()
    private var messages = 0
    private var empty = 0
    private var errors = 0
    private var bytes = 0L
    private var samples = 0
    private var lost = 0L

    fun reset() {
        startedAt = clock(); lastAt = 0; lastSeq = -1; gaps.clear()
        messages = 0; empty = 0; errors = 0; bytes = 0; samples = 0; lost = 0
    }

    fun onMessage(payloadBytes: Int, seq: Long, waveSize: Int) {
        val now = clock()
        if (startedAt < 0) startedAt = now // chưa reset() → tính từ gói đầu
        if (lastAt != 0L) gaps += now - lastAt
        lastAt = now
        messages++
        bytes += payloadBytes
        samples += waveSize
        if (waveSize == 0) empty++
        // seq là tổng số mẫu firmware đã sinh; nếu tăng nhiều hơn số mẫu nhận → mất mẫu
        if (lastSeq >= 0 && seq > lastSeq) lost += (seq - lastSeq - waveSize).coerceAtLeast(0)
        if (seq > 0) lastSeq = seq
    }

    fun onError() { errors++ }

    fun snapshot(): LinkStats {
        val duration = (clock() - startedAt.coerceAtLeast(0)).coerceAtLeast(1)
        val sorted = gaps.sorted()
        fun pct(p: Double) = if (sorted.isEmpty()) 0L else sorted[(ceil(p * sorted.size).toInt() - 1).coerceIn(0, sorted.lastIndex)]
        return LinkStats(
            durationMs = duration,
            messages = messages,
            emptyMessages = empty,
            errors = errors,
            payloadBytes = bytes,
            samples = samples,
            lostSamples = lost,
            meanGapMs = if (sorted.isEmpty()) 0L else sorted.average().toLong(),
            p95GapMs = pct(0.95),
            maxGapMs = sorted.lastOrNull() ?: 0L,
        )
    }
}

data class LinkStats(
    val durationMs: Long,
    val messages: Int,
    val emptyMessages: Int,
    val errors: Int,
    val payloadBytes: Long,
    val samples: Int,
    val lostSamples: Long,
    val meanGapMs: Long,
    val p95GapMs: Long,
    val maxGapMs: Long,
) {
    val messagesPerSec get() = messages * 1000.0 / durationMs
    val bytesPerSec get() = payloadBytes * 1000.0 / durationMs
    val lossPercent get() = if (samples + lostSamples == 0L) 0.0 else lostSamples * 100.0 / (samples + lostSamples)

    /** Một dòng CSV-friendly để chép vào bảng kết quả của báo cáo. */
    fun toLogLine(transport: String) =
        "transport=$transport duration_ms=$durationMs msgs=$messages empty=$emptyMessages errors=$errors " +
            "bytes=$payloadBytes bytes_per_s=${"%.0f".format(bytesPerSec)} samples=$samples lost=$lostSamples " +
            "gap_mean_ms=$meanGapMs gap_p95_ms=$p95GapMs gap_max_ms=$maxGapMs"
}
