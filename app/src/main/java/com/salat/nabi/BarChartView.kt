package com.salat.nabi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.google.android.material.color.MaterialColors

/** Minimal bar chart. Index 0 is the oldest value and is drawn on the right (RTL). */
class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var values: List<Int> = emptyList()
    private var labels: List<String> = emptyList()
    private var valueTexts: List<String> = emptyList()

    private val density = resources.displayMetrics.density
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 11f * density
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 11f * density
        isFakeBoldText = true
    }
    private val basePaint = Paint().apply { strokeWidth = density }
    private val rect = RectF()

    private val primary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary)
    private val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface)

    init {
        labelPaint.color = onSurface
        valuePaint.color = onSurface
        basePaint.color = (onSurface and 0x00FFFFFF) or 0x33000000
    }

    fun setData(values: List<Int>, labels: List<String>, valueTexts: List<String>) {
        this.values = values
        this.labels = labels
        this.valueTexts = valueTexts
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = (210 * density).toInt()
        setMeasuredDimension(getDefaultSize(suggestedMinimumWidth, widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val n = values.size
        if (n == 0) return
        val w = width.toFloat()
        val labelH = 24 * density
        val topPad = 20 * density
        val chartH = height - labelH - topPad
        val maxV = (values.maxOrNull() ?: 0).coerceAtLeast(1)
        val slot = w / n
        val barW = slot * if (n <= 7) 0.55f else 0.65f
        val showAll = n <= 7

        canvas.drawLine(0f, topPad + chartH, w, topPad + chartH, basePaint)

        for (i in 0 until n) {
            val cx = w - slot * (i + 0.5f)
            val v = values[i]
            val barH = if (v == 0) 2 * density else v.toFloat() / maxV * chartH
            val isToday = i == n - 1
            barPaint.color = primary
            barPaint.alpha = if (isToday) 255 else 150
            rect.set(cx - barW / 2, topPad + chartH - barH, cx + barW / 2, topPad + chartH)
            canvas.drawRoundRect(rect, 4 * density, 4 * density, barPaint)

            if (v > 0 && showAll) {
                canvas.drawText(valueTexts[i], cx, rect.top - 4 * density, valuePaint)
            }
            if (showAll || i % 5 == 0 || isToday) {
                canvas.drawText(labels[i], cx, height - 6 * density, labelPaint)
            }
        }
    }
}
