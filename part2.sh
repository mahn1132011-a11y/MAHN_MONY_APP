#!/usr/bin/env bash
set -e

mkdir -p app/src/main/java/com/mahn/mony/data/local/db/dao
mkdir -p app/src/main/java/com/mahn/mony/data/local/db/entities
mkdir -p app/src/main/java/com/mahn/mony/data/local/session
mkdir -p app/src/main/java/com/mahn/mony/data/repository
mkdir -p app/src/main/java/com/mahn/mony/di
mkdir -p app/src/main/java/com/mahn/mony/ui/components
mkdir -p app/src/main/java/com/mahn/mony/ui/splash

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/local/db/entities/AccountEntities.kt
package com.mahn.mony.data.local.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mahn.mony.core.theme.AnimationIntensity
import com.mahn.mony.core.theme.AppThemeId
import com.mahn.mony.core.theme.BackgroundStyle
import com.mahn.mony.core.theme.BalanceDisplayMode
import com.mahn.mony.core.theme.CardVisualStyle
import com.mahn.mony.core.theme.DashboardSection
import com.mahn.mony.core.theme.IconPackStyle
import com.mahn.mony.core.theme.ThemeAppearanceMode
import java.util.UUID

@Entity(
    tableName = "user_accounts",
    indices = [
        Index(value = ["username"], unique = true),
        Index(value = ["syncId"], unique = true)
    ]
)
data class UserAccountEntity(
    @PrimaryKey val accountId: String = UUID.randomUUID().toString(),
    val username: String,
    val passwordHash: String,
    val passwordSalt: String,
    val avatarPath: String? = null,
    val logoId: String = "CROWN_GOLD",
    val failedLoginAttempts: Int = 0,
    val lockedUntilEpochMs: Long = 0L,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val syncVersion: Long = 1L,
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "account_preferences",
    foreignKeys = [
        ForeignKey(
            entity = UserAccountEntity::class,
            parentColumns = ["accountId"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AccountPreferencesEntity(
    @PrimaryKey val accountId: String,
    val themeId: String = AppThemeId.BLACK_GOLD.name,
    val appearanceMode: String = ThemeAppearanceMode.DARK.name,
    val backgroundStyle: String = BackgroundStyle.RADIAL_GLOW.name,
    val cardStyle: String = CardVisualStyle.METALLIC_3D.name,
    val balanceDisplayMode: String = BalanceDisplayMode.FULL.name,
    val animationIntensity: String = AnimationIntensity.CINEMATIC_3D.name,
    val iconPackStyle: String = IconPackStyle.FILLED_3D.name,
    val sectionOrderCsv: String = DashboardSection.entries.joinToString(",") { it.name },
    val primaryDisplayCurrency: String = "SYP",
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.65f,
    val autoLockSeconds: Int = 120,
    val autoLogoutMinutes: Int = 15,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/local/db/entities/FinancialCoreEntities.kt
package com.mahn.mony.data.local.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "exchange_rate_snapshots",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "effectiveAtEpochMs"])]
)
data class ExchangeRateSnapshotEntity(
    @PrimaryKey val rateId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val usdToSyp: Double,
    val eurToSyp: Double,
    val effectiveAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wallets",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId"])]
)
data class WalletEntity(
    @PrimaryKey val walletId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val name: String,
    val walletType: String,
    val iconKey: String,
    val currencyCode: String,
    val balance: Double = 0.0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "categories",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "flowType"])]
)
data class CategoryEntity(
    @PrimaryKey val categoryId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val name: String,
    val flowType: String,
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "transactions",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "occurredAtEpochMs"]), Index(value = ["syncId"], unique = true)]
)
data class TransactionEntity(
    @PrimaryKey val transactionId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val walletId: String,
    val categoryId: String,
    val flowType: String,
    val amount: Double,
    val currencyCode: String,
    val usdToSypAtTime: Double,
    val eurToSypAtTime: Double,
    val amountInSypAtTime: Double,
    val note: String? = null,
    val attachmentPath: String? = null,
    val isScheduled: Boolean = false,
    val isConfirmed: Boolean = true,
    val occurredAtEpochMs: Long,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "wallet_transfers",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "occurredAtEpochMs"])]
)
data class WalletTransferEntity(
    @PrimaryKey val transferId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val fromWalletId: String,
    val toWalletId: String,
    val sentAmount: Double,
    val sentCurrency: String,
    val receivedAmount: Double,
    val receivedCurrency: String,
    val usdToSypAtTime: Double,
    val eurToSypAtTime: Double,
    val note: String? = null,
    val occurredAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "activity_logs",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "createdAtEpochMs"])]
)
data class ActivityLogEntity(
    @PrimaryKey val logId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val actionType: String,
    val descriptionArabic: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/local/db/dao/AccountDao.kt
package com.mahn.mony.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.mahn.mony.data.local.db.entities.AccountPreferencesEntity
import com.mahn.mony.data.local.db.entities.ActivityLogEntity
import com.mahn.mony.data.local.db.entities.ExchangeRateSnapshotEntity
import com.mahn.mony.data.local.db.entities.UserAccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT COUNT(*) FROM user_accounts WHERE isDeleted = 0")
    suspend fun getAccountCount(): Int

    @Query("SELECT * FROM user_accounts WHERE isDeleted = 0 ORDER BY createdAtEpochMs ASC")
    fun observeAllAccounts(): Flow<List<UserAccountEntity>>

    @Query("SELECT * FROM user_accounts WHERE isDeleted = 0 ORDER BY createdAtEpochMs ASC")
    suspend fun getAllAccounts(): List<UserAccountEntity>

    @Query("SELECT * FROM user_accounts WHERE accountId = :accountId AND isDeleted = 0 LIMIT 1")
    fun observeAccount(accountId: String): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_accounts WHERE accountId = :accountId AND isDeleted = 0 LIMIT 1")
    suspend fun getAccountById(accountId: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE username = :username AND isDeleted = 0 LIMIT 1")
    suspend fun getAccountByUsername(username: String): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: UserAccountEntity)

    @Update
    suspend fun updateAccount(account: UserAccountEntity)

    @Query("SELECT * FROM account_preferences WHERE accountId = :accountId LIMIT 1")
    fun observePreferences(accountId: String): Flow<AccountPreferencesEntity?>

    @Query("SELECT * FROM account_preferences WHERE accountId = :accountId LIMIT 1")
    suspend fun getPreferences(accountId: String): AccountPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(prefs: AccountPreferencesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExchangeRateSnapshot(snapshot: ExchangeRateSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity)

    @Query("SELECT * FROM activity_logs WHERE accountId = :accountId ORDER BY createdAtEpochMs DESC LIMIT 20")
    fun observeRecentActivity(accountId: String): Flow<List<ActivityLogEntity>>

    @Query("UPDATE user_accounts SET failedLoginAttempts = :attempts, lockedUntilEpochMs = :lockedUntil, updatedAtEpochMs = :now WHERE accountId = :accountId")
    suspend fun updateLoginSecurityState(accountId: String, attempts: Int, lockedUntil: Long, now: Long = System.currentTimeMillis())

    @Transaction
    suspend fun createAccountWithDefaults(
        account: UserAccountEntity,
        preferences: AccountPreferencesEntity,
        initialExchangeRate: ExchangeRateSnapshotEntity,
        initialLog: ActivityLogEntity
    ) {
        insertAccount(account)
        upsertPreferences(preferences)
        insertExchangeRateSnapshot(initialExchangeRate)
        insertActivityLog(initialLog)
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/local/db/MahnMonyDatabase.kt
package com.mahn.mony.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mahn.mony.data.local.db.dao.AccountDao
import com.mahn.mony.data.local.db.entities.AccountPreferencesEntity
import com.mahn.mony.data.local.db.entities.ActivityLogEntity
import com.mahn.mony.data.local.db.entities.CategoryEntity
import com.mahn.mony.data.local.db.entities.ExchangeRateSnapshotEntity
import com.mahn.mony.data.local.db.entities.TransactionEntity
import com.mahn.mony.data.local.db.entities.UserAccountEntity
import com.mahn.mony.data.local.db.entities.WalletEntity
import com.mahn.mony.data.local.db.entities.WalletTransferEntity

@Database(
    entities = [
        UserAccountEntity::class,
        AccountPreferencesEntity::class,
        ExchangeRateSnapshotEntity::class,
        WalletEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        WalletTransferEntity::class,
        ActivityLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MahnMonyDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/local/session/SessionStore.kt
package com.mahn.mony.data.local.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mahn.mony.core.security.KeystoreCryptoManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore by preferencesDataStore(name = "mahn_mony_secure_session")

@Singleton
class SessionStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoManager: KeystoreCryptoManager
) {
    private object Keys {
        val LAST_SELECTED_ACCOUNT_ID = stringPreferencesKey("enc_last_account_id")
        val ACTIVE_LOGGED_IN_ACCOUNT_ID = stringPreferencesKey("enc_active_account_id")
    }

    val activeAccountIdFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_LOGGED_IN_ACCOUNT_ID]?.let { cryptoManager.decrypt(it) }
    }

    val lastSelectedAccountIdFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.LAST_SELECTED_ACCOUNT_ID]?.let { cryptoManager.decrypt(it) }
    }

    suspend fun getActiveAccountId(): String? = activeAccountIdFlow.first()

    suspend fun setLastSelectedAccountId(accountId: String) {
        val encrypted = cryptoManager.encrypt(accountId)
        context.sessionDataStore.edit { it[Keys.LAST_SELECTED_ACCOUNT_ID] = encrypted }
    }

    suspend fun setActiveAccountId(accountId: String?) {
        context.sessionDataStore.edit { prefs ->
            if (accountId == null) {
                prefs.remove(Keys.ACTIVE_LOGGED_IN_ACCOUNT_ID)
            } else {
                val enc = cryptoManager.encrypt(accountId)
                prefs[Keys.ACTIVE_LOGGED_IN_ACCOUNT_ID] = enc
                prefs[Keys.LAST_SELECTED_ACCOUNT_ID] = enc
            }
        }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/repository/AccountRepository.kt
package com.mahn.mony.data.repository

import com.mahn.mony.core.theme.MahnMonyUiConfig
import com.mahn.mony.data.local.db.entities.AccountPreferencesEntity
import com.mahn.mony.data.local.db.entities.ActivityLogEntity
import com.mahn.mony.data.local.db.entities.UserAccountEntity
import kotlinx.coroutines.flow.Flow

sealed class AccountActionResult<out T> {
    data class Success<T>(val data: T) : AccountActionResult<T>()
    data class Error(val messageArabic: String, val lockedRemainingSeconds: Long = 0L) : AccountActionResult<Nothing>()
}

interface AccountRepository {
    suspend fun hasAnyAccount(): Boolean
    suspend fun getActiveAccountId(): String?
    fun observeAllAccounts(): Flow<List<UserAccountEntity>>
    fun observeActiveAccount(): Flow<UserAccountEntity?>
    fun observeActivePreferences(): Flow<AccountPreferencesEntity?>
    fun observeUiConfig(): Flow<MahnMonyUiConfig>
    fun observeLastSelectedAccountId(): Flow<String?>
    fun observeRecentActivity(): Flow<List<ActivityLogEntity>>
    suspend fun selectAccountForLogin(accountId: String)
    suspend fun createAccount(username: String, password: String, logoId: String, avatarPath: String?): AccountActionResult<UserAccountEntity>
    suspend fun login(accountId: String, password: String): AccountActionResult<UserAccountEntity>
    suspend fun verifyActivePassword(password: String): AccountActionResult<Unit>
    suspend fun logout()
    suspend fun updateUsername(accountId: String, newUsername: String): AccountActionResult<Unit>
    suspend fun updatePassword(accountId: String, currentPassword: String, newPassword: String): AccountActionResult<Unit>
    suspend fun updateAvatarAndLogo(accountId: String, avatarPath: String?, logoId: String): AccountActionResult<Unit>
    suspend fun updatePreferences(accountId: String, transform: (AccountPreferencesEntity) -> AccountPreferencesEntity): AccountActionResult<Unit>
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/repository/AccountRepositoryImpl.kt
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
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/di/AppModule.kt
package com.mahn.mony.di

import android.content.Context
import androidx.room.Room
import com.mahn.mony.data.local.db.MahnMonyDatabase
import com.mahn.mony.data.local.db.dao.AccountDao
import com.mahn.mony.data.repository.AccountRepository
import com.mahn.mony.data.repository.AccountRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MahnMonyDatabase =
        Room.databaseBuilder(context, MahnMonyDatabase::class.java, "mahn_mony_secure.db").build()

    @Provides
    fun provideAccountDao(db: MahnMonyDatabase): AccountDao = db.accountDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/components/AccountLogoLibrary.kt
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
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/components/LuxuryComponents.kt
package com.mahn.mony.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mahn.mony.core.theme.BackgroundStyle
import com.mahn.mony.core.theme.CardVisualStyle
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.core.theme.LocalMahnUiConfig
import java.io.File

@Composable
fun LuxuryBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val palette = LocalMahnPalette.current
    val uiConfig = LocalMahnUiConfig.current
    Box(modifier = modifier.fillMaxSize().background(palette.background)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (uiConfig.backgroundStyle) {
                BackgroundStyle.RADIAL_GLOW -> {
                    drawCircle(Brush.radialGradient(listOf(palette.primary.copy(alpha = 0.20f), Color.Transparent), Offset(size.width * 0.2f, size.height * 0.12f), size.width * 0.9f), size.width * 0.9f, Offset(size.width * 0.2f, size.height * 0.12f))
                    drawCircle(Brush.radialGradient(listOf(palette.secondary.copy(alpha = 0.14f), Color.Transparent), Offset(size.width * 0.85f, size.height * 0.85f), size.width * 0.8f), size.width * 0.8f, Offset(size.width * 0.85f, size.height * 0.85f))
                }
                BackgroundStyle.METALLIC_MESH -> {
                    var x = 0f; while (x < size.width) { drawLine(palette.primary.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f); x += 64f }
                    var y = 0f; while (y < size.height) { drawLine(palette.primary.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f); y += 64f }
                }
                BackgroundStyle.STARFIELD -> {
                    for (i in 1..42) {
                        val px = ((i * 197) % 100) / 100f * size.width
                        val py = ((i * 313) % 100) / 100f * size.height
                        drawCircle(palette.accentGlow.copy(alpha = if (i % 2 == 0) 0.35f else 0.18f), if (i % 3 == 0) 2.8f else 1.4f, Offset(px, py))
                    }
                }
                BackgroundStyle.SOLID_CLEAN -> Unit
            }
        }
        content()
    }
}

@Composable
fun LuxuryCard(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable BoxScope.() -> Unit) {
    val palette = LocalMahnPalette.current
    val uiConfig = LocalMahnUiConfig.current
    val shape = RoundedCornerShape(22.dp)
    val cardBrush = when (uiConfig.cardStyle) {
        CardVisualStyle.METALLIC_3D -> Brush.linearGradient(listOf(palette.card, palette.surface.copy(alpha = 0.96f), palette.primary.copy(alpha = 0.12f)))
        CardVisualStyle.GLASSMORPHIC -> Brush.linearGradient(listOf(palette.surface.copy(alpha = 0.68f), palette.card.copy(alpha = 0.52f)))
        CardVisualStyle.LUXURY_BORDERED -> Brush.linearGradient(listOf(palette.surface, palette.card))
        CardVisualStyle.SOFT_ELEVATED -> Brush.linearGradient(listOf(palette.card, palette.card))
    }
    val borderStroke = when (uiConfig.cardStyle) {
        CardVisualStyle.LUXURY_BORDERED -> BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.72f))
        CardVisualStyle.METALLIC_3D -> BorderStroke(1.dp, palette.border)
        CardVisualStyle.GLASSMORPHIC -> BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
        CardVisualStyle.SOFT_ELEVATED -> BorderStroke(0.5.dp, palette.border.copy(alpha = 0.4f))
    }
    val elevation = when (uiConfig.cardStyle) {
        CardVisualStyle.METALLIC_3D -> 12.dp
        CardVisualStyle.SOFT_ELEVATED -> 8.dp
        CardVisualStyle.LUXURY_BORDERED -> 6.dp
        CardVisualStyle.GLASSMORPHIC -> 2.dp
    }
    Surface(modifier = modifier.fillMaxWidth().shadow(elevation, shape, ambientColor = palette.primary), shape = shape, color = Color.Transparent, border = borderStroke) {
        Box(modifier = Modifier.background(cardBrush).padding(padding), content = content)
    }
}

@Composable
fun GoldLuxuryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val palette = LocalMahnPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = palette.card.copy(alpha = 0.5f)),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                if (enabled) Brush.horizontalGradient(listOf(palette.primary, palette.secondary))
                else Brush.horizontalGradient(listOf(palette.card, palette.card))
            ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, color = if (enabled) Color(0xFF0A0A0A) else palette.textSecondary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
    }
}

@Composable
fun AccountAvatarView(avatarPath: String?, size: Dp = 64.dp) {
    val palette = LocalMahnPalette.current
    val hasValidFile = !avatarPath.isNullOrBlank() && File(avatarPath).exists()
    Box(modifier = Modifier.size(size).clip(CircleShape).background(palette.card).border(2.dp, palette.primary, CircleShape), contentAlignment = Alignment.Center) {
        if (hasValidFile) {
            AsyncImage(model = File(avatarPath!!), contentDescription = "صورة الحساب الشخصية", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(imageVector = Icons.Rounded.Person, contentDescription = "صورة افتراضية", tint = palette.primary, modifier = Modifier.size(size * 0.52f))
        }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/splash/CinematicSplashScreen.kt
package com.mahn.mony.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.auth.AuthViewModel
import com.mahn.mony.ui.auth.SplashDestination
import kotlinx.coroutines.delay

@Composable
fun CinematicSplashScreen(
    onNavigateToCreateAccount: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val palette = LocalMahnPalette.current
    val rotationAnim = remember { Animatable(-28f) }
    val scaleAnim = remember { Animatable(0.62f) }
    val glowAnim = remember { Animatable(0.2f) }
    var showWelcome by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.triggerSplashStartupSound()
        rotationAnim.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
        scaleAnim.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        glowAnim.animateTo(1f, tween(600))
        showWelcome = true
        delay(2000L)
        when (viewModel.resolveStartDestination()) {
            SplashDestination.CREATE_ACCOUNT -> onNavigateToCreateAccount()
            SplashDestination.LOGIN -> onNavigateToLogin()
            SplashDestination.DASHBOARD -> onNavigateToDashboard()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF040508), palette.background, Color(0xFF070A12)))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(listOf(palette.primary.copy(alpha = 0.28f * glowAnim.value), Color.Transparent), Offset(size.width / 2f, size.height * 0.42f), size.width * 0.72f),
                center = Offset(size.width / 2f, size.height * 0.42f),
                radius = size.width * 0.72f
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier.size(132.dp)
                    .graphicsLayer { rotationY = rotationAnim.value; scaleX = scaleAnim.value; scaleY = scaleAnim.value; cameraDistance = 12f * density }
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(palette.primary, palette.secondary)))
                    .border(2.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Rounded.WorkspacePremium, contentDescription = AppMetadataConfig.APP_NAME, tint = Color(0xFF0A0A0A), modifier = Modifier.size(72.dp))
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = AppMetadataConfig.APP_NAME, style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Black), color = palette.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "الإدارة المالية الشخصية الفاخرة", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(32.dp))
            AnimatedVisibility(visible = showWelcome, enter = fadeIn(tween(450)) + scaleIn(tween(450))) {
                Text(text = "مرحباً", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
    }
}
EOF_MAHN

echo "✅ اكتمل part2.sh بنجاح"
