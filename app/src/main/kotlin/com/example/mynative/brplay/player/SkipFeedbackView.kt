package com.example.mynative.brplay.player

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

class SkipFeedbackView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private var arrow1Alpha = 0f
    private var arrow2Alpha = 0f
    private var arrow1Scale = 1f
    private var arrow2Scale = 1f
    private var isRight = true
    private var animationRunning = false

    fun setRight(right: Boolean) {
        isRight = right
    }

    fun startAnimation() {
        if (animationRunning) return
        animationRunning = true

        val a1FadeOut = ObjectAnimator.ofFloat(this, "arrow1Alpha", 1f, 0f).apply {
            duration = 750
            interpolator = LinearInterpolator()
            repeatCount = ObjectAnimator.INFINITE
        }
        val a1ScaleDown = ObjectAnimator.ofFloat(this, "arrow1Scale", 1.1f, 0.6f).apply {
            duration = 750
            interpolator = LinearInterpolator()
            repeatCount = ObjectAnimator.INFINITE
        }

        val a2FadeInOut = ObjectAnimator.ofFloat(this, "arrow2Alpha", 0f, 1f, 0f).apply {
            duration = 750
            interpolator = LinearInterpolator()
            repeatCount = ObjectAnimator.INFINITE
        }
        val a2ScaleUpDown = ObjectAnimator.ofFloat(this, "arrow2Scale", 0.6f, 1.1f, 0.6f).apply {
            duration = 750
            interpolator = LinearInterpolator()
            repeatCount = ObjectAnimator.INFINITE
        }

        AnimatorSet().apply {
            playTogether(a1FadeOut, a1ScaleDown, a2FadeInOut, a2ScaleUpDown)
            start()
        }
    }

    fun stopAnimation() {
        animationRunning = false
        animate().cancel()
        arrow1Alpha = 0f
        arrow2Alpha = 0f
        arrow1Scale = 1f
        arrow2Scale = 1f
        invalidate()
    }

    fun setArrow1Alpha(alpha: Float) { arrow1Alpha = alpha; invalidate() }
    fun setArrow2Alpha(alpha: Float) { arrow2Alpha = alpha; invalidate() }
    fun setArrow1Scale(scale: Float) { arrow1Scale = scale; invalidate() }
    fun setArrow2Scale(scale: Float) { arrow2Scale = scale; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (arrow1Alpha <= 0f && arrow2Alpha <= 0f && !animationRunning) return

        val w = width.toFloat()
        val h = height.toFloat()
        val size = 42f

        arrowPaint.alpha = (arrow1Alpha * 255).toInt().coerceIn(0, 255)
        drawTriangle(canvas, w * 0.35f, h / 2f, size, arrow1Scale, isRight)

        arrowPaint.alpha = (arrow2Alpha * 255).toInt().coerceIn(0, 255)
        drawTriangle(canvas, w * 0.65f, h / 2f, size, arrow2Scale, isRight)
    }

    private fun drawTriangle(canvas: Canvas, cx: Float, cy: Float, size: Float, scale: Float, right: Boolean) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(scale, scale)
        val path = Path()
        if (right) {
            path.moveTo(-size / 2f, -size / 2f)
            path.lineTo(size / 2f, 0f)
            path.lineTo(-size / 2f, size / 2f)
        } else {
            path.moveTo(size / 2f, -size / 2f)
            path.lineTo(-size / 2f, 0f)
            path.lineTo(size / 2f, size / 2f)
        }
        path.close()
        canvas.drawPath(path, arrowPaint)
        canvas.restore()
    }
}