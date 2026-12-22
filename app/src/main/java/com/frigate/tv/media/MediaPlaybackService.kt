package com.frigate.tv.media

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaButtonReceiver
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommandGroup
import androidx.media3.session.SessionResult
import com.frigate.tv.util.AppLogger
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class MediaPlaybackService : MediaSessionService() {

    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        initializePlayer()
        initializeMediaSession()
    }

    private fun initializePlayer() {
        exoPlayer = ExoPlayer.Builder(this).build()
        exoPlayer?.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                AppLogger.e("MediaPlaybackService", "Playback error: ${error.message}")
            }

            override fun onPlaybackStateChanged(@Player.State state: Int) {
                mediaSession?.setPlaybackState(
                    androidx.media3.common.PlaybackStateCompat.Builder()
                        .setState(state, exoPlayer?.currentPosition ?: 0, exoPlayer?.playbackSpeed ?: 1f)
                        .build()
                )
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                mediaSession?.setPlaybackState(
                    androidx.media3.common.PlaybackStateCompat.Builder()
                        .setState(
                            if (isPlaying) Player.STATE_PLAYING else Player.STATE_PAUSED,
                            exoPlayer?.currentPosition ?: 0,
                            exoPlayer?.playbackSpeed ?: 1f
                        )
                        .build()
                )
            }
        })
    }

    private fun initializeMediaSession() {
        val sessionCommands = SessionCommandGroup(
            SessionCommand.SESSION_COMMAND_PLAY,
            SessionCommand.SESSION_COMMAND_PAUSE,
            SessionCommand.SESSION_COMMAND_STOP,
            SessionCommand.SESSION_COMMAND_SEEK_TO,
            SessionCommand.SESSION_COMMAND_SKIP_TO_NEXT,
            SessionCommand.SESSION_COMMAND_SKIP_TO_PREVIOUS,
            SessionCommand.SESSION_COMMAND_SET_REPEAT_MODE,
            SessionCommand.SESSION_COMMAND_SET_SHUFFLE_MODE
        )

        mediaSession = MediaSession.Builder(this, exoPlayer!!)
            .setId("frigate_tv_session")
            .setSessionCommands(sessionCommands)
            .setCallback(object : MediaSession.Callback() {
                override fun onAddMediaItems(
                    controller: MediaController,
                    mediaItems: List<MediaItem>
                ): ListenableFuture<SessionResult> {
                    mediaItems.forEach { exoPlayer?.addMediaItem(it) }
                    return com.google.common.util.concurrent.Futures.immediateFuture(
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    )
                }

                override fun onSetMediaItem(
                    controller: MediaController,
                    mediaItem: MediaItem
                ): ListenableFuture<SessionResult> {
                    exoPlayer?.setMediaItem(mediaItem)
                    exoPlayer?.prepare()
                    return com.google.common.util.concurrent.Futures.immediateFuture(
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    )
                }
            })
            .build()
    }

    override fun onGetSession(controllerInfo: MediaController.ControllerInfo): MediaSession {
        return mediaSession!!
    }

    override fun onDestroy() {
        mediaSession?.release()
        exoPlayer?.release()
        super.onDestroy()
    }

    companion object {
        fun startPlayback(context: Context, mediaUrl: String, title: String) {
            val intent = Intent(context, MediaPlaybackService::class.java).apply {
                action = "PLAY"
                putExtra("media_url", mediaUrl)
                putExtra("media_title", title)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}