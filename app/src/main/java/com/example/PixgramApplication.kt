package com.example

import android.app.Application
import android.util.Log
import com.example.notifications.PixgramNotificationManager
import com.google.firebase.FirebaseApp

class PixgramApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }.onFailure { error ->
            Log.e(TAG, "Firebase initialization warning", error)
        }
        runCatching {
            PixgramNotificationManager.ensureChannels(this)
        }.onFailure { error ->
            Log.w(TAG, "Notification channel setup warning", error)
        }
    }

    companion object {
        private const val TAG = "PixgramApplication"
    }
}
