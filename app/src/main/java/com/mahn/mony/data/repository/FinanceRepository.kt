package com.mahn.mony.data.repository

import com.mahn.mony.core.finance.AppCurrency
import com.mahn.mony.data.local.db.entities.*
import kotlinx.coroutines.flow.Flow

interface FinanceRepository {
    suspend fun ensureDefaultsForAccount(accountId: String)
    fun observeLatestExchangeRate(accountId: String): Flow<ExchangeRateSnapshotEntity?>
    fun observeExchangeRateHistory(accountId: String): Flow<List<ExchangeRateSnapshotEntity>>
    suspend fun saveExchangeRates(accountId: String, usdToSyp: Double, eurToSyp: Double): AccountActionResult<Unit>
    fun observeWallets(accountId: String): Flow<List<WalletEntity>>
    suspend fun createWallet(accountId: String, name: String, walletType: String, iconKey: String, currency: AppCurrency, initialBalance: Double): AccountActionResult<Unit>
    suspend fun updateWallet(accountId: String, walletId: String, name: String, iconKey: String): AccountActionResult<Unit>
    suspend fun deleteWallet(accountId: String, walletId: String): AccountActionResult<Unit>
    fun observeCategories(accountId: String): Flow<List<CategoryEntity>>
    suspend fun createCategory(accountId: String, name: String, flowType: String, iconKey: String, colorHex: Long): AccountActionResult<Unit>
    suspend fun updateCategory(accountId: String, categoryId: String, name: String): AccountActionResult<Unit>
    suspend fun deleteCategory(accountId: String, categoryId: String): AccountActionResult<Unit>
    fun observeTransactions(accountId: String): Flow<List<TransactionEntity>>
    suspend fun addTransaction(accountId: String, walletId: String, categoryId: String, flowType: String, amount: Double, currency: AppCurrency, note: String?, attachmentPath: String?, occurredAtEpochMs: Long): AccountActionResult<Unit>
    suspend fun updateTransaction(accountId: String, transactionId: String, walletId: String, categoryId: String, amount: Double, currency: AppCurrency, note: String?, attachmentPath: String?, occurredAtEpochMs: Long): AccountActionResult<Unit>
    suspend fun deleteTransaction(accountId: String, transactionId: String): AccountActionResult<Unit>
    fun observeTransfers(accountId: String): Flow<List<WalletTransferEntity>>
    suspend fun transferBetweenWallets(accountId: String, fromWalletId: String, toWalletId: String, sentAmount: Double, note: String?): AccountActionResult<Unit>
}
