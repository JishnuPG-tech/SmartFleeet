package com.example.notifications

import android.content.Intent
import com.example.MainActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class SmartFleetMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        getSharedPreferences("smartfleet_fcm", MODE_PRIVATE)
            .edit()
            .putString("pending_fcm_token", token)
            .apply()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val eventId = message.data["event_id"] ?: message.messageId ?: return
        val prefs = getSharedPreferences("smartfleet_fcm", MODE_PRIVATE)
        val lastEventId = prefs.getString("last_event_id", null)
        if (lastEventId == eventId) return
        prefs.edit().putString("last_event_id", eventId).apply()

        val title = message.notification?.title ?: message.data["title"] ?: "SmartFleet Update"
        val body = message.notification?.body ?: message.data["body"] ?: "You have a new fleet update."

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("event_id", eventId)
            putExtra("event_type", message.data["event_type"])
            putExtra("entity_id", message.data["entity_id"])
        }
        SmartFleetNotificationManager.notifyGeneral(
            context = this,
            title = title,
            message = body,
        )
    }
}
