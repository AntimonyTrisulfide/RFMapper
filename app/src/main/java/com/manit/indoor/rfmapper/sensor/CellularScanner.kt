package com.manit.indoor.rfmapper.sensor

import android.Manifest
import android.content.Context
import android.telephony.*
import androidx.core.app.ActivityCompat
import android.content.pm.PackageManager

class CellularScanner(private val context: Context) {

    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    fun getSignal(): Pair<Int?, Int?> {
        var lte: Int? = null
        var nr: Int? = null

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Pair(null, null)
        }

        val cells = telephonyManager.allCellInfo

        cells?.forEach { cell ->
            when (cell) {
                is CellInfoLte -> {
                    lte = cell.cellSignalStrength.rsrp
                }
                is CellInfoNr -> {
                    val ss = cell.cellSignalStrength as CellSignalStrengthNr
                    nr = ss.ssRsrp
                }
            }
        }

        return Pair(lte, nr)
    }
}
