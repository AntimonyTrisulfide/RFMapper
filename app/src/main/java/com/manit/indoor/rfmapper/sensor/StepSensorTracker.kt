package com.manit.indoor.rfmapper.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class StepSensorTracker(
    context: Context,
    private val onStepsChanged: (Int) -> Unit,
    private val onStepDetected: () -> Unit = {}
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepDetector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

    var pendingSteps = 0
        private set

    val isAvailable: Boolean
        get() = stepDetector != null

    fun start() {
        stepDetector?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    fun consumeSteps(): Int {
        val steps = pendingSteps
        pendingSteps = 0
        onStepsChanged(pendingSteps)
        return steps
    }

    fun consumeSingleStep(): Int {
        if (pendingSteps <= 0) {
            return 0
        }
        pendingSteps -= 1
        onStepsChanged(pendingSteps)
        return 1
    }

    fun reset() {
        pendingSteps = 0
        onStepsChanged(pendingSteps)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_STEP_DETECTOR) {
            pendingSteps += event.values.firstOrNull()?.toInt() ?: 1
            onStepsChanged(pendingSteps)
            onStepDetected()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
