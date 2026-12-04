package com.example.pulsesense.ui.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Đồng hồ bán nguyệt dùng cho nhịp tim (Home) và AQI (Air).
 * Kim chỉ được animate từ giá trị cũ sang mới bằng ValueAnimator.
 */
class GaugeView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : View(context, attrs) {

    var minValue = 40f
    var maxValue = 180f

    /** Màu dải gauge từ trái sang phải. */
    var colors: IntArray = intArrayOf(
        0xFF3B82F6.toInt(), 0xFF2DD4BF.toInt(), 0xFF84CC16.toInt(),
        0xFFFACC15.toInt(), 0xFFFB923C.toInt(), 0xFFF43F5E.toInt(),
    )
        set(value) { field = value; buildShader(); invalidate() }

    private var displayed = minValue
    private var animator: ValueAnimator? = null
    private val d = resources.displayMetrics.density

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x9993A6A8.toInt() }
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE6F2F1.toInt(); strokeWidth = 2.2f * d; strokeCap = Paint.Cap.ROUND
    }
    private val oval = RectF()

    /** false khi chưa có số đo: chỉ vẽ cung màu, không vẽ kim (tránh hiểu nhầm là 40 bpm). */
    var showNeedle = true
        set(value) { field = value; invalidate() }

    fun setValue(value: Float, animate: Boolean = true) {
        val target = value.coerceIn(minValue, maxValue)
        animator?.cancel()
        if (!animate) { displayed = target; invalidate(); return }
        animator = ValueAnimator.ofFloat(displayed, target).apply {
            duration = 900
            interpolator = DecelerateInterpolator()
            addUpdateListener { displayed = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = buildShader()

    private fun geometry(): Triple<Float, Float, Float> {
        val stroke = 16 * d
        val r = min(width / 2f, height.toFloat()) - stroke
        return Triple(width / 2f, height - stroke / 2f, r)
    }

    private fun buildShader() {
        if (width == 0) return
        val (cx, cy, _) = geometry()
        // SweepGradient bắt đầu ở góc 0° (hướng 3h); xoay 180° để màu đầu tiên nằm bên trái.
        val positions = FloatArray(colors.size) { 0.5f * it / (colors.size - 1) }
        val stretched = colors + colors.last()
        val pos = positions + 1f
        arcPaint.shader = SweepGradient(cx, cy, stretched, pos).also {
            it.setLocalMatrix(Matrix().apply { setRotate(180f, cx, cy) })
        }
    }

    override fun onDraw(canvas: Canvas) {
        val (cx, cy, r) = geometry()
        arcPaint.strokeWidth = 16 * d
        oval.set(cx - r, cy - r, cx + r, cy + r)
        canvas.drawArc(oval, 180f, 180f, false, arcPaint)

        for (i in 1 until 12) {
            val a = Math.toRadians(180.0 + i * 15.0)
            val tr = r - 26 * d
            canvas.drawCircle(cx + (tr * cos(a)).toFloat(), cy + (tr * sin(a)).toFloat(), 1.4f * d, tickPaint)
        }

        if (!showNeedle) return
        val frac = (displayed - minValue) / (maxValue - minValue)
        val a = Math.toRadians(180.0 + 180.0 * frac)
        val inner = r * 0.5f
        val outer = r + 6 * d
        canvas.drawLine(
            cx + (inner * cos(a)).toFloat(), cy + (inner * sin(a)).toFloat(),
            cx + (outer * cos(a)).toFloat(), cy + (outer * sin(a)).toFloat(), needlePaint,
        )
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }
}
