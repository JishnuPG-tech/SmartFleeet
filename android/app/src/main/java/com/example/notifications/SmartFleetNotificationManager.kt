package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.R

object SmartFleetNotificationManager {
    private const val CHANNEL_ID = "smartfleet_dispatch_alerts"
    private const val CHANNEL_NAME = "SmartFleet Alerts"
    private var initialized = false

    private fun ensureChannel(context: Context) {
        if (initialized) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Dispatch assignments, driver trip updates, and delivery alerts"
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
        initialized = true
    }

    fun notifyJobAssigned(
        context: Context,
        shipmentCode: String,
        originCity: String,
        destCity: String,
    ) {
        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("New Load Assigned · $shipmentCode")
            .setContentText("$originCity → $destCity · Tap to view and accept")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(shipmentCode.hashCode(), notification)
    }

    fun notifyDriverAction(
        context: Context,
        driverName: String,
        actionText: String,
        shipmentCode: String,
    ) {
        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$driverName · $shipmentCode")
            .setContentText(actionText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(shipmentCode.hashCode() + 1, notification)
    }
}
