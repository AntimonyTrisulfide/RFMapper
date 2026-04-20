package com.manit.indoor.rfmapper.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.manit.indoor.rfmapper.core.GridNavigator

class GridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var navigator: GridNavigator? = null

    private val paintGrid = Paint().apply {
        color = Color.GRAY
        strokeWidth = 1f
    }

    private val paintUser = Paint().apply {
        color = Color.GREEN
    }

    private val cellSize = 100f // pixels

    fun setNavigator(nav: GridNavigator) {
        this.navigator = nav
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val widthCells = width / cellSize
        val heightCells = height / cellSize

        // Draw grid
        for (i in 0..widthCells.toInt()) {
            canvas.drawLine(i * cellSize, 0f, i * cellSize, height.toFloat(), paintGrid)
        }

        for (j in 0..heightCells.toInt()) {
            canvas.drawLine(0f, j * cellSize, width.toFloat(), j * cellSize, paintGrid)
        }

        // Draw user position
        navigator?.let { nav ->
            val (x, y) = nav.getPosition()
            canvas.drawCircle(
                x * cellSize,
                y * cellSize,
                20f,
                paintUser
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
            val gx = event.x / cellSize
            val gy = event.y / cellSize

            navigator?.setPosition(gx, gy)
            invalidate()
            return true
        }
        return super.onTouchEvent(event)
    }
}
