package com.example.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.CarSpec
import com.example.model.ControlMode
import com.example.model.HudState
import com.example.model.TrackSpec

@Composable
fun DrivingSurfaceView(
    engine: DrivingEngine,
    carSpec: CarSpec,
    track: TrackSpec,
    controlMode: ControlMode,
    onHudUpdate: (HudState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val glSurfaceView = remember(engine) {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            setRenderer(DrivingRenderer(engine, carSpec, track, onHudUpdate))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    // Lifecycle management for GLSurfaceView
    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.onPause()
        }
    }

    // Optional zero-permission Accelerometer Tilt Steering
    DisposableEffect(controlMode, engine) {
        if (controlMode != ControlMode.TILT) {
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Tilt left/right maps -x axis to steering (-1..1)
                val rawTilt = -event.values[0] / 4.2f
                val deadzone = if (kotlin.math.abs(rawTilt) < 0.08f) 0f else rawTilt
                engine.steerInput = deadzone.coerceIn(-1f, 1f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensorManager != null && accel != null) {
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
            engine.steerInput = 0f
        }
    }

    AndroidView(
        factory = { glSurfaceView },
        modifier = modifier,
    )
}
