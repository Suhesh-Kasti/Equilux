package com.equilux.app

import android.app.Application
import com.equilux.app.feature.settings.ChatSyncWorker
import com.equilux.app.notifications.EquiluxNotifications
import com.equilux.app.notifications.NotificationPlannerWorker
import com.equilux.app.steps.StepSyncWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class EquiluxApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        StepSyncWorker.schedule(this)
        NotificationPlannerWorker.schedule(this)
        EquiluxNotifications.ensureChannels(this)
        ChatSyncWorker.schedule(this)
    }
}
