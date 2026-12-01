package com.qiblafinder.app.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.qiblafinder.app.domain.geo.QiblaCalculator
import com.qiblafinder.app.domain.map.MapOrientationController
import com.qiblafinder.app.domain.model.CompassReading
import com.qiblafinder.app.domain.model.SensorAccuracyStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Provides tilt-compensated, screen-rotation-aware magnetic heading using
 * TYPE_ROTATION_VECTOR (fused accel + mag + gyro) with automatic fallback
 * to TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD.
 */
class CompassSensorManager(private val context: Context) {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager =
        context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

    fun observeCompass(): Flow<CompassReading> = callbackFlow {
        val rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val useRotationVector = rotationVectorSensor != null
        val hasFallback = accelerometerSensor != null && magnetometerSensor != null

        if (!useRotationVector && !hasFallback) {
            trySend(
                CompassReading(
                    magneticHeadingDegrees = 0.0,
                    accuracyStatus = SensorAccuracyStatus.NO_COMPASS_SENSOR,
                    isUsingRotationVector = false,
                    hasSensorData = false
                )
            )
            awaitClose { }
            return@callbackFlow
        }

        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false
        var smoothedHeading: Double? = null
        var currentAccuracy = SensorAccuracyStatus.HIGH

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                var computedHeading: Double? = null

                if (useRotationVector && event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    computedHeading = extractHeadingFromMatrix(rotationMatrix, remappedMatrix, orientationAngles)
                } else if (!useRotationVector) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasGeomagnetic = true
                        }
                    }
                    if (hasGravity && hasGeomagnetic) {
                        val success = SensorManager.getRotationMatrix(
                            rotationMatrix,
                            null,
                            gravity,
                            geomagnetic
                        )
                        if (success) {
                            computedHeading = extractHeadingFromMatrix(
                                rotationMatrix,
                                remappedMatrix,
                                orientationAngles
                            )
                        }
                    }
                }

                if (computedHeading != null) {
                    val nextHeading = if (smoothedHeading == null) {
                        computedHeading
                    } else {
                        MapOrientationController.smoothAngle(
                            currentDegrees = smoothedHeading!!,
                            targetDegrees = computedHeading,
                            alpha = 0.22
                        )
                    }
                    smoothedHeading = nextHeading

                    trySend(
                        CompassReading(
                            magneticHeadingDegrees = nextHeading,
                            accuracyStatus = currentAccuracy,
                            isUsingRotationVector = useRotationVector,
                            hasSensorData = true
                        )
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                // Only magnetometer or rotation vector accuracy reflects magnetic interference
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD ||
                    sensor.type == Sensor.TYPE_ROTATION_VECTOR
                ) {
                    currentAccuracy = when (accuracy) {
                        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> SensorAccuracyStatus.HIGH
                        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> SensorAccuracyStatus.MEDIUM
                        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> SensorAccuracyStatus.LOW_NEEDS_CALIBRATION
                        SensorManager.SENSOR_STATUS_UNRELIABLE -> SensorAccuracyStatus.LOW_NEEDS_CALIBRATION
                        else -> SensorAccuracyStatus.MEDIUM
                    }
                    smoothedHeading?.let { heading ->
                        trySend(
                            CompassReading(
                                magneticHeadingDegrees = heading,
                                accuracyStatus = currentAccuracy,
                                isUsingRotationVector = useRotationVector,
                                hasSensorData = true
                            )
                        )
                    }
                }
            }
        }

        if (useRotationVector) {
            sensorManager.registerListener(
                listener,
                rotationVectorSensor,
                SensorManager.SENSOR_DELAY_UI
            )
        } else {
            sensorManager.registerListener(
                listener,
                accelerometerSensor,
                SensorManager.SENSOR_DELAY_UI
            )
            sensorManager.registerListener(
                listener,
                magnetometerSensor,
                SensorManager.SENSOR_DELAY_UI
            )
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    private fun extractHeadingFromMatrix(
        rotationMatrix: FloatArray,
        remappedMatrix: FloatArray,
        orientationAngles: FloatArray
    ): Double {
        val displayRotation = displayManager.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
            ?: Surface.ROTATION_0

        val (axisX, axisY) = when (displayRotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }

        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientationAngles)

        val azimuthRadians = orientationAngles[0].toDouble()
        return QiblaCalculator.normalizeAngle(Math.toDegrees(azimuthRadians))
    }
}
