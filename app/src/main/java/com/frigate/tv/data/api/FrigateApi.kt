package com.frigate.tv.data.api

import com.frigate.tv.data.model.*
import io.reactivex.rxjava3.core.Single
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.*

interface FrigateApi {

    // ==================== AUTH ====================

    @POST("/api/auth")
    fun login(@Body request: AuthRequest): Single<AuthResponse>

    @POST("/api/auth/logout")
    fun logout(): Single<Unit>

    @GET("/api/auth")
    fun validateToken(): Single<User>

    // ==================== CONFIG ====================

    @GET("/api/config")
    fun getConfig(): Single<FrigateConfig>

    @GET("/api/config/{camera}")
    fun getCameraConfig(@Path("camera") camera: String): Single<CameraConfig>

    // ==================== CAMERAS ====================

    @GET("/api/cameras")
    fun getCameras(): Single<Map<String, Camera>>

    @GET("/api/cameras/{camera}")
    fun getCamera(@Path("camera") camera: String): Single<Camera>

    @GET("/api/cameras/{camera}/zones")
    fun getCameraZones(@Path("camera") camera: String): Single<Map<String, Zone>>

    // ==================== LIVE STREAMS ====================

    // Snapshot / Latest frame
    @GET("/api/media/{camera}/latest.jpg")
    fun getLatestSnapshot(
        @Path("camera") camera: String,
        @Query("bbox") bbox: String? = null,
        @Query("crop") crop: Boolean = false,
        @Query("height") height: Int? = null,
        @Query("quality") quality: Int = 80
    ): Single<ResponseBody>

    // HLS Live Stream
    @GET("/api/media/{camera}/hls/manifest.m3u8")
    fun getHlsManifest(
        @Path("camera") camera: String,
        @Query("format") format: String = "hls"
    ): Single<ResponseBody>

    // Raw stream (for WebRTC via go2rtc)
    @GET("/api/media/{camera}/live")
    fun getLiveStream(
        @Path("camera") camera: String,
        @Query("format") format: String? = null
    ): Single<ResponseBody>

    // ==================== RECORDED MEDIA (VOD) ====================

    @GET("/api/media/vod")
    fun getVodList(
        @Query("camera") camera: String? = null,
        @Query("after") after: Long? = null,
        @Query("before") before: Long? = null,
        @Query("limit") limit: Int = 100
    ): Single<MediaListResponse>

    @GET("/api/media/vod/{camera}")
    fun getCameraVod(
        @Path("camera") camera: String,
        @Query("after") after: Long? = null,
        @Query("before") before: Long? = null,
        @Query("limit") limit: Int = 100
    ): Single<MediaListResponse>

    @GET("/api/media/vod/{camera}/{path}")
    fun getVodFile(
        @Path("camera") camera: String,
        @Path("path") path: String,
        @Query("format") format: String = "mp4"
    ): Single<ResponseBody>

    // ==================== EVENTS ====================

    @GET("/api/events")
    fun getEvents(
        @Query("camera") camera: String? = null,
        @Query("label") label: String? = null,
        @Query("zone") zone: String? = null,
        @Query("before") before: Double? = null,
        @Query("after") after: Double? = null,
        @Query("limit") limit: Int = 50,
        @Query("has_clip") hasClip: Boolean? = null,
        @Query("has_snapshot") hasSnapshot: Boolean? = null
    ): Single<EventsResponse>

    @GET("/api/events/summary")
    fun getEventsSummary(
        @Query("camera") camera: String? = null,
        @Query("label") label: String? = null,
        @Query("zone") zone: String? = null,
        @Query("before") before: Double? = null,
        @Query("after") after: Double? = null
    ): Single<List<EventSummary>>

    @GET("/api/events/{id}")
    fun getEvent(@Path("id") id: String): Single<Event>

    @GET("/api/events/{id}/thumbnail.jpg")
    fun getEventThumbnail(
        @Path("id") id: String,
        @Query("bbox") bbox: String? = null,
        @Query("crop") crop: Boolean = false,
        @Query("height") height: Int? = null,
        @Query("quality") quality: Int = 80
    ): Single<ResponseBody>

    @GET("/api/events/{id}/snapshot.jpg")
    fun getEventSnapshot(
        @Path("id") id: String,
        @Query("bbox") bbox: String? = null,
        @Query("crop") crop: Boolean = false,
        @Query("height") height: Int? = null,
        @Query("quality") quality: Int = 80
    ): Single<ResponseBody>

    @GET("/api/events/{id}/clip.mp4")
    fun getEventClip(
        @Path("id") id: String,
        @Query("format") format: String = "mp4"
    ): Single<ResponseBody>

    @DELETE("/api/events/{id}")
    fun deleteEvent(@Path("id") id: String): Single<Unit>

    @POST("/api/events/retain")
    fun retainEvents(@Body ids: List<String>): Single<Unit>

    @POST("/api/events/search")
    fun searchEvents(@Body request: EventSearchRequest): Single<EventsResponse>

    // ==================== SEMANTIC SEARCH ====================

    @POST("/api/events/semantic_search")
    fun semanticSearch(@Body request: SemanticSearchRequest): Single<SemanticSearchResponse>

    // ==================== GO2RTC ====================

    @GET("/api/go2rtc/streams")
    fun getGo2rtcStreams(): Single<Go2rtcStreamsResponse>

    @GET("/api/go2rtc/streams/{name}")
    fun getGo2rtcStream(@Path("name") name: String): Single<Go2rtcStream>

    @POST("/api/go2rtc/streams/{name}/start")
    fun startGo2rtcStream(@Path("name") name: String): Single<Unit>

    @POST("/api/go2rtc/streams/{name}/stop")
    fun stopGo2rtcStream(@Path("name") name: String): Single<Unit>

    @GET("/api/go2rtc/streams/{name}/url")
    fun getStreamUrl(
        @Path("name") name: String,
        @Query("format") format: String = "hls",
        @Query("expires") expires: Int = 3600
    ): Single<StreamUrlResponse>

    // ==================== PTZ / ONVIF ====================

    @POST("/api/cameras/{camera}/ptz/move")
    fun ptzMove(
        @Path("camera") camera: String,
        @Body request: PtzMoveRequest
    ): Single<Unit>

    @POST("/api/cameras/{camera}/ptz/stop")
    fun ptzStop(@Path("camera") camera: String): Single<Unit>

    @POST("/api/cameras/{camera}/ptz/preset/{preset}")
    fun ptzPreset(
        @Path("camera") camera: String,
        @Path("preset") preset: String
    ): Single<Unit>

    @GET("/api/cameras/{camera}/ptz/presets")
    fun getPtzPresets(@Path("camera") camera: String): Single<List<String>>

    // ==================== SNAPSHOTS ====================

    @GET("/api/media/{camera}/snapshot.jpg")
    fun getSnapshot(
        @Path("camera") camera: String,
        @Query("bbox") bbox: String? = null,
        @Query("crop") crop: Boolean = false,
        @Query("height") height: Int? = null,
        @Query("quality") quality: Int = 80
    ): Single<ResponseBody>

    // ==================== STATS ====================

    @GET("/api/stats")
    fun getStats(): Single<StatsResponse>

    @GET("/api/stats/{camera}")
    fun getCameraStats(@Path("camera") camera: String): Single<CameraStats>

    // ==================== SERVER INFO ====================

    @GET("/api/version")
    fun getVersion(): Single<ServerInfo>

    // ==================== RECORDINGS ====================

    @GET("/api/recordings")
    fun getRecordings(
        @Query("camera") camera: String? = null,
        @Query("after") after: Long? = null,
        @Query("before") before: Long? = null,
        @Query("limit") limit: Int = 100
    ): Single<MediaListResponse>

    @GET("/api/recordings/{camera}")
    fun getCameraRecordings(
        @Path("camera") camera: String,
        @Query("after") after: Long? = null,
        @Query("before") before: Long? = null,
        @Query("limit") limit: Int = 100
    ): Single<MediaListResponse>

    // ==================== HEALTH ====================

    @GET("/health")
    fun healthCheck(): Single<Unit>

    @GET("/ready")
    fun readinessCheck(): Single<Unit>
}

data class PtzMoveRequest(
    val pan: Float? = null,
    val tilt: Float? = null,
    val zoom: Float? = null,
    val speed: Float = 1.0f
)

// ==================== WEBSOCKET ====================

interface FrigateWebSocketListener {
    fun onConnected()
    fun onDisconnected(code: Int, reason: String?)
    fun onMessage(message: String)
    fun onError(error: Throwable)
}

interface FrigateWebSocket {
    fun connect(url: String, token: String?, listener: FrigateWebSocketListener)
    fun disconnect()
    fun send(message: String)
    fun isConnected(): Boolean
}

class FrigateWebSocketImpl(
    private val okHttpClient: okhttp3.OkHttpClient
) : FrigateWebSocket {

    private var webSocket: okhttp3.WebSocket? = null
    private var listener: FrigateWebSocketListener? = null

    override fun connect(url: String, token: String?, listener: FrigateWebSocketListener) {
        this.listener = listener

        val requestBuilder = okhttp3.Request.Builder().url(url)
        token?.let { requestBuilder.addHeader("Authorization", "Bearer $it") }

        val request = requestBuilder.build()

        webSocket = okHttpClient.newWebSocket(request, object : okhttp3.WebSocketListener() {
            override fun onOpen(webSocket: okhttp3.WebSocket, response: okhttp3.Response) {
                listener?.onConnected()
            }

            override fun onMessage(webSocket: okhttp3.WebSocket, text: String) {
                listener?.onMessage(text)
            }

            override fun onMessage(webSocket: okhttp3.WebSocket, bytes: okio.ByteString) {
                listener?.onMessage(bytes.utf8())
            }

            override fun onClosing(webSocket: okhttp3.WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: okhttp3.WebSocket, code: Int, reason: String) {
                listener?.onDisconnected(code, reason)
            }

            override fun onFailure(webSocket: okhttp3.WebSocket, t: Throwable, response: okhttp3.Response?) {
                listener?.onError(t)
            }
        })
    }

    override fun disconnect() {
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
    }

    override fun send(message: String) {
        webSocket?.send(message)
    }

    override fun isConnected(): Boolean {
        return webSocket != null
    }
}