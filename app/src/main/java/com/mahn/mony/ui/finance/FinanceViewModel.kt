package com.mahn.mony.ui.finance

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mahn.mony.core.audio.SoundEffectManager
import com.mahn.mony.core.finance.AppCurrency
import com.mahn.mony.core.finance.AutoCategoryClassifier
import com.mahn.mony.core.finance.CurrencyConverter
import com.mahn.mony.core.storage.PrivateMediaManager
import com.mahn.mony.data.local.db.entities.CategoryEntity
import com.mahn.mony.data.local.db.entities.ExchangeRateSnapshotEntity
import com.mahn.mony.data.local.db.entities.TransactionEntity
import com.mahn.mony.data.local.db.entities.WalletEntity
import com.mahn.mony.data.local.db.entities.WalletTransferEntity
import com.mahn.mony.data.repository.AccountActionResult
import com.mahn.mony.data.repository.AccountRepository
import com.mahn.mony.data.repository.FinanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class CategoryExpenseSlice(
    val categoryName: String,
    val colorHex: Long,
    val amountSyp: Double,
    val percentage: Float
)

data class FinanceDashboardSummary(
    val totalBalanceSyp: Double = 0.0,
    val totalBalanceUsd: Double = 0.0,
    val totalBalanceEur: Double = 0.0,
    val totalIncomeSyp: Double = 0.0,
    val totalExpenseSyp: Double = 0.0,
    val netDifferenceSyp: Double = 0.0,
    val usdToSyp: Double = 0.0,
    val eurToSyp: Double = 0.0,
    val walletCount: Int = 0,
    val expenseSlices: List<CategoryExpenseSlice> = emptyList(),
    val highExpenseAlert: Boolean = false
)

data class FinanceFeedbackState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val financeRepository: FinanceRepository,
    private val privateMediaManager: PrivateMediaManager,
    private val soundEffectManager: SoundEffectManager
) : ViewModel() {

    private val activeAccountIdFlow: StateFlow<String?> = accountRepository.observeActiveAccount()
        .map { it?.accountId }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val wallets: StateFlow<List<WalletEntity>> = activeAccountIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else financeRepository.observeWallets(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = activeAccountIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else financeRepository.observeCategories(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = activeAccountIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else financeRepository.observeTransactions(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transfers: StateFlow<List<WalletTransferEntity>> = activeAccountIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else financeRepository.observeTransfers(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestExchangeRate: StateFlow<ExchangeRateSnapshotEntity?> = activeAccountIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(null) else financeRepository.observeLatestExchangeRate(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val exchangeRateHistory: StateFlow<List<ExchangeRateSnapshotEntity>> = activeAccountIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else financeRepository.observeExchangeRateHistory(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _displayCurrency = MutableStateFlow(AppCurrency.SYP)
    val displayCurrency: StateFlow<AppCurrency> = _displayCurrency.asStateFlow()

    private val _feedback = MutableStateFlow(FinanceFeedbackState())
    val feedback: StateFlow<FinanceFeedbackState> = _feedback.asStateFlow()

    val summary: StateFlow<FinanceDashboardSummary> = combine(
        wallets,
        transactions,
        categories,
        latestExchangeRate
    ) { walletList, txList, catList, rate ->
        val usd = rate?.usdToSyp ?: 0.0
        val eur = rate?.eurToSyp ?: 0.0

        val totalBalSyp = walletList.sumOf { w ->
            CurrencyConverter.toSyp(w.balance, AppCurrency.fromCode(w.currencyCode), usd, eur)
        }
        val totalBalUsd = CurrencyConverter.fromSyp(totalBalSyp, AppCurrency.USD, usd, eur)
        val totalBalEur = CurrencyConverter.fromSyp(totalBalSyp, AppCurrency.EUR, usd, eur)

        val confirmedTx = txList.filter { !it.isScheduled && it.isConfirmed }
        val totalIncSyp = confirmedTx.filter { it.flowType == "INCOME" }.sumOf { it.amountInSypAtTime }
        val totalExpSyp = confirmedTx.filter { it.flowType == "EXPENSE" }.sumOf { it.amountInSypAtTime }

        val catMap = catList.associateBy { it.categoryId }
        val expenseByCat = confirmedTx
            .filter { it.flowType == "EXPENSE" }
            .groupBy { it.categoryId }
            .map { (catId, list) ->
                val cat = catMap[catId]
                val sumSyp = list.sumOf { it.amountInSypAtTime }
                Triple(cat?.name ?: "أخرى", cat?.colorHex ?: 0xFFA855F7, sumSyp)
            }
            .sortedByDescending { it.third }

        val slices = if (totalExpSyp > 0.0) {
            expenseByCat.map { (name, color, sum) ->
                CategoryExpenseSlice(name, color, sum, ((sum / totalExpSyp) * 100.0).toFloat())
            }
        } else {
            emptyList()
        }

        FinanceDashboardSummary(
            totalBalanceSyp = totalBalSyp,
            totalBalanceUsd = totalBalUsd,
            totalBalanceEur = totalBalEur,
            totalIncomeSyp = totalIncSyp,
            totalExpenseSyp = totalExpSyp,
            netDifferenceSyp = totalIncSyp - totalExpSyp,
            usdToSyp = usd,
            eurToSyp = eur,
            walletCount = walletList.size,
            expenseSlices = slices,
            highExpenseAlert = totalIncSyp > 0.0 && totalExpSyp > totalIncSyp * 0.85
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FinanceDashboardSummary())

    init {
        viewModelScope.launch {
            activeAccountIdFlow.collect { accountId ->
                if (!accountId.isNullOrBlank()) {
                    financeRepository.ensureDefaultsForAccount(accountId)
                }
            }
        }
    }

    fun toggleQuickCurrency() {
        _displayCurrency.value = when (_displayCurrency.value) {
            AppCurrency.SYP -> AppCurrency.USD
            AppCurrency.USD -> AppCurrency.EUR
            AppCurrency.EUR -> AppCurrency.SYP
        }
    }

    fun setDisplayCurrency(currency: AppCurrency) {
        _displayCurrency.value = currency
    }

    fun clearFeedback() {
        _feedback.value = FinanceFeedbackState()
    }

    fun suggestExpenseCategory(note: String): CategoryEntity? {
        val expenseCats = categories.value.filter { it.flowType == "EXPENSE" }
        return AutoCategoryClassifier.suggestCategory(note, expenseCats)
    }

    fun preparePrivateCameraPhoto(prefix: String): Pair<File, Uri>? {
        val id = activeAccountIdFlow.value ?: return null
        return privateMediaManager.createPrivateCameraOutput(id, prefix)
    }

    suspend fun importPickedAttachment(uri: Uri, prefix: String): String? {
        val id = activeAccountIdFlow.value ?: return null
        return privateMediaManager.copyPickedAttachment(id, uri, prefix)
    }

    fun saveExchangeRates(usdToSyp: Double, eurToSyp: Double, onDone: () -> Unit = {}) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            handleResult(financeRepository.saveExchangeRates(id, usdToSyp, eurToSyp), "تم حفظ أسعار الصرف وتحديثها", onDone)
        }
    }

    fun createWallet(name: String, walletType: String, iconKey: String, currency: AppCurrency, initialBalance: Double, onDone: () -> Unit = {}) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            handleResult(financeRepository.createWallet(id, name, walletType, iconKey, currency, initialBalance), "تم إنشاء المحفظة بنجاح", onDone)
        }
    }

    fun updateWallet(walletId: String, name: String, iconKey: String, onDone: () -> Unit = {}) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            handleResult(financeRepository.updateWallet(id, walletId, name, iconKey), "تم تعديل المحفظة بنجاح", onDone)
        }
    }

    fun deleteWallet(walletId: String) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            handleResult(financeRepository.deleteWallet(id, walletId), "تم حذف المحفظة")
        }
    }

    fun createCategory(name: String, flowType: String, colorHex: Long) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            handleResult(financeRepository.createCategory(id, name, flowType, "CUSTOM", colorHex), "تم إضافة التصنيف بنجاح")
        }
    }

    fun deleteCategory(categoryId: String) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            handleResult(financeRepository.deleteCategory(id, categoryId), "تم حذف التصنيف")
        }
    }

    fun addTransaction(
        walletId: String,
        categoryId: String,
        flowType: String,
        amount: Double,
        currency: AppCurrency,
        note: String?,
        attachmentPath: String?,
        occurredAtEpochMs: Long = System.currentTimeMillis(),
        onDone: () -> Unit = {}
    ) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            val msg = if (flowType == "INCOME") "تم تسجيل الدخل وتحديث رصيد المحفظة" else "تم تسجيل المصروف وتحديث رصيد المحفظة"
            handleResult(
                financeRepository.addTransaction(id, walletId, categoryId, flowType, amount, currency, note, attachmentPath, occurredAtEpochMs),
                msg,
                onDone
            )
        }
    }

    fun updateTransaction(
        transactionId: String,
        walletId: String,
        categoryId: String,
        amount: Double,
        currency: AppCurrency,
        note: String?,
        attachmentPath: String?,
        occurredAtEpochMs: Long,
        onDone: () -> Unit = {}
    ) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            handleResult(
                financeRepository.updateTransaction(id, transactionId, walletId, categoryId, amount, currency, note, attachmentPath, occurredAtEpochMs),
                "تم تعديل المعاملة بنجاح",
                onDone
            )
        }
    }

    fun deleteTransaction(transactionId: String) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            handleResult(financeRepository.deleteTransaction(id, transactionId), "تم حذف المعاملة وإعادة تعديل الرصيد")
        }
    }

    fun transferBetweenWallets(fromWalletId: String, toWalletId: String, sentAmount: Double, note: String?, onDone: () -> Unit = {}) {
        val id = activeAccountIdFlow.value ?: return
        viewModelScope.launch {
            handleResult(
                financeRepository.transferBetweenWallets(id, fromWalletId, toWalletId, sentAmount, note),
                "تم تحويل الأموال بين المحافظ بنجاح (دون احتسابه كمصروف)",
                onDone
            )
        }
    }

    private fun handleResult(result: AccountActionResult<Unit>, successMsg: String, onDone: () -> Unit = {}) {
        when (result) {
            is AccountActionResult.Success -> {
                soundEffectManager.playSuccessChime()
                _feedback.value = FinanceFeedbackState(successMessage = successMsg)
                onDone()
            }
            is AccountActionResult.Error -> {
                soundEffectManager.playErrorTone()
                _feedback.value = FinanceFeedbackState(errorMessage = result.messageArabic)
            }
        }
    }
}
