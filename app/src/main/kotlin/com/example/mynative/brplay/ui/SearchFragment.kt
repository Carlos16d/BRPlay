package com.example.mynative.brplay.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mynative.brplay.R
import com.example.mynative.brplay.data.StorageManager
import com.example.mynative.brplay.models.AppData
import com.example.mynative.brplay.models.Movie

class SearchFragment : Fragment() {
    
    private lateinit var storage: StorageManager
    private lateinit var searchInput: EditText
    private lateinit var resultsContainer: LinearLayout
    private var appData: AppData = AppData()
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_search, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        storage = StorageManager(requireContext())
        appData = storage.loadAppData()
        
        searchInput = view.findViewById(R.id.searchInput)
        resultsContainer = view.findViewById(R.id.resultsContainer)
        
        setupListeners(view)
    }
    
    private fun setupListeners(view: View) {
        view.findViewById<Button>(R.id.btnSearch).setOnClickListener {
            val query = searchInput.text.toString().trim()
            if (query.isNotEmpty()) {
                filterMovies(query)
            }
        }
        
        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                val query = searchInput.text.toString().trim()
                if (query.isNotEmpty()) {
                    filterMovies(query)
                }
                true
            } else {
                false
            }
        }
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
        
        resultsContainer.removeAllViews()
        
        if (results.isEmpty()) {
            val emptyText = TextView(requireContext()).apply {
                text = "Nenhum resultado encontrado"
                textSize = 14f
                setTextColor(Color.parseColor("#808080"))
                gravity = android.view.Gravity.CENTER
                setPadding(dp(16), dp(24), dp(16), dp(24))
            }
            resultsContainer.addView(emptyText)
        } else {
            val titleText = TextView(requireContext()).apply {
                text = "Resultados (${results.size})"
                textSize = 16f
                setTextColor(Color.WHITE)
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(dp(16), dp(16), dp(16), dp(8))
            }
            resultsContainer.addView(titleText)
            
            val recyclerView = RecyclerView(requireContext()).apply {
                layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
                adapter = MovieAdapter(requireContext(), results) { movie ->
                    showMovieDetails(movie)
                }
                setPadding(dp(8), 0, dp(8), dp(16))
                clipToPadding = false
            }
            resultsContainer.addView(recyclerView)
        }
    }
    
    private fun showMovieDetails(movie: Movie) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_movie_details, null)
        
        val imageView = dialogView.findViewById<ImageView>(R.id.dialogMovieImage)
        if (movie.imageUrl.isNotEmpty()) {
            com.bumptech.glide.Glide.with(this)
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
        
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setNegativeButton("Fechar", null)
            .show()
    }
    
    private fun playMovie(movie: Movie) {
        val url: String = movie.videoUrls.firstOrNull() 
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
            val intent = android.content.Intent(requireContext(), com.example.mynative.brplay.player.VideoPlayerActivity::class.java).apply {
                putExtra("url", url)
                putExtra("title", movie.title)
            }
            startActivity(intent)
        }
    }
    
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}