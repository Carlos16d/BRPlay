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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import com.example.mynative.brplay.data.ThemeMode
import com.example.mynative.brplay.ui.components.ApplePillSlider
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import com.example.mynative.brplay.ui.theme.RedNetflix

@Composable
fun ProfileScreen(
    profile: Profile?,
    profiles: List<Profile>,
    recent: List<Movie>,
    themeMode: ThemeMode = ThemeMode.BLACK,
    glassOpacity: Int = 26,
    onChangeTheme: (ThemeMode) -> Unit = {},
    onChangeGlassOpacity: (Int) -> Unit = {},
    onSwitch: () -> Unit,
    onLogout: () -> Unit,
    onOpen: (Movie) -> Unit,
    onAdmin: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var settingsOpen by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 136.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding(),
    ) {
        // Minimal centered Apple/Netflix Profile Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 30.dp, bottom = 22.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (profile != null) {
                    AvatarTile(
                        avatar = profile.avatar,
                        colorIndex = profile.colorIndex,
                        name = profile.name,
                        size = 104,
                        borderWhite = true,
                        onClick = { settingsOpen = true },
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    profile?.name ?: "Visitante",
                    color = palette.textHigh,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.card)
                        .border(0.8.dp, palette.divider, CircleShape)
                        .clickable { settingsOpen = true }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Settings, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Text("Configurações", color = palette.textHigh, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Quick 3-theme switcher right on the profile for instant preview!
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text("Aparência", color = palette.textMid, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
                ThemePickerRow(selected = themeMode, onSelect = onChangeTheme)
            }
        }

        item { Spacer(Modifier.height(22.dp)) }

        item {
            Text(
                "Assistidos recentemente",
                color = palette.textHigh,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        if (recent.isEmpty()) {
            item {
                Text(
                    "Nenhum título recente ainda.",
                    color = palette.textMid,
                    fontSize = 14.5.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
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

        item { Spacer(Modifier.height(26.dp)) }

        // Clean single-group Apple Settings list
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.card)
                    .border(0.75.dp, palette.divider, RoundedCornerShape(22.dp)),
            ) {
                ProfileRow(
                    icon = Icons.Filled.Settings,
                    label = "Configurações e Painel Admin",
                    tint = palette.accent,
                    onClick = { settingsOpen = true },
                )
                Box(Modifier.fillMaxWidth().padding(start = 56.dp).height(0.7.dp).background(palette.divider))
                ProfileRow(
                    icon = Icons.Filled.Group,
                    label = "Trocar Perfil (${profiles.size})",
                    tint = palette.accent,
                    onClick = onSwitch,
                )
                Box(Modifier.fillMaxWidth().padding(start = 56.dp).height(0.7.dp).background(palette.divider))
                ProfileRow(
                    icon = Icons.Filled.Logout,
                    label = "Sair da conta",
                    tint = RedNetflix,
                    danger = true,
                    onClick = onLogout,
                )
            }
        }
    }

    // Full Settings Sheet (Themes + Liquid Glass + Painel Admin)
    if (settingsOpen) {
        ModalBottomSheet(
            onDismissRequest = { settingsOpen = false },
            sheetState = rememberModalBottomSheetState(true),
            containerColor = palette.surface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 6.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Configurações", color = palette.textHigh, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)

                // Theme section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Palette, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("Tema do App", color = palette.textHigh, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    }
                    ThemePickerRow(selected = themeMode, onSelect = onChangeTheme)
                }

                // Liquid Glass live slider
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.card)
                        .border(0.7.dp, palette.divider, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Liquid Glass", color = palette.textHigh, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            when {
                                glassOpacity < 30 -> "Cristalino"
                                glassOpacity > 68 -> "Fosco"
                                else -> "Equilibrado"
                            },
                            color = palette.accent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    ApplePillSlider(
                        value = glassOpacity.toFloat(),
                        onValueChange = { onChangeGlassOpacity(it.toInt()) },
                        valueRange = 0f..100f,
                    )
                    Text(
                        "Controla o desfoque e a refração da barra flutuante em tempo real.",
                        color = palette.textMid,
                        fontSize = 12.5.sp,
                    )
                }

                // Admin Panel entry point inside Settings (as requested!)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.accent.copy(alpha = 0.14f))
                        .border(0.9.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .clickable {
                            settingsOpen = false
                            onAdmin()
                        }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, null, tint = palette.accent, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Painel Admin", color = palette.textHigh, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Banner, páginas, carrosséis e TMDB", color = palette.textMid, fontSize = 12.5.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = palette.accent)
                }
            }
        }
    }
}

@Composable
private fun ThemePickerRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ThemeMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val swatch = when (mode) {
                ThemeMode.BLACK -> Color(0xFF000000)
                ThemeMode.LIGHT -> Color(0xFFF5F5F7)
                ThemeMode.MIDNIGHT -> Color(0xFF061126)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.card)
                    .border(
                        width = if (isSelected) 1.8.dp else 0.7.dp,
                        color = if (isSelected) palette.accent else palette.divider,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable { onSelect(mode) }
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(1.dp, if (mode == ThemeMode.LIGHT) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Filled.Check,
                            null,
                            tint = if (mode == ThemeMode.LIGHT) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    mode.label,
                    color = if (isSelected) palette.accent else palette.textHigh,
                    fontSize = 12.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ProfileRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Text(
            label,
            color = if (danger) RedNetflix else palette.textHigh,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.Filled.ChevronRight, null, tint = palette.textLow)
    }
}
