package com.example.myapplication

import org.junit.Test
import org.junit.Assert.*

/**
 * Ví dụ về bài kiểm thử đơn vị cục bộ (Local Unit Test).
 * Chạy trực tiếp trên máy phát triển (JVM), không cần môi trường Android hay giả lập.
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        // Kiểm tra phép tính cơ bản 2 + 2 = 4
        assertEquals(4, 2 + 2)
    }
}
