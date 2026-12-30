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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.theme.RedNetflix
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

@Composable
fun ProfileScreen(
    profile: Profile?,
    profiles: List<Profile>,
    recent: List<Movie>,
    onSwitch: () -> Unit,
    onLogout: () -> Unit,
    onOpen: (Movie) -> Unit,
    onAdmin: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
        item {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (profile != null) AvatarTile(profile.avatar, profile.colorIndex, profile.name, size = 82)
                Column {
                    Text(profile?.name ?: "Visitante", color = TextHigh, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(profile?.let { if (it.isKidsMode) "Perfil Kids" else "Perfil adulto" } ?: "Entre para sincronizar", color = TextMid, fontSize = 13.sp)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onSwitch, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f))) {
                    Text("Trocar perfil", color = Color.White)
                }
                Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = RedNetflix)) {
                    Icon(Icons.Filled.Logout, null, tint = Color.White)
                    Text("Sair", color = Color.White, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
        item {
            Text("Recentemente assistidos", color = TextHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp))
        }
        if (recent.isEmpty()) {
            item { Text("Nenhum título recente ainda.", color = TextMid, modifier = Modifier.padding(horizontal = 20.dp)) }
        } else {
            item {
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                ) { items(recent) { MovieCard(it, onClick = { onOpen(it) }) } }
            }
        }
        item { Spacer(Modifier.height(18.dp)); Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Minha Lista", modifier = Modifier.weight(1f), color = TextHigh, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Filled.ChevronRight, null, tint = TextMid)
        } }
        item { Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Gerenciar perfis (${profiles.size})", modifier = Modifier.weight(1f), color = TextHigh, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Filled.ChevronRight, null, tint = TextMid)
        } }
        item { Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Painel Admin", modifier = Modifier.weight(1f), color = TextHigh, fontWeight = FontWeight.SemiBold)
            Button(onClick = onAdmin) { Text("Abrir") }
        } }
    }
}
