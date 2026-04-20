package com.manit.indoor.rfmapper.core

import com.manit.indoor.rfmapper.data.GridPoint
import com.manit.indoor.rfmapper.data.RoomMap
import com.manit.indoor.rfmapper.data.SignalSnapshot

class MappingController(
    private val navigator: GridNavigator
) {
    val roomMap = RoomMap("Room1", 10f, 10f)
    private var lastDirection: String? = null
    private var lastStepsUsed: Int? = null
    private var lastStepLengthMeters: Float? = null
    private var lastHeadingDegrees: Float? = null
    private var lastSource = "manual"

    fun configureRoom(roomName: String, width: Float, height: Float) {
        roomMap.roomName = roomName.ifBlank { "Room1" }
        roomMap.width = width
        roomMap.height = height
        navigator.setRoomSize(width, height)
    }

    fun rememberCorrection(direction: String, stepsUsed: Int, stepLengthMeters: Float) {
        lastDirection = direction
        lastStepsUsed = stepsUsed
        lastStepLengthMeters = stepLengthMeters
        lastHeadingDegrees = null
        lastSource = "manual"
    }

    fun rememberAutoStep(headingDegrees: Float, stepLengthMeters: Float) {
        lastDirection = headingToDirection(headingDegrees)
        lastStepsUsed = 1
        lastStepLengthMeters = stepLengthMeters
        lastHeadingDegrees = headingDegrees
        lastSource = "auto"
    }

    fun recordPoint(signal: SignalSnapshot) {
        val (x, y) = navigator.getPosition()

        roomMap.points.add(
            GridPoint(
                x = x,
                y = y,
                direction = lastDirection,
                stepsUsed = lastStepsUsed,
                stepLengthMeters = lastStepLengthMeters,
                headingDegrees = lastHeadingDegrees,
                source = lastSource,
                wifiRssi = signal.wifiRssi,
                lteRsrp = signal.lteRsrp,
                nrRsrp = signal.nrRsrp
            )
        )
    }

    private fun headingToDirection(headingDegrees: Float): String {
        val normalized = ((headingDegrees % 360f) + 360f) % 360f
        return when {
            normalized >= 315f || normalized < 45f -> "N"
            normalized < 135f -> "E"
            normalized < 225f -> "S"
            else -> "W"
        }
    }
}
