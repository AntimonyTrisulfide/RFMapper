package com.manit.indoor.rfmapper.data

data class SignalSnapshot(
    val wifiRssi: Int?,
    val lteRsrp: Int?,
    val nrRsrp: Int?
)
