package com.example.mynative.brplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.components.SectionHeader
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

@Composable
fun NewsScreen(movies: List<Movie>, onOpen: (Movie) -> Unit) {
    val new = movies.filter { it.isNew || it.hasNewEpisodes || it.isDubbed || it.isSubtitled }
    LazyColumn(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
        item { Text("Novidades", color = TextHigh, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(16.dp)) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                items(new.ifEmpty { movies }.take(20), key = { it.id ?: it.title }) { MovieCard(it, onClick = { onOpen(it) }) }
            }
        }
        item { Spacer(Modifier.height(12.dp)); SectionHeader("Todos os títulos") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                items(movies, key = { it.id ?: it.title }) { MovieCard(it, onClick = { onOpen(it) }) }
            }
        }
    }
}

@Composable
fun SearchScreen(
    query: String,
    localResults: List<Movie>,
    tmdbResults: List<Movie>,
    onQuery: (String) -> Unit,
    onOpen: (Movie) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
        item {
            OutlinedTextField(
                value = query, onValueChange = onQuery,
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = TextMid) },
                placeholder = { Text("Buscar séries, filmes, atores...", color = TextMid) },
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                singleLine = true,
            )
        }
        if (localResults.isNotEmpty()) {
            item { SectionHeader("Meu catálogo") }
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                items(localResults) { MovieCard(it, onClick = { onOpen(it) }) }
            } }
        }
        if (tmdbResults.isNotEmpty()) {
            item { SectionHeader("Resultados TMDB") }
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                items(tmdbResults) { MovieCard(it, onClick = { onOpen(it) }) }
            } }
        }
        if (query.isNotBlank() && localResults.isEmpty() && tmdbResults.isEmpty()) {
            item { Text("Nenhum resultado. Digite nome de filme ou série.", color = TextMid, modifier = Modifier.padding(24.dp)) }
        }
    }
}
