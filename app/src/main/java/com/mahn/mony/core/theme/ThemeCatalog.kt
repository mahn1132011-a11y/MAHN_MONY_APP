package com.mahn.mony.core.theme

import androidx.compose.ui.graphics.Color

enum class AppThemeId(
    val arabicName: String,
    val subtitle: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val darkBackgroundHex: Long,
    val darkSurfaceHex: Long,
    val darkCardHex: Long,
    val lightBackgroundHex: Long,
    val lightSurfaceHex: Long,
    val lightCardHex: Long,
    val accentGlowHex: Long
) {
    BLACK_GOLD("الأسود والذهبي", "فخامة ملكية كلاسيكية", 0xFFD4AF37, 0xFFF3E5AB, 0xFF090A0F, 0xFF12141C, 0xFF191C26, 0xFFFAF7F0, 0xFFFFFFFF, 0xFFF4EFE4, 0xFFFFD700),
    NAVY_SILVER("الكحلي والفضي", "أناقة رسمية باردة", 0xFFC0C9D6, 0xFF6FA8DC, 0xFF071121, 0xFF0E1D36, 0xFF152847, 0xFFF2F5FA, 0xFFFFFFFF, 0xFFE6ECF5, 0xFFE3ECFA),
    ROYAL_PURPLE("البنفسجي الملكي", "إحساس ملوكي عميق", 0xFFC084FC, 0xFFE9B872, 0xFF12081F, 0xFF1D0E33, 0xFF281545, 0xFFF7F2FC, 0xFFFFFFFF, 0xFFEDE2FA, 0xFFD8B4FE),
    EMERALD_GREEN("الأخضر الزمردي", "نمو وثراء واستقرار", 0xFF10B981, 0xFFD4AF37, 0xFF041712, 0xFF09261E, 0xFF10362B, 0xFFF0FAF6, 0xFFFFFFFF, 0xFFE0F4EC, 0xFF34D399),
    RED_BLACK("الأحمر والأسود", "قوة وحضور جريء", 0xFFEF4444, 0xFFF59E0B, 0xFF0F0709, 0xFF1C0D11, 0xFF291319, 0xFFFDF2F2, 0xFFFFFFFF, 0xFFFAE2E2, 0xFFF87171),
    WHITE_GOLD("الأبيض والذهبي", "صفاء ونقاء فاخر", 0xFFB8860B, 0xFFD4AF37, 0xFF161512, 0xFF211F1B, 0xFF2C2923, 0xFFFFFEFB, 0xFFFFFFFF, 0xFFF9F4E8, 0xFFE5C158),
    LUXURY_BLUE("الأزرق الفاخر", "ثقة مالية عالية", 0xFF38BDF8, 0xFF818CF8, 0xFF051324, 0xFF0B203B, 0xFF122C4F, 0xFFF0F7FF, 0xFFFFFFFF, 0xFFE0EEFF, 0xFF7DD3FC),
    COSMIC_SPACE("الثيم الفضائي", "سديم كوني متوهج", 0xFF22D3EE, 0xFFA855F7, 0xFF050414, 0xFF0E0B29, 0xFF181340, 0xFFF3F4FC, 0xFFFFFFFF, 0xFFE5E7FA, 0xFF67E8F9),
    CINEMATIC("الثيم السينمائي", "تباين درامي ذهبي ونيون", 0xFFF59E0B, 0xFF14B8A6, 0xFF07090E, 0xFF111520, 0xFF1A2030, 0xFFF5F6F8, 0xFFFFFFFF, 0xFFE9ECF2, 0xFFFBBF24),
    ROSE_BRONZE("البرونزي الوردي", "دفء معدني راقٍ", 0xFFE8A09A, 0xFFD97706, 0xFF170D0E, 0xFF241618, 0xFF332023, 0xFFFDF5F4, 0xFFFFFFFF, 0xFFF8E7E5, 0xFFF5B7B1),
    OBSIDIAN_TEAL("الفيروزي الداكن", "توازن عصري هادئ", 0xFF2DD4BF, 0xFF38BDF8, 0xFF071417, 0xFF0D2126, 0xFF143038, 0xFFF0FBFA, 0xFFFFFFFF, 0xFFDEF5F2, 0xFF5EEAD4),
    DESERT_AMBER("العنبر الصحراوي", "أصالة شرقية دافئة", 0xFFF59E0B, 0xFFEA580C, 0xFF160E06, 0xFF24180B, 0xFF332210, 0xFFFFF8EE, 0xFFFFFFFF, 0xFFFCEDD7, 0xFFFCD34D)
}

enum class ThemeAppearanceMode(val arabicName: String) { SYSTEM("تلقائي حسب الهاتف"), DARK("الوضع الليلي"), LIGHT("الوضع النهاري") }
enum class BackgroundStyle(val arabicName: String) { RADIAL_GLOW("توهج سينمائي"), METALLIC_MESH("شبكة معدنية ثلاثية الأبعاد"), STARFIELD("نجوم فضائية"), SOLID_CLEAN("لون نقي هادئ") }
enum class CardVisualStyle(val arabicName: String) { METALLIC_3D("بطاقات معدنية 3D"), GLASSMORPHIC("زجاجية شفافة"), LUXURY_BORDERED("محددة بإطار ذهبي"), SOFT_ELEVATED("بارزة ناعمة") }
enum class BalanceDisplayMode(val arabicName: String) { FULL("عرض كامل للأرصدة"), COMPACT("عرض مختصر"), HIDDEN("إخفاء الأرصدة (••••)") }
enum class AnimationIntensity(val arabicName: String) { CINEMATIC_3D("حركات ثلاثية الأبعاد كاملة"), BALANCED("حركات متوازنة"), MINIMAL("حركات خفيفة") }
enum class IconPackStyle(val arabicName: String) { FILLED_3D("أيقونات ثلاثية الأبعاد"), OUTLINED_GOLD("أيقونات بخطوط أنيقة"), MINIMAL("أيقونات مبسطة") }
enum class DashboardSection(val arabicName: String) {
    BALANCE_SUMMARY("ملخص الأرصدة والعملات"),
    QUICK_ACTIONS("الإجراءات السريعة"),
    WALLETS_OVERVIEW("المحافظ المالية"),
    BUDGETS_AND_GOALS("الميزانيات والأهداف"),
    RECENT_ACTIVITY("النشاط المالي الأخير")
}

data class MahnMonyPalette(
    val themeId: AppThemeId,
    val isDark: Boolean,
    val primary: Color,
    val secondary: Color,
    val accentGlow: Color,
    val background: Color,
    val surface: Color,
    val card: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val incomeGreen: Color,
    val expenseRed: Color
)

fun AppThemeId.toPalette(isDark: Boolean): MahnMonyPalette {
    val primary = Color(primaryHex)
    val secondary = Color(secondaryHex)
    val glow = Color(accentGlowHex)
    return if (isDark) {
        MahnMonyPalette(this, true, primary, secondary, glow, Color(darkBackgroundHex), Color(darkSurfaceHex), Color(darkCardHex), Color(0xFFF8FAFC), Color(0xFFA6B0C3), primary.copy(alpha = 0.28f), Color(0xFF22C55E), Color(0xFFEF4444))
    } else {
        MahnMonyPalette(this, false, primary, secondary, glow, Color(lightBackgroundHex), Color(lightSurfaceHex), Color(lightCardHex), Color(0xFF111827), Color(0xFF4B5563), primary.copy(alpha = 0.35f), Color(0xFF16A34A), Color(0xFFDC2626))
    }
}
