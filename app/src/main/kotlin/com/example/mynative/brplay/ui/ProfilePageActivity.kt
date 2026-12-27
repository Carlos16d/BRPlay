package com.example.mynative.brplay.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.mynative.brplay.R
import com.example.mynative.brplay.data.StorageManager
import com.example.mynative.brplay.models.Movie
import com.example.mynative.brplay.models.UserProfile
import com.example.mynative.brplay.player.VideoPlayerActivity

class ProfilePageActivity : BaseActivity() {
    
    private lateinit var storage: StorageManager
    private var currentProfile: UserProfile? = null
    private lateinit var profileAvatar: TextView
    private lateinit var profileName: TextView
    private lateinit var continueWatchingContainer: LinearLayout
    private lateinit var myListContainer: LinearLayout
    private lateinit var recentlyWatchedContainer: LinearLayout
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile_page)
        makeFullScreen()
        
        storage = StorageManager(this)
        currentProfile = storage.getCurrentProfile()
        
        initViews()
        loadProfileData()
        setupListeners()
        setupBottomNav()
        loadContent()
    }
    
    private fun initViews() {
        profileAvatar = findViewById(R.id.profileAvatar)
        profileName = findViewById(R.id.profileName)
        continueWatchingContainer = findViewById(R.id.continueWatchingContainer)
        myListContainer = findViewById(R.id.myListContainer)
        recentlyWatchedContainer = findViewById(R.id.recentlyWatchedContainer)
    }
    
    private fun setupBottomNav() {
        findViewById<LinearLayout>(R.id.navHome).setOnClickListener {
            val intent = Intent(this, HomeActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        }
        
        findViewById<LinearLayout>(R.id.navNews).setOnClickListener {
            Toast.makeText(this, "Novidades em breve!", Toast.LENGTH_SHORT).show()
        }
        
        findViewById<LinearLayout>(R.id.navSearch).setOnClickListener {
            Toast.makeText(this, "Busca em breve!", Toast.LENGTH_SHORT).show()
        }
        
        findViewById<LinearLayout>(R.id.navAccount).setOnClickListener {
            // Já está na página de perfil
        }
    }
    
    private fun loadProfileData() {
        val profile = currentProfile
        
        if (profile != null) {
            if (profile.avatarEmoji.startsWith("http")) {
                profileAvatar.text = ""
                Glide.with(this)
                    .load(profile.avatarEmoji)
                    .centerCrop()
                    .into(object : com.bumptech.glide.request.target.CustomTarget<android.graphics.drawable.Drawable>() {
                        override fun onResourceReady(resource: android.graphics.drawable.Drawable, transition: com.bumptech.glide.request.transition.Transition<in android.graphics.drawable.Drawable>?) {
                            profileAvatar.background = resource
                        }
                        override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) {}
                    })
            } else {
                profileAvatar.text = profile.avatarEmoji
                val colorHex = UserProfile.COLORS[profile.colorIndex]
                val bg = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = dp(20).toFloat()
                    setColor(Color.parseColor(colorHex))
                    setStroke(dp(3), Color.WHITE)
                }
                profileAvatar.background = bg
            }
            
            profileName.text = profile.name
        }
    }
    
    private fun setupListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        
        profileAvatar.setOnClickListener {
            showProfileOptions()
        }
        
        findViewById<TextView>(R.id.btnEditProfile).setOnClickListener {
            showProfileOptions()
        }
    }
    
    private fun showProfileOptions() {
        val options = arrayOf("⚙️ Painel Admin", "👤 Gerenciar Perfis", "🚪 Sair")
        
        AlertDialog.Builder(this)
            .setTitle("Opções do Perfil")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val intent = Intent(this, AdminPanelActivity::class.java)
                        startActivity(intent)
                    }
                    1 -> {
                        val intent = Intent(this, ProfileActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                    2 -> {
                        storage.logout()
                        val intent = Intent(this, LoginActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun loadContent() {
        loadContinueWatching()
        loadMyList()
        loadRecentlyWatched()
    }
    
    private fun loadContinueWatching() {
        continueWatchingContainer.removeAllViews()
        
        val appData = storage.loadAppData()
        val continueList = mutableListOf<Movie>()
        
        appData.carousels.forEach { carousel ->
            carousel.movies.take(3).forEach { movie ->
                val hasVideo = movie.videoUrls.isNotEmpty()
                val hasTorrent = movie.torrentUrl?.isNotEmpty() == true
                val hasMagnet = movie.magnetUri?.isNotEmpty() == true
                
                if (hasVideo || hasTorrent || hasMagnet) {
                    continueList.add(movie)
                }
            }
        }
        
        if (continueList.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = "Nenhum conteúdo para continuar assistindo"
                textSize = 14f
                setTextColor(Color.parseColor("#808080"))
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(24), dp(16), dp(24))
            }
            continueWatchingContainer.addView(emptyText)
        } else {
            val recyclerView = RecyclerView(this).apply {
                layoutManager = LinearLayoutManager(this@ProfilePageActivity, LinearLayoutManager.HORIZONTAL, false)
                adapter = MovieAdapter(this@ProfilePageActivity, continueList) { movie ->
                    playMovie(movie)
                }
                setPadding(dp(8), 0, dp(8), 0)
                clipToPadding = false
            }
            continueWatchingContainer.addView(recyclerView)
        }
    }
    
    private fun loadMyList() {
        myListContainer.removeAllViews()
        
        val profileId = currentProfile?.id ?: return
        val myList = storage.loadMyList(profileId)
        
        if (myList.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = "Sua lista está vazia"
                textSize = 14f
                setTextColor(Color.parseColor("#808080"))
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(24), dp(16), dp(24))
            }
            myListContainer.addView(emptyText)
        } else {
            val recyclerView = RecyclerView(this).apply {
                layoutManager = LinearLayoutManager(this@ProfilePageActivity, LinearLayoutManager.HORIZONTAL, false)
                adapter = MovieAdapter(this@ProfilePageActivity, myList) { movie ->
                    playMovie(movie)
                }
                setPadding(dp(8), 0, dp(8), 0)
                clipToPadding = false
            }
            myListContainer.addView(recyclerView)
        }
    }
    
    private fun loadRecentlyWatched() {
        recentlyWatchedContainer.removeAllViews()
        
        val appData = storage.loadAppData()
        val recentList = mutableListOf<Movie>()
        
        appData.carousels.forEach { carousel ->
            carousel.movies.take(5).forEach { movie ->
                recentList.add(movie)
            }
        }
        
        if (recentList.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = "Nenhum conteúdo assistido recentemente"
                textSize = 14f
                setTextColor(Color.parseColor("#808080"))
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(24), dp(16), dp(24))
            }
            recentlyWatchedContainer.addView(emptyText)
        } else {
            val recyclerView = RecyclerView(this).apply {
                layoutManager = LinearLayoutManager(this@ProfilePageActivity, LinearLayoutManager.HORIZONTAL, false)
                adapter = MovieAdapter(this@ProfilePageActivity, recentList) { movie ->
                    playMovie(movie)
                }
                setPadding(dp(8), 0, dp(8), 0)
                clipToPadding = false
            }
            recentlyWatchedContainer.addView(recyclerView)
        }
    }
    
    private fun playMovie(movie: Movie) {
        val url: String = movie.videoUrls.firstOrNull() 
            ?: movie.torrentUrl 
            ?: movie.magnetUri 
            ?: return
        
        val isTorrent = url.startsWith("magnet:") || url.endsWith(".torrent")
        
        if (isTorrent) {
            val intent = Intent(this, com.example.mynative.brplay.MainActivity::class.java).apply {
                putExtra("magnet", url)
            }
            startActivity(intent)
        } else {
            val intent = Intent(this, VideoPlayerActivity::class.java).apply {
                putExtra("url", url)
                putExtra("title", movie.title)
            }
            startActivity(intent)
        }
    }
    
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
    
    override fun onBackPressed() {
        val intent = Intent(this, HomeActivity::class.java)
        startActivity(intent)
        finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
}