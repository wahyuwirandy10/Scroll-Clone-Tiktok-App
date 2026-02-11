package com.yuyustore.wew

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

class VideoPlayerManager(private val context: Context) {
    private val playerPool = mutableMapOf<String, ExoPlayer>()
    private val maxCachedPlayers = 3

    fun getOrCreatePlayer(url: String): ExoPlayer {
        return playerPool.getOrPut(url) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(url))
                prepare()
                repeatMode = Player.REPEAT_MODE_ONE
                // Pre-buffer video but don't play yet
                playWhenReady = false
            }
        }
    }

    fun preloadVideo(url: String) {
        if (!playerPool.containsKey(url) && playerPool.size < maxCachedPlayers) {
            getOrCreatePlayer(url)
        }
    }

    fun releasePlayer(url: String) {
        playerPool[url]?.release()
        playerPool.remove(url)
    }

    fun trimCache(currentUrl: String, nextUrl: String?) {
        if (playerPool.size > maxCachedPlayers) {
            playerPool.keys.toList().forEach { url ->
                if (url != currentUrl && url != nextUrl) {
                    releasePlayer(url)
                }
            }
        }
    }

    fun release() {
        playerPool.values.forEach { it.release() }
        playerPool.clear()
    }
}