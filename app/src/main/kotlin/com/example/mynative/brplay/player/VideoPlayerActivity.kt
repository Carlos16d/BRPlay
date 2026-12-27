package com.example.mynative.brplay.player

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.SessionAvailabilityListener
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.example.mynative.brplay.R
import com.google.android.gms.cast.framework.CastButtonFactory
import com.google.android.gms.cast.framework.CastContext
import java.io.File
import java.util.Locale

class VideoPlayerActivity : AppCompatActivity(), SessionAvailabilityListener {

    private lateinit var playerView: PlayerView
    private lateinit var videoContainer: FrameLayout
    private lateinit var customSubtitleView: BroadOutlineTextView
    private lateinit var controlsShadow: View

    private var exoPlayer: ExoPlayer? = null
    private var castPlayer: CastPlayer? = null
    private var currentPlayer: Player? = null
    private var isCasting = false

    private lateinit var urlPanel: LinearLayout
    private lateinit var urlInput: EditText
    private lateinit var btnPlayUrl: Button
    private lateinit var btnSelectVideo: Button
    private lateinit var statusText: TextView
    private lateinit var controlsOverlay: LinearLayout
    private lateinit var timeline: SeekBar
    private lateinit var currentTimeText: TextView
    private lateinit var durationText: TextView
    private lateinit var centerPlay: ImageView
    private lateinit var topBar: LinearLayout
    private lateinit var btnBack: ImageButton
    private lateinit var titleText: TextView
    private lateinit var btnAudio: LinearLayout
    private lateinit var btnSubtitles: LinearLayout
    private lateinit var btnCast: androidx.mediarouter.app.MediaRouteButton
    private lateinit var btnLock: ImageButton
    private lateinit var skipRight: LinearLayout
    private lateinit var skipLeft: LinearLayout
    private lateinit var skipRightText: TextView
    private lateinit var skipLeftText: TextView
    private lateinit var skipRightArrows: SkipFeedbackView
    private lateinit var skipLeftArrows: SkipFeedbackView
    private lateinit var volumeSeek: SeekBar
    private lateinit var brightnessSeek: SeekBar
    private lateinit var speedIndicator: TextView
    private lateinit var unlockOverlay: LinearLayout
    private lateinit var btnUnlock: ImageButton
    private lateinit var castOverlay: LinearLayout
    private lateinit var brightnessIndicator: LinearLayout
    private lateinit var brightnessText: TextView
    private lateinit var volumeIndicator: LinearLayout
    private lateinit var volumeText: TextView
    private lateinit var brightnessIcon: BrightnessSunView
    private lateinit var volumeIcon: VolumeLevelView

    private var cfgBgIntensity = 60
    private var cfgColorHex = "#ffffff"
    private var cfgColorName = "Branco"
    private var cfgBorder = "none"
    private var cfgShadow = "medium"
    private var cfgShadowAlpha = 0.5f

    private data class CorBase(val n: String, val h: String)
    private val cores = listOf(
        CorBase("Branco", "#ffffff"),
        CorBase("Amarelo", "#ffff00"),
        CorBase("Vermelho", "#ff0000"),
        CorBase("Azul", "#3399ff"),
        CorBase("Verde", "#33cc33")
    )

    private data class TrackInfo(val label: String, val language: String, val group: Tracks.Group, val trackIndex: Int)
    private var audioTracks = listOf<TrackInfo>()
    private var subtitleTracks = listOf<TrackInfo>()
    private var selectedAudioIndex = 0
    private var selectedSubtitleIndex = -1

    private var isLocked = false
    private var audioManager: android.media.AudioManager? = null
    private var isZoomed = false
    private var maxZoomScale = 1.25f
    private var skipCountRight = 0
    private var skipCountLeft = 0
    private var skipTimerRight: Runnable? = null
    private var skipTimerLeft: Runnable? = null
    private var isZoomAnimating = false
    private var wasPlaying = false
    private var dialogOpen = false
    private var isUserSeeking = false
    private var savedPosition = 0L
    private var currentVideoUri: String? = null
    private var currentVolumePercent = 50

    private var startY = 0f
    private var startX = 0f
    private var isAdjustingVolume = false
    private var isAdjustingBrightness = false
    private var initialVolume = 0
    private var initialBrightness = 0f
    private val EDGE_WIDTH = 0.45f
    private val GESTURE_SENSITIVITY = 4.0f
    private var touchMoved = false
    private var twoFingersDown = false
    private var gestureActivationTime = 0L
    private val GESTURE_ACTIVATION_DELAY = 200L
    private var pendingGesture: String? = null

    private var longPressRunnable: Runnable? = null
    private var isLongPressing = false
    private val LONG_PRESS_DELAY = 500L

    private var tapCount = 0
    private var lastTapTime = 0L
    private var lastTapX = 0f
    private val TAP_RESET_TIMEOUT = 400L
    private val TAP_DISTANCE = 100f
    private var singleTapRunnable: Runnable? = null

    private val handler = Handler(Looper.getMainLooper())
    private var hideControlsRunnable = Runnable { hideAllControls() }

    private var audioPopup: PopupWindow? = null
    private var subtitlePopup: PopupWindow? = null

    private fun getCorAtual(): String {
        return cfgColorHex
    }

    companion object {
        private const val PERMISSION_REQUEST_CODE = 100
        private const val PICK_VIDEO_REQUEST = 200
        private const val PREFS_NAME = "player_prefs"
        private const val KEY_BRIGHTNESS = "brightness"
        private const val KEY_VOLUME = "volume"
        private const val KEY_POSITION = "position_"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video_player)
        loadSavedSettings()
        makeFullScreen()
        initViews()
        initPlayers()
        setupControls()
        setupGestures()
        setupVolumeAndBrightness()
        checkPermissions()
        checkIncomingUrl()
    }

    private fun checkIncomingUrl() {
        val url = intent.getStringExtra("url")
        if (url != null && url.isNotEmpty()) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            urlPanel.visibility = View.GONE
            videoContainer.visibility = View.VISIBLE
            if (!isCasting) showAllControls()
            playVideo(url)
        }
    }

    private fun loadSavedSettings() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val sb = prefs.getFloat(KEY_BRIGHTNESS, -1f)
        if (sb >= 0f) {
            val lp = window.attributes
            lp.screenBrightness = sb
            window.attributes = lp
        }
    }

    private fun saveSettings() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        prefs.edit().apply {
            putFloat(KEY_BRIGHTNESS, window.attributes.screenBrightness)
            putInt(KEY_VOLUME, audioManager?.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) ?: 50)
            if (currentVideoUri != null) putLong(KEY_POSITION + currentVideoUri, currentPlayer?.currentPosition ?: 0L)
            apply()
        }
    }

    private fun makeFullScreen() {
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        updateSystemUiVisibility()
    }

    private fun updateSystemUiVisibility() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_FULLSCREEN
        )
    }

    private fun initViews() {
        videoContainer = findViewById(R.id.videoContainer)
        playerView = findViewById(R.id.playerView)
        customSubtitleView = findViewById(R.id.customSubtitleView)
        controlsShadow = findViewById(R.id.controls_shadow)
        urlPanel = findViewById(R.id.url_panel)
        urlInput = findViewById(R.id.url_input)
        btnPlayUrl = findViewById(R.id.btn_play_url)
        btnSelectVideo = findViewById(R.id.btn_select_video)
        statusText = findViewById(R.id.status)
        controlsOverlay = findViewById(R.id.controls_overlay)
        timeline = findViewById(R.id.timeline)
        currentTimeText = findViewById(R.id.current_time)
        durationText = findViewById(R.id.duration)
        centerPlay = findViewById(R.id.center_play)
        topBar = findViewById(R.id.top_bar)
        btnBack = findViewById(R.id.btn_back)
        titleText = findViewById(R.id.title_text)
        btnAudio = findViewById(R.id.btn_audio)
        btnSubtitles = findViewById(R.id.btn_subtitles)
        btnCast = findViewById(R.id.btn_cast)
        btnLock = findViewById(R.id.btn_lock)
        skipRight = findViewById(R.id.skip_right)
        skipLeft = findViewById(R.id.skip_left)
        skipRightText = findViewById(R.id.skip_right_text)
        skipLeftText = findViewById(R.id.skip_left_text)
        skipRightArrows = findViewById(R.id.skip_right_arrows)
        skipLeftArrows = findViewById(R.id.skip_left_arrows)
        volumeSeek = findViewById(R.id.volume_seek)
        brightnessSeek = findViewById(R.id.brightness_seek)
        speedIndicator = findViewById(R.id.speed_indicator)
        unlockOverlay = findViewById(R.id.unlock_overlay)
        btnUnlock = findViewById(R.id.btn_unlock)
        castOverlay = findViewById(R.id.cast_overlay)
        brightnessIndicator = findViewById(R.id.brightness_indicator)
        brightnessText = findViewById(R.id.brightness_text)
        volumeIndicator = findViewById(R.id.volume_indicator)
        volumeText = findViewById(R.id.volume_text)
        brightnessIcon = findViewById(R.id.brightness_icon)
        volumeIcon = findViewById(R.id.volume_icon)

        skipRightArrows.setRight(true)
        skipLeftArrows.setRight(false)
        brightnessIcon.post { brightnessIcon.setBrightness(50) }
        volumeIcon.post { volumeIcon.setVolume(50) }
        
        try {
            CastContext.getSharedInstance(this)
            CastButtonFactory.setUpMediaRouteButton(this, btnCast)
        } catch (e: Exception) {
            btnCast.visibility = View.GONE
        }

        btnPlayUrl.setOnClickListener {
            val url = urlInput.text.toString().trim()
            if (url.isNotEmpty()) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                videoContainer.visibility = View.VISIBLE
                urlPanel.visibility = View.GONE
                if (!isCasting) showAllControls()
                playVideo(url)
            } else {
                statusText.text = "Digite uma URL"
            }
        }
        
        btnSelectVideo.setOnClickListener { selectVideo() }
        btnBack.setOnClickListener {
            saveSettings()
            finish()
        }
        btnAudio.setOnClickListener { if (!isLocked && !isCasting) showAudioPanel() }
        btnSubtitles.setOnClickListener { if (!isLocked && !isCasting) showSubtitlesPanel() }
        btnLock.setOnClickListener { if (!isCasting) toggleLock() }
        btnUnlock.setOnClickListener { if (!isCasting) toggleLock() }
    }

    private fun toggleLock() {
        isLocked = !isLocked
        if (isLocked) {
            btnLock.setImageResource(R.drawable.ic_lock_closed)
            hideAllControls()
            unlockOverlay.visibility = View.GONE
        } else {
            btnLock.setImageResource(R.drawable.ic_lock_open)
            unlockOverlay.visibility = View.GONE
            showAllControls()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            urlPanel.visibility = View.GONE
            videoContainer.visibility = View.VISIBLE
            makeFullScreen()
        } else {
            urlPanel.visibility = View.VISIBLE
            videoContainer.visibility = View.GONE
        }
    }

    private fun initPlayers() {
        val hf = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0")
            .setConnectTimeoutMs(30000)
            .setReadTimeoutMs(30000)
        exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(this, hf)))
            .build()
        
        try {
            val ctx = CastContext.getSharedInstance(this)
            castPlayer = CastPlayer(ctx)
            castPlayer?.setSessionAvailabilityListener(this)
        } catch (e: Exception) {
            castPlayer = null
        }
        
        currentPlayer = exoPlayer
        playerView.player = currentPlayer
        playerView.useController = false
        playerView.subtitleView?.visibility = View.GONE

        customSubtitleView.textColor = Color.parseColor(getCorAtual())
        customSubtitleView.textSizeSp = 20f
        customSubtitleView.outlineWidthDp = 0f
        customSubtitleView.outlineColor = Color.TRANSPARENT
        customSubtitleView.shadowStrength = 4f
        customSubtitleView.shadowColor = Color.argb(128, 0, 0, 0)
        customSubtitleView.bgAlpha = (cfgBgIntensity * 255 / 100)
        customSubtitleView.showOutline = false
        customSubtitleView.visibility = View.GONE

        val pl = object : Player.Listener {
            override fun onCues(cg: CueGroup) {
                if (selectedSubtitleIndex >= 0 && cg.cues.isNotEmpty()) {
                    customSubtitleView.text = cg.cues.joinToString(" ") { it.text.toString() }
                    customSubtitleView.visibility = View.VISIBLE
                } else {
                    customSubtitleView.visibility = View.GONE
                }
            }
            override fun onTracksChanged(tracks: Tracks) { loadTracks(tracks) }
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_BUFFERING -> statusText.text = "Carregando..."
                    Player.STATE_READY -> {
                        statusText.text = if (isCasting) "Transmitindo" else "Tocando"
                        updatePlayPauseIcon(currentPlayer?.isPlaying ?: false)
                        val d = currentPlayer?.duration ?: 0L
                        if (d > 0) { durationText.text = formatTime(d); timeline.max = 1000 }
                        updateTitle()
                        if (!isCasting) calculateMaxZoom()
                        loadTracks(currentPlayer?.currentTracks ?: return)
                    }
                    Player.STATE_ENDED -> statusText.text = "Finalizado"
                }
            }
            override fun onIsPlayingChanged(p: Boolean) { updatePlayPauseIcon(p) }
            override fun onPlayerError(e: PlaybackException) { statusText.text = "Erro: ${e.message}" }
        }
        
        exoPlayer?.addListener(pl)
        castPlayer?.addListener(pl)
        
        handler.post(object : Runnable {
            override fun run() { updateTimeline(); handler.postDelayed(this, 100) }
        })
    }

    private val defaultCountryMap = mapOf(
        "pt" to "Brasil", "por" to "Brasil", "en" to "Estados Unidos", "eng" to "Estados Unidos",
        "ja" to "Japão", "jpn" to "Japão", "ko" to "Coreia do Sul", "kor" to "Coreia do Sul",
        "zh" to "China", "zho" to "China", "chi" to "China", "ar" to "Mundo", "ara" to "Mundo",
        "fi" to "Finlândia", "fin" to "Finlândia", "ru" to "Rússia", "rus" to "Rússia",
        "es" to "Espanha", "spa" to "Espanha", "de" to "Alemanha", "deu" to "Alemanha", "ger" to "Alemanha",
        "fr" to "França", "fra" to "França", "fre" to "França", "it" to "Itália", "ita" to "Itália",
        "pl" to "Polônia", "pol" to "Polônia", "sv" to "Suécia", "swe" to "Suécia",
        "da" to "Dinamarca", "dan" to "Dinamarca", "nl" to "Holanda", "nld" to "Holanda", "dut" to "Holanda",
        "cs" to "República Tcheca", "ces" to "República Tcheca", "cze" to "República Tcheca",
        "el" to "Grécia", "ell" to "Grécia", "gre" to "Grécia", "he" to "Israel", "heb" to "Israel",
        "hi" to "Índia", "hin" to "Índia", "hu" to "Hungria", "hun" to "Hungria",
        "ro" to "Romênia", "ron" to "Romênia", "rum" to "Romênia", "th" to "Tailândia", "tha" to "Tailândia",
        "tr" to "Turquia", "tur" to "Turquia", "ms" to "Malásia", "msa" to "Malásia", "may" to "Malásia",
        "id" to "Indonésia", "ind" to "Indonésia", "uk" to "Ucrânia", "ukr" to "Ucrânia",
        "vi" to "Vietnã", "vie" to "Vietnã", "no" to "Noruega", "nor" to "Noruega",
        "sk" to "Eslováquia", "slk" to "Eslováquia", "slo" to "Eslováquia",
        "sl" to "Eslovênia", "slv" to "Eslovênia", "et" to "Estônia", "est" to "Estônia",
        "lv" to "Letônia", "lav" to "Letônia", "lt" to "Lituânia", "lit" to "Lituânia",
        "bg" to "Bulgária", "bul" to "Bulgária", "sr" to "Sérvia", "srp" to "Sérvia",
        "hr" to "Croácia", "hrv" to "Croácia", "bs" to "Bósnia", "bos" to "Bósnia",
        "sq" to "Albânia", "sqi" to "Albânia", "alb" to "Albânia",
        "is" to "Islândia", "isl" to "Islândia", "ice" to "Islândia",
        "ga" to "Irlanda", "gle" to "Irlanda", "cy" to "País de Gales", "cym" to "País de Gales", "wel" to "País de Gales",
        "eu" to "País Basco", "eus" to "País Basco", "baq" to "País Basco",
        "ca" to "Catalunha", "cat" to "Catalunha", "gl" to "Galiza", "glg" to "Galiza"
    )

    private val languageNamesToCode = mapOf(
        "português" to "pt", "inglês" to "en", "japonês" to "ja", "francês" to "fr",
        "alemão" to "de", "italiano" to "it", "espanhol" to "es", "coreano" to "ko",
        "chinês" to "zh", "árabe" to "ar", "russo" to "ru", "polonês" to "pl",
        "holandês" to "nl", "sueco" to "sv", "dinamarquês" to "da", "finlandês" to "fi",
        "norueguês" to "no", "tcheco" to "cs", "grego" to "el", "hebraico" to "he",
        "hindi" to "hi", "húngaro" to "hu", "romeno" to "ro", "tailandês" to "th",
        "turco" to "tr", "malaio" to "ms", "indonésio" to "id", "ucraniano" to "uk",
        "vietnamita" to "vi", "portuguese" to "pt", "english" to "en", "japanese" to "ja",
        "french" to "fr", "german" to "de", "italian" to "it", "spanish" to "es",
        "korean" to "ko", "chinese" to "zh", "arabic" to "ar", "russian" to "ru",
        "polish" to "pl", "swedish" to "sv", "danish" to "da", "dutch" to "nl",
        "finnish" to "fi", "norwegian" to "no", "czech" to "cs", "greek" to "el",
        "hebrew" to "he", "hindi" to "hi", "hungarian" to "hu", "romanian" to "ro",
        "thai" to "th", "turkish" to "tr", "malay" to "ms", "indonesian" to "id",
        "ukrainian" to "uk", "vietnamese" to "vi", "brazilian" to "pt-BR", "brasileiro" to "pt-BR"
    )

    private fun translateLanguageCode(code: String): String {
        val normalized = code.lowercase().replace("_", "-").trim()
        return when {
            normalized.startsWith("zh-hans") || normalized.startsWith("zh-cn") || normalized.startsWith("zh-sg") || normalized == "chi" || normalized == "zho" -> "Chinês (Simplificado)"
            normalized.startsWith("zh-hant") || normalized.startsWith("zh-tw") || normalized.startsWith("zh-hk") -> "Chinês (Tradicional)"
            normalized.startsWith("zh") -> "Chinês"
            normalized.startsWith("pt-br") -> "Português (Brasil)"
            normalized.startsWith("pt-pt") -> "Português (Portugal)"
            normalized.startsWith("pt") -> "Português"
            normalized.startsWith("es-419") || normalized.startsWith("es-mx") || normalized.startsWith("es-ar") || normalized.startsWith("es-co") || normalized.startsWith("es-cl") -> "Espanhol (América Latina)"
            normalized.startsWith("es") -> "Espanhol"
            normalized.startsWith("en") -> "Inglês"
            normalized.startsWith("fr") -> "Francês"
            normalized.startsWith("de") -> "Alemão"
            normalized.startsWith("it") -> "Italiano"
            normalized.startsWith("ja") -> "Japonês"
            normalized.startsWith("ko") -> "Coreano"
            normalized.startsWith("ar") -> "Árabe"
            normalized.startsWith("ru") -> "Russo"
            normalized.startsWith("pl") -> "Polonês"
            normalized.startsWith("nl") -> "Holandês"
            normalized.startsWith("sv") -> "Sueco"
            normalized.startsWith("da") -> "Dinamarquês"
            normalized.startsWith("fi") -> "Finlandês"
            normalized.startsWith("no") -> "Norueguês"
            normalized.startsWith("cs") -> "Tcheco"
            normalized.startsWith("el") -> "Grego"
            normalized.startsWith("he") -> "Hebraico"
            normalized.startsWith("hi") -> "Hindi"
            normalized.startsWith("hu") -> "Húngaro"
            normalized.startsWith("ro") -> "Romeno"
            normalized.startsWith("th") -> "Tailandês"
            normalized.startsWith("tr") -> "Turco"
            normalized.startsWith("ms") -> "Malaio"
            normalized.startsWith("id") -> "Indonésio"
            normalized.startsWith("uk") -> "Ucraniano"
            normalized.startsWith("vi") -> "Vietnamita"
            else -> code.uppercase()
        }
    }

    private fun translateRegion(region: String): String? {
        return when (region.lowercase().trim()) {
            "brazil" -> "Brasil"; "portugal" -> "Portugal"; "latin america" -> "América Latina"
            "spain" -> "Espanha"; "mexico" -> "México"; "argentina" -> "Argentina"
            "chile" -> "Chile"; "colombia" -> "Colômbia"; "peru" -> "Peru"; "venezuela" -> "Venezuela"
            "china" -> "China"; "taiwan" -> "Taiwan"; "hong kong" -> "Hong Kong"
            "japan" -> "Japão"; "korea", "south korea" -> "Coreia do Sul"
            "germany" -> "Alemanha"; "france" -> "França"; "italy" -> "Itália"
            "united kingdom" -> "Reino Unido"; "uk" -> "Reino Unido"
            "us", "usa", "united states" -> "Estados Unidos"; "canada" -> "Canadá"
            "australia" -> "Austrália"; "new zealand" -> "Nova Zelândia"
            "south africa" -> "África do Sul"; "india" -> "Índia"; "philippines" -> "Filipinas"
            "indonesia" -> "Indonésia"; "thailand" -> "Tailândia"; "vietnam" -> "Vietnã"
            "poland" -> "Polônia"; "russia" -> "Rússia"; "turkey", "türkiye" -> "Turquia"
            "egypt" -> "Egito"; "saudi arabia" -> "Arábia Saudita"; "uae" -> "Emirados Árabes"
            "netherlands" -> "Holanda"; "belgium" -> "Bélgica"; "switzerland" -> "Suíça"
            "sweden" -> "Suécia"; "norway" -> "Noruega"; "denmark" -> "Dinamarca"
            "finland" -> "Finlândia"; "iceland" -> "Islândia"; "ireland" -> "Irlanda"
            "scotland" -> "Escócia"; "wales" -> "País de Gales"; "austria" -> "Áustria"
            "hungary" -> "Hungria"; "czech republic", "czechia" -> "República Tcheca"
            "slovakia" -> "Eslováquia"; "slovenia" -> "Eslovênia"; "croatia" -> "Croácia"
            "serbia" -> "Sérvia"; "bulgaria" -> "Bulgária"; "romania" -> "Romênia"
            "greece" -> "Grécia"; "israel" -> "Israel"; "arabic", "world" -> "Mundo"
            "simplified" -> "Simplificado"; "traditional" -> "Tradicional"
            else -> null
        }
    }

    private fun extractLanguageCode(label: String): String? {
        val codeRegex = Regex("""\b([A-Za-z]{2,3}(?:[-_][A-Za-z0-9]{2,4})?)\b""")
        val match = codeRegex.find(label)
        if (match != null) {
            val code = match.groupValues[1].lowercase().replace("_", "-")
            if (translateLanguageCode(code) != code.uppercase()) return code
        }
        val lowerLabel = label.lowercase().trim()
        for ((name, code) in languageNamesToCode) {
            if (lowerLabel.contains(name)) return code
        }
        return null
    }

    private fun translateLabel(label: String, languageCode: String): String {
        if (label.isBlank()) return translateLanguageCode(languageCode)
        val suffixes = mutableListOf<String>()
        var cleaned = label.replace(Regex("""\[(Forced|CC|SDH|FORCED|cc|sdh)\]""")) { match ->
            val suf = match.value.uppercase().removeSurrounding("[", "]")
            suffixes.add(if (suf == "FORCED" || suf == "Forced") "Forced" else suf)
            ""
        }.trim()
        val dashIndex = cleaned.lastIndexOf(" - ")
        if (dashIndex >= 0) cleaned = cleaned.substring(dashIndex + 3).trim()
        val extractedCode = extractLanguageCode(cleaned) ?: languageCode
        val baseName = translateLanguageCode(extractedCode)
        val displayName = if (baseName == extractedCode.uppercase() && cleaned.isNotBlank()) {
            cleaned.lowercase().replaceFirstChar { it.uppercase() }
        } else baseName
        var country: String? = null
        if (!extractedCode.contains("-")) {
            val regionRegex = Regex("""\(([^)]+)\)""")
            val regionMatch = regionRegex.find(label)
            if (regionMatch != null) {
                country = translateRegion(regionMatch.groupValues[1]) ?: regionMatch.groupValues[1]
            } else {
                val baseCode = extractedCode.substringBefore("-").lowercase()
                country = defaultCountryMap[baseCode]
            }
        }
        val sb = StringBuilder(displayName)
        if (country != null && !displayName.contains(country)) sb.append(" ($country)")
        for (suf in suffixes) sb.append(" [$suf]")
        return sb.toString()
    }

    private fun getDisplayNameFromFormat(format: Format): String {
        val languageCode = format.language ?: return "Desconhecido"
        val originalLocale = try { Locale.forLanguageTag(languageCode) } catch (e: Exception) { Locale(languageCode) }
        if (originalLocale.country.isNotEmpty()) {
            return originalLocale.getDisplayName(Locale("pt", "BR")).replaceFirstChar { it.uppercase() }
        }
        val fixedLocale = when (originalLocale.language.lowercase()) {
            "pt" -> Locale("pt", "BR"); "ja" -> Locale("ja", "JP"); "en" -> Locale("en", "US")
            "es" -> Locale("es", "ES"); "fr" -> Locale("fr", "FR"); "de" -> Locale("de", "DE")
            "it" -> Locale("it", "IT"); "ko" -> Locale("ko", "KR"); "zh" -> Locale("zh", "CN")
            "ar" -> Locale("ar", "SA"); "ru" -> Locale("ru", "RU"); else -> originalLocale
        }
        return fixedLocale.getDisplayName(Locale("pt", "BR")).replaceFirstChar { it.uppercase() }
    }

    private fun loadTracks(tracks: Tracks) {
        val audios = mutableListOf<TrackInfo>()
        val subtitles = mutableListOf<TrackInfo>()
        for (group in tracks.groups) {
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        val lang = fmt.language ?: ""
                        val label = fmt.label ?: ""
                        var displayName = translateLabel(label, lang)
                        if (!displayName.contains("(")) displayName = getDisplayNameFromFormat(fmt)
                        audios.add(TrackInfo(displayName, lang, group, i))
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        val lang = fmt.language ?: ""
                        val label = fmt.label ?: ""
                        var displayName = translateLabel(label, lang)
                        if (!displayName.contains("(")) displayName = getDisplayNameFromFormat(fmt)
                        subtitles.add(TrackInfo(displayName, lang, group, i))
                    }
                }
            }
        }
        audioTracks = audios
        subtitleTracks = subtitles
        if (selectedAudioIndex < 0 && audios.isNotEmpty()) selectedAudioIndex = 0
        if (selectedAudioIndex >= audios.size) selectedAudioIndex = 0
    }

    override fun onCastSessionAvailable() {
        isCasting = true; hideAllControls(); castOverlay.visibility = View.VISIBLE
        switchPlayer(exoPlayer, castPlayer)
    }

    override fun onCastSessionUnavailable() {
        isCasting = false; castOverlay.visibility = View.GONE
        switchPlayer(castPlayer, exoPlayer); showAllControls()
    }

    private fun switchPlayer(from: Player?, to: Player?) {
        if (from == null || to == null) return
        val p = from.playWhenReady; val pos = from.currentPosition; val m = from.currentMediaItem
        from.stop(); from.clearMediaItems()
        if (m != null) to.setMediaItem(m, pos)
        to.prepare(); to.playWhenReady = true; to.play()
        currentPlayer = to; playerView.player = to
    }

    private fun calculateMaxZoom() {
        val vs = currentPlayer?.videoSize ?: return
        val vw = vs.width; val vh = vs.height
        if (vw == 0 || vh == 0) return
        val sw = playerView.width.toFloat(); val sh = playerView.height.toFloat()
        if (sw == 0f || sh == 0f) return
        val va = vw.toFloat() / vh; val sa = sw / sh
        maxZoomScale = if (va > sa) va / sa else sa / va
        maxZoomScale = maxZoomScale.coerceIn(1f, 1.5f)
    }

    private fun updateTitle() {
        var t = currentPlayer?.mediaMetadata?.title?.toString() ?: ""
        if (t.isEmpty()) t = currentPlayer?.mediaMetadata?.displayTitle?.toString() ?: ""
        if (t.isEmpty()) t = currentPlayer?.currentMediaItem?.mediaMetadata?.title?.toString() ?: ""
        if (t.isEmpty()) {
            val path = currentPlayer?.currentMediaItem?.localConfiguration?.uri?.lastPathSegment ?: ""
            t = path.substringBeforeLast(".").replace("_", " ")
        }
        titleText.text = t.ifEmpty { "Sem título" }
    }

    private fun playVideo(url: String) {
        try {
            currentVideoUri = url
            val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            savedPosition = prefs.getLong(KEY_POSITION + url, 0L)
            val uri: Uri = when {
                url.startsWith("content://") -> Uri.parse(url)
                url.startsWith("file://") -> Uri.parse(url)
                url.startsWith("/storage/") || url.startsWith("/sdcard/") -> {
                    val f = File(url)
                    if (f.exists()) Uri.fromFile(f) else { statusText.text = "Arquivo não encontrado"; return }
                }
                else -> Uri.parse(url)
            }
            currentPlayer?.setMediaItem(
                MediaItem.Builder().setUri(uri).setMediaMetadata(
                    MediaMetadata.Builder().setTitle(uri.lastPathSegment?.substringBeforeLast(".")?.replace("_", " ") ?: "Vídeo").build()
                ).build()
            )
            currentPlayer?.prepare(); currentPlayer?.play()
            if (savedPosition > 0) currentPlayer?.seekTo(savedPosition)
            videoContainer.visibility = View.VISIBLE
            statusText.text = if (isCasting) "Transmitindo" else "Tocando"
            selectedSubtitleIndex = -1; customSubtitleView.visibility = View.GONE
        } catch (e: Exception) { statusText.text = "Erro: ${e.message}" }
    }

    private fun selectVideo() {
        startActivityForResult(
            Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI).apply { type = "video/*" },
            PICK_VIDEO_REQUEST
        )
    }

    override fun onActivityResult(rc: Int, rc2: Int, data: Intent?) {
        super.onActivityResult(rc, rc2, data)
        if (rc == PICK_VIDEO_REQUEST && rc2 == RESULT_OK) {
            data?.data?.let {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                urlPanel.visibility = View.GONE
                if (!isCasting) showAllControls()
                playVideo(it.toString())
            }
        }
    }

    private fun updateTimeline() {
        val d = currentPlayer?.duration ?: 0L
        val p = currentPlayer?.currentPosition ?: 0L
        if (d > 0 && !isUserSeeking) {
            timeline.progress = (p.toFloat() / d * 1000f).toInt()
            currentTimeText.text = formatTime(p)
            durationText.text = formatTime(d)
            timeline.secondaryProgress = ((currentPlayer?.contentBufferedPosition ?: 0L).toFloat() / d * 1000f).toInt()
        }
    }

    private fun resetHideTimer() {
        handler.removeCallbacks(hideControlsRunnable)
        if (!isUserSeeking && !isAdjustingVolume && !isAdjustingBrightness && !dialogOpen && !twoFingersDown && !isLocked && !isCasting && !isLongPressing)
            handler.postDelayed(hideControlsRunnable, 5000)
    }

    private fun setupControls() {
        centerPlay.setOnClickListener {
            if (isCasting) { if (currentPlayer?.isPlaying == true) currentPlayer?.pause() else currentPlayer?.play() }
            else if (!isLocked) { togglePlayPause() }
        }
        timeline.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, prog: Int, fu: Boolean) {
                if (fu) {
                    val d = currentPlayer?.duration ?: 0L
                    if (d > 0) {
                        val position = (prog.toFloat() / 1000f * d).toLong()
                        currentTimeText.text = formatTime(position)
                        currentPlayer?.seekTo(position)
                    }
                }
            }
            override fun onStartTrackingTouch(s: SeekBar?) {
                if (isLocked || isCasting) return
                isUserSeeking = true; handler.removeCallbacks(hideControlsRunnable)
                timeline.maxHeight = 6.dpToPx(); timeline.minHeight = 6.dpToPx(); timeline.requestLayout()
            }
            override fun onStopTrackingTouch(s: SeekBar?) {
                if (isLocked || isCasting) return
                isUserSeeking = false
                val d = currentPlayer?.duration ?: 0L
                currentPlayer?.seekTo((timeline.progress.toFloat() / 1000f * d).toLong())
                timeline.maxHeight = 3.dpToPx(); timeline.minHeight = 3.dpToPx(); timeline.requestLayout()
                resetHideTimer()
            }
        })
    }

    private fun Int.dpToPx() = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, this.toFloat(), resources.displayMetrics).toInt()

    private fun setupGestures() {
        val sd = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            private var isp = 0f; private var zm = false
            override fun onScaleBegin(d: ScaleGestureDetector): Boolean {
                if (isLocked || isCasting || isZoomAnimating) return false
                twoFingersDown = true; pendingGesture = null
                isAdjustingBrightness = false; isAdjustingVolume = false
                tapCount = 99; handler.removeCallbacks(hideControlsRunnable)
                zm = true; isp = d.currentSpan
                singleTapRunnable?.let { handler.removeCallbacks(it) }
                longPressRunnable?.let { handler.removeCallbacks(it) }
                if (isLongPressing) { isLongPressing = false; currentPlayer?.setPlaybackSpeed(1f); speedIndicator.visibility = View.GONE }
                return true
            }
            override fun onScale(d: ScaleGestureDetector): Boolean {
                if (isZoomAnimating || !zm) return true
                val delta = d.currentSpan - isp
                if (delta > 30f && !isZoomed) {
                    isZoomed = true; isZoomAnimating = true; zm = false
                    animateZoom(maxZoomScale) { isZoomAnimating = false }
                } else if (delta < -30f && isZoomed) {
                    isZoomed = false; isZoomAnimating = true; zm = false
                    animateZoom(1f) { isZoomAnimating = false }
                }
                return true
            }
            override fun onScaleEnd(d: ScaleGestureDetector) { zm = false; isp = 0f; twoFingersDown = false; resetHideTimer() }
        })

        playerView.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN || event.pointerCount >= 2) {
                twoFingersDown = true; pendingGesture = null
                isAdjustingBrightness = false; isAdjustingVolume = false
                tapCount = 99; singleTapRunnable?.let { handler.removeCallbacks(it) }
                handler.removeCallbacks(hideControlsRunnable)
                longPressRunnable?.let { handler.removeCallbacks(it) }
                if (isLongPressing) { isLongPressing = false; currentPlayer?.setPlaybackSpeed(1f); speedIndicator.visibility = View.GONE }
                sd.onTouchEvent(event); return@setOnTouchListener true
            }
            if (event.action == MotionEvent.ACTION_DOWN) {
                startX = event.x; startY = event.y; touchMoved = false; twoFingersDown = false; isLongPressing = false
                singleTapRunnable?.let { handler.removeCallbacks(it) }
                if (!isLocked && !isCasting) {
                    longPressRunnable = Runnable {
                        if (!touchMoved && !twoFingersDown && !isAdjustingBrightness && !isAdjustingVolume) {
                            isLongPressing = true; singleTapRunnable?.let { handler.removeCallbacks(it) }
                            currentPlayer?.setPlaybackSpeed(2f); speedIndicator.visibility = View.VISIBLE; speedIndicator.alpha = 1f
                        }
                    }
                    handler.postDelayed(longPressRunnable!!, LONG_PRESS_DELAY)
                }
                val now = System.currentTimeMillis()
                if (now - lastTapTime > TAP_RESET_TIMEOUT || Math.abs(event.x - lastTapX) > TAP_DISTANCE) tapCount = 0
                tapCount++; lastTapTime = now; lastTapX = event.x
                if (tapCount % 2 == 0) {
                    singleTapRunnable?.let { handler.removeCallbacks(it) }
                    longPressRunnable?.let { handler.removeCallbacks(it) }
                    if (isLongPressing) { isLongPressing = false; currentPlayer?.setPlaybackSpeed(1f); speedIndicator.visibility = View.GONE }
                    if (event.x < playerView.width / 2) skipBackward() else skipForward()
                }
                return@setOnTouchListener true
            }
            if (event.action == MotionEvent.ACTION_MOVE) {
                val dx = Math.abs(event.x - startX); val dy = Math.abs(event.y - startY)
                if (dx > 10f || dy > 10f) { touchMoved = true; longPressRunnable?.let { handler.removeCallbacks(it) } }
                if (touchMoved && !isAdjustingBrightness && !isAdjustingVolume && !isLocked && !isCasting) {
                    val sw = playerView.width.toFloat(); val now = System.currentTimeMillis()
                    if (dy > dx) {
                        if (pendingGesture == null) {
                            if (startX < sw * EDGE_WIDTH) { pendingGesture = "volume"; gestureActivationTime = now }
                            else if (startX > sw * (1 - EDGE_WIDTH)) { pendingGesture = "brightness"; gestureActivationTime = now }
                        } else if (now - gestureActivationTime > GESTURE_ACTIVATION_DELAY) {
                            if (pendingGesture == "brightness" || pendingGesture == "volume") {
                                controlsOverlay.visibility = View.GONE; topBar.visibility = View.GONE
                                centerPlay.visibility = View.GONE; controlsShadow.visibility = View.GONE
                                brightnessSeek.visibility = View.GONE; volumeSeek.visibility = View.GONE
                                brightnessIndicator.visibility = View.GONE; volumeIndicator.visibility = View.GONE
                            }
                            when (pendingGesture) {
                                "brightness" -> {
                                    isAdjustingBrightness = true; singleTapRunnable?.let { handler.removeCallbacks(it) }
                                    initialBrightness = window.attributes.screenBrightness
                                    if (initialBrightness < 0.01f) initialBrightness = 0.5f
                                    brightnessSeek.progress = (initialBrightness * 100).toInt()
                                    brightnessSeek.visibility = View.VISIBLE; brightnessSeek.alpha = 0f
                                    brightnessSeek.scaleX = 0.5f; brightnessSeek.scaleY = 0.5f
                                    brightnessSeek.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(250).setInterpolator(OvershootInterpolator(1.5f)).start()
                                    brightnessIndicator.visibility = View.VISIBLE; brightnessIndicator.alpha = 0f
                                    brightnessIndicator.scaleX = 0.5f; brightnessIndicator.scaleY = 0.5f
                                    brightnessIndicator.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(250).setInterpolator(OvershootInterpolator(1.5f)).start()
                                }
                                "volume" -> {
                                    isAdjustingVolume = true; singleTapRunnable?.let { handler.removeCallbacks(it) }
                                    initialVolume = audioManager?.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) ?: 50
                                    volumeSeek.visibility = View.VISIBLE; volumeSeek.alpha = 0f
                                    volumeSeek.scaleX = 0.5f; volumeSeek.scaleY = 0.5f
                                    volumeSeek.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(250).setInterpolator(OvershootInterpolator(1.5f)).start()
                                    volumeIndicator.visibility = View.VISIBLE; volumeIndicator.alpha = 0f
                                    volumeIndicator.scaleX = 0.5f; volumeIndicator.scaleY = 0.5f
                                    volumeIndicator.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(250).setInterpolator(OvershootInterpolator(1.5f)).start()
                                }
                            }
                            pendingGesture = null
                        }
                    } else { pendingGesture = null }
                }
                if (isAdjustingBrightness) {
                    handler.removeCallbacks(hideControlsRunnable)
                    val dy2 = startY - event.y
                    val nb = (initialBrightness + (dy2 * GESTURE_SENSITIVITY) / playerView.height).coerceIn(0f, 1f)
                    window.attributes = window.attributes.apply { screenBrightness = nb }
                    val percent = (nb * 100).toInt()
                    brightnessSeek.progress = percent; brightnessText.text = "${percent}%"; brightnessIcon.setBrightness(percent)
                } else if (isAdjustingVolume) {
                    handler.removeCallbacks(hideControlsRunnable)
                    val dy2 = startY - event.y
                    val mv = audioManager?.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC) ?: 100
                    val nv = (initialVolume + (dy2 * GESTURE_SENSITIVITY / playerView.height) * mv).toInt().coerceIn(0, mv)
                    audioManager?.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, nv, 0)
                    val percent = nv * 100 / mv
                    currentVolumePercent = percent; volumeSeek.progress = percent
                    volumeText.text = "${percent}%"; volumeIcon.setVolume(percent)
                }
                return@setOnTouchListener true
            }
            if (event.action == MotionEvent.ACTION_UP) {
                pendingGesture = null; longPressRunnable?.let { handler.removeCallbacks(it) }
                if (!touchMoved && !twoFingersDown && !isAdjustingBrightness && !isAdjustingVolume) {
                    if (!isLongPressing && tapCount == 1) {
                        singleTapRunnable?.let { handler.removeCallbacks(it) }
                        singleTapRunnable = Runnable {
                            if (tapCount == 1) {
                                if (isCasting) {
                                    castOverlay.visibility = if (castOverlay.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                                } else if (isLocked) {
                                    if (unlockOverlay.visibility == View.VISIBLE) { unlockOverlay.visibility = View.GONE; handler.removeCallbacks(hideControlsRunnable) }
                                    else { unlockOverlay.visibility = View.VISIBLE; handler.removeCallbacks(hideControlsRunnable); handler.postDelayed(hideControlsRunnable, 5000) }
                                } else { toggleControls() }
                            }
                        }
                        handler.postDelayed(singleTapRunnable!!, TAP_RESET_TIMEOUT)
                    }
                }
                if (isLongPressing) { isLongPressing = false; currentPlayer?.setPlaybackSpeed(1f); speedIndicator.visibility = View.GONE; resetHideTimer() }
                if (isAdjustingBrightness) {
                    isAdjustingBrightness = false
                    brightnessSeek.animate().alpha(0f).scaleX(0.5f).scaleY(0.5f).setDuration(200).withEndAction { brightnessSeek.visibility = View.GONE }.start()
                    brightnessIndicator.animate().alpha(0f).scaleX(0.5f).scaleY(0.5f).setDuration(200).withEndAction { brightnessIndicator.visibility = View.GONE }.start()
                    saveSettings(); resetHideTimer()
                }
                if (isAdjustingVolume) {
                    isAdjustingVolume = false
                    volumeSeek.animate().alpha(0f).scaleX(0.5f).scaleY(0.5f).setDuration(200).withEndAction { volumeSeek.visibility = View.GONE }.start()
                    volumeIndicator.animate().alpha(0f).scaleX(0.5f).scaleY(0.5f).setDuration(200).withEndAction { volumeIndicator.visibility = View.GONE }.start()
                    saveSettings(); resetHideTimer()
                }
                if (currentPlayer?.playbackParameters?.speed == 2f && !isLongPressing) { currentPlayer?.setPlaybackSpeed(1f); speedIndicator.visibility = View.GONE }
                return@setOnTouchListener true
            }
            if (event.action == MotionEvent.ACTION_CANCEL) {
                twoFingersDown = false; tapCount = 0
                singleTapRunnable?.let { handler.removeCallbacks(it) }
                longPressRunnable?.let { handler.removeCallbacks(it) }
                if (isLongPressing) { isLongPressing = false; currentPlayer?.setPlaybackSpeed(1f); speedIndicator.visibility = View.GONE }
                return@setOnTouchListener true
            }
            true
        }
    }

    private fun animateZoom(scale: Float, onEnd: (() -> Unit)? = null) {
        videoContainer.animate().scaleX(scale).scaleY(scale).setDuration(300)
            .setInterpolator(DecelerateInterpolator()).withEndAction { onEnd?.invoke() }.start()
    }

    private fun setupVolumeAndBrightness() {
        audioManager = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
        volumeSeek.max = 100
        val maxVolume = audioManager?.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC) ?: 100
        val currentVolume = audioManager?.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) ?: 50
        currentVolumePercent = (currentVolume * 100 / maxVolume)
        volumeSeek.progress = currentVolumePercent; volumeText.text = "${currentVolumePercent}%"; volumeIcon.setVolume(currentVolumePercent)
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val savedVolume = prefs.getInt(KEY_VOLUME, -1)
        if (savedVolume >= 0) {
            audioManager?.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, savedVolume, 0)
            currentVolumePercent = (savedVolume * 100 / maxVolume)
            volumeSeek.progress = currentVolumePercent; volumeText.text = "${currentVolumePercent}%"; volumeIcon.setVolume(currentVolumePercent)
        }
        val currentBrightness = window.attributes.screenBrightness
        val brightnessPercent = if (currentBrightness < 0.01f) 50 else (currentBrightness * 100).toInt()
        brightnessSeek.max = 100; brightnessSeek.progress = brightnessPercent
        brightnessText.text = "${brightnessPercent}%"; brightnessIcon.setBrightness(brightnessPercent)
        val savedBrightness = prefs.getFloat(KEY_BRIGHTNESS, -1f)
        if (savedBrightness >= 0f) {
            window.attributes = window.attributes.apply { screenBrightness = savedBrightness }
            brightnessSeek.progress = (savedBrightness * 100).toInt()
            brightnessText.text = "${(savedBrightness * 100).toInt()}%"
            brightnessIcon.setBrightness((savedBrightness * 100).toInt())
        }
        volumeSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fu: Boolean) {
                if (fu) {
                    val mx = audioManager?.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC) ?: 100
                    audioManager?.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, p * mx / 100, 0)
                    currentVolumePercent = p; volumeText.text = "${p}%"; volumeIcon.setVolume(p)
                    handler.removeCallbacks(hideControlsRunnable)
                }
            }
            override fun onStartTrackingTouch(s: SeekBar?) { handler.removeCallbacks(hideControlsRunnable) }
            override fun onStopTrackingTouch(s: SeekBar?) { saveSettings(); resetHideTimer() }
        })
        brightnessSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fu: Boolean) {
                if (fu) {
                    setBrightness(p / 100f); brightnessText.text = "${p}%"; brightnessIcon.setBrightness(p)
                    handler.removeCallbacks(hideControlsRunnable)
                }
            }
            override fun onStartTrackingTouch(s: SeekBar?) { handler.removeCallbacks(hideControlsRunnable) }
            override fun onStopTrackingTouch(s: SeekBar?) { saveSettings(); resetHideTimer() }
        })
    }

    private fun setBrightness(value: Float) {
        val lp = window.attributes; lp.screenBrightness = value; window.attributes = lp
    }

    private fun toggleControls() {
        if (!isLocked && !isCasting) {
            if (controlsOverlay.visibility == View.VISIBLE) hideAllControls() else showAllControls()
        }
    }

    private fun showAllControls() {
        if (isLocked) { unlockOverlay.visibility = View.VISIBLE; return }
        if (isCasting) { castOverlay.visibility = View.VISIBLE; return }
        brightnessSeek.clearAnimation(); volumeSeek.clearAnimation()
        brightnessIndicator.clearAnimation(); volumeIndicator.clearAnimation()
        controlsOverlay.visibility = View.VISIBLE; controlsShadow.visibility = View.VISIBLE
        brightnessSeek.visibility = View.VISIBLE; brightnessSeek.alpha = 1f; brightnessSeek.scaleX = 1f; brightnessSeek.scaleY = 1f
        volumeSeek.visibility = View.VISIBLE; volumeSeek.alpha = 1f; volumeSeek.scaleX = 1f; volumeSeek.scaleY = 1f
        brightnessIndicator.visibility = View.VISIBLE; brightnessIndicator.alpha = 1f; brightnessIndicator.scaleX = 1f; brightnessIndicator.scaleY = 1f
        volumeIndicator.visibility = View.VISIBLE; volumeIndicator.alpha = 1f; volumeIndicator.scaleX = 1f; volumeIndicator.scaleY = 1f
        centerPlay.visibility = View.VISIBLE; topBar.visibility = View.VISIBLE
        resetHideTimer()
    }

    private fun hideAllControls() {
        controlsOverlay.visibility = View.GONE; controlsShadow.visibility = View.GONE
        brightnessSeek.visibility = View.GONE; volumeSeek.visibility = View.GONE
        brightnessIndicator.visibility = View.GONE; volumeIndicator.visibility = View.GONE
        centerPlay.visibility = View.GONE; topBar.visibility = View.GONE
        unlockOverlay.visibility = View.GONE; castOverlay.visibility = View.GONE
    }

    private fun togglePlayPause() {
        if (currentPlayer?.isPlaying == true) { currentPlayer?.pause(); updatePlayPauseIcon(false) }
        else { currentPlayer?.play(); updatePlayPauseIcon(true) }
    }

    private fun updatePlayPauseIcon(p: Boolean) {
        centerPlay.setImageResource(if (p) R.drawable.ic_pause else R.drawable.ic_play)
    }

    private fun skipForward() {
        val d = currentPlayer?.duration ?: 0L; val cp = currentPlayer?.currentPosition ?: 0L
        currentPlayer?.seekTo((cp + 10000).coerceAtMost(d))
        skipCountRight++; val ts = skipCountRight * 10
        skipRightText.text = "+${ts}s (${formatTime((cp + ts * 1000).coerceAtMost(d))})"
        showSkipFeedback(skipRight, skipRightArrows)
        skipTimerRight?.let { handler.removeCallbacks(it) }
        skipTimerRight = Runnable { doSkipOut(skipRight, skipRightArrows); skipCountRight = 0 }
        handler.postDelayed(skipTimerRight!!, 850)
    }

    private fun skipBackward() {
        val cp = currentPlayer?.currentPosition ?: 0L
        val np = (cp - 10000).coerceAtLeast(0)
        currentPlayer?.seekTo(np)
        skipCountLeft++; val ts = skipCountLeft * 10
        skipLeftText.text = "-${ts}s (${formatTime(np)})"
        showSkipFeedback(skipLeft, skipLeftArrows)
        skipTimerLeft?.let { handler.removeCallbacks(it) }
        skipTimerLeft = Runnable { doSkipOut(skipLeft, skipLeftArrows); skipCountLeft = 0 }
        handler.postDelayed(skipTimerLeft!!, 850)
    }

    private fun doSkipOut(c: LinearLayout, a: SkipFeedbackView) {
        c.animate().alpha(0f).scaleX(1.3f).scaleY(1.3f).setDuration(250).withEndAction { c.visibility = View.GONE; a.stopAnimation() }.start()
    }

    private fun showSkipFeedback(c: LinearLayout, a: SkipFeedbackView) {
        c.visibility = View.VISIBLE; c.alpha = 1f; c.scaleX = 1.3f; c.scaleY = 1.3f
        c.animate().cancel()
        c.animate().scaleX(1.5f).scaleY(1.5f).setDuration(175).withEndAction { c.animate().scaleX(1.3f).scaleY(1.3f).setDuration(175).start() }.start()
        a.startAnimation()
    }

    private fun showAudioPanel() {
        dismissAllPanels(); handler.removeCallbacks(hideControlsRunnable)
        val view = layoutInflater.inflate(R.layout.panel_audio, null)
        val root = view.findViewById<FrameLayout>(R.id.panel_audio_root)
        val scrollView = root.getChildAt(2) as? ScrollView
        val originalLinear = scrollView?.getChildAt(0) as? LinearLayout
        val listIndex = originalLinear?.indexOfChild(originalLinear.findViewById(R.id.audio_list)) ?: 2
        originalLinear?.removeViewAt(listIndex)
        val itemContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        originalLinear?.addView(itemContainer, listIndex)
        if (audioTracks.isEmpty()) { Toast.makeText(this, "Nenhuma faixa de áudio disponível", Toast.LENGTH_SHORT).show(); return }
        for (i in audioTracks.indices) {
            val track = audioTracks[i]
            val tv = TextView(this).apply {
                text = track.label; minHeight = 48.dpToPx(); gravity = Gravity.CENTER_VERTICAL
                setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
                textSize = 15f; setTextColor(Color.WHITE)
                background = resources.getDrawable(R.drawable.track_item_bg, null)
                if (i == selectedAudioIndex) {
                    background = resources.getDrawable(R.drawable.track_item_active_bg, null)
                    setTextColor(Color.parseColor("#2b1055")); setTypeface(null, Typeface.BOLD)
                }
                setOnClickListener {
                    if (selectedAudioIndex != i) {
                        selectedAudioIndex = i
                        val builder = currentPlayer?.trackSelectionParameters?.buildUpon() ?: TrackSelectionParameters.Builder(this@VideoPlayerActivity)
                        builder.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                        builder.addOverride(TrackSelectionOverride(track.group.mediaTrackGroup, listOf(track.trackIndex)))
                        currentPlayer?.trackSelectionParameters = builder.build()
                        dismissAllPanels(); showAudioPanel()
                    }
                }
            }
            itemContainer.addView(tv)
        }
        val dragOverlay = View(this).apply {
            layoutParams = FrameLayout.LayoutParams((50).dpToPx(), FrameLayout.LayoutParams.MATCH_PARENT).apply { gravity = Gravity.START }
            setBackgroundColor(Color.TRANSPARENT)
        }
        root.addView(dragOverlay)
        var startRawX = 0f; var isDragging = false
        dragOverlay.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { startRawX = event.rawX; isDragging = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    if (Math.abs(dx) > 10f && !isDragging) isDragging = true
                    if (isDragging && dx > 0) { view.translationX = dx; view.alpha = 1f - (dx / view.width).coerceIn(0f, 0.5f); true } else false
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        isDragging = false
                        if (view.translationX > view.width * 0.2f) {
                            view.animate().translationX(view.width.toFloat()).alpha(0f).setDuration(200).withEndAction {
                                audioPopup?.dismiss(); view.translationX = 0f; view.alpha = 1f
                                dialogOpen = false; if (wasPlaying) currentPlayer?.play(); resetHideTimer(); audioPopup = null
                            }.start()
                        } else { view.animate().translationX(0f).alpha(1f).setDuration(200).start() }
                        true
                    } else false
                }
                else -> false
            }
        }
        audioPopup = PopupWindow(view, 300.dpToPx(), WindowManager.LayoutParams.MATCH_PARENT, true).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT)); isOutsideTouchable = true; isFocusable = false; elevation = 20f; animationStyle = 0
        }
        dialogOpen = true; wasPlaying = currentPlayer?.isPlaying ?: false
        if (wasPlaying) currentPlayer?.pause()
        audioPopup?.setOnDismissListener {
            dialogOpen = false; if (wasPlaying) currentPlayer?.play()
            handler.postDelayed({ updatePlayPauseIcon(currentPlayer?.isPlaying ?: false) }, 300); resetHideTimer(); audioPopup = null
        }
        view.translationX = 300.dpToPx().toFloat()
        view.animate().translationX(0f).setDuration(400).setInterpolator(DecelerateInterpolator()).start()
        audioPopup?.showAtLocation(playerView, Gravity.TOP or Gravity.END, 0, 0)
    }

    private fun showSubtitlesPanel() {
        dismissAllPanels(); handler.removeCallbacks(hideControlsRunnable)
        val view = layoutInflater.inflate(R.layout.panel_subtitles, null)
        val configSection = view.findViewById<LinearLayout>(R.id.sub_config_section)
        configSection.background = null
        val tarjaSlider = view.findViewById<SeekBar>(R.id.tarja_slider)
        val shadowIntensitySlider = view.findViewById<SeekBar>(R.id.shadow_intensity_slider)
        val root = view.findViewById<FrameLayout>(R.id.panel_subtitles_root)
        val scrollView = root.getChildAt(2) as? ScrollView
        val originalLinear = scrollView?.getChildAt(0) as? LinearLayout
        val listView = originalLinear?.findViewById<ListView>(R.id.subtitles_list)
        val listIndex = originalLinear?.indexOfChild(listView) ?: 2
        originalLinear?.removeViewAt(listIndex)
        val itemContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            id = R.id.subtitles_list
        }
        originalLinear?.addView(itemContainer, listIndex)
        if (selectedSubtitleIndex >= 0) configSection.visibility = View.VISIBLE else configSection.visibility = View.GONE
        for (i in subtitleTracks.indices) {
            val track = subtitleTracks[i]
            val tv = TextView(this).apply {
                text = track.label; minHeight = 44.dpToPx(); gravity = Gravity.CENTER_VERTICAL
                setPadding(18.dpToPx(), 14.dpToPx(), 18.dpToPx(), 14.dpToPx())
                textSize = 15f; setTextColor(Color.WHITE)
                background = resources.getDrawable(R.drawable.track_item_bg, null)
                if (i == selectedSubtitleIndex) {
                    background = resources.getDrawable(R.drawable.track_item_active_bg, null)
                    setTextColor(Color.parseColor("#2b1055")); setTypeface(null, Typeface.BOLD)
                }
                setOnClickListener {
                    if (selectedSubtitleIndex == i) {
                        selectedSubtitleIndex = -1; configSection.visibility = View.GONE
                        val builder = currentPlayer?.trackSelectionParameters?.buildUpon() ?: TrackSelectionParameters.Builder(this@VideoPlayerActivity)
                        builder.clearOverridesOfType(C.TRACK_TYPE_TEXT); builder.setDisabledTrackTypes(setOf(C.TRACK_TYPE_TEXT))
                        currentPlayer?.trackSelectionParameters = builder.build()
                        customSubtitleView.visibility = View.GONE; updateSubtitleButtons(itemContainer)
                    } else {
                        selectedSubtitleIndex = i; configSection.visibility = View.VISIBLE
                        val builder = currentPlayer?.trackSelectionParameters?.buildUpon() ?: TrackSelectionParameters.Builder(this@VideoPlayerActivity)
                        builder.clearOverridesOfType(C.TRACK_TYPE_TEXT); builder.setDisabledTrackTypes(setOf())
                        builder.addOverride(TrackSelectionOverride(track.group.mediaTrackGroup, listOf(track.trackIndex)))
                        currentPlayer?.trackSelectionParameters = builder.build()
                        customSubtitleView.visibility = View.VISIBLE; updateSubtitleButtons(itemContainer)
                    }
                }
            }
            itemContainer.addView(tv)
        }
        setupCustomization(view, tarjaSlider, shadowIntensitySlider)
        val dragOverlay = View(this).apply {
            layoutParams = FrameLayout.LayoutParams((50).dpToPx(), FrameLayout.LayoutParams.MATCH_PARENT).apply { gravity = Gravity.START }
            setBackgroundColor(Color.TRANSPARENT)
        }
        root.addView(dragOverlay)
        var startRawX = 0f; var isDragging = false
        dragOverlay.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { startRawX = event.rawX; isDragging = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    if (Math.abs(dx) > 10f && !isDragging) isDragging = true
                    if (isDragging && dx > 0) { view.translationX = dx; view.alpha = 1f - (dx / view.width).coerceIn(0f, 0.5f); true } else false
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        isDragging = false
                        if (view.translationX > view.width * 0.2f) {
                            view.animate().translationX(view.width.toFloat()).alpha(0f).setDuration(200).withEndAction {
                                subtitlePopup?.dismiss(); view.translationX = 0f; view.alpha = 1f
                                dialogOpen = false; if (wasPlaying) currentPlayer?.play(); resetHideTimer(); subtitlePopup = null
                            }.start()
                        } else { view.animate().translationX(0f).alpha(1f).setDuration(200).start() }
                        true
                    } else false
                }
                else -> false
            }
        }
        subtitlePopup = PopupWindow(view, 300.dpToPx(), WindowManager.LayoutParams.MATCH_PARENT, true).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT)); isOutsideTouchable = true; isFocusable = false; elevation = 20f; animationStyle = 0
        }
        dialogOpen = true; wasPlaying = currentPlayer?.isPlaying ?: false
        if (wasPlaying) currentPlayer?.pause()
        subtitlePopup?.setOnDismissListener {
            dialogOpen = false; if (wasPlaying) currentPlayer?.play()
            handler.postDelayed({ updatePlayPauseIcon(currentPlayer?.isPlaying ?: false) }, 300); resetHideTimer(); subtitlePopup = null
        }
        view.translationX = 300.dpToPx().toFloat()
        view.animate().translationX(0f).setDuration(400).setInterpolator(DecelerateInterpolator()).start()
        subtitlePopup?.showAtLocation(playerView, Gravity.TOP or Gravity.END, 0, 0)
    }

    private fun updateSubtitleButtons(container: LinearLayout) {
        for (i in 0 until container.childCount) {
            val tv = container.getChildAt(i) as? TextView ?: continue
            if (i == selectedSubtitleIndex) {
                tv.background = resources.getDrawable(R.drawable.track_item_active_bg, null)
                tv.setTextColor(Color.parseColor("#2b1055")); tv.setTypeface(null, Typeface.BOLD)
            } else {
                tv.background = resources.getDrawable(R.drawable.track_item_bg, null)
                tv.setTextColor(Color.WHITE); tv.setTypeface(null, Typeface.NORMAL)
            }
        }
    }

    private fun setupCustomization(view: View, tarjaSlider: SeekBar, shadowIntensitySlider: SeekBar) {
        val colorRow = view.findViewById<LinearLayout>(R.id.color_row)
        for (i in 0 until 5) {
            val corItem = colorRow.getChildAt(i) as FrameLayout
            val retanguloId = resources.getIdentifier("retangulo_$i", "id", packageName)
            val retangulo = corItem.findViewById<View>(retanguloId)
            val base = cores[i]
            (retangulo.background as GradientDrawable).setColor(Color.parseColor(base.h))
            if (base.h == cfgColorHex) {
                retangulo.background = resources.getDrawable(R.drawable.color_swatch_selected, null)
                (retangulo.background as GradientDrawable).setColor(Color.parseColor(base.h))
            }
            retangulo.setOnClickListener {
                cfgColorHex = base.h; cfgColorName = base.n
                customSubtitleView.textColor = Color.parseColor(getCorAtual())
                customSubtitleView.invalidate(); updateColorRetangulos(colorRow)
            }
        }
        listOf(R.id.size_small to 22f, R.id.size_medium to 24f, R.id.size_large to 26f).forEach { (id, size) ->
            view.findViewById<Button>(id).setOnClickListener {
                customSubtitleView.textSizeSp = size; updateButtonStates(view)
            }
        }
        listOf(R.id.border_thin to "thin", R.id.border_medium to "medium", R.id.border_thick to "thick").forEach { (id, style) ->
            view.findViewById<Button>(id).setOnClickListener {
                cfgBorder = if (cfgBorder == style) "none" else style
                applySubtitleStyle(); updateButtonStates(view)
            }
        }
        listOf(R.id.shadow_light to "light", R.id.shadow_medium to "medium", R.id.shadow_heavy to "heavy").forEach { (id, style) ->
            view.findViewById<Button>(id).setOnClickListener {
                cfgShadow = if (cfgShadow == style) "none" else style
                applySubtitleStyle(); updateButtonStates(view)
            }
        }
        tarjaSlider.progress = cfgBgIntensity
        tarjaSlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fu: Boolean) {
                if (fu) { cfgBgIntensity = p; customSubtitleView.bgAlpha = (p * 255 / 100); customSubtitleView.invalidate() }
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        shadowIntensitySlider.progress = (cfgShadowAlpha * 100).toInt()
        shadowIntensitySlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fu: Boolean) {
                if (fu) { cfgShadowAlpha = p / 100f; applySubtitleStyle() }
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        updateButtonStates(view)
    }

    private fun updateColorRetangulos(colorRow: LinearLayout) {
        for (i in 0 until 5) {
            val corItem = colorRow.getChildAt(i) as FrameLayout
            val retanguloId = resources.getIdentifier("retangulo_$i", "id", packageName)
            val retangulo = corItem.findViewById<View>(retanguloId)
            val base = cores[i]
            if (base.h == cfgColorHex) {
                retangulo.background = resources.getDrawable(R.drawable.color_swatch_selected, null)
                (retangulo.background as GradientDrawable).setColor(Color.parseColor(base.h))
            } else {
                retangulo.background = resources.getDrawable(R.drawable.color_swatch, null)
                (retangulo.background as GradientDrawable).setColor(Color.parseColor(base.h))
            }
        }
    }

    private fun applySubtitleStyle() {
        when (cfgBorder) {
            "thin" -> { customSubtitleView.outlineWidthDp = 1.5f; customSubtitleView.showOutline = true }
            "medium" -> { customSubtitleView.outlineWidthDp = 4f; customSubtitleView.showOutline = true }
            "thick" -> { customSubtitleView.outlineWidthDp = 5f; customSubtitleView.showOutline = true }
            "none" -> { customSubtitleView.outlineWidthDp = 0f; customSubtitleView.showOutline = false }
        }
        customSubtitleView.outlineColor = Color.BLACK
        when (cfgShadow) {
            "light" -> customSubtitleView.shadowStrength = 2f
            "medium" -> customSubtitleView.shadowStrength = 4f
            "heavy" -> customSubtitleView.shadowStrength = 6f
            "none" -> customSubtitleView.shadowStrength = 0f
        }
        val alpha = (cfgShadowAlpha * 255).toInt().coerceIn(0, 255)
        customSubtitleView.shadowColor = Color.argb(alpha, 0, 0, 0)
        customSubtitleView.invalidate()
    }

    private fun updateButtonStates(view: View) {
        mapOf(R.id.size_small to 20f, R.id.size_medium to 26f, R.id.size_large to 32f).forEach { (id, size) ->
            val btn = view.findViewById<Button>(id)
            if (customSubtitleView.textSizeSp == size) {
                btn.background = resources.getDrawable(R.drawable.config_btn_active, null)
                btn.setTextColor(Color.parseColor("#2b1055"))
            } else {
                btn.background = resources.getDrawable(R.drawable.config_btn_bg, null)
                btn.setTextColor(Color.WHITE)
            }
        }
        mapOf(R.id.border_thin to "thin", R.id.border_medium to "medium", R.id.border_thick to "thick").forEach { (id, style) ->
            val btn = view.findViewById<Button>(id)
            if (cfgBorder == style) {
                btn.background = resources.getDrawable(R.drawable.config_btn_active, null)
                btn.setTextColor(Color.parseColor("#2b1055"))
            } else {
                btn.background = resources.getDrawable(R.drawable.config_btn_bg, null)
                btn.setTextColor(Color.WHITE)
            }
        }
        mapOf(R.id.shadow_light to "light", R.id.shadow_medium to "medium", R.id.shadow_heavy to "heavy").forEach { (id, style) ->
            val btn = view.findViewById<Button>(id)
            if (cfgShadow == style) {
                btn.background = resources.getDrawable(R.drawable.config_btn_active, null)
                btn.setTextColor(Color.parseColor("#2b1055"))
            } else {
                btn.background = resources.getDrawable(R.drawable.config_btn_bg, null)
                btn.setTextColor(Color.WHITE)
            }
        }
    }

    private fun dismissAllPanels() {
        audioPopup?.dismiss(); audioPopup = null
        subtitlePopup?.dismiss(); subtitlePopup = null
        dialogOpen = false
    }

    private fun formatTime(ms: Long): String {
        val s = (ms / 1000) % 60; val m = (ms / 60000) % 60; val h = ms / 3600000
        return if (h > 0) String.format("%02d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
    }

    private fun checkPermissions() {
        val pm = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED)
                pm.add(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED)
                pm.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (pm.isNotEmpty()) ActivityCompat.requestPermissions(this, pm.toTypedArray(), PERMISSION_REQUEST_CODE)
    }

    override fun onStop() { super.onStop(); saveSettings(); currentPlayer?.pause() }

    override fun onDestroy() {
        super.onDestroy(); saveSettings()
        exoPlayer?.release(); castPlayer?.release()
        handler.removeCallbacksAndMessages(null)
    }
}