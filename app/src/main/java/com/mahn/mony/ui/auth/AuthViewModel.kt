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
