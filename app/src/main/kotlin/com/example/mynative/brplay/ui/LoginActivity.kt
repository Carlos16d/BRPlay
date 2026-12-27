package com.example.mynative.brplay.ui

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.example.mynative.brplay.R
import com.example.mynative.brplay.data.StorageManager

class LoginActivity : BaseActivity() {
    
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var btnTogglePassword: ImageView
    private lateinit var storage: StorageManager
    private var isPasswordVisible = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        makeFullScreen()
        
        storage = StorageManager(this)
        
        initViews()
        setupListeners()
        setupAnimations()
        checkExistingSession()
        
        btnTogglePassword.setImageResource(R.drawable.ic_eye_hidden)
    }
    
    private fun initViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        btnTogglePassword = findViewById(R.id.btnTogglePassword)
    }
    
    private fun setupListeners() {
        btnLogin.setOnClickListener {
            performLogin()
        }
        
        btnTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword.inputType = InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                btnTogglePassword.setImageResource(R.drawable.ic_eye_visible)
            } else {
                etPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                btnTogglePassword.setImageResource(R.drawable.ic_eye_hidden)
            }
            etPassword.setSelection(etPassword.text.length)
        }
        
        findViewById<TextView>(R.id.tvForgotPassword).setOnClickListener {
            Toast.makeText(this, "Recuperação de senha em breve", Toast.LENGTH_SHORT).show()
        }
        
        findViewById<TextView>(R.id.btnCreateAccount).setOnClickListener {
            Toast.makeText(this, "Criação de conta em breve", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun setupAnimations() {
        val rootView = findViewById<View>(android.R.id.content)
        val animator = ObjectAnimator.ofPropertyValuesHolder(
            rootView,
            PropertyValuesHolder.ofFloat("alpha", 0f, 1f),
            PropertyValuesHolder.ofFloat("translationY", 100f, 0f)
        )
        animator.duration = 800
        animator.interpolator = AccelerateDecelerateInterpolator()
        animator.start()
    }
    
    private fun performLogin() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        
        when {
            email.isEmpty() -> {
                etEmail.error = "Digite seu email"
                etEmail.requestFocus()
            }
            password.isEmpty() -> {
                etPassword.error = "Digite sua senha"
                etPassword.requestFocus()
            }
            password.length < 4 -> {
                etPassword.error = "Senha muito curta"
                etPassword.requestFocus()
            }
            else -> {
                btnLogin.isEnabled = false
                btnLogin.text = "Entrando..."
                
                // Salvar estado de login
                storage.saveLoginState(true)
                
                findViewById<View>(android.R.id.content).animate()
                    .alpha(0f)
                    .setDuration(200)
                    .withEndAction {
                        navigateToProfiles()
                    }
                    .start()
            }
        }
    }
    
    private fun navigateToProfiles() {
        val intent = Intent(this, ProfileActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
    
    private fun checkExistingSession() {
        // Se já estiver logado E tiver perfil selecionado, ir direto para HomeNavActivity
        if (storage.isLoggedIn()) {
            val currentProfileId = storage.getCurrentProfileId()
            
            if (currentProfileId != null) {
                // Já tem perfil selecionado, ir direto para a Home
                val intent = Intent(this, HomeNavActivity::class.java)
                startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                finish()
            } else {
                // Está logado mas não tem perfil selecionado, ir para seleção de perfis
                val intent = Intent(this, ProfileActivity::class.java)
                startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                finish()
            }
        }
    }
    
    override fun onBackPressed() {
        moveTaskToBack(true)
    }
}