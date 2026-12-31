package com.example.mynative.brplay.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object TorrentHelpers {
    const val DEFAULT_TORRSERVER_BASE = "http://127.0.0.1:8090"

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(1200, TimeUnit.MILLISECONDS)
        .readTimeout(1500, TimeUnit.MILLISECONDS)
        .build()

    suspend fun isTorrServerRunning(baseUrl: String = DEFAULT_TORRSERVER_BASE): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url("$baseUrl/echo").build()
                probeClient.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        }

    fun buildTorrServerStreamUrl(
        magnetOrTorrentUrl: String,
        fileIndex: Int = 1,
        baseUrl: String = DEFAULT_TORRSERVER_BASE,
    ): String {
        val encoded = URLEncoder.encode(magnetOrTorrentUrl.trim(), "UTF-8")
        return "$baseUrl/stream/stream.mkv?link=$encoded&index=$fileIndex&play"
    }

    fun openMagnetExternally(context: Context, magnetUri: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(magnetUri.trim())).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
