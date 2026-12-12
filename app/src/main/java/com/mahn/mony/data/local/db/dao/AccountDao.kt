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
