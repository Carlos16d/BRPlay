package com.example.mynative.brplay.ui

import android.animation.ObjectAnimator
import android.animation.TimeInterpolator
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.mynative.brplay.R
import com.example.mynative.brplay.data.StorageManager
import com.example.mynative.brplay.models.*
import com.example.mynative.brplay.player.VideoPlayerActivity

class NewsFragment : Fragment() {
    
    private lateinit var storage: StorageManager
    private lateinit var newsContentContainer: LinearLayout
    private lateinit var filterEmBreve: LinearLayout
    private lateinit var filterTodoMundo: LinearLayout
    private lateinit var filterTopSeries: LinearLayout
    private lateinit var filterTopFilmes: LinearLayout
    private lateinit var filtersScrollView: HorizontalScrollView
    private lateinit var newsScrollView: ScrollView
    
    private var appData: AppData = AppData()
    private var sectionEmBreveContainer: LinearLayout? = null
    private var sectionTodoMundoContainer: LinearLayout? = null
    private var sectionTopSeriesContainer: LinearLayout? = null
    private var sectionTopFilmesContainer: LinearLayout? = null
    
    private var isManualScrolling = false
    private var scrollTimeout: Runnable? = null
    private var lastScrollY = -1
    private var lastActiveSection = ""
    private var horizontalAnimator: android.animation.ValueAnimator? = null
    private var isDestroyed = false
    
    // Interpolador personalizado para transição suave (como carro acelerando)
    private val smoothInterpolator = TimeInterpolator { input ->
        // Ease-in-out: começa devagar, acelera no meio, desacelera no final
        if (input < 0.5f) {
            return@TimeInterpolator 2f * input * input
        } else {
            val f = input - 1f
            return@TimeInterpolator 1f - 2f * f * f
        }
    }
    
    // Listener de scroll como propriedade para poder remover
    private val scrollChangedListener = android.view.ViewTreeObserver.OnScrollChangedListener {
        if (isDestroyed || isManualScrolling) return@OnScrollChangedListener
        
        val scrollY = newsScrollView.scrollY
        
        if (scrollY == lastScrollY) return@OnScrollChangedListener
        lastScrollY = scrollY
        
        val container = newsContentContainer
        var currentSection = "em_breve"
        
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            val childTop = child.top
            val childBottom = child.bottom
            
            if (scrollY >= childTop - dp(100) && scrollY < childBottom - dp(100)) {
                currentSection = when (i) {
                    0 -> "em_breve"
                    1 -> "todo_mundo"
                    2 -> "top_series"
                    3 -> "top_filmes"
                    else -> "em_breve"
                }
                break
            }
        }
        
        if (currentSection != lastActiveSection) {
            lastActiveSection = currentSection
            setActiveFilter(currentSection, true)
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_news, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        isDestroyed = false
        
        storage = StorageManager(requireContext())
        appData = storage.loadAppData()
        
        newsContentContainer = view.findViewById(R.id.newsContentContainer)
        filterEmBreve = view.findViewById(R.id.filterEmBreve)
        filterTodoMundo = view.findViewById(R.id.filterTodoMundo)
        filterTopSeries = view.findViewById(R.id.filterTopSeries)
        filterTopFilmes = view.findViewById(R.id.filterTopFilmes)
        filtersScrollView = view.findViewById(R.id.filtersScrollView)
        newsScrollView = view.findViewById(R.id.newsScrollView)
        
        view.findViewById<ImageView>(R.id.btnDownloadNews).setOnClickListener {
            if (!isDestroyed) {
                Toast.makeText(requireContext(), "Downloads em breve!", Toast.LENGTH_SHORT).show()
            }
        }
        
        view.findViewById<ImageView>(R.id.btnSearchNews).setOnClickListener {
            if (!isDestroyed) {
                Toast.makeText(requireContext(), "Busca em breve!", Toast.LENGTH_SHORT).show()
            }
        }
        
        setupFilters()
        loadAllSections()
        setupScrollListener()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        isDestroyed = true
        
        // Remover o listener de scroll
        if (::newsScrollView.isInitialized) {
            newsScrollView.viewTreeObserver.removeOnScrollChangedListener(scrollChangedListener)
        }
        
        // Cancelar animações
        horizontalAnimator?.cancel()
        horizontalAnimator = null
        
        // Remover callbacks
        scrollTimeout?.let { 
            if (::newsScrollView.isInitialized) {
                newsScrollView.removeCallbacks(it)
            }
        }
        scrollTimeout = null
        
        // Resetar estado
        lastScrollY = -1
        lastActiveSection = ""
        isManualScrolling = false
    }
    
    private fun setupFilters() {
        filterEmBreve.setOnClickListener { 
            if (isDestroyed) return@setOnClickListener
            isManualScrolling = true
            setActiveFilter("em_breve", true)
            animateScrollToSection(sectionEmBreveContainer)
            resetManualScroll()
        }
        filterTodoMundo.setOnClickListener { 
            if (isDestroyed) return@setOnClickListener
            isManualScrolling = true
            setActiveFilter("todo_mundo", true)
            animateScrollToSection(sectionTodoMundoContainer)
            resetManualScroll()
        }
        filterTopSeries.setOnClickListener { 
            if (isDestroyed) return@setOnClickListener
            isManualScrolling = true
            setActiveFilter("top_series", true)
            animateScrollToSection(sectionTopSeriesContainer)
            resetManualScroll()
        }
        filterTopFilmes.setOnClickListener { 
            if (isDestroyed) return@setOnClickListener
            isManualScrolling = true
            setActiveFilter("top_filmes", true)
            animateScrollToSection(sectionTopFilmesContainer)
            resetManualScroll()
        }
    }
    
    private fun resetManualScroll() {
        scrollTimeout?.let { newsScrollView.removeCallbacks(it) }
        scrollTimeout = Runnable {
            if (!isDestroyed) {
                isManualScrolling = false
                lastScrollY = -1
                lastActiveSection = ""
            }
        }
        newsScrollView.postDelayed(scrollTimeout, 1000)
    }
    
    private fun getSectionTop(sectionView: LinearLayout?): Int {
        if (sectionView == null || isDestroyed) return 0
        val container = newsContentContainer
        var targetY = 0
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            if (child == sectionView) break
            targetY += child.height
        }
        return targetY
    }
    
    private fun animateScrollToSection(sectionView: LinearLayout?) {
        if (sectionView == null || isDestroyed) return
        
        val targetY = getSectionTop(sectionView)
        val startY = newsScrollView.scrollY
        
        val animator = android.animation.ValueAnimator.ofInt(startY, targetY)
        animator.duration = 800
        animator.interpolator = smoothInterpolator
        animator.addUpdateListener { animation ->
            if (!isDestroyed) {
                val value = animation.animatedValue as Int
                newsScrollView.scrollTo(0, value)
            }
        }
        animator.start()
    }
    
    private fun setActiveFilter(filter: String, animateHorizontal: Boolean = false) {
        if (isDestroyed) return
        
        resetFilterStyle(filterEmBreve)
        resetFilterStyle(filterTodoMundo)
        resetFilterStyle(filterTopSeries)
        resetFilterStyle(filterTopFilmes)
        
        when (filter) {
            "em_breve" -> setActiveFilterStyle(filterEmBreve)
            "todo_mundo" -> setActiveFilterStyle(filterTodoMundo)
            "top_series" -> setActiveFilterStyle(filterTopSeries)
            "top_filmes" -> setActiveFilterStyle(filterTopFilmes)
        }
        
        val activeFilter = when (filter) {
            "em_breve" -> filterEmBreve
            "todo_mundo" -> filterTodoMundo
            "top_series" -> filterTopSeries
            "top_filmes" -> filterTopFilmes
            else -> filterEmBreve
        }
        
        if (animateHorizontal) {
            activeFilter.post {
                if (isDestroyed) return@post
                
                val scrollViewWidth = filtersScrollView.width
                val buttonLeft = activeFilter.left
                val buttonWidth = activeFilter.width
                val targetScrollX = (buttonLeft - (scrollViewWidth / 2) + (buttonWidth / 2)).coerceAtLeast(0)
                
                horizontalAnimator?.cancel()
                
                val startX = filtersScrollView.scrollX
                
                horizontalAnimator = android.animation.ValueAnimator.ofInt(startX, targetScrollX)
                horizontalAnimator?.duration = 600
                horizontalAnimator?.interpolator = smoothInterpolator
                horizontalAnimator?.addUpdateListener { animation ->
                    if (!isDestroyed) {
                        val value = animation.animatedValue as Int
                        filtersScrollView.scrollTo(value, 0)
                    }
                }
                horizontalAnimator?.start()
            }
        }
    }
    
    private fun resetFilterStyle(filterLayout: LinearLayout) {
        filterLayout.setBackgroundResource(R.drawable.bg_filter_inactive)
        for (i in 0 until filterLayout.childCount) {
            val child = filterLayout.getChildAt(i)
            if (child is TextView) {
                child.setTextColor(Color.parseColor("#B3B3B3"))
            }
        }
    }
    
    private fun setActiveFilterStyle(filterLayout: LinearLayout) {
        filterLayout.setBackgroundResource(R.drawable.bg_filter_active)
        for (i in 0 until filterLayout.childCount) {
            val child = filterLayout.getChildAt(i)
            if (child is TextView) {
                child.setTextColor(Color.parseColor("#000000"))
            }
        }
    }
    
    private fun setupScrollListener() {
        newsScrollView.viewTreeObserver.removeOnScrollChangedListener(scrollChangedListener)
        newsScrollView.viewTreeObserver.addOnScrollChangedListener(scrollChangedListener)
    }
    
    private fun loadAllSections() {
        newsContentContainer.removeAllViews()
        
        // ==================== EM BREVE ====================
        sectionEmBreveContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }
        sectionEmBreveContainer?.addView(createSectionTitle("Em breve"))
        getMoviesForCategory("Em breve").forEach { movie ->
            sectionEmBreveContainer?.addView(createEmBreveCard(movie))
        }
        newsContentContainer.addView(sectionEmBreveContainer)
        
        // ==================== TODO MUNDO ASSISTINDO ====================
        sectionTodoMundoContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }
        sectionTodoMundoContainer?.addView(createSectionTitle("Todo mundo assistindo"))
        getMoviesForCategory("Todo mundo assistindo").forEach { movie ->
            sectionTodoMundoContainer?.addView(createStandardCard(movie))
        }
        newsContentContainer.addView(sectionTodoMundoContainer)
        
        // ==================== TOP 10 SÉRIES ====================
        sectionTopSeriesContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }
        sectionTopSeriesContainer?.addView(createSectionTitle("Top 10 em Séries"))
        getMoviesForCategory("Top 10 Séries").forEachIndexed { idx, movie ->
            sectionTopSeriesContainer?.addView(createTop10Card(movie, idx + 1))
        }
        newsContentContainer.addView(sectionTopSeriesContainer)
        
        // ==================== TOP 10 FILMES ====================
        sectionTopFilmesContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }
        sectionTopFilmesContainer?.addView(createSectionTitle("Top 10 em Filmes"))
        getMoviesForCategory("Top 10 Filmes").forEachIndexed { idx, movie ->
            sectionTopFilmesContainer?.addView(createTop10Card(movie, idx + 1))
        }
        newsContentContainer.addView(sectionTopFilmesContainer)
    }
    
    private fun createSectionTitle(title: String): TextView {
        return TextView(requireContext()).apply {
            text = title
            textSize = 24f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dp(20))
        }
    }
    
    private fun getMoviesForCategory(category: String): List<Movie> {
        val newsPage = appData.pages.find { it.name.equals("Novidades", ignoreCase = true) }
        if (newsPage != null) {
            val carousel = newsPage.carousels.find { it.name.equals(category, ignoreCase = true) }
            if (carousel != null) {
                return carousel.movies
            }
        }
        return emptyList()
    }
    
    private fun createEmBreveCard(movie: Movie): View {
        val cardContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(24) }
        }
        
        val mediaFrame = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(280)
            )
            setBackgroundColor(Color.parseColor("#1A1A1A"))
        }
        
        val imageView = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
            if (movie.imageUrl.isNotEmpty()) {
                Glide.with(this@NewsFragment).load(movie.imageUrl).into(this)
            }
        }
        mediaFrame.addView(imageView)
        
        val playOverlay = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(dp(72), dp(72)).apply {
                gravity = Gravity.CENTER
            }
            setImageResource(R.drawable.ic_play)
            setColorFilter(Color.WHITE)
            background = createCircleBackground(Color.parseColor("#80000000"))
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        mediaFrame.addView(playOverlay)
        
        val ageRating = TextView(requireContext()).apply {
            text = movie.rating
            textSize = 15f
            setTextColor(Color.BLACK)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = dp(12)
                rightMargin = dp(12)
            }
            background = createRoundedBackground(Color.parseColor("#F5A623"), 4)
        }
        mediaFrame.addView(ageRating)
        
        cardContainer.addView(mediaFrame)
        
        val contentContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        
        val titleText = TextView(requireContext()).apply {
            text = movie.title.uppercase()
            textSize = 32f
            setTextColor(Color.parseColor("#E50914"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dp(12))
        }
        contentContainer.addView(titleText)
        
        val metaText = TextView(requireContext()).apply {
            text = "${movie.year} • ${movie.rating}"
            textSize = 18f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dp(12))
        }
        contentContainer.addView(metaText)
        
        val descText = TextView(requireContext()).apply {
            text = movie.description.ifEmpty { "Sem descrição disponível." }
            textSize = 16f
            setTextColor(Color.parseColor("#BFBFBF"))
            setPadding(0, 0, 0, dp(20))
        }
        contentContainer.addView(descText)
        
        contentContainer.addView(createNotifyButton())
        
        cardContainer.addView(contentContainer)
        return cardContainer
    }
    
    private fun createNotifyButton(): View {
        val buttonContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(16), 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(44)
            )
            background = createRoundedBackground(Color.WHITE, 6)
        }
        
        val iconWrapper = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply {
                marginEnd = dp(8)
            }
        }
        
        val bellIcon = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(dp(24), dp(24))
            setImageResource(R.drawable.ic_bell)
        }
        iconWrapper.addView(bellIcon)
        
        val checkIcon = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(dp(24), dp(24))
            setImageResource(R.drawable.ic_check)
            alpha = 0f
            scaleX = 0f
            scaleY = 0f
        }
        iconWrapper.addView(checkIcon)
        
        buttonContainer.addView(iconWrapper)
        
        val buttonText = TextView(requireContext()).apply {
            text = "Receber aviso"
            textSize = 15f
            setTextColor(Color.BLACK)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        buttonContainer.addView(buttonText)
        
        var isSaved = false
        
        buttonContainer.setOnClickListener {
            if (isDestroyed) return@setOnClickListener
            
            if (!isSaved) {
                val rotateAnimator = ObjectAnimator.ofFloat(
                    bellIcon, View.ROTATION,
                    0f, 12f, 0f, -12f, 0f, 12f, 0f
                )
                rotateAnimator.duration = 700
                rotateAnimator.start()
                
                buttonContainer.postDelayed({
                    if (!isDestroyed) {
                        bellIcon.animate().alpha(0f).scaleX(0f).scaleY(0f).rotation(180f).setDuration(300).start()
                        checkIcon.animate().alpha(1f).scaleX(1f).scaleY(1f).rotation(0f)
                            .setDuration(400).setInterpolator(OvershootInterpolator()).start()
                        buttonText.text = "Lembrete salvo"
                        isSaved = true
                        Toast.makeText(requireContext(), "🔔 Lembrete salvo! Você será avisado quando chegar.", Toast.LENGTH_LONG).show()
                    }
                }, 700)
            } else {
                bellIcon.animate().alpha(1f).scaleX(1f).scaleY(1f).rotation(0f).setDuration(300).start()
                checkIcon.animate().alpha(0f).scaleX(0f).scaleY(0f).rotation(-180f).setDuration(300).start()
                buttonText.text = "Receber aviso"
                isSaved = false
            }
        }
        
        return buttonContainer
    }
    
    private fun createStandardCard(movie: Movie): View {
        val cardContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(24) }
        }
        
        val mediaFrame = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(280)
            )
            setBackgroundColor(Color.parseColor("#1A1A1A"))
        }
        
        val imageView = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
            if (movie.imageUrl.isNotEmpty()) {
                Glide.with(this@NewsFragment).load(movie.imageUrl).into(this)
            }
        }
        mediaFrame.addView(imageView)
        
        val playOverlay = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(dp(72), dp(72)).apply {
                gravity = Gravity.CENTER
            }
            setImageResource(R.drawable.ic_play)
            setColorFilter(Color.WHITE)
            background = createCircleBackground(Color.parseColor("#80000000"))
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        mediaFrame.addView(playOverlay)
        
        cardContainer.addView(mediaFrame)
        
        val contentContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        
        val titleText = TextView(requireContext()).apply {
            text = movie.title.uppercase()
            textSize = 32f
            setTextColor(Color.parseColor("#E50914"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dp(12))
        }
        contentContainer.addView(titleText)
        
        val descText = TextView(requireContext()).apply {
            text = movie.description.ifEmpty { "Sem descrição disponível." }
            textSize = 16f
            setTextColor(Color.parseColor("#BFBFBF"))
            setPadding(0, 0, 0, dp(20))
        }
        contentContainer.addView(descText)
        
        val actionsContainer = createActionsContainer(movie)
        contentContainer.addView(actionsContainer)
        
        cardContainer.addView(contentContainer)
        return cardContainer
    }
    
    private fun createTop10Card(movie: Movie, position: Int): View {
        val cardContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(24) }
        }
        
        val mediaFrame = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(280)
            )
            setBackgroundColor(Color.parseColor("#1A1A1A"))
        }
        
        val numberText = TextView(requireContext()).apply {
            text = String.format("%02d", position)
            textSize = 80f
            setTextColor(Color.parseColor("#26FFFFFF"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
            }
        }
        mediaFrame.addView(numberText)
        
        val imageView = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
            if (movie.imageUrl.isNotEmpty()) {
                Glide.with(this@NewsFragment).load(movie.imageUrl).into(this)
            }
        }
        mediaFrame.addView(imageView)
        
        val playOverlay = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(dp(72), dp(72)).apply {
                gravity = Gravity.CENTER
            }
            setImageResource(R.drawable.ic_play)
            setColorFilter(Color.WHITE)
            background = createCircleBackground(Color.parseColor("#80000000"))
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        mediaFrame.addView(playOverlay)
        
        val ageRating = TextView(requireContext()).apply {
            text = movie.rating
            textSize = 15f
            setTextColor(Color.BLACK)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = dp(12)
                rightMargin = dp(12)
            }
            background = createRoundedBackground(Color.parseColor("#F5A623"), 4)
        }
        mediaFrame.addView(ageRating)
        
        cardContainer.addView(mediaFrame)
        
        val contentContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        
        val titleText = TextView(requireContext()).apply {
            text = movie.title.uppercase()
            textSize = 32f
            setTextColor(Color.parseColor("#E50914"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dp(12))
        }
        contentContainer.addView(titleText)
        
        val descText = TextView(requireContext()).apply {
            text = movie.description.ifEmpty { "Sem descrição disponível." }
            textSize = 16f
            setTextColor(Color.parseColor("#BFBFBF"))
            setPadding(0, 0, 0, dp(20))
        }
        contentContainer.addView(descText)
        
        val actionsContainer = createActionsContainer(movie)
        contentContainer.addView(actionsContainer)
        
        cardContainer.addView(contentContainer)
        return cardContainer
    }
    
    private fun createActionsContainer(movie: Movie): LinearLayout {
        val actionsContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        
        val assistirButton = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(16), 0, dp(16), 0)
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
            background = createRoundedBackground(Color.WHITE, 6)
        }
        
        val playIcon = ImageView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply {
                marginEnd = dp(8)
            }
            setImageResource(R.drawable.ic_play)
            setColorFilter(Color.BLACK)
        }
        assistirButton.addView(playIcon)
        
        val assistirText = TextView(requireContext()).apply {
            text = "Assistir"
            textSize = 16f
            setTextColor(Color.BLACK)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        assistirButton.addView(assistirText)
        
        assistirButton.setOnClickListener { 
            if (!isDestroyed) playMovie(movie)
        }
        
        val minhaListaButton = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(16), 0, dp(16), 0)
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1.2f).apply {
                marginStart = dp(12)
            }
            background = createRoundedBackground(Color.parseColor("#2D2D2D"), 6)
        }
        
        val plusIconWrapper = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)).apply {
                marginEnd = dp(8)
            }
        }
        
        val plusIcon = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(dp(26), dp(26))
            setImageResource(R.drawable.ic_plus)
        }
        plusIconWrapper.addView(plusIcon)
        
        val checkListIcon = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(dp(26), dp(26))
            setImageResource(R.drawable.ic_check_list)
            alpha = 0f
            scaleX = 0f
            scaleY = 0f
        }
        plusIconWrapper.addView(checkListIcon)
        
        minhaListaButton.addView(plusIconWrapper)
        
        val minhaListaText = TextView(requireContext()).apply {
            text = "Minha lista"
            textSize = 16f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        minhaListaButton.addView(minhaListaText)
        
        var isInList = false
        
        minhaListaButton.setOnClickListener {
            if (isDestroyed) return@setOnClickListener
            
            if (!isInList) {
                plusIcon.animate().alpha(0f).scaleX(0f).scaleY(0f).rotation(-90f).setDuration(350).start()
                checkListIcon.animate().alpha(1f).scaleX(1f).scaleY(1f).rotation(0f)
                    .setDuration(350).setInterpolator(OvershootInterpolator()).start()
                minhaListaButton.background = createRoundedBackground(Color.parseColor("#1E3A2F"), 6)
                minhaListaText.text = "Na lista"
                isInList = true
                Toast.makeText(requireContext(), "✓ Adicionado à sua lista!", Toast.LENGTH_SHORT).show()
            } else {
                plusIcon.animate().alpha(1f).scaleX(1f).scaleY(1f).rotation(0f).setDuration(350).start()
                checkListIcon.animate().alpha(0f).scaleX(0f).scaleY(0f).rotation(90f).setDuration(350).start()
                minhaListaButton.background = createRoundedBackground(Color.parseColor("#2D2D2D"), 6)
                minhaListaText.text = "Minha lista"
                isInList = false
            }
        }
        
        actionsContainer.addView(assistirButton)
        actionsContainer.addView(minhaListaButton)
        
        return actionsContainer
    }
    
    private fun playMovie(movie: Movie) {
        if (isDestroyed) return
        
        val url = movie.videoUrls.firstOrNull() 
            ?: movie.torrentUrl 
            ?: movie.magnetUri 
            ?: return
        
        val isTorrent = url.startsWith("magnet:") || url.endsWith(".torrent")
        
        if (isTorrent) {
            val intent = android.content.Intent(requireContext(), com.example.mynative.brplay.MainActivity::class.java).apply {
                putExtra("magnet", url)
            }
            startActivity(intent)
        } else {
            val intent = android.content.Intent(requireContext(), VideoPlayerActivity::class.java).apply {
                putExtra("url", url)
                putExtra("title", movie.title)
            }
            startActivity(intent)
        }
    }
    
    private fun createCircleBackground(color: Int): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(color)
        }
    }
    
    private fun createRoundedBackground(color: Int, radiusDp: Int): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(color)
        }
    }
    
    private fun dp(value: Int): Int {
        return if (isDestroyed) 0 else (value * resources.displayMetrics.density).toInt()
    }
}