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
