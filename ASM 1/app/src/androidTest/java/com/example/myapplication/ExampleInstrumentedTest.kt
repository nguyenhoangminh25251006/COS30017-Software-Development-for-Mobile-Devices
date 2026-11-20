package com.example.myapplication

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Bài kiểm thử thiết bị (Instrumented Test).
 * Chạy trực tiếp trên thiết bị Android thật hoặc máy ảo (emulator),
 * có quyền truy cập vào Context và tài nguyên của hệ điều hành Android.
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Lấy Context của ứng dụng đang được kiểm thử
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        // Xác minh package name của app có đúng như khai báo không
        assertEquals("com.example.myapplication", appContext.packageName)
    }
}
