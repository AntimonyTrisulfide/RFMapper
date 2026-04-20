package com.manit.indoor.rfmapper.sensor

import android.content.Context
import android.net.wifi.WifiManager

class WifiScanner(private val context: Context) {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun getRssi(): Int? {
        return try {
            val info = wifiManager.connectionInfo
            info.rssi
        } catch (e: Exception) {
            null
        }
    }
}
