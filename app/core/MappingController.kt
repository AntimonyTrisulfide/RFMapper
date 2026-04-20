package com.rfmapper.core

import com.rfmapper.data.*

class MappingController(
    private val navigator: GridNavigator
) {
    val roomMap = RoomMap("Room1", 10f, 10f)

    fun recordPoint(signal: SignalSnapshot) {
        val (x, y) = navigator.getPosition()

        roomMap.points.add(
            GridPoint(
                x = x,
                y = y,
                wifiRssi = signal.wifiRssi,
                lteRsrp = signal.lteRsrp,
                nrRsrp = signal.nrRsrp
            )
        )
    }
}