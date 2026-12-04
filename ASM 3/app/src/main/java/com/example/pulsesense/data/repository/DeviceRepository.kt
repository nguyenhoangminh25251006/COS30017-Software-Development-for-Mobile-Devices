package com.example.pulsesense.data.repository

import com.example.pulsesense.data.sensor.DemoSensorSource
import com.example.pulsesense.data.sensor.DeviceInfo
import com.example.pulsesense.data.sensor.HttpPollingSensorSource
import com.example.pulsesense.data.sensor.SensorFrameParser
import com.example.pulsesense.data.sensor.SensorSource
import com.example.pulsesense.data.sensor.Transport
import com.example.pulsesense.data.sensor.WebSocketSensorSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Tạo [SensorSource] phù hợp với cài đặt hiện tại và kiểm tra kết nối ESP32.
 * ViewModel không cần biết dữ liệu đến từ HTTP, WebSocket hay bộ giả lập.
 */
class DeviceRepository(
    private val client: OkHttpClient,
    private val settings: SettingsRepository,
) {
    fun createSource(): SensorSource {
        val s = settings.current
        val host = normaliseHost(s.deviceAddress)
        return when (s.effectiveTransport) {
            Transport.DEMO -> DemoSensorSource()
            Transport.HTTP_POLLING -> HttpPollingSensorSource(client, "http://$host")
            Transport.WEBSOCKET -> WebSocketSensorSource(client, "ws://$host:81/")
        }
    }

    suspend fun testConnection(address: String = settings.current.deviceAddress): Result<DeviceInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url("http://${normaliseHost(address)}/api/info").build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) throw IOException("HTTP ${res.code}")
                    SensorFrameParser.parseInfo(res.body.string()) ?: throw IOException("Not a PulseSense device")
                }
            }
        }

    companion object {
        /** Chấp nhận "192.168.1.50", "http://192.168.1.50/", "pulsesense.local" … */
        fun normaliseHost(input: String): String =
            input.trim().removePrefix("http://").removePrefix("https://").removePrefix("ws://").trimEnd('/')
    }
}
