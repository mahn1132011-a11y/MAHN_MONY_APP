#!/usr/bin/env bash
set -e

mkdir -p app/src/main/java/com/mahn/mony/ui/auth
mkdir -p app/src/main/java/com/mahn/mony/ui/home
mkdir -p app/src/main/java/com/mahn/mony/ui/navigation
mkdir -p app/src/main/java/com/mahn/mony/ui/settings
mkdir -p app/src/test/java/com/mahn/mony/core/security
mkdir -p app/src/test/java/com/mahn/mony/data/repository

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/auth/AuthViewModel.kt
package com.mahn.mony.ui.auth

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mahn.mony.core.audio.SoundEffectManager
import com.mahn.mony.core.security.SessionLockManager
import com.mahn.mony.core.storage.PrivateMediaManager
import com.mahn.mony.core.theme.*
import com.mahn.mony.data.local.db.entities.AccountPreferencesEntity
import com.mahn.mony.data.local.db.entities.ActivityLogEntity
import com.mahn.mony.data.local.db.entities.UserAccountEntity
import com.mahn.mony.data.repository.AccountActionResult
import com.mahn.mony.data.repository.AccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class SplashDestination { CREATE_ACCOUNT, LOGIN, DASHBOARD }

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val lockoutSecondsRemaining: Long = 0L
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val soundEffectManager: SoundEffectManager,
    private val privateMediaManager: PrivateMediaManager,
    private val sessionLockManager: SessionLockManager
) : ViewModel() {

    val allAccounts: StateFlow<List<UserAccountEntity>> = accountRepository.observeAllAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activeAccount: StateFlow<UserAccountEntity?> = accountRepository.observeActiveAccount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val activePreferences: StateFlow<AccountPreferencesEntity?> = accountRepository.observeActivePreferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val uiConfig: StateFlow<MahnMonyUiConfig> = accountRepository.observeUiConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MahnMonyUiConfig())
    val lastSelectedAccountId: StateFlow<String?> = accountRepository.observeLastSelectedAccountId()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val recentActivity: StateFlow<List<ActivityLogEntity>> = accountRepository.observeRecentActivity()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionLocked: StateFlow<Boolean> = sessionLockManager.sessionLocked
    val autoLogoutTriggered: StateFlow<Boolean> = sessionLockManager.autoLogoutTriggered

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    init {
        viewModelScope.launch {
            activePreferences.collect { prefs ->
                if (prefs != null) {
                    soundEffectManager.updateSettings(prefs.soundEnabled, prefs.soundVolume)
                    sessionLockManager.configure(true, prefs.autoLockSeconds, prefs.autoLogoutMinutes)
                } else {
                    sessionLockManager.configure(false, 120, 15)
                }
            }
        }
    }

    fun triggerSplashStartupSound() {
        viewModelScope.launch {
            val prefs = activePreferences.first()
            if (prefs != null) soundEffectManager.updateSettings(prefs.soundEnabled, prefs.soundVolume)
            soundEffectManager.playStartupChime()
        }
    }

    suspend fun resolveStartDestination(): SplashDestination {
        if (!accountRepository.hasAnyAccount()) return SplashDestination.CREATE_ACCOUNT
        val activeId = accountRepository.getActiveAccountId()
        return if (activeId.isNullOrBlank()) SplashDestination.LOGIN else SplashDestination.DASHBOARD
    }

    fun clearMessages() {
        _authState.value = _authState.value.copy(errorMessage = null, successMessage = null)
    }

    fun selectAccountForLogin(accountId: String) {
        viewModelScope.launch { accountRepository.selectAccountForLogin(accountId); clearMessages() }
    }

    fun createAccount(username: String, password: String, logoId: String, pickedAvatarUri: Uri?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authState.value = AuthUiState(isLoading = true)
            val tempVaultKey = "temp_${UUID.randomUUID()}"
            val savedPath = if (pickedAvatarUri != null) privateMediaManager.saveProfileAvatar(tempVaultKey, pickedAvatarUri) else null
            when (val res = accountRepository.createAccount(username, password, logoId, savedPath)) {
                is AccountActionResult.Success -> {
                    soundEffectManager.playSuccessChime()
                    sessionLockManager.clearSessionFlags()
                    _authState.value = AuthUiState(successMessage = "تم إنشاء الحساب بنجاح")
                    onSuccess()
                }
                is AccountActionResult.Error -> {
                    if (savedPath != null) privateMediaManager.deleteAccountMedia(tempVaultKey)
                    soundEffectManager.playErrorTone()
                    _authState.value = AuthUiState(errorMessage = res.messageArabic)
                }
            }
        }
    }

    fun login(accountId: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authState.value = AuthUiState(isLoading = true)
            when (val res = accountRepository.login(accountId, password)) {
                is AccountActionResult.Success -> {
                    soundEffectManager.playSuccessChime()
                    sessionLockManager.clearSessionFlags()
                    _authState.value = AuthUiState()
                    onSuccess()
                }
                is AccountActionResult.Error -> {
                    soundEffectManager.playErrorTone()
                    _authState.value = AuthUiState(errorMessage = res.messageArabic, lockoutSecondsRemaining = res.lockedRemainingSeconds)
                    if (res.lockedRemainingSeconds > 0L) startLockoutCountdown(res.lockedRemainingSeconds)
                }
            }
        }
    }

    private fun startLockoutCountdown(seconds: Long) {
        viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1L
                _authState.value = _authState.value.copy(lockoutSecondsRemaining = remaining)
            }
            _authState.value = _authState.value.copy(errorMessage = null)
        }
    }

    fun unlockWithPassword(password: String) {
        viewModelScope.launch {
            when (val res = accountRepository.verifyActivePassword(password)) {
                is AccountActionResult.Success -> { soundEffectManager.playSuccessChime(); sessionLockManager.unlockSession(); clearMessages() }
                is AccountActionResult.Error -> { soundEffectManager.playErrorTone(); _authState.value = _authState.value.copy(errorMessage = res.messageArabic) }
            }
        }
    }

    fun lockNow() { sessionLockManager.lockNow() }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            accountRepository.logout()
            sessionLockManager.clearSessionFlags()
            clearMessages()
            onLoggedOut()
        }
    }

    fun updateUsername(newUsername: String) {
        val acc = activeAccount.value ?: return
        viewModelScope.launch {
            when (val res = accountRepository.updateUsername(acc.accountId, newUsername)) {
                is AccountActionResult.Success -> { soundEffectManager.playSuccessChime(); _authState.value = AuthUiState(successMessage = "تم تحديث اسم المستخدم بنجاح") }
                is AccountActionResult.Error -> { soundEffectManager.playErrorTone(); _authState.value = AuthUiState(errorMessage = res.messageArabic) }
            }
        }
    }

    fun updatePassword(currentPassword: String, newPassword: String) {
        val acc = activeAccount.value ?: return
        viewModelScope.launch {
            when (val res = accountRepository.updatePassword(acc.accountId, currentPassword, newPassword)) {
                is AccountActionResult.Success -> { soundEffectManager.playSuccessChime(); _authState.value = AuthUiState(successMessage = "تم تغيير كلمة المرور بنجاح") }
                is AccountActionResult.Error -> { soundEffectManager.playErrorTone(); _authState.value = AuthUiState(errorMessage = res.messageArabic) }
            }
        }
    }

    fun updateAvatar(uri: Uri) {
        val acc = activeAccount.value ?: return
        viewModelScope.launch {
            val savedPath = privateMediaManager.saveProfileAvatar(acc.accountId, uri)
            if (savedPath != null) {
                accountRepository.updateAvatarAndLogo(acc.accountId, savedPath, acc.logoId)
                soundEffectManager.playSuccessChime()
                _authState.value = AuthUiState(successMessage = "تم حفظ الصورة الشخصية في خزنة التطبيق الخاصة")
            } else {
                _authState.value = AuthUiState(errorMessage = "تعذّر حفظ الصورة، يرجى المحاولة مرة أخرى")
            }
        }
    }

    fun updateLogo(logoId: String) {
        val acc = activeAccount.value ?: return
        viewModelScope.launch { accountRepository.updateAvatarAndLogo(acc.accountId, acc.avatarPath, logoId); soundEffectManager.playSuccessChime() }
    }

    fun updateTheme(themeId: AppThemeId) = updatePref { it.copy(themeId = themeId.name) }
    fun updateAppearanceMode(mode: ThemeAppearanceMode) = updatePref { it.copy(appearanceMode = mode.name) }
    fun updateBackgroundStyle(style: BackgroundStyle) = updatePref { it.copy(backgroundStyle = style.name) }
    fun updateCardStyle(style: CardVisualStyle) = updatePref { it.copy(cardStyle = style.name) }
    fun updateBalanceDisplayMode(mode: BalanceDisplayMode) = updatePref { it.copy(balanceDisplayMode = mode.name) }
    fun updateAnimationIntensity(intensity: AnimationIntensity) = updatePref { it.copy(animationIntensity = intensity.name) }
    fun updateIconPackStyle(pack: IconPackStyle) = updatePref { it.copy(iconPackStyle = pack.name) }

    fun moveDashboardSection(index: Int, direction: Int) {
        val currentOrder = uiConfig.value.sectionOrder.toMutableList()
        val target = index + direction
        if (target !in currentOrder.indices) return
        val item = currentOrder.removeAt(index)
        currentOrder.add(target, item)
        updatePref { it.copy(sectionOrderCsv = currentOrder.joinToString(",") { s -> s.name }) }
    }

    fun updateSoundSettings(enabled: Boolean, volume: Float) {
        soundEffectManager.updateSettings(enabled, volume)
        updatePref { it.copy(soundEnabled = enabled, soundVolume = volume) }
    }

    fun testStartupSound() { soundEffectManager.playStartupChime() }

    fun updateSecurityTimers(autoLockSeconds: Int, autoLogoutMinutes: Int) {
        updatePref { it.copy(autoLockSeconds = autoLockSeconds, autoLogoutMinutes = autoLogoutMinutes) }
    }

    private fun updatePref(transform: (AccountPreferencesEntity) -> AccountPreferencesEntity) {
        val acc = activeAccount.value ?: return
        viewModelScope.launch { accountRepository.updatePreferences(acc.accountId, transform) }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/auth/CreateAccountScreen.kt
package com.mahn.mony.ui.auth

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.components.AccountLogoBadge
import com.mahn.mony.ui.components.AccountLogoLibrary
import com.mahn.mony.ui.components.GoldLuxuryButton
import com.mahn.mony.ui.components.LuxuryBackdrop
import com.mahn.mony.ui.components.LuxuryCard

@Composable
fun CreateAccountScreen(
    viewModel: AuthViewModel,
    hasExistingAccounts: Boolean,
    onAccountCreated: () -> Unit,
    onBackToLogin: () -> Unit
) {
    val palette = LocalMahnPalette.current
    val authState by viewModel.authState.collectAsState()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedLogoId by remember { mutableStateOf(AccountLogoLibrary.logos.first().id) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }

    LuxuryBackdrop {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(AppMetadataConfig.APP_NAME, color = palette.primary, fontWeight = FontWeight.Black, fontSize = 24.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text("إنشاء حساب مالي جديد", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            Text("كل حساب معزول بالكامل ببياناته وثيمه الخاص", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(20.dp))

            LuxuryCard {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(92.dp).clickable { imagePicker.launch("image/*") },
                        shape = RoundedCornerShape(46.dp),
                        color = palette.surface,
                        border = BorderStroke(2.dp, palette.primary)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (pickedAvatarUri != null) {
                                AsyncImage(model = pickedAvatarUri, contentDescription = "الصورة المختارة", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = "اختيار صورة شخصية", tint = palette.primary, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(if (pickedAvatarUri == null) "اضغط لاختيار صورة شخصية واحدة (اختياري)" else "تم اختيار الصورة — تُحفظ داخل التطبيق فقط", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = username,
                        onValueChange = { if (it.length <= AppMetadataConfig.USERNAME_EXACT_LENGTH) { username = it; viewModel.clearMessages() } },
                        label = { Text("اسم المستخدم (6 أحرف بالضبط)") },
                        supportingText = { Text("${username.trim().length} / 6 أحرف") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.primary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { if (it.length <= AppMetadataConfig.PASSWORD_EXACT_LENGTH) { password = it; viewModel.clearMessages() } },
                        label = { Text("كلمة المرور (4 أحرف بالضبط)") },
                        supportingText = { Text("${password.length} / 4 أحرف — تُحفظ مشفّرة بالكامل") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.primary) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "إظهار أو إخفاء كلمة المرور")
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            LuxuryCard {
                Column {
                    Text("اختر شعار الحساب (شعار واحد من المكتبة)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
                        items(AccountLogoLibrary.logos) { logo ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(74.dp).clickable { selectedLogoId = logo.id }) {
                                AccountLogoBadge(logoId = logo.id, size = 54.dp, isSelected = selectedLogoId == logo.id)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(logo.arabicName, fontSize = 11.sp, maxLines = 1, color = if (selectedLogoId == logo.id) palette.primary else palette.textSecondary)
                            }
                        }
                    }
                }
            }

            if (authState.errorMessage != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(color = palette.expenseRed.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.expenseRed), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(authState.errorMessage!!, color = palette.expenseRed, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            if (authState.isLoading) {
                CircularProgressIndicator(color = palette.primary)
            } else {
                GoldLuxuryButton("إنشاء الحساب والدخول", onClick = { viewModel.createAccount(username, password, selectedLogoId, pickedAvatarUri, onAccountCreated) })
            }

            if (hasExistingAccounts) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = onBackToLogin, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("العودة إلى شاشة تسجيل الدخول", color = palette.primary)
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = {}, enabled = false) {
                    Text("يجب إنشاء حساب أولاً لاستخدام التطبيق", color = palette.textSecondary)
                }
            }
        }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/auth/LoginScreen.kt
package com.mahn.mony.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.components.*

@Composable
fun LoginScreen(viewModel: AuthViewModel, onLoginSuccess: () -> Unit, onCreateNewAccount: () -> Unit) {
    val palette = LocalMahnPalette.current
    val accounts by viewModel.allAccounts.collectAsState()
    val lastSelectedId by viewModel.lastSelectedAccountId.collectAsState()
    val authState by viewModel.authState.collectAsState()
    val selectedAccount = remember(accounts, lastSelectedId) { accounts.firstOrNull { it.accountId == lastSelectedId } ?: accounts.firstOrNull() }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(selectedAccount?.accountId) { password = "" }

    LuxuryBackdrop {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(AppMetadataConfig.APP_NAME, color = palette.primary, fontWeight = FontWeight.Black, fontSize = 26.sp)
            Text("بوابة الدخول الآمنة", style = MaterialTheme.typography.titleMedium, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(18.dp))

            if (accounts.size > 1) {
                Text("اختر الحساب:", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    items(accounts, key = { it.accountId }) { acc ->
                        val isSelected = acc.accountId == selectedAccount?.accountId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) palette.primary.copy(alpha = 0.18f) else palette.card,
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) palette.primary else palette.border),
                            modifier = Modifier.clickable { viewModel.selectAccountForLogin(acc.accountId) }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                AccountLogoBadge(logoId = acc.logoId, size = 28.dp, isSelected = isSelected)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(acc.username, color = if (isSelected) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (selectedAccount != null) {
                LuxuryCard(padding = 22.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AccountAvatarView(avatarPath = selectedAccount.avatarPath, size = 96.dp)
                            AccountLogoBadge(logoId = selectedAccount.logoId, size = 34.dp, isSelected = true)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(selectedAccount.username, style = MaterialTheme.typography.headlineMedium, color = palette.primary, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("أدخل كلمة المرور المكوّنة من 4 أحرف", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { if (it.length <= AppMetadataConfig.PASSWORD_EXACT_LENGTH) { password = it; viewModel.clearMessages() } },
                            label = { Text("كلمة المرور") },
                            supportingText = { Text("${password.length} / 4 أحرف") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.primary) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "إظهار أو إخفاء كلمة المرور")
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        if (authState.errorMessage != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(color = palette.expenseRed.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.expenseRed), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.expenseRed)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (authState.lockoutSecondsRemaining > 0L) "الحساب مقفل مؤقتاً: يرجى الانتظار ${authState.lockoutSecondsRemaining} ثانية" else authState.errorMessage!!,
                                        color = palette.expenseRed,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        if (authState.isLoading) {
                            CircularProgressIndicator(color = palette.primary)
                        } else {
                            GoldLuxuryButton("تسجيل الدخول", enabled = authState.lockoutSecondsRemaining == 0L) {
                                viewModel.login(selectedAccount.accountId, password, onLoginSuccess)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            OutlinedButton(onClick = onCreateNewAccount, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.border)) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = palette.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("إنشاء حساب جديد مستقل", color = palette.primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/home/DashboardShellScreen.kt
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
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/settings/AccountSettingsScreen.kt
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
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/navigation/MahnMonyNavGraph.kt
package com.mahn.mony.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.auth.AuthViewModel
import com.mahn.mony.ui.auth.CreateAccountScreen
import com.mahn.mony.ui.auth.LoginScreen
import com.mahn.mony.ui.components.GoldLuxuryButton
import com.mahn.mony.ui.components.LuxuryCard
import com.mahn.mony.ui.home.DashboardShellScreen
import com.mahn.mony.ui.settings.AccountSettingsScreen
import com.mahn.mony.ui.splash.CinematicSplashScreen

private object Routes {
    const val SPLASH = "splash"
    const val CREATE_ACCOUNT = "create_account"
    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
}

@Composable
fun MahnMonyNavGraph(authViewModel: AuthViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val allAccounts by authViewModel.allAccounts.collectAsState()
    val sessionLocked by authViewModel.sessionLocked.collectAsState()
    val autoLogoutTriggered by authViewModel.autoLogoutTriggered.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val palette = LocalMahnPalette.current

    LaunchedEffect(autoLogoutTriggered) {
        if (autoLogoutTriggered) {
            authViewModel.logout { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = Routes.SPLASH) {
            composable(Routes.SPLASH) {
                CinematicSplashScreen(
                    viewModel = authViewModel,
                    onNavigateToCreateAccount = { navController.navigate(Routes.CREATE_ACCOUNT) { popUpTo(Routes.SPLASH) { inclusive = true } } },
                    onNavigateToLogin = { navController.navigate(Routes.LOGIN) { popUpTo(Routes.SPLASH) { inclusive = true } } },
                    onNavigateToDashboard = { navController.navigate(Routes.DASHBOARD) { popUpTo(Routes.SPLASH) { inclusive = true } } }
                )
            }
            composable(Routes.CREATE_ACCOUNT) {
                CreateAccountScreen(
                    viewModel = authViewModel,
                    hasExistingAccounts = allAccounts.isNotEmpty(),
                    onAccountCreated = { navController.navigate(Routes.DASHBOARD) { popUpTo(0) { inclusive = true } } },
                    onBackToLogin = { navController.navigate(Routes.LOGIN) { popUpTo(Routes.CREATE_ACCOUNT) { inclusive = true } } }
                )
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    viewModel = authViewModel,
                    onLoginSuccess = { navController.navigate(Routes.DASHBOARD) { popUpTo(0) { inclusive = true } } },
                    onCreateNewAccount = { navController.navigate(Routes.CREATE_ACCOUNT) }
                )
            }
            composable(Routes.DASHBOARD) {
                DashboardShellScreen(
                    viewModel = authViewModel,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onLoggedOut = { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } }
                )
            }
            composable(Routes.SETTINGS) {
                AccountSettingsScreen(
                    viewModel = authViewModel,
                    onBack = { navController.popBackStack() },
                    onLoggedOut = { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } }
                )
            }
        }

        if (sessionLocked) {
            var unlockPass by remember { mutableStateOf("") }
            Box(modifier = Modifier.fillMaxSize().background(palette.background.copy(alpha = 0.96f)).padding(24.dp), contentAlignment = Alignment.Center) {
                LuxuryCard(padding = 22.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("تم قفل التطبيق تلقائياً", color = palette.primary, fontWeight = FontWeight.Black, fontSize = 20.sp)
                        Text("أدخل كلمة المرور (4 أحرف) للمتابعة", color = palette.textSecondary)
                        OutlinedTextField(
                            value = unlockPass,
                            onValueChange = { if (it.length <= AppMetadataConfig.PASSWORD_EXACT_LENGTH) { unlockPass = it; authViewModel.clearMessages() } },
                            label = { Text("كلمة المرور") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (authState.errorMessage != null) Text(authState.errorMessage!!, color = palette.expenseRed)
                        GoldLuxuryButton("فتح القفل", onClick = { authViewModel.unlockWithPassword(unlockPass); unlockPass = "" })
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { authViewModel.logout { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } } },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("تسجيل الخروج", color = palette.expenseRed) }
                    }
                }
            }
        }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/MahnMonyApp.kt
package com.mahn.mony

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MahnMonyApp : Application()
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/MainActivity.kt
package com.mahn.mony

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.mahn.mony.core.security.SessionLockManager
import com.mahn.mony.core.theme.MahnMonyTheme
import com.mahn.mony.ui.auth.AuthViewModel
import com.mahn.mony.ui.navigation.MahnMonyNavGraph
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var sessionLockManager: SessionLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val authViewModel: AuthViewModel = hiltViewModel()
            val uiConfig by authViewModel.uiConfig.collectAsState()
            MahnMonyTheme(uiConfig = uiConfig) {
                Surface(modifier = Modifier.fillMaxSize()) { MahnMonyNavGraph(authViewModel = authViewModel) }
            }
        }
    }

    override fun onStart() { super.onStart(); sessionLockManager.onAppForegrounded() }
    override fun onStop() { super.onStop(); sessionLockManager.onAppBackgrounded() }
    override fun onUserInteraction() { super.onUserInteraction(); sessionLockManager.markUserInteraction() }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/test/java/com/mahn/mony/core/security/PasswordHasherTest.kt
package com.mahn.mony.core.security

import org.junit.Assert.*
import org.junit.Test

class PasswordHasherTest {
    @Test
    fun passwordIsHashedWithSaltAndVerifiedCorrectly() {
        val raw = "A9#x"
        val h1 = PasswordHasher.hashPassword(raw)
        val h2 = PasswordHasher.hashPassword(raw)
        assertNotEquals(raw, h1.hashBase64)
        assertNotEquals(h1.hashBase64, h2.hashBase64)
        assertTrue(PasswordHasher.verifyPassword(raw, h1.hashBase64, h1.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("B9#x", h1.hashBase64, h1.saltBase64))
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/test/java/com/mahn/mony/data/repository/AccountValidationAndLockoutTest.kt
package com.mahn.mony.data.repository

import com.mahn.mony.core.security.SessionLockManager
import org.junit.Assert.*
import org.junit.Test

class AccountValidationAndLockoutTest {
    @Test
    fun usernameMustBeExactly6CharsAndPasswordExactly4Chars() {
        assertNull(AccountRepositoryImpl.validateCredentials("Mahn12", "9988"))
        assertNotNull(AccountRepositoryImpl.validateCredentials("Mahn1", "9988"))
        assertNotNull(AccountRepositoryImpl.validateCredentials("Mahn123", "9988"))
        assertNotNull(AccountRepositoryImpl.validateCredentials("Mahn12", "998"))
        assertNotNull(AccountRepositoryImpl.validateCredentials("Mahn12", "99887"))
    }

    @Test
    fun lockoutDurationEscalatesAfterRepeatedFailures() {
        assertEquals(0L, SessionLockManager.computeLockoutDurationMs(4))
        assertEquals(30_000L, SessionLockManager.computeLockoutDurationMs(5))
        assertEquals(120_000L, SessionLockManager.computeLockoutDurationMs(8))
        assertEquals(300_000L, SessionLockManager.computeLockoutDurationMs(10))
    }
}
EOF_MAHN

echo "✅ اكتمل part3.sh بنجاح"
