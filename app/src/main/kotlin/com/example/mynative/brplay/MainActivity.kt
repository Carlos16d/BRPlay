package com.example.mynative.brplay

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.method.ScrollingMovementMethod
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import com.frostwire.jlibtorrent.*
import com.frostwire.jlibtorrent.alerts.Alert
import com.frostwire.jlibtorrent.alerts.AlertType
import com.frostwire.jlibtorrent.alerts.PieceFinishedAlert
import com.frostwire.jlibtorrent.swig.*
import kotlinx.coroutines.*
import java.io.*
import java.net.ServerSocket
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : AppCompatActivity() {

    private lateinit var playerView: androidx.media3.ui.PlayerView
    private lateinit var bufferStatusArea: LinearLayout
    private lateinit var txtBufferStatus: TextView
    private lateinit var progressBuffer: ProgressBar
    private lateinit var txtBufferDetail: TextView
    private lateinit var inputMagnet: EditText
    private lateinit var btnPlay: Button
    private lateinit var btnCopyLogs: Button
    private lateinit var txtLogs: TextView
    private lateinit var txtLogCount: TextView
    private lateinit var logScroll: ScrollView

    private lateinit var sessionManager: SessionManager
    private var torrentHandle: TorrentHandle? = null
    private var isDownloading = false
    private var isPaused = false
    private var downloadJob: Job? = null
    private var player: ExoPlayer? = null

    private val logLines = mutableListOf<String>()
    private val logLock = Any()
    private var logLineCount = 0
    private val TAG = "BRPlay"

    private var totalPieces = 0
    private var pieceLength = 0L
    private var totalSize = 0L
    private var videoFile: File? = null
    private var playbackStarted = false

    // ===== 4 PEÇAS SIMULTÂNEAS - MODO TURBO =====
    private val SIMULTANEOUS = 4
    
    private val piecesDownloaded = mutableSetOf<Int>()
    private var piecesDownloadedCount = 0
    private var nextPieceToActivate = 0
    private val activePieces = mutableSetOf<Int>()

    private val pendingPieces = mutableListOf<Int>()
    private var lastPieceLogTime = 0L

    private val isRunning = AtomicBoolean(true)
    private val handler = Handler(Looper.getMainLooper())
    private val isSeeking = AtomicBoolean(false)
    private val seekTarget = AtomicInteger(-1)
    private val bufferReady = AtomicBoolean(false)
    private val playerStarted = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var videoRaf: RandomAccessFile? = null
    private var serverPort = 0
    private var serverThread: Thread? = null

    private var lastStatLogTime = 0L
    private var lastStatPieces = 0
    
    // Novo: Para receber magnet de outras telas
    private var autoStartMagnet: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        initViews()
        initTorrentSession()
        setupListeners()
        addLog("🚀 BRPlay v20 - INTEGRADO")
        addLog("⚡ Player lê apenas peças baixadas")
        
        // NOVO: Verifica se foi aberto com um magnet link
        checkForIncomingMagnet()
    }
    
    private fun checkForIncomingMagnet() {
        val magnetUrl = intent.getStringExtra("magnet")
        if (magnetUrl != null && magnetUrl.isNotEmpty()) {
            addLog("📥 Recebido magnet de outra tela")
            inputMagnet.setText(magnetUrl)
            autoStartMagnet = magnetUrl
            
            // Auto inicia após 500ms
            handler.postDelayed({
                startStreaming(magnetUrl)
            }, 500)
        }
    }

    private fun initViews() {
        playerView = findViewById(R.id.playerView)
        bufferStatusArea = findViewById(R.id.bufferStatusArea)
        txtBufferStatus = findViewById(R.id.txtBufferStatus)
        progressBuffer = findViewById(R.id.progressBuffer)
        txtBufferDetail = findViewById(R.id.txtBufferDetail)
        inputMagnet = findViewById(R.id.inputMagnet)
        btnPlay = findViewById(R.id.btnPlay)
        btnCopyLogs = findViewById(R.id.btnCopyLogs)
        txtLogs = findViewById(R.id.txtLogs)
        txtLogCount = findViewById(R.id.txtLogCount)
        logScroll = findViewById(R.id.logScroll)
        txtLogs.movementMethod = ScrollingMovementMethod()
        
        // Se foi passado magnet via intent, preenche o campo
        val magnetUrl = intent.getStringExtra("magnet")
        if (magnetUrl != null && magnetUrl.isNotEmpty()) {
            inputMagnet.setText(magnetUrl)
        }
    }

    private fun setupListeners() {
        btnPlay.setOnClickListener {
            val u = inputMagnet.text.toString().trim()
            if (u.isNotEmpty()) {
                if (!isDownloading) startStreaming(u) else togglePause()
            } else {
                Toast.makeText(this, "Cole um link Magnet primeiro!", Toast.LENGTH_SHORT).show()
            }
        }
        btnCopyLogs.setOnClickListener { copyLogsToClipboard() }
        
        // NOVO: Botão voltar (se veio de outra tela)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun initTorrentSession() {
        try {
            sessionManager = SessionManager()
            
            val sp = SettingsPack()
            
            // Conexões MASSIVAS
            sp.setInteger(settings_pack.int_types.connections_limit.swigValue(), 8000)
            sp.setInteger(settings_pack.int_types.connections_slack.swigValue(), 3000)
            sp.setInteger(settings_pack.int_types.torrent_connect_boost.swigValue(), 2000)
            sp.setInteger(settings_pack.int_types.active_downloads.swigValue(), 200)
            sp.setInteger(settings_pack.int_types.active_seeds.swigValue(), 0)
            sp.setInteger(settings_pack.int_types.active_limit.swigValue(), 500)
            sp.setInteger(settings_pack.int_types.active_tracker_limit.swigValue(), 3000)
            sp.setInteger(settings_pack.int_types.active_dht_limit.swigValue(), 3000)
            sp.setInteger(settings_pack.int_types.active_lsd_limit.swigValue(), 1000)
            
            sp.setInteger(settings_pack.int_types.download_rate_limit.swigValue(), 0)
            sp.setInteger(settings_pack.int_types.upload_rate_limit.swigValue(), 0)
            sp.setInteger(settings_pack.int_types.dht_upload_rate_limit.swigValue(), 0)
            
            // TIMEOUTS AGRESSIVOS
            sp.setInteger(settings_pack.int_types.request_timeout.swigValue(), 2)
            sp.setInteger(settings_pack.int_types.peer_timeout.swigValue(), 20)
            sp.setInteger(settings_pack.int_types.peer_connect_timeout.swigValue(), 3)
            sp.setInteger(settings_pack.int_types.min_reconnect_time.swigValue(), 0)
            sp.setInteger(settings_pack.int_types.max_failcount.swigValue(), 2)
            sp.setInteger(settings_pack.int_types.inactivity_timeout.swigValue(), 120)
            sp.setInteger(settings_pack.int_types.handshake_timeout.swigValue(), 3)
            
            // UNCHOKE MÁXIMO
            sp.setInteger(settings_pack.int_types.unchoke_slots_limit.swigValue(), 800)
            sp.setInteger(settings_pack.int_types.num_optimistic_unchoke_slots.swigValue(), 200)
            sp.setInteger(settings_pack.int_types.choking_algorithm.swigValue(), 1)
            sp.setInteger(settings_pack.int_types.seed_choking_algorithm.swigValue(), 1)
            sp.setInteger(settings_pack.int_types.mixed_mode_algorithm.swigValue(), 0)
            
            // BUFFERS GIGANTES
            sp.setInteger(settings_pack.int_types.max_queued_disk_bytes.swigValue(), 1000 * 1024 * 1024)
            sp.setInteger(settings_pack.int_types.send_buffer_watermark.swigValue(), 10 * 1024 * 1024)
            sp.setInteger(settings_pack.int_types.send_socket_buffer_size.swigValue(), 8 * 1024 * 1024)
            sp.setInteger(settings_pack.int_types.recv_socket_buffer_size.swigValue(), 16 * 1024 * 1024)
            sp.setInteger(settings_pack.int_types.max_peer_recv_buffer_size.swigValue(), 16 * 1024 * 1024)
            
            sp.setInteger(settings_pack.int_types.tick_interval.swigValue(), 5)
            sp.setInteger(settings_pack.int_types.max_peerlist_size.swigValue(), 200000)
            sp.setInteger(settings_pack.int_types.whole_pieces_threshold.swigValue(), 1)
            
            // Booleans
            sp.setBoolean(settings_pack.bool_types.allow_multiple_connections_per_ip.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.allow_multiple_connections_per_pid.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.announce_to_all_trackers.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.announce_to_all_tiers.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.prefer_udp_trackers.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.smooth_connects.swigValue(), false)
            sp.setBoolean(settings_pack.bool_types.rate_limit_ip_overhead.swigValue(), false)
            sp.setBoolean(settings_pack.bool_types.no_connect_privileged_ports.swigValue(), false)
            sp.setBoolean(settings_pack.bool_types.enable_upnp.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.enable_natpmp.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.enable_lsd.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.enable_dht.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.dht_aggressive_lookups.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.validate_https_trackers.swigValue(), false)
            sp.setBoolean(settings_pack.bool_types.disk_disable_copy_on_write.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.seeding_outgoing_connections.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.send_redundant_have.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.report_true_downloaded.swigValue(), true)
            sp.setBoolean(settings_pack.bool_types.strict_end_game_mode.swigValue(), true)
            
            sessionManager.applySettings(sp)
            sessionManager.start()
            sessionManager.startDht()
            
            addLog("✅ Turbo: 8000 conex | unchoke:800 | tick:5ms | timeout:2s")

            sessionManager.addListener(object : AlertListener {
                override fun types() = intArrayOf(AlertType.PIECE_FINISHED.swig())
                
                override fun alert(alert: Alert<*>) {
                    val piece = (alert as PieceFinishedAlert).pieceIndex()
                    if (piece < 0 || piece >= totalPieces) return
                    
                    piecesDownloaded.add(piece)
                    piecesDownloadedCount = piecesDownloaded.size
                    
                    synchronized(activePieces) { activePieces.remove(piece) }
                    synchronized(pendingPieces) { pendingPieces.add(piece) }
                    
                    val now = System.currentTimeMillis()
                    synchronized(pendingPieces) {
                        if (pendingPieces.size >= 4 || (now - lastPieceLogTime > 200 && pendingPieces.isNotEmpty())) {
                            val sorted = pendingPieces.sorted()
                            val pct = if (totalPieces > 0) (piecesDownloadedCount * 100 / totalPieces) else 0
                            addLog("📦 [${sorted.joinToString(",")}] ($piecesDownloadedCount/$totalPieces ${pct}%)")
                            pendingPieces.clear(); lastPieceLogTime = now
                        }
                    }
                    
                    fillActivePieces()
                    
                    if (isSeeking.get() && piece == seekTarget.get()) {
                        isSeeking.set(false); seekTarget.set(-1)
                        addLog("🎯 Seek OK!")
                        runOnUiThread {
                            bufferStatusArea.visibility = View.GONE
                            player?.play()
                        }
                    }
                    
                    runOnUiThread {
                        if (progressBuffer.max > 0) progressBuffer.progress = piecesDownloadedCount
                        val activeStr = synchronized(activePieces) { activePieces.sorted().joinToString(",") }
                        txtBufferDetail.text = "[$activeStr] | $piecesDownloadedCount/$totalPieces"
                    }
                    
                    checkReadyToPlay()
                }
            })
        } catch (e: Exception) { 
            addLog("❌ Erro: ${e.message}")
        }
    }

    private fun fillActivePieces() {
        val th = torrentHandle ?: return
        
        synchronized(activePieces) {
            activePieces.removeAll { piecesDownloaded.contains(it) }
            
            while (activePieces.size < SIMULTANEOUS && nextPieceToActivate < totalPieces) {
                val piece = nextPieceToActivate
                if (!piecesDownloaded.contains(piece) && !activePieces.contains(piece)) {
                    activePieces.add(piece)
                    th.piecePriority(piece, Priority.SEVEN)
                    th.setPieceDeadline(piece, 50)
                }
                nextPieceToActivate++
            }
            
            if (totalPieces > 0 && !piecesDownloaded.contains(totalPieces - 1) && !activePieces.contains(totalPieces - 1)) {
                th.piecePriority(totalPieces - 1, Priority.SEVEN)
                th.setPieceDeadline(totalPieces - 1, 100)
                activePieces.add(totalPieces - 1)
            }
        }
    }

    private fun resetToPiece(piece: Int) {
        val th = torrentHandle ?: return
        
        synchronized(activePieces) {
            for (p in activePieces) {
                if (!piecesDownloaded.contains(p)) th.piecePriority(p, Priority.IGNORE)
            }
            activePieces.clear()
            nextPieceToActivate = piece
            
            for (i in 0 until SIMULTANEOUS) {
                val p = piece + i
                if (p < totalPieces && !piecesDownloaded.contains(p)) {
                    activePieces.add(p)
                    th.piecePriority(p, Priority.SEVEN)
                    th.setPieceDeadline(p, 25)
                }
            }
            
            if (totalPieces > 0 && !piecesDownloaded.contains(totalPieces - 1)) {
                th.piecePriority(totalPieces - 1, Priority.SEVEN)
                th.setPieceDeadline(totalPieces - 1, 100)
                activePieces.add(totalPieces - 1)
            }
        }
    }

    private fun startStreaming(magnet: String) {
        if (torrentHandle != null) {
            isPaused = false; isDownloading = true
            btnPlay.text = "⏹️ Parar"
            torrentHandle!!.unsetFlags(TorrentFlags.UPLOAD_MODE)
            fillActivePieces()
            return
        }

        isDownloading = true; isPaused = false; playbackStarted = false
        piecesDownloaded.clear(); piecesDownloadedCount = 0
        pendingPieces.clear(); lastPieceLogTime = 0L
        nextPieceToActivate = 0
        synchronized(activePieces) { activePieces.clear() }
        isSeeking.set(false); seekTarget.set(-1)
        bufferReady.set(false); playerStarted.set(false)
        lastStatLogTime = 0L; lastStatPieces = 0
        
        btnPlay.text = "⏹️ Parar"; btnPlay.isEnabled = false
        bufferStatusArea.visibility = View.VISIBLE; playerView.visibility = View.GONE
        progressBuffer.visibility = View.VISIBLE; progressBuffer.isIndeterminate = true
        releasePlayer()

        val dir = File(getExternalFilesDir(null), "StreamingCache")
        if (!dir.exists()) dir.mkdirs()

        downloadJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                val tmp = File(dir, "temp")
                if (!tmp.exists()) tmp.mkdirs()
                
                addLog("🔍 Metadados (5s)...")
                var meta = sessionManager.fetchMagnet(magnet, 5, tmp)
                if (meta == null) {
                    sessionManager.startDht(); delay(200)
                    addLog("🔄 DHT (7s)...")
                    meta = sessionManager.fetchMagnet(magnet, 7, tmp)
                }
                if (meta == null) {
                    addLog("🔄 Última (10s)...")
                    meta = sessionManager.fetchMagnet(magnet, 10, tmp)
                }
                
                if (meta == null) {
                    withContext(Dispatchers.Main) {
                        addLog("❌ Falha ao obter metadados")
                        btnPlay.isEnabled = true
                        btnPlay.text = "▶️ Transmitir"
                        progressBuffer.visibility = View.GONE
                        bufferStatusArea.visibility = View.GONE
                        Toast.makeText(this@MainActivity, "Falha ao carregar torrent", Toast.LENGTH_SHORT).show()
                    }
                    isDownloading = false
                    return@launch
                }

                val ti = TorrentInfo(meta)
                totalPieces = ti.numPieces()
                pieceLength = ti.pieceLength().toLong()
                totalSize = ti.totalSize()
                videoFile = File(dir, ti.files().filePath(0))
                
                addLog("📦 ${ti.name()} | ${formatBytes(totalSize)} | $totalPieces peças")

                val trackers = listOf(
                    "udp://tracker.opentrackr.org:1337/announce",
                    "udp://tracker.coppersurfer.tk:6969/announce",
                    "udp://tracker.leechers-paradise.org:6969/announce",
                    "udp://9.rarbg.to:2710/announce",
                    "udp://tracker.internetwarriors.net:1337/announce",
                    "udp://open.stealth.si:80/announce",
                    "udp://tracker.torrent.eu.org:451/announce",
                    "udp://tracker.moeking.me:6969/announce",
                    "udp://explodie.org:6969/announce",
                    "udp://tracker.dler.org:6969/announce"
                )

                sessionManager.download(ti, dir, null, null, null, TorrentFlags.AUTO_MANAGED)
                delay(200)
                torrentHandle = sessionManager.find(ti)

                if (torrentHandle != null) {
                    val th = torrentHandle!!
                    th.setDownloadLimit(0)
                    th.setUploadLimit(0)
                    th.swig().set_max_connections(5000)
                    th.swig().set_max_uploads(5000)
                    
                    for (t in trackers) {
                        try { th.addTracker(AnnounceEntry(t)) } catch (_: Exception) {}
                    }
                    
                    for (i in 0 until totalPieces) th.piecePriority(i, Priority.IGNORE)
                    fillActivePieces()
                    
                    addLog("⚡ 4 peças ativadas (deadline 50ms)")
                    
                    th.forceReannounce(0, -1, TorrentHandle.IGNORE_MIN_INTERVAL.or_(TorrentHandle.HIGH_PRIORITY))
                    th.forceDHTAnnounce()
                    
                    withContext(Dispatchers.Main) {
                        btnPlay.isEnabled = true
                        txtBufferStatus.text = "📥 Turbo..."
                        progressBuffer.isIndeterminate = false
                        progressBuffer.max = totalPieces
                        progressBuffer.progress = 0
                    }
                }

                var lastReannounce = 0L
                while (coroutineContext.isActive && isDownloading) {
                    val th = torrentHandle ?: break
                    val st = th.status()
                    val now = System.currentTimeMillis()

                    if (now - lastReannounce > 1500) {
                        th.forceReannounce(0, -1, TorrentHandle.IGNORE_MIN_INTERVAL.or_(TorrentHandle.HIGH_PRIORITY))
                        th.forceDHTAnnounce()
                        lastReannounce = now
                    }
                    
                    if (!isSeeking.get()) fillActivePieces()

                    withContext(Dispatchers.Main) {
                        val activeStr = synchronized(activePieces) { activePieces.sorted().joinToString(",") }
                        txtBufferStatus.text = if (isSeeking.get()) "🎯 Seek" else "📥 [$activeStr]"
                        txtBufferDetail.text = "⬇ ${formatSpeed(st.downloadRate())} | 👥 ${st.numPeers()}p | $piecesDownloadedCount/$totalPieces"
                        if (!progressBuffer.isIndeterminate) progressBuffer.progress = piecesDownloadedCount
                    }

                    if (now - lastStatLogTime > 2000) {
                        val newPieces = piecesDownloadedCount - lastStatPieces
                        val timeDiff = (now - lastStatLogTime) / 1000f
                        val avgSpeed = if (timeDiff > 0) String.format("%.1f pcs/s", newPieces / timeDiff) else "-"
                        val mbps = st.downloadRate() * 8.0 / 1000000
                        addLog("⚡ $avgSpeed | ↓${formatSpeed(st.downloadRate())} (~${String.format("%.1f", mbps)} Mbps) | 👥${st.numPeers()}p | $piecesDownloadedCount/$totalPieces")
                        lastStatLogTime = now
                        lastStatPieces = piecesDownloadedCount
                    }
                    delay(100)
                }
            } catch (e: CancellationException) {
                addLog("⏹️ Cancelado")
            } catch (e: Exception) {
                addLog("❌ ${e.message}")
                Log.e(TAG, "Erro", e)
            } finally {
                withContext(Dispatchers.Main) {
                    btnPlay.text = if (isPaused) "▶️ Continuar" else "▶️ Transmitir"
                    btnPlay.isEnabled = true
                }
            }
        }
    }

    private fun togglePause() {
        isPaused = !isPaused
        torrentHandle?.let {
            if (isPaused) {
                it.setFlags(TorrentFlags.UPLOAD_MODE.or_(TorrentFlags.AUTO_MANAGED))
                btnPlay.text = "▶️ Continuar"
            } else {
                it.unsetFlags(TorrentFlags.UPLOAD_MODE)
                btnPlay.text = "⏹️ Parar"
                fillActivePieces()
            }
        }
    }

    private fun checkReadyToPlay() {
        if (playbackStarted || !bufferReady.compareAndSet(false, true)) return
        val h = torrentHandle ?: return
        try {
            for (i in 0 until minOf(8, totalPieces)) {
                if (!h.havePiece(i)) {
                    bufferReady.set(false)
                    return
                }
            }
            if (totalPieces > 0 && !h.havePiece(totalPieces - 1)) {
                bufferReady.set(false)
                return
            }
            
            addLog("✅ Buffer pronto! (${piecesDownloadedCount} peças)")
            runOnUiThread { startPlayback() }
        } catch (e: Exception) {
            bufferReady.set(false)
        }
    }

    private fun startPlayback() {
        if (playbackStarted) return
        playbackStarted = true
        try {
            videoRaf = RandomAccessFile(videoFile, "r")
            serverSocket = ServerSocket(0)
            serverPort = serverSocket!!.localPort
            
            serverThread = Thread {
                while (isRunning.get() && serverSocket != null && !serverSocket!!.isClosed) {
                    try {
                        val client = serverSocket!!.accept()
                        Thread {
                            try {
                                serveHTTP(client)
                            } catch (_: Exception) {}
                        }.start()
                    } catch (e: Exception) {
                        if (isRunning.get()) break
                    }
                }
            }
            serverThread!!.start()
            Thread.sleep(200)
            
            player = ExoPlayer.Builder(this)
                .setLoadControl(
                    DefaultLoadControl.Builder()
                        .setBackBuffer(0, false)
                        .setBufferDurationsMs(200, 1000, 200, 200)
                        .build()
                )
                .build()
            playerView.player = player

            player!!.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    handler.postDelayed({
                        try {
                            player?.prepare()
                            player?.play()
                        } catch (_: Exception) {}
                    }, 200)
                }
                
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY) {
                        runOnUiThread {
                            playerView.visibility = View.VISIBLE
                            bufferStatusArea.visibility = View.GONE
                            progressBuffer.visibility = View.GONE
                        }
                        if (!playerStarted.getAndSet(true)) {
                            addLog("🎬 Player OK | ⏱ ${(player?.duration ?: 0) / 1000}s")
                        }
                    }
                }
            })

            player!!.setMediaItem(MediaItem.fromUri(Uri.parse("http://127.0.0.1:$serverPort/video")))
            player!!.prepare()
            player!!.play()
        } catch (e: Exception) {
            playbackStarted = false
            bufferReady.set(false)
        }
    }

    private fun serveHTTP(client: Socket) {
        try {
            val input = BufferedReader(InputStreamReader(client.getInputStream()))
            val output = BufferedOutputStream(client.getOutputStream())
            if (input.readLine() == null) {
                client.close()
                return
            }
            
            var rangeStart = 0L
            var rangeEnd = totalSize - 1
            var line = input.readLine()
            while (line != null && line.isNotEmpty()) {
                if (line.startsWith("Range: bytes=")) {
                    val r = line.substringAfter("bytes=").trim()
                    rangeStart = r.substringBefore("-").toLongOrNull() ?: 0
                    val e = r.substringAfter("-").trim()
                    if (e.isNotEmpty()) rangeEnd = e.toLongOrNull() ?: (totalSize - 1)
                }
                line = input.readLine()
            }
            
            val pieceAtual = (rangeStart / pieceLength).toInt()
            
            if (!isSeeking.get() && pieceAtual in 0 until totalPieces) {
                if (!piecesDownloaded.contains(pieceAtual)) {
                    isSeeking.set(true)
                    seekTarget.set(pieceAtual)
                    resetToPiece(pieceAtual)
                    addLog("🎯 Seek: $pieceAtual")
                    runOnUiThread {
                        bufferStatusArea.visibility = View.VISIBLE
                        txtBufferStatus.text = "🎯 Buscando..."
                        player?.pause()
                    }
                }
            }
            
            if (isSeeking.get() && pieceAtual == seekTarget.get()) {
                var wait = 0
                while (wait < 750 && torrentHandle?.havePiece(pieceAtual) != true && isRunning.get()) {
                    Thread.sleep(40)
                    wait++
                }
            }
            
            if (torrentHandle?.havePiece(pieceAtual) != true) {
                output.write("HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nRetry-After: 1\r\n\r\n".toByteArray())
                output.flush()
                client.close()
                return
            }
            
            var availableBytes = 0L
            var currentPos = rangeStart
            val startPiece = (rangeStart / pieceLength).toInt()
            val endPiece = minOf((rangeEnd / pieceLength).toInt(), totalPieces - 1)
            
            for (piece in startPiece..endPiece) {
                if (torrentHandle?.havePiece(piece) == true) {
                    val pieceStart = piece.toLong() * pieceLength
                    val pieceEnd = minOf(pieceStart + pieceLength, totalSize)
                    
                    if (currentPos < pieceStart) break
                    
                    val available = minOf(pieceEnd - currentPos, rangeEnd - currentPos + 1)
                    availableBytes += available
                    currentPos += available
                } else {
                    break
                }
            }
            
            if (availableBytes == 0L) {
                output.write("HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nRetry-After: 1\r\n\r\n".toByteArray())
                output.flush()
                client.close()
                return
            }
            
            val contentEnd = rangeStart + availableBytes - 1
            val contentLength = availableBytes
            
            output.write("HTTP/1.1 206 Partial Content\r\nContent-Range: bytes $rangeStart-$contentEnd/$totalSize\r\nContent-Length: $contentLength\r\nContent-Type: video/mp4\r\n\r\n".toByteArray())
            
            val buf = ByteArray(256 * 1024)
            var sent = 0L
            synchronized(videoRaf!!) {
                videoRaf!!.seek(rangeStart)
                while (sent < contentLength && isRunning.get()) {
                    val r = videoRaf!!.read(buf, 0, minOf(buf.size, (contentLength - sent).toInt()))
                    if (r <= 0) break
                    output.write(buf, 0, r)
                    sent += r
                }
            }
            output.flush()
            client.close()
        } catch (e: Exception) {
            try {
                client.close()
            } catch (_: Exception) {}
        }
    }

    private fun releasePlayer() {
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {}
        player = null
        playerView.player = null
        playerStarted.set(false)
        try {
            serverSocket?.close()
        } catch (_: Exception) {}
        serverSocket = null
        serverThread?.interrupt()
        serverThread = null
        try {
            videoRaf?.close()
        } catch (_: Exception) {}
        videoRaf = null
    }

    private fun addLog(m: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        synchronized(logLock) {
            logLines.add("[$ts] $m")
            logLineCount++
            if (logLines.size > 500) logLines.removeAt(0)
        }
        runOnUiThread {
            synchronized(logLock) {
                txtLogs.text = logLines.joinToString("\n")
                txtLogCount.text = "$logLineCount linhas"
            }
            logScroll.post {
                logScroll.fullScroll(View.FOCUS_DOWN)
            }
        }
        Log.d(TAG, m)
    }

    private fun copyLogsToClipboard() {
        val text = synchronized(logLock) { logLines.joinToString("\n") }
        (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager)
            .setPrimaryClip(android.content.ClipData.newPlainText("Logs", text))
        Toast.makeText(this, "📋 Copiado!", Toast.LENGTH_SHORT).show()
    }

    private fun formatSpeed(b: Int): String = when {
        b >= 1048576 -> String.format("%.1f MB/s", b / 1048576.0)
        b >= 1024 -> String.format("%.0f KB/s", b / 1024.0)
        else -> "$b B/s"
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024}KB"
        bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)}MB"
        else -> "${bytes / (1024 * 1024 * 1024)}GB"
    }

    override fun onDestroy() {
        isRunning.set(false)
        isDownloading = false
        downloadJob?.cancel()
        releasePlayer()
        try {
            if (::sessionManager.isInitialized) sessionManager.stop()
        } catch (_: Exception) {}
        super.onDestroy()
    }
}