package com.frigate.tv.data.model

import com.google.gson.annotations.SerializedName
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable

@Serializable
data class FrigateConfig(
    @SerializedName("cameras") val cameras: Map<String, CameraConfig>,
    @SerializedName("mqtt") val mqtt: MqttConfig?,
    @SerializedName("ffmpeg") val ffmpeg: FfmpegConfig?,
    @SerializedName("detectors") val detectors: Map<String, DetectorConfig>?,
    @SerializedName("birdseye") val birdseye: BirdseyeConfig?,
    @SerializedName("telemetry") val telemetry: TelemetryConfig?,
    @SerializedName("ui") val ui: UiConfig?,
    @SerializedName("go2rtc") val go2rtc: Go2rtcConfig?
)

@Serializable
data class CameraConfig(
    @SerializedName("enabled") val enabled: Boolean,
    @SerializedName("name") val name: String?,
    @SerializedName("ffmpeg") val ffmpeg: CameraFfmpegConfig?,
    @SerializedName("detect") val detect: DetectConfig?,
    @SerializedName("record") val record: RecordConfig?,
    @SerializedName("snapshots") val snapshots: SnapshotsConfig?,
    @SerializedName("onvif") val onvif: OnvifConfig?,
    @SerializedName("rtsp") val rtsp: String?,
    @SerializedName("rtsp_user") val rtspUser: String?,
    @SerializedName("rtsp_password") val rtspPassword: String?,
    @SerializedName("width") val width: Int?,
    @SerializedName("height") val height: Int?,
    @SerializedName("fps") val fps: Double?,
    @SerializedName("audio") val audio: Boolean?,
    @SerializedName("roles") val roles: List<String>?
)

@Serializable
data class CameraFfmpegConfig(
    @SerializedName("inputs") val inputs: List<FfmpegInput>,
    @SerializedName("global_args") val globalArgs: String?,
    @SerializedName("hwaccel_args") val hwaccelArgs: String?,
    @SerializedName("input_args") val inputArgs: String?,
    @SerializedName("output_args") val outputArgs: Map<String, String>?
)

@Serializable
data class FfmpegInput(
    @SerializedName("path") val path: String,
    @SerializedName("roles") val roles: List<String>?,
    @SerializedName("input_args") val inputArgs: String?,
    @SerializedName("hwaccel_args") val hwaccelArgs: String?
)

@Serializable
data class DetectConfig(
    @SerializedName("enabled") val enabled: Boolean,
    @SerializedName("width") val width: Int,
    @SerializedName("height") val height: Int,
    @SerializedName("fps") val fps: Double,
    @SerializedName("detector") val detector: String?
)

@Serializable
data class RecordConfig(
    @SerializedName("enabled") val enabled: Boolean,
    @SerializedName("retain") val retain: RetainConfig?,
    @SerializedName("events") val events: RecordEventsConfig?
)

@Serializable
data class RetainConfig(
    @SerializedName("days") val days: Int?,
    @SerializedName("mode") val mode: String?
)

@Serializable
data class RecordEventsConfig(
    @SerializedName("retain") val retain: RetainConfig?,
    @SerializedName("pre_capture") val preCapture: Int?,
    @SerializedName("post_capture") val postCapture: Int?
)

@Serializable
data class SnapshotsConfig(
    @SerializedName("enabled") val enabled: Boolean,
    @SerializedName("timestamp") val timestamp: Boolean?,
    @SerializedName("bounding_box") val boundingBox: Boolean?,
    @SerializedName("crop") val crop: Boolean?,
    @SerializedName("height") val height: Int?,
    @SerializedName("quality") val quality: Int?
)

@Serializable
data class OnvifConfig(
    @SerializedName("host") val host: String?,
    @SerializedName("port") val port: Int?,
    @SerializedName("user") val user: String?,
    @SerializedName("password") val password: String?
)

@Serializable
data class MqttConfig(
    @SerializedName("host") val host: String,
    @SerializedName("port") val port: Int?,
    @SerializedName("user") val user: String?,
    @SerializedName("password") val password: String?,
    @SerializedName("topic_prefix") val topicPrefix: String?,
    @SerializedName("client_id") val clientId: String?
)

@Serializable
data class FfmpegConfig(
    @SerializedName("hwaccel") val hwaccel: String?,
    @SerializedName("global_args") val globalArgs: String?
)

@Serializable
data class DetectorConfig(
    @SerializedName("type") val type: String,
    @SerializedName("device") val device: String?
)

@Serializable
data class BirdseyeConfig(
    @SerializedName("enabled") val enabled: Boolean,
    @SerializedName("width") val width: Int?,
    @SerializedName("height") val height: Int?,
    @SerializedName("quality") val quality: Int?,
    @SerializedName("mode") val mode: String?,
    @SerializedName("restream") val restream: Boolean?
)

@Serializable
data class TelemetryConfig(
    @SerializedName("enabled") val enabled: Boolean,
    @SerializedName("host") val host: String?,
    @SerializedName("port") val port: Int?
)

@Serializable
data class UiConfig(
    @SerializedName("theme") val theme: String?,
    @SerializedName("language") val language: String?,
    @SerializedName("live_lookback") val liveLookback: Int?,
    @SerializedName("event_thumbnails") val eventThumbnails: Boolean?
)

@Serializable
data class Go2rtcConfig(
    @SerializedName("streams") val streams: Map<String, String>?
)

// Camera Model
@Serializable
data class Camera(
    @SerializedName("name") val name: String,
    @SerializedName("enabled") val enabled: Boolean,
    @SerializedName("width") val width: Int?,
    @SerializedName("height") val height: Int?,
    @SerializedName("fps") val fps: Double?,
    @SerializedName("audio") val audio: Boolean?,
    @SerializedName("roles") val roles: List<String>?,
    @SerializedName("has_audio") val hasAudio: Boolean?,
    @SerializedName("rtsp") val rtsp: String?
) {
    val streamUrl: String
        get() = "api/media/${name}/live"

    val snapshotUrl: String
        get() = "api/media/${name}/latest.jpg"

    val hlsUrl: String
        get() = "api/media/${name}/hls/manifest.m3u8"

    val isLiveCapable: Boolean
        get() = roles?.contains("live") == true || rtsp != null
}

// Event Models
@Serializable
data class Event(
    @SerializedName("id") val id: String,
    @SerializedName("camera") val camera: String,
    @SerializedName("label") val label: String,
    @SerializedName("start_time") val startTime: Double,
    @SerializedName("end_time") val endTime: Double?,
    @SerializedName("duration") val duration: Double?,
    @SerializedName("score") val score: Double,
    @SerializedName("box") val box: List<Float>?,
    @SerializedName("region") val region: List<List<Float>>?,
    @SerializedName("has_clip") val hasClip: Boolean,
    @SerializedName("has_snapshot") val hasSnapshot: Boolean,
    @SerializedName("retain") val retain: String?,
    @SerializedName("plus_id") val plusId: String?,
    @SerializedName("sub_label") val subLabel: String?,
    @SerializedName("type") val type: String?,
    @SerializedName("data") val data: Map<String, Any?>?,
    @SerializedName("camera_name") val cameraName: String?
) {
    val startInstant: Instant
        get() = Instant.fromEpochMilliseconds((startTime * 1000).toLong())

    val endInstant: Instant?
        get() = endTime?.let { Instant.fromEpochMilliseconds((it * 1000).toLong()) }

    val thumbnailUrl: String
        get() = "api/events/${id}/thumbnail.jpg"

    val snapshotUrl: String
        get() = "api/events/${id}/snapshot.jpg"

    val clipUrl: String
        get() = "api/events/${id}/clip.mp4"

    val isActive: Boolean
        get() = endTime == null
}

@Serializable
data class EventSummary(
    @SerializedName("camera") val camera: String,
    @SerializedName("label") val label: String,
    @SerializedName("count") val count: Int,
    @SerializedName("first_seen") val firstSeen: Double,
    @SerializedName("last_seen") val lastSeen: Double
)

@Serializable
data class EventsResponse(
    @SerializedName("events") val events: List<Event>,
    @SerializedName("total") val total: Int,
    @SerializedName("page") val page: Int,
    @SerializedName("page_size") val pageSize: Int
)

@Serializable
data class EventSearchRequest(
    @SerializedName("camera") val camera: String? = null,
    @SerializedName("label") val label: String? = null,
    @SerializedName("zone") val zone: String? = null,
    @SerializedName("before") val before: Double? = null,
    @SerializedName("after") val after: Double? = null,
    @SerializedName("limit") val limit: Int = 50,
    @SerializedName("has_clip") val hasClip: Boolean? = null,
    @SerializedName("has_snapshot") val hasSnapshot: Boolean? = null
)

// Auth Models
@Serializable
data class AuthRequest(
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String
)

@Serializable
data class AuthResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("expires_in") val expiresIn: Int
)

@Serializable
data class User(
    @SerializedName("username") val username: String,
    @SerializedName("role") val role: String,
    @SerializedName("permissions") val permissions: List<String>
)

// Go2RTC Models
@Serializable
data class Go2rtcStream(
    @SerializedName("name") val name: String,
    @SerializedName("src") val src: String,
    @SerializedName("producers") val producers: List<String>?,
    @SerializedName("consumers") val consumers: List<String>?
)

@Serializable
data class Go2rtcStreamsResponse(
    @SerializedName("streams") val streams: Map<String, Go2rtcStream>
)

@Serializable
data class StreamUrlResponse(
    @SerializedName("url") val url: String,
    @SerializedName("format") val format: String,
    @SerializedName("expires") val expires: Long?
)

// Server Info
@Serializable
data class ServerInfo(
    @SerializedName("version") val version: String,
    @SerializedName("build_time") val buildTime: String,
    @SerializedName("go_version") val goVersion: String
)

@Serializable
data class StatsResponse(
    @SerializedName("cpu_percent") val cpuPercent: Double,
    @SerializedName("memory_percent") val memoryPercent: Double,
    @SerializedName("disk_percent") val diskPercent: Double,
    @SerializedName("load_1m") val load1m: Double,
    @SerializedName("load_5m") val load5m: Double,
    @SerializedName("load_15m") val load15m: Double,
    @SerializedName("uptime") val uptime: Long,
    @SerializedName("cameras") val cameras: Map<String, CameraStats>
)

@Serializable
data class CameraStats(
    @SerializedName("fps") val fps: Double,
    @SerializedName("detect_fps") val detectFps: Double,
    @SerializedName("detection_enabled") val detectionEnabled: Boolean,
    @SerializedName("motion_enabled") val motionEnabled: Boolean,
    @SerializedName("audio_enabled") val audioEnabled: Boolean
)

// Semantic Search
@Serializable
data class SemanticSearchRequest(
    @SerializedName("query") val query: String,
    @SerializedName("cameras") val cameras: List<String>? = null,
    @SerializedName("limit") val limit: Int = 20,
    @SerializedName("threshold") val threshold: Double = 0.3
)

@Serializable
data class SemanticSearchResult(
    @SerializedName("event") val event: Event,
    @SerializedName("score") val score: Double
)

@Serializable
data class SemanticSearchResponse(
    @SerializedName("results") val results: List<SemanticSearchResult>
)

// Zones
@Serializable
data class Zone(
    @SerializedName("name") val name: String,
    @SerializedName("coordinates") val coordinates: List<List<Float>>,
    @SerializedName("inertia") val inertia: Float?
)

// Media
@Serializable
data class MediaItem(
    @SerializedName("path") val path: String,
    @SerializedName("name") val name: String,
    @SerializedName("size") val size: Long,
    @SerializedName("modified") val modified: Long,
    @SerializedName("is_dir") val isDir: Boolean
)

@Serializable
data class MediaListResponse(
    @SerializedName("items") val items: List<MediaItem>
)

// WebSocket Messages
sealed class WsMessage {
    @Serializable
    data class Connected(
        @SerializedName("type") val type: String = "connected",
        @SerializedName("version") val version: String
    ) : WsMessage()

    @Serializable
    data class State(
        @SerializedName("type") val type: String = "state",
        @SerializedName("cameras") val cameras: Map<String, CameraState>
    ) : WsMessage()

    @Serializable
    data class Event(
        @SerializedName("type") val type: String = "event",
        @SerializedName("before") val before: EventData?,
        @SerializedName("after") val after: EventData
    ) : WsMessage()

    @Serializable
    data class Stats(
        @SerializedName("type") val type: String = "stats",
        @SerializedName("data") val data: StatsResponse
    ) : WsMessage()

    @Serializable
    data class Ping(
        @SerializedName("type") val type: String = "ping"
    ) : WsMessage()

    @Serializable
    data class Pong(
        @SerializedName("type") val type: String = "pong"
    ) : WsMessage()
}

@Serializable
data class CameraState(
    @SerializedName("fps") val fps: Double,
    @SerializedName("detect_fps") val detectFps: Double,
    @SerializedName("detection_enabled") val detectionEnabled: Boolean,
    @SerializedName("motion_enabled") val motionEnabled: Boolean,
    @SerializedName("audio_enabled") val audioEnabled: Boolean
)

@Serializable
data class EventData(
    @SerializedName("id") val id: String,
    @SerializedName("camera") val camera: String,
    @SerializedName("label") val label: String,
    @SerializedName("start_time") val startTime: Double,
    @SerializedName("end_time") val endTime: Double?,
    @SerializedName("score") val score: Double,
    @SerializedName("box") val box: List<Float>?,
    @SerializedName("has_clip") val hasClip: Boolean,
    @SerializedName("has_snapshot") val hasSnapshot: Boolean
)