package com.dor2500.jerusalemweather.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext

/**
 * Observes device tilt via rotation/accelerometer sensors and returns smoothed
 * normalized parallax offsets in [-1f, 1f] for atmospheric depth.
 */
@Composable
fun rememberGyroParallax(): State<Offset> {
    val context = LocalContext.current
    var targetX by remember { mutableFloatStateOf(0f) }
    var targetY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_GAME_ROTATION_VECTOR -> {
                        // values[0] = pitch, values[1] = roll
                        targetX = (event.values.getOrElse(1) { 0f } * 2.2f).coerceIn(-1f, 1f)
                        targetY = (event.values.getOrElse(0) { 0f } * 2.2f).coerceIn(-1f, 1f)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        targetX = (-event.values.getOrElse(0) { 0f } / 6f).coerceIn(-1f, 1f)
                        targetY = ((event.values.getOrElse(1) { 0f } - 4f) / 6f).coerceIn(-1f, 1f)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (sensor != null) {
            sensorManager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    val smoothX by animateFloatAsState(
        targetValue = targetX,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "parallaxX"
    )
    val smoothY by animateFloatAsState(
        targetValue = targetY,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "parallaxY"
    )

    return remember {
        derivedStateOf { Offset(smoothX, smoothY) }
    }
}
