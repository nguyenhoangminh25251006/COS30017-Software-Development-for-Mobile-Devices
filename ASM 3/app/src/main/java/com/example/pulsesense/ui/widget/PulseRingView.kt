package com.example.pulsesense.ui.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.min

/**
 * Vòng cầu vồng quanh số BPM (frame 11_measure_live).
 *  - SweepGradient xoay chậm tạo cảm giác "đang đo".
 *  - [beat] phóng to nhẹ vòng mỗi nhịp tim → phản hồi trực quan theo thời gian thực.
 *  - [active] = false: vòng xám (mất tín hiệu / chưa đặt ngón tay).
 *
 * Glow vẽ bằng nét rộng + alpha thấp thay vì BlurMaskFilter để giữ hardware
 * acceleration (BlurMaskFilter buộc software layer, tốn CPU khi animate 60 fps).
 */
class PulseRingView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val colors = intArrayOf(
        0xFFF43F5E.toInt(), 0xFFFB923C.toInt(), 0xFFFACC15.toInt(), 0xFF84CC16.toInt(),
        0xFF2DD4BF.toInt(), 0xFF3B82F6.toInt(), 0xFF8B5CF6.toInt(), 0xFFF43F5E.toInt(),
    )
    private val greyColors = intArrayOf(0xFF3A4A4C.toInt(), 0xFF5A6D70.toInt(), 0xFF3A4A4C.toInt())

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF030505.toInt() }
    private val shaderMatrix = Matrix()

    private var rotationDeg = 0f
    private var pulseScale = 1f

    var active: Boolean = true
        set(value) {
            field = value
            updateShaders()
            invalidate()
        }

    private val spin = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 8000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { rotationDeg = it.animatedValue as Float; invalidate() }
    }

    private var pulseAnim: ValueAnimator? = null

    /** Gọi mỗi khi phát hiện một nhịp tim (hoặc mỗi gói dữ liệu có BPM). */
    fun beat() {
        if (!active) return
        pulseAnim?.cancel()
        pulseAnim = ValueAnimator.ofFloat(1.06f, 1f).apply {
            duration = 420
            interpolator = OvershootInterpolator()
            addUpdateListener { pulseScale = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = updateShaders()

    private fun updateShaders() {
        if (width == 0) return
        val cx = width / 2f
        val cy = height / 2f
        val palette = if (active) colors else greyColors
        ringPaint.shader = SweepGradient(cx, cy, palette, null)
        glowPaint.shader = SweepGradient(cx, cy, palette, null)
        haloPaint.shader = RadialGradient(
            cx, cy, min(cx, cy),
            intArrayOf(Color.TRANSPARENT, if (active) 0x332DD4BF else 0x10FFFFFF, Color.TRANSPARENT),
            floatArrayOf(0.55f, 0.8f, 1f), Shader.TileMode.CLAMP,
        )
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(cx, cy) * 0.78f * pulseScale
        val stroke = min(cx, cy) * 0.11f

        canvas.drawCircle(cx, cy, min(cx, cy), haloPaint)

        shaderMatrix.setRotate(rotationDeg, cx, cy)
        ringPaint.shader?.setLocalMatrix(shaderMatrix)
        glowPaint.shader?.setLocalMatrix(shaderMatrix)

        glowPaint.strokeWidth = stroke * 2.4f
        glowPaint.alpha = if (active) 70 else 25
        canvas.drawCircle(cx, cy, radius, glowPaint)

        ringPaint.strokeWidth = stroke
        canvas.drawCircle(cx, cy, radius, ringPaint)
        canvas.drawCircle(cx, cy, radius - stroke / 2f - 2f, innerPaint)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        spin.start()
    }

    override fun onDetachedFromWindow() {
        // Dừng animator khi view rời màn hình để không tiêu tốn CPU/pin chạy nền.
        spin.cancel()
        pulseAnim?.cancel()
        super.onDetachedFromWindow()
    }
}
