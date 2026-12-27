package com.example.mynative.brplay.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.mynative.brplay.R
import com.example.mynative.brplay.data.StorageManager
import com.example.mynative.brplay.models.*
import com.example.mynative.brplay.player.VideoPlayerActivity

class HomeFragment : Fragment() {
    
    private lateinit var storage: StorageManager
    private lateinit var carouselContainer: LinearLayout
    private lateinit var bannerTitle: TextView
    private lateinit var bannerSubtitle: TextView
    private lateinit var bannerImage: ImageView
    private lateinit var tabSeries: TextView
    private lateinit var tabFilmes: TextView
    private lateinit var tabCategorias: TextView
    private lateinit var tabClose: TextView
    private lateinit var tabAllCategories: TextView
    private lateinit var rootView: View
    
    private var appData: AppData = AppData()
    private var currentProfile: UserProfile? = null
    private var bannerInMyList = false
    private var isSeriesActive = false
    private var isFilmesActive = false
    private var isCategoryActive = false
    private var activeCategory: String = ""
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        rootView = inflater.inflate(R.layout.fragment_home, container, false)
        return rootView
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        storage = StorageManager(requireContext())
        currentProfile = storage.getCurrentProfile()
        
        initViews(view)
        loadAppData()
        setupBanner(view)
        setupCarousels()
        setupListeners(view)
        setupTabs(view)
        setupScrollBehavior(view)
        animateEntrance(view)
    }
    
    private fun initViews(view: View) {
        carouselContainer = view.findViewById(R.id.carouselContainer)
        bannerTitle = view.findViewById(R.id.bannerTitle)
        bannerSubtitle = view.findViewById(R.id.bannerSubtitle)
        bannerImage = view.findViewById(R.id.bannerImage)
    }
    
    private fun loadAppData() {
        appData = storage.loadAppData()
    }
    
    private fun setupScrollBehavior(view: View) {
        val scrollView = view.findViewById<ScrollView>(R.id.scrollView)
        val topBar = view.findViewById<LinearLayout>(R.id.topBar)
        
        scrollView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            if (scrollY > 150) {
                topBar.animate()
                    .alpha(0f)
                    .translationY(-topBar.height.toFloat())
                    .setDuration(300)
                    .start()
            } else {
                topBar.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(300)
                    .start()
            }
        }
    }
    
    private fun setupTabs(view: View) {
        tabSeries = view.findViewById(R.id.tabSeries)
        tabFilmes = view.findViewById(R.id.tabFilmes)
        tabCategorias = view.findViewById(R.id.tabCategorias)
        tabClose = view.findViewById(R.id.tabClose)
        tabAllCategories = view.findViewById(R.id.tabAllCategories)
        
        tabClose.visibility = View.INVISIBLE
        tabClose.alpha = 0f
        tabClose.scaleX = 0f
        tabClose.scaleY = 0f
        
        tabAllCategories.visibility = View.INVISIBLE
        tabAllCategories.alpha = 0f
        
        tabSeries.setOnClickListener { toggleSeries() }
        tabFilmes.setOnClickListener { toggleFilmes() }
        tabCategorias.setOnClickListener { showCategoriesOverlay() }
        tabClose.setOnClickListener { closeTabs() }
        tabAllCategories.setOnClickListener { showCategoriesOverlay() }
    }
    
    private fun toggleSeries() {
        if (isSeriesActive) {
            closeTabs()
        } else {
            isSeriesActive = true
            isFilmesActive = false
            isCategoryActive = false
            
            tabSeries.setBackgroundResource(R.drawable.bg_tab_active)
            tabSeries.setTextColor(Color.BLACK)
            
            tabSeries.animate()
                .translationX(dp(40).toFloat())
                .setDuration(400)
                .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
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
            
            showCloseAndAllCategories()
            
            // Procurar página "Séries" e mostrar seus carrosséis
            val seriesPage = appData.pages.find { it.name.equals("Séries", ignoreCase = true) }
            if (seriesPage != null && seriesPage.carousels.isNotEmpty()) {
                carouselContainer.removeAllViews()
                seriesPage.carousels.forEach { carousel ->
                    if (carousel.movies.isNotEmpty()) {
                        addCarouselToContainer(carousel)
                    }
                }
            } else {
                showFilteredContent("Séries")
            }
        }
    }
    
    private fun toggleFilmes() {
        if (isFilmesActive) {
            closeTabs()
        } else {
            isFilmesActive = true
            isSeriesActive = false
            isCategoryActive = false
            
            tabFilmes.setBackgroundResource(R.drawable.bg_tab_active)
            tabFilmes.setTextColor(Color.BLACK)
            
            tabFilmes.animate()
                .translationX(-dp(45).toFloat())
                .setDuration(400)
                .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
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
            
            showCloseAndAllCategories()
            
            // Procurar página "Filmes" e mostrar seus carrosséis
            val moviesPage = appData.pages.find { it.name.equals("Filmes", ignoreCase = true) }
            if (moviesPage != null && moviesPage.carousels.isNotEmpty()) {
                carouselContainer.removeAllViews()
                moviesPage.carousels.forEach { carousel ->
                    if (carousel.movies.isNotEmpty()) {
                        addCarouselToContainer(carousel)
                    }
                }
            } else {
                showFilteredContent("Filmes")
            }
        }
    }
    
    private fun showCloseAndAllCategories() {
        tabClose.visibility = View.VISIBLE
        tabClose.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .translationX(dp(20).toFloat())
            .setDuration(300)
            .start()
        
        tabAllCategories.visibility = View.VISIBLE
        tabAllCategories.animate()
            .alpha(1f)
            .setDuration(300)
            .start()
    }
    
    private fun closeTabs() {
        isSeriesActive = false
        isFilmesActive = false
        isCategoryActive = false
        activeCategory = ""
        
        tabSeries.visibility = View.VISIBLE
        tabSeries.isClickable = true
        tabSeries.setBackgroundResource(R.drawable.bg_tab_inactive)
        tabSeries.setTextColor(Color.parseColor("#808080"))
        tabSeries.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(400)
            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
            .start()
        
        tabFilmes.visibility = View.VISIBLE
        tabFilmes.isClickable = true
        tabFilmes.setBackgroundResource(R.drawable.bg_tab_inactive)
        tabFilmes.setTextColor(Color.parseColor("#808080"))
        tabFilmes.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(400)
            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
            .start()
        
        tabCategorias.visibility = View.VISIBLE
        tabCategorias.isClickable = true
        tabCategorias.text = "Categorias ▾"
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
        
        tabAllCategories.animate()
            .alpha(0f)
            .setDuration(300)
            .withEndAction {
                tabAllCategories.visibility = View.INVISIBLE
            }
            .start()
        
        setupCarousels()
    }
    
    private fun showCategoriesOverlay() {
        val genres = listOf("Ação", "Comédia", "Drama", "Ficção Científica", "Terror", 
                            "Romance", "Documentário", "Animação", "Suspense", "Aventura", 
                            "Policial", "Musical", "Guerra", "Faroeste", "Animes")
        
        // Adicionar páginas personalizadas também
        val allCategories = mutableListOf<String>()
        allCategories.addAll(genres)
        appData.pages.forEach { page ->
            if (page.type == "custom") {
                allCategories.add(page.name)
            }
        }
        
        val overlay = FrameLayout(requireContext()).apply {
            setBackgroundColor(Color.parseColor("#E6000000"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            isClickable = true
        }
        
        val scrollView = ScrollView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            isFillViewport = true
        }
        
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 80, 32, 80)
        }
        
        val titleText = TextView(requireContext()).apply {
            text = "Início"
            textSize = 32f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(24) }
        }
        container.addView(titleText)
        
        allCategories.forEach { category ->
            val categoryButton = TextView(requireContext()).apply {
                text = category
                textSize = 16f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(dp(24), dp(14), dp(24), dp(14))
                background = createCategoryBackground()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
                
                setOnClickListener {
                    (overlay.parent as? ViewGroup)?.removeView(overlay)
                    activateCategory(category)
                }
            }
            container.addView(categoryButton)
        }
        
        val closeButton = TextView(requireContext()).apply {
            text = "✕"
            textSize = 28f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = createCircleWhiteBackground()
            layoutParams = LinearLayout.LayoutParams(
                dp(64),
                dp(64)
            ).apply {
                gravity = Gravity.CENTER
                topMargin = dp(24)
            }
            
            setOnClickListener {
                (overlay.parent as? ViewGroup)?.removeView(overlay)
            }
        }
        container.addView(closeButton)
        
        scrollView.addView(container)
        overlay.addView(scrollView)
        
        val rootFrameLayout = activity?.findViewById<FrameLayout>(android.R.id.content)
        rootFrameLayout?.addView(overlay)
    }
    
    private fun activateCategory(category: String) {
        isCategoryActive = true
        isSeriesActive = false
        isFilmesActive = false
        activeCategory = category
        
        tabCategorias.text = category
        tabCategorias.setBackgroundResource(R.drawable.bg_tab_active)
        tabCategorias.setTextColor(Color.BLACK)
        
        tabCategorias.animate()
            .translationX(-dp(40).toFloat())
            .setDuration(400)
            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
            .start()
        
        tabSeries.animate()
            .alpha(0f)
            .setDuration(200)
            .withEndAction {
                tabSeries.visibility = View.INVISIBLE
                tabSeries.isClickable = false
            }
            .start()
        
        tabFilmes.animate()
            .alpha(0f)
            .setDuration(200)
            .withEndAction {
                tabFilmes.visibility = View.INVISIBLE
                tabFilmes.isClickable = false
            }
            .start()
        
        showCloseAndAllCategories()
        
        // Procurar página correspondente
        val categoryPage = appData.pages.find { it.name.equals(category, ignoreCase = true) }
        if (categoryPage != null && categoryPage.carousels.isNotEmpty()) {
            carouselContainer.removeAllViews()
            categoryPage.carousels.forEach { carousel ->
                if (carousel.movies.isNotEmpty()) {
                    addCarouselToContainer(carousel)
                }
            }
        } else {
            showFilteredContent(category)
        }
    }
    
    private fun showFilteredContent(filter: String) {
        carouselContainer.removeAllViews()
        
        // Procurar página correspondente
        val matchingPage = appData.pages.find { 
            it.name.equals(filter, ignoreCase = true) || 
            it.name.contains(filter, ignoreCase = true)
        }
        
        if (matchingPage != null && matchingPage.carousels.isNotEmpty()) {
            matchingPage.carousels.forEach { carousel ->
                if (carousel.movies.isNotEmpty()) {
                    addCarouselToContainer(carousel)
                }
            }
            return
        }
        
        // Filtrar por gênero/título
        val filteredMovies = mutableListOf<Movie>()
        
        appData.carousels.forEach { carousel ->
            carousel.movies.forEach { movie ->
                if (movie.genre.contains(filter, ignoreCase = true) ||
                    movie.title.contains(filter, ignoreCase = true)) {
                    filteredMovies.add(movie)
                }
            }
        }
        
        appData.pages.forEach { page ->
            page.carousels.forEach { carousel ->
                carousel.movies.forEach { movie ->
                    if (movie.genre.contains(filter, ignoreCase = true) ||
                        movie.title.contains(filter, ignoreCase = true)) {
                        filteredMovies.add(movie)
                    }
                }
            }
        }
        
        val titleView = TextView(requireContext()).apply {
            text = filter
            textSize = 20f
            setTextColor(resources.getColor(R.color.white))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(dp(16), dp(20), dp(16), dp(8))
        }
        carouselContainer.addView(titleView)
        
        if (filteredMovies.isEmpty()) {
            val emptyText = TextView(requireContext()).apply {
                text = "Nenhum conteúdo encontrado para \"$filter\""
                textSize = 14f
                setTextColor(Color.parseColor("#808080"))
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(24), dp(16), dp(24))
            }
            carouselContainer.addView(emptyText)
        } else {
            val recyclerView = RecyclerView(requireContext()).apply {
                layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
                adapter = MovieAdapter(requireContext(), filteredMovies) { movie ->
                    showMovieDetails(movie)
                }
                setPadding(dp(8), 0, dp(8), dp(16))
                clipToPadding = false
            }
            carouselContainer.addView(recyclerView)
        }
    }
    
    private fun createCategoryBackground(): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(Color.parseColor("#1A1A2E"))
            setStroke(dp(1), Color.parseColor("#3A3A3C"))
        }
    }
    
    private fun createCircleWhiteBackground(): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(Color.WHITE)
        }
    }
    
    private fun setupBanner(view: View) {
        val banner = appData.banner
        
        if (banner.imageUrl.isNotEmpty()) {
            Glide.with(this)
                .load(banner.imageUrl)
                .centerCrop()
                .into(bannerImage)
        }
        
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
        
        val btnPlay = view.findViewById<Button>(R.id.btnPlayBanner)
        val btnList = view.findViewById<Button>(R.id.btnMyListBanner)
        
        if (banner.trailerUrl.isNotEmpty()) {
            btnPlay.visibility = View.VISIBLE
            btnList.visibility = View.VISIBLE
            btnPlay.setOnClickListener {
                openPlayer(banner.trailerUrl, banner.title)
            }
            btnList.setOnClickListener {
                toggleBannerMyList(view)
            }
        } else {
            btnPlay.visibility = View.GONE
            btnList.visibility = View.GONE
        }
    }
    
    private fun setupCarousels() {
        carouselContainer.removeAllViews()
        
        // Mostrar APENAS carrosséis da Home
        appData.carousels.forEach { carousel ->
            if (carousel.movies.isNotEmpty()) {
                addCarouselToContainer(carousel)
            }
        }
    }
    
    private fun addCarouselToContainer(carousel: Carousel) {
        val titleView = TextView(requireContext()).apply {
            text = carousel.name
            textSize = 16f
            setTextColor(resources.getColor(R.color.white))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(dp(16), dp(20), dp(16), dp(8))
        }
        carouselContainer.addView(titleView)
        
        val recyclerView = RecyclerView(requireContext()).apply {
            layoutManager = LinearLayoutManager(
                requireContext(),
                LinearLayoutManager.HORIZONTAL,
                false
            )
            adapter = MovieAdapter(
                requireContext(),
                carousel.movies
            ) { movie ->
                showMovieDetails(movie)
            }
            setPadding(dp(8), 0, dp(8), dp(16))
            clipToPadding = false
        }
        carouselContainer.addView(recyclerView)
    }
    
    private fun setupListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnDownloads).setOnClickListener {
            Toast.makeText(requireContext(), "Downloads em breve!", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun animateEntrance(view: View) {
        val bannerContainer = view.findViewById<View>(R.id.bannerContainer)
        bannerContainer.alpha = 0f
        bannerContainer.translationY = dp(50).toFloat()
        bannerContainer.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(400)
            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
            .start()
        
        carouselContainer.alpha = 0f
        carouselContainer.translationY = dp(30).toFloat()
        carouselContainer.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(400)
            .setStartDelay(100)
            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
            .start()
    }
    
    private fun toggleBannerMyList(view: View) {
        bannerInMyList = !bannerInMyList
        val btn = view.findViewById<Button>(R.id.btnMyListBanner)
        btn.text = if (bannerInMyList) "✓ Na Lista" else "+  Minha Lista"
        
        Toast.makeText(
            requireContext(),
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
        
        dialogView.findViewById<TextView>(R.id.dialogMovieDesc).text = 
            if (movie.description.isNotEmpty()) movie.description else "Sem descrição disponível."
        
        dialogView.findViewById<Button>(R.id.dialogBtnPlay).setOnClickListener {
            playMovie(movie)
        }
        
        AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setNegativeButton("Fechar", null)
            .show()
    }
    
    private fun playMovie(movie: Movie) {
        val url = movie.videoUrls.firstOrNull() 
            ?: movie.torrentUrl 
            ?: movie.magnetUri 
            ?: return
        
        openPlayer(url, movie.title)
    }
    
    private fun openPlayer(url: String, title: String) {
        val isTorrent = url.startsWith("magnet:") || url.endsWith(".torrent")
        
        if (isTorrent) {
            val intent = Intent(requireContext(), com.example.mynative.brplay.MainActivity::class.java).apply {
                putExtra("magnet", url)
            }
            startActivity(intent)
        } else {
            val intent = Intent(requireContext(), VideoPlayerActivity::class.java).apply {
                putExtra("url", url)
                putExtra("title", title)
            }
            startActivity(intent)
        }
    }
    
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}