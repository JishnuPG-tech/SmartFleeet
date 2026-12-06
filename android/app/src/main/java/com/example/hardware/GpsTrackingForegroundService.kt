package com.example.hardware

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.data.local.SmartFleetDatabase
import com.example.data.repository.SmartFleetRepository
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GpsTrackingForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fusedClient: FusedLocationProviderClient
    private lateinit var repository: SmartFleetRepository

    private var activeShipmentId: String? = null
    private var locationCallback: LocationCallback? = null

    companion object {
        const val ACTION_START_TRACKING = "com.example.action.START_GPS_TRACKING"
        const val ACTION_STOP_TRACKING = "com.example.action.STOP_GPS_TRACKING"
        const val EXTRA_SHIPMENT_ID = "extra_shipment_id"

        private const val NOTIFICATION_ID = 9010
        private const val CHANNEL_ID = "smartfleet_live_gps_channel"

        fun startTracking(context: Context, shipmentId: String) {
            val intent = Intent(context, GpsTrackingForegroundService::class.java).apply {
                action = ACTION_START_TRACKING
                putExtra(EXTRA_SHIPMENT_ID, shipmentId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopTracking(context: Context) {
            val intent = Intent(context, GpsTrackingForegroundService::class.java).apply {
                action = ACTION_STOP_TRACKING
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        val db = SmartFleetDatabase.getInstance(this)
        val prefs = PreferencesRepository(this)
        repository = SmartFleetRepository(db.dao(), prefs::getAuthToken)
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_TRACKING -> {
                val shipmentId = intent.getStringExtra(EXTRA_SHIPMENT_ID) ?: return START_NOT_STICKY
                activeShipmentId = shipmentId
                startForegroundWithNotification(shipmentId)
                startLocationUpdates(shipmentId)
            }
            ACTION_STOP_TRACKING -> {
                stopLocationUpdates()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithNotification(shipmentId: String) {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SmartFleet Live GPS Active 🚛")
            .setContentText("Transmitting 100% accurate live transit telemetry for Trip $shipmentId")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @Suppress("MissingPermission")
    private fun startLocationUpdates(shipmentId: String) {
        stopLocationUpdates()

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(2.0f)
            .setGranularity(Granularity.GRANULARITY_FINE)
            .setWaitForAccurateLocation(true)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val now = System.currentTimeMillis()
                
                // Freshness Guard: Discard fixes older than 15s
                if (loc.time > 0L && (now - loc.time) > 15_000L) return
                // Accuracy Guard: Discard coarse fixes worse than 35m
                if (loc.hasAccuracy() && loc.accuracy > 35.0f) return

                val speed = if (loc.hasSpeed()) (loc.speed * 3.6) else 0.0
                val heading = if (loc.hasBearing()) loc.bearing.toDouble() else 0.0

                serviceScope.launch {
                    runCatching {
                        repository.recordLiveTelemetry(
                            shipmentId = shipmentId,
                            lat = loc.latitude,
                            lng = loc.longitude,
                            speedKmh = speed,
                            heading = heading,
                            offlineForced = false,
                        )
                    }
                }
            }
        }

        locationCallback = callback
        runCatching {
            fusedClient.requestLocationUpdates(locationRequest, callback, Looper.getMainLooper())
        }
    }

    private fun stopLocationUpdates() {
        locationCallback?.let {
            runCatching { fusedClient.removeLocationUpdates(it) }
        }
        locationCallback = null
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SmartFleet Live Navigation Tracking",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Ongoing persistent location tracking channel for active logistics transit"
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {

        stopLocationUpdates()
        serviceScope.cancel()
        super.onDestroy()
    }
}
