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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mynative.brplay.data.AvatarCatalog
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
    onSelectProfile: (Profile) -> Unit = {},
    onCreateProfile: (String, String) -> Unit = { _, _ -> },
    onUpdateProfile: (Profile) -> Unit = {},
    onDeleteProfile: (Long) -> Unit = {},
    onSwitch: () -> Unit,
    onLogout: () -> Unit,
    onOpen: (Movie) -> Unit,
    onAdmin: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var settingsOpen by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<Profile?>(null) }
    var contextMenuProfile by remember { mutableStateOf<Profile?>(null) }
    var creatingNew by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 136.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding(),
    ) {
        // Modern centered Netflix/Apple profile hero with direct avatar edit badge
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 26.dp, bottom = 18.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (profile != null) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AvatarTile(
                            avatar = profile.avatar,
                            colorIndex = profile.colorIndex,
                            name = profile.name,
                            size = 104,
                            borderWhite = true,
                            onClick = { editingProfile = profile },
                        )
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                                .border(2.dp, palette.bg, CircleShape)
                                .clickable { editingProfile = profile },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Edit, "Editar avatar", tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    profile?.name ?: "Visitante",
                    color = palette.textHigh,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accent)
                            .clickable { if (profile != null) editingProfile = profile }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Edit, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Editar perfil", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.card)
                            .border(0.8.dp, palette.divider, CircleShape)
                            .clickable { settingsOpen = true }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Settings, null, tint = palette.textHigh, modifier = Modifier.size(17.dp))
                        Text("Configurações", color = palette.textHigh, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Quick Profiles row (switch, edit/delete, or add a profile with avatar face!)
        item {
            Column(Modifier.padding(top = 6.dp, bottom = 14.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Perfis", color = palette.textHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Gerenciar",
                        color = palette.accent,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onSwitch),
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                ) {
                    items(profiles, key = { it.id }) { p ->
                        val isCurrent = p.id == profile?.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(68.dp),
                        ) {
                            AvatarTile(
                                avatar = p.avatar,
                                colorIndex = p.colorIndex,
                                name = p.name,
                                size = 62,
                                borderWhite = isCurrent,
                                onLongClick = { contextMenuProfile = p },
                                onClick = {
                                    if (isCurrent) editingProfile = p else onSelectProfile(p)
                                },
                            )
                            Text(
                                p.name,
                                color = if (isCurrent) palette.accent else palette.textMid,
                                fontSize = 12.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 5.dp),
                            )
                        }
                    }
                    if (profiles.size < 5) {
                        item {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(68.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.card)
                                        .border(0.9.dp, palette.divider, RoundedCornerShape(14.dp))
                                        .clickable { creatingNew = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Add, "Novo", tint = palette.textHigh, modifier = Modifier.size(26.dp))
                                }
                                Text(
                                    "Novo",
                                    color = palette.textMid,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 5.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Theme preview swatches right on the Profile screen
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text("Aparência", color = palette.textHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
                ThemePickerRow(selected = themeMode, onSelect = onChangeTheme)
            }
        }

        item { Spacer(Modifier.height(18.dp)) }

        item {
            Text(
                "Assistidos recentemente",
                color = palette.textHigh,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        if (recent.isEmpty()) {
            item {
                Text(
                    "Nenhum título recente ainda.",
                    color = palette.textMid,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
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

        item { Spacer(Modifier.height(24.dp)) }

        // Single clean grouped action card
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
                    label = "Trocar ou excluir perfis (${profiles.size})",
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

    contextMenuProfile?.let { target ->
        ProfileContextMenuSheet(
            profile = target,
            canDelete = profiles.size > 1,
            onEdit = { editingProfile = target },
            onChangeAvatar = { editingProfile = target },
            onDelete = { onDeleteProfile(target.id) },
            onDismiss = { contextMenuProfile = null },
        )
    }

    editingProfile?.let { target ->
        ProfileEditorSheet(
            profile = target,
            canDelete = profiles.size > 1,
            onSave = onUpdateProfile,
            onDelete = onDeleteProfile,
            onDismiss = { editingProfile = null },
        )
    }

    if (creatingNew) {
        val nextId = (profiles.maxOfOrNull { it.id } ?: 0L) + 1L
        val draft = Profile(
            id = nextId,
            name = "Perfil $nextId",
            avatar = AvatarCatalog.avatars.firstOrNull()?.assetUri ?: "🍿",
            colorIndex = (nextId % 4).toInt(),
        )
        ProfileEditorSheet(
            profile = draft,
            canDelete = false,
            onSave = { created -> onCreateProfile(created.name, created.avatar) },
            onDelete = {},
            onDismiss = { creatingNew = false },
        )
    }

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

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Palette, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("Tema do App", color = palette.textHigh, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    }
                    ThemePickerRow(selected = themeMode, onSelect = onChangeTheme)
                }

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
            val swatchBg = when (mode) {
                ThemeMode.BLACK -> Color(0xFF000000)
                ThemeMode.LIGHT -> Color(0xFFF4F5F8)
                ThemeMode.MIDNIGHT -> Color(0xFF040914)
            }
            val swatchCard = when (mode) {
                ThemeMode.BLACK -> Color(0xFF1D1D24)
                ThemeMode.LIGHT -> Color(0xFFFFFFFF)
                ThemeMode.MIDNIGHT -> Color(0xFF10213D)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.card)
                    .border(
                        width = if (isSelected) 2.dp else 0.75.dp,
                        color = if (isSelected) palette.accent else palette.divider,
                        shape = RoundedCornerShape(18.dp),
                    )
                    .clickable { onSelect(mode) }
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Mini UI preview card
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(swatchBg)
                        .border(0.6.dp, if (mode == ThemeMode.LIGHT) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                        .padding(6.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.62f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(swatchCard)
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.75f)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(if (mode == ThemeMode.LIGHT) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.24f))
                    )
                    if (isSelected) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                    }
                }
                Text(
                    mode.label,
                    color = if (isSelected) palette.accent else palette.textHigh,
                    fontSize = 12.sp,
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
