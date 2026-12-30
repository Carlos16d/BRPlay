@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.mynative.brplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.AvatarCatalog
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.ui.theme.RedNetflix
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

private val avatarColors = listOf(Color(0xFF1B81E6), Color(0xFFE50914), Color(0xFF2B9D47), Color(0xFFE67E22))

@Composable
fun AvatarTile(avatar: String, colorIndex: Int, name: String, size: Int = 96, onClick: (() -> Unit)? = null) {
    val bg = avatarColors[colorIndex % avatarColors.size]
    Box(
        Modifier
            .width(size.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(enabled = onClick != null, onClick = { onClick?.invoke() }),
        contentAlignment = Alignment.Center,
    ) {
        if (avatar.startsWith("http") || avatar.startsWith("file:///android_asset/") || avatar.endsWith(".webp") || avatar.endsWith(".png") || avatar.endsWith(".jpg")) {
            AsyncImage(model = avatar, contentDescription = name, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        } else {
            Text(avatar, fontSize = (size * 0.42).sp)
        }
    }
}

@Composable
fun LoginScreen(onLogin: () -> Unit) {
    var email by remember { mutableStateOf("user@brplay.com") }
    var pass by remember { mutableStateOf("123456") }
    Column(
        Modifier.fillMaxSize().background(Color.Black).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("BRPlay", color = RedNetflix, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
        Text("Entre para continuar assistindo", color = TextMid, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it }, label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = pass, onValueChange = { pass = it }, label = { Text("Senha") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { if (email.isNotBlank() && pass.length >= 4) onLogin() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RedNetflix),
        ) { Text("Entrar", fontWeight = FontWeight.Bold, color = Color.White) }
        Spacer(Modifier.height(14.dp))
        Text("Criar Conta", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onLogin))
        Spacer(Modifier.height(8.dp))
        Text("Esqueceu a senha?", color = TextMid, fontSize = 13.sp)
    }
}

@Composable
fun ProfilesScreen(
    profiles: List<Profile>,
    onPick: (Profile) -> Unit,
    onCreate: () -> Unit,
    onNewAvatar: (String) -> Unit,
    onManage: () -> Unit,
) {
    var picker by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Color.Black).padding(20.dp).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Quem está assistindo?", color = TextHigh, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            IconButton(onClick = onManage) { Icon(Icons.Filled.Settings, "Gerenciar", tint = Color.White) }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(top = 28.dp),
        ) {
            items(profiles, key = { it.id }) { p ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarTile(p.avatar, p.colorIndex, p.name) { onPick(p) }
                    Text(p.name, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.08f))
                            .clickable { picker = true },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Add, "Criar", tint = Color.White, modifier = Modifier.size(34.dp)) }
                    Text("Novo", color = TextMid, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }

    if (picker) {
        ModalBottomSheet(onDismissRequest = { picker = false }, sheetState = rememberModalBottomSheetState(true), containerColor = Color(0xFF15151B)) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.height(520.dp).padding(horizontal = 18.dp),
            ) {
                items(AvatarCatalog.avatars, key = { it.order }) { avatar ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AvatarTile(avatar.assetUri, avatar.order % 4, avatar.name, size = 76) {
                            onNewAvatar(avatar.assetUri)
                            picker = false
                        }
                        Text(avatar.name, color = Color.White, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}
