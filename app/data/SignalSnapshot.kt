package com.rfmapper.data

data class SignalSnapshot(
    val wifiRssi: Int?,
    val lteRsrp: Int?,
    val nrRsrp: Int?
)