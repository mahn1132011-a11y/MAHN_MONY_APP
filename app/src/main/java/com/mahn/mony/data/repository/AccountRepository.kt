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
