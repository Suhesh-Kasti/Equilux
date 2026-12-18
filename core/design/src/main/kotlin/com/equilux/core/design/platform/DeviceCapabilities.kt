package com.equilux.core.design.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Immutable
data class DeviceCapabilities(
    val batterySaver: Boolean = false,
    val thermalModerateOrWorse: Boolean = false,
    val lowRam: Boolean = false,
    val benchmarkFailed: Boolean = false,
)

@Composable
fun rememberDeviceCapabilities(): DeviceCapabilities {
    val context = LocalContext.current
    val powerManager = remember(context) { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val activityManager = remember(context) {
        context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
    }
    var batterySaver by remember { mutableStateOf(powerManager.isPowerSaveMode) }
    var thermal by remember {
        mutableStateOf(
            powerManager.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE,
        )
    }
    DisposableEffect(context, powerManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(
                ctx: Context?,
                intent: Intent?,
            ) {
                batterySaver = powerManager.isPowerSaveMode
            }
        }
        context.registerReceiver(
            receiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            Context.RECEIVER_NOT_EXPORTED,
        )
        val listener = PowerManager.OnThermalStatusChangedListener { status ->
            thermal = status >= PowerManager.THERMAL_STATUS_MODERATE
        }
        powerManager.addThermalStatusListener(context.mainExecutor, listener)
        onDispose {
            context.unregisterReceiver(receiver)
            powerManager.removeThermalStatusListener(listener)
        }
    }
    val lowRam = remember(activityManager) { activityManager.isLowRamDevice }
    return DeviceCapabilities(
        batterySaver = batterySaver,
        thermalModerateOrWorse = thermal,
        lowRam = lowRam,
    )
}
