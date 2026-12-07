package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

object SmartFleetNotificationManager {
    private const val CHANNEL_ID = "smartfleet_dispatch_alerts"
    private const val CHANNEL_NAME = "SmartFleet Alerts"
    private var initialized = false

    private fun cleanTrip(code: String): String {
        val raw = code.replace("#", "").trim()
        return if (raw.startsWith("SHP-2026-")) "Trip " + raw.removePrefix("SHP-2026-")
        else if (raw.startsWith("SHP-")) "Trip " + raw.removePrefix("SHP-")
        else if (!raw.lowercase().startsWith("trip")) "Trip $raw"
        else raw
    }

    private fun cleanText(text: String): String {
        return text.replace("#", "").replace("🚚", "").replace("📦", "").trim()
    }

    fun ensureChannel(context: Context) {
        if (initialized) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time dispatch assignments and driver milestone alerts"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 350, 150, 350)
                enableLights(true)
                setShowBadge(true)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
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
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tripLabel = cleanTrip(shipmentCode)
        val pendingIntent = PendingIntent.getActivity(
            context,
            shipmentCode.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("SmartFleet · $tripLabel Assigned")
            .setContentText("Corridor $originCity to $destCity · Tap to view and accept")
            .setStyle(NotificationCompat.BigTextStyle().bigText("New shipment assignment: Route from $originCity to $destCity. Tap to accept and start trip."))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 350, 150, 350))
            .setContentIntent(pendingIntent)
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
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tripLabel = cleanTrip(shipmentCode)
        val cAction = cleanText(actionText)
        val pendingIntent = PendingIntent.getActivity(
            context,
            (shipmentCode + actionText).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("SmartFleet · Driver $driverName")
            .setContentText("$cAction for $tripLabel")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Driver $driverName: $cAction for $tripLabel"))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 250, 150, 250))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify((shipmentCode + actionText).hashCode(), notification)
    }

    private val shownNotificationIds = mutableSetOf<String>()

    fun notifyGeneral(
        context: Context,
        title: String,
        message: String,
        tag: String = "general",
    ) {
        if (shownNotificationIds.contains(tag)) return
        shownNotificationIds.add(tag)

        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val cleanT = cleanText(title)
        val cleanM = cleanText(message)
        val pendingIntent = PendingIntent.getActivity(
            context,
            tag.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(cleanT)
            .setContentText(cleanM)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanM))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(soundUri)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(tag.hashCode(), notification)
    }
}
