package com.example.mynative.brplay.ui

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.mynative.brplay.R
import com.example.mynative.brplay.models.Movie

class MovieAdapter(
    private val context: Context,
    private val movies: List<Movie>,
    private val onClick: (Movie) -> Unit
) : RecyclerView.Adapter<MovieAdapter.MovieViewHolder>() {

    inner class MovieViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.movieImage)
        val badgeContainer: LinearLayout = itemView.findViewById(R.id.badgeContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MovieViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_movie, parent, false)
        return MovieViewHolder(view)
    }

    override fun onBindViewHolder(holder: MovieViewHolder, position: Int) {
        val movie = movies[position]
        
        // Carrega imagem em tamanho fixo (342x513 = proporção 2:3)
        if (movie.imageUrl.isNotEmpty()) {
            Glide.with(context)
                .load(movie.imageUrl)
                .placeholder(R.drawable.bg_banner)
                .error(R.drawable.bg_banner)
                .override(342, 513)
                .centerCrop()
                .into(holder.imageView)
        }
        
        // Limpa badges anteriores
        holder.badgeContainer.removeAllViews()
        
        // Adiciona badge de resolução
        when (movie.resolution.uppercase()) {
            "4K", "UHD" -> addBadge(holder.badgeContainer, "4K", "#E50914")
            "FULLHD", "FHD", "1080P" -> addBadge(holder.badgeContainer, "FHD", "#1b81e6")
            "HD", "720P" -> addBadge(holder.badgeContainer, "HD", "#2b9d47")
            else -> if (movie.resolution.isNotEmpty()) {
                addBadge(holder.badgeContainer, movie.resolution, "#2b9d47")
            }
        }
        
        // Badge de dublado
        if (movie.isDubbed) {
            addBadge(holder.badgeContainer, "DUB", "#E67E22")
        }
        
        // Badge de legendado
        if (movie.isSubtitled) {
            addBadge(holder.badgeContainer, "LEG", "#8E44AD")
        }
        
        // Badge de novo
        if (movie.isNew) {
            addBadge(holder.badgeContainer, "NOVO", "#E50914")
        }
        
        // Badge de novos episódios
        if (movie.hasNewEpisodes) {
            addBadge(holder.badgeContainer, "EP NOVO", "#E50914")
        }
        
        // Badge de dublagem adicionada
        if (movie.dubbingAdded) {
            addBadge(holder.badgeContainer, "DUB+", "#E67E22")
        }
        
        // Clique
        holder.itemView.setOnClickListener {
            onClick(movie)
        }
    }

    private fun addBadge(container: LinearLayout, text: String, color: String) {
        val badge = TextView(context).apply {
            this.text = text
            textSize = 8f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(2), dp(6), dp(2))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = dp(3).toFloat()
                setColor(Color.parseColor(color))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(4)
            }
        }
        container.addView(badge)
    }

    override fun getItemCount(): Int = movies.size
    
    private fun dp(value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }
}