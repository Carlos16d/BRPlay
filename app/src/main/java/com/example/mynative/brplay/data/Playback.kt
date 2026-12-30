package com.example.mynative.brplay.data

fun Movie.firstPlayableUrl(): String? {
    videoUrls.firstOrNull { it.isNotBlank() }?.let { return it }
    magnetUri?.takeIf { it.isNotBlank() }?.let { return it }
    torrentUrl?.takeIf { it.isNotBlank() }?.let { return it }
    episodes.forEach { ep ->
        ep.videoUrls.firstOrNull { it.isNotBlank() }?.let { return it }
        ep.magnetUri?.takeIf { it.isNotBlank() }?.let { return it }
        ep.torrentUrl?.takeIf { it.isNotBlank() }?.let { return it }
    }
    return trailerUrl.takeIf { it.isNotBlank() }
}

fun Movie.primaryLabel(): String {
    val ep = episodes.firstOrNull { !it.videoUrls.firstOrNull().isNullOrBlank() || !it.magnetUri.isNullOrBlank() || !it.torrentUrl.isNullOrBlank() }
    return if (ep != null) "$title · T${ep.season} Ep ${ep.number}: ${ep.title}" else title
}

fun looksLikeTorrent(url: String): Boolean =
    url.startsWith("magnet:?") || url.endsWith(".torrent", ignoreCase = true)
