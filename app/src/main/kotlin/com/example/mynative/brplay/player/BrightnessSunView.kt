package com.example.mynative.brplay.player

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class BrightnessSunView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF9500")
        strokeCap = Paint.Cap.ROUND
    }

    private var brightnessProgress: Float = 0.5f

    fun setBrightness(percent: Int) {
        this.brightnessProgress = (percent.coerceIn(0, 100) / 100f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val size = min(width, height).toFloat()
        if (size <= 0) return

        val scale = size / 32f * 1.3f
        val cx = width / 2f
        val cy = height / 2f

        val currentAlpha = if (brightnessProgress == 0f) (0.3f * 255).toInt() else 255
        paint.alpha = currentAlpha

        val raioNucleoInicial = 3.5f * scale
        val raioNucleoMax = 4.5f * scale
        val espacoFixo = 2.8f * scale
        val comprimentoMin = 1.0f * scale
        val comprimentoMax = 3.0f * scale

        val raioAtual = raioNucleoInicial + brightnessProgress * (raioNucleoMax - raioNucleoInicial)
        val inicioRaio = raioAtual + espacoFixo
        val comprimentoRaio = comprimentoMin + brightnessProgress * (comprimentoMax - comprimentoMin)

        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy, raioAtual, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f * scale

        canvas.drawLine(cx, cy - inicioRaio, cx, cy - inicioRaio - comprimentoRaio, paint)
        canvas.drawLine(cx, cy + inicioRaio, cx, cy + inicioRaio + comprimentoRaio, paint)
        canvas.drawLine(cx - inicioRaio, cy, cx - inicioRaio - comprimentoRaio, cy, paint)
        canvas.drawLine(cx + inicioRaio, cy, cx + inicioRaio + comprimentoRaio, cy, paint)

        val inicioDiag = inicioRaio * 0.707f
        val compDiag = comprimentoRaio * 0.707f
        val totalDiag = inicioDiag + compDiag

        canvas.drawLine(cx - inicioDiag, cy - inicioDiag, cx - totalDiag, cy - totalDiag, paint)
        canvas.drawLine(cx + inicioDiag, cy - inicioDiag, cx + totalDiag, cy - totalDiag, paint)
        canvas.drawLine(cx - inicioDiag, cy + inicioDiag, cx - totalDiag, cy + totalDiag, paint)
        canvas.drawLine(cx + inicioDiag, cy + inicioDiag, cx + totalDiag, cy + totalDiag, paint)
    }
}