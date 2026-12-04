package com.example.pulsesense.data.sensor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Biến thể A của thí nghiệm: app chủ động hỏi ESP32 mỗi [intervalMs].
 * Tham số `since` giúp ESP32 chỉ gửi mẫu sóng mới → payload nhỏ.
 *
 * Toàn bộ I/O mạng chạy trên Dispatchers.IO (flowOn); UI chỉ nhận kết quả.
 */
class HttpPollingSensorSource(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val intervalMs: Long = 250,
) : SensorSource {

    override val transport = Transport.HTTP_POLLING

    override fun stream(): Flow<SensorUpdate> = flow {
        var since = 0L
        var failures = 0
        while (true) {
            val update = try {
                val request = Request.Builder().url("$baseUrl/api/live?since=$since").build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    val frame = SensorFrameParser.parse(response.body.string())
                        ?: throw IOException("Malformed payload")
                    since = frame.seq
                    failures = 0
                    SensorUpdate.Frame(frame)
                }
            } catch (e: IOException) {
                failures++
                SensorUpdate.Error(e.message ?: "Network error")
            }
            emit(update)
            // back-off khi lỗi liên tiếp để không đốt pin vô ích
            delay(if (failures == 0) intervalMs else (intervalMs * failures).coerceAtMost(3_000))
        }
    }.flowOn(Dispatchers.IO)
}
