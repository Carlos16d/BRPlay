package com.example.mynative.brplay.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.bumptech.glide.Glide
import com.example.mynative.brplay.R
import com.example.mynative.brplay.data.StorageManager
import com.example.mynative.brplay.models.UserProfile

class ProfileActivity : BaseActivity() {
    
    private lateinit var storage: StorageManager
    private lateinit var profileGrid: GridLayout
    private lateinit var btnManage: Button
    private var profiles: MutableList<UserProfile> = mutableListOf()
    private var isManaging = false
    private val handler = Handler(Looper.getMainLooper())
    
    // Lista de avatares de personagens (URLs)
    private val characterAvatars = listOf(
        "https://loodibee.com/wp-content/uploads/Netflix-avatar-1.png",
        "https://loodibee.com/wp-content/uploads/Netflix-avatar-2.png",
        "https://loodibee.com/wp-content/uploads/Netflix-avatar-3.png",
        "https://loodibee.com/wp-content/uploads/Netflix-avatar-4.png",
        "https://loodibee.com/wp-content/uploads/Netflix-avatar-5.png",
        "https://loodibee.com/wp-content/uploads/Netflix-avatar-6.png",
        "https://loodibee.com/wp-content/uploads/Netflix-avatar-7.png",
        "https://loodibee.com/wp-content/uploads/Netflix-avatar-8.png"
    )
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        makeFullScreen()
        
        storage = StorageManager(this)
        profileGrid = findViewById(R.id.profileGrid)
        btnManage = findViewById(R.id.btnManage)
        
        setupListeners()
        renderProfiles()
    }
    
    override fun onResume() {
        super.onResume()
        renderProfiles()
    }
    
    private fun setupListeners() {
        btnManage.setOnClickListener {
            isManaging = !isManaging
            btnManage.text = if (isManaging) "Concluído" else "Gerenciar Perfis"
            renderProfiles()
        }
    }
    
    private fun renderProfiles() {
        profiles = storage.loadProfiles().toMutableList()
        profileGrid.removeAllViews()
        
        profiles.forEach { profile ->
            val itemView = createProfileView(profile)
            profileGrid.addView(itemView)
        }
        
        if (profiles.size < 4 && !isManaging) {
            val addView = createAddProfileView()
            profileGrid.addView(addView)
        }
    }
    
    private fun createProfileView(profile: UserProfile): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = GridLayout.LayoutParams().apply {
                width = dp(120)
                height = dp(160)
                setMargins(dp(15), 0, dp(15), dp(10))
            }
        }
        
        val avatarContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(110), dp(110))
        }
        
        val isImageAvatar = profile.avatarEmoji.startsWith("http")
        
        val avatarView: View = if (isImageAvatar) {
            ImageView(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = createCircleBackground(UserProfile.COLORS[profile.colorIndex])
                tag = profile
                
                Glide.with(this@ProfileActivity)
                    .load(profile.avatarEmoji)
                    .placeholder(R.drawable.bg_banner)
                    .error(R.drawable.bg_banner)
                    .centerCrop()
                    .into(this)
            }
        } else {
            TextView(this).apply {
                text = profile.avatarEmoji
                textSize = 48f
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                background = createCircleBackground(UserProfile.COLORS[profile.colorIndex])
                tag = profile
            }
        }
        
        val deleteBadge = TextView(this).apply {
            text = "✕"
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(dp(26), dp(26)).apply {
                gravity = Gravity.TOP or Gravity.END
            }
            background = createCircleBackground("#E50914")
            visibility = if (isManaging) View.VISIBLE else View.GONE
            setOnClickListener {
                showDeleteConfirmation(profile)
            }
        }
        
        avatarContainer.addView(avatarView)
        avatarContainer.addView(deleteBadge)
        
        val name = TextView(this).apply {
            text = profile.name
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }
        
        if (profile.pin != null) {
            val pinIndicator = TextView(this).apply {
                text = "🔒"
                textSize = 12f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(4) }
            }
            container.addView(avatarContainer)
            container.addView(name)
            container.addView(pinIndicator)
        } else {
            container.addView(avatarContainer)
            container.addView(name)
        }
        
        avatarView.setOnClickListener {
            if (isManaging) {
                showEditProfileDialog(profile)
            } else {
                handleProfileSelection(profile, avatarView)
            }
        }
        
        avatarView.setOnLongClickListener {
            showEditProfileDialog(profile)
            true
        }
        
        return container
    }
    
    private fun createAddProfileView(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = GridLayout.LayoutParams().apply {
                width = dp(120)
                height = dp(160)
                setMargins(dp(15), 0, dp(15), dp(10))
            }
        }
        
        val addButton = TextView(this).apply {
            text = "＋"
            textSize = 48f
            setTextColor(Color.parseColor("#8E8E93"))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(110), dp(110))
            background = createDashedBackground()
        }
        
        val label = TextView(this).apply {
            text = "Criar"
            textSize = 14f
            setTextColor(Color.parseColor("#8E8E93"))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }
        
        container.addView(addButton)
        container.addView(label)
        
        addButton.setOnClickListener {
            showCreateProfileDialog()
        }
        
        return container
    }
    
    private fun handleProfileSelection(profile: UserProfile, avatar: View) {
        if (profile.pin != null) {
            showPinDialog(profile) {
                selectProfile(profile, avatar)
            }
        } else {
            selectProfile(profile, avatar)
        }
    }
    
    private fun selectProfile(profile: UserProfile, avatar: View) {
        storage.saveCurrentProfile(profile.id)
        
        val avatarRect = android.graphics.Rect()
        avatar.getGlobalVisibleRect(avatarRect)
        
        // MUDANÇA: Agora navega para HomeNavActivity (com Fragments)
        val intent = Intent(this, HomeNavActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        intent.putExtra("animate_profile", true)
        intent.putExtra("avatar_emoji", profile.avatarEmoji)
        intent.putExtra("avatar_color", UserProfile.COLORS[profile.colorIndex])
        intent.putExtra("avatar_size", avatarRect.width())
        intent.putExtra("avatar_x", avatarRect.left.toFloat())
        intent.putExtra("avatar_y", avatarRect.top.toFloat())
        
        startActivity(intent)
        overridePendingTransition(0, 0)
        finish()
    }
    
    private fun showPinDialog(profile: UserProfile, onSuccess: () -> Unit) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_pin, null)
        val pinInput = dialogView.findViewById<EditText>(R.id.etPin)
        
        AlertDialog.Builder(this)
            .setTitle("PIN de ${profile.name}")
            .setView(dialogView)
            .setPositiveButton("OK") { _, _ ->
                if (pinInput.text.toString() == profile.pin) {
                    onSuccess()
                } else {
                    Toast.makeText(this, R.string.msg_pin_incorrect, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }
    
    private fun showCreateProfileDialog() {
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 8)
        }
        
        val nameInput = EditText(this).apply {
            hint = "Nome do perfil"
            setTextColor(resources.getColor(R.color.white))
            setHintTextColor(resources.getColor(R.color.gray))
            setPadding(16, 12, 16, 12)
            background = createInputBackground()
        }
        container.addView(nameInput)
        
        val avatarLabel = TextView(this).apply {
            text = "Escolha um avatar:"
            textSize = 12f
            setTextColor(resources.getColor(R.color.gray))
            setPadding(0, 16, 0, 8)
        }
        container.addView(avatarLabel)
        
        val avatarGrid = GridLayout(this).apply {
            columnCount = 4
        }
        
        var selectedAvatar = characterAvatars[0]
        
        characterAvatars.forEach { avatarUrl ->
            val imageView = ImageView(this).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = dp(60)
                    height = dp(60)
                    setMargins(dp(8), dp(8), dp(8), dp(8))
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = createCircleBackground("#1A1A2E")
                
                Glide.with(this@ProfileActivity)
                    .load(avatarUrl)
                    .centerCrop()
                    .into(this)
                
                setOnClickListener {
                    selectedAvatar = avatarUrl
                    for (i in 0 until avatarGrid.childCount) {
                        avatarGrid.getChildAt(i).alpha = 0.5f
                    }
                    this.alpha = 1f
                }
            }
            avatarGrid.addView(imageView)
        }
        
        container.addView(avatarGrid)
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle("Criar Perfil")
            .setView(dialogView)
            .setPositiveButton("Criar") { _, _ ->
                val newProfile = UserProfile(
                    id = System.currentTimeMillis(),
                    name = nameInput.text.toString().ifEmpty { "Perfil ${profiles.size + 1}" },
                    avatarEmoji = selectedAvatar,
                    colorIndex = profiles.size % UserProfile.COLORS.size
                )
                profiles.add(newProfile)
                storage.saveProfiles(profiles)
                renderProfiles()
                Toast.makeText(this, "✅ Perfil criado!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showEditProfileDialog(profile: UserProfile) {
        val options = arrayOf(
            "✏️ Editar Nome",
            "🎭 Trocar Avatar",
            "🔒 ${if (profile.pin != null) "Alterar PIN" else "Definir PIN"}",
            "👶 ${if (profile.isKidsMode) "Desativar Modo Infantil" else "Ativar Modo Infantil"}",
            "🔊 Idioma de Áudio",
            "💬 Idioma de Legendas",
            "🗑️ Excluir Perfil"
        )
        
        AlertDialog.Builder(this)
            .setTitle(profile.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showEditNameDialog(profile)
                    1 -> showChangeAvatarDialog(profile)
                    2 -> showSetPinDialog(profile)
                    3 -> toggleKidsMode(profile)
                    4 -> showLanguageDialog(profile, isAudio = true)
                    5 -> showLanguageDialog(profile, isAudio = false)
                    6 -> showDeleteConfirmation(profile)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showEditNameDialog(profile: UserProfile) {
        val input = EditText(this).apply {
            setText(profile.name)
            hint = "Nome do perfil"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = createInputBackground()
        }
        
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(8))
            addView(input)
        }
        
        AlertDialog.Builder(this)
            .setTitle("Editar Nome")
            .setView(container)
            .setPositiveButton("Salvar") { _, _ ->
                val index = profiles.indexOfFirst { it.id == profile.id }
                if (index >= 0) {
                    profiles[index].name = input.text.toString().ifEmpty { profile.name }
                    storage.saveProfiles(profiles)
                    renderProfiles()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showChangeAvatarDialog(profile: UserProfile) {
        val dialogView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 8)
        }
        
        val avatarGrid = GridLayout(this).apply {
            columnCount = 4
        }
        
        characterAvatars.forEach { avatarUrl ->
            val imageView = ImageView(this).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = dp(60)
                    height = dp(60)
                    setMargins(dp(8), dp(8), dp(8), dp(8))
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = createCircleBackground("#1A1A2E")
                
                Glide.with(this@ProfileActivity)
                    .load(avatarUrl)
                    .centerCrop()
                    .into(this)
                
                setOnClickListener {
                    val index = profiles.indexOfFirst { it.id == profile.id }
                    if (index >= 0) {
                        profiles[index].avatarEmoji = avatarUrl
                        storage.saveProfiles(profiles)
                        renderProfiles()
                        Toast.makeText(this@ProfileActivity, "✅ Avatar atualizado!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            avatarGrid.addView(imageView)
        }
        
        container.addView(avatarGrid)
        dialogView.addView(container)
        
        AlertDialog.Builder(this)
            .setTitle("Trocar Avatar")
            .setView(dialogView)
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showSetPinDialog(profile: UserProfile) {
        val input = EditText(this).apply {
            hint = "Digite 4 dígitos"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or 
                       android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            maxLines = 1
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = createInputBackground()
        }
        
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(8))
            addView(input)
        }
        
        AlertDialog.Builder(this)
            .setTitle(if (profile.pin != null) "Alterar PIN" else "Definir PIN")
            .setView(container)
            .setPositiveButton("Salvar") { _, _ ->
                val pin = input.text.toString()
                if (pin.length == 4) {
                    val index = profiles.indexOfFirst { it.id == profile.id }
                    if (index >= 0) {
                        profiles[index].pin = pin
                        storage.saveProfiles(profiles)
                        renderProfiles()
                        Toast.makeText(this, "PIN definido!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "PIN deve ter 4 dígitos!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNeutralButton(if (profile.pin != null) "Remover PIN" else "Cancelar") { _, _ ->
                val index = profiles.indexOfFirst { it.id == profile.id }
                if (index >= 0 && profile.pin != null) {
                    profiles[index].pin = null
                    storage.saveProfiles(profiles)
                    renderProfiles()
                    Toast.makeText(this, "PIN removido!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun toggleKidsMode(profile: UserProfile) {
        val index = profiles.indexOfFirst { it.id == profile.id }
        if (index >= 0) {
            profiles[index].isKidsMode = !profiles[index].isKidsMode
            storage.saveProfiles(profiles)
            renderProfiles()
            Toast.makeText(this, 
                if (profiles[index].isKidsMode) "Modo infantil ativado" else "Modo infantil desativado", 
                Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun showLanguageDialog(profile: UserProfile, isAudio: Boolean) {
        val languages = listOf(
            "Português (Brasil)" to "pt-BR",
            "Português (Portugal)" to "pt-PT",
            "Inglês" to "en",
            "Espanhol" to "es",
            "Francês" to "fr",
            "Alemão" to "de",
            "Italiano" to "it",
            "Japonês" to "ja",
            "Coreano" to "ko",
            "Chinês" to "zh"
        )
        
        val languageNames = languages.map { it.first }.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle(if (isAudio) "Idioma de Áudio" else "Idioma de Legendas")
            .setItems(languageNames) { _, which ->
                val index = profiles.indexOfFirst { it.id == profile.id }
                if (index >= 0) {
                    if (isAudio) {
                        profiles[index].audioLanguage = languages[which].second
                    } else {
                        profiles[index].subtitleLanguage = languages[which].second
                    }
                    storage.saveProfiles(profiles)
                    Toast.makeText(this, 
                        "Idioma alterado para ${languages[which].first}", 
                        Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showDeleteConfirmation(profile: UserProfile) {
        AlertDialog.Builder(this)
            .setTitle("Excluir Perfil")
            .setMessage("Tem certeza que deseja excluir ${profile.name}?")
            .setPositiveButton("Excluir") { _, _ ->
                profiles.removeAll { it.id == profile.id }
                storage.saveProfiles(profiles)
                renderProfiles()
                Toast.makeText(this, "Perfil excluído!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun createCircleBackground(colorHex: String): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(Color.parseColor(colorHex))
        }
    }
    
    private fun createDashedBackground(): android.graphics.drawable.Drawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(Color.parseColor("#1A1A2E"))
            setStroke(dp(2), Color.parseColor("#3A3A3C"), dp(8).toFloat(), dp(4).toFloat())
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
    
    override fun onBackPressed() {
        if (isManaging) {
            isManaging = false
            btnManage.text = "Gerenciar Perfis"
            renderProfiles()
        } else {
            moveTaskToBack(true)
        }
    }
}