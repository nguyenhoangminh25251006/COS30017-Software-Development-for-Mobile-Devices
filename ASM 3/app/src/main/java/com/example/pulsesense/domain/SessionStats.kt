package com.example.pulsesense.domain

import kotlin.math.roundToInt

/** Thống kê tóm tắt một dãy mẫu BPM. */
data class SessionStats(val min: Int, val avg: Int, val max: Int, val count: Int) {
    companion object {
        val EMPTY = SessionStats(0, 0, 0, 0)

        /**
         * Tính min/avg/max, bỏ mẫu ngoài khoảng sinh lý (30–220) do nhiễu khi
         * nhấc ngón tay. Dùng cho cả phiên đo đơn lẻ và thẻ "Today" trên Home.
         */
        fun of(samples: List<Int>): SessionStats {
            val valid = samples.filter { it in 30..220 }
            if (valid.isEmpty()) return EMPTY
            return SessionStats(valid.min(), valid.average().roundToInt(), valid.max(), valid.size)
        }
    }
}
