package com.frigate.tv.di

import android.content.Context
import androidx.hilt.EntryPoint
import androidx.hilt.EntryPointAccessors
import com.frigate.tv.data.repository.CameraRepository
import com.frigate.tv.data.repository.EventRepository
import com.frigate.tv.data.repository.ServerRepository
import com.frigate.tv.data.repository.AuthRepository
import com.frigate.tv.data.repository.Go2rtcRepository
import com.frigate.tv.data.repository.PtzRepository
import com.frigate.tv.data.repository.MediaRepository
import com.frigate.tv.security.CertificatePinner
import com.frigate.tv.security.SecureStorage
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import kotlin.annotation.AnnotationRetention.BINARY
import kotlin.annotation.Retention

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppEntryPoint {
    fun cameraRepository(): CameraRepository
    fun eventRepository(): EventRepository
    fun serverRepository(): ServerRepository
    fun authRepository(): AuthRepository
    fun go2rtcRepository(): Go2rtcRepository
    fun ptzRepository(): PtzRepository
    fun mediaRepository(): MediaRepository
    fun secureStorage(): SecureStorage
    fun certificatePinner(): CertificatePinner
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ActivityEntryPoint {
    fun cameraRepository(): CameraRepository
    fun eventRepository(): EventRepository
    fun serverRepository(): ServerRepository
    fun authRepository(): AuthRepository
}

@Qualifier
@Retention(BINARY)
annotation class BaseUrl

@Qualifier
@Retention(BINARY)
annotation class ApplicationContext

object HiltEntryPoints {
    fun appEntryPoint(context: Context): AppEntryPoint {
        return EntryPointAccessors.fromApplication(context, AppEntryPoint::class.java)
    }

    fun activityEntryPoint(activity: androidx.fragment.app.FragmentActivity): ActivityEntryPoint {
        return EntryPointAccessors.fromActivity(activity, ActivityEntryPoint::class.java)
    }
}