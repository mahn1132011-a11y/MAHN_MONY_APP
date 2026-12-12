package com.mahn.mony.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.*
import com.mahn.mony.ui.auth.AuthViewModel
import com.mahn.mony.ui.components.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountSettingsScreen(viewModel: AuthViewModel, onBack: () -> Unit, onLoggedOut: () -> Unit) {
    val palette = LocalMahnPalette.current
    val uiConfig = LocalMahnUiConfig.current
    val account by viewModel.activeAccount.collectAsState()
    val prefs by viewModel.activePreferences.collectAsState()
    val authState by viewModel.authState.collectAsState()

    var newUsername by remember(account?.username) { mutableStateOf(account?.username ?: "") }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) viewModel.updateAvatar(uri) }

    LuxuryBackdrop {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = palette.primary) }
                Text("إعدادات الحساب والواجهة", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            }

            if (authState.errorMessage != null) {
                Surface(color = palette.expenseRed.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.expenseRed), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(authState.errorMessage!!, color = palette.expenseRed, modifier = Modifier.padding(12.dp))
                }
            }
            if (authState.successMessage != null) {
                Surface(color = palette.incomeGreen.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.incomeGreen), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(authState.successMessage!!, color = palette.incomeGreen, modifier = Modifier.padding(12.dp))
                }
            }

            LuxuryCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("الصورة الشخصية وشعار الحساب", style = MaterialTheme.typography.titleLarge, color = palette.primary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AccountAvatarView(avatarPath = account?.avatarPath, size = 72.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedButton(onClick = { avatarPicker.launch("image/*") }) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null); Spacer(modifier = Modifier.width(6.dp)); Text("تغيير الصورة الشخصية")
                        }
                    }
                    Text("تغيير شعار الحساب:", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AccountLogoLibrary.logos) { logo ->
                            Box(modifier = Modifier.clickable { viewModel.updateLogo(logo.id) }) {
                                AccountLogoBadge(logoId = logo.id, size = 46.dp, isSelected = account?.logoId == logo.id)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newUsername,
                        onValueChange = { if (it.length <= AppMetadataConfig.USERNAME_EXACT_LENGTH) newUsername = it },
                        label = { Text("اسم المستخدم (6 أحرف بالضبط)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { viewModel.updateUsername(newUsername) }) { Text("حفظ اسم المستخدم") }
                }
            }

            LuxuryCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = palette.primary); Spacer(modifier = Modifier.width(6.dp))
                        Text("تغيير كلمة المرور", style = MaterialTheme.typography.titleLarge, color = palette.primary)
                    }
                    OutlinedTextField(value = currentPassword, onValueChange = { if (it.length <= 4) currentPassword = it }, label = { Text("كلمة المرور الحالية (4 أحرف)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPassword, onValueChange = { if (it.length <= 4) newPassword = it }, label = { Text("كلمة المرور الجديدة (4 أحرف)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { viewModel.updatePassword(currentPassword, newPassword); currentPassword = ""; newPassword = "" }) { Text("تحديث كلمة المرور") }
                }
            }

            LuxuryCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.primary); Spacer(modifier = Modifier.width(6.dp))
                        Text("ثيمات الحساب (12 ثيماً فاخراً)", style = MaterialTheme.typography.titleLarge, color = palette.primary)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                        items(AppThemeId.entries) { theme ->
                            val selected = uiConfig.themeId == theme
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(theme.darkCardHex),
                                border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) Color(theme.primaryHex) else Color.White.copy(alpha = 0.2f)),
                                modifier = Modifier.width(136.dp).clickable { viewModel.updateTheme(theme) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.size(16.dp).clip(CircleShape).background(Color(theme.primaryHex)))
                                            Box(Modifier.size(16.dp).clip(CircleShape).background(Color(theme.secondaryHex)))
                                        }
                                        if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(theme.primaryHex), modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(theme.arabicName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(theme.subtitle, color = Color(0xFFB8C0D0), fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    Text("الوضع الليلي والنهاري:", color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeAppearanceMode.entries.forEach { FilterChip(selected = uiConfig.appearanceMode == it, onClick = { viewModel.updateAppearanceMode(it) }, label = { Text(it.arabicName) }) }
                    }
                    Text("نمط الخلفية:", color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackgroundStyle.entries.forEach { FilterChip(selected = uiConfig.backgroundStyle == it, onClick = { viewModel.updateBackgroundStyle(it) }, label = { Text(it.arabicName) }) }
                    }
                    Text("شكل البطاقات:", color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardVisualStyle.entries.forEach { FilterChip(selected = uiConfig.cardStyle == it, onClick = { viewModel.updateCardStyle(it) }, label = { Text(it.arabicName) }) }
                    }
                    Text("طريقة عرض الأرصدة:", color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BalanceDisplayMode.entries.forEach { FilterChip(selected = uiConfig.balanceDisplayMode == it, onClick = { viewModel.updateBalanceDisplayMode(it) }, label = { Text(it.arabicName) }) }
                    }
                    Text("المؤثرات والحركات:", color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimationIntensity.entries.forEach { FilterChip(selected = uiConfig.animationIntensity == it, onClick = { viewModel.updateAnimationIntensity(it) }, label = { Text(it.arabicName) }) }
                    }
                    Text("نمط الأيقونات:", color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconPackStyle.entries.forEach { FilterChip(selected = uiConfig.iconPackStyle == it, onClick = { viewModel.updateIconPackStyle(it) }, label = { Text(it.arabicName) }) }
                    }
                }
            }

            LuxuryCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ترتيب أقسام الشاشة الرئيسية", style = MaterialTheme.typography.titleLarge, color = palette.primary)
                    uiConfig.sectionOrder.forEachIndexed { index, section ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}. ${section.arabicName}", color = palette.textPrimary)
                            Row {
                                IconButton(onClick = { viewModel.moveDashboardSection(index, -1) }, enabled = index > 0) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "أعلى") }
                                IconButton(onClick = { viewModel.moveDashboardSection(index, +1) }, enabled = index < uiConfig.sectionOrder.lastIndex) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "أسفل") }
                            }
                        }
                    }
                }
            }

            LuxuryCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = palette.primary); Spacer(modifier = Modifier.width(6.dp))
                        Text("الصوت والأمان التلقائي", style = MaterialTheme.typography.titleLarge, color = palette.primary)
                    }
                    val soundEnabled = prefs?.soundEnabled ?: true
                    val soundVolume = prefs?.soundVolume ?: 0.65f
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تفعيل النغمة الافتتاحية وأصوات التطبيق", color = palette.textPrimary)
                        Switch(checked = soundEnabled, onCheckedChange = { viewModel.updateSoundSettings(it, soundVolume) })
                    }
                    Text("مستوى الصوت: ${(soundVolume * 100).toInt()}%", color = palette.textSecondary)
                    Slider(value = soundVolume, onValueChange = { viewModel.updateSoundSettings(soundEnabled, it) }, enabled = soundEnabled)
                    OutlinedButton(onClick = { viewModel.testStartupSound() }) { Text("تجربة النغمة الافتتاحية") }

                    val currentAutoLock = prefs?.autoLockSeconds ?: 120
                    val currentAutoLogout = prefs?.autoLogoutMinutes ?: 15
                    Text("القفل التلقائي عند عدم الاستخدام:", color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30 to "30 ثانية", 120 to "دقيقتان", 300 to "5 دقائق", 0 to "معطّل").forEach { (sec, label) ->
                            FilterChip(selected = currentAutoLock == sec, onClick = { viewModel.updateSecurityTimers(sec, currentAutoLogout) }, label = { Text(label) })
                        }
                    }
                    Text("تسجيل الخروج التلقائي:", color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5 to "5 دقائق", 15 to "15 دقيقة", 30 to "30 دقيقة", 0 to "معطّل").forEach { (min, label) ->
                            FilterChip(selected = currentAutoLogout == min, onClick = { viewModel.updateSecurityTimers(currentAutoLock, min) }, label = { Text(label) })
                        }
                    }
                }
            }

            OutlinedButton(onClick = { viewModel.logout(onLoggedOut) }, modifier = Modifier.fillMaxWidth().height(50.dp), border = BorderStroke(1.dp, palette.expenseRed)) {
                Text("تسجيل الخروج من هذا الحساب", color = palette.expenseRed, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
