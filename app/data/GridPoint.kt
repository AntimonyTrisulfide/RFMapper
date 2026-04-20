package com.rfmapper.data

data class GridPoint(
    val x: Float,
    val y: Float,
    val wifiRssi: Int?,
    val lteRsrp: Int?,
    val nrRsrp: Int?
)