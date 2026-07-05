package com.lentmanager.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.lentmanager.app.MainActivity
import android.app.PendingIntent
import android.content.Intent

object NotificationHelper {
    const val CHANNEL_ID = "overdue_channel"
    private const val NOTIFICATION_ID = 1001

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "연체 알림",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "월세 미납/연체 세대 알림"
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun postOverdueNotification(context: Context, overdueRoomNumbers: List<String>) {
        if (overdueRoomNumbers.isEmpty()) return

        val hasPermission = ActivityCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) return

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )

        val text = if (overdueRoomNumbers.size <= 5) {
            overdueRoomNumbers.joinToString(", ")
        } else {
            "${overdueRoomNumbers.take(5).joinToString(", ")} 외 ${overdueRoomNumbers.size - 5}세대"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("연체 세대 ${overdueRoomNumbers.size}곳")
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }
}
