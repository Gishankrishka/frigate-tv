package com.frigate.tv.ui.player

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.frigate.tv.R
import com.frigate.tv.di.BaseUrl
import com.frigate.tv.ui.theme.FrigateTVTheme
import com.frigate.tv.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import javax.inject.Inject

@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {

    @Inject
    @BaseUrl
    lateinit var baseUrl: String

    private var player: ExoPlayer? = null
    private var mediaUrl: String = ""
    private var cameraName: String = ""
    private var eventId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        cameraName = intent.getStringExtra("camera_name") ?: ""
        eventId = intent.getStringExtra("event_id") ?: ""
        val isLive = intent.getBooleanExtra("is_live", true)

        mediaUrl = intent.getStringExtra("camera_stream_url")
            ?: if (!isLive && eventId.isNotBlank()) {
                val base = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
                "${base}api/events/$eventId/clip.mp4"
            } else {
                ""
            }

        initializePlayer(isLive)

        setContent {
            FrigateTVTheme {
                PlayerScreen(
                    exoPlayer = player,
                    cameraName = cameraName,
                    mediaUrl = mediaUrl,
                    eventId = eventId,
                    isLive = isLive,
                    onBack = { finish() }
                )
            }
        }
    }

    private fun initializePlayer(isLive: Boolean) {
        if (mediaUrl.isBlank()) {
            AppLogger.e("PlayerActivity", "No media URL provided")
            return
        }

        player = ExoPlayer.Builder(this).build()

        val mediaItem = MediaItem.fromUri(mediaUrl)
        player?.setMediaItem(mediaItem)
        player?.prepare()
        player?.playWhenReady = true

        if (isLive) {
            // Keep the live edge tight for HLS streams
            player?.seekToDefaultPosition()
        }

        player?.addListener(object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                AppLogger.e("PlayerActivity", "Playback error: ${error.errorCodeName}: ${error.message}")
            }

            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_BUFFERING -> AppLogger.d("PlayerActivity", "Buffering...")
                    Player.STATE_READY -> AppLogger.d("PlayerActivity", "Ready")
                    Player.STATE_ENDED -> AppLogger.d("PlayerActivity", "Ended")
                }
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        player?.release()
        player = null
    }

    override fun onPause() {
        super.onPause()
        player?.playWhenReady = false
    }

    override fun onResume() {
        super.onResume()
        player?.playWhenReady = true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // Handle media keys from the TV remote
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                player?.let { p -> p.playWhenReady = !p.playWhenReady }
                true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                player?.playWhenReady = true
                true
            }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                player?.playWhenReady = false
                true
            }
            KeyEvent.KEYCODE_MEDIA_STOP -> {
                player?.stop()
                true
            }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                player?.let { p -> p.seekTo(p.currentPosition + 10_000) }
                true
            }
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                player?.let { p -> p.seekTo(maxOf(0, p.currentPosition - 10_000)) }
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }
}

@Composable
fun PlayerScreen(
    exoPlayer: ExoPlayer?,
    cameraName: String,
    mediaUrl: String,
    eventId: String,
    isLive: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var isPlaying by remember { mutableStateOf(exoPlayer?.playWhenReady == true) }
    var currentPosition by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                duration = exoPlayer?.duration ?: 0L
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
        }
    }

    // Poll playback position for the progress bar
    LaunchedEffect(exoPlayer) {
        while (currentCoroutineContext().isActive) {
            currentPosition = exoPlayer?.currentPosition ?: 0L
            delay(500)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (mediaUrl.isBlank()) {
                Text(
                    text = stringResource(R.string.error_loading),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            setPlayer(exoPlayer)
                            useController = false
                            resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                // Top bar: back + title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = Color.White
                        )
                    }
                    Text(
                        text = if (eventId.isNotBlank()) "Event: $eventId" else cameraName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                    // Spacer to keep the title centered
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Spacer(modifier = Modifier.weight(1f))

                // Bottom controls
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!isLive && duration > 0) {
                        Slider(
                            value = (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { value ->
                                exoPlayer?.seekTo((value * duration).toLong())
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 48.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            )
                        )
                        Text(
                            text = "${formatTime(currentPosition)} / ${formatTime(duration)}",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isLive) {
                            IconButton(onClick = {
                                exoPlayer?.seekTo(maxOf(0, currentPosition - 10_000))
                            }) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Rewind 10s",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                exoPlayer?.let { p -> p.playWhenReady = !p.playWhenReady }
                            },
                            modifier = Modifier.size(64.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        if (!isLive) {
                            IconButton(onClick = {
                                exoPlayer?.seekTo(currentPosition + 10_000)
                            }) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Forward 10s",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}