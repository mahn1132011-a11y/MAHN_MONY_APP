package com.mahn.mony.data.repository

import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.security.PasswordHasher
import com.mahn.mony.core.security.SessionLockManager
import com.mahn.mony.core.theme.AnimationIntensity
import com.mahn.mony.core.theme.AppThemeId
import com.mahn.mony.core.theme.BackgroundStyle
import com.mahn.mony.core.theme.BalanceDisplayMode
import com.mahn.mony.core.theme.CardVisualStyle
import com.mahn.mony.core.theme.DashboardSection
import com.mahn.mony.core.theme.IconPackStyle
import com.mahn.mony.core.theme.MahnMonyUiConfig
import com.mahn.mony.core.theme.ThemeAppearanceMode
import com.mahn.mony.data.local.db.dao.AccountDao
import com.mahn.mony.data.local.db.entities.AccountPreferencesEntity
import com.mahn.mony.data.local.db.entities.ActivityLogEntity
import com.mahn.mony.data.local.db.entities.ExchangeRateSnapshotEntity
import com.mahn.mony.data.local.db.entities.UserAccountEntity
import com.mahn.mony.data.local.session.SessionStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class AccountRepositoryImpl @Inject constructor(
    private val accountDao: AccountDao,
    private val sessionStore: SessionStore
) : AccountRepository {

    override suspend fun hasAnyAccount(): Boolean = accountDao.getAccountCount() > 0
    override suspend fun getActiveAccountId(): String? = sessionStore.getActiveAccountId()
    override fun observeAllAccounts(): Flow<List<UserAccountEntity>> = accountDao.observeAllAccounts()

    override fun observeActiveAccount(): Flow<UserAccountEntity?> =
        sessionStore.activeAccountIdFlow.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else accountDao.observeAccount(id)
        }

    override fun observeActivePreferences(): Flow<AccountPreferencesEntity?> =
        sessionStore.activeAccountIdFlow.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else accountDao.observePreferences(id)
        }

    override fun observeUiConfig(): Flow<MahnMonyUiConfig> =
        observeActivePreferences().map { prefs -> prefs?.toUiConfig() ?: MahnMonyUiConfig() }

    override fun observeLastSelectedAccountId(): Flow<String?> = sessionStore.lastSelectedAccountIdFlow

    override fun observeRecentActivity(): Flow<List<ActivityLogEntity>> =
        sessionStore.activeAccountIdFlow.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else accountDao.observeRecentActivity(id)
        }

    override suspend fun selectAccountForLogin(accountId: String) {
        sessionStore.setLastSelectedAccountId(accountId)
    }

    override suspend fun createAccount(
        username: String,
        password: String,
        logoId: String,
        avatarPath: String?
    ): AccountActionResult<UserAccountEntity> {
        val cleanUser = username.trim()
        validateCredentials(cleanUser, password)?.let { return AccountActionResult.Error(it) }

        if (accountDao.getAccountByUsername(cleanUser) != null) {
            return AccountActionResult.Error("اسم المستخدم مستخدم مسبقاً، يرجى اختيار اسم آخر مكوّن من 6 أحرف")
        }

        val hashed = PasswordHasher.hashPassword(password)
        val accountId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val account = UserAccountEntity(
            accountId = accountId,
            username = cleanUser,
            passwordHash = hashed.hashBase64,
            passwordSalt = hashed.saltBase64,
            avatarPath = avatarPath,
            logoId = logoId,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        accountDao.createAccountWithDefaults(
            account = account,
            preferences = AccountPreferencesEntity(accountId = accountId),
            initialExchangeRate = ExchangeRateSnapshotEntity(accountId = accountId, usdToSyp = 0.0, eurToSyp = 0.0, effectiveAtEpochMs = now),
            initialLog = ActivityLogEntity(accountId = accountId, actionType = "ACCOUNT_CREATED", descriptionArabic = "تم إنشاء الحساب المالي ($cleanUser) بنجاح")
        )
        sessionStore.setActiveAccountId(accountId)
        return AccountActionResult.Success(account)
    }

    override suspend fun login(accountId: String, password: String): AccountActionResult<UserAccountEntity> {
        val account = accountDao.getAccountById(accountId) ?: return AccountActionResult.Error("الحساب غير موجود")
        val now = System.currentTimeMillis()
        if (account.lockedUntilEpochMs > now) {
            val remainingSec = ((account.lockedUntilEpochMs - now) / 1000L).coerceAtLeast(1L)
            return AccountActionResult.Error("تم قفل الحساب مؤقتاً لحمايتك بعد محاولات خاطئة متكررة. يرجى الانتظار $remainingSec ثانية.", remainingSec)
        }
        if (password.length != AppMetadataConfig.PASSWORD_EXACT_LENGTH) {
            return AccountActionResult.Error("كلمة المرور يجب أن تتكوّن من 4 أحرف بالضبط")
        }

        val valid = PasswordHasher.verifyPassword(password, account.passwordHash, account.passwordSalt)
        if (!valid) {
            val newAttempts = account.failedLoginAttempts + 1
            val lockDuration = SessionLockManager.computeLockoutDurationMs(newAttempts)
            val lockedUntil = if (lockDuration > 0L) now + lockDuration else 0L
            accountDao.updateLoginSecurityState(account.accountId, newAttempts, lockedUntil, now)
            accountDao.insertActivityLog(ActivityLogEntity(accountId = account.accountId, actionType = "LOGIN_FAILED", descriptionArabic = "محاولة تسجيل دخول فاشلة (المحاولة رقم $newAttempts)"))
            return if (lockDuration > 0L) {
                val sec = lockDuration / 1000L
                AccountActionResult.Error("تنبيه أمان: محاولات خاطئة متكررة! تم قفل الحساب مؤقتاً لمدة $sec ثانية.", sec)
            } else {
                AccountActionResult.Error("كلمة المرور غير صحيحة. متبقي ${(5 - newAttempts).coerceAtLeast(1)} محاولات قبل القفل المؤقت.")
            }
        }

        accountDao.updateLoginSecurityState(account.accountId, 0, 0L, now)
        accountDao.insertActivityLog(ActivityLogEntity(accountId = account.accountId, actionType = "LOGIN_SUCCESS", descriptionArabic = "تم تسجيل الدخول إلى الحساب بنجاح"))
        sessionStore.setActiveAccountId(account.accountId)
        return AccountActionResult.Success(accountDao.getAccountById(account.accountId) ?: account)
    }

    override suspend fun verifyActivePassword(password: String): AccountActionResult<Unit> {
        val activeId = sessionStore.getActiveAccountId() ?: return AccountActionResult.Error("لا توجد جلسة نشطة")
        return when (val res = login(activeId, password)) {
            is AccountActionResult.Success -> AccountActionResult.Success(Unit)
            is AccountActionResult.Error -> res
        }
    }

    override suspend fun logout() {
        val activeId = sessionStore.getActiveAccountId()
        if (!activeId.isNullOrBlank()) {
            accountDao.insertActivityLog(ActivityLogEntity(accountId = activeId, actionType = "LOGOUT", descriptionArabic = "تم تسجيل الخروج من الحساب"))
        }
        sessionStore.setActiveAccountId(null)
    }

    override suspend fun updateUsername(accountId: String, newUsername: String): AccountActionResult<Unit> {
        val clean = newUsername.trim()
        if (clean.length != AppMetadataConfig.USERNAME_EXACT_LENGTH) return AccountActionResult.Error("اسم المستخدم يجب أن يتكوّن من 6 أحرف بالضبط")
        val existing = accountDao.getAccountByUsername(clean)
        if (existing != null && existing.accountId != accountId) return AccountActionResult.Error("اسم المستخدم هذا محجوز لحساب آخر")
        val current = accountDao.getAccountById(accountId) ?: return AccountActionResult.Error("الحساب غير موجود")
        accountDao.updateAccount(current.copy(username = clean, updatedAtEpochMs = System.currentTimeMillis(), syncVersion = current.syncVersion + 1))
        accountDao.insertActivityLog(ActivityLogEntity(accountId = accountId, actionType = "USERNAME_CHANGED", descriptionArabic = "تم تغيير اسم المستخدم إلى ($clean)"))
        return AccountActionResult.Success(Unit)
    }

    override suspend fun updatePassword(accountId: String, currentPassword: String, newPassword: String): AccountActionResult<Unit> {
        if (newPassword.length != AppMetadataConfig.PASSWORD_EXACT_LENGTH) return AccountActionResult.Error("كلمة المرور الجديدة يجب أن تتكوّن من 4 أحرف بالضبط")
        val current = accountDao.getAccountById(accountId) ?: return AccountActionResult.Error("الحساب غير موجود")
        if (!PasswordHasher.verifyPassword(currentPassword, current.passwordHash, current.passwordSalt)) {
            return AccountActionResult.Error("كلمة المرور الحالية غير صحيحة")
        }
        val hashed = PasswordHasher.hashPassword(newPassword)
        accountDao.updateAccount(current.copy(passwordHash = hashed.hashBase64, passwordSalt = hashed.saltBase64, updatedAtEpochMs = System.currentTimeMillis(), syncVersion = current.syncVersion + 1))
        accountDao.insertActivityLog(ActivityLogEntity(accountId = accountId, actionType = "PASSWORD_CHANGED", descriptionArabic = "تم تحديث كلمة المرور بنجاح"))
        return AccountActionResult.Success(Unit)
    }

    override suspend fun updateAvatarAndLogo(accountId: String, avatarPath: String?, logoId: String): AccountActionResult<Unit> {
        val current = accountDao.getAccountById(accountId) ?: return AccountActionResult.Error("الحساب غير موجود")
        accountDao.updateAccount(current.copy(avatarPath = avatarPath, logoId = logoId, updatedAtEpochMs = System.currentTimeMillis(), syncVersion = current.syncVersion + 1))
        accountDao.insertActivityLog(ActivityLogEntity(accountId = accountId, actionType = "PROFILE_VISUALS_UPDATED", descriptionArabic = "تم تحديث الصورة الشخصية أو شعار الحساب"))
        return AccountActionResult.Success(Unit)
    }

    override suspend fun updatePreferences(accountId: String, transform: (AccountPreferencesEntity) -> AccountPreferencesEntity): AccountActionResult<Unit> {
        val current = accountDao.getPreferences(accountId) ?: AccountPreferencesEntity(accountId = accountId)
        accountDao.upsertPreferences(transform(current).copy(updatedAtEpochMs = System.currentTimeMillis()))
        return AccountActionResult.Success(Unit)
    }

    companion object {
        fun validateCredentials(username: String, password: String): String? {
            if (username.length != AppMetadataConfig.USERNAME_EXACT_LENGTH) return "يجب أن يتكوّن اسم المستخدم من 6 أحرف بالضبط (الحالي: ${username.length})"
            if (username.contains(" ")) return "اسم المستخدم لا يجب أن يحتوي على مسافات"
            if (password.length != AppMetadataConfig.PASSWORD_EXACT_LENGTH) return "يجب أن تتكوّن كلمة المرور من 4 أحرف بالضبط (الحالي: ${password.length})"
            return null
        }
    }
}

private fun AccountPreferencesEntity.toUiConfig(): MahnMonyUiConfig {
    val parsedOrder = sectionOrderCsv.split(",")
        .mapNotNull { runCatching { DashboardSection.valueOf(it) }.getOrNull() }
        .distinct()
        .let { list -> list + DashboardSection.entries.filterNot { it in list } }
    return MahnMonyUiConfig(
        themeId = runCatching { AppThemeId.valueOf(themeId) }.getOrDefault(AppThemeId.BLACK_GOLD),
        appearanceMode = runCatching { ThemeAppearanceMode.valueOf(appearanceMode) }.getOrDefault(ThemeAppearanceMode.DARK),
        backgroundStyle = runCatching { BackgroundStyle.valueOf(backgroundStyle) }.getOrDefault(BackgroundStyle.RADIAL_GLOW),
        cardStyle = runCatching { CardVisualStyle.valueOf(cardStyle) }.getOrDefault(CardVisualStyle.METALLIC_3D),
        balanceDisplayMode = runCatching { BalanceDisplayMode.valueOf(balanceDisplayMode) }.getOrDefault(BalanceDisplayMode.FULL),
        animationIntensity = runCatching { AnimationIntensity.valueOf(animationIntensity) }.getOrDefault(AnimationIntensity.CINEMATIC_3D),
        iconPackStyle = runCatching { IconPackStyle.valueOf(iconPackStyle) }.getOrDefault(IconPackStyle.FILLED_3D),
        sectionOrder = parsedOrder
    )
}
