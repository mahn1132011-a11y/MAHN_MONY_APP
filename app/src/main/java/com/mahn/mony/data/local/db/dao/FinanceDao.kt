package com.mahn.mony.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.mahn.mony.data.local.db.entities.ActivityLogEntity
import com.mahn.mony.data.local.db.entities.CategoryEntity
import com.mahn.mony.data.local.db.entities.ExchangeRateSnapshotEntity
import com.mahn.mony.data.local.db.entities.TransactionEntity
import com.mahn.mony.data.local.db.entities.WalletEntity
import com.mahn.mony.data.local.db.entities.WalletTransferEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    // أسعار الصرف
    @Query("SELECT * FROM exchange_rate_snapshots WHERE accountId = :accountId ORDER BY effectiveAtEpochMs DESC LIMIT 1")
    fun observeLatestExchangeRate(accountId: String): Flow<ExchangeRateSnapshotEntity?>

    @Query("SELECT * FROM exchange_rate_snapshots WHERE accountId = :accountId ORDER BY effectiveAtEpochMs DESC LIMIT 1")
    suspend fun getLatestExchangeRate(accountId: String): ExchangeRateSnapshotEntity?

    @Query("SELECT * FROM exchange_rate_snapshots WHERE accountId = :accountId ORDER BY effectiveAtEpochMs DESC LIMIT 30")
    fun observeExchangeRateHistory(accountId: String): Flow<List<ExchangeRateSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExchangeRate(snapshot: ExchangeRateSnapshotEntity)

    // المحافظ
    @Query("SELECT * FROM wallets WHERE accountId = :accountId AND isDeleted = 0 ORDER BY createdAtEpochMs ASC")
    fun observeWallets(accountId: String): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets WHERE walletId = :walletId AND accountId = :accountId AND isDeleted = 0 LIMIT 1")
    suspend fun getWalletById(accountId: String, walletId: String): WalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: WalletEntity)

    @Update
    suspend fun updateWallet(wallet: WalletEntity)

    @Query("UPDATE wallets SET balance = balance + :delta, updatedAtEpochMs = :now WHERE walletId = :walletId AND accountId = :accountId")
    suspend fun adjustWalletBalance(accountId: String, walletId: String, delta: Double, now: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET isDeleted = 1, updatedAtEpochMs = :now WHERE walletId = :walletId AND accountId = :accountId")
    suspend fun softDeleteWallet(accountId: String, walletId: String, now: Long = System.currentTimeMillis())

    // التصنيفات ومصادر الدخل
    @Query("SELECT * FROM categories WHERE accountId = :accountId AND isDeleted = 0 ORDER BY isDefault DESC, name ASC")
    fun observeCategories(accountId: String): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories WHERE accountId = :accountId AND isDeleted = 0")
    suspend fun getCategoryCount(accountId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("UPDATE categories SET isDeleted = 1, updatedAtEpochMs = :now WHERE categoryId = :categoryId AND accountId = :accountId")
    suspend fun softDeleteCategory(accountId: String, categoryId: String, now: Long = System.currentTimeMillis())

    // المعاملات (الدخل والمصروفات)
    @Query("SELECT * FROM transactions WHERE accountId = :accountId AND isDeleted = 0 ORDER BY occurredAtEpochMs DESC")
    fun observeTransactions(accountId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE transactionId = :txId AND accountId = :accountId AND isDeleted = 0 LIMIT 1")
    suspend fun getTransactionById(accountId: String, txId: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity)

    @Update
    suspend fun updateTransaction(tx: TransactionEntity)

    @Query("UPDATE transactions SET isDeleted = 1, updatedAtEpochMs = :now WHERE transactionId = :txId AND accountId = :accountId")
    suspend fun softDeleteTransaction(accountId: String, txId: String, now: Long = System.currentTimeMillis())

    // التحويلات بين المحافظ
    @Query("SELECT * FROM wallet_transfers WHERE accountId = :accountId AND isDeleted = 0 ORDER BY occurredAtEpochMs DESC")
    fun observeTransfers(accountId: String): Flow<List<WalletTransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransfer(transfer: WalletTransferEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity)

    @Transaction
    suspend fun recordTransactionAndUpdateWallet(tx: TransactionEntity, log: ActivityLogEntity) {
        insertTransaction(tx)
        if (!tx.isScheduled && tx.isConfirmed) {
            val delta = if (tx.flowType == "INCOME") tx.amount else -tx.amount
            adjustWalletBalance(tx.accountId, tx.walletId, delta, tx.updatedAtEpochMs)
        }
        insertActivityLog(log)
    }

    @Transaction
    suspend fun updateTransactionAndAdjustWallets(
        oldTx: TransactionEntity,
        newTx: TransactionEntity,
        log: ActivityLogEntity
    ) {
        if (!oldTx.isScheduled && oldTx.isConfirmed) {
            val revertDelta = if (oldTx.flowType == "INCOME") -oldTx.amount else oldTx.amount
            adjustWalletBalance(oldTx.accountId, oldTx.walletId, revertDelta, newTx.updatedAtEpochMs)
        }
        updateTransaction(newTx)
     
