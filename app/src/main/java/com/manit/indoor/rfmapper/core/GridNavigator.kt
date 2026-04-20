package com.manit.indoor.rfmapper.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.cos
import kotlin.math.sin

class GridNavigator {
    var x = 0f
        private set
    var y = 0f
        private set

    var roomWidth = 10f
        private set
    var roomHeight = 10f
        private set

    fun setRoomSize(width: Float, height: Float) {
        roomWidth = max(width, 0.1f)
        roomHeight = max(height, 0.1f)
        setPosition(x, y)
    }

    fun moveUp(stepLength: Float) = setPosition(x, y + stepLength)
    fun moveDown(stepLength: Float) = setPosition(x, y - stepLength)
    fun moveLeft(stepLength: Float) = setPosition(x - stepLength, y)
    fun moveRight(stepLength: Float) = setPosition(x + stepLength, y)

    fun moveByHeading(distanceMeters: Float, headingDegrees: Float) {
        val headingRadians = Math.toRadians(headingDegrees.toDouble())
        val dx = sin(headingRadians).toFloat() * distanceMeters
        val dy = cos(headingRadians).toFloat() * distanceMeters
        setPosition(x + dx, y + dy)
    }

    fun setPosition(nx: Float, ny: Float) {
        x = min(max(nx, 0f), roomWidth)
        y = min(max(ny, 0f), roomHeight)
    }

    fun getPosition(): Pair<Float, Float> = Pair(x, y)
}
