package com.example.mynative.brplay.player

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class VolumeLevelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val speakerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val mutePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private var displayPercent = 50f
    private var w1Opacity = 0f; private var w2Opacity = 0f; private var w3Opacity = 0f
    private var w1Tx = 0f; private var w2Tx = 0f; private var w3Tx = 0f
    private var w1Sc = 1f; private var w2Sc = 1f; private var w3Sc = 1f
    private var isMuted = false
    private var speakerAlpha = 1f

    fun setVolume(p: Int) {
        displayPercent = p.coerceIn(0, 100).toFloat()
        updateStates()
        invalidate()
    }

    private fun updateStates() {
        isMuted = displayPercent == 0f
        speakerAlpha = if (isMuted) 0.28f else 1f

        if (isMuted) {
            w1Opacity = 0f; w2Opacity = 0f; w3Opacity = 0f
            return
        }

        val progress = (displayPercent / 100f) * 3f

        w1Opacity = (progress / 0.5f).coerceIn(0f, 1f)
        if (progress <= 1f) {
            w1Tx = 0f
            w1Sc = 1f
        } else {
            val factor = (progress - 1f) / 2f
            w1Tx = factor * -3.7f
            w1Sc = 1f - (factor * 0.25f)
        }

        if (progress <= 1f) {
            w2Opacity = 0f; w2Tx = 0f; w2Sc = 1f
        } else if (progress <= 2f) {
            val factor = progress - 1f
            w2Opacity = factor; w2Tx = 0f; w2Sc = 1f
        } else {
            val factor = progress - 2f
            w2Opacity = 1f
            w2Tx = factor * -1.5f
            w2Sc = 1f - (factor * 0.12f)
        }

        if (progress <= 2f) {
            w3Opacity = 0f; w3Tx = 0f; w3Sc = 1f
        } else {
            val factor = progress - 2f
            w3Opacity = factor; w3Tx = 0f; w3Sc = 1f
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = min(width, height) / 54f
        if (s <= 0) return

        val c = if (isMuted) Color.argb((speakerAlpha * 71).toInt(), 255, 255, 255)
                else Color.parseColor("#0076FF")

        speakerPaint.color = c
        wavePaint.color = c
        wavePaint.strokeWidth = 2.5f * s
        mutePaint.color = Color.argb(71, 255, 255, 255)
        mutePaint.strokeWidth = 3.5f * s

        val sp = Path().apply {
            moveTo(8f*s, 17.5f*s); rLineTo(0f, 13f*s); rLineTo(7.5f*s, 0f)
            rLineTo(7.8f*s, 7f*s); rLineTo(1.7f*s, 0f); rLineTo(0f, -27f*s)
            rLineTo(-1.7f*s, 0f); rLineTo(-7.8f*s, 7f*s); rLineTo(-7.5f*s, 0f); close()
        }
        canvas.drawPath(sp, speakerPaint)

        if (isMuted) {
            canvas.drawLine(5f*s, 15f*s, 28f*s, 37f*s, mutePaint)
            return
        }

        val bx = 30f * s
        val by = 24f * s

        if (w1Opacity > 0f) {
            wavePaint.alpha = (w1Opacity * 255).toInt()
            drawWave(canvas, bx, by, 7f*s, w1Tx*s, w1Sc)
        }

        if (w2Opacity > 0f) {
            wavePaint.alpha = (w2Opacity * 255).toInt()
            drawWave(canvas, bx, by, 12f*s, w2Tx*s, w2Sc)
        }

        if (w3Opacity > 0f) {
            wavePaint.alpha = (w3Opacity * 255).toInt()
            drawWave(canvas, bx, by, 17f*s, w3Tx*s, w3Sc)
        }
    }

    private fun drawWave(canvas: Canvas, cx: Float, cy: Float, radius: Float, tx: Float, sc: Float) {
        canvas.save()
        canvas.translate(cx + tx, cy)
        canvas.scale(sc, sc)
        val rect = RectF(-radius, -radius, radius, radius)
        canvas.drawArc(rect, -60f, 120f, false, wavePaint)
        canvas.restore()
    }
}