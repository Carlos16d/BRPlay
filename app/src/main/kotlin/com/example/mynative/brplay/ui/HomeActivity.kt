package com.example.mynative.brplay.ui

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.mynative.brplay.R
import com.example.mynative.brplay.data.StorageManager
import com.example.mynative.brplay.models.*
import com.example.mynative.brplay.player.VideoPlayerActivity

class HomeActivity : BaseActivity() {
    
    private lateinit var storage: StorageManager
    private lateinit var carouselContainer: LinearLayout
    private lateinit var bannerTitle: TextView
    private lateinit var bannerSubtitle: TextView
    private lateinit var bannerImage: ImageView
    private lateinit var tabSeries: TextView
    private lateinit var tabFilmes: TextView
    private lateinit var tabCategorias: TextView
    private lateinit var tabClose: TextView
    private lateinit var tabAllSeries: TextView
    private lateinit var tabAllFilmes: TextView
    
    private var appData: AppData = AppData()
    private var currentProfile: UserProfile? = null
    private var bannerInMyList = false
    private val handler = Handler(Looper.getMainLooper())
    private var animatedAvatarClone: View? = null
    private var avatarBorderView: View? = null
    private var isSeriesActive = false
    private var isFilmesActive = false
    
    private var bannerItems = mutableListOf<Movie>()
    private var bannerIndex = 0
    private val bannerHandler = Handler(Looper.getMainLooper())
    private var bannerRunnable: Runnable? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        makeFullScreen()
        
        storage = StorageManager(this)
        
        initViews()
        loadCurrentProfile()
        loadAppData()
        setupBanner()
        setupCarousels()
        setupListeners()
        setupTabs()
        setupBannerRotation()
        
        if (intent.getBooleanExtra("animate_profile", false)) {
            findViewById<View>(R.id.bannerContainer).alpha = 0f
            carouselContainer.alpha = 0f
            
            handler.postDelayed({
                handleProfileArrivalAnimation()
            }, 100)
        } else {
            animateEntrance()
        }
    }
    
    override fun onResume() {
        super.onResume()
        loadAppData()
        setupBanner()
        setupCarousels()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        bannerHandler.removeCallbacks(bannerRunnable ?: return)
    }
    
    // ==================== TABS ====================
    
    private fun setupTabs() {
        tabSeries = findViewById(R.id.tabSeries)
        tabFilmes = findViewById(R.id.tabFilmes)
        tabCategorias = findViewById(R.id.tabCategorias)
        tabClose = findViewById(R.id.tabClose)
        tabAllSeries = findViewById(R.id.tabAllSeries)
        tabAllFilmes = findViewById(R.id.tabAllFilmes)
        
        tabClose.visibility = View.INVISIBLE
        tabClose.alpha = 0f
        tabClose.scaleX = 0f
        tabClose.scaleY = 0f
        
        tabAllSeries.visibility = View.INVISIBLE
        tabAllSeries.alpha = 0f
        tabAllSeries.scaleX = 0f
        tabAllSeries.scaleY = 0f
        
        tabAllFilmes.visibility = View.INVISIBLE
        tabAllFilmes.alpha = 0f
        tabAllFilmes.scaleX = 0f
        tabAllFilmes.scaleY = 0f
        
        tabSeries.setOnClickListener { toggleSeries() }
        tabFilmes.setOnClickListener { toggleFilmes() }
        tabCategorias.setOnClickListener { showCategoriesMenu() }
        tabClose.setOnClickListener { closeTabs() }
        tabAllSeries.setOnClickListener { showCategoriesMenu() }
        tabAllFilmes.setOnClickListener { showCategoriesMenu() }
    }
    
    private fun toggleSeries() {
        if (isSeriesActive) {
            closeTabs()
        } else {
            isSeriesActive = true
            isFilmesActive = false
            
            tabSeries.setBackgroundResource(R.drawable.bg_tab_active)
            tabSeries.setTextColor(Color.BLACK)
            
            tabSeries.animate()
                .translationX(dp(40).toFloat())
                .setDuration(400)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()
            
            tabFilmes.animate()
                .alpha(0f)
                .setDuration(200)
                .withEndAction {
                    tabFilmes.visibility = View.INVISIBLE
                    tabFilmes.isClickable = false
                }
                .start()
            
            tabCategorias.animate()
                .alpha(0f)
                .setDuration(200)
                .withEndAction {
                    tabCategorias.visibility = View.INVISIBLE
                    tabCategorias.isClickable = false
                }
                .start()
            
            tabClose.visibility = View.VISIBLE
            tabClose.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationX(dp(20).toFloat())
                .setDuration(300)
                .start()
            
            tabAllSeries.visibility = View.VISIBLE
            tabAllSeries.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationX(dp(30).toFloat())
                .setDuration(300)
                .start()
        }
    }
    
    private fun toggleFilmes() {
        if (isFilmesActive) {
            closeTabs()
        } else {
            isFilmesActive = true
            isSeriesActive = false
            
            tabFilmes.setBackgroundResource(R.drawable.bg_tab_active)
            tabFilmes.setTextColor(Color.BLACK)
            
            tabFilmes.animate()
                .translationX(-dp(45).toFloat())
                .setDuration(400)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()
            
            tabSeries.animate()
                .alpha(0f)
                .setDuration(200)
                .withEndAction {
                    tabSeries.visibility = View.INVISIBLE
                    tabSeries.isClickable = false
                }
                .start()
            
            tabCategorias.animate()
                .alpha(0f)
                .setDuration(200)
                .withEndAction {
                    tabCategorias.visibility = View.INVISIBLE
                    tabCategorias.isClickable = false
                }
                .start()
            
            tabClose.visibility = View.VISIBLE
            tabClose.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationX(dp(20).toFloat())
                .setDuration(300)
                .start()
            
            tabAllFilmes.visibility = View.VISIBLE
            tabAllFilmes.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationX(dp(30).toFloat())
                .setDuration(300)
                .start()
        }
    }
    
    private fun closeTabs() {
        isSeriesActive = false
        isFilmesActive = false
        
        tabSeries.visibility = View.VISIBLE
        tabSeries.isClickable = true
        tabSeries.setBackgroundResource(R.drawable.bg_tab_inactive)
        tabSeries.setTextColor(Color.parseColor("#808080"))
        tabSeries.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(400)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
        
        tabFilmes.visibility = View.VISIBLE
        tabFilmes.isClickable = true
        tabFilmes.setBackgroundResource(R.drawable.bg_tab_inactive)
        tabFilmes.setTextColor(Color.parseColor("#808080"))
        tabFilmes.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(400)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
        
        tabCategorias.visibility = View.VISIBLE
        tabCategorias.isClickable = true
        tabCategorias.setBackgroundResource(R.drawable.bg_tab_inactive)
        tabCategorias.setTextColor(Color.parseColor("#808080"))
        tabCategorias.animate()
            .alpha(1f)
            .setDuration(300)
            .start()
        
        tabClose.animate()
            .alpha(0f)
            .scaleX(0f)
            .scaleY(0f)
            .setDuration(300)
            .withEndAction {
                tabClose.visibility = View.INVISIBLE
            }
            .start()
        
        tabAllSeries.animate()
            .alpha(0f)
            .scaleX(0f)
            .scaleY(0f)
            .setDuration(300)
            .withEndAction {
                tabAllSeries.visibility = View.INVISIBLE
            }
            .start()
        
        tabAllFilmes.animate()
            .alpha(0f)
            .scaleX(0f)
            .scaleY(0f)
            .setDuration(300)
            .withEndAction {
                tabAllFilmes.visibility = View.INVISIBLE
            }
            .start()
    }
    
    private fun showCategoriesMenu() {
        val genres = listOf("Ação", "Comédia", "Drama", "Ficção Científica", "Terror", 
                            "Romance", "Documentário", "Animação", "Suspense", "Aventura", 
                            "Policial", "Musical", "Guerra", "Faroeste")
        
        AlertDialog.Builder(this)
            .setTitle("Gêneros")
            .setItems(genres.toTypedArray()) { _, which ->
                Toast.makeText(this, "Categoria: ${genres[which]}", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    // ==================== BANNER ROTATION ====================
    
    private fun setupBannerRotation() {
        bannerItems.clear()
        appData.carousels.forEach { carousel ->
            carousel.movies.forEach { movie ->
                if (movie.imageUrl.isNotEmpty()) {
                    bannerItems.add(movie)
                }
            }
        }
        
        if (bannerItems.isEmpty()) return
        
        bannerRunnable = object : Runnable {
            override fun run() {
                val movie = bannerItems[bannerIndex % bannerItems.size]
                showBannerItem(movie)
                bannerIndex++
                bannerHandler.postDelayed(this, 15000)
            }
        }
        
        bannerHandler.post(bannerRunnable!!)
    }
    
    private fun showBannerItem(movie: Movie) {
        bannerTitle.text = movie.title
        bannerSubtitle.text = "${movie.year} • ${movie.rating}"
        
        if (movie.imageUrl.isNotEmpty()) {
            Glide.with(this)
                .load(movie.imageUrl)
                .centerCrop()
                .into(bannerImage)
            
            extractDominantColor(movie.imageUrl)
        }
        
        bannerHandler.postDelayed({
            if (movie.trailerUrl.isNotEmpty()) {
                Toast.makeText(this, "🎬 Trailer: ${movie.title}", Toast.LENGTH_SHORT).show()
            }
        }, 5000)
    }
    
    private fun extractDominantColor(imageUrl: String) {
        val rootView = findViewById<View>(android.R.id.content)
        val scrollView = findViewById<ScrollView>(R.id.scrollView)
        
        Glide.with(this)
            .asBitmap()
            .load(imageUrl)
            .centerCrop()
            .into(object : com.bumptech.glide.request.target.CustomTarget<android.graphics.Bitmap>() {
                override fun onResourceReady(resource: android.graphics.Bitmap, transition: com.bumptech.glide.request.transition.Transition<in android.graphics.Bitmap>?) {
                    val bitmap = android.graphics.Bitmap.createScaledBitmap(resource, 50, 50, false)
                    var red = 0
                    var green = 0
                    var blue = 0
                    val totalPixels = 50 * 50
                    
                    for (x in 0 until 50) {
                        for (y in 0 until 50) {
                            val pixel = bitmap.getPixel(x, y)
                            red += Color.red(pixel)
                            green += Color.green(pixel)
                            blue += Color.blue(pixel)
                        }
                    }
                    
                    val avgRed = red / totalPixels
                    val avgGreen = green / totalPixels
                    val avgBlue = blue / totalPixels
                    
                    val darkRed = (avgRed * 0.3).toInt()
                    val darkGreen = (avgGreen * 0.3).toInt()
                    val darkBlue = (avgBlue * 0.3).toInt()
                    
                    val darkColor = Color.rgb(darkRed, darkGreen, darkBlue)
                    
                    val gradient = android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(darkColor, Color.BLACK)
                    )
                    rootView.background = gradient
                    
                    scrollView.setOnScrollChangeListener { _, _, _, _, _ ->
                        val scrollY = scrollView.scrollY
                        val maxScroll = 500
                        val factor = Math.min(scrollY.toFloat() / maxScroll, 1f)
                        rootView.setBackgroundColor(Color.rgb(
                            (darkRed * (1 - factor)).toInt(),
                            (darkGreen * (1 - factor)).toInt(),
                            (darkBlue * (1 - factor)).toInt()
                        ))
                    }
                }
                
                override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) {}
            })
    }
    
    // ==================== PROFILE ANIMATION ====================
    
    private fun handleProfileArrivalAnimation() {
        val emoji = intent.getStringExtra("avatar_emoji") ?: "👤"
        val color = intent.getStringExtra("avatar_color") ?: "#1E88E5"
        val size = intent.getIntExtra("avatar_size", 100)
        val startX = intent.getFloatExtra("avatar_x", 0f)
        val startY = intent.getFloatExtra("avatar_y", 0f)
        
        val rootView = findViewById<android.widget.FrameLayout>(android.R.id.content)
        
        val clone: View = if (emoji.startsWith("http")) {
            ImageView(this).apply {
                layoutParams = android.widget.FrameLayout.LayoutParams(size, size)
                x = startX
                y = startY
                scaleType = ImageView.ScaleType.CENTER_CROP
                elevation = dp(10).toFloat()
                visibility = View.VISIBLE
                alpha = 1f
                pivotX = size / 2f
                pivotY = size / 2f
                
                Glide.with(this@HomeActivity)
                    .load(emoji)
                    .centerCrop()
                    .into(this)
            }
        } else {
            TextView(this).apply {
                text = emoji
                textSize = 48f
                gravity = Gravity.CENTER
                background = createCircleBackground(color)
                layoutParams = android.widget.FrameLayout.LayoutParams(size, size)
                x = startX
                y = startY
                elevation = dp(10).toFloat()
                visibility = View.VISIBLE
                alpha = 1f
                pivotX = size / 2f
                pivotY = size / 2f
            }
        }
        
        rootView.addView(clone)
        animatedAvatarClone = clone
        
        val centerX = rootView.width / 2f - size / 2f
        val centerY = rootView.height / 2f - size / 2f
        
        clone.animate()
            .x(centerX)
            .y(centerY)
            .scaleX(2.0f)
            .scaleY(2.0f)
            .setDuration(600)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                val reducedSize = size * 0.22f
                val targetX = rootView.width * 0.66f
                val targetY = rootView.height - reducedSize - dp(93).toFloat()
                
                clone.animate()
                    .x(targetX)
                    .y(targetY)
                    .scaleX(0.22f)
                    .scaleY(0.22f)
                    .setDuration(800)
                    .setInterpolator(AccelerateDecelerateInterpolator())
                    .withEndAction {
                        clone.x = targetX
                        clone.y = targetY
                        clone.scaleX = 0.22f
                        clone.scaleY = 0.22f
                        clone.visibility = View.VISIBLE
                        clone.alpha = 1f
                        
                        // Criar borda branca EXATAMENTE na posição do avatar
                        val borderSize = reducedSize.toInt()
                        val borderView = View(this).apply {
                            layoutParams = android.widget.FrameLayout.LayoutParams(
                                borderSize,
                                borderSize
                            ).apply {
                                leftMargin = targetX.toInt()
                                topMargin = targetY.toInt()
                            }
                            background = createAvatarBorderBackground()
                            visibility = View.GONE
                            alpha = 0f
                            elevation = dp(11).toFloat()
                        }
                        
                        rootView.addView(borderView)
                        avatarBorderView = borderView
                        
                        animateEntrance()
                    }
                    .start()
            }
            .start()
    }
    
    private fun createAvatarBorderBackground(): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
            setStroke(dp(2), Color.WHITE)
        }
    }
    
    private fun createCircleBackground(colorHex: String): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(Color.parseColor(colorHex))
        }
    }
    
    private fun initViews() {
        carouselContainer = findViewById(R.id.carouselContainer)
        bannerTitle = findViewById(R.id.bannerTitle)
        bannerSubtitle = findViewById(R.id.bannerSubtitle)
        bannerImage = findViewById(R.id.bannerImage)
    }
    
    private fun loadCurrentProfile() {
        currentProfile = storage.getCurrentProfile()
    }
    
    private fun loadAppData() {
        appData = storage.loadAppData()
    }
    
    private fun setupBanner() {
        val banner = appData.banner
        
        if (banner.title.isNotEmpty()) {
            bannerTitle.visibility = View.VISIBLE
            bannerTitle.text = banner.title
        } else {
            bannerTitle.visibility = View.GONE
        }
        
        if (banner.subtitle.isNotEmpty()) {
            bannerSubtitle.visibility = View.VISIBLE
            bannerSubtitle.text = banner.subtitle
        } else {
            bannerSubtitle.visibility = View.GONE
        }
        
        val btnPlay = findViewById<Button>(R.id.btnPlayBanner)
        val btnList = findViewById<Button>(R.id.btnMyListBanner)
        
        if (banner.trailerUrl.isNotEmpty()) {
            btnPlay.visibility = View.VISIBLE
            btnList.visibility = View.VISIBLE
            btnPlay.setOnClickListener {
                openPlayer(banner.trailerUrl, banner.title)
            }
            btnList.setOnClickListener {
                toggleBannerMyList()
            }
        } else {
            btnPlay.visibility = View.GONE
            btnList.visibility = View.GONE
        }
    }
    
    private fun setupCarousels() {
        carouselContainer.removeAllViews()
        
        appData.carousels.forEach { carousel ->
            if (carousel.movies.isNotEmpty()) {
                addCarouselToContainer(carousel)
            }
        }
    }
    
    private fun addCarouselToContainer(carousel: Carousel) {
        val titleView = TextView(this).apply {
            text = carousel.name
            textSize = 16f
            setTextColor(resources.getColor(R.color.white))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(dp(16), dp(20), dp(16), dp(8))
        }
        carouselContainer.addView(titleView)
        
        val recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(
                this@HomeActivity,
                LinearLayoutManager.HORIZONTAL,
                false
            )
            adapter = MovieAdapter(
                this@HomeActivity,
                carousel.movies
            ) { movie ->
                showMovieDetails(movie)
            }
            setPadding(dp(8), 0, dp(8), dp(16))
            clipToPadding = false
        }
        carouselContainer.addView(recyclerView)
    }
    
    private fun setupListeners() {
        findViewById<ImageView>(R.id.btnDownloads).setOnClickListener {
            showDownloads()
        }
        
        findViewById<LinearLayout>(R.id.navHome).setOnClickListener {
            scrollToTop()
            setActiveNav("home")
            animateNavItem(findViewById(R.id.navHome))
        }
        
        findViewById<LinearLayout>(R.id.navNews).setOnClickListener {
            setActiveNav("news")
            animateNavItem(findViewById(R.id.navNews))
            Toast.makeText(this, "Novidades em breve!", Toast.LENGTH_SHORT).show()
        }
        
        findViewById<LinearLayout>(R.id.navSearch).setOnClickListener {
            setActiveNav("search")
            animateNavItem(findViewById(R.id.navSearch))
            showSearchDialog()
        }
        
        findViewById<LinearLayout>(R.id.navAccount).setOnClickListener {
            setActiveNav("account")
            animateNavItem(findViewById(R.id.navAccount))
            
            // Mostrar borda branca SE existir
            avatarBorderView?.let { border ->
                border.visibility = View.VISIBLE
                border.animate()
                    .alpha(1f)
                    .setDuration(200)
                    .start()
            }
            
            showProfilePage()
        }
    }
    
    private fun animateNavItem(view: View) {
        view.animate()
            .scaleX(1.15f)
            .scaleY(1.15f)
            .setDuration(150)
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .start()
            }
            .start()
    }
    
    private fun setActiveNav(activeNav: String) {
        findViewById<ImageView>(R.id.iconHome).setColorFilter(Color.parseColor("#8E8E93"))
        findViewById<ImageView>(R.id.iconNews).setColorFilter(Color.parseColor("#8E8E93"))
        findViewById<ImageView>(R.id.iconSearch).setColorFilter(Color.parseColor("#8E8E93"))
        
        findViewById<TextView>(R.id.textHome).setTextColor(Color.parseColor("#8E8E93"))
        findViewById<TextView>(R.id.textNews).setTextColor(Color.parseColor("#8E8E93"))
        findViewById<TextView>(R.id.textSearch).setTextColor(Color.parseColor("#8E8E93"))
        findViewById<TextView>(R.id.textAccount).setTextColor(Color.parseColor("#8E8E93"))
        
        when (activeNav) {
            "home" -> {
                findViewById<ImageView>(R.id.iconHome).setColorFilter(Color.WHITE)
                findViewById<TextView>(R.id.textHome).setTextColor(Color.WHITE)
                avatarBorderView?.visibility = View.GONE
            }
            "news" -> {
                findViewById<ImageView>(R.id.iconNews).setColorFilter(Color.WHITE)
                findViewById<TextView>(R.id.textNews).setTextColor(Color.WHITE)
                avatarBorderView?.visibility = View.GONE
            }
            "search" -> {
                findViewById<ImageView>(R.id.iconSearch).setColorFilter(Color.WHITE)
                findViewById<TextView>(R.id.textSearch).setTextColor(Color.WHITE)
                avatarBorderView?.visibility = View.GONE
            }
            "account" -> {
                findViewById<TextView>(R.id.textAccount).setTextColor(Color.WHITE)
                avatarBorderView?.visibility = View.VISIBLE
                avatarBorderView?.alpha = 1f
            }
        }
    }
    
    private fun animateEntrance() {
        val bannerContainer = findViewById<View>(R.id.bannerContainer)
        val bannerAnimator = ObjectAnimator.ofPropertyValuesHolder(
            bannerContainer,
            PropertyValuesHolder.ofFloat("alpha", 0f, 1f),
            PropertyValuesHolder.ofFloat("translationY", 50f, 0f)
        )
        bannerAnimator.duration = 400
        bannerAnimator.interpolator = AccelerateDecelerateInterpolator()
        bannerAnimator.start()
        
        val containerAnimator = ObjectAnimator.ofPropertyValuesHolder(
            carouselContainer,
            PropertyValuesHolder.ofFloat("alpha", 0f, 1f),
            PropertyValuesHolder.ofFloat("translationY", 30f, 0f)
        )
        containerAnimator.duration = 400
        containerAnimator.startDelay = 100
        containerAnimator.interpolator = AccelerateDecelerateInterpolator()
        containerAnimator.start()
    }
    
    private fun showProfilePage() {
        val intent = Intent(this, ProfilePageActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
    
    private fun toggleBannerMyList() {
        bannerInMyList = !bannerInMyList
        val btn = findViewById<Button>(R.id.btnMyListBanner)
        btn.text = if (bannerInMyList) "✓ Na Lista" else "+  Minha Lista"
        
        Toast.makeText(
            this,
            if (bannerInMyList) "Adicionado à lista!" else "Removido da lista",
            Toast.LENGTH_SHORT
        ).show()
    }
    
    private fun showMovieDetails(movie: Movie) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_movie_details, null)
        
        val imageView = dialogView.findViewById<ImageView>(R.id.dialogMovieImage)
        if (movie.imageUrl.isNotEmpty()) {
            Glide.with(this)
                .load(movie.imageUrl)
                .placeholder(R.drawable.bg_banner)
                .error(R.drawable.bg_banner)
                .centerCrop()
                .into(imageView)
        }
        
        dialogView.findViewById<TextView>(R.id.dialogMovieTitle).text = movie.title
        
        val metaParts = mutableListOf<String>()
        if (movie.year.isNotEmpty()) metaParts.add(movie.year)
        metaParts.add(movie.rating)
        metaParts.add(movie.resolution)
        if (movie.isDubbed) metaParts.add("DUB")
        if (movie.isSubtitled) metaParts.add("LEG")
        dialogView.findViewById<TextView>(R.id.dialogMovieMeta).text = metaParts.joinToString(" • ")
        
        val badgeContainer = dialogView.findViewById<LinearLayout>(R.id.dialogBadgeContainer)
        badgeContainer.removeAllViews()
        if (movie.isNew) addDialogBadge(badgeContainer, "NOVO", "#E50914")
        if (movie.hasNewEpisodes) addDialogBadge(badgeContainer, "EP NOVO", "#E50914")
        if (movie.dubbingAdded) addDialogBadge(badgeContainer, "DUB+", "#E67E22")
        if (movie.isDubbed) addDialogBadge(badgeContainer, "DUBLADO", "#E67E22")
        if (movie.isSubtitled) addDialogBadge(badgeContainer, "LEGENDADO", "#8E44AD")
        
        dialogView.findViewById<TextView>(R.id.dialogMovieDesc).text = 
            if (movie.description.isNotEmpty()) movie.description else "Sem descrição disponível."
        
        dialogView.findViewById<TextView>(R.id.dialogMovieCast).text = 
            if (movie.cast.isNotEmpty()) movie.cast.joinToString(", ") else "Elenco não disponível"
        
        dialogView.findViewById<Button>(R.id.dialogBtnPlay).setOnClickListener {
            playMovie(movie)
        }
        
        dialogView.findViewById<Button>(R.id.dialogBtnMyList).setOnClickListener {
            addToMyList(movie)
        }
        
        dialogView.findViewById<Button>(R.id.dialogBtnLike).setOnClickListener {
            movie.isFavorite = true
            storage.saveAppData(appData)
            Toast.makeText(this, "👍 Marcado como favorito!", Toast.LENGTH_SHORT).show()
        }
        
        dialogView.findViewById<Button>(R.id.dialogBtnDislike).setOnClickListener {
            movie.isFavorite = false
            storage.saveAppData(appData)
            Toast.makeText(this, "👎 Removido dos favoritos!", Toast.LENGTH_SHORT).show()
        }
        
        val episodesContainer = dialogView.findViewById<LinearLayout>(R.id.dialogEpisodesContainer)
        if (movie.episodes.isNotEmpty()) {
            episodesContainer.visibility = View.VISIBLE
            val episodesList = dialogView.findViewById<LinearLayout>(R.id.dialogEpisodesList)
            episodesList.removeAllViews()
            
            movie.episodes.take(10).forEach { episode ->
                val episodeRow = TextView(this).apply {
                    text = "Ep ${episode.number}: ${episode.title}"
                    textSize = 13f
                    setTextColor(resources.getColor(R.color.gray_light))
                    setPadding(0, 8, 0, 8)
                    setOnClickListener {
                        val url = episode.videoUrls.firstOrNull() 
                            ?: episode.torrentUrl 
                            ?: episode.magnetUri
                            ?: movie.videoUrls.firstOrNull()
                        
                        if (url != null) {
                            openPlayer(url, "${movie.title} - ${episode.title}")
                        } else {
                            Toast.makeText(this@HomeActivity, "Episódio indisponível", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                episodesList.addView(episodeRow)
            }
        } else {
            episodesContainer.visibility = View.GONE
        }
        
        val relatedContainer = dialogView.findViewById<LinearLayout>(R.id.dialogRelatedContainer)
        relatedContainer.removeAllViews()
        appData.carousels.forEach { carousel ->
            carousel.movies.filter { it.title != movie.title }.take(5).forEach { relatedMovie ->
                val relatedImage = ImageView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(100), dp(150)).apply {
                        marginEnd = dp(8)
                    }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    if (relatedMovie.imageUrl.isNotEmpty()) {
                        Glide.with(this@HomeActivity)
                            .load(relatedMovie.imageUrl)
                            .centerCrop()
                            .into(this)
                    }
                    setOnClickListener {
                        showMovieDetails(relatedMovie)
                    }
                }
                relatedContainer.addView(relatedImage)
            }
        }
        
        AlertDialog.Builder(this)
            .setView(dialogView)
            .setNegativeButton("Fechar", null)
            .show()
    }
    
    private fun addDialogBadge(container: LinearLayout, text: String, color: String) {
        val badge = TextView(this).apply {
            this.text = text
            textSize = 10f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = dp(4).toFloat()
                setColor(Color.parseColor(color))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(6)
            }
        }
        container.addView(badge)
    }
    
    private fun playMovie(movie: Movie) {
        val url = movie.videoUrls.firstOrNull() 
            ?: movie.torrentUrl 
            ?: movie.magnetUri 
            ?: return
        
        openPlayer(url, movie.title)
    }
    
    private fun showEpisodePicker(movie: Movie) {
        val episodeTitles = movie.episodes.map { 
            "Ep ${it.number}: ${it.title}" 
        }.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle("${movie.title} - Episódios")
            .setItems(episodeTitles) { _, which ->
                val episode = movie.episodes[which]
                val url = episode.videoUrls.firstOrNull() 
                    ?: episode.torrentUrl 
                    ?: episode.magnetUri
                
                if (url != null) {
                    openPlayer(url, "${movie.title} - ${episode.title}")
                } else {
                    Toast.makeText(this, "Episódio indisponível", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showMovieInfo(movie: Movie) {
        AlertDialog.Builder(this)
            .setTitle(movie.title)
            .setMessage(
                """
                Ano: ${movie.year}
                Classificação: ${movie.rating}
                Gênero: ${movie.genre}
                País: ${movie.country}
                Resolução: ${movie.resolution}
                ${if (movie.isDubbed) "• Dublado" else ""}
                ${if (movie.isSubtitled) "• Legendado" else ""}
                
                ${movie.description}
                """.trimIndent()
            )
            .setPositiveButton("Fechar", null)
            .show()
    }
    
    private fun addToMyList(movie: Movie) {
        val profileId = currentProfile?.id ?: return
        val myList = storage.loadMyList(profileId).toMutableList()
        
        if (myList.none { it.title == movie.title }) {
            myList.add(movie)
            storage.saveMyList(profileId, myList)
            Toast.makeText(this, R.string.msg_added_list, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Já está na sua lista!", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun openPlayer(url: String, title: String) {
        val isTorrent = url.startsWith("magnet:") || url.endsWith(".torrent")
        
        if (isTorrent) {
            val intent = Intent(this, com.example.mynative.brplay.MainActivity::class.java).apply {
                putExtra("magnet", url)
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        } else {
            val intent = Intent(this, VideoPlayerActivity::class.java).apply {
                putExtra("url", url)
                putExtra("title", title)
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }
    
    private fun showAdminPanel() {
        val intent = Intent(this, AdminPanelActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
    
    private fun navigateToProfiles() {
        val intent = Intent(this, ProfileActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
    
    private fun logout() {
        storage.logout()
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
    
    private fun showSearchDialog() {
        val input = EditText(this).apply {
            hint = "Buscar filmes e séries..."
            setTextColor(resources.getColor(R.color.white))
            setHintTextColor(resources.getColor(R.color.gray))
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#1C1C1E"))
                setStroke(dp(1), Color.parseColor("#3A3A3C"))
            }
        }
        
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(8))
            addView(input)
        }
        
        AlertDialog.Builder(this)
            .setTitle("🔍 Buscar")
            .setView(container)
            .setPositiveButton("Buscar") { _, _ ->
                val query = input.text.toString().trim()
                if (query.isNotEmpty()) {
                    filterMovies(query)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun filterMovies(query: String) {
        val results = mutableListOf<Movie>()
        appData.carousels.forEach { carousel ->
            carousel.movies.forEach { movie ->
                if (movie.title.lowercase().contains(query.lowercase())) {
                    results.add(movie)
                }
            }
        }
        
        if (results.isEmpty()) {
            Toast.makeText(this, "Nenhum resultado encontrado", Toast.LENGTH_SHORT).show()
        } else {
            val titles = results.map { it.title }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("Resultados (${results.size})")
                .setItems(titles) { _, which ->
                    showMovieDetails(results[which])
                }
                .setNegativeButton("Fechar", null)
                .show()
        }
    }
    
    private fun scrollToTop() {
        findViewById<ScrollView>(R.id.scrollView).smoothScrollTo(0, 0)
    }
    
    private fun showDownloads() {
        Toast.makeText(this, "Downloads em breve!", Toast.LENGTH_SHORT).show()
    }
    
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
    
    override fun onBackPressed() {
        val intent = Intent(this, ProfileActivity::class.java)
        startActivity(intent)
        finish()
    }
}