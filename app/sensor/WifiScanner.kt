package com.manit.indoor.rfmapper.sensor

import android.Manifest
import android.content.Context
import android.net.wifi.WifiManager
import androidx.core.app.ActivityCompat
import android.content.pm.PackageManager

class WifiScanner(private val context: Context) {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun getRssi(): Int? {
        return try {
            val info = wifiManager.connectionInfo
            info.rssi   // current connected WiFi RSSI
        } catch (e: Exception) {
            null
        }
    }
}