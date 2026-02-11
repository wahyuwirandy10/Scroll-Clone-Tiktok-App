package com.yuyustore.wew

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import kotlin.math.abs

@Composable
fun FeedRoute(modifier: Modifier = Modifier) {

    val context = LocalContext.current
    val playerManager = remember { VideoPlayerManager(context) }

    var videoList by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    // FETCH VIDEO DARI SERVER
    LaunchedEffect(Unit) {
        videoList = fetchVideos()
        loading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            playerManager.release()
        }
    }

    when {
        loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        videoList.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Video tidak ditemukan")
            }
        }

        else -> {
            FeedScreen(
                modifier = modifier,
                videoUrls = videoList,
                playerManager = playerManager
            )
        }
    }
}

// ================= FETCH JSON =================
suspend fun fetchVideos(): List<String> = withContext(Dispatchers.IO) {
    return@withContext try {

        val client = OkHttpClient()
        val request = Request.Builder()
            .url(ApiConfig.LIST_VIDEO)
            .build()

        val response = client.newCall(request).execute()
        val body = response.body?.string() ?: "[]"

        // SAFETY: kalau server kirim HTML, jangan parse
        if (!body.trim().startsWith("[")) {
            println("SERVER RETURN HTML, NOT JSON")
            return@withContext emptyList()
        }

        val jsonArray = JSONArray(body)
        val list = mutableListOf<String>()

        for (i in 0 until jsonArray.length()) {
            list.add(jsonArray.getString(i))
        }

        list

    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}

// ================= FEED SCREEN =================
@Composable
fun FeedScreen(
    modifier: Modifier = Modifier,
    videoUrls: List<String>,
    playerManager: VideoPlayerManager
) {

    if (videoUrls.isEmpty()) return

    val pagerState = rememberPagerState { videoUrls.size }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->

                if (videoUrls.isEmpty()) return@collect

                val nextIndex = page + 1

                if (nextIndex < videoUrls.size) {
                    playerManager.preloadVideo(videoUrls[nextIndex])
                }

                val nextUrl =
                    if (nextIndex < videoUrls.size) videoUrls[nextIndex] else null

                playerManager.trimCache(videoUrls[page], nextUrl)
            }
    }

    Box(modifier.fillMaxSize()) {
        VideoVerticalPager(
            modifier = Modifier.fillMaxSize(),
            state = pagerState,
            videoUrls = videoUrls,
            playerManager = playerManager
        )
    }
}

// ================= PAGER =================
@Composable
fun VideoVerticalPager(
    modifier: Modifier = Modifier,
    state: PagerState,
    videoUrls: List<String>,
    playerManager: VideoPlayerManager
) {

    if (videoUrls.isEmpty()) return

    VerticalPager(state, modifier = modifier) { page ->

        if (page >= videoUrls.size) return@VerticalPager

        val url = videoUrls[page]
        val isVisible = state.currentPage == page
        val player = playerManager.getOrCreatePlayer(url)

        DisposableEffect(page) {
            onDispose {
                val distance = abs(state.currentPage - page)
                if (distance > 2) {
                    playerManager.releasePlayer(url)
                }
            }
        }

        Box(Modifier.fillMaxSize()) {
            VideoItem(
                modifier = Modifier.fillMaxSize(),
                player = player,
                isVisible = isVisible
            )
        }
    }
}
