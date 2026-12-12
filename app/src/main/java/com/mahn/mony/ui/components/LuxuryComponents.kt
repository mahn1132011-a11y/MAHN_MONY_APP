package com.mahn.mony.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mahn.mony.core.theme.BackgroundStyle
import com.mahn.mony.core.theme.CardVisualStyle
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.core.theme.LocalMahnUiConfig
import java.io.File

@Composable
fun LuxuryBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val palette = LocalMahnPalette.current
    val uiConfig = LocalMahnUiConfig.current
    Box(modifier = modifier.fillMaxSize().background(palette.background)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (uiConfig.backgroundStyle) {
                BackgroundStyle.RADIAL_GLOW -> {
                    drawCircle(Brush.radialGradient(listOf(palette.primary.copy(alpha = 0.20f), Color.Transparent), Offset(size.width * 0.2f, size.height * 0.12f), size.width * 0.9f), size.width * 0.9f, Offset(size.width * 0.2f, size.height * 0.12f))
                    drawCircle(Brush.radialGradient(listOf(palette.secondary.copy(alpha = 0.14f), Color.Transparent), Offset(size.width * 0.85f, size.height * 0.85f), size.width * 0.8f), size.width * 0.8f, Offset(size.width * 0.85f, size.height * 0.85f))
                }
                BackgroundStyle.METALLIC_MESH -> {
                    var x = 0f; while (x < size.width) { drawLine(palette.primary.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f); x += 64f }
                    var y = 0f; while (y < size.height) { drawLine(palette.primary.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f); y += 64f }
                }
                BackgroundStyle.STARFIELD -> {
                    for (i in 1..42) {
                        val px = ((i * 197) % 100) / 100f * size.width
                        val py = ((i * 313) % 100) / 100f * size.height
                        drawCircle(palette.accentGlow.copy(alpha = if (i % 2 == 0) 0.35f else 0.18f), if (i % 3 == 0) 2.8f else 1.4f, Offset(px, py))
                    }
                }
                BackgroundStyle.SOLID_CLEAN -> Unit
            }
        }
        content()
    }
}

@Composable
fun LuxuryCard(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable BoxScope.() -> Unit) {
    val palette = LocalMahnPalette.current
    val uiConfig = LocalMahnUiConfig.current
    val shape = RoundedCornerShape(22.dp)
    val cardBrush = when (uiConfig.cardStyle) {
        CardVisualStyle.METALLIC_3D -> Brush.linearGradient(listOf(palette.card, palette.surface.copy(alpha = 0.96f), palette.primary.copy(alpha = 0.12f)))
        CardVisualStyle.GLASSMORPHIC -> Brush.linearGradient(listOf(palette.surface.copy(alpha = 0.68f), palette.card.copy(alpha = 0.52f)))
        CardVisualStyle.LUXURY_BORDERED -> Brush.linearGradient(listOf(palette.surface, palette.card))
        CardVisualStyle.SOFT_ELEVATED -> Brush.linearGradient(listOf(palette.card, palette.card))
    }
    val borderStroke = when (uiConfig.cardStyle) {
        CardVisualStyle.LUXURY_BORDERED -> BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.72f))
        CardVisualStyle.METALLIC_3D -> BorderStroke(1.dp, palette.border)
        CardVisualStyle.GLASSMORPHIC -> BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
        CardVisualStyle.SOFT_ELEVATED -> BorderStroke(0.5.dp, palette.border.copy(alpha = 0.4f))
    }
    val elevation = when (uiConfig.cardStyle) {
        CardVisualStyle.METALLIC_3D -> 12.dp
        CardVisualStyle.SOFT_ELEVATED -> 8.dp
        CardVisualStyle.LUXURY_BORDERED -> 6.dp
        CardVisualStyle.GLASSMORPHIC -> 2.dp
    }
    Surface(modifier = modifier.fillMaxWidth().shadow(elevation, shape, ambientColor = palette.primary), shape = shape, color = Color.Transparent, border = borderStroke) {
        Box(modifier = Modifier.background(cardBrush).padding(padding), content = content)
    }
}

@Composable
fun GoldLuxuryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val palette = LocalMahnPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = palette.card.copy(alpha = 0.5f)),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                if (enabled) Brush.horizontalGradient(listOf(palette.primary, palette.secondary))
                else Brush.horizontalGradient(listOf(palette.card, palette.card))
            ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, color = if (enabled) Color(0xFF0A0A0A) else palette.textSecondary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
    }
}

@Composable
fun AccountAvatarView(avatarPath: String?, size: Dp = 64.dp) {
    val palette = LocalMahnPalette.current
    val hasValidFile = !avatarPath.isNullOrBlank() && File(avatarPath).exists()
    Box(modifier = Modifier.size(size).clip(CircleShape).background(palette.card).border(2.dp, palette.primary, CircleShape), contentAlignment = Alignment.Center) {
        if (hasValidFile) {
            AsyncImage(model = File(avatarPath!!), contentDescription = "صورة الحساب الشخصية", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(imageVector = Icons.Rounded.Person, contentDescription = "صورة افتراضية", tint = palette.primary, modifier = Modifier.size(size * 0.52f))
        }
    }
}
