@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.AvatarCatalog
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import com.example.mynative.brplay.ui.theme.RedNetflix
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val avatarColors = listOf(
    Color(0xFF0A84FF),
    Color(0xFFE50914),
    Color(0xFF30D158),
    Color(0xFFFF9F0A),
)

@Composable
fun AvatarTile(
    avatar: String,
    colorIndex: Int,
    name: String,
    size: Int = 96,
    borderWhite: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val palette = LocalBrPlayPalette.current
    val bg = avatarColors[colorIndex.coerceAtLeast(0) % avatarColors.size]
    val shape = RoundedCornerShape((size * 0.22f).dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && (onClick != null || onLongClick != null)) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "avatarScale",
    )

    Box(
        Modifier
            .size(size.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (borderWhite) 16.dp else 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.45f),
            )
            .clip(shape)
            .background(bg)
            .then(
                if (borderWhite) {
                    Modifier.border(
                        width = 2.4.dp,
                        color = if (palette.isLight) palette.accent else Color.White.copy(alpha = 0.95f),
                        shape = shape,
                    )
                } else {
                    Modifier.border(0.9.dp, palette.divider, shape)
                }
            )
            .combinedClickable(
                enabled = onClick != null || onLongClick != null,
                interactionSource = interaction,
                indication = null,
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (avatar.startsWith("http") ||
            avatar.startsWith("file:///android_asset/") ||
            avatar.endsWith(".webp") ||
            avatar.endsWith(".png") ||
            avatar.endsWith(".jpg")
        ) {
            AsyncImage(
                model = avatar,
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(avatar, fontSize = (size * 0.44f).sp)
        }
    }
}

@Composable
fun LoginScreen(onLogin: () -> Unit) {
    val palette = LocalBrPlayPalette.current
    var email by remember { mutableStateOf("user@brplay.com") }
    var pass by remember { mutableStateOf("123456") }

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            RedNetflix.copy(alpha = if (palette.isLight) 0.10f else 0.20f),
                            Color.Transparent,
                        ),
                        radius = 780f,
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("N", color = RedNetflix, fontSize = 72.sp, fontWeight = FontWeight.Black)
            Text(
                "BRPlay",
                color = palette.textHigh,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
            )
            Text(
                "Entre para continuar assistindo",
                color = palette.textMid,
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(28.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.divider,
                    focusedContainerColor = palette.inputBg,
                    unfocusedContainerColor = palette.inputBg,
                    focusedTextColor = palette.textHigh,
                    unfocusedTextColor = palette.textHigh,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.textMid,
                ),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = pass,
                onValueChange = { pass = it },
                label = { Text("Senha") },
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.divider,
                    focusedContainerColor = palette.inputBg,
                    unfocusedContainerColor = palette.inputBg,
                    focusedTextColor = palette.textHigh,
                    unfocusedTextColor = palette.textHigh,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.textMid,
                ),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { if (email.isNotBlank() && pass.length >= 4) onLogin() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedNetflix),
            ) {
                Text("Entrar", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Criar Conta",
                color = palette.textHigh,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.clickable(onClick = onLogin),
            )
        }
    }
}

/**
 * Reusable Profile Editor Modal Sheet:
 * - Rename profile
 * - Choose ANY avatar face from AvatarCatalog
 * - Save changes OR delete profile (keeps at least 1 profile)
 */
@Composable
fun ProfileEditorSheet(
    profile: Profile,
    canDelete: Boolean,
    onSave: (Profile) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var name by remember(profile.id) { mutableStateOf(profile.name) }
    var selectedAvatar by remember(profile.id) { mutableStateOf(profile.avatar) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Editar Perfil", color = palette.textHigh, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)

            AvatarTile(
                avatar = selectedAvatar,
                colorIndex = profile.colorIndex,
                name = name,
                size = 92,
                borderWhite = true,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome do perfil") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.divider,
                    focusedContainerColor = palette.inputBg,
                    unfocusedContainerColor = palette.inputBg,
                    focusedTextColor = palette.textHigh,
                    unfocusedTextColor = palette.textHigh,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.textMid,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                "Escolha o rosto do avatar",
                color = palette.textMid,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start),
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(260.dp),
            ) {
                items(AvatarCatalog.avatars, key = { it.order }) { avatar ->
                    val active = selectedAvatar == avatar.assetUri
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AvatarTile(
                            avatar = avatar.assetUri,
                            colorIndex = avatar.order % 4,
                            name = avatar.name,
                            size = 64,
                            borderWhite = active,
                            onClick = { selectedAvatar = avatar.assetUri },
                        )
                        Text(
                            avatar.name,
                            color = if (active) palette.accent else palette.textMid,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (canDelete) {
                    Button(
                        onClick = {
                            onDelete(profile.id)
                            onDismiss()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF453A).copy(alpha = 0.16f)),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Filled.Delete, null, tint = Color(0xFFFF453A), modifier = Modifier.size(18.dp))
                        Text("Excluir", color = Color(0xFFFF453A), fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Button(
                    onClick = {
                        val updated = profile.copy(
                            name = name.trim().ifBlank { profile.name },
                            avatar = selectedAvatar,
                        )
                        onSave(updated)
                        onDismiss()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.weight(1.4f).height(48.dp),
                ) {
                    Text("Salvar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

/**
 * Animated iOS/Netflix Peek & Pop floating context menu opened on LONG-PRESS (hold) of any profile tile.
 * - Fullscreen dimmed glass veil
 * - Selected avatar pops forward with spring overshoot & soft glow
 * - Floating glass action menu staggers in smoothly underneath with Editar / Trocar avatar / Excluir
 */
@Composable
fun ProfileContextMenuSheet(
    profile: Profile,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onChangeAvatar: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var show by remember { mutableStateOf(false) }
    val bgAlpha by animateFloatAsState(
        targetValue = if (show) 1f else 0f,
        animationSpec = tween(210),
        label = "ctxBgAlpha",
    )
    LaunchedEffect(Unit) { show = true }

    val dismissWithAnim: (() -> Unit) -> Unit = { after ->
        onDismiss()
        after()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (palette.isLight) Color(0xD8F2F4F8).copy(alpha = bgAlpha * 0.88f)
                else Color.Black.copy(alpha = bgAlpha * 0.80f)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* absorb */ },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AnimatedVisibility(
                visible = show,
                enter = fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.72f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 380f),
                ),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.82f),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.shadow(
                            elevation = 28.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = RedNetflix.copy(alpha = 0.35f),
                            spotColor = Color.Black.copy(alpha = 0.65f),
                        ),
                    ) {
                        AvatarTile(
                            avatar = profile.avatar,
                            colorIndex = profile.colorIndex,
                            name = profile.name,
                            size = 132,
                            borderWhite = true,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        profile.name,
                        color = palette.textHigh,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.4).sp,
                    )
                }
            }

            AnimatedVisibility(
                visible = show,
                enter = fadeIn(tween(220, delayMillis = 60)) +
                    slideInVertically(
                        initialOffsetY = { 48 },
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                    ) +
                    scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.74f, stiffness = 380f)),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.92f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = Color.Black.copy(alpha = 0.45f),
                            spotColor = Color.Black.copy(alpha = 0.65f),
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (palette.isLight) Color(0xF6FFFFFF)
                            else Color(0xE81A1B22)
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.verticalGradient(
                                if (palette.isLight) listOf(Color.White, Color.Black.copy(alpha = 0.10f))
                                else listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.08f))
                            ),
                            shape = RoundedCornerShape(24.dp),
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProfileMenuActionRow(
                        icon = Icons.Filled.Edit,
                        label = "Editar perfil",
                        tint = palette.accent,
                        onClick = { dismissWithAnim(onEdit) },
                    )
                    ProfileMenuActionRow(
                        icon = Icons.Filled.Face,
                        label = "Trocar avatar",
                        tint = Color(0xFFFFA056),
                        onClick = { dismissWithAnim(onChangeAvatar) },
                    )
                    if (canDelete) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .height(0.6.dp)
                                .background(palette.divider),
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Filled.Delete,
                            label = "Excluir perfil",
                            tint = Color(0xFFFF453A),
                            danger = true,
                            onClick = { dismissWithAnim(onDelete) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Animated glass delete confirmation dialog so deleting a profile feels deliberate and alive.
 */
@Composable
fun ProfileDeleteConfirmOverlay(
    profile: Profile,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (show) 0.72f else 0f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = show,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.80f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 400f),
            ),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.84f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .shadow(28.dp, RoundedCornerShape(26.dp))
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (palette.isLight) Color.White else Color(0xF01B1C24))
                    .border(
                        0.9.dp,
                        if (palette.isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.22f),
                        RoundedCornerShape(26.dp),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { /* absorb */ }
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AvatarTile(
                    avatar = profile.avatar,
                    colorIndex = profile.colorIndex,
                    name = profile.name,
                    size = 76,
                    borderWhite = true,
                )
                Text(
                    "Excluir \"${profile.name}\"?",
                    color = palette.textHigh,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Este perfil e seu histórico serão removidos permanentemente.",
                    color = palette.textMid,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(palette.card)
                            .border(0.9.dp, palette.divider, CircleShape)
                            .clickable(onClick = onCancel),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Cancelar", color = palette.textHigh, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF453A))
                            .clickable(onClick = onConfirm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Excluir", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMenuActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "ctxRowScale",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(if (danger) Color(0xFFFF453A).copy(alpha = 0.14f) else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Text(
            label,
            color = if (danger) Color(0xFFFF453A) else palette.textHigh,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Clean authentic Netflix profile selector:
 * - Tap a profile -> seamless shared-element flight straight into the bottom dock Perfil avatar
 * - Long-press (hold) a profile -> animated liquid-glass menu (Editar / Trocar avatar / Excluir)
 * - Top bar "Editar" toggles inline edit mode
 */
@Composable
fun ProfilesScreen(
    profiles: List<Profile>,
    glassOpacity: Int = 26,
    onPick: (Profile) -> Unit,
    onPickWithOrigin: ((Profile, Offset, Float) -> Unit)? = null,
    onNewProfile: (String, String) -> Unit,
    onUpdateProfile: (Profile) -> Unit,
    onDeleteProfile: (Long) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val haptics = LocalHapticFeedback.current
    var editMode by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<Profile?>(null) }
    var contextMenuProfile by remember { mutableStateOf<Profile?>(null) }
    var pendingDeleteProfile by remember { mutableStateOf<Profile?>(null) }
    var deletingId by remember { mutableStateOf<Long?>(null) }
    var creatingNew by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    // Continuous gentle iOS/Netflix jiggle wobble while in Edit Mode
    val jiggleTransition = rememberInfiniteTransition(label = "profileJiggle")
    val jiggleAngle by jiggleTransition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(145, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "jiggleAngle",
    )

    val tileCenters = remember { mutableStateMapOf<Long, Offset>() }
    var launchingProfile by remember { mutableStateOf<Profile?>(null) }
    var launchPhase by remember { mutableIntStateOf(0) } // 0=idle, 1=center+spin, 2=enter

    val animX = remember { Animatable(0f) }
    val animY = remember { Animatable(0f) }
    val animScale = remember { Animatable(1f) }
    val animAlpha = remember { Animatable(1f) }
    val dimAlpha = remember { Animatable(0f) }

    val othersAlpha by animateFloatAsState(
        targetValue = if (launchingProfile != null) 0f else 1f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "othersFade",
    )
    val othersScale by animateFloatAsState(
        targetValue = if (launchingProfile != null) 0.1f else 1f,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "othersScale",
    )

    val triggerAnimatedDelete: (Long) -> Unit = { id ->
        if (deletingId == null && profiles.size > 1) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            deletingId = id
            scope.launch {
                delay(320)
                onDeleteProfile(id)
                deletingId = null
            }
        }
    }

    LaunchedEffect(Unit) { visible = true }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        val rootWidthPx = with(density) { maxWidth.toPx() }
        val rootHeightPx = with(density) { maxHeight.toPx() }
        val baseSizeDp = 118
        val baseSizePx = with(density) { baseSizeDp.dp.toPx() }

        fun triggerNetflixLaunch(profile: Profile) {
            if (launchingProfile != null) return
            val origin = tileCenters[profile.id] ?: Offset(rootWidthPx / 2f, rootHeightPx / 2f)
            if (onPickWithOrigin != null) {
                // Delegate directly to root-level shared overlay so the avatar NEVER disappears & pops up anew!
                onPickWithOrigin(profile, origin, baseSizePx)
                return
            }
            launchingProfile = profile
            launchPhase = 1
            scope.launch {
                animX.snapTo(origin.x)
                animY.snapTo(origin.y)
                animScale.snapTo(1f)
                animAlpha.snapTo(1f)
                dimAlpha.snapTo(0f)

                val centerX = rootWidthPx / 2f
                val centerY = rootHeightPx / 2f - with(density) { 18.dp.toPx() }

                // Phase 1 (Netflix pop, matching index_app_79cb709b.html):
                // Other profiles shrink & vanish while selected avatar pops to 1.5x and slides smoothly toward center!
                launch { dimAlpha.animateTo(1f, tween(240)) }
                launch { animX.animateTo(centerX, spring(dampingRatio = 0.78f, stiffness = 280f)) }
                launch { animY.animateTo(centerY, spring(dampingRatio = 0.78f, stiffness = 280f)) }
                animScale.animateTo(1.50f, spring(dampingRatio = 0.70f, stiffness = 320f))

                // Brief crisp hold with minimalist spinner underneath (zero clutter on the avatar face)
                delay(320)

                // Phase 2: Swoop smoothly down into the square Perfil avatar slot of the bottom floating dock!
                launchPhase = 2
                val dockBarWidth = (rootWidthPx * 0.76f).coerceAtMost(with(density) { 282.dp.toPx() })
                val dockLeft = (rootWidthPx - dockBarWidth) / 2f
                val targetX = dockLeft + dockBarWidth * 0.875f
                val targetY = rootHeightPx - with(density) { 47.5.dp.toPx() }
                val targetScale = (with(density) { 31.dp.toPx() } / baseSizePx).coerceIn(0.22f, 0.34f)

                launch { animX.animateTo(targetX, tween(520, easing = FastOutSlowInEasing)) }
                launch { animY.animateTo(targetY, tween(520, easing = FastOutSlowInEasing)) }
                launch { animScale.animateTo(targetScale, tween(520, easing = FastOutSlowInEasing)) }
                launch { dimAlpha.animateTo(0f, tween(420, easing = LinearEasing)) }
                delay(360)
                animAlpha.animateTo(0f, tween(160))

                onPick(profile)
            }
        }

        // Top Bar with centered BRPlay & right "Editar" / "Concluir"
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .graphicsLayer { alpha = othersAlpha },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.size(64.dp))
            Text(
                "BRPlay",
                color = RedNetflix,
                fontSize = 25.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.6).sp,
            )
            Box(
                Modifier
                    .clip(CircleShape)
                    .clickable { editMode = !editMode }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    if (editMode) "Concluir" else "Editar",
                    color = if (editMode) palette.accent else palette.textHigh,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Centered Profile Grid
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    alpha = othersAlpha
                    scaleX = othersScale
                    scaleY = othersScale
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                if (editMode) "Gerenciar Perfis" else "Quem está assistindo?",
                color = palette.textHigh,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                if (editMode) "Toque em um perfil para editar nome, avatar ou excluir"
                else "Segure um perfil para editar, trocar avatar ou excluir",
                color = palette.textMid,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
            Spacer(Modifier.height(34.dp))

            val chunks = profiles.chunked(2)
            Column(
                verticalArrangement = Arrangement.spacedBy(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                chunks.forEachIndexed { rowIdx, rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rowItems.forEachIndexed { colIdx, p ->
                            val idx = rowIdx * 2 + colIdx
                            val isDeleting = deletingId == p.id
                            val deleteScale by animateFloatAsState(
                                targetValue = if (isDeleting) 0.18f else 1f,
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                label = "delScale_${p.id}",
                            )
                            val deleteAlpha by animateFloatAsState(
                                targetValue = if (isDeleting) 0f else 1f,
                                animationSpec = tween(260),
                                label = "delAlpha_${p.id}",
                            )
                            val deleteSpin by animateFloatAsState(
                                targetValue = if (isDeleting) -18f else 0f,
                                animationSpec = tween(300),
                                label = "delSpin_${p.id}",
                            )
                            val wobbleDeg = if (editMode && !isDeleting) {
                                if (idx % 2 == 0) jiggleAngle else -jiggleAngle
                            } else {
                                0f
                            }

                            AnimatedVisibility(
                                visible = visible,
                                enter = fadeIn(tween(300, delayMillis = idx * 65)) +
                                    scaleIn(
                                        initialScale = 0.84f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
                                    ),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = deleteScale
                                            scaleY = deleteScale
                                            alpha = deleteAlpha
                                            rotationZ = wobbleDeg + deleteSpin
                                        }
                                        .onGloballyPositioned { coords ->
                                            val pos = coords.positionInRoot()
                                            tileCenters[p.id] = Offset(
                                                pos.x + coords.size.width / 2f,
                                                pos.y + (baseSizePx / 2f),
                                            )
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        AvatarTile(
                                            avatar = p.avatar,
                                            colorIndex = p.colorIndex,
                                            name = p.name,
                                            size = baseSizeDp,
                                            onLongClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                contextMenuProfile = p
                                            },
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (editMode) editingProfile = p
                                                else triggerNetflixLaunch(p)
                                            },
                                        )
                                        if (editMode) {
                                            Box(
                                                Modifier
                                                    .size(baseSizeDp.dp)
                                                    .clip(RoundedCornerShape((baseSizeDp * 0.22f).dp))
                                                    .background(Color.Black.copy(alpha = 0.50f))
                                                    .clickable { editingProfile = p },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    Modifier
                                                        .size(44.dp)
                                                        .clip(CircleShape)
                                                        .border(1.6.dp, Color.White, CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.45f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(Icons.Filled.Edit, "Editar", tint = Color.White, modifier = Modifier.size(21.dp))
                                                }
                                            }
                                            // Crisp animated delete badge in Edit Mode corner
                                            if (profiles.size > 1) {
                                                Box(
                                                    Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 6.dp, y = (-6).dp)
                                                        .size(28.dp)
                                                        .shadow(6.dp, CircleShape)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFFFF453A))
                                                        .border(1.5.dp, Color.White, CircleShape)
                                                        .clickable {
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            pendingDeleteProfile = p
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(Icons.Filled.Delete, "Excluir", tint = Color.White, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        p.name,
                                        color = palette.textHigh,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 10.dp),
                                    )
                                }
                            }
                        }

                        if (rowIdx == chunks.lastIndex && rowItems.size == 1 && profiles.size < 5) {
                            AddProfileTile(size = baseSizeDp) { creatingNew = true }
                        }
                    }
                }

                if (profiles.size < 5 && (profiles.isEmpty() || profiles.size % 2 == 0)) {
                    Spacer(Modifier.height(4.dp))
                    AddProfileTile(size = baseSizeDp) { creatingNew = true }
                }
            }
        }

        // Clean authentic Netflix expand-to-center overlay (minimalist spinner below, NO ring on face!)
        launchingProfile?.let { profile ->
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(palette.bg.copy(alpha = dimAlpha.value)),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = dimAlpha.value }
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    RedNetflix.copy(alpha = if (palette.isLight) 0.08f else 0.16f),
                                    Color.Transparent,
                                ),
                                center = Offset(rootWidthPx / 2f, rootHeightPx / 2f - 40f),
                                radius = rootWidthPx * 0.62f,
                            )
                        ),
                )

                Box(
                    Modifier
                        .offset {
                            IntOffset(
                                (animX.value - baseSizePx / 2f).roundToInt(),
                                (animY.value - baseSizePx / 2f).roundToInt(),
                            )
                        }
                        .size(baseSizeDp.dp)
                        .graphicsLayer {
                            scaleX = animScale.value
                            scaleY = animScale.value
                            alpha = animAlpha.value
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AvatarTile(
                        avatar = profile.avatar,
                        colorIndex = profile.colorIndex,
                        name = profile.name,
                        size = baseSizeDp,
                        borderWhite = true,
                    )
                }

                AnimatedVisibility(
                    visible = launchPhase == 1,
                    enter = fadeIn(tween(220, delayMillis = 120)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 248.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = RedNetflix,
                            trackColor = palette.divider,
                            strokeWidth = 3.2.dp,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }
        }
    }

    contextMenuProfile?.let { target ->
        ProfileContextMenuSheet(
            profile = target,
            canDelete = profiles.size > 1,
            onEdit = { editingProfile = target },
            onChangeAvatar = { editingProfile = target },
            onDelete = { pendingDeleteProfile = target },
            onDismiss = { contextMenuProfile = null },
        )
    }

    pendingDeleteProfile?.let { target ->
        ProfileDeleteConfirmOverlay(
            profile = target,
            onConfirm = {
                pendingDeleteProfile = null
                triggerAnimatedDelete(target.id)
            },
            onCancel = { pendingDeleteProfile = null },
        )
    }

    editingProfile?.let { target ->
        ProfileEditorSheet(
            profile = target,
            canDelete = profiles.size > 1,
            onSave = onUpdateProfile,
            onDelete = { id ->
                editingProfile = null
                profiles.firstOrNull { it.id == id }?.let { pendingDeleteProfile = it }
            },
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
            onSave = { created -> onNewProfile(created.name, created.avatar) },
            onDelete = {},
            onDismiss = { creatingNew = false },
        )
    }
}

@Composable
private fun AddProfileTile(size: Int, onClick: () -> Unit) {
    val palette = LocalBrPlayPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape((size * 0.22f).dp))
                .background(palette.card)
                .border(1.dp, palette.divider, RoundedCornerShape((size * 0.22f).dp))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Add, "Criar", tint = palette.textHigh, modifier = Modifier.size(38.dp))
        }
        Text(
            "Adicionar",
            color = palette.textMid,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}
