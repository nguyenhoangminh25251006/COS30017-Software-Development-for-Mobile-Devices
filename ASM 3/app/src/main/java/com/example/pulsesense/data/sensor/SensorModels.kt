package com.example.pulsesense.data.sensor

import androidx.annotation.StringRes
import com.example.pulsesense.R
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.flow.Flow

/** Một gói dữ liệu từ ESP32 (cùng định dạng cho HTTP và WebSocket). */
data class SensorFrame(
    val bpm: Int,
    val spo2: Int,
    val finger: Boolean,
    val seq: Long,
    val wave: List<Int>,
    val receivedAt: Long,
    /** Kích thước JSON nhận được – dùng cho LinkMeter (so sánh băng thông HTTP vs WS). */
    val payloadBytes: Int = 0,
)

/** Thông tin thiết bị từ GET /api/info (dùng cho nút "Test connection"). */
data class DeviceInfo(
    val device: String?,
    val sensor: String?,
    val fw: String?,
    val ip: String?,
    val rssi: Int?,
    val ssid: String?,
    val uptimeMs: Long?,
)

/** Sự kiện mà mọi nguồn cảm biến phát ra. */
sealed interface SensorUpdate {
    data class Frame(val frame: SensorFrame) : SensorUpdate
    data class Error(val message: String) : SensorUpdate
}

enum class Transport(@StringRes val labelRes: Int) {
    HTTP_POLLING(R.string.transport_http),
    WEBSOCKET(R.string.transport_ws),
    DEMO(R.string.transport_demo),
}

/**
 * Nguồn dữ liệu cảm biến. Flow là "cold": bắt đầu kết nối khi được collect,
 * tự đóng socket/huỷ vòng poll khi scope bị huỷ (ví dụ rời MeasureFragment)
 * → không rò rỉ kết nối hay pin.
 */
interface SensorSource {
    val transport: Transport
    fun stream(): Flow<SensorUpdate>
}

/** Phân tích JSON của firmware. Tách riêng để unit test không cần thiết bị. */
object SensorFrameParser {
    private val gson = Gson()

    private data class Dto(
        val bpm: Int?,
        val spo2: Int?,
        val finger: Boolean?,
        val seq: Long?,
        val wave: List<Int>?,
        @SerializedName("instantBpm") val instantBpm: Int?,
    )

    fun parse(json: String, now: Long = System.currentTimeMillis()): SensorFrame? = try {
        gson.fromJson(json, Dto::class.java)?.let {
            SensorFrame(
                bpm = it.bpm ?: 0,
                spo2 = it.spo2 ?: 0,
                finger = it.finger ?: false,
                seq = it.seq ?: 0,
                wave = it.wave.orEmpty(),
                receivedAt = now,
                payloadBytes = json.length,
            )
        }
    } catch (e: JsonSyntaxException) {
        null
    }

    fun parseInfo(json: String): DeviceInfo? = try {
        gson.fromJson(json, DeviceInfo::class.java)
    } catch (e: JsonSyntaxException) {
        null
    }
}
