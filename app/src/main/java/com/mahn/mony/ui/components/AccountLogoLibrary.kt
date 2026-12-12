package com.mahn.mony.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AccountLogoItem(
    val id: String,
    val arabicName: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color
)

object AccountLogoLibrary {
    val logos = listOf(
        AccountLogoItem("CROWN_GOLD", "التاج الذهبي", Icons.Rounded.WorkspacePremium, Color(0xFFD4AF37), Color(0xFF9A6B11)),
        AccountLogoItem("DIAMOND_VAULT", "الماسة الفاخرة", Icons.Rounded.Diamond, Color(0xFF38BDF8), Color(0xFF1D4ED8)),
        AccountLogoItem("EMERALD_CREST", "درع الثروة", Icons.Rounded.Shield, Color(0xFF10B981), Color(0xFF047857)),
        AccountLogoItem("ROYAL_SCALE", "الميزان الملكي", Icons.Rounded.Balance, Color(0xFFC084FC), Color(0xFF7E22CE)),
        AccountLogoItem("SAVINGS_VAULT", "خزنة الادخار", Icons.Rounded.Savings, Color(0xFFF59E0B), Color(0xFFB45309)),
        AccountLogoItem("GOLDEN_WALLET", "المحفظة الذهبية", Icons.Rounded.AccountBalanceWallet, Color(0xFFEAB308), Color(0xFF854D0E)),
        AccountLogoItem("COSMIC_STAR", "النجم الكوني", Icons.Rounded.AutoAwesome, Color(0xFF22D3EE), Color(0xFF6D28D9)),
        AccountLogoItem("COMPASS_APEX", "بوصلة النجاح", Icons.Rounded.Explore, Color(0xFFF43F5E), Color(0xFF9F1239)),
        AccountLogoItem("GROWTH_PEAK", "قمة النمو", Icons.Rounded.TrendingUp, Color(0xFF2DD4BF), Color(0xFF0F766E)),
        AccountLogoItem("SOVEREIGN_STAR", "الوسام السيادي", Icons.Rounded.Star, Color(0xFFFBBF24), Color(0xFFD97706))
    )

    fun findById(id: String): AccountLogoItem = logos.firstOrNull { it.id == id } ?: logos.first()
}

@Composable
fun AccountLogoBadge(logoId: String, size: Dp = 48.dp, isSelected: Boolean = false) {
    val item = AccountLogoLibrary.findById(logoId)
    Box(
        modifier = Modifier
            .size(size)
            .shadow(if (isSelected) 12.dp else 4.dp, CircleShape, ambientColor = item.startColor)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(item.startColor, item.endColor)))
            .border(if (isSelected) 2.5.dp else 1.dp, if (isSelected) Color.White else Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = item.icon, contentDescription = item.arabicName, tint = Color.White, modifier = Modifier.size(size * 0.56f))
    }
}
