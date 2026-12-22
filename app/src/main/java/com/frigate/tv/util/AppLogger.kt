package com.frigate.tv.util

import android.util.Log
import timber.log.Timber

object AppLogger {

    private const val TAG = "FrigateTV"

    fun init() {
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(ReleaseTree())
        }
    }

    inline fun d(tag: String, message: String) {
        Timber.tag(tag).d(message)
    }

    inline fun d(tag: String, message: String, throwable: Throwable) {
        Timber.tag(tag).d(throwable, message)
    }

    inline fun i(tag: String, message: String) {
        Timber.tag(tag).i(message)
    }

    inline fun w(tag: String, message: String) {
        Timber.tag(tag).w(message)
    }

    inline fun w(tag: String, message: String, throwable: Throwable) {
        Timber.tag(tag).w(throwable, message)
    }

    inline fun e(tag: String, message: String) {
        Timber.tag(tag).e(message)
    }

    inline fun e(tag: String, message: String, throwable: Throwable) {
        Timber.tag(tag).e(throwable, message)
    }

    inline fun network(message: String) {
        Timber.tag("Network").d(message)
    }

    private class ReleaseTree : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority == Log.VERBOSE || priority == Log.DEBUG || priority == Log.INFO) {
                return
            }
            // In production, you could send to a remote logging service
            // Crashlytics, Sentry, etc.
        }
    }
}