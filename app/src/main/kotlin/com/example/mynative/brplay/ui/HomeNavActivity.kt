package com.example.mynative.brplay.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.mynative.brplay.R
import com.example.mynative.brplay.data.StorageManager
import com.example.mynative.brplay.models.*

class HomeNavActivity : BaseActivity() {
    
    private lateinit var storage: StorageManager
    private var currentProfile: UserProfile? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home_nav)
        makeFullScreen()
        
        storage = StorageManager(this)
        currentProfile = storage.getCurrentProfile()
        
        setupBottomNav()
        
        if (intent.getBooleanExtra("animate_profile", false)) {
            findViewById<FrameLayout>(android.R.id.content).post {
                handleProfileArrivalAnimation()
            }
        } else {
            createAvatarInNav()
            loadFragment(HomeFragment())
            setActiveNav("home")
        }
    }
    
    private fun createAvatarInNav() {
        val accountAvatarContainer = findViewById<FrameLayout>(R.id.accountAvatarContainer)
        val profile = currentProfile
        
        accountAvatarContainer.removeAllViews()
        
        if (profile != null) {
            val avatarColor = UserProfile.COLORS.getOrElse(profile.colorIndex) { "#1E88E5" }
            
            if (profile.avatarEmoji.startsWith("http")) {
                val imageView = ImageView(this).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        dp(28).toInt(),
                        dp(28).toInt(),
                        Gravity.CENTER
                    )
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    background = createAvatarBackground(avatarColor)
                    
                    Glide.with(this@HomeNavActivity)
                        .load(profile.avatarEmoji)
                        .centerCrop()
                        .into(this)
                }
                accountAvatarContainer.addView(imageView)
            } else {
                val textView = TextView(this).apply {
                    text = profile.avatarEmoji
                    textSize = 16f
                    gravity = Gravity.CENTER
                    background = createAvatarBackground(avatarColor)
                    layoutParams = FrameLayout.LayoutParams(
                        dp(28).toInt(),
                        dp(28).toInt(),
                        Gravity.CENTER
                    )
                }
                accountAvatarContainer.addView(textView)
            }
        }
    }
    
    private fun createAvatarBackground(colorHex: String): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.parseColor(colorHex))
        }
    }
    
    private fun createCircleBackground(colorHex: String): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(Color.parseColor(colorHex))
        }
    }
    
    private fun setupBottomNav() {
        findViewById<LinearLayout>(R.id.navHome).setOnClickListener {
            setActiveNav("home")
            loadFragment(HomeFragment())
        }
        
        findViewById<LinearLayout>(R.id.navNews).setOnClickListener {
            setActiveNav("news")
            loadFragment(NewsFragment())
        }
        
        findViewById<LinearLayout>(R.id.navSearch).setOnClickListener {
            setActiveNav("search")
            loadFragment(SearchFragment())
        }
        
        findViewById<LinearLayout>(R.id.navAccount).setOnClickListener {
            setActiveNav("account")
            loadFragment(ProfileFragment())
        }
    }
    
    fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
    
    private fun setActiveNav(activeNav: String) {
        findViewById<ImageView>(R.id.iconHome).setColorFilter(Color.parseColor("#8E8E93"))
        findViewById<ImageView>(R.id.iconNews).setColorFilter(Color.parseColor("#8E8E93"))
        findViewById<ImageView>(R.id.iconSearch).setColorFilter(Color.parseColor("#8E8E93"))
        
        findViewById<TextView>(R.id.textHome).setTextColor(Color.parseColor("#8E8E93"))
        findViewById<TextView>(R.id.textNews).setTextColor(Color.parseColor("#8E8E93"))
        findViewById<TextView>(R.id.textSearch).setTextColor(Color.parseColor("#8E8E93"))
        findViewById<TextView>(R.id.textAccount).setTextColor(Color.parseColor("#8E8E93"))
        
        val avatarBorder = findViewById<View?>(R.id.avatarBorder)
        
        when (activeNav) {
            "home" -> {
                findViewById<ImageView>(R.id.iconHome).setColorFilter(Color.WHITE)
                findViewById<TextView>(R.id.textHome).setTextColor(Color.WHITE)
                avatarBorder?.visibility = View.GONE
            }
            "news" -> {
                findViewById<ImageView>(R.id.iconNews).setColorFilter(Color.WHITE)
                findViewById<TextView>(R.id.textNews).setTextColor(Color.WHITE)
                avatarBorder?.visibility = View.GONE
            }
            "search" -> {
                findViewById<ImageView>(R.id.iconSearch).setColorFilter(Color.WHITE)
                findViewById<TextView>(R.id.textSearch).setTextColor(Color.WHITE)
                avatarBorder?.visibility = View.GONE
            }
            "account" -> {
                findViewById<TextView>(R.id.textAccount).setTextColor(Color.WHITE)
                avatarBorder?.visibility = View.VISIBLE
                avatarBorder?.animate()?.alpha(1f)?.setDuration(200)?.start()
            }
        }
    }
    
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
                
                Glide.with(this@HomeNavActivity)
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
        
        val centerX = rootView.width / 2f - size / 2f
        val centerY = rootView.height / 2f - size / 2f
        
        clone.animate()
            .x(centerX)
            .y(centerY)
            .scaleX(2.0f)
            .scaleY(2.0f)
            .setDuration(600)
            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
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
                    .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
                    .withEndAction {
                        clone.x = targetX
                        clone.y = targetY
                        clone.scaleX = 0.22f
                        clone.scaleY = 0.22f
                        clone.visibility = View.VISIBLE
                        clone.alpha = 1f
                        
                        val avatarBorder = findViewById<View?>(R.id.avatarBorder)
                        avatarBorder?.visibility = View.VISIBLE
                        avatarBorder?.animate()?.alpha(1f)?.setDuration(300)?.start()
                        
                        loadFragment(HomeFragment())
                        setActiveNav("home")
                    }
                    .start()
            }
            .start()
    }
    
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
    
    override fun onBackPressed() {
        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (currentFragment !is HomeFragment) {
            setActiveNav("home")
            loadFragment(HomeFragment())
        } else {
            val intent = Intent(this, ProfileActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}