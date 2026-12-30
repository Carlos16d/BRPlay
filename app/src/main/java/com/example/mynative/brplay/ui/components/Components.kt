package com.example.mynative.brplay.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.ui.theme.BlueAccent
import com.example.mynative.brplay.ui.theme.SurfaceDark
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

enum class DockTab(val label: String) { Home("Início"), News("Novidades"), Search("Buscar"), Profile("Perfil") }

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.12f), shape),
        shape = shape,
        color = Color.White.copy(alpha = 0.075f),
        content = content,
    )
}

@Composable
fun DockBar(
    active: DockTab,
    onChange: (DockTab) -> Unit,
    icons: Map<DockTab, ImageVector>,
    modifier: Modifier = Modifier,
) {
    val tabs = DockTab.entries
    GlassSurface(
        modifier = modifier
            .padding(horizontal = 12.dp)
            .height(66.dp),
        shape = RoundedCornerShape(32.dp),
    ) {
        Row(
            Modifier.fillMaxSize().padding(5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = tab == active
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) BlueAccent.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable { onChange(tab) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(
                        icons[tab]!!,
                        contentDescription = tab.label,
                        tint = if (selected) BlueAccent else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(23.dp),
                    )
                    Text(
                        tab.label,
                        color = if (selected) BlueAccent else Color.White.copy(alpha = 0.72f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun Badge(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(5.dp))
            .background(color)
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
    ) {
        Text(text, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MovieCard(movie: Movie, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.width(138.dp).clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.667f)
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceDark),
        ) {
            if (movie.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = movie.imageUrl,
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(movie.title.take(18), color = TextMid, fontSize = 12.sp)
                }
            }
            Row(
                Modifier.align(Alignment.BottomStart).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (movie.resolution.isNotBlank()) Badge(movie.resolution.uppercase(), Color(0xFF2563C8))
                if (movie.isDubbed) Badge("DUB", Color(0xFFE67E22))
                if (movie.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                if (movie.isNew) Badge("NOVO", Color(0xFFE50914))
            }
        }
        Text(
            movie.title,
            color = TextHigh,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, onMore: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = TextHigh, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        if (onMore != null) Text("›", color = Color.White.copy(alpha = 0.4f), fontSize = 22.sp, modifier = Modifier.clickable(onClick = onMore))
    }
}
