package com.mahn.mony.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.data.local.db.entities.UserAccountEntity

data class CurtainMenuItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun Luxury3DCurtainScaffold(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    currentRoute: String,
    account: UserAccountEntity?,
    onNavigate: (String) -> Unit,
    onLockNow: () -> Unit,
    onLogout: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalMahnPalette.current
    val density = LocalDensity.current

    val progress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
        label = "curtain3d"
    )

    val menuItems = remember(palette) {
        listOf(
            CurtainMenuItem("dashboard", "لوحة التحكم الفاخرة", "ملخص الأرصدة والرسوم البيانية", Icons.Rounded.SpaceDashboard, Color(0xFFD4AF37)),
            CurtainMenuItem("income", "إدارة الدخل", "تسجيل الوارد وتصوير النقود", Icons.Rounded.TrendingUp, Color(0xFF10B981)),
            CurtainMenuItem("expenses", "إدارة المصروفات", "تصنيف تلقائي وفواتير", Icons.Rounded.ShoppingCart, Color(0xFFEF4444)),
            CurtainMenuItem("wallets", "المحافظ والتحويلات", "محافظ متعددة وتحويل فوري", Icons.Rounded.AccountBalanceWallet, Color(0xFF38BDF8)),
            CurtainMenuItem("rates", "العملات وأسعار الصرف", "ل.س • دولار • يورو والتصنيفات", Icons.Rounded.CurrencyExchange, Color(0xFFA855F7)),
            CurtainMenuItem("settings", "إعدادات الحساب والثيمات", "12 ثيماً • الأمان • الصوت", Icons.Rounded.Settings, Color(0xFFF59E0B))
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF04060B), palette.background, Color(0xFF080E1C))
                )
            )
    ) {
        val maxWidthPx = with(density) { maxWidth.toPx() }

        // الطبقة الخلفية: الستارة الفاخرة 3D
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.76f)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .graphicsLayer {
                    val slide = (1f - progress) * 80f
                    translationX = slide
                    alpha = progress.coerceIn(0f, 1f)
                    scaleX = 0.92f + (0.08f * progress)
                    scaleY = 0.92f + (0.08f * progress)
                }
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // رأس الستارة الملكي
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.card.copy(alpha = 0.85f),
                border = BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AccountAvatarView(avatarPath = account?.avatarPath, size = 56.dp)
                        AccountLogoBadge(logoId = account?.logoId ?: "CROWN_GOLD", size = 24.dp, isSelected = true)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(AppMetadataConfig.APP_NAME, color = palette.primary, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        Text(account?.username ?: "الحساب الشخصي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("الستارة التفاعلية 3D", color = palette.textSecondary, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            menuItems.forEach { item ->
                val selected = currentRoute == item.route
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) item.accent.copy(alpha = 0.20f) else palette.surface.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 0.8.dp,
                        color = if (selected) item.accent else palette.border.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onOpenChange(false)
                            onNavigate(item.route)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(item.accent, item.accent.copy(alpha = 0.45f)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = item.title, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(item.subtitle, color = palette.textSecondary, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onOpenChange(false); onLockNow() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.primary)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("قفل", color = palette.primary, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { onOpenChange(false); onLogout() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.expenseRed)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = palette.expenseRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("خروج", color = palette.expenseRed, fontSize = 13.sp)
                }
            }
        }

        // الطبقة الأمامية: الشاشة الرئيسية مع تحوّل منظور 3D عند فتح الستارة
        val cornerRadius = (28f * progress).dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // في RTL، تنزاح الشاشة نحو اليسار (قيم سالبة على محور X) وتدور بمنظور 3D
                    translationX = -maxWidthPx * 0.68f * progress
                    val scale = 1f - (0.16f * progress)
                    scaleX = scale
                    scaleY = scale
                    rotationY = 14f * progress
                    cameraDistance = 16f * density
                }
                .shadow(if (progress > 0.02f) 28.dp else 0.dp, RoundedCornerShape(cornerRadius), ambientColor = palette.primary)
                .clip(RoundedCornerShape(cornerRadius))
                .then(
                    if (progress > 0.02f) {
                        Modifier.border(1.5.dp, palette.primary.copy(alpha = 0.65f * progress), RoundedCornerShape(cornerRadius))
                    } else Modifier
                )
        ) {
            content()

            // نقرة واحدة على الشاشة المائلة تغلق الستارة بسلاسة
            if (isOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onOpenChange(false) }
                )
            }
        }
    }
}
