package com.frigate.tv.ui.player

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.MediaItemTransformer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.trackselection.TrackSelector
import androidx.media3.exoplayer.upstream.DataSource
import androidx.media3.exoplayer.upstream.DefaultDataSource
import androidx.media3.exoplayer.upstream.DefaultHttpDataSource
import androidx.media3.ui.PlayerView
import com.frigate.tv.di.HiltEntryPoints
import com.frigate.tv.ui.theme.FrigateTVTheme
import com.frigate.tv.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {

    @Inject
    lateinit var cameraRepository: com.frigate.tv.data.repository.CameraRepository

    private var player: ExoPlayer? = null
    private var playerView: PlayerView? = null
    private var mediaUrl: String = ""
    private var cameraName: String = ""
    private var eventId: String = ""
    private val uiScope = CoroutineScope(Dispatchers.Main)

    companion object {
        fun createIntent(
            context: Context,
            cameraName: String,
            streamUrl: String
        ): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra("camera_name", cameraName)
                putExtra("camera_stream_url", streamUrl)
                putExtra("is_live", true)
            }
        }

        fun createEventIntent(
            context: Context,
            eventId: String,
            cameraName: String
        ): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra("event_id", eventId)
                putExtra("camera_name", cameraName)
                putExtra("is_live", false)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        cameraName = intent.getStringExtra("camera_name") ?: ""
        mediaUrl = intent.getStringExtra("camera_stream_url") ?: ""
        eventId = intent.getStringExtra("event_id") ?: ""
        val isLive = intent.getBooleanExtra("is_live", true)

        setContent {
            FrigateTVTheme {
                PlayerScreen(
                    cameraName = cameraName,
                    mediaUrl = mediaUrl,
                    eventId = eventId,
                    isLive = isLive,
                    onBack = { finish() }
                )
            }
        }

        initializePlayer(isLive)
    }

    private fun initializePlayer(isLive: Boolean) {
        val trackSelector = DefaultTrackSelector(this)
        player = ExoPlayer.Builder(this)
            .setTrackSelector(trackSelector)
            .build()

        val mediaItem = if (isLive) {
            MediaItem.fromUri(mediaUrl)
                .buildUpon()
                .setLiveConfiguration(MediaItem.LiveConfiguration.Builder().build())
                .build()
        } else {
            MediaItem.fromUri(mediaUrl)
        }

        player?.setMediaItem(mediaItem)
        player?.prepare()
        player?.playWhenReady = true

        player?.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                AppLogger.e("PlayerActivity", "Playback error: ${error.message}")
            }

            override fun onPlaybackStateChanged(@Player.State state: Int) {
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
        uiScope.cancel()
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
        // Handle media keys
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> {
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
                player?.seekTo(player?.currentPosition!! + 10000)
                true
            }
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                player?.seekTo(maxOf(0, player?.currentPosition!! - 10000))
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }
}

@Composable
fun PlayerScreen(
    cameraName: String,
    mediaUrl: String,
    eventId: String,
    isLive: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val playerView = remember { PlayerView(context).apply {
        layoutParams = android.view.ViewGroup.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )
        setControllerVisibilityListener(androidx.media3.ui.PlayerView.ControllerVisibilityListener { visibility ->
            // Handle controller visibility changes
        })
    } }

    val isPlaying by remember { mutableStateOf(true) }
    val isFullscreen by remember { mutableStateOf(true) }
    val showControls by remember { mutableStateOf(true) }
    val currentPosition by remember { mutableStateOf(0L) }
    val duration by remember { mutableStateOf(0L) }

    // Update position
    androidx.compose.runtime.LaunchedEffect(playerView.player) {
        playerView.player?.let { player ->
            while (true) {
                kotlinx.coroutines.delay(500)
                currentPosition = player.currentPosition
                duration = player.duration
                isPlaying = player.playWhenReady
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // PlayerView (AndroidView)
            androidx.compose.ui.viewinterop.AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { playerView },
                update = { it.player = playerView.player }
            )

            // Top App Bar
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                title = {
                    Text(
                        text = if (eventId.isNotBlank()) "Event: $eventId" else cameraName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(com.frigate.tv.R.string.back)
                        )
                    }
                },
                actions = {
                    if (isLive) {
                        IconButton(onClick = { /* Refresh stream */ }) {
                            Icon(
                                imageVector = Icons.Default.Replay,
                                contentDescription = stringResource(com.frigate.tv.R.string.refresh_stream)
                            )
                        }
                    }
                    IconButton(onClick = { isFullscreen = !isFullscreen }) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = if (isFullscreen) "Exit fullscreen" else "Enter fullscreen"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )

            // Bottom Controls
            if (showControls) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Progress Bar
                    if (!isLive && duration > 0) {
                        androidx.compose.material3.Slider(
                            value = (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { value ->
                                playerView.player?.seekTo((value * duration).toLong())
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 48.dp),
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            )
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Time display
                    if (!isLive) {
                        Text(
                            text = "${formatTime(currentPosition)} / ${formatTime(duration)}",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Control Buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { playerView.player?.seekTo(maxOf(0, currentPosition - 10000)) }) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Rewind 10s"
                            )
                        }
                        IconButton(
                            onClick = {
                                playerView.player?.let { p -> p.playWhenReady = !p.playWhenReady }
                            },
                            modifier = Modifier.size(64.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        IconButton(onClick = { playerView.player?.seekTo(currentPosition + 10000) }) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Forward 10s"
                            )
                        }
                        IconButton(onClick = { playerView.player?.stop() }) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Stop"
                            )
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