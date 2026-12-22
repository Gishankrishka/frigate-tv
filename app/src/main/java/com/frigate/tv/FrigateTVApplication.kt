package com.frigate.tv

import android.app.Application
import com.frigate.tv.security.SecurityInitializer
import com.frigate.tv.util.AppLogger
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FrigateTVApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Initialize logging first
        AppLogger.init()

        // Initialize security components (encrypted storage + SSL context)
        SecurityInitializer.init(this)
    }
}