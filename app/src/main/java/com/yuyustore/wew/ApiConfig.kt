package com.yuyustore.wew

import java.net.InetSocketAddress
import java.net.Socket

object ApiConfig {

    private const val PUBLIC_BASE = "https://yuyu.my.id"
    private const val LOCAL_BASE  = "http://192.168.137.1"

    private const val ENDPOINT = "/ex/video/list_video.php"

    // ===== AUTO SELECT URL =====
    val LIST_VIDEO: String
        get() {
            return if (isLocalReachable()) {
                "$LOCAL_BASE$ENDPOINT"
            } else {
                "$PUBLIC_BASE$ENDPOINT"
            }
        }

    // ===== CHECK LOCAL SERVER =====
    private fun isLocalReachable(): Boolean {
        return try {
            val socket = Socket()
            socket.connect(InetSocketAddress("192.168.137.1", 80), 500)
            socket.close()
            true
        } catch (e: Exception) {
            false
        }
    }
}
