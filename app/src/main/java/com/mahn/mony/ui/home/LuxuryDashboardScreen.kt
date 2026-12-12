package com.mahn.mony.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.finance.AppCurrency
import com.mahn.mony.core.finance.CurrencyConverter
import com.mahn.mony.core.theme.BalanceDisplayMode
import com.mahn.mony.core.theme.DashboardSection
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.core.theme.LocalMahnUiConfig
import com.mahn.mony.data.local.db.entities.UserAccountEntity
import com.mahn.mony.ui.components.AccountAvatarView
import com.mahn.mony.ui.components.AccountLogoBadge
import com.mahn.mony.ui.components.LuxuryBackdrop
import com.mahn.mony.ui.components.LuxuryCard
import com.mahn.mony.ui.finance.CategoryExpenseSlice
import com.mahn.mony.ui.finance.FinanceDashboardSummary
import com.mahn.mony.ui.finance.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LuxuryDashboardScreen(
    account: UserAccountEntity?,
    financeViewModel: FinanceViewModel,
    onOpenCurtain: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val palette = LocalMahnPalette.current
    val uiConfig = LocalMahnUiConfig.current
    val summary by financeViewModel.summary.collectAsState()
    val displayCurrency by financeViewModel.displayCurrency.collectAsState()
    val transactions by financeViewModel.transactions.collectAsState()
    val categories by financeViewModel.categories.collectAsState()

    val isHidden = uiConfig.balanceDisplayMode == BalanceDisplayMode.HIDDEN
    val isCompact = uiConfig.balanceDisplayMode == BalanceDisplayMode.COMPACT

    LuxuryBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. الشريط الملكي العلوي + زر فتح الستارة 3D + زر تبديل العملة السريع
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, palette.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = palette.primary)
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(palette.card, palette.surface, palette.primary.copy(alpha = 0.16f))
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // زر فتح الستارة 3D
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.primary.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, palette.primary),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable { onOpenCurtain() }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.MenuOpen, contentDescription = "فتح الستارة 3D", tint = palette.primary)
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                AccountAvatarView(avatarPath = account?.avatarPath, size = 44.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(AppMetadataConfig.APP_NAME, color = palette.primary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                                    }
                                    Text(account?.username ?: "", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // زر التبديل السريع بين الليرة والدولار واليورو
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.primary,
                                    modifier = Modifier.clickable { financeViewModel.toggleQuickCurrency() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = Color(0xFF090A0F), modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(displayCurrency.symbol, color = Color(0xFF090A0F), fontWeight = FontWeight.Black, fontSize = 13.sp)
                                    }
                                }
                                AccountLogoBadge(logoId = account?.logoId ?: "CROWN_GOLD", size = 34.dp, isSelected = true)
                            }
                        }
                    }
                }
            }

            // تنبيه سعر الصرف إذا لم يتم ضبطه بعد
            if (summary.usdToSyp <= 0.0 || summary.eurToSyp <= 0.0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, Color(0xFFF59E0B)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate("rates") }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFF59E0B))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("سعر الصرف غير محدد بعد", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("اضغط هنا لإدخال سعر الدولار واليورو يدوياً وتفعيل التحويل التلقائي.", color = palette.textSecondary, fontSize = 12.sp)
                            }
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = Color(0xFFF59E0B))
                        }
                    }
                }
            }

            // تنبيه ارتفاع المصروفات
            if (summary.highExpenseAlert) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFEF4444).copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, Color(0xFFEF4444)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = Color(0xFFEF4444))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "تنبيه مالي: مصروفاتك تجاوزت 85% من إجمالي دخلك!",
                                color = Color(0xFFFCA5A5),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // الأقسام المرتبة حسب تخصيص الحساب
            items(uiConfig.sectionOrder, key = { it.name }) { section ->
                when (section) {
                    DashboardSection.BALANCE_SUMMARY -> {
                        GlowingBentoGrid(
                            summary = summary,
                            displayCurrency = displayCurrency,
                            isHidden = isHidden,
                            isCompact = isCompact,
                            onNavigate = onNavigate
                        )
                    }

                    DashboardSection.QUICK_ACTIONS -> {
                        LuxuryCard(padding = 14.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("إجراءات سريعة", color = palette.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    QuickGlowAction(
                                        title = "+ دخل",
                                        icon = Icons.Rounded.AddCircle,
                                        color = Color(0xFF10B981),
                                        modifier = Modifier.weight(1f),
                                        onClick = { onNavigate("income") }
                                    )
                                    QuickGlowAction(
                                        title = "+ مصروف",
                                        icon = Icons.Rounded.RemoveCircle,
                                        color = Color(0xFFEF4444),
                                        modifier = Modifier.weight(1f),
                                        onClick = { onNavigate("expenses") }
                                    )
                                    QuickGlowAction(
                                        title = "تحويل",
                                        icon = Icons.Rounded.SwapHoriz,
                                        color = Color(0xFF38BDF8),
                                        modifier = Modifier.weight(1f),
                                        onClick = { onNavigate("wallets") }
                                    )
                                    QuickGlowAction(
                                        title = "الصرف",
                                        icon = Icons.Rounded.CurrencyExchange,
                                        color = Color(0xFFD4AF37),
                                        modifier = Modifier.weight(1f),
                                        onClick = { onNavigate("rates") }
                                    )
                                }
                            }
                        }
                    }

                    DashboardSection.WALLETS_OVERVIEW -> {
                        ChartsSectionCard(summary = summary, displayCurrency = displayCurrency)
                    }

                    DashboardSection.BUDGETS_AND_GOALS -> {
                        LuxuryCard(padding = 16.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate("settings") },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.primary)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("الهوية النشطة: ${uiConfig.themeId.arabicName}", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                        Text("اضغط لتخصيص الـ 12 ثيماً والأمان والصوت", color = palette.textSecondary, fontSize = 12.sp)
                                    }
                                }
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = palette.primary)
                            }
                        }
                    }

                    DashboardSection.RECENT_ACTIVITY -> {
                        val catMap = remember(categories) { categories.associateBy { it.categoryId } }
                        LuxuryCard(padding = 16.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("أحدث المعاملات المالية", color = palette.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        "عرض الكل",
                                        color = palette.secondary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.clickable { onNavigate("expenses") }
                                    )
                                }

                                if (transactions.isEmpty()) {
                                    Text(
                                        "لا توجد معاملات مسجلة بعد. ابدأ بإنشاء محفظة وتسجيل أول دخل أو مصروف!",
                                        color = palette.textSecondary,
                                        fontSize = 13.sp
                                    )
                                } else {
                                    val fmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale("ar")) }
                                    transactions.take(5).forEachIndexed { idx, tx ->
                                        if (idx > 0) HorizontalDivider(color = palette.border.copy(alpha = 0.4f))
                                        val isInc = tx.flowType == "INCOME"
                                        val catName = catMap[tx.categoryId]?.name ?: if (isInc) "دخل" else "مصروف"
                                        val cur = AppCurrency.fromCode(tx.currencyCode)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background((if (isInc) Color(0xFF10B981) else Color(0xFFEF4444)).copy(alpha = 0.18f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        if (isInc) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                                        contentDescription = null,
                                                        tint = if (isInc) Color(0xFF10B981) else Color(0xFFEF4444),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(catName, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                    val sub = if (!tx.note.isNullOrBlank()) "${tx.note} • ${fmt.format(Date(tx.occurredAtEpochMs))}" else fmt.format(Date(tx.occurredAtEpochMs))
                                                    Text(sub, color = palette.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Text(
                                                text = if (isHidden) "••••" else "${if (isInc) "+" else "-"}${CurrencyConverter.format(tx.amount, cur, isCompact)}",
                                                color = if (isInc) Color(0xFF22C55E) else Color(0xFFEF4444),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun GlowingBentoGrid(
    summary: FinanceDashboardSummary,
    displayCurrency: AppCurrency,
    isHidden: Boolean,
    isCompact: Boolean,
    onNavigate: (String) -> Unit
) {
    fun formatPair(amountInSyp: Double): Pair<String, String> {
        if (isHidden) return "••••••" to "≈ ••••"
        val mainAmount = CurrencyConverter.fromSyp(amountInSyp, displayCurrency, summary.usdToSyp, summary.eurToSyp)
        val mainStr = CurrencyConverter.format(mainAmount, displayCurrency, isCompact)
        val secondaryCur = if (displayCurrency == AppCurrency.SYP) AppCurrency.USD else AppCurrency.SYP
        val secAmount = CurrencyConverter.fromSyp(amountInSyp, secondaryCur, summary.usdToSyp, summary.eurToSyp)
        val secStr = if (summary.usdToSyp > 0.0) "≈ ${CurrencyConverter.format(secAmount, secondaryCur, isCompact)}" else "سعر الصرف غير محدد"
        return mainStr to secStr
    }

    val (incMain, incSub) = formatPair(summary.totalIncomeSyp)
    val (expMain, expSub) = formatPair(summary.totalExpenseSyp)
    val (balMain, balSub) = formatPair(summary.totalBalanceSyp)
    val (netMain, netSub) = formatPair(summary.netDifferenceSyp)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            GlowingBentoCard(
                title = "إجمالي الدخل",
                mainValue = incMain,
                subValue = incSub,
                glowColor = Color(0xFF10B981),
                icon = Icons.Rounded.Payments,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("income") }
            )
            GlowingBentoCard(
                title = "إجمالي المصروفات",
                mainValue = expMain,
                subValue = expSub,
                glowColor = Color(0xFFEF4444),
                icon = Icons.Rounded.ShoppingCart,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("expenses") }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            GlowingBentoCard(
                title = "الرصيد الحالي",
                mainValue = balMain,
                subValue = balSub,
                glowColor = Color(0xFF38BDF8),
                icon = Icons.Rounded.AccountBalanceWallet,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("wallets") }
            )
            GlowingBentoCard(
                title = "الصافي (${summary.walletCount} محافظ)",
                mainValue = netMain,
                subValue = netSub,
                glowColor = Color(0xFFA855F7),
                icon = Icons.Rounded.Savings,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("wallets") }
            )
        }
    }
}

@Composable
private fun GlowingBentoCard(
    title: String,
    mainValue: String,
    subValue: String,
    glowColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalMahnPalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, glowColor.copy(alpha = 0.65f)),
        modifier = modifier
            .shadow(12.dp, RoundedCornerShape(22.dp), ambientColor = glowColor)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = 0.24f), palette.card, Color(0xFF0A0F1B)),
                        radius = 450f
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, color = Color.White.copy(alpha = 0.92f), fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(glowColor.copy(alpha = 0.24f))
                            .border(1.dp, glowColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = title, tint = glowColor, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = mainValue,
                    color = glowColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subValue,
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickGlowAction(
    title: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ChartsSectionCard(
    summary: FinanceDashboardSummary,
    displayCurrency: AppCurrency
) {
    val palette = LocalMahnPalette.current
    LuxuryCard(padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("التحليل المالي المرئي", color = palette.primary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)

            // مخطط توزيع المصروفات الدائري (Donut)
            Text("توزيع المصروفات حسب التصنيف", color = palette.textSecondary, fontSize = 13.sp)
            if (summary.expenseSlices.isEmpty()) {
                Text("سجّل مصروفاً واحداً ليظهر لك الرسم البياني الدائري تلقائياً.", color = palette.textSecondary, fontSize = 12.sp)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DonutChartCanvas(
                        slices = summary.expenseSlices,
                        modifier = Modifier.size(116.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        summary.expenseSlices.take(5).forEach { slice ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(slice.colorHex)))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(slice.categoryName, color = palette.textPrimary, fontSize = 12.sp)
                                }
                                Text("${slice.percentage.toInt()}%", color = Color(slice.colorHex), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.4f))

            // مخطط الأعمدة للمقارنة (الدخل مقابل المصروفات والصافي)
            Text("مقارنة الدخل والمصروفات (${displayCurrency.arabicName})", color = palette.textSecondary, fontSize = 13.sp)
            IncomeExpenseBarChart(summary = summary)
        }
    }
}

@Composable
private fun DonutChartCanvas(
    slices: List<CategoryExpenseSlice>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(6.dp)) {
        val strokeWidth = 22.dp.toPx()
        var startAngle = -90f
        slices.forEach { slice ->
            val sweep = (slice.percentage / 100f) * 360f
            drawArc(
                color = Color(slice.colorHex),
                startAngle = startAngle,
                sweepAngle = (sweep - 3f).coerceAtLeast(2f),
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun IncomeExpenseBarChart(summary: FinanceDashboardSummary) {
    val palette = LocalMahnPalette.current
    val maxVal = maxOf(summary.totalIncomeSyp, summary.totalExpenseSyp, kotlin.math.abs(summary.netDifferenceSyp), 1.0)
    val bars = listOf(
        Triple("الدخل", (summary.totalIncomeSyp / maxVal).toFloat().coerceIn(0f, 1f), Color(0xFF10B981)),
        Triple("المصروفات", (summary.totalExpenseSyp / maxVal).toFloat().coerceIn(0f, 1f), Color(0xFFEF4444)),
        Triple("الصافي", (kotlin.math.max(0.0, summary.netDifferenceSyp) / maxVal).toFloat().coerceIn(0f, 1f), Color(0xFF38BDF8))
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { (label, ratio, color) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .width(46.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barHeight = (size.height * ratio).coerceAtLeast(8f)
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(color, color.copy(alpha = 0.35f))),
                            topLeft = Offset(0f, size.height - barHeight),
                            size = Size(size.width, barHeight),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(label, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
