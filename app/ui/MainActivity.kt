package com.rfmapper.ui

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.rfmapper.R
import com.rfmapper.core.*
import com.rfmapper.data.SignalSnapshot

class MainActivity : AppCompatActivity() {

    private lateinit var navigator: GridNavigator
    private lateinit var controller: MappingController

    private lateinit var wifiScanner: WifiScanner
    private lateinit var cellularScanner: CellularScanner
    private lateinit var gridView: GridView

    wifiScanner = WifiScanner(this)
    cellularScanner = CellularScanner(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        requestPermissions()

        super.onCreate(savedInstanceState)

        navigator = GridNavigator()
        controller = MappingController(navigator)

        setContentView(R.layout.activity_main)

        gridView = findViewById(R.id.gridView)

        findViewById<Button>(R.id.btnUp).setOnClickListener {
            navigator.moveUp()
            gridView.invalidate()
        }

        findViewById<Button>(R.id.btnDown).setOnClickListener {
            navigator.moveDown()
            gridView.invalidate()
        }

        findViewById<Button>(R.id.btnLeft).setOnClickListener {
            navigator.moveLeft()
            gridView.invalidate()
        }

        findViewById<Button>(R.id.btnRight).setOnClickListener {
            navigator.moveRight()
            gridView.invalidate()
        }

        findViewById<Button>(R.id.btnExport).setOnClickListener {
            JsonExporter.export(this, controller.roomMap)
        }

        findViewById<Button>(R.id.btnRecord).setOnClickListener {

            btnRecord.setOnClickListener {

                val wifi = wifiScanner.getRssi()
                val (lte, nr) = cellularScanner.getSignal()

                val signal = SignalSnapshot(
                    wifiRssi = wifi,
                    lteRsrp = lte,
                    nrRsrp = nr
                )

                controller.recordPoint(signal)
            }
        }
    }
}

private fun requestPermissions() {
    ActivityCompat.requestPermissions(
        this,
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.READ_PHONE_STATE
        ),
        1001
    )
}