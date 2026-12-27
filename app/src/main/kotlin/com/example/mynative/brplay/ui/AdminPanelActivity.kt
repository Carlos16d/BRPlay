package com.example.mynative.brplay.ui

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.bumptech.glide.Glide
import com.example.mynative.brplay.R
import com.example.mynative.brplay.data.StorageManager
import com.example.mynative.brplay.data.TmdbResult
import com.example.mynative.brplay.data.TmdbService
import com.example.mynative.brplay.models.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AdminPanelActivity : BaseActivity() {

    private lateinit var storage: StorageManager
    private lateinit var appData: AppData
    private val scope = CoroutineScope(Dispatchers.Main)
    private var searchResults: List<TmdbResult> = emptyList()
    private var selectedDestinationPageIndex: Int = -1
    private var selectedDestinationCarouselIndex: Int = 0
    private var selectedNewsCategory: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_panel)
        makeFullScreen()
        
        storage = StorageManager(this)
        appData = storage.loadAppData()
        
        setupListeners()
    }

    private fun setupListeners() {
        findViewById<TextView>(R.id.btnBackAdmin).setOnClickListener {
            finish()
        }
        
        findViewById<LinearLayout>(R.id.btnBanner).setOnClickListener {
            showBannerEditDialog()
        }
        
        findViewById<LinearLayout>(R.id.btnCarousels).setOnClickListener {
            showPageManagerDialog()
        }
        
        findViewById<LinearLayout>(R.id.btnAddMovie).setOnClickListener {
            showAddMovieSearchDialog()
        }
        
        findViewById<LinearLayout>(R.id.btnEditContent).setOnClickListener {
            showEditContentDialog()
        }
        
        findViewById<LinearLayout>(R.id.btnAvatars).setOnClickListener {
            showAvatarsDialog()
        }
    }
    
    // ==================== DESTINO ====================
    
    private fun showDestinationSelector(container: LinearLayout) {
        container.addView(createLabel("📂 Destino do Conteúdo"))
        
        val options = mutableListOf<String>()
        options.add("🏠 Home → Em Alta")
        options.add("🆕 Novidades → Em breve")
        options.add("🆕 Novidades → Todo mundo assistindo")
        options.add("🆕 Novidades → Top 10 Séries")
        options.add("🆕 Novidades → Top 10 Filmes")
        
        appData.carousels.forEachIndexed { idx, carousel ->
            options.add("🏠 Home → ${carousel.name}")
        }
        
        appData.pages.forEachIndexed { pageIdx, page ->
            options.add("📄 ${page.name}")
            page.carousels.forEachIndexed { carouselIdx, carousel ->
                options.add("📄 ${page.name} → ${carousel.name}")
            }
        }
        
        val destinationSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@AdminPanelActivity,
                android.R.layout.simple_spinner_dropdown_item, options)
            setBackgroundColor(Color.parseColor("#1C1C1E"))
            setPadding(12, 8, 12, 8)
            
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    selectedNewsCategory = ""
                    
                    when {
                        position == 0 -> {
                            selectedDestinationPageIndex = -1
                            selectedDestinationCarouselIndex = 0
                        }
                        position in 1..4 -> {
                            selectedNewsCategory = when (position) {
                                1 -> "Em breve"
                                2 -> "Todo mundo assistindo"
                                3 -> "Top 10 Séries"
                                else -> "Top 10 Filmes"
                            }
                        }
                        position <= appData.carousels.size + 4 -> {
                            selectedDestinationPageIndex = -1
                            selectedDestinationCarouselIndex = position - 5
                        }
                        else -> {
                            var offset = 5 + appData.carousels.size
                            var found = false
                            
                            for (pageIdx in appData.pages.indices) {
                                val page = appData.pages[pageIdx]
                                
                                if (position == offset) {
                                    selectedDestinationPageIndex = pageIdx
                                    selectedDestinationCarouselIndex = 0
                                    found = true
                                    break
                                }
                                offset++
                                
                                for (carouselIdx in page.carousels.indices) {
                                    if (position == offset) {
                                        selectedDestinationPageIndex = pageIdx
                                        selectedDestinationCarouselIndex = carouselIdx
                                        found = true
                                        break
                                    }
                                    offset++
                                }
                                
                                if (found) break
                            }
                        }
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
        container.addView(destinationSpinner)
    }
    
    private fun addMovieToDestination(movie: Movie) {
        if (selectedNewsCategory.isNotEmpty()) {
            // Adicionar à página Novidades na categoria específica
            var newsPage = appData.pages.find { it.name.equals("Novidades", ignoreCase = true) }
            if (newsPage == null) {
                newsPage = Page(id = System.currentTimeMillis(), name = "Novidades", type = "news")
                appData.pages.add(newsPage)
            }
            
            val carousel = newsPage.carousels.find { it.name.equals(selectedNewsCategory, ignoreCase = true) }
            if (carousel != null) {
                carousel.movies.add(movie)
            } else {
                val newCarousel = Carousel(selectedNewsCategory)
                newCarousel.movies.add(movie)
                newsPage.carousels.add(newCarousel)
            }
        } else if (selectedDestinationPageIndex == -1) {
            if (selectedDestinationCarouselIndex < appData.carousels.size) {
                appData.carousels[selectedDestinationCarouselIndex].movies.add(movie)
            }
        } else {
            val page = appData.pages.getOrNull(selectedDestinationPageIndex)
            if (page != null) {
                if (page.carousels.isEmpty()) {
                    val newCarousel = Carousel(page.name)
                    newCarousel.movies.add(movie)
                    page.carousels.add(newCarousel)
                } else if (selectedDestinationCarouselIndex < page.carousels.size) {
                    page.carousels[selectedDestinationCarouselIndex].movies.add(movie)
                }
            }
        }
        storage.saveAppData(appData)
    }
    
    // ==================== GERENCIADOR DE PÁGINAS ====================
    
    private fun showPageManagerDialog() {
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 80)
        }
        
        container.addView(createLabel("📄 PÁGINAS"))
        
        val fixedPages = listOf(
            "🏠 Home" to "home",
            "📺 Séries" to "series",
            "🎥 Filmes" to "movies",
            "🆕 Novidades" to "news",
            "📂 Categorias" to "categories"
        )
        
        fixedPages.forEach { (name, type) ->
            val row = createRow(name, "Página fixa")
            row.setOnClickListener {
                showPageDetailDialog(type, -1)
            }
            container.addView(row)
        }
        
        appData.pages.forEachIndexed { idx, page ->
            val row = createRow("📄 ${page.name}", "Página personalizada")
            row.setOnClickListener {
                showPageDetailDialog("custom", idx)
            }
            row.setOnLongClickListener {
                showPageOptions(idx)
                true
            }
            container.addView(row)
        }
        
        container.addView(createLabel("➕ CRIAR NOVA PÁGINA"))
        val pageNameInput = EditText(this).apply {
            hint = "Nome da nova página"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#808080"))
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(pageNameInput)
        
        val btnCreate = Button(this).apply {
            text = "➕ Criar Página"
            setBackgroundColor(Color.parseColor("#2ECC71"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val name = pageNameInput.text.toString().trim()
                if (name.isNotEmpty()) {
                    appData.pages.add(Page(
                        id = System.currentTimeMillis(),
                        name = name,
                        type = "custom"
                    ))
                    storage.saveAppData(appData)
                    Toast.makeText(this@AdminPanelActivity, "✅ Página criada!", Toast.LENGTH_SHORT).show()
                    showPageManagerDialog()
                }
            }
        }
        container.addView(btnCreate)
        
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle("📑 Gerenciar Páginas")
            .setView(dialogView)
            .setNegativeButton("✕ Fechar", null)
            .show()
    }
    
    private fun showPageOptions(pageIndex: Int) {
        val page = appData.pages[pageIndex]
        val options = arrayOf("✏️ Editar Nome", "🗑️ Excluir Página")
        
        AlertDialog.Builder(this)
            .setTitle(page.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val input = EditText(this).apply {
                            setText(page.name)
                            setTextColor(Color.WHITE)
                            setPadding(16, 12, 16, 12)
                            background = createInputBackground()
                        }
                        AlertDialog.Builder(this)
                            .setTitle("Editar Nome")
                            .setView(input)
                            .setPositiveButton("Salvar") { _, _ ->
                                page.name = input.text.toString()
                                storage.saveAppData(appData)
                                showPageManagerDialog()
                            }
                            .setNegativeButton("Cancelar", null)
                            .show()
                    }
                    1 -> {
                        AlertDialog.Builder(this)
                            .setTitle("Excluir")
                            .setMessage("Excluir \"${page.name}\"?")
                            .setPositiveButton("Excluir") { _, _ ->
                                appData.pages.removeAt(pageIndex)
                                storage.saveAppData(appData)
                                showPageManagerDialog()
                            }
                            .setNegativeButton("Cancelar", null)
                            .show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showPageDetailDialog(pageType: String, pageIndex: Int) {
        val pageName: String
        val carousels: MutableList<Carousel>
        
        when (pageType) {
            "home" -> {
                pageName = "Home"
                carousels = appData.carousels
            }
            "custom" -> {
                pageName = appData.pages[pageIndex].name
                carousels = appData.pages[pageIndex].carousels
            }
            else -> {
                val typeName = when (pageType) {
                    "series" -> "Séries"
                    "movies" -> "Filmes"
                    "news" -> "Novidades"
                    else -> "Categorias"
                }
                val existingPage = appData.pages.find { it.name.equals(typeName, ignoreCase = true) }
                if (existingPage != null) {
                    pageName = existingPage.name
                    carousels = existingPage.carousels
                } else {
                    val newPage = Page(
                        id = System.currentTimeMillis(),
                        name = typeName,
                        type = pageType
                    )
                    appData.pages.add(newPage)
                    storage.saveAppData(appData)
                    pageName = newPage.name
                    carousels = newPage.carousels
                }
            }
        }
        
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 80)
        }
        
        container.addView(createLabel("🎠 CARROSSÉIS DE $pageName"))
        
        carousels.forEach { carousel ->
            val row = createRow("🎠 ${carousel.name}", "${carousel.movies.size} itens")
            row.setOnClickListener {
                showCarouselContentDialog(carousel)
            }
            row.setOnLongClickListener {
                showCarouselOptions(carousel)
                true
            }
            container.addView(row)
        }
        
        val carouselInput = EditText(this).apply {
            hint = "Nome do novo carrossel"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#808080"))
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(carouselInput)
        
        val btnAddCarousel = Button(this).apply {
            text = "➕ Adicionar Carrossel"
            setBackgroundColor(Color.parseColor("#2ECC71"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val name = carouselInput.text.toString().trim()
                if (name.isNotEmpty()) {
                    carousels.add(Carousel(name))
                    storage.saveAppData(appData)
                    showPageDetailDialog(pageType, pageIndex)
                }
            }
        }
        container.addView(btnAddCarousel)
        
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle("📄 $pageName")
            .setView(dialogView)
            .setNegativeButton("✕ Fechar", null)
            .show()
    }
    
    private fun createRow(name: String, desc: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 12, 12, 12)
            setBackgroundColor(Color.parseColor("#1A1A2E"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 4, 0, 4) }
        }
        
        val nameText = TextView(this).apply {
            text = name
            textSize = 13f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(8, 8, 8, 8)
        }
        
        val descText = TextView(this).apply {
            text = desc
            textSize = 11f
            setTextColor(Color.parseColor("#808080"))
            setPadding(8, 8, 8, 8)
        }
        
        row.addView(nameText)
        row.addView(descText)
        
        return row
    }
    
    private fun showCarouselOptions(carousel: Carousel) {
        val options = arrayOf("✏️ Editar Nome", "🗑️ Excluir")
        
        AlertDialog.Builder(this)
            .setTitle(carousel.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val input = EditText(this).apply {
                            setText(carousel.name)
                            setTextColor(Color.WHITE)
                            setPadding(16, 12, 16, 12)
                            background = createInputBackground()
                        }
                        AlertDialog.Builder(this)
                            .setTitle("Editar Nome")
                            .setView(input)
                            .setPositiveButton("Salvar") { _, _ ->
                                carousel.name = input.text.toString()
                                storage.saveAppData(appData)
                            }
                            .setNegativeButton("Cancelar", null)
                            .show()
                    }
                    1 -> {
                        AlertDialog.Builder(this)
                            .setTitle("Excluir")
                            .setMessage("Excluir \"${carousel.name}\"?")
                            .setPositiveButton("Excluir") { _, _ ->
                                appData.carousels.remove(carousel)
                                appData.pages.forEach { page ->
                                    page.carousels.remove(carousel)
                                }
                                storage.saveAppData(appData)
                            }
                            .setNegativeButton("Cancelar", null)
                            .show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showCarouselContentDialog(carousel: Carousel) {
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 80)
        }
        
        container.addView(createLabel("📁 ${carousel.name} - ${carousel.movies.size} conteúdos"))
        
        carousel.movies.forEach { movie ->
            val row = createRow(movie.title, movie.year)
            row.setOnClickListener {
                showMovieFormDialog(null, null, movie.imageUrl, movie)
            }
            container.addView(row)
        }
        
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle(carousel.name)
            .setView(dialogView)
            .setNegativeButton("✕ Fechar", null)
            .show()
    }
    
    // ==================== BANNER ====================
    
    private fun showBannerEditDialog() {
        showBannerFormDialog(appData.banner)
    }
    
    private fun showBannerFormDialog(banner: Banner) {
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 8)
        }
        
        container.addView(createLabel("Título"))
        val titleInput = EditText(this).apply {
            setText(banner.title)
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(titleInput)
        
        container.addView(createLabel("Subtítulo"))
        val subtitleInput = EditText(this).apply {
            setText(banner.subtitle)
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(subtitleInput)
        
        container.addView(createLabel("Gêneros"))
        val genreInput = EditText(this).apply {
            setText(banner.genre)
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(genreInput)
        
        container.addView(createLabel("URL da Capa"))
        val imageUrlInput = EditText(this).apply {
            setText(banner.imageUrl)
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(imageUrlInput)
        
        container.addView(createLabel("🔍 Buscar capa"))
        val searchInput = EditText(this).apply {
            hint = "Digite o nome..."
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(searchInput)
        
        val searchResultsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        container.addView(searchResultsContainer)
        
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                if (query.length >= 2) {
                    scope.launch {
                        searchResults = TmdbService.searchMulti(query)
                        displayBannerPosterGrid(searchResultsContainer, imageUrlInput, titleInput, subtitleInput, genreInput)
                    }
                } else {
                    searchResultsContainer.removeAllViews()
                }
            }
        })
        
        container.addView(createLabel("URL do Logotipo"))
        val logoUrlInput = EditText(this).apply {
            setText(banner.logoUrl)
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(logoUrlInput)
        
        container.addView(createLabel("URL do Trailer"))
        val trailerInput = EditText(this).apply {
            setText(banner.trailerUrl)
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(trailerInput)
        
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle("🎬 Editar Banner")
            .setView(dialogView)
            .setPositiveButton("Salvar") { _, _ ->
                banner.title = titleInput.text.toString()
                banner.subtitle = subtitleInput.text.toString()
                banner.genre = genreInput.text.toString()
                banner.imageUrl = imageUrlInput.text.toString()
                banner.logoUrl = logoUrlInput.text.toString()
                banner.trailerUrl = trailerInput.text.toString()
                storage.saveAppData(appData)
                Toast.makeText(this, "✅ Salvo!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun displayBannerPosterGrid(
        container: LinearLayout, 
        imageUrlInput: EditText,
        titleInput: EditText,
        subtitleInput: EditText,
        genreInput: EditText
    ) {
        container.removeAllViews()
        
        val gridLayout = GridLayout(this).apply { columnCount = 3 }
        
        searchResults.take(6).forEach { result ->
            val imageView = ImageView(this).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = dp(100)
                    height = dp(150)
                    setMargins(4, 4, 4, 4)
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                if (result.posterUrl.isNotEmpty()) {
                    Glide.with(this@AdminPanelActivity).load(result.posterUrl).into(this)
                }
                
                setOnClickListener {
                    imageUrlInput.setText(result.posterUrl)
                    scope.launch {
                        val details = TmdbService.getDetails(result.mediaType, result.id)
                        withContext(Dispatchers.Main) {
                            if (details != null) {
                                titleInput.setText(details.title)
                                subtitleInput.setText("${details.year} • ⭐ ${details.rating}")
                                genreInput.setText(details.genres.joinToString(", "))
                            }
                        }
                    }
                }
            }
            gridLayout.addView(imageView)
        }
        
        container.addView(gridLayout)
    }
    
    // ==================== ADICIONAR ====================
    
    private fun showAddMovieSearchDialog() {
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 8)
        }
        
        container.addView(createLabel("🔍 Buscar no TMDB"))
        val searchInput = EditText(this).apply {
            hint = "Digite o nome..."
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(searchInput)
        
        val resultsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        container.addView(resultsContainer)
        
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                if (query.length >= 2) {
                    scope.launch {
                        searchResults = TmdbService.searchMulti(query)
                        displayAddMovieResults(resultsContainer)
                    }
                } else {
                    resultsContainer.removeAllViews()
                }
            }
        })
        
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle("➕ Adicionar")
            .setView(dialogView)
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun displayAddMovieResults(container: LinearLayout) {
        container.removeAllViews()
        
        searchResults.take(10).forEach { result ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(8, 8, 8, 8)
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#1A1A2E"))
            }
            
            val imageView = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(50), dp(70))
                scaleType = ImageView.ScaleType.CENTER_CROP
                if (result.posterUrl.isNotEmpty()) {
                    Glide.with(this@AdminPanelActivity).load(result.posterUrl).into(this)
                }
            }
            
            val titleText = TextView(this).apply {
                text = "${result.title}\n${if (result.mediaType == "movie") "🎬 Filme" else "📺 Série"}"
                textSize = 13f
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(12, 0, 0, 0)
            }
            
            row.addView(imageView)
            row.addView(titleText)
            row.setOnClickListener { showPosterSelectionDialog(result) }
            container.addView(row)
        }
    }
    
    private fun showPosterSelectionDialog(result: TmdbResult) {
        scope.launch {
            val posters = TmdbService.getAllPosters(result.mediaType, result.id)
            withContext(Dispatchers.Main) {
                if (posters.isEmpty()) {
                    showMovieFormDialog(result, null, "", null)
                } else {
                    showPosterGridDialog(result, posters)
                }
            }
        }
    }
    
    private fun showPosterGridDialog(result: TmdbResult, posters: List<String>) {
        val scrollView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
        }
        
        val gridLayout = GridLayout(this).apply { columnCount = 3 }
        
        posters.forEach { posterUrl ->
            val imageView = ImageView(this).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = dp(100)
                    height = dp(150)
                    setMargins(6, 6, 6, 6)
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                Glide.with(this@AdminPanelActivity).load(posterUrl).into(this)
                setOnClickListener { showMovieFormDialog(result, null, posterUrl, null) }
            }
            gridLayout.addView(imageView)
        }
        
        container.addView(gridLayout)
        scrollView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle("Escolha uma capa")
            .setView(scrollView)
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showMovieFormDialog(
        result: TmdbResult?,
        details: TmdbResult?,
        posterUrl: String,
        existingMovie: Movie?
    ) {
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 8)
        }
        
        val isEditing = existingMovie != null
        
        container.addView(createLabel("Título"))
        val titleInput = EditText(this).apply {
            setText(existingMovie?.title ?: details?.title ?: result?.title ?: "")
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(titleInput)
        
        container.addView(createLabel("Título Original"))
        val originalTitleInput = EditText(this).apply {
            setText(existingMovie?.alternativeNames?.firstOrNull() ?: details?.originalTitle ?: "")
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(originalTitleInput)
        
        container.addView(createLabel("Nomes Alternativos (vírgula)"))
        val altNamesInput = EditText(this).apply {
            setText(existingMovie?.alternativeNames?.joinToString(", ") ?: "")
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(altNamesInput)
        
        container.addView(createLabel("URL da Capa"))
        val imageUrlInput = EditText(this).apply {
            setText(existingMovie?.imageUrl ?: posterUrl)
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(imageUrlInput)
        
        container.addView(createLabel("Gêneros"))
        val genreInput = EditText(this).apply {
            setText(existingMovie?.genre ?: details?.genres?.joinToString(", ") ?: "")
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(genreInput)
        
        container.addView(createLabel("Ano"))
        val yearInput = EditText(this).apply {
            setText(existingMovie?.year ?: details?.year ?: result?.year ?: "")
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(yearInput)
        
        container.addView(createLabel("País"))
        val countryInput = EditText(this).apply {
            setText(existingMovie?.country ?: details?.country ?: "")
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(countryInput)
        
        container.addView(createLabel("Classificação"))
        val ratingInput = EditText(this).apply {
            setText(existingMovie?.rating ?: details?.ageRating ?: "A14")
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(ratingInput)
        
        container.addView(createLabel("Qualidade"))
        val qualitySpinner = Spinner(this).apply {
            val qualities = listOf("HD", "FullHD", "4K")
            adapter = ArrayAdapter(this@AdminPanelActivity,
                android.R.layout.simple_spinner_dropdown_item, qualities)
            setSelection(qualities.indexOf(existingMovie?.resolution ?: "HD").coerceAtLeast(0))
        }
        container.addView(qualitySpinner)
        
        container.addView(createLabel("Sinopse"))
        val descInput = EditText(this).apply {
            setText(existingMovie?.description ?: details?.overview ?: "")
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
            minLines = 3
            gravity = Gravity.TOP
        }
        container.addView(descInput)
        
        container.addView(createLabel("Dublado?"))
        val dubbedSwitch = Switch(this).apply {
            isChecked = existingMovie?.isDubbed ?: false
            setTextColor(Color.WHITE)
        }
        container.addView(dubbedSwitch)
        
        container.addView(createLabel("Legendado?"))
        val subtitledSwitch = Switch(this).apply {
            isChecked = existingMovie?.isSubtitled ?: true
            setTextColor(Color.WHITE)
        }
        container.addView(subtitledSwitch)
        
        showDestinationSelector(container)
        
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle(if (isEditing) "✏️ Editar" else "➕ Adicionar")
            .setView(dialogView)
            .setPositiveButton("Salvar") { _, _ ->
                val movie = existingMovie ?: Movie(title = "", imageUrl = "")
                movie.title = titleInput.text.toString().ifEmpty { "Sem título" }
                movie.imageUrl = imageUrlInput.text.toString()
                movie.genre = genreInput.text.toString()
                movie.rating = ratingInput.text.toString()
                movie.year = yearInput.text.toString()
                movie.description = descInput.text.toString()
                movie.country = countryInput.text.toString()
                movie.resolution = qualitySpinner.selectedItem.toString()
                movie.isDubbed = dubbedSwitch.isChecked
                movie.isSubtitled = subtitledSwitch.isChecked
                
                val altNames = altNamesInput.text.toString().split(",").map { it.trim() }.filter { it.isNotEmpty() }
                movie.alternativeNames.clear()
                
                val originalTitle = originalTitleInput.text.toString().trim()
                if (originalTitle.isNotEmpty() && originalTitle != movie.title) {
                    movie.alternativeNames.add(originalTitle)
                }
                movie.alternativeNames.addAll(altNames)
                
                if (!isEditing) {
                    addMovieToDestination(movie)
                }
                
                storage.saveAppData(appData)
                Toast.makeText(this, "✅ Salvo!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    // ==================== EDITAR ====================
    
    private fun showEditContentDialog() {
        val options = arrayOf("🎬 Editar Banner", "🎥 Editar Filmes", "📺 Editar Séries")
        
        AlertDialog.Builder(this)
            .setTitle("✏️ Editar Conteúdos")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showBannerEditDialog()
                    1 -> showEditMovieListDialog(isSeries = false)
                    2 -> showEditMovieListDialog(isSeries = true)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showEditMovieListDialog(isSeries: Boolean) {
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 80)
        }
        
        appData.carousels.forEach { carousel ->
            val carouselTitle = TextView(this).apply {
                text = "📁 ${carousel.name}"
                textSize = 15f
                setTextColor(Color.parseColor("#6db3f2"))
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 16, 0, 8)
            }
            container.addView(carouselTitle)
            
            carousel.movies.forEach { movie ->
                val row = createRow(movie.title, movie.year)
                row.setOnClickListener {
                    showMovieFormDialog(null, null, movie.imageUrl, movie)
                }
                container.addView(row)
            }
        }
        
        appData.pages.forEach { page ->
            val pageTitle = TextView(this).apply {
                text = "📄 ${page.name}"
                textSize = 15f
                setTextColor(Color.parseColor("#6db3f2"))
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 16, 0, 8)
            }
            container.addView(pageTitle)
            
            page.carousels.forEach { carousel ->
                val carouselTitle = TextView(this).apply {
                    text = "  🎠 ${carousel.name}"
                    textSize = 13f
                    setTextColor(Color.parseColor("#808080"))
                    setPadding(0, 8, 0, 4)
                }
                container.addView(carouselTitle)
                
                carousel.movies.forEach { movie ->
                    val row = createRow(movie.title, movie.year)
                    row.setOnClickListener {
                        showMovieFormDialog(null, null, movie.imageUrl, movie)
                    }
                    container.addView(row)
                }
            }
        }
        
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle(if (isSeries) "📺 Editar Séries" else "🎥 Editar Filmes")
            .setView(dialogView)
            .setNegativeButton("✕ Fechar", null)
            .show()
    }
    
    // ==================== AVATARES ====================
    
    private fun showAvatarsDialog() {
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 80)
        }
        
        val avatarList = storage.loadAvatars()
        
        avatarList.forEachIndexed { idx, avatar ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(8, 8, 8, 8)
                setBackgroundColor(Color.parseColor("#1A1A2E"))
            }
            
            val avatarPreview = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
                scaleType = ImageView.ScaleType.CENTER_CROP
                if (avatar.imageUrl.isNotEmpty()) {
                    Glide.with(this@AdminPanelActivity).load(avatar.imageUrl).into(this)
                }
            }
            
            val nameText = TextView(this).apply {
                text = avatar.name
                textSize = 13f
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(12, 0, 0, 0)
            }
            
            val btnDelete = TextView(this).apply {
                text = "🗑️"
                setPadding(8, 8, 8, 8)
                setOnClickListener {
                    val updatedList = avatarList.toMutableList()
                    updatedList.removeAt(idx)
                    storage.saveAvatars(updatedList)
                    showAvatarsDialog()
                }
            }
            
            row.addView(avatarPreview)
            row.addView(nameText)
            row.addView(btnDelete)
            container.addView(row)
        }
        
        container.addView(createLabel("➕ Adicionar"))
        val nameInput = EditText(this).apply {
            hint = "Nome"
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(nameInput)
        
        val urlInput = EditText(this).apply {
            hint = "URL da imagem"
            setTextColor(Color.WHITE)
            setPadding(12, 12, 12, 12)
            background = createInputBackground()
        }
        container.addView(urlInput)
        
        val btnAdd = Button(this).apply {
            text = "➕ Adicionar"
            setBackgroundColor(Color.parseColor("#2ECC71"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val name = nameInput.text.toString().trim()
                val url = urlInput.text.toString().trim()
                if (name.isNotEmpty() && url.isNotEmpty()) {
                    val updatedList = avatarList.toMutableList()
                    updatedList.add(Avatar(id = System.currentTimeMillis(), name = name, imageUrl = url))
                    storage.saveAvatars(updatedList)
                    showAvatarsDialog()
                }
            }
        }
        container.addView(btnAdd)
        
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle("👤 Avatares")
            .setView(dialogView)
            .setNegativeButton("✕ Fechar", null)
            .show()
    }
    
    // ==================== HELPERS ====================
    
    private fun createLabel(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(Color.parseColor("#808080"))
            setPadding(0, 12, 0, 4)
        }
    }
    
    private fun createInputBackground(): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(Color.parseColor("#1C1C1E"))
            setStroke(dp(1), Color.parseColor("#3A3A3C"))
        }
    }
    
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}