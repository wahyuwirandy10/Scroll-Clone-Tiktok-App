package com.yuyustore.wew

import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

enum class VideoState {
    LOADING,
    READY,
    BUFFERING,
    ERROR
}

@Composable
fun VideoItem(modifier: Modifier = Modifier, player: ExoPlayer, isVisible: Boolean) {
    var videoState by remember { mutableStateOf(VideoState.LOADING) }
    var isPaused by remember { mutableStateOf(false) }
    var showPlayPauseAnimation by remember { mutableStateOf(false) }
    var lastAction by remember { mutableStateOf<PlayPauseAction?>(null) }

    LaunchedEffect(player) {
        videoState = when (player.playbackState) {
            Player.STATE_BUFFERING -> VideoState.BUFFERING
            Player.STATE_READY -> VideoState.READY
            Player.STATE_ENDED -> VideoState.READY
            Player.STATE_IDLE -> VideoState.LOADING
            else -> VideoState.LOADING
        }
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                videoState = when (playbackState) {
                    Player.STATE_BUFFERING -> VideoState.BUFFERING
                    Player.STATE_READY -> VideoState.READY
                    Player.STATE_ENDED -> VideoState.READY
                    Player.STATE_IDLE -> VideoState.LOADING
                    else -> VideoState.LOADING
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                // Only update isPaused when video is ready
                if (videoState == VideoState.READY) {
                    isPaused = !isPlaying
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                videoState = VideoState.ERROR
            }
        }
        player.addListener(listener)
    }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            player.playWhenReady = true
            player.play()
            isPaused = false
        } else {
            player.pause()
            player.playWhenReady = false
        }
    }

    DisposableEffect(player) {
        onDispose {
            player.pause()
        }
    }

    Box(modifier.fillMaxSize()) {
        // Video player
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    this.player = player
                }
            },
            update = { view ->
                if (view.player != player) {
                    view.player = player
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Full-screen clickable overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null // Remove ripple effect
                ) {
                    if (videoState == VideoState.READY) {
                        if (player.isPlaying) {
                            player.pause()
                            lastAction = PlayPauseAction.PAUSE
                        } else {
                            player.play()
                            lastAction = PlayPauseAction.PLAY
                        }
                        showPlayPauseAnimation = true
                    }
                }
        )

        // Persistent pause indicator (small, subtle)
        AnimatedVisibility(
            visible = isPaused && videoState == VideoState.READY && !showPlayPauseAnimation,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_pause),
                contentDescription = "Paused",
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(48.dp)
            )
        }

        // Animated play/pause feedback (shows on tap)
        AnimatedVisibility(
            visible = showPlayPauseAnimation,
            enter = fadeIn(tween(150)) + scaleIn(
                tween(150),
                initialScale = 0.7f
            ),
            exit = fadeOut(tween(150)) + scaleOut(
                tween(150),
                targetScale = 1.3f
            ),
            modifier = Modifier.align(Alignment.Center)
        ) {
            LaunchedEffect(Unit) {
                delay(400) // Show for 400ms
                showPlayPauseAnimation = false
            }

            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(
                        Color.Black.copy(alpha = 0.6f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        id = when (lastAction) {
                            PlayPauseAction.PLAY -> R.drawable.ic_play
                            PlayPauseAction.PAUSE -> R.drawable.ic_pause
                            null -> R.drawable.ic_pause
                        }
                    ),
                    contentDescription = when (lastAction) {
                        PlayPauseAction.PLAY -> "Playing"
                        PlayPauseAction.PAUSE -> "Paused"
                        null -> null
                    },
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        // Loading overlay
        AnimatedVisibility(
            visible = videoState == VideoState.LOADING || videoState == VideoState.BUFFERING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color.White
                )
            }
        }

        // Error state
        AnimatedVisibility(
            visible = videoState == VideoState.ERROR,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Text(
                    text = "Failed to load video",
                    color = Color.White
                )
            }
        }
    }
}

private enum class PlayPauseAction {
    PLAY,
    PAUSE
}
