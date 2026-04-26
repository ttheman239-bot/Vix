package com.vix.stockcorr.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

class ScatterPlotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class Point(val x: Float, val y: Float, val color: Int, val label: String? = null)

    private var points: List<Point> = emptyList()
    private var xMin = -1f
    private var xMax = 1f
    private var yMin = -1f
    private var yMax = 1f
    private var titleText: String = ""
    private var xAxisLabel: String = "x"
    private var yAxisLabel: String = "y"

    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#30363D"); strokeWidth = 2f
    }
    private val zeroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#586069"); strokeWidth = 2f
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1F2933"); strokeWidth = 1f
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8B949E"); textSize = 26f
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E6EDF3"); textSize = 28f; isFakeBoldText = true
    }
    private val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C9D1D9"); textSize = 20f
    }

    fun setData(
        pts: List<Point>,
        xRange: Pair<Float, Float>? = null,
        yRange: Pair<Float, Float>? = null,
        title: String = "",
        xLabel: String = "x",
        yLabel: String = "y"
    ) {
        points = pts
        if (xRange != null) {
            xMin = xRange.first; xMax = xRange.second
        } else if (pts.isNotEmpty()) {
            var lo = pts[0].x; var hi = pts[0].x
            for (p in pts) { if (p.x < lo) lo = p.x; if (p.x > hi) hi = p.x }
            val pad = max((hi - lo) * 0.1f, 0.01f)
            xMin = lo - pad; xMax = hi + pad
        }
        if (yRange != null) {
            yMin = yRange.first; yMax = yRange.second
        } else if (pts.isNotEmpty()) {
            var lo = pts[0].y; var hi = pts[0].y
            for (p in pts) { if (p.y < lo) lo = p.y; if (p.y > hi) hi = p.y }
            val pad = max((hi - lo) * 0.1f, 0.01f)
            yMin = lo - pad; yMax = hi + pad
        }
        if (xMax == xMin) { xMax = xMin + 1f }
        if (yMax == yMin) { yMax = yMin + 1f }
        this.titleText = title
        this.xAxisLabel = xLabel
        this.yAxisLabel = yLabel
        invalidate()
    }

    fun clearData() {
        points = emptyList()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val padL = 90f; val padR = 30f; val padT = 60f; val padB = 80f
        val w = (width - padL - padR).coerceAtLeast(1f)
        val h = (height - padT - padB).coerceAtLeast(1f)
        val left = padL; val top = padT
        val right = padL + w; val bottom = padT + h

        if (titleText.isNotEmpty()) {
            canvas.drawText(titleText, left, top - 18f, titlePaint)
        }

        // Grid + tick labels
        val ticks = 5
        for (i in 0..ticks) {
            val xPx = left + w * i / ticks
            canvas.drawLine(xPx, top, xPx, bottom, gridPaint)
            val xv = xMin + (xMax - xMin) * i / ticks
            canvas.drawText("%.2f".format(xv), xPx - 28f, bottom + 32f, textPaint)

            val yPx = bottom - h * i / ticks
            canvas.drawLine(left, yPx, right, yPx, gridPaint)
            val yv = yMin + (yMax - yMin) * i / ticks
            canvas.drawText("%.2f".format(yv), 6f, yPx + 8f, textPaint)
        }

        // Axes
        canvas.drawLine(left, top, left, bottom, axisPaint)
        canvas.drawLine(left, bottom, right, bottom, axisPaint)

        // Zero reference lines (if origin is in the visible window)
        if (xMin < 0f && xMax > 0f) {
            val zx = left + (0f - xMin) / (xMax - xMin) * w
            canvas.drawLine(zx, top, zx, bottom, zeroPaint)
        }
        if (yMin < 0f && yMax > 0f) {
            val zy = bottom - (0f - yMin) / (yMax - yMin) * h
            canvas.drawLine(left, zy, right, zy, zeroPaint)
        }

        // Axis labels
        canvas.drawText(xAxisLabel, (left + right) / 2f - 60f, bottom + 64f, textPaint)
        canvas.save()
        canvas.rotate(-90f, 26f, (top + bottom) / 2f)
        canvas.drawText(yAxisLabel, 26f - 30f, (top + bottom) / 2f + 8f, textPaint)
        canvas.restore()

        // Points
        for (p in points) {
            val x = left + (p.x - xMin) / (xMax - xMin) * w
            val y = bottom - (p.y - yMin) / (yMax - yMin) * h
            if (x < left - 4f || x > right + 4f || y < top - 4f || y > bottom + 4f) continue
            pointPaint.color = p.color
            canvas.drawCircle(x, y, 9f, pointPaint)
            val lbl = p.label
            if (lbl != null) canvas.drawText(lbl, x + 12f, y - 6f, labelPaint)
        }
    }
}
