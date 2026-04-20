package com.manit.indoor.rfmapper.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class HeadingReading(
    val adjustedHeadingDegrees: Float,
    val rawHeadingDegrees: Float,
    val offsetDegrees: Float,
    val accuracy: Int
)

class HeadingTracker(
    context: Context,
    private val onHeadingChanged: (HeadingReading) -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private val headingWindow = ArrayDeque<Float>()
    private var gravityValues: FloatArray? = null
    private var magneticValues: FloatArray? = null
    private var smoothedHeading: Float? = null
    private var headingOffsetDegrees = 0f
    private var lastAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

    val isAvailable: Boolean
        get() = rotationSensor != null || (accelerometer != null && magnetometer != null)

    var headingDegrees: Float? = null
        private set

    var rawHeadingDegrees: Float? = null
        private set

    fun start() {
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        } ?: run {
            accelerometer?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
            magnetometer?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    fun calibrateCurrentHeadingAsNorth() {
        val currentRaw = rawHeadingDegrees ?: return
        headingOffsetDegrees = currentRaw
        emitReading()
    }

    fun adjustHeadingOffset(deltaDegrees: Float) {
        headingOffsetDegrees = normalizeDegrees(headingOffsetDegrees + deltaDegrees)
        emitReading()
    }

    fun clearCalibration() {
        headingOffsetDegrees = 0f
        emitReading()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                updateHeadingFromMatrix()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                gravityValues = event.values.clone()
                updateFallbackHeading()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                magneticValues = event.values.clone()
                updateFallbackHeading()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        lastAccuracy = accuracy
        emitReading()
    }

    private fun updateFallbackHeading() {
        val gravity = gravityValues ?: return
        val magnetic = magneticValues ?: return
        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, magnetic)) {
            updateHeadingFromMatrix()
        }
    }

    private fun updateHeadingFromMatrix() {
        SensorManager.getOrientation(rotationMatrix, orientation)
        val rawHeading = normalizeDegrees(Math.toDegrees(orientation[0].toDouble()).toFloat())
        rawHeadingDegrees = rawHeading
        val filteredWindowHeading = updateWindowAverage(rawHeading)
        val filtered = smoothHeading(filteredWindowHeading)
        headingDegrees = normalizeDegrees(filtered - headingOffsetDegrees)
        emitReading()
    }

    private fun updateWindowAverage(newHeading: Float): Float {
        headingWindow.addLast(newHeading)
        while (headingWindow.size > 7) {
            headingWindow.removeFirst()
        }

        var sumX = 0.0
        var sumY = 0.0
        headingWindow.forEach { heading ->
            val radians = Math.toRadians(heading.toDouble())
            sumX += cos(radians)
            sumY += sin(radians)
        }

        return normalizeDegrees(Math.toDegrees(atan2(sumY, sumX)).toFloat())
    }

    private fun smoothHeading(newHeading: Float): Float {
        val previous = smoothedHeading
        if (previous == null) {
            smoothedHeading = newHeading
            return newHeading
        }

        val delta = smallestAngleDifference(previous, newHeading)
        if (kotlin.math.abs(delta) < 4f) {
            return previous
        }

        val alpha = if (kotlin.math.abs(delta) > 35f) 0.30f else 0.12f
        val previousRadians = Math.toRadians(previous.toDouble())
        val newRadians = Math.toRadians(newHeading.toDouble())
        val x = (1f - alpha) * cos(previousRadians) + alpha * cos(newRadians)
        val y = (1f - alpha) * sin(previousRadians) + alpha * sin(newRadians)
        val filtered = normalizeDegrees(Math.toDegrees(atan2(y, x)).toFloat())
        smoothedHeading = filtered
        return filtered
    }

    private fun emitReading() {
        val adjusted = headingDegrees ?: return
        val raw = rawHeadingDegrees ?: adjusted
        onHeadingChanged(
            HeadingReading(
                adjustedHeadingDegrees = adjusted,
                rawHeadingDegrees = raw,
                offsetDegrees = headingOffsetDegrees,
                accuracy = lastAccuracy
            )
        )
    }

    private fun smallestAngleDifference(from: Float, to: Float): Float {
        var diff = normalizeDegrees(to) - normalizeDegrees(from)
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    private fun normalizeDegrees(value: Float): Float {
        return ((value % 360f) + 360f) % 360f
    }
}
