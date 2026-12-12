#!/usr/bin/env bash
set -e

mkdir -p app/src/main/java/com/mahn/mony/core/storage
mkdir -p app/src/main/java/com/mahn/mony/data/local/db/dao
mkdir -p app/src/main/java/com/mahn/mony/data/local/db
mkdir -p app/src/main/java/com/mahn/mony/data/repository
mkdir -p app/src/main/java/com/mahn/mony/di

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/storage/PrivateMediaManager.kt
package com.mahn.mony.core.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrivateMediaManager @Inject constructor(@ApplicationContext private val context: Context) {
    private fun ensureVaultDir(accountId: String): File {
        val root = File(context.filesDir, "private_vault")
        if (!root.exists()) root.mkdirs()
        val noMedia = File(root, ".nomedia")
        if (!noMedia.exists()) noMedia.createNewFile()
        val accountDir = File(root, accountId)
        if (!accountDir.exists()) accountDir.mkdirs()
        return accountDir
    }

    suspend fun saveProfileAvatar(accountId: String, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = ensureVaultDir(accountId)
            dir.listFiles { file -> file.name.startsWith("avatar_") }?.forEach { it.delete() }
            val dest = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            dest.absolutePath
        } catch (_: Exception) { null }
    }

    fun createPrivateCameraOutput(accountId: String, prefix: String): Pair<File, Uri> {
        val dir = ensureVaultDir(accountId)
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    suspend fun copyPickedAttachment(accountId: String, sourceUri: Uri, prefix: String): String? = withContext(Dispatchers.IO) {
        try {
            val dir = ensureVaultDir(accountId)
            val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            dest.absolutePath
        } catch (_: Exception) { null }
    }

    fun deleteAccountMedia(accountId: String) {
        val dir = File(File(context.filesDir, "private_vault"), accountId)
        if (dir.exists()) dir.deleteRecursively()
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/local/db/dao/FinanceDao.kt
package com.mahn.mony.data.local.db.dao

import androidx.room.*
import com.mahn.mony.data.local.db.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    @Query("SELECT * FROM exchange_rate_snapshots WHERE accountId = :accountId ORDER BY effectiveAtEpochMs DESC LIMIT 1")
    fun observeLatestExchangeRate(accountId: String): Flow<ExchangeRateSnapshotEntity?>

    @Query("SELECT * FROM exchange_rate_snapshots WHERE accountId = :accountId ORDER BY effectiveAtEpochMs DESC LIMIT 1")
    suspend fun getLatestExchangeRate(accountId: String): ExchangeRateSnapshotEntity?

    @Query("SELECT * FROM exchange_rate_snapshots WHERE accountId = :accountId ORDER BY effectiveAtEpochMs DESC LIMIT 30")
    fun observeExchangeRateHistory(accountId: String): Flow<List<ExchangeRateSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExchangeRate(snapshot: ExchangeRateSnapshotEntity)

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

    @Query("SELECT * FROM categories WHERE accountId = :accountId AND isDeleted = 0 ORDER BY isDefault DESC, name ASC")
    fun observeCategories(accountId: String): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories WHERE accountId = :accountId AND isDeleted = 0")
    suspend fun getCategoryCount(accountId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Query("UPDATE categories SET isDeleted = 1, updatedAtEpochMs = :now WHERE categoryId = :categoryId AND accountId = :accountId")
    suspend fun softDeleteCategory(accountId: String, categoryId: String, now: Long = System.currentTimeMillis())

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
    suspend fun updateTransactionAndAdjustWallets(oldTx: TransactionEntity, newTx: TransactionEntity, log: ActivityLogEntity) {
        if (!oldTx.isScheduled && oldTx.isConfirmed) {
            val revertDelta = if (oldTx.flowType == "INCOME") -oldTx.amount else oldTx.amount
            adjustWalletBalance(oldTx.accountId, oldTx.walletId, revertDelta, newTx.updatedAtEpochMs)
        }
        updateTransaction(newTx)
        if (!newTx.isScheduled && newTx.isConfirmed) {
            val applyDelta = if (newTx.flowType == "INCOME") newTx.amount else -newTx.amount
            adjustWalletBalance(newTx.accountId, newTx.walletId, applyDelta, newTx.updatedAtEpochMs)
        }
        insertActivityLog(log)
    }

    @Transaction
    suspend fun deleteTransactionAndRevertWallet(tx: TransactionEntity, log: ActivityLogEntity) {
        val now = System.currentTimeMillis()
        softDeleteTransaction(tx.accountId, tx.transactionId, now)
        if (!tx.isScheduled && tx.isConfirmed) {
            val revertDelta = if (tx.flowType == "INCOME") -tx.amount else tx.amount
            adjustWalletBalance(tx.accountId, tx.walletId, revertDelta, now)
        }
        insertActivityLog(log)
    }

    @Transaction
    suspend fun recordWalletTransfer(transfer: WalletTransferEntity, log: ActivityLogEntity) {
        insertTransfer(transfer)
        adjustWalletBalance(transfer.accountId, transfer.fromWalletId, -transfer.sentAmount, transfer.occurredAtEpochMs)
        adjustWalletBalance(transfer.accountId, transfer.toWalletId, transfer.receivedAmount, transfer.occurredAtEpochMs)
        insertActivityLog(log)
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/local/db/MahnMonyDatabase.kt
package com.mahn.mony.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mahn.mony.data.local.db.dao.AccountDao
import com.mahn.mony.data.local.db.dao.FinanceDao
import com.mahn.mony.data.local.db.entities.*

@Database(
    entities = [
        UserAccountEntity::class, AccountPreferencesEntity::class, ExchangeRateSnapshotEntity::class,
        WalletEntity::class, CategoryEntity::class, TransactionEntity::class,
        WalletTransferEntity::class, ActivityLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MahnMonyDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun financeDao(): FinanceDao
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/repository/FinanceRepository.kt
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
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/repository/FinanceRepositoryImpl.kt
package com.mahn.mony.data.repository

import com.mahn.mony.core.finance.AppCurrency
import com.mahn.mony.core.finance.CurrencyConverter
import com.mahn.mony.data.local.db.dao.FinanceDao
import com.mahn.mony.data.local.db.entities.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FinanceRepositoryImpl @Inject constructor(private val financeDao: FinanceDao) : FinanceRepository {
    override suspend fun ensureDefaultsForAccount(accountId: String) {
        if (financeDao.getCategoryCount(accountId) > 0) return
        financeDao.insertCategories(listOf(
            CategoryEntity(accountId = accountId, name = "راتب", flowType = "INCOME", iconKey = "PAYMENTS", colorHex = 0xFF10B981, isDefault = true),
            CategoryEntity(accountId = accountId, name = "هدية", flowType = "INCOME", iconKey = "CARD_GIFT", colorHex = 0xFFF59E0B, isDefault = true),
            CategoryEntity(accountId = accountId, name = "عمل إضافي", flowType = "INCOME", iconKey = "WORK", colorHex = 0xFF38BDF8, isDefault = true),
            CategoryEntity(accountId = accountId, name = "مصدر آخر", flowType = "INCOME", iconKey = "CATEGORY", colorHex = 0xFFA855F7, isDefault = true),
            CategoryEntity(accountId = accountId, name = "الطعام", flowType = "EXPENSE", iconKey = "RESTAURANT", colorHex = 0xFFF59E0B, isDefault = true),
            CategoryEntity(accountId = accountId, name = "الشراب", flowType = "EXPENSE", iconKey = "CAFE", colorHex = 0xFF38BDF8, isDefault = true),
            CategoryEntity(accountId = accountId, name = "الملابس", flowType = "EXPENSE", iconKey = "CHECKROOM", colorHex = 0xFF22C55E, isDefault = true),
            CategoryEntity(accountId = accountId, name = "المواصلات", flowType = "EXPENSE", iconKey = "CAR", colorHex = 0xFF3B82F6, isDefault = true),
            CategoryEntity(accountId = accountId, name = "الدراسة", flowType = "EXPENSE", iconKey = "SCHOOL", colorHex = 0xFF8B5CF6, isDefault = true),
            CategoryEntity(accountId = accountId, name = "الصحة", flowType = "EXPENSE", iconKey = "MEDICAL", colorHex = 0xFFEF4444, isDefault = true),
            CategoryEntity(accountId = accountId, name = "الترفيه", flowType = "EXPENSE", iconKey = "MOVIE", colorHex = 0xFFEC4899, isDefault = true),
            CategoryEntity(accountId = accountId, name = "المشتريات", flowType = "EXPENSE", iconKey = "SHOPPING", colorHex = 0xFF14B8A6, isDefault = true),
            CategoryEntity(accountId = accountId, name = "المنزل", flowType = "EXPENSE", iconKey = "HOME", colorHex = 0xFFF97316, isDefault = true),
            CategoryEntity(accountId = accountId, name = "أخرى", flowType = "EXPENSE", iconKey = "MORE", colorHex = 0xFFA855F7, isDefault = true)
        ))
    }

    override fun observeLatestExchangeRate(accountId: String): Flow<ExchangeRateSnapshotEntity?> = financeDao.observeLatestExchangeRate(accountId)
    override fun observeExchangeRateHistory(accountId: String): Flow<List<ExchangeRateSnapshotEntity>> = financeDao.observeExchangeRateHistory(accountId)

    override suspend fun saveExchangeRates(accountId: String, usdToSyp: Double, eurToSyp: Double): AccountActionResult<Unit> {
        if (usdToSyp <= 0.0 || eurToSyp <= 0.0) return AccountActionResult.Error("يرجى إدخال أسعار صرف صحيحة أكبر من الصفر للدولار واليورو")
        financeDao.insertExchangeRate(ExchangeRateSnapshotEntity(accountId = accountId, usdToSyp = usdToSyp, eurToSyp = eurToSyp))
        financeDao.insertActivityLog(ActivityLogEntity(accountId = accountId, actionType = "EXCHANGE_RATE_UPDATED", descriptionArabic = "تحديث سعر الصرف: 1$ = ${usdToSyp.toLong()} ل.س | 1€ = ${eurToSyp.toLong()} ل.س"))
        return AccountActionResult.Success(Unit)
    }

    override fun observeWallets(accountId: String): Flow<List<WalletEntity>> = financeDao.observeWallets(accountId)

    override suspend fun createWallet(accountId: String, name: String, walletType: String, iconKey: String, currency: AppCurrency, initialBalance: Double): AccountActionResult<Unit> {
        val clean = name.trim()
        if (clean.isEmpty()) return AccountActionResult.Error("يرجى إدخال اسم المحفظة")
        if (initialBalance < 0.0) return AccountActionResult.Error("لا يمكن أن يكون الرصيد الابتدائي سالباً")
        financeDao.insertWallet(WalletEntity(accountId = accountId, name = clean, walletType = walletType, iconKey = iconKey, currencyCode = currency.code, balance = initialBalance))
        financeDao.insertActivityLog(ActivityLogEntity(accountId = accountId, actionType = "WALLET_CREATED", descriptionArabic = "إنشاء محفظة ($clean) بعملة ${currency.arabicName}"))
        return AccountActionResult.Success(Unit)
    }

    override suspend fun updateWallet(accountId: String, walletId: String, name: String, iconKey: String): AccountActionResult<Unit> {
        val clean = name.trim()
        if (clean.isEmpty()) return AccountActionResult.Error("يرجى إدخال اسم المحفظة")
        val existing = financeDao.getWalletById(accountId, walletId) ?: return AccountActionResult.Error("المحفظة غير موجودة")
        financeDao.updateWallet(existing.copy(name = clean, iconKey = iconKey, updatedAtEpochMs = System.currentTimeMillis()))
        return AccountActionResult.Success(Unit)
    }

    override suspend fun deleteWallet(accountId: String, walletId: String): AccountActionResult<Unit> {
        financeDao.softDeleteWallet(accountId, walletId)
        financeDao.insertActivityLog(ActivityLogEntity(accountId = accountId, actionType = "WALLET_DELETED", descriptionArabic = "تم حذف محفظة مالية"))
        return AccountActionResult.Success(Unit)
    }

    override fun observeCategories(accountId: String): Flow<List<CategoryEntity>> = financeDao.observeCategories(accountId)

    override suspend fun createCategory(accountId: String, name: String, flowType: String, iconKey: String, colorHex: Long): AccountActionResult<Unit> {
        val clean = name.trim()
        if (clean.isEmpty()) return AccountActionResult.Error("يرجى إدخال الاسم")
        financeDao.insertCategory(CategoryEntity(accountId = accountId, name = clean, flowType = flowType, iconKey = iconKey, colorHex = colorHex, isDefault = false))
        return AccountActionResult.Success(Unit)
    }

    override suspend fun updateCategory(accountId: String, categoryId: String, name: String): AccountActionResult<Unit> {
        val clean = name.trim()
        if (clean.isEmpty()) return AccountActionResult.Error("يرجى إدخال الاسم")
        financeDao.insertCategory(CategoryEntity(categoryId = categoryId, accountId = accountId, name = clean, flowType = "EXPENSE", iconKey = "CATEGORY", colorHex = 0xFFD4AF37, isDefault = false))
        return AccountActionResult.Success(Unit)
    }

    override suspend fun deleteCategory(accountId: String, categoryId: String): AccountActionResult<Unit> {
        financeDao.softDeleteCategory(accountId, categoryId)
        return AccountActionResult.Success(Unit)
    }

    override fun observeTransactions(accountId: String): Flow<List<TransactionEntity>> = financeDao.observeTransactions(accountId)

    override suspend fun addTransaction(accountId: String, walletId: String, categoryId: String, flowType: String, amount: Double, currency: AppCurrency, note: String?, attachmentPath: String?, occurredAtEpochMs: Long): AccountActionResult<Unit> {
        if (amount <= 0.0) return AccountActionResult.Error("المبلغ يجب أن يكون أكبر من الصفر")
        val wallet = financeDao.getWalletById(accountId, walletId) ?: return AccountActionResult.Error("يرجى اختيار محفظة صالحة")
        val rate = financeDao.getLatestExchangeRate(accountId)
        val usdToSyp = rate?.usdToSyp ?: 0.0
        val eurToSyp = rate?.eurToSyp ?: 0.0
        val walletCurrency = AppCurrency.fromCode(wallet.currencyCode)
        if ((currency != walletCurrency || currency != AppCurrency.SYP) && (usdToSyp <= 0.0 || eurToSyp <= 0.0)) {
            return AccountActionResult.Error("يرجى إدخال أسعار الصرف في الإعدادات أولاً للتحويل بدقة")
        }
        val amountInWallet = CurrencyConverter.convert(amount, currency, walletCurrency, usdToSyp, eurToSyp)
        val amountInSyp = CurrencyConverter.toSyp(amount, currency, usdToSyp, eurToSyp)
        val tx = TransactionEntity(
            transactionId = UUID.randomUUID().toString(),
            accountId = accountId, walletId = walletId, categoryId = categoryId, flowType = flowType,
            amount = amountInWallet, currencyCode = walletCurrency.code,
            usdToSypAtTime = usdToSyp, eurToSypAtTime = eurToSyp, amountInSypAtTime = amountInSyp,
            note = buildNote(note, amount, currency, walletCurrency), attachmentPath = attachmentPath, occurredAtEpochMs = occurredAtEpochMs
        )
        val label = if (flowType == "INCOME") "تسجيل دخل" else "تسجيل مصروف"
        financeDao.recordTransactionAndUpdateWallet(tx, ActivityLogEntity(accountId = accountId, actionType = flowType, descriptionArabic = "$label: ${CurrencyConverter.format(amount, currency)} (${wallet.name})"))
        return AccountActionResult.Success(Unit)
    }

    override suspend fun updateTransaction(accountId: String, transactionId: String, walletId: String, categoryId: String, amount: Double, currency: AppCurrency, note: String?, attachmentPath: String?, occurredAtEpochMs: Long): AccountActionResult<Unit> {
        if (amount <= 0.0) return AccountActionResult.Error("المبلغ يجب أن يكون أكبر من الصفر")
        val oldTx = financeDao.getTransactionById(accountId, transactionId) ?: return AccountActionResult.Error("المعاملة غير موجودة")
        val wallet = financeDao.getWalletById(accountId, walletId) ?: return AccountActionResult.Error("المحفظة غير موجودة")
        val rate = financeDao.getLatestExchangeRate(accountId)
        val usdToSyp = rate?.usdToSyp ?: oldTx.usdToSypAtTime
        val eurToSyp = rate?.eurToSyp ?: oldTx.eurToSypAtTime
        val walletCurrency = AppCurrency.fromCode(wallet.currencyCode)
        val newTx = oldTx.copy(
            walletId = walletId, categoryId = categoryId,
            amount = CurrencyConverter.convert(amount, currency, walletCurrency, usdToSyp, eurToSyp),
            currencyCode = walletCurrency.code, usdToSypAtTime = usdToSyp, eurToSypAtTime = eurToSyp,
            amountInSypAtTime = CurrencyConverter.toSyp(amount, currency, usdToSyp, eurToSyp),
            note = note, attachmentPath = attachmentPath ?: oldTx.attachmentPath, occurredAtEpochMs = occurredAtEpochMs, updatedAtEpochMs = System.currentTimeMillis()
        )
        financeDao.updateTransactionAndAdjustWallets(oldTx, newTx, ActivityLogEntity(accountId = accountId, actionType = "TX_UPDATED", descriptionArabic = "تم تعديل معاملة مالية"))
        return AccountActionResult.Success(Unit)
    }

    override suspend fun deleteTransaction(accountId: String, transactionId: String): AccountActionResult<Unit> {
        val tx = financeDao.getTransactionById(accountId, transactionId) ?: return AccountActionResult.Error("المعاملة غير موجودة")
        financeDao.deleteTransactionAndRevertWallet(tx, ActivityLogEntity(accountId = accountId, actionType = "TX_DELETED", descriptionArabic = "تم حذف معاملة وإرجاع أثرها للمحفظة"))
        return AccountActionResult.Success(Unit)
    }

    override fun observeTransfers(accountId: String): Flow<List<WalletTransferEntity>> = financeDao.observeTransfers(accountId)

    override suspend fun transferBetweenWallets(accountId: String, fromWalletId: String, toWalletId: String, sentAmount: Double, note: String?): AccountActionResult<Unit> {
        if (fromWalletId == toWalletId) return AccountActionResult.Error("اختر محفظة مستقبلة مختلفة عن المرسلة")
        if (sentAmount <= 0.0) return AccountActionResult.Error("مبلغ التحويل يجب أن يكون أكبر من الصفر")
        val fromWallet = financeDao.getWalletById(accountId, fromWalletId) ?: return AccountActionResult.Error("المحفظة المرسلة غير موجودة")
        val toWallet = financeDao.getWalletById(accountId, toWalletId) ?: return AccountActionResult.Error("المحفظة المستقبلة غير موجودة")
        if (fromWallet.balance < sentAmount) return AccountActionResult.Error("رصيد المحفظة المرسلة (${fromWallet.name}) غير كافٍ للتحويل")
        val fromCur = AppCurrency.fromCode(fromWallet.currencyCode)
        val toCur = AppCurrency.fromCode(toWallet.currencyCode)
        val rate = financeDao.getLatestExchangeRate(accountId)
        val usdToSyp = rate?.usdToSyp ?: 0.0
        val eurToSyp = rate?.eurToSyp ?: 0.0
        if (fromCur != toCur && (usdToSyp <= 0.0 || eurToSyp <= 0.0)) return AccountActionResult.Error("يرجى إدخال أسعار الصرف أولاً للتحويل بين عملتين مختلفتين")
        val received = CurrencyConverter.convert(sentAmount, fromCur, toCur, usdToSyp, eurToSyp)
        financeDao.recordWalletTransfer(
            WalletTransferEntity(accountId = accountId, fromWalletId = fromWalletId, toWalletId = toWalletId, sentAmount = sentAmount, sentCurrency = fromCur.code, receivedAmount = received, receivedCurrency = toCur.code, usdToSypAtTime = usdToSyp, eurToSypAtTime = eurToSyp, note = note),
            ActivityLogEntity(accountId = accountId, actionType = "WALLET_TRANSFER", descriptionArabic = "تحويل ${CurrencyConverter.format(sentAmount, fromCur)} من (${fromWallet.name}) إلى (${toWallet.name})")
        )
        return AccountActionResult.Success(Unit)
    }

    private fun buildNote(userNote: String?, origAmount: Double, origCur: AppCurrency, walletCur: AppCurrency): String? {
        val clean = userNote?.trim().orEmpty()
        return if (origCur != walletCur) {
            val tag = "الأصل: ${CurrencyConverter.format(origAmount, origCur)}"
            if (clean.isEmpty()) tag else "$clean • $tag"
        } else clean.ifEmpty { null }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/di/AppModule.kt
package com.mahn.mony.di

import android.content.Context
import androidx.room.Room
import com.mahn.mony.data.local.db.MahnMonyDatabase
import com.mahn.mony.data.local.db.dao.AccountDao
import com.mahn.mony.data.local.db.dao.FinanceDao
import com.mahn.mony.data.repository.*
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

    @Provides fun provideAccountDao(db: MahnMonyDatabase): AccountDao = db.accountDao()
    @Provides fun provideFinanceDao(db: MahnMonyDatabase): FinanceDao = db.financeDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository
    @Binds @Singleton abstract fun bindFinanceRepository(impl: FinanceRepositoryImpl): FinanceRepository
}
EOF_MAHN

echo "✅ اكتمل fix_phase2.sh بنجاح"
