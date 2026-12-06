package com.example.protocol

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.sqrt

enum class GyroTargetAxis(val displayName: String, val shortBadge: String) {
    RIGHT_STICK_AIM("Right Stick (Gyro Aim / Look)", "RS AIM"),
    LEFT_STICK_STEER("Left Stick (Gyro Steer / Move)", "LS STEER"),
    ROTARY_TRIM("Rotary Encoder (Tilt Trim / Lean)", "ROTARY")
}

data class GyroscopeTelemetryState(
    val isHardwareAvailable: Boolean = false,
    val sensorName: String = "Gyroscope / Game Rotation Sensor",
    val isEnabled: Boolean = false,
    val targetAxis: GyroTargetAxis = GyroTargetAxis.RIGHT_STICK_AIM,
    val sensitivity: Float = 1.35f, // 0.4f .. 3.0f
    val deadzoneRad: Float = 0.015f,
    val invertX: Boolean = false,
    val invertY: Boolean = false,
    // Live normalized gyro output (-1.0f .. +1.0f) in landscape orientation
    val normX: Float = 0f,
    val normY: Float = 0f,
    // Raw degrees for UI horizon display
    val yawDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f
)

/**
 * Real Android SensorManager Gyroscope & Game Rotation Vector engine running at SENSOR_DELAY_GAME.
 * Converts landscape phone tilt and angular velocity into low-latency controller stick/axis input
 * when enabled, and unregisters hardware listeners immediately when turned off.
 */
class GyroscopeSensorEngine(
    context: Context,
    private val onGyroDeflectionUpdated: (normX: Float, normY: Float, target: GyroTargetAxis) -> Unit
) : SensorEventListener {

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    // Prefer GAME_ROTATION_VECTOR for drift-free absolute tilt + GYROSCOPE for instant micro-aim
    private val rotationSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val gyroSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val accelSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val primarySensor: Sensor? = rotationSensor ?: gyroSensor ?: accelSensor

    private val _state = MutableStateFlow(
        GyroscopeTelemetryState(
            isHardwareAvailable = primarySensor != null,
            sensorName = primarySensor?.name ?: "No Hardware Gyroscope Detected"
        )
    )
    val state: StateFlow<GyroscopeTelemetryState> = _state.asStateFlow()

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private var hasCenterBaseline = false
    private var baselineAzimuth = 0f
    private var baselinePitch = 0f
    private var baselineRoll = 0f

    // Integrated angular position when using raw TYPE_GYROSCOPE fallback
    private var integratedX = 0f
    private var integratedY = 0f
    private var lastGyroTimestampNanos = 0L

    fun setGyroEnabled(enabled: Boolean) {
        if (enabled == _state.value.isEnabled) return
        if (enabled) {
            hasCenterBaseline = false
            integratedX = 0f
            integratedY = 0f
            lastGyroTimestampNanos = 0L

            val sensor = primarySensor
            if (sensor != null && sensorManager != null) {
                sensorManager.registerListener(
                    this,
                    sensor,
                    SensorManager.SENSOR_DELAY_GAME
                )
            }
            _state.value = _state.value.copy(
                isEnabled = true,
                normX = 0f,
                normY = 0f
            )
        } else {
            sensorManager?.unregisterListener(this)
            _state.value = _state.value.copy(
                isEnabled = false,
                normX = 0f,
                normY = 0f,
                yawDeg = 0f,
                pitchDeg = 0f,
                rollDeg = 0f
            )
            onGyroDeflectionUpdated(0f, 0f, _state.value.targetAxis)
        }
    }

    fun recenterGyro() {
        hasCenterBaseline = false
        integratedX = 0f
        integratedY = 0f
        _state.value = _state.value.copy(
            normX = 0f,
            normY = 0f,
            yawDeg = 0f,
            pitchDeg = 0f,
            rollDeg = 0f
        )
        if (_state.value.isEnabled) {
            onGyroDeflectionUpdated(0f, 0f, _state.value.targetAxis)
        }
    }

    fun setTargetAxis(target: GyroTargetAxis) {
        val oldTarget = _state.value.targetAxis
        if (oldTarget != target && _state.value.isEnabled) {
            // Zero out previous axis first
            onGyroDeflectionUpdated(0f, 0f, oldTarget)
        }
        _state.value = _state.value.copy(targetAxis = target)
    }

    fun setSensitivity(newSensitivity: Float) {
        _state.value = _state.value.copy(
            sensitivity = newSensitivity.coerceIn(0.4f, 3.0f)
        )
    }

    fun setInvertAxes(invertX: Boolean, invertY: Boolean) {
        _state.value = _state.value.copy(
            invertX = invertX,
            invertY = invertY
        )
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val ev = event ?: return
        val current = _state.value
        if (!current.isEnabled) return

        when (ev.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR,
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, ev.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)

                val azimuth = orientationAngles[0]
                val pitch = orientationAngles[1]
                val roll = orientationAngles[2]

                if (!hasCenterBaseline) {
                    baselineAzimuth = azimuth
                    baselinePitch = pitch
                    baselineRoll = roll
                    hasCenterBaseline = true
                }

                // In landscape controller grip:
                // Steering / Horizontal Aim (X) comes from pitch/azimuth delta
                // Vertical Aim (Y) comes from roll delta
                val deltaHorizontal = wrapAngleRadians(pitch - baselinePitch) +
                    wrapAngleRadians(azimuth - baselineAzimuth) * 0.45f
                val deltaVertical = wrapAngleRadians(roll - baselineRoll)

                // ~28 degrees (0.49 rad) full deflection at 1.0x sensitivity
                val maxTiltRad = 0.48f / current.sensitivity.coerceAtLeast(0.4f)
                var rawX = (-deltaHorizontal / maxTiltRad).coerceIn(-1f, 1f)
                var rawY = (-deltaVertical / maxTiltRad).coerceIn(-1f, 1f)

                if (current.invertX) rawX = -rawX
                if (current.invertY) rawY = -rawY

                _state.value = current.copy(
                    normX = rawX,
                    normY = rawY,
                    yawDeg = Math.toDegrees((azimuth - baselineAzimuth).toDouble()).toFloat(),
                    pitchDeg = Math.toDegrees(deltaHorizontal.toDouble()).toFloat(),
                    rollDeg = Math.toDegrees(deltaVertical.toDouble()).toFloat()
                )
                onGyroDeflectionUpdated(rawX, rawY, current.targetAxis)
            }

            Sensor.TYPE_GYROSCOPE -> {
                val now = ev.timestamp
                if (lastGyroTimestampNanos != 0L) {
                    val dt = ((now - lastGyroTimestampNanos) * 1e-9f).coerceIn(0f, 0.1f)
                    // Landscape phone axes: ev.values[0] = pitch rate, ev.values[1] = roll rate, ev.values[2] = yaw rate
                    val rateX = -ev.values[0] - ev.values[2] * 0.5f
                    val rateY = ev.values[1]

                    integratedX = (integratedX + rateX * dt * current.sensitivity * 1.6f).coerceIn(-1f, 1f)
                    integratedY = (integratedY + rateY * dt * current.sensitivity * 1.6f).coerceIn(-1f, 1f)

                    // Gentle auto-centering damping
                    integratedX *= 0.985f
                    integratedY *= 0.985f
                }
                lastGyroTimestampNanos = now

                val finalX = if (current.invertX) -integratedX else integratedX
                val finalY = if (current.invertY) -integratedY else integratedY

                _state.value = current.copy(
                    normX = finalX,
                    normY = finalY,
                    pitchDeg = finalX * 30f,
                    rollDeg = finalY * 30f
                )
                onGyroDeflectionUpdated(finalX, finalY, current.targetAxis)
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val ax = ev.values[0]
                val ay = ev.values[1]
                val az = ev.values[2]
                val normG = sqrt(ax * ax + ay * ay + az * az).coerceAtLeast(1f)
                // Landscape tilt from gravity vector
                val tiltX = (ay / normG) * current.sensitivity * 1.5f
                val tiltY = (-ax / normG) * current.sensitivity * 1.5f
                if (!hasCenterBaseline) {
                    baselinePitch = tiltX
                    baselineRoll = tiltY
                    hasCenterBaseline = true
                }
                var rawX = (tiltX - baselinePitch).coerceIn(-1f, 1f)
                var rawY = (tiltY - baselineRoll).coerceIn(-1f, 1f)
                if (current.invertX) rawX = -rawX
                if (current.invertY) rawY = -rawY

                _state.value = current.copy(
                    normX = rawX,
                    normY = rawY,
                    pitchDeg = rawX * 35f,
                    rollDeg = rawY * 35f
                )
                onGyroDeflectionUpdated(rawX, rawY, current.targetAxis)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun wrapAngleRadians(angle: Float): Float {
        return atan2(kotlin.math.sin(angle.toDouble()), kotlin.math.cos(angle.toDouble())).toFloat()
    }

    fun shutdown() {
        sensorManager?.unregisterListener(this)
    }
}
