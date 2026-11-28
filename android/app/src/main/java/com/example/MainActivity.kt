package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.SmartFleetApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("SmartFleetCrash", "FATAL CRASH on thread " + thread.name, throwable)
        }
        enableEdgeToEdge()
        setContent {
            SmartFleetApp()
        }
    }
}
