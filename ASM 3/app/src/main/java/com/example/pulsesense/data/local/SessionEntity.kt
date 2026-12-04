package com.example.pulsesense.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.domain.SessionSource

/**
 * Một phiên đo nhịp tim (bảng `sessions`).
 *
 * Ảnh chụp môi trường (nhiệt độ, độ ẩm, AQI, PM2.5) được lưu NGAY trong hàng
 * thay vì tra cứu lại sau: thời tiết lúc đo là dữ liệu lịch sử, API không
 * trả lại được giá trị của quá khứ một cách rẻ.
 *
 * Mẫu BPM (≈1 mẫu/giây) lưu dạng List<Int> qua [Converters] – đủ nhỏ (~30 số)
 * để không cần bảng con.
 */
@Entity(tableName = "sessions", indices = [Index("startedAt")])
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val durationSec: Int,
    val avgBpm: Int,
    val minBpm: Int,
    val maxBpm: Int,
    val spo2: Int?,
    val activity: ActivityTag,
    val source: SessionSource,
    val note: String = "",
    val samples: List<Int> = emptyList(),
    @ColumnInfo(name = "temp_c") val temperatureC: Double? = null,
    val humidity: Int? = null,
    val aqi: Int? = null,
    val pm25: Double? = null,
    val locationName: String? = null,
)
