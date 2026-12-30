package com.example.mynative.brplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mynative.brplay.data.Episode
import com.example.mynative.brplay.data.Movie

@Composable
fun AdminScreen(
    existing: List<Movie>,
    onSave: (Movie, String) -> Unit,
    onDelete: (String) -> Unit,
    onSearchTmdb: (String, String) -> Unit,
    tmdbMatches: List<Movie>,
    onPickTmdb: (Movie) -> Unit,
    onBack: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("Em Alta") }
    var description by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf("") }
    var resolution by remember { mutableStateOf("FHD") }
    var directUrls by remember { mutableStateOf("") }
    var audioUrls by remember { mutableStateOf("") }
    var subtitleUrls by remember { mutableStateOf("") }
    var magnet by remember { mutableStateOf("") }
    var torrent by remember { mutableStateOf("") }
    var dubbed by remember { mutableStateOf(true) }
    var subtitled by remember { mutableStateOf(true) }
    var newBadge by remember { mutableStateOf(false) }
    var tmdbQuery by remember { mutableStateOf("") }
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }

    LazyColumn(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Painel Admin", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Button(onClick = onBack) { Text("Voltar") }
        } }
        item { OutlinedTextField(title, { title = it }, label = { Text("Título") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("URL do pôster (TMDB w500 ou https)") }, modifier = Modifier.fillMaxWidth()) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(section, { section = it }, label = { Text("Seção") }, modifier = Modifier.weight(1f))
            OutlinedTextField(year, { year = it }, label = { Text("Ano") }, modifier = Modifier.weight(1f))
        } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(genre, { genre = it }, label = { Text("Gênero") }, modifier = Modifier.weight(1f))
            OutlinedTextField(rating, { rating = it }, label = { Text("Nota") }, modifier = Modifier.weight(1f))
            OutlinedTextField(resolution, { resolution = it }, label = { Text("Resolução") }, modifier = Modifier.weight(1f))
        } }
        item { OutlinedTextField(description, { description = it }, label = { Text("Sinopse") }, modifier = Modifier.fillMaxWidth().height(90.dp), maxLines = 3) }
        item { OutlinedTextField(directUrls, { directUrls = it }, label = { Text("URLs diretas (uma por linha: mp4/m3u8)") }, modifier = Modifier.fillMaxWidth().height(90.dp), maxLines = 4) }
        item { OutlinedTextField(audioUrls, { audioUrls = it }, label = { Text("Faixas de áudio extras (uma por linha; ex.: dublado.mp3/m4a)") }, modifier = Modifier.fillMaxWidth().height(70.dp), maxLines = 3) }
        item { OutlinedTextField(subtitleUrls, { subtitleUrls = it }, label = { Text("Legendas extras (uma por linha; .srt/.vtt, pt/pt-BR/en)") }, modifier = Modifier.fillMaxWidth().height(70.dp), maxLines = 3) }
        item { OutlinedTextField(magnet, { magnet = it }, label = { Text("Magnet link (opcional)") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(torrent, { torrent = it }, label = { Text("URL arquivo .torrent (opcional)") }, modifier = Modifier.fillMaxWidth()) }
        item { Row {
            Checkbox(checked = dubbed, onCheckedChange = { dubbed = it }); Text("Dublado", color = Color.White)
            Checkbox(checked = subtitled, onCheckedChange = { subtitled = it }); Text("Legendado", color = Color.White)
            Checkbox(checked = newBadge, onCheckedChange = { newBadge = it }); Text("NOVO", color = Color.White)
        } }

        item { Text("Episódios / Temporadas", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
        itemsIndexed(episodes) { index, ep ->
            EpisodeEditor(ep) { copy -> episodes = episodes.toMutableList().also { it[index] = copy } }
            IconButton(onClick = { episodes = episodes.toMutableList().also { it.removeAt(index) } }) {
                Icon(Icons.Filled.Delete, "Remover", tint = Color.Red)
            }
        }
        item { Button(onClick = { episodes = episodes + Episode(season = episodes.lastOrNull()?.season ?: 1, number = episodes.size + 1) }) {
            Icon(Icons.Filled.Add, null); Text("Adicionar episódio")
        } }

        item { Text("Busca TMDB", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
        item { Row {
            OutlinedTextField(tmdbQuery, { tmdbQuery = it }, label = { Text("Nome do filme/série") }, modifier = Modifier.weight(1f))
            Button(onClick = { onSearchTmdb(tmdbQuery.trim(), section) }) { Text("Buscar") }
        } }
        itemsIndexed(tmdbMatches) { _, match ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${match.title} (${match.year})", color = Color.White, modifier = Modifier.weight(1f))
                Button(onClick = { onPickTmdb(match) }) { Text("Usar") }
            }
        }

        item { Button(onClick = {
            val movie = Movie(
                title = title.trim(),
                imageUrl = imageUrl.trim(),
                description = description.trim(),
                year = year.trim(),
                genre = genre.trim(),
                rating = rating.trim(),
                resolution = resolution.trim().ifBlank { "FHD" },
                videoUrls = directUrls.lines().filter { it.isNotBlank() },
                audioUrls = audioUrls.lines().filter { it.isNotBlank() },
                subtitleUrls = subtitleUrls.lines().filter { it.isNotBlank() },
                magnetUri = magnet.trim().ifBlank { null },
                torrentUrl = torrent.trim().ifBlank { null },
                episodes = episodes,
                isDubbed = dubbed,
                isSubtitled = subtitled,
                isNew = newBadge,
                section = section.ifBlank { "Em Alta" },
            )
            onSave(movie, section.ifBlank { "Em Alta" })
        }, modifier = Modifier.fillMaxWidth()) { Text("Salvar título") } }

        item { Text("Cadastrados (${existing.size})", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp)) }
        itemsIndexed(existing) { _, m ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${m.title} · ${m.section}", color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = { m.id?.let(onDelete) }) { Icon(Icons.Filled.Delete, "Apagar", tint = Color.Red) }
            }
        }
        item { Spacer(Modifier.height(30.dp)) }
    }
}

@Composable
private fun EpisodeEditor(ep: Episode, onChange: (Episode) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(ep.season.toString(), { v -> onChange(ep.copy(season = v.toIntOrNull() ?: 1)) }, label = { Text("Temp.") }, modifier = Modifier.weight(1f))
            OutlinedTextField(ep.number.toString(), { v -> onChange(ep.copy(number = v.toIntOrNull() ?: 1)) }, label = { Text("Ep.") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(ep.title, { onChange(ep.copy(title = it)) }, label = { Text("Nome do episódio") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(ep.description, { onChange(ep.copy(description = it)) }, label = { Text("Sinopse") }, modifier = Modifier.fillMaxWidth().height(70.dp), maxLines = 3)
        OutlinedTextField(ep.videoUrls.joinToString("\n"), { v -> onChange(ep.copy(videoUrls = v.lines().filter { it.isNotBlank() })) }, label = { Text("URLs diretas (uma por linha)") }, modifier = Modifier.fillMaxWidth().height(80.dp), maxLines = 4)
        OutlinedTextField(ep.audioUrls.joinToString("\n"), { v -> onChange(ep.copy(audioUrls = v.lines().filter { it.isNotBlank() })) }, label = { Text("Áudios extras (uma por linha)") }, modifier = Modifier.fillMaxWidth().height(60.dp), maxLines = 3)
        OutlinedTextField(ep.subtitleUrls.joinToString("\n"), { v -> onChange(ep.copy(subtitleUrls = v.lines().filter { it.isNotBlank() })) }, label = { Text("Legendas extras (.srt/.vtt, uma por linha)") }, modifier = Modifier.fillMaxWidth().height(60.dp), maxLines = 3)
        OutlinedTextField(ep.magnetUri ?: "", { onChange(ep.copy(magnetUri = it.trim().ifBlank { null })) }, label = { Text("Magnet") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(ep.torrentUrl ?: "", { onChange(ep.copy(torrentUrl = it.trim().ifBlank { null })) }, label = { Text(".torrent") }, modifier = Modifier.fillMaxWidth())
        Row {
            Checkbox(checked = ep.isDubbed, onCheckedChange = { onChange(ep.copy(isDubbed = it)) }); Text("DUB", color = Color.White)
            Checkbox(checked = ep.isSubtitled, onCheckedChange = { onChange(ep.copy(isSubtitled = it)) }); Text("LEG", color = Color.White)
        }
    }
}
