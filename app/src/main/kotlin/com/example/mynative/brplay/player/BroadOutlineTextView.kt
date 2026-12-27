package com.example.mynative.brplay.player

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.res.ResourcesCompat
import com.example.mynative.brplay.R

class BroadOutlineTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var text: CharSequence = ""
        set(value) {
            field = value
            requestLayout()
            invalidate()
        }

    var textSizeSp: Float = 24f
        set(value) {
            field = value
            val px = spToPx(value)
            textPaint.textSize = px
            shadowPaint.textSize = px
            outlinePaint.textSize = px
            requestLayout()
            invalidate()
        }

    var textColor: Int = Color.WHITE
        set(value) {
            field = value
            invalidate()
        }

    var outlineWidthDp: Float = 2f
        set(value) {
            field = value
            val px = dpToPx(value)
            outlinePaint.strokeWidth = px
            val base = dpToPx(2.5f)
            val max = dpToPx(5f)
            val ratio = value / 5f
            shadowPaint.strokeWidth = base + (max - base) * ratio.coerceIn(0f, 1f)
            requestLayout()
            invalidate()
        }

    var outlineColor: Int = Color.BLACK
        set(value) {
            field = value
            invalidate()
        }

    var bgAlpha: Int = 0
        set(value) {
            field = value
            invalidate()
        }
    
    var showOutline: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    var shadowStrength: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    var shadowColor: Int = Color.BLACK
        set(value) {
            field = value
            invalidate()
        }

    private val trebuchetTypeface: Typeface? = try {
        ResourcesCompat.getFont(context, R.font.trebuchet_ms_bold)
    } catch (e: Exception) {
        Typeface.create("sans-serif-medium", Typeface.BOLD)
    }

    private val textPaint: TextPaint = TextPaint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        textSize = spToPx(24f)
        color = Color.WHITE
        typeface = trebuchetTypeface
    }

    private val shadowPaint: TextPaint = TextPaint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        strokeWidth = dpToPx(2.5f)
        textSize = spToPx(24f)
        typeface = trebuchetTypeface
        color = Color.BLACK
    }

    private val outlinePaint: TextPaint = TextPaint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        strokeWidth = dpToPx(2f)
        textSize = spToPx(24f)
        color = Color.BLACK
        typeface = trebuchetTypeface
    }

    private val bgPaint: Paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private fun spToPx(sp: Float): Float {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, context.resources.displayMetrics)
    }

    private fun dpToPx(dp: Float): Float {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, context.resources.displayMetrics)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (text.isEmpty()) {
            setMeasuredDimension(0, 0)
            return
        }
        
        val screenWidth = resources.displayMetrics.widthPixels
        
        val layout: StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, screenWidth)
            .setMaxLines(5)
            .setLineSpacing(0f, 1.0f)
            .setIncludePad(false)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
            
        var maxLineWidth = 0f
        for (i in 0 until layout.lineCount) {
            maxLineWidth = maxOf(maxLineWidth, layout.getLineWidth(i))
        }
        
        val padding = 16f
        val w: Int = (maxLineWidth + padding).toInt()
        val h: Int = (layout.height + padding).toInt()
        
        setMeasuredDimension(
            resolveSize(w.coerceAtMost(MeasureSpec.getSize(widthMeasureSpec)), widthMeasureSpec),
            resolveSize(h, heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (text.isEmpty()) return

        val availableWidth = width.coerceAtLeast(1)

        val textLayout: StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, availableWidth)
            .setMaxLines(5)
            .setLineSpacing(0f, 1.0f)
            .setIncludePad(false)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()

        val textHeight: Float = textLayout.height.toFloat()
        val offsetY: Float = (height.toFloat() - textHeight) / 2f

        var maxLineWidth = 0f
        for (i in 0 until textLayout.lineCount) {
            maxLineWidth = maxOf(maxLineWidth, textLayout.getLineWidth(i))
        }

        val offsetX: Float = (width.toFloat() - maxLineWidth) / 2f

        if (bgAlpha > 0) {
            bgPaint.color = Color.argb(bgAlpha, 0, 0, 0)
            val rect = RectF(
                offsetX - 8f,
                offsetY - 4f,
                offsetX + maxLineWidth + 8f,
                offsetY + textHeight + 4f
            )
            canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
        }

        if (shadowStrength > 0f) {
            val alpha = (shadowColor shr 24) and 0xFF
            if (alpha > 0) {
                shadowPaint.color = Color.argb(alpha, 0, 0, 0)
                
                val shadowLayout = StaticLayout.Builder.obtain(text, 0, text.length, shadowPaint, availableWidth)
                    .setMaxLines(5)
                    .setLineSpacing(0f, 1.0f)
                    .setIncludePad(false)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .build()
                
                canvas.save()
                canvas.translate(offsetX + shadowStrength, offsetY + shadowStrength)
                shadowLayout.draw(canvas)
                canvas.restore()
            }
        }

        if (showOutline) {
            outlinePaint.style = Paint.Style.STROKE
            outlinePaint.color = outlineColor

            canvas.save()
            canvas.translate(offsetX, offsetY)
            val outlineLayout = StaticLayout.Builder.obtain(text, 0, text.length, outlinePaint, availableWidth)
                .setMaxLines(5)
                .setLineSpacing(0f, 1.0f)
                .setIncludePad(false)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build()
            outlineLayout.draw(canvas)
            canvas.restore()
        }

        textPaint.color = textColor
        
        canvas.save()
        canvas.translate(offsetX, offsetY)
        textLayout.draw(canvas)
        canvas.restore()
    }
}