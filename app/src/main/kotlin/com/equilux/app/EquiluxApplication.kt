package com.equilux.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.equilux.app.feature.settings.ChatLockStore
import com.equilux.app.feature.settings.ChatRealtime
import com.equilux.app.feature.settings.ChatSyncWorker
import com.equilux.app.feature.settings.PrivateChatNotifier
import com.equilux.app.notifications.EquiluxNotifications
import com.equilux.app.notifications.NotificationPlannerWorker
import com.equilux.app.steps.StepSyncWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class EquiluxApplication : Application() {
    private val screenLockReceiver = object : BroadcastReceiver() {
        override fun onReceive(
            context: Context,
            intent: Intent,
        ) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                ChatLockStore.lock(context)
                PrivateChatNotifier.applyLockToNotification(context)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(
            this,
            screenLockReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_EXPORTED,
        )
        StepSyncWorker.schedule(this)
        NotificationPlannerWorker.schedule(this)
        EquiluxNotifications.ensureChannels(this)
        ChatSyncWorker.schedule(this)
        ChatRealtime.start(this)
    }
}
