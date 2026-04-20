package com.rfmapper.core

class GridNavigator(
    private val stepLength: Float = 0.7f
) {
    var x = 0f
    var y = 0f

    fun moveUp() { y += stepLength }
    fun moveDown() { y -= stepLength }
    fun moveLeft() { x -= stepLength }
    fun moveRight() { x += stepLength }

    fun setPosition(nx: Float, ny: Float) {
        x = nx
        y = ny
    }

    fun getPosition(): Pair<Float, Float> = Pair(x, y)
}