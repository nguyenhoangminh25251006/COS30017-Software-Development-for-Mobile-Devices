package com.example.pulsesense.ui.widget

import com.example.pulsesense.R
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max

/**
 * Biểu đồ cột BPM các phiên gần đây (thẻ "Recent sessions" trên Home).
 * Chạm vào cột → hiện tooltip "93 bpm" như ảnh tham khảo; màu cột theo vùng nhịp.
 */
class BarChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val d = resources.displayMetrics.density
    /** Chữ trên Canvas tính theo sp để tôn trọng cỡ chữ hệ thống (accessibility), khác với nét vẽ tính theo dp. */
    private fun sp(v: Float) = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)
    private var values: List<Int> = emptyList()
    private var selected = -1
    var minValue = 50
    var maxValue = 130

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFBEF264.toInt() }
    private val tipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B2E30.toInt() }
    private val tipText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF3F6F6.toInt(); textSize = sp(12f); textAlign = Paint.Align.CENTER
    }
    private val emptyLabel = context.getString(R.string.chart_empty)
    private val emptyText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF81959A.toInt(); textSize = sp(14f); textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    fun setValues(newValues: List<Int>) {
        values = newValues
        selected = newValues.indices.maxByOrNull { newValues[it] } ?: -1
        maxValue = max(130, (newValues.maxOrNull() ?: 0) + 10)
        contentDescription = if (newValues.isEmpty()) context.getString(R.string.chart_empty_cd)
        else context.getString(R.string.chart_cd, newValues.joinToString())
        invalidate()
    }

    private fun colorsFor(v: Int): IntArray = when {
        v < 75 -> intArrayOf(0xFFA3E635.toInt(), 0xFF3F6212.toInt())
        v < 90 -> intArrayOf(0xFFFDE047.toInt(), 0xFF4D7C0F.toInt())
        v < 100 -> intArrayOf(0xFFFB923C.toInt(), 0xFF65A30D.toInt())
        else -> intArrayOf(0xFFF43F5E.toInt(), 0xFFCA8A04.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        if (values.isEmpty()) {
            canvas.drawText(emptyLabel, width / 2f, height / 2f, emptyText)
            return
        }
        val top = 34 * d
        val chartH = height - top
        val slot = width.toFloat() / values.size
        val bw = slot * 0.56f
        values.forEachIndexed { i, v ->
            val h = ((v - minValue).toFloat() / (maxValue - minValue)).coerceIn(0.08f, 1f) * chartH
            val left = i * slot + (slot - bw) / 2
            rect.set(left, height - h, left + bw, height.toFloat())
            val c = colorsFor(v)
            barPaint.shader = LinearGradient(0f, rect.top, 0f, rect.bottom, c[0], c[1], Shader.TileMode.CLAMP)
            canvas.drawRoundRect(rect, bw / 2, bw / 2, if (i == selected) selectedPaint else barPaint)
            if (i == selected) {
                val cx = rect.centerX()
                val label = "$v bpm"
                // Bong bóng co giãn theo chữ (cỡ chữ hệ thống lớn không bị tràn).
                val tw = tipText.measureText(label) + 20 * d
                val th = tipText.fontSpacing + 8 * d
                val tipRect = RectF(cx - tw / 2, rect.top - 8 * d - th, cx + tw / 2, rect.top - 8 * d)
                tipRect.offset(
                    when {
                        tipRect.left < 0 -> -tipRect.left
                        tipRect.right > width -> width - tipRect.right
                        else -> 0f
                    }, 0f,
                )
                canvas.drawRoundRect(tipRect, 12 * d, 12 * d, tipBg)
                canvas.drawText(label, tipRect.centerX(), tipRect.centerY() - (tipText.descent() + tipText.ascent()) / 2, tipText)
                canvas.drawCircle(cx, rect.top, 4 * d, tipText)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (values.isEmpty()) return false
        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
            parent?.requestDisallowInterceptTouchEvent(true)
            selected = (event.x / (width.toFloat() / values.size)).toInt().coerceIn(0, values.lastIndex)
            invalidate()
            return true
        }
        return super.onTouchEvent(event)
    }
}
