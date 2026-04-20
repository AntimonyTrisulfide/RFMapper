package com.manit.indoor.rfmapper.data

data class RoomMap(
    var roomName: String,
    var width: Float,
    var height: Float,
    val points: MutableList<GridPoint> = mutableListOf()
)
