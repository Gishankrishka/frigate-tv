package com.frigate.tv

import android.app.Application
import android.content.Context
import androidx.lifecycle.ProcessLifecycleOwner
import com.frigate.tv.di.HiltEntryPoint
import com.frigate.tv.security.SecurityInitializer
import com.frigate.tv.util.AppLogger
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.EntryPointAccessors

@HiltAndroidApp
class FrigateTVApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Initialize logging first
        AppLogger.init(this)

        // Initialize security components
        SecurityInitializer.init(this)

        // Initialize Hilt
        HiltEntryPoint.init(this)

        // Log lifecycle for debugging
        ProcessLifecycleOwner.get().lifecycle.addObserver(AppLifecycleLogger())
    }

    companion object {
        @Suppress("UNUSED_PARAMETER")
        fun getHiltEntryPoint(context: Context): HiltEntryPoint {
            return EntryPointAccessors.fromApplication(context, HiltEntryPoint::class.java)
        }
    }
}

class AppLifecycleLogger : androidx.lifecycle.DefaultLifecycleObserver {
    override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
        AppLogger.d("AppLifecycle", "Application started")
    }

    override fun onStop(owner: androidx.lifecycle.LifecycleOwner) {
        AppLogger.d("AppLifecycle", "Application stopped")
    }
}