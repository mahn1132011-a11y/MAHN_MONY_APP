package com.mahn.mony.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

data class MahnMonyUiConfig(
    val themeId: AppThemeId = AppThemeId.BLACK_GOLD,
    val appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.DARK,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.RADIAL_GLOW,
    val cardStyle: CardVisualStyle = CardVisualStyle.METALLIC_3D,
    val balanceDisplayMode: BalanceDisplayMode = BalanceDisplayMode.FULL,
    val animationIntensity: AnimationIntensity = AnimationIntensity.CINEMATIC_3D,
    val iconPackStyle: IconPackStyle = IconPackStyle.FILLED_3D,
    val sectionOrder: List<DashboardSection> = DashboardSection.entries
)

val LocalMahnPalette = staticCompositionLocalOf { AppThemeId.BLACK_GOLD.toPalette(isDark = true) }
val LocalMahnUiConfig = staticCompositionLocalOf { MahnMonyUiConfig() }

private val ArabicTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp)
)

@Composable
fun MahnMonyTheme(uiConfig: MahnMonyUiConfig = MahnMonyUiConfig(), content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (uiConfig.appearanceMode) {
        ThemeAppearanceMode.DARK -> true
        ThemeAppearanceMode.LIGHT -> false
        ThemeAppearanceMode.SYSTEM -> systemDark
    }
    val palette = uiConfig.themeId.toPalette(isDark = useDark)
    val colorScheme = if (useDark) {
        darkColorScheme(primary = palette.primary, onPrimary = Color(0xFF0A0A0A), secondary = palette.secondary, onSecondary = Color(0xFF0A0A0A), background = palette.background, onBackground = palette.textPrimary, surface = palette.surface, onSurface = palette.textPrimary, surfaceVariant = palette.card, onSurfaceVariant = palette.textSecondary, outline = palette.border, error = palette.expenseRed)
    } else {
        lightColorScheme(primary = palette.primary, onPrimary = Color.White, secondary = palette.secondary, onSecondary = Color.Black, background = palette.background, onBackground = palette.textPrimary, surface = palette.surface, onSurface = palette.textPrimary, surfaceVariant = palette.card, onSurfaceVariant = palette.textSecondary, outline = palette.border, error = palette.expenseRed)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalMahnPalette provides palette, LocalMahnUiConfig provides uiConfig) {
        MaterialTheme(colorScheme = colorScheme, typography = ArabicTypography, content = content)
    }
}
