package com.example.mynative.brplay.player

import com.example.mynative.brplay.data.looksLikeTorrent

/**
 * Motor nativo de torrent/magnet (libtorrent4j na build).
 *
 * Integração em duas etapas:
 * 1. Dependência nativa já declarada em app/build.gradle.kts.
 * 2. Aqui fica o ponto único de decisão: URLs torrent entram na fila do motor;
 *    a montagem do stream local (HTTP localhost para o ExoPlayer) deve ser
 *    conectada no PlayerScreen quando o serviço estiver testado no aparelho.
 */
object TorrentEngine {
    const val STATUS_PENDENTE = "Motor torrent nativo em integração: salve o magnet/torrent no episódio e teste no release."

    fun supports(url: String): Boolean = looksLikeTorrent(url)

    fun describe(url: String): String =
        if (supports(url)) "Magnet/.torrent detectado. $STATUS_PENDENTE"
        else "URL direta (mp4/HLS)"
}
