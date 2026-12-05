package com.nnok.magic8ball

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.sqrt

/**
 * Calls [onShake] when the phone is shaken hard enough. Uses the accelerometer,
 * which needs no permission.
 */
class ShakeDetector(private val onShake: () -> Unit) : SensorEventListener {

    private var lastShake = 0L

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        if (gForce < THRESHOLD_G) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastShake < COOLDOWN_MS) return
        lastShake = now
        onShake()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val THRESHOLD_G = 2.4f
        private const val COOLDOWN_MS = 1500L
    }
}
