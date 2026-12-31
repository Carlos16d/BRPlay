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

    data class MagnetTarget(
        val cleanSource: String,
        val fileIdx: Int = -1,
        val fileName: String = "",
    )

    fun parseMagnetTarget(rawSource: String): MagnetTarget {
        val trimmed = rawSource.trim()
        val markerIdx = trimmed.indexOf("#brplay_")
        if (markerIdx < 0) return MagnetTarget(trimmed)
        val clean = trimmed.substring(0, markerIdx)
        val fragment = trimmed.substring(markerIdx + 1)
        var fileIdx = -1
        var fileName = ""
        fragment.split('&').forEach { part ->
            val eq = part.indexOf('=')
            if (eq > 0) {
                val k = part.substring(0, eq)
                val v = runCatching { java.net.URLDecoder.decode(part.substring(eq + 1), "UTF-8") }.getOrDefault("")
                when (k) {
                    "brplay_fileIdx" -> fileIdx = v.toIntOrNull() ?: -1
                    "brplay_file" -> fileName = v
                }
            }
        }
        return MagnetTarget(clean, fileIdx, fileName)
    }

    fun openMagnetExternally(context: Context, magnetUri: String): Boolean = runCatching {
        val clean = parseMagnetTarget(magnetUri).cleanSource
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
