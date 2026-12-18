package com.equilux.core.data.health

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.equilux.core.domain.data.StepDayAggregate
import com.equilux.core.domain.data.StepSensorBaseline
import com.equilux.core.domain.data.StepSensorCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import kotlin.coroutines.resume

class StepSensorFallback(
    private val context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mutex = Mutex()

    suspend fun readSteps(): StepDayAggregate? =
        withContext(Dispatchers.IO) {
            val granted = context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return@withContext null
            val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
                ?: return@withContext null
            val sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return@withContext null
            val raw = readRawValue(manager, sensor) ?: return@withContext null
            mutex.withLock {
                val bootId = Settings.Global
                    .getInt(
                        context.contentResolver,
                        Settings.Global.BOOT_COUNT,
                        -1,
                    ).toString()
                val previous = readPrevious()
                val next = StepSensorCalculator.next(previous, bootId, raw)
                prefs
                    .edit()
                    .putString(KEY_BOOT, next.bootId)
                    .putLong(KEY_BASE, next.baseline)
                    .putLong(KEY_LAST, next.lastValue)
                    .apply()
                val steps = next.stepsSinceBoot()
                StepDayAggregate(
                    localDate = LocalDate.now(),
                    steps = steps,
                    distanceMeters = steps * METERS_PER_STEP,
                    activeKcal = steps * KCAL_PER_STEP,
                )
            }
        }

    private fun readPrevious(): StepSensorBaseline? {
        if (!prefs.contains(KEY_BOOT)) return null
        return StepSensorBaseline(
            bootId = prefs.getString(KEY_BOOT, "").orEmpty(),
            baseline = prefs.getLong(KEY_BASE, 0L),
            lastValue = prefs.getLong(KEY_LAST, 0L),
        )
    }

    private suspend fun readRawValue(
        manager: SensorManager,
        sensor: Sensor,
    ): Long? =
        withTimeoutOrNull(SENSOR_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val handler = Handler(Looper.getMainLooper())
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        manager.unregisterListener(this)
                        val raw = event.values.firstOrNull()?.toLong()
                        if (continuation.isActive && raw != null) continuation.resume(raw)
                    }

                    override fun onAccuracyChanged(
                        sensor: Sensor?,
                        accuracy: Int,
                    ) = Unit
                }
                continuation.invokeOnCancellation { manager.unregisterListener(listener) }
                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, 0, handler)
            }
        }

    private companion object {
        const val PREFS_NAME = "equilux_step_sensor"
        const val KEY_BOOT = "boot_id"
        const val KEY_BASE = "baseline"
        const val KEY_LAST = "last_value"
        const val SENSOR_TIMEOUT_MS = 2500L
        const val METERS_PER_STEP = 0.762
        const val KCAL_PER_STEP = 0.04
    }
}
