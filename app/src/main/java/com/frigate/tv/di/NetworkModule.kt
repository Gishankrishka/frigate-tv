package com.frigate.tv.di

import com.frigate.tv.data.api.FrigateApi
import com.frigate.tv.data.api.FrigateWebSocket
import com.frigate.tv.data.api.FrigateWebSocketImpl
import com.frigate.tv.security.CertificatePinner
import com.frigate.tv.security.SecureStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(
        certificatePinner: CertificatePinner,
        secureStorage: SecureStorage,
        authInterceptor: AuthInterceptor
    ): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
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
            .sslSocketFactory(createSslSocketFactory(), createTrustManager())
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

    private fun createSslSocketFactory(): javax.net.ssl.SSLSocketFactory {
        return try {
            val sslContext = SSLContext.getInstance("TLS")
            val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            tmf.init(null as java.security.KeyStore?)
            sslContext.init(null, tmf.trustManagers, null)
            sslContext.socketFactory
        } catch (e: Exception) {
            throw RuntimeException("Failed to create SSL socket factory", e)
        }
    }

    private fun createTrustManager(): javax.net.ssl.X509TrustManager {
        return try {
            val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            tmf.init(null as java.security.KeyStore?)
            tmf.trustManagers.first { it is javax.net.ssl.X509TrustManager } as javax.net.ssl.X509TrustManager
        } catch (e: Exception) {
            throw RuntimeException("Failed to create trust manager", e)
        }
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

class AuthInterceptor(private val secureStorage: SecureStorage) : Interceptor {

    private val authRepo = AuthRepositoryImpl(/* api */ null!!, secureStorage)

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val token = authRepo.getAccessToken()

        val requestBuilder = originalRequest.newBuilder()
        token?.let { requestBuilder.addHeader("Authorization", "Bearer $it") }

        return chain.proceed(requestBuilder.build())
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

@Qualifier
@kotlin.annotation.Retention(kotlin.annotation.AnnotationRetention.BINARY)
annotation class BaseUrl

@Qualifier
@kotlin.annotation.Retention(kotlin.annotation.AnnotationRetention.BINARY)
annotation class ApplicationContext