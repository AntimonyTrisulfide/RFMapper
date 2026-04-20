package com.rfmapper.data

data class RoomMap(
    val roomName: String,
    val width: Float,
    val height: Float,
    val points: MutableList<GridPoint> = mutableListOf()
)