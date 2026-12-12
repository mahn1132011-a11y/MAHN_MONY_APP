package com.mahn.mony.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.BalanceDisplayMode
import com.mahn.mony.core.theme.DashboardSection
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.core.theme.LocalMahnUiConfig
import com.mahn.mony.ui.auth.AuthViewModel
import com.mahn.mony.ui.components.AccountAvatarView
import com.mahn.mony.ui.components.AccountLogoBadge
import com.mahn.mony.ui.components.LuxuryBackdrop
import com.mahn.mony.ui.components.LuxuryCard
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardShellScreen(viewModel: AuthViewModel, onOpenSettings: () -> Unit, onLoggedOut: () -> Unit) {
    val palette = LocalMahnPalette.current
    val uiConfig = LocalMahnUiConfig.current
    val account by viewModel.activeAccount.collectAsState()
    val recentLogs by viewModel.recentActivity.collectAsState()

    LuxuryBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LuxuryCard(padding = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AccountAvatarView(avatarPath = account?.avatarPath, size = 50.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            AccountLogoBadge(logoId = account?.logoId ?: "CROWN_GOLD", size = 32.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(AppMetadataConfig.APP_NAME, color = palette.primary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                                Text("أهلاً، ${account?.username ?: ""}", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        Row {
                            IconButton(onClick = { viewModel.lockNow() }) { Icon(Icons.Rounded.Lock, contentDescription = "قفل التطبيق", tint = palette.primary) }
                            IconButton(onClick = onOpenSettings) { Icon(Icons.Rounded.Settings, contentDescription = "إعدادات الحساب والواجهة", tint = palette.primary) }
                            IconButton(onClick = { viewModel.logout(onLoggedOut) }) { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "تسجيل الخروج", tint = palette.expenseRed) }
                        }
                    }
                }
            }

            items(uiConfig.sectionOrder, key = { it.name }) { section ->
                when (section) {
                    DashboardSection.BALANCE_SUMMARY -> {
                        val sypDisplay = when (uiConfig.balanceDisplayMode) {
                            BalanceDisplayMode.HIDDEN -> "•••••• ل.س"
                            BalanceDisplayMode.COMPACT -> "0 ل.س"
                            BalanceDisplayMode.FULL -> "0.00 ل.س"
                        }
                        val usdDisplay = if (uiConfig.balanceDisplayMode == BalanceDisplayMode.HIDDEN) "•••• $" else "$0.00"
                        LuxuryCard {
                            Column {
                                Text("ملخص الأرصدة (المرحلة الأولى)", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(sypDisplay, color = palette.primary, fontWeight = FontWeight.Black, fontSize = 28.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("الدولار الأمريكي: $usdDisplay", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("الثيم النشط: ${uiConfig.themeId.arabicName}", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    DashboardSection.QUICK_ACTIONS -> LuxuryCard {
                        Column {
                            Text("التخصيص والأمان", color = palette.primary, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("يمكنك تجربة الـ 12 ثيماً وتغيير الخلفيات والأيقونات والصوت والقفل التلقائي من أيقونة الإعدادات بالأعلى.", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    DashboardSection.WALLETS_OVERVIEW -> LuxuryCard {
                        Column {
                            Text("المحافظ والعملات (المرحلة الثانية)", color = palette.primary, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("جاهزة في قاعدة البيانات لهذا الحساب المعزول، وسيتم تفعيل شاشاتها في المرحلة الثانية.", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    DashboardSection.BUDGETS_AND_GOALS -> LuxuryCard {
                        Column {
                            Text("الأهداف والميزانيات والديون (المرحلة الثالثة)", color = palette.primary, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("سيتم تفعيل إدارة الأهداف والميزانيات والديون والأصول والتقويم المالي في المرحلة الثالثة.", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    DashboardSection.RECENT_ACTIVITY -> LuxuryCard {
                        Column {
                            Text("سجل نشاط الحساب", color = palette.primary, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            if (recentLogs.isEmpty()) {
                                Text("لا يوجد نشاط مسجل بعد", color = palette.textSecondary)
                            } else {
                                val fmt = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar"))
                                recentLogs.take(5).forEachIndexed { idx, log ->
                                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = palette.border)
                                    Text(log.descriptionArabic, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                    Text(fmt.format(Date(log.createdAtEpochMs)), color = palette.textSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
