package com.example.pulsesense.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.pulsesense.R

/**
 * Đồ thị sóng PPG cuộn từ phải sang trái (frame 11_measure_live).
 *
 * Dữ liệu giữ trong ring buffer FloatArray cố định → không cấp phát bộ nhớ mới
 * mỗi khung hình (tránh GC giật khi nhận 25 mẫu/giây). Biên độ tự co giãn theo
 * min/max làm mượt, vì cường độ IR thô khác nhau theo độ dày ngón tay.
 */
class WaveformView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val capacity = 125 // 5 giây @ 25 Hz
    private val buffer = FloatArray(capacity)
    private var count = 0
    private var head = 0
    private var lo = -1f
    private var hi = 1f

    private val teal = ContextCompat.getColor(context, R.color.ps_teal)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f * resources.displayMetrics.density
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val dotGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal; alpha = 90 }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal; alpha = 40 }
    private val path = Path()

    fun addSamples(samples: List<Int>) {
        for (s in samples) {
            buffer[head] = s.toFloat()
            head = (head + 1) % capacity
            if (count < capacity) count++
        }
        recomputeRange()
        invalidate()
    }

    /** Nạp lại toàn bộ lịch sử sóng (dùng khi khôi phục View sau khi xoay màn hình). */
    fun setSamples(samples: List<Int>) {
        count = 0
        head = 0
        lo = -1f
        hi = 1f
        if (samples.isEmpty()) {
            invalidate()
            return
        }
        addSamples(samples)
    }

    fun clear() {
        count = 0
        head = 0
        invalidate()
    }

    private fun recomputeRange() {
        var mn = Float.MAX_VALUE
        var mx = -Float.MAX_VALUE
        for (i in 0 until count) {
            val v = buffer[i]
            if (v < mn) mn = v
            if (v > mx) mx = v
        }
        if (mx - mn < 1f) { mx += 1f; mn -= 1f }
        // làm mượt để biên độ không "nhảy" khi một nhịp mạnh hơn
        lo += (mn - lo) * 0.3f
        hi += (mx - hi) * 0.3f
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        linePaint.shader = LinearGradient(
            0f, 0f, w.toFloat(), 0f,
            intArrayOf(teal and 0x00FFFFFF, (teal and 0x00FFFFFF) or 0x80000000.toInt(), teal, teal),
            floatArrayOf(0f, 0.25f, 0.8f, 1f), Shader.TileMode.CLAMP,
        )
    }

    override fun onDraw(canvas: Canvas) {
        val d = resources.displayMetrics.density
        val step = 8 * d
        var y = step / 2
        while (y < height) {
            var x = step / 2
            while (x < width) { canvas.drawCircle(x, y, 0.9f * d, gridPaint); x += step }
            y += step
        }
        if (count < 2) return

        val pad = height * 0.15f
        val usable = height - 2 * pad
        val dx = width.toFloat() / (capacity - 1)
        val startX = width - (count - 1) * dx
        path.reset()
        var lastX = 0f
        var lastY = 0f
        for (i in 0 until count) {
            val idx = (head - count + i + capacity) % capacity
            val x = startX + i * dx
            val yy = pad + usable * (1f - (buffer[idx] - lo) / (hi - lo))
            if (i == 0) path.moveTo(x, yy) else path.lineTo(x, yy)
            lastX = x
            lastY = yy
        }
        canvas.drawPath(path, linePaint)
        canvas.drawCircle(lastX, lastY, 9 * d, dotGlow)
        canvas.drawCircle(lastX, lastY, 4.5f * d, dotPaint)
    }
}
