package com.frigate.tv.data.repository

import com.frigate.tv.data.api.FrigateApi
import com.frigate.tv.data.model.*
import com.frigate.tv.security.SecureStorage
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.ResponseBody
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow

@Singleton
class CameraRepositoryImpl @Inject constructor(
    private val api: FrigateApi,
    private val secureStorage: SecureStorage,
    private val baseUrl: String
) : CameraRepository {

    private val camerasFlow = MutableStateFlow<List<Camera>>(emptyList())

    override fun getCameras(): Single<List<Camera>> {
        return api.getCameras()
            .map { it.values.filter { it.enabled }.toList() }
            .doOnSuccess { camerasFlow.value = it }
            .subscribeOn(Schedulers.io())
    }

    override fun getCamera(name: String): Single<Camera> {
        return api.getCamera(name).subscribeOn(Schedulers.io())
    }

    override fun getCameraStreamUrl(camera: String, format: String): Single<String> {
        return api.getStreamUrl(camera, format, 3600)
            .map { response ->
                if (response.url.startsWith("http")) response.url
                else "$baseUrl${response.url}"
            }
            .subscribeOn(Schedulers.io())
    }

    override fun getSnapshot(camera: String): Single<ByteArray> {
        return api.getSnapshot(camera)
            .map { it.bytes() }
            .subscribeOn(Schedulers.io())
    }

    override fun getHlsUrl(camera: String): String {
        return "$baseUrl/api/media/$camera/hls/manifest.m3u8"
    }

    override fun getWebRtcUrl(camera: String): Single<String> {
        return api.getStreamUrl(camera, "webrtc", 3600)
            .map { response ->
                if (response.url.startsWith("http")) response.url
                else "$baseUrl${response.url}"
            }
            .subscribeOn(Schedulers.io())
    }

    override fun startStream(camera: String): Completable {
        return api.startGo2rtcStream(camera).subscribeOn(Schedulers.io())
    }

    override fun stopStream(camera: String): Completable {
        return api.stopGo2rtcStream(camera).subscribeOn(Schedulers.io())
    }

    override fun getZones(camera: String): Single<Map<String, Zone>> {
        return api.getCameraZones(camera).subscribeOn(Schedulers.io())
    }

    override fun observeCameras(): Flow<List<Camera>> {
        return camerasFlow.asFlow()
    }
}

@Singleton
class EventRepositoryImpl @Inject constructor(
    private val api: FrigateApi
) : EventRepository {

    override fun getEvents(
        camera: String? = null,
        label: String? = null,
        zone: String? = null,
        before: Double? = null,
        after: Double? = null,
        limit: Int = 50,
        hasClip: Boolean? = null,
        hasSnapshot: Boolean? = null
    ): Single<List<Event>> {
        return api.getEvents(camera, label, zone, before, after, limit, hasClip, hasSnapshot)
            .map { it.events }
            .subscribeOn(Schedulers.io())
    }

    override fun getEvent(id: String): Single<Event> {
        return api.getEvent(id).subscribeOn(Schedulers.io())
    }

    override fun getEventThumbnail(eventId: String): Single<ByteArray> {
        return api.getEventThumbnail(eventId)
            .map { it.bytes() }
            .subscribeOn(Schedulers.io())
    }

    override fun getEventSnapshot(eventId: String): Single<ByteArray> {
        return api.getEventSnapshot(eventId)
            .map { it.bytes() }
            .subscribeOn(Schedulers.io())
    }

    override fun getEventClip(eventId: String): Single<ResponseBody> {
        return api.getEventClip(eventId).subscribeOn(Schedulers.io())
    }

    override fun deleteEvent(eventId: String): Completable {
        return api.deleteEvent(eventId).subscribeOn(Schedulers.io())
    }

    override fun retainEvents(eventIds: List<String>): Completable {
        return api.retainEvents(eventIds).subscribeOn(Schedulers.io())
    }

    override fun searchEvents(request: EventSearchRequest): Single<List<Event>> {
        return api.searchEvents(request)
            .map { it.events }
            .subscribeOn(Schedulers.io())
    }

    override fun semanticSearch(
        query: String,
        cameras: List<String>?,
        limit: Int,
        threshold: Double
    ): Single<List<SemanticSearchResult>> {
        val request = SemanticSearchRequest(query, cameras, limit, threshold)
        return api.semanticSearch(request)
            .map { it.results }
            .subscribeOn(Schedulers.io())
    }

    override fun getEventsSummary(
        camera: String? = null,
        label: String? = null,
        zone: String? = null,
        before: Double? = null,
        after: Double? = null
    ): Single<List<EventSummary>> {
        return api.getEventsSummary(camera, label, zone, before, after)
            .subscribeOn(Schedulers.io())
    }

    override fun observeEvents(): Flow<List<Event>> {
        return Flowable.interval(30, java.util.concurrent.TimeUnit.SECONDS)
            .flatMap { getEvents(limit = 20).toFlowable() }
            .distinctUntilChanged()
            .asFlow()
    }
}

@Singleton
class ServerRepositoryImpl @Inject constructor(
    private val api: FrigateApi
) : ServerRepository {

    private val statsFlow = MutableStateFlow<StatsResponse?>(null)

    override fun getConfig(): Single<FrigateConfig> {
        return api.getConfig().subscribeOn(Schedulers.io())
    }

    override fun getStats(): Single<StatsResponse> {
        return api.getStats()
            .doOnSuccess { statsFlow.value = it }
            .subscribeOn(Schedulers.io())
    }

    override fun getCameraStats(camera: String): Single<CameraStats> {
        return api.getCameraStats(camera).subscribeOn(Schedulers.io())
    }

    override fun getVersion(): Single<ServerInfo> {
        return api.getVersion().subscribeOn(Schedulers.io())
    }

    override fun healthCheck(): Single<Boolean> {
        return api.healthCheck()
            .map { true }
            .onErrorReturn { false }
            .subscribeOn(Schedulers.io())
    }

    override fun readinessCheck(): Single<Boolean> {
        return api.readinessCheck()
            .map { true }
            .onErrorReturn { false }
            .subscribeOn(Schedulers.io())
    }

    override fun observeStats(): Flow<StatsResponse> {
        return Flowable.interval(10, java.util.concurrent.TimeUnit.SECONDS)
            .flatMap { getStats().toFlowable() }
            .filter { it != null }
            .distinctUntilChanged { it.cpuPercent }
            .asFlow()
    }
}

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: FrigateApi,
    private val secureStorage: SecureStorage
) : AuthRepository {

    private const val KEY_USERNAME = "auth_username"
    private const val KEY_PASSWORD = "auth_password"
    private const val KEY_TOKEN = "auth_token"
    private const val KEY_TOKEN_EXPIRY = "auth_token_expiry"

    override fun login(username: String, password: String): Single<AuthResponse> {
        return api.login(AuthRequest(username, password))
            .doOnSuccess { response ->
                secureStorage.putString(KEY_USERNAME, username)
                secureStorage.putString(KEY_PASSWORD, password)
                secureStorage.putString(KEY_TOKEN, response.accessToken)
                secureStorage.putLong(KEY_TOKEN_EXPIRY, System.currentTimeMillis() + (response.expiresIn * 1000L))
            }
            .subscribeOn(Schedulers.io())
    }

    override fun logout(): Completable {
        return api.logout()
            .doOnComplete { clearCredentials() }
            .subscribeOn(Schedulers.io())
    }

    override fun validateToken(): Single<User> {
        return api.validateToken().subscribeOn(Schedulers.io())
    }

    override fun getStoredCredentials(): Single<Pair<String, String>?> {
        return Single.fromCallable {
            val username = secureStorage.getString(KEY_USERNAME, null)
            val password = secureStorage.getString(KEY_PASSWORD, null)
            if (username != null && password != null) {
                Pair(username, password)
            } else {
                null
            }
        }.subscribeOn(Schedulers.io())
    }

    override fun storeCredentials(username: String, password: String): Completable {
        return Completable.fromAction {
            secureStorage.putString(KEY_USERNAME, username)
            secureStorage.putString(KEY_PASSWORD, password)
        }.subscribeOn(Schedulers.io())
    }

    override fun clearCredentials(): Completable {
        return Completable.fromAction {
            secureStorage.remove(KEY_USERNAME)
            secureStorage.remove(KEY_PASSWORD)
            secureStorage.remove(KEY_TOKEN)
            secureStorage.remove(KEY_TOKEN_EXPIRY)
        }.subscribeOn(Schedulers.io())
    }

    override fun isAuthenticated(): Boolean {
        val token = secureStorage.getString(KEY_TOKEN, null)
        val expiry = secureStorage.getLong(KEY_TOKEN_EXPIRY, 0)
        return token != null && System.currentTimeMillis() < expiry
    }

    fun getAccessToken(): String? {
        val expiry = secureStorage.getLong(KEY_TOKEN_EXPIRY, 0)
        if (System.currentTimeMillis() < expiry) {
            return secureStorage.getString(KEY_TOKEN, null)
        }
        return null
    }
}

@Singleton
class Go2rtcRepositoryImpl @Inject constructor(
    private val api: FrigateApi,
    private val baseUrl: String
) : Go2rtcRepository {

    override fun getStreams(): Single<Map<String, Go2rtcStream>> {
        return api.getGo2rtcStreams()
            .map { it.streams }
            .subscribeOn(Schedulers.io())
    }

    override fun getStream(name: String): Single<Go2rtcStream> {
        return api.getGo2rtcStream(name).subscribeOn(Schedulers.io())
    }

    override fun startStream(name: String): Completable {
        return api.startGo2rtcStream(name).subscribeOn(Schedulers.io())
    }

    override fun stopStream(name: String): Completable {
        return api.stopGo2rtcStream(name).subscribeOn(Schedulers.io())
    }

    override fun getStreamUrl(name: String, format: String, expires: Int): Single<String> {
        return api.getStreamUrl(name, format, expires)
            .map { response ->
                if (response.url.startsWith("http")) response.url
                else "$baseUrl${response.url}"
            }
            .subscribeOn(Schedulers.io())
    }
}

@Singleton
class PtzRepositoryImpl @Inject constructor(
    private val api: FrigateApi
) : PtzRepository {

    override fun move(camera: String, pan: Float?, tilt: Float?, zoom: Float?, speed: Float): Completable {
        val request = PtzMoveRequest(pan, tilt, zoom, speed)
        return api.ptzMove(camera, request).subscribeOn(Schedulers.io())
    }

    override fun stop(camera: String): Completable {
        return api.ptzStop(camera).subscribeOn(Schedulers.io())
    }

    override fun gotoPreset(camera: String, preset: String): Completable {
        return api.ptzPreset(camera, preset).subscribeOn(Schedulers.io())
    }

    override fun getPresets(camera: String): Single<List<String>> {
        return api.getPtzPresets(camera).subscribeOn(Schedulers.io())
    }
}

@Singleton
class MediaRepositoryImpl @Inject constructor(
    private val api: FrigateApi,
    private val baseUrl: String
) : MediaRepository {

    override fun getVodList(camera: String?, after: Long?, before: Long?, limit: Int): Single<List<MediaItem>> {
        return api.getVodList(camera, after, before, limit)
            .map { it.items }
            .subscribeOn(Schedulers.io())
    }

    override fun getRecordings(camera: String?, after: Long?, before: Long?, limit: Int): Single<List<MediaItem>> {
        return api.getRecordings(camera, after, before, limit)
            .map { it.items }
            .subscribeOn(Schedulers.io())
    }

    override fun getMediaFile(camera: String, path: String): Single<ResponseBody> {
        return api.getVodFile(camera, path).subscribeOn(Schedulers.io())
    }
}