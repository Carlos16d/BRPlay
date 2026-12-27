package com.example.mynative.brplay.models

data class UserProfile(
    val id: Long,
    var name: String,
    var avatarEmoji: String,
    var colorIndex: Int,
    var pin: String? = null,
    var isKidsMode: Boolean = false,
    var audioLanguage: String = "pt-BR",
    var subtitleLanguage: String = "pt-BR",
    var isActive: Boolean = true
) {
    companion object {
        val COLORS = listOf(
            "#1b81e6", // Azul
            "#e50914", // Vermelho
            "#2b9d47", // Verde
            "#e67e22"  // Laranja
        )
        
        val AVATARS = listOf(
            "🍿", "🎬", "🦊", "🤖", "👾", "🦁", "🐼", "🚀",
            "🎮", "🌈", "⭐", "🔥", "💎", "🌙", "☀️", "🌊"
        )
    }
}