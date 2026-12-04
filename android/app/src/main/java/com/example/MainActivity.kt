package com.example

import com.example.ota.OtaUpdateManager

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.notifications.SmartFleetNotificationManager
import com.example.ui.SmartFleetApp

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val notifGranted = permissions[Manifest.permission.POST_NOTIFICATIONS] ?: true
        val fineLocGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        Log.i("SmartFleet", "Permissions result: notif=$notifGranted, location=$fineLocGranted")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val priorHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("SmartFleetCrash", "FATAL CRASH on thread " + thread.name, throwable)
            priorHandler?.uncaughtException(thread, throwable)
        }
        enableEdgeToEdge()

        // Initialize high priority notification channel
        SmartFleetNotificationManager.ensureChannel(this)

        // Prompt for runtime permissions (GPS & Notifications)
        requestAppPermissions()

        setContent {
            SmartFleetApp()
        }
    }

    private fun requestAppPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val needed = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    override fun onResume() {
        super.onResume()
        OtaUpdateManager.onActivityResumed(this)
    }
}