package com.lentmanager.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.lentmanager.app.notification.NotificationHelper
import com.lentmanager.app.notification.OverdueCheckWorker
import java.util.concurrent.TimeUnit

class LentManagerApp : Application() {

    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        schedulePeriodicOverdueCheck()
    }

    private fun schedulePeriodicOverdueCheck() {
        val request = PeriodicWorkRequestBuilder<OverdueCheckWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "overdue_check",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
