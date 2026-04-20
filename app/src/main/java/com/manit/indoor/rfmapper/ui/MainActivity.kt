package com.manit.indoor.rfmapper.ui

import android.Manifest
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.manit.indoor.rfmapper.R
import com.manit.indoor.rfmapper.core.GridNavigator
import com.manit.indoor.rfmapper.core.MappingController
import com.manit.indoor.rfmapper.data.SignalSnapshot
import com.manit.indoor.rfmapper.sensor.CellularScanner
import com.manit.indoor.rfmapper.sensor.HeadingReading
import com.manit.indoor.rfmapper.sensor.HeadingTracker
import com.manit.indoor.rfmapper.sensor.StepSensorTracker
import com.manit.indoor.rfmapper.sensor.WifiScanner
import com.manit.indoor.rfmapper.utils.JsonExporter

class MainActivity : AppCompatActivity() {

    private enum class TrackingMode {
        FREE,
        LOCKED,
        SNAP
    }

    private lateinit var navigator: GridNavigator
    private lateinit var controller: MappingController
    private lateinit var wifiScanner: WifiScanner
    private lateinit var cellularScanner: CellularScanner
    private lateinit var headingTracker: HeadingTracker
    private lateinit var stepSensorTracker: StepSensorTracker
    private lateinit var gridView: GridView

    private lateinit var statusText: TextView
    private lateinit var pointsText: TextView
    private lateinit var stepsText: TextView
    private lateinit var headingText: TextView
    private lateinit var headingDetailText: TextView
    private lateinit var trackingModeText: TextView
    private lateinit var layerText: TextView
    private lateinit var autoTrackCheck: CheckBox
    private lateinit var autoRecordCheck: CheckBox

    private lateinit var setupPage: View
    private lateinit var mapPage: View
    private lateinit var exportPage: View

    private var trackingMode = TrackingMode.FREE
    private var lockedHeadingDegrees: Float? = null
    private var lastHeadingReading: HeadingReading? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestPermissions()

        navigator = GridNavigator()
        controller = MappingController(navigator)
        wifiScanner = WifiScanner(this)
        cellularScanner = CellularScanner(this)
        headingTracker = HeadingTracker(this) { reading ->
            lastHeadingReading = reading
            if (::headingText.isInitialized) {
                updateHeadingUi(reading)
            }
        }
        stepSensorTracker = StepSensorTracker(
            context = this,
            onStepsChanged = { steps ->
                if (::stepsText.isInitialized) {
                    stepsText.text = "Pending steps: $steps"
                }
            },
            onStepDetected = {
                handleAutoStep()
            }
        )

        setContentView(R.layout.activity_main)
        bindViews()
        bindActions()

        gridView.setData(navigator, controller.roomMap)
        applyRoomSettings()
        showPage(setupPage)
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        headingTracker.start()
        stepSensorTracker.start()
    }

    override fun onPause() {
        stepSensorTracker.stop()
        headingTracker.stop()
        super.onPause()
    }

    private fun bindViews() {
        setupPage = findViewById(R.id.pageSetup)
        mapPage = findViewById(R.id.pageMap)
        exportPage = findViewById(R.id.pageExport)
        gridView = findViewById(R.id.gridView)
        statusText = findViewById(R.id.txtStatus)
        pointsText = findViewById(R.id.txtPoints)
        stepsText = findViewById(R.id.txtSensorSteps)
        headingText = findViewById(R.id.txtHeading)
        headingDetailText = findViewById(R.id.txtHeadingDetail)
        trackingModeText = findViewById(R.id.txtTrackingMode)
        layerText = findViewById(R.id.txtLayer)
        autoTrackCheck = findViewById(R.id.chkAutoTrack)
        autoRecordCheck = findViewById(R.id.chkAutoRecord)
    }

    private fun bindActions() {
        findViewById<Button>(R.id.tabSetup).setOnClickListener { showPage(setupPage) }
        findViewById<Button>(R.id.tabMap).setOnClickListener { showPage(mapPage) }
        findViewById<Button>(R.id.tabExport).setOnClickListener { showPage(exportPage) }

        findViewById<Button>(R.id.btnApplyRoom).setOnClickListener {
            applyRoomSettings()
            showPage(mapPage)
        }

        findViewById<Button>(R.id.btnNorth).setOnClickListener { moveManual("N") }
        findViewById<Button>(R.id.btnSouth).setOnClickListener { moveManual("S") }
        findViewById<Button>(R.id.btnWest).setOnClickListener { moveManual("W") }
        findViewById<Button>(R.id.btnEast).setOnClickListener { moveManual("E") }

        findViewById<Button>(R.id.btnWifiLayer).setOnClickListener { setLayer(SignalLayer.WIFI) }
        findViewById<Button>(R.id.btnLteLayer).setOnClickListener { setLayer(SignalLayer.LTE) }
        findViewById<Button>(R.id.btnNrLayer).setOnClickListener { setLayer(SignalLayer.NR) }
        findViewById<Button>(R.id.btnSetHeading).setOnClickListener {
            headingTracker.calibrateCurrentHeadingAsNorth()
            Toast.makeText(this, "Current facing set as room north", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnHeadingMinus).setOnClickListener {
            headingTracker.adjustHeadingOffset(-5f)
        }
        findViewById<Button>(R.id.btnHeadingPlus).setOnClickListener {
            headingTracker.adjustHeadingOffset(5f)
        }
        findViewById<Button>(R.id.btnClearHeading).setOnClickListener {
            headingTracker.clearCalibration()
        }
        findViewById<Button>(R.id.btnFreeHeading).setOnClickListener {
            trackingMode = TrackingMode.FREE
            lockedHeadingDegrees = null
            refreshHeadingStatus()
        }
        findViewById<Button>(R.id.btnLockHeading).setOnClickListener {
            val currentHeading = headingTracker.headingDegrees
            if (currentHeading != null) {
                lockedHeadingDegrees = currentHeading
                trackingMode = TrackingMode.LOCKED
                refreshHeadingStatus()
                Toast.makeText(this, "Heading locked for straight walk", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<Button>(R.id.btnSnapHeading).setOnClickListener {
            trackingMode = TrackingMode.SNAP
            lockedHeadingDegrees = null
            refreshHeadingStatus()
        }

        findViewById<Button>(R.id.btnRecord).setOnClickListener {
            recordSignalPoint(showToast = true)
        }

        findViewById<Button>(R.id.btnExport).setOnClickListener {
            JsonExporter.export(this, controller.roomMap)
        }

        findViewById<Button>(R.id.btnShareJson).setOnClickListener {
            val file = JsonExporter.exportToFile(this, controller.roomMap)
            JsonExporter.share(this, file)
        }

        findViewById<Button>(R.id.btnResetPosition).setOnClickListener {
            navigator.setPosition(0f, 0f)
            gridView.invalidate()
            updateStatus()
        }

        findViewById<Button>(R.id.btnResetSteps).setOnClickListener {
            stepSensorTracker.reset()
        }
    }

    private fun showPage(page: View) {
        setupPage.visibility = if (page == setupPage) View.VISIBLE else View.GONE
        mapPage.visibility = if (page == mapPage) View.VISIBLE else View.GONE
        exportPage.visibility = if (page == exportPage) View.VISIBLE else View.GONE
    }

    private fun applyRoomSettings() {
        val roomName = findViewById<EditText>(R.id.inputRoomName).text.toString()
        val width = readFloat(R.id.inputRoomWidth, 10f)
        val height = readFloat(R.id.inputRoomHeight, 10f)

        controller.configureRoom(roomName, width, height)
        gridView.invalidate()
        updateStatus()
    }

    private fun moveManual(direction: String) {
        val stepLength = readFloat(R.id.inputStepLength, 0.7f)
        val stepsUsed = stepSensorTracker.consumeSteps().takeIf { it > 0 } ?: 1
        val distance = stepLength * stepsUsed

        when (direction) {
            "N" -> navigator.moveUp(distance)
            "S" -> navigator.moveDown(distance)
            "W" -> navigator.moveLeft(distance)
            "E" -> navigator.moveRight(distance)
        }

        controller.rememberCorrection(direction, stepsUsed, stepLength)
        gridView.invalidate()
        updateStatus()
    }

    private fun handleAutoStep() {
        if (!::autoTrackCheck.isInitialized || !autoTrackCheck.isChecked) {
            return
        }

        val consumedSteps = stepSensorTracker.consumeSingleStep()
        if (consumedSteps == 0) {
            return
        }

        val heading = headingTracker.headingDegrees ?: return
        val stepLength = readFloat(R.id.inputStepLength, 0.7f)
        val effectiveHeading = resolveMovementHeading(heading)
        navigator.moveByHeading(stepLength * consumedSteps, effectiveHeading)
        controller.rememberAutoStep(effectiveHeading, stepLength)

        if (autoRecordCheck.isChecked) {
            recordSignalPoint(showToast = false)
        } else {
            gridView.invalidate()
            updateStatus()
        }
    }

    private fun recordSignalPoint(showToast: Boolean) {
        val wifi = wifiScanner.getRssi()
        val (lte, nr) = cellularScanner.getSignal()

        val signal = SignalSnapshot(
            wifiRssi = wifi,
            lteRsrp = lte,
            nrRsrp = nr
        )

        controller.recordPoint(signal)
        gridView.invalidate()
        updateStatus()

        if (showToast) {
            Toast.makeText(
                this,
                "Recorded WiFi=$wifi LTE=$lte NR=$nr",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setLayer(layer: SignalLayer) {
        gridView.setSignalLayer(layer)
        layerText.text = "Layer: ${layer.name}"
    }

    private fun updateHeadingUi(reading: HeadingReading) {
        headingText.text = "Heading: %.0f deg".format(reading.adjustedHeadingDegrees)
        headingDetailText.text = buildString {
            append("Raw %.0f deg".format(reading.rawHeadingDegrees))
            append(" | Offset %.0f deg".format(reading.offsetDegrees))
            append(" | ")
            append(
                when (reading.accuracy) {
                    android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "High"
                    android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Medium"
                    android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "Low"
                    android.hardware.SensorManager.SENSOR_STATUS_UNRELIABLE -> "Unreliable"
                    else -> "Unknown"
                }
            )
        }
        refreshHeadingStatus()
    }

    private fun refreshHeadingStatus() {
        trackingModeText.text = when (trackingMode) {
            TrackingMode.FREE -> "Tracking: Free heading"
            TrackingMode.LOCKED -> {
                val locked = lockedHeadingDegrees ?: headingTracker.headingDegrees
                "Tracking: Locked %.0f deg".format(locked ?: 0f)
            }
            TrackingMode.SNAP -> {
                val snapped = headingTracker.headingDegrees?.let { snapHeading(it) }
                "Tracking: Corridor snap %.0f deg".format(snapped ?: 0f)
            }
        }
    }

    private fun resolveMovementHeading(currentHeading: Float): Float {
        return when (trackingMode) {
            TrackingMode.FREE -> currentHeading
            TrackingMode.LOCKED -> {
                val locked = lockedHeadingDegrees ?: currentHeading
                lockedHeadingDegrees = locked
                locked
            }
            TrackingMode.SNAP -> snapHeading(currentHeading)
        }
    }

    private fun snapHeading(heading: Float): Float {
        val normalized = ((heading % 360f) + 360f) % 360f
        val snapped = (normalized / 90f).toInt()
        val lower = snapped * 90f
        val upper = ((snapped + 1) % 4) * 90f
        val lowerDiff = angleDistance(normalized, lower)
        val upperDiff = angleDistance(normalized, upper)
        return if (lowerDiff <= upperDiff) lower else upper
    }

    private fun angleDistance(a: Float, b: Float): Float {
        val diff = kotlin.math.abs(a - b)
        return kotlin.math.min(diff, 360f - diff)
    }

    private fun updateStatus() {
        val (x, y) = navigator.getPosition()
        statusText.text = "XY: %.2f m, %.2f m".format(x, y)
        pointsText.text = "Points: ${controller.roomMap.points.size}"
    }

    private fun readFloat(viewId: Int, fallback: Float): Float {
        val value = findViewById<EditText>(viewId).text.toString().toFloatOrNull()
        if (value == null || value <= 0f) {
            return fallback
        }

        return value
    }

    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.ACCESS_WIFI_STATE,
                Manifest.permission.ACTIVITY_RECOGNITION
            ),
            1001
        )
    }
}
