package com.frigate.tv.data.repository

import com.frigate.tv.data.model.*
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.flow.Flow

interface CameraRepository {
    fun getCameras(): Single<List<Camera>>
    fun getCamera(name: String): Single<Camera>
    fun getCameraStreamUrl(camera: String, format: String): Single<String>
    fun getSnapshot(camera: String): Single<ByteArray>
    fun getHlsUrl(camera: String): String
    fun getWebRtcUrl(camera: String): Single<String>
    fun startStream(camera: String): Completable
    fun stopStream(camera: String): Completable
    fun getZones(camera: String): Single<Map<String, Zone>>
    fun observeCameras(): Flow<List<Camera>>
}

interface EventRepository {
    fun getEvents(
        camera: String? = null,
        label: String? = null,
        zone: String? = null,
        before: Double? = null,
        after: Double? = null,
        limit: Int = 50,
        hasClip: Boolean? = null,
        hasSnapshot: Boolean? = null
    ): Single<List<Event>>

    fun getEvent(id: String): Single<Event>
    fun getEventThumbnail(eventId: String): Single<ByteArray>
    fun getEventSnapshot(eventId: String): Single<ByteArray>
    fun getEventClip(eventId: String): Single<ResponseBody>
    fun deleteEvent(eventId: String): Completable
    fun retainEvents(eventIds: List<String>): Completable
    fun searchEvents(request: EventSearchRequest): Single<List<Event>>
    fun semanticSearch(query: String, cameras: List<String>?, limit: Int, threshold: Double): Single<List<SemanticSearchResult>>
    fun getEventsSummary(
        camera: String? = null,
        label: String? = null,
        zone: String? = null,
        before: Double? = null,
        after: Double? = null
    ): Single<List<EventSummary>>
    fun observeEvents(): Flow<List<Event>>
}

interface ServerRepository {
    fun getConfig(): Single<FrigateConfig>
    fun getStats(): Single<StatsResponse>
    fun getCameraStats(camera: String): Single<CameraStats>
    fun getVersion(): Single<ServerInfo>
    fun healthCheck(): Single<Boolean>
    fun readinessCheck(): Single<Boolean>
    fun observeStats(): Flow<StatsResponse>
}

interface AuthRepository {
    fun login(username: String, password: String): Single<AuthResponse>
    fun logout(): Completable
    fun validateToken(): Single<User>
    fun getStoredCredentials(): Single<Pair<String, String>?>
    fun storeCredentials(username: String, password: String): Completable
    fun clearCredentials(): Completable
    fun isAuthenticated(): Boolean
}

interface Go2rtcRepository {
    fun getStreams(): Single<Map<String, Go2rtcStream>>
    fun getStream(name: String): Single<Go2rtcStream>
    fun startStream(name: String): Completable
    fun stopStream(name: String): Completable
    fun getStreamUrl(name: String, format: String, expires: Int): Single<String>
}

interface PtzRepository {
    fun move(camera: String, pan: Float?, tilt: Float?, zoom: Float?, speed: Float): Completable
    fun stop(camera: String): Completable
    fun gotoPreset(camera: String, preset: String): Completable
    fun getPresets(camera: String): Single<List<String>>
}

interface MediaRepository {
    fun getVodList(camera: String?, after: Long?, before: Long?, limit: Int): Single<List<MediaItem>>
    fun getRecordings(camera: String?, after: Long?, before: Long?, limit: Int): Single<List<MediaItem>>
    fun getMediaFile(camera: String, path: String): Single<ResponseBody>
}