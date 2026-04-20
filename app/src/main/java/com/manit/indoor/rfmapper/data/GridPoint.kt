package com.manit.indoor.rfmapper.data

data class GridPoint(
    val x: Float,
    val y: Float,
    val direction: String?,
    val stepsUsed: Int?,
    val stepLengthMeters: Float?,
    val headingDegrees: Float?,
    val source: String,
    val wifiRssi: Int?,
    val lteRsrp: Int?,
    val nrRsrp: Int?,
    val timestampMillis: Long = System.currentTimeMillis()
)
