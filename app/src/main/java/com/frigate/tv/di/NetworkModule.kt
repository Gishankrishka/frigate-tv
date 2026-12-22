package com.frigate.tv.di

import com.frigate.tv.BuildConfig
import com.frigate.tv.data.api.FrigateApi
import com.frigate.tv.data.api.FrigateWebSocket
import com.frigate.tv.data.api.FrigateWebSocketImpl
import com.frigate.tv.data.repository.AuthRepository
import com.frigate.tv.data.repository.AuthRepositoryImpl
import com.frigate.tv.data.repository.CameraRepository
import com.frigate.tv.data.repository.CameraRepositoryImpl
import com.frigate.tv.data.repository.EventRepository
import com.frigate.tv.data.repository.EventRepositoryImpl
import com.frigate.tv.data.repository.Go2rtcRepository
import com.frigate.tv.data.repository.Go2rtcRepositoryImpl
import com.frigate.tv.data.repository.MediaRepository
import com.frigate.tv.data.repository.MediaRepositoryImpl
import com.frigate.tv.data.repository.PtzRepository
import com.frigate.tv.data.repository.PtzRepositoryImpl
import com.frigate.tv.data.repository.ServerRepository
import com.frigate.tv.data.repository.ServerRepositoryImpl
import com.frigate.tv.security.AuthKeys
import com.frigate.tv.security.CertificatePinner
import com.frigate.tv.security.SecureStorage
import com.frigate.tv.security.SecureStorageImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlin.annotation.AnnotationRetention.BINARY

/** Fallback server address used until the user configures one in Settings. */
const val DEFAULT_SERVER_URL = "https://frigate.local:8971/"

@Qualifier
@Retention(BINARY)
annotation class BaseUrl

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    @BaseUrl
    fun provideBaseUrl(secureStorage: SecureStorage): String {
        val url = secureStorage.getString("server_url", DEFAULT_SERVER_URL) ?: DEFAULT_SERVER_URL
        return if (url.endsWith("/")) url else "$url/"
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        certificatePinner: CertificatePinner,
        secureStorage: SecureStorage,
        authInterceptor: AuthInterceptor
    ): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        return OkHttpClient.Builder()
            .certificatePinner(certificatePinner.pinner)
            .addNetworkInterceptor(loggingInterceptor)
            .addInterceptor(authInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, @BaseUrl baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .addCallAdapterFactory(RxJava3CallAdapterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideFrigateApi(retrofit: Retrofit): FrigateApi {
        return retrofit.create(FrigateApi::class.java)
    }

    @Provides
    @Singleton
    fun provideWebSocket(okHttpClient: OkHttpClient): FrigateWebSocket {
        return FrigateWebSocketImpl(okHttpClient)
    }
}

@Module
@InstallIn(SingletonComponent::class)
object AuthModule {

    @Provides
    @Singleton
    fun provideAuthInterceptor(secureStorage: SecureStorage): AuthInterceptor {
        return AuthInterceptor(secureStorage)
    }
}

/**
 * Adds the stored bearer token to every request when it is still valid.
 *
 * Reads the token straight from [SecureStorage] instead of going through
 * AuthRepository: the repository depends on the API client, which depends on
 * this interceptor, so injecting it here would be a circular dependency.
 */
class AuthInterceptor(private val secureStorage: SecureStorage) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val token = getValidToken()

        val requestBuilder = originalRequest.newBuilder()
        if (token != null) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }

        return chain.proceed(requestBuilder.build())
    }

    private fun getValidToken(): String? {
        val expiry = secureStorage.getLong(AuthKeys.TOKEN_EXPIRY, 0)
        if (System.currentTimeMillis() >= expiry) {
            return null
        }
        return secureStorage.getString(AuthKeys.TOKEN, null)
    }
}

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideCameraRepository(api: FrigateApi, secureStorage: SecureStorage, @BaseUrl baseUrl: String): CameraRepository {
        return CameraRepositoryImpl(api, secureStorage, baseUrl)
    }

    @Provides
    @Singleton
    fun provideEventRepository(api: FrigateApi): EventRepository {
        return EventRepositoryImpl(api)
    }

    @Provides
    @Singleton
    fun provideServerRepository(api: FrigateApi): ServerRepository {
        return ServerRepositoryImpl(api)
    }

    @Provides
    @Singleton
    fun provideAuthRepository(api: FrigateApi, secureStorage: SecureStorage): AuthRepository {
        return AuthRepositoryImpl(api, secureStorage)
    }

    @Provides
    @Singleton
    fun provideGo2rtcRepository(api: FrigateApi, @BaseUrl baseUrl: String): Go2rtcRepository {
        return Go2rtcRepositoryImpl(api, baseUrl)
    }

    @Provides
    @Singleton
    fun providePtzRepository(api: FrigateApi): PtzRepository {
        return PtzRepositoryImpl(api)
    }

    @Provides
    @Singleton
    fun provideMediaRepository(api: FrigateApi, @BaseUrl baseUrl: String): MediaRepository {
        return MediaRepositoryImpl(api, baseUrl)
    }
}

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    @Provides
    @Singleton
    fun provideSecureStorage(@ApplicationContext context: android.content.Context): SecureStorage {
        return SecureStorageImpl(context)
    }

    @Provides
    @Singleton
    fun provideCertificatePinner(secureStorage: SecureStorage): CertificatePinner {
        return CertificatePinner(secureStorage)
    }
}