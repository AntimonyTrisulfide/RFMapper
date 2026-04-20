package com.manit.indoor.rfmapper.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.manit.indoor.rfmapper.core.GridNavigator
import com.manit.indoor.rfmapper.data.GridPoint
import com.manit.indoor.rfmapper.data.RoomMap
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

enum class SignalLayer {
    WIFI,
    LTE,
    NR
}

class GridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var navigator: GridNavigator? = null
    private var roomMap: RoomMap? = null
    private var signalLayer = SignalLayer.WIFI

    private val paintGrid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(155, 165, 170)
        strokeWidth = 2f
    }

    private val paintAxis = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(52, 68, 71)
        strokeWidth = 4f
        style = Paint.Style.STROKE
    }

    private val paintPlotBackground = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(248, 251, 251)
        style = Paint.Style.FILL
    }

    private val paintAxisEmphasis = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(95, 110, 112)
        strokeWidth = 3f
    }

    private val paintUser = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(0, 150, 80)
    }

    private val paintPoint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(25, 75, 180)
    }

    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(50, 50, 50)
        textSize = 28f
    }

    private val paintTickText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(90, 102, 104)
        textSize = 22f
    }

    private val padding = 56f

    init {
        minimumHeight = 320
    }

    fun setData(nav: GridNavigator, map: RoomMap) {
        this.navigator = nav
        this.roomMap = map
        invalidate()
    }

    fun setSignalLayer(layer: SignalLayer) {
        signalLayer = layer
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val nav = navigator ?: return
        val map = roomMap ?: return
        val plotWidth = max(width - padding * 2f, 1f)
        val plotHeight = max(height - padding * 2f, 1f)
        val scale = min(plotWidth / map.width, plotHeight / map.height)
        val originX = padding
        val originY = height - padding
        val roomPixelWidth = map.width * scale
        val roomPixelHeight = map.height * scale

        canvas.drawRect(
            originX,
            originY - roomPixelHeight,
            originX + roomPixelWidth,
            originY,
            paintPlotBackground
        )

        drawHeatmap(canvas, map, originX, originY, scale)

        canvas.drawRect(
            originX,
            originY - roomPixelHeight,
            originX + roomPixelWidth,
            originY,
            paintAxis
        )

        for (i in 0..map.width.toInt()) {
            val x = originX + i * scale
            if (i == 0) {
                canvas.drawLine(x, originY - roomPixelHeight, x, originY, paintAxisEmphasis)
            }
            canvas.drawLine(x, originY - roomPixelHeight, x, originY, paintGrid)
            if (scale >= 30f && i < map.width.toInt()) {
                canvas.drawText(i.toString(), x + 6f, originY + 24f, paintTickText)
            }
        }

        for (j in 0..map.height.toInt()) {
            val y = originY - j * scale
            if (j == 0) {
                canvas.drawLine(originX, y, originX + roomPixelWidth, y, paintAxisEmphasis)
            }
            canvas.drawLine(originX, y, originX + roomPixelWidth, y, paintGrid)
            if (scale >= 30f && j < map.height.toInt()) {
                canvas.drawText(j.toString(), 10f, y - 6f, paintTickText)
            }
        }

        map.points.forEach { point ->
            canvas.drawCircle(
                originX + point.x * scale,
                originY - point.y * scale,
                9f,
                paintPoint
            )
        }

        val (x, y) = nav.getPosition()
        canvas.drawCircle(
            originX + x * scale,
            originY - y * scale,
            18f,
            paintUser
        )

        canvas.drawText("${map.roomName}: ${map.width}m x ${map.height}m", padding, 36f, paintText)
        canvas.drawText(signalLayer.name, width - 120f, 36f, paintText)
    }

    private fun drawHeatmap(
        canvas: Canvas,
        map: RoomMap,
        originX: Float,
        originY: Float,
        scale: Float
    ) {
        val cells = linkedMapOf<Pair<Int, Int>, MutableList<Int>>()

        map.points.forEach { point ->
            val value = point.valueFor(signalLayer) ?: return@forEach
            val cellX = floor(point.x).toInt().coerceIn(0, max(map.width.toInt() - 1, 0))
            val cellY = floor(point.y).toInt().coerceIn(0, max(map.height.toInt() - 1, 0))
            cells.getOrPut(Pair(cellX, cellY)) { mutableListOf() }.add(value)
        }

        cells.forEach { (cell, values) ->
            val average = values.average().toInt()
            val paint = Paint().apply {
                color = colorForSignal(average, signalLayer)
                style = Paint.Style.FILL
            }
            val left = originX + cell.first * scale
            val top = originY - (cell.second + 1) * scale
            canvas.drawRect(left, top, left + scale, top + scale, paint)
        }
    }

    private fun GridPoint.valueFor(layer: SignalLayer): Int? {
        return when (layer) {
            SignalLayer.WIFI -> wifiRssi
            SignalLayer.LTE -> lteRsrp
            SignalLayer.NR -> nrRsrp
        }
    }

    private fun colorForSignal(value: Int, layer: SignalLayer): Int {
        val normalized = when (layer) {
            SignalLayer.WIFI -> normalize(value, -90, -45)
            SignalLayer.LTE,
            SignalLayer.NR -> normalize(value, -125, -75)
        }

        val red: Int
        val green: Int
        if (normalized < 0.5f) {
            red = 220
            green = (normalized * 2f * 180f).toInt()
        } else {
            red = ((1f - normalized) * 2f * 220f).toInt()
            green = 180
        }

        return Color.argb(150, red, green, 30)
    }

    private fun normalize(value: Int, minValue: Int, maxValue: Int): Float {
        return ((value - minValue).toFloat() / (maxValue - minValue).toFloat())
            .coerceIn(0f, 1f)
    }

}
