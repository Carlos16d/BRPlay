@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.mynative.brplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.ui.components.GlassSurface
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.theme.RedNetflix
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

@Composable
fun ProfileScreen(
    profile: Profile?,
    profiles: List<Profile>,
    recent: List<Movie>,
    glassOpacity: Int = 38,
    onChangeGlassOpacity: (Int) -> Unit = {},
    onSwitch: () -> Unit,
    onLogout: () -> Unit,
    onOpen: (Movie) -> Unit,
    onAdmin: () -> Unit,
) {
    var optionsOpen by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 120.dp),
        modifier = Modifier.fillMaxSize().background(Color.Black).statusBarsPadding(),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (profile != null) {
                    AvatarTile(
                        avatar = profile.avatar,
                        colorIndex = profile.colorIndex,
                        name = profile.name,
                        size = 86,
                        borderWhite = true,
                        onClick = { optionsOpen = true },
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        profile?.name ?: "Visitante",
                        color = TextHigh,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Row(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clickable { optionsOpen = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Settings, null, tint = TextMid, modifier = Modifier.size(18.dp))
                        Text("Configurações e Liquid Glass", color = TextMid, fontSize = 14.5.sp)
                    }
                }
            }
        }

        item {
            Text(
                "Assistidos recentemente",
                color = TextHigh,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
        if (recent.isEmpty()) {
            item {
                Text(
                    "Nenhum título recente ainda.",
                    color = TextMid,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        } else {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                ) {
                    items(recent) { MovieCard(it, onClick = { onOpen(it) }) }
                }
            }
        }

        item { Spacer(Modifier.height(22.dp)) }

        item {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clickable(onClick = onAdmin),
                shape = RoundedCornerShape(18.dp),
                glassOpacity = glassOpacity,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, null, tint = Color(0xFF2997FF), modifier = Modifier.size(22.dp))
                    Text("Painel Admin", modifier = Modifier.weight(1f), color = TextHigh, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Icon(Icons.Filled.ChevronRight, null, tint = TextMid)
                }
            }
        }

        item {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clickable(onClick = onSwitch),
                shape = RoundedCornerShape(18.dp),
                glassOpacity = glassOpacity,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.Group, null, tint = Color(0xFF2997FF), modifier = Modifier.size(22.dp))
                    Text("Gerenciar Perfis (${profiles.size})", modifier = Modifier.weight(1f), color = TextHigh, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Icon(Icons.Filled.ChevronRight, null, tint = TextMid)
                }
            }
        }

        item {
            Spacer(Modifier.height(10.dp))
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                shape = RoundedCornerShape(20.dp),
                glassOpacity = glassOpacity,
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Liquid Glass", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            when {
                                glassOpacity < 35 -> "Transparente"
                                glassOpacity > 70 -> "Opaco"
                                else -> "Equilibrado"
                            },
                            color = TextMid,
                            fontSize = 13.5.sp,
                        )
                    }
                    Slider(
                        value = glassOpacity.toFloat(),
                        onValueChange = { onChangeGlassOpacity(it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF0A84FF),
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                        ),
                    )
                    Text(
                        "Ajuste a transparência da barra flutuante e dos painéis de vidro em tempo real.",
                        color = TextMid,
                        fontSize = 12.5.sp,
                    )
                }
            }
        }
    }

    if (optionsOpen) {
        ModalBottomSheet(
            onDismissRequest = { optionsOpen = false },
            sheetState = rememberModalBottomSheetState(true),
            containerColor = Color(0xFF141418),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Opções do Perfil", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                SheetActionRow(Icons.Filled.AdminPanelSettings, "Painel Admin", Color(0xFF2997FF)) {
                    optionsOpen = false
                    onAdmin()
                }
                SheetActionRow(Icons.Filled.Group, "Trocar Perfil", Color(0xFF2997FF)) {
                    optionsOpen = false
                    onSwitch()
                }
                SheetActionRow(Icons.Filled.Logout, "Sair", RedNetflix, danger = true) {
                    optionsOpen = false
                    onLogout()
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (danger) RedNetflix.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f))
            .border(
                0.7.dp,
                if (danger) RedNetflix.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(21.dp))
        Text(label, color = if (danger) Color(0xFFFF453A) else Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
