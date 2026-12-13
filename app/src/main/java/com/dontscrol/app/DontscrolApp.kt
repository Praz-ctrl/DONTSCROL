package com.dontscrol.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class DontscrolApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("monitor", "Monitoring", NotificationManager.IMPORTANCE_MIN))
        nm.createNotificationChannel(NotificationChannel("alerts", "Limit warnings", NotificationManager.IMPORTANCE_DEFAULT))
    }
}
