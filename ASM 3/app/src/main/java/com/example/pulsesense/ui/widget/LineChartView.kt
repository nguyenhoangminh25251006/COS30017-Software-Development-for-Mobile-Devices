package com.example.pulsesense.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * Đường BPM theo thời gian của một phiên (Session detail) – có vùng tô gradient.
 * [compact] = true dùng làm sparkline trong hàng RecyclerView (không tô, nét mảnh).
 */
class LineChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val d = resources.displayMetrics.density
    private var values: List<Int> = emptyList()
    var compact = false
    var lineColor: Int = 0xFF5EEAD4.toInt()
        set(value) { field = value; linePaint.color = value; invalidate() }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND; color = lineColor
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Path()
    private val fill = Path()

    fun setValues(newValues: List<Int>) {
        values = newValues
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (values.size < 2) return
        val lo = values.min() - 2
        val hi = values.max() + 2
        val pad = if (compact) 2 * d else 6 * d
        val w = width - 2 * pad
        val h = height - 2 * pad
        line.reset()
        values.forEachIndexed { i, v ->
            val x = pad + i * w / (values.size - 1)
            val y = pad + h * (1f - (v - lo).toFloat() / (hi - lo))
            if (i == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        if (!compact) {
            fill.set(line)
            fill.lineTo(pad + w, height.toFloat())
            fill.lineTo(pad, height.toFloat())
            fill.close()
            fillPaint.shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                (lineColor and 0x00FFFFFF) or 0x59000000, lineColor and 0x00FFFFFF, Shader.TileMode.CLAMP,
            )
            canvas.drawPath(fill, fillPaint)
        }
        linePaint.strokeWidth = (if (compact) 2f else 2.5f) * d
        canvas.drawPath(line, linePaint)
    }
}
