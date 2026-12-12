#!/usr/bin/env bash
set -e

mkdir -p app/src/main/java/com/mahn/mony/ui/finance
mkdir -p app/src/main/java/com/mahn/mony/ui/navigation
mkdir -p app/src/test/java/com/mahn/mony/core/finance

# ---------------------------------------------------------
# 1. شاشة الدخل والمصروفات الكاملة (مع الكاميرا والتصنيف التلقائي والإحصائيات)
# ---------------------------------------------------------
cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/finance/TransactionsScreen.kt
package com.mahn.mony.ui.finance

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mahn.mony.core.finance.AppCurrency
import com.mahn.mony.core.finance.CurrencyConverter
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.data.local.db.entities.TransactionEntity
import com.mahn.mony.ui.components.GoldLuxuryButton
import com.mahn.mony.ui.components.LuxuryBackdrop
import com.mahn.mony.ui.components.LuxuryCard
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

private enum class ExpenseStatPeriod(val arabicName: String, val days: Long) {
    DAY("اليوم", 1L),
    WEEK("الأسبوع", 7L),
    MONTH("الشهر", 30L),
    YEAR("السنة", 365L)
}

@Composable
fun TransactionsScreen(
    flowType: String,
    financeViewModel: FinanceViewModel,
    onOpenCurtain: () -> Unit,
    onNavigateToWallets: () -> Unit,
    onNavigateToRates: () -> Unit
) {
    val isIncome = flowType == "INCOME"
    val accent = if (isIncome) Color(0xFF10B981) else Color(0xFFEF4444)
    val palette = LocalMahnPalette.current
    val scope = rememberCoroutineScope()

    val wallets by financeViewModel.wallets.collectAsState()
    val categories by financeViewModel.categories.collectAsState()
    val allTransactions by financeViewModel.transactions.collectAsState()
    val latestRate by financeViewModel.latestExchangeRate.collectAsState()
    val feedback by financeViewModel.feedback.collectAsState()

    val filteredCategories = remember(categories, flowType) { categories.filter { it.flowType == flowType } }
    val catMap = remember(categories) { categories.associateBy { it.categoryId } }
    val walletMap = remember(wallets) { wallets.associateBy { it.walletId } }

    var searchQuery by remember { mutableStateOf("") }
    var selectedPeriod by remember { mutableStateOf(ExpenseStatPeriod.MONTH) }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }

    val flowTransactions = remember(allTransactions, flowType, searchQuery, catMap, walletMap) {
        val q = searchQuery.trim().lowercase()
        allTransactions.filter { it.flowType == flowType }.filter { tx ->
            if (q.isEmpty()) true
            else {
                val catName = catMap[tx.categoryId]?.name?.lowercase().orEmpty()
                val walletName = walletMap[tx.walletId]?.name?.lowercase().orEmpty()
                val note = tx.note?.lowercase().orEmpty()
                val amt = tx.amount.toString()
                catName.contains(q) || walletName.contains(q) || note.contains(q) || amt.contains(q)
            }
        }
    }

    val periodTotalSyp = remember(allTransactions, flowType, selectedPeriod) {
        val cutoff = System.currentTimeMillis() - (selectedPeriod.days * 86_400_000L)
        allTransactions.filter { it.flowType == flowType && it.occurredAtEpochMs >= cutoff }.sumOf { it.amountInSypAtTime }
    }

    LuxuryBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // الشريط العلوي
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenCurtain) {
                        Icon(Icons.Rounded.MenuOpen, contentDescription = "الستارة 3D", tint = palette.primary)
                    }
                    Text(
                        text = if (isIncome) "إدارة الدخل" else "إدارة المصروفات",
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent
                    )
                }
                Button(
                    onClick = { editingTx = null; financeViewModel.clearFeedback(); showFormDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isIncome) "إضافة دخل" else "تسجيل مصروف", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            if (feedback.errorMessage != null) {
                Surface(color = palette.expenseRed.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.expenseRed), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(feedback.errorMessage!!, color = palette.expenseRed, modifier = Modifier.padding(10.dp), fontSize = 13.sp)
                }
            }
            if (feedback.successMessage != null) {
                Surface(color = palette.incomeGreen.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.incomeGreen), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(feedback.successMessage!!, color = palette.incomeGreen, modifier = Modifier.padding(10.dp), fontSize = 13.sp)
                }
            }

            // بطاقة الإحصائيات السريعة حسب الفترة
            LuxuryCard(padding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ExpenseStatPeriod.entries.forEach { period ->
                            FilterChip(
                                selected = selectedPeriod == period,
                                onClick = { selectedPeriod = period },
                                label = { Text(period.arabicName, fontSize = 11.sp) }
                            )
                        }
                    }
                    Text(
                        text = "إجمالي ${if (isIncome) "الدخل" else "المصروفات"} خلال (${selectedPeriod.arabicName}):",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = CurrencyConverter.format(periodTotalSyp, AppCurrency.SYP),
                        color = accent,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp
                    )
                }
            }

            if (wallets.isEmpty()) {
                LuxuryCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("أنشئ محفظة واحدة أولاً لتسجيل المعاملات", color = palette.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = onNavigateToWallets) { Text("إنشاء محفظة") }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث بالمبلغ، التصنيف، المحفظة أو الملاحظة...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.primary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (flowTransactions.isEmpty()) {
                    item {
                        LuxuryCard {
                            Text(
                                text = if (isIncome) "لا توجد عمليات دخل مسجلة حالياً." else "لا توجد مصروفات مسجلة حالياً.",
                                color = palette.textSecondary
                            )
                        }
                    }
                } else {
                    items(flowTransactions, key = { it.transactionId }) { tx ->
                        val cat = catMap[tx.categoryId]
                        val wallet = walletMap[tx.walletId]
                        val cur = AppCurrency.fromCode(tx.currencyCode)
                        val fmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")) }

                        LuxuryCard(padding = 14.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color(cat?.colorHex ?: 0xFFD4AF37).copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (isIncome) Icons.Rounded.Payments else Icons.Rounded.ShoppingCart,
                                                contentDescription = null,
                                                tint = Color(cat?.colorHex ?: 0xFFD4AF37),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(cat?.name ?: "أخرى", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                            Text("${wallet?.name ?: "محفظة"} • ${fmt.format(Date(tx.occurredAtEpochMs))}", color = palette.textSecondary, fontSize = 11.sp)
                                        }
                                    }
                                    Text(
                                        text = CurrencyConverter.format(tx.amount, cur),
                                        color = accent,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 16.sp
                                    )
                                }

                                if (!tx.note.isNullOrBlank()) {
                                    Text(tx.note, color = palette.textSecondary, fontSize = 12.sp)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!tx.attachmentPath.isNullOrBlank() && File(tx.attachmentPath).exists()) {
                                        OutlinedButton(onClick = { previewImagePath = tx.attachmentPath }) {
                                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isIncome) "عرض صورة النقود" else "عرض الفاتورة", fontSize = 12.sp)
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.width(1.dp))
                                    }
                                    Row {
                                        IconButton(onClick = { editingTx = tx; showFormDialog = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = palette.primary)
                                        }
                                        IconButton(onClick = { financeViewModel.deleteTransaction(tx.transactionId) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = palette.expenseRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // نافذة إضافة أو تعديل الدخل / المصروف
    if (showFormDialog) {
        TransactionFormDialog(
            isIncome = isIncome,
            editingTx = editingTx,
            wallets = wallets,
            categories = filteredCategories,
            usdToSyp = latestRate?.usdToSyp ?: 0.0,
            eurToSyp = latestRate?.eurToSyp ?: 0.0,
            financeViewModel = financeViewModel,
            onDismiss = { showFormDialog = false },
            onNavigateToRates = { showFormDialog = false; onNavigateToRates() },
            onSave = { walletId, categoryId, amount, currency, note, attachPath, occurredAt ->
                if (editingTx == null) {
                    financeViewModel.addTransaction(walletId, categoryId, flowType, amount, currency, note, attachPath, occurredAt) {
                        showFormDialog = false
                    }
                } else {
                    financeViewModel.updateTransaction(editingTx!!.transactionId, walletId, categoryId, amount, currency, note, attachPath, occurredAt) {
                        showFormDialog = false
                    }
                }
            }
        )
    }

    if (previewImagePath != null) {
        AlertDialog(
            onDismissRequest = { previewImagePath = null },
            confirmButton = { TextButton(onClick = { previewImagePath = null }) { Text("إغلاق") } },
            title = { Text(if (isIncome) "صورة النقود (محفوظة داخل التطبيق)" else "صورة الفاتورة (محفوظة داخل التطبيق)") },
            text = {
                AsyncImage(
                    model = File(previewImagePath!!),
                    contentDescription = "مرفق خاص",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(14.dp))
                )
            }
        )
    }
}

@Composable
private fun TransactionFormDialog(
    isIncome: Boolean,
    editingTx: TransactionEntity?,
    wallets: List<com.mahn.mony.data.local.db.entities.WalletEntity>,
    categories: List<com.mahn.mony.data.local.db.entities.CategoryEntity>,
    usdToSyp: Double,
    eurToSyp: Double,
    financeViewModel: FinanceViewModel,
    onDismiss: () -> Unit,
    onNavigateToRates: () -> Unit,
    onSave: (String, String, Double, AppCurrency, String?, String?, Long) -> Unit
) {
    val palette = LocalMahnPalette.current
    val scope = rememberCoroutineScope()

    var amountText by remember { mutableStateOf(editingTx?.amount?.toString() ?: "") }
    var selectedCurrency by remember { mutableStateOf(editingTx?.let { AppCurrency.fromCode(it.currencyCode) } ?: AppCurrency.SYP) }
    var selectedWalletId by remember { mutableStateOf(editingTx?.walletId ?: wallets.firstOrNull()?.walletId ?: "") }
    var selectedCategoryId by remember { mutableStateOf(editingTx?.categoryId ?: categories.firstOrNull()?.categoryId ?: "") }
    var note by remember { mutableStateOf(editingTx?.note ?: "") }
    var autoSuggestedName by remember { mutableStateOf<String?>(null) }
    var attachmentPath by remember { mutableStateOf(editingTx?.attachmentPath) }
    var daysAgo by remember { mutableStateOf(0) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) attachmentPath = pendingCameraFile?.absolutePath
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                attachmentPath = financeViewModel.importPickedAttachment(uri, if (isIncome) "cash" else "receipt")
            }
        }
    }

    val numericAmount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    editingTx != null -> "تعديل المعاملة"
                    isIncome -> "تسجيل دخل جديد"
                    else -> "تسجيل مصروف جديد"
                },
                color = palette.primary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // اختيار العملة
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppCurrency.entries.forEach { cur ->
                        FilterChip(
                            selected = selectedCurrency == cur,
                            onClick = { selectedCurrency = cur },
                            label = { Text(cur.symbol) }
                        )
                    }
                }

                // التحويل التلقائي للعملتين الأخريين
                if (numericAmount > 0.0) {
                    if (usdToSyp > 0.0 && eurToSyp > 0.0) {
                        val others = AppCurrency.entries.filter { it != selectedCurrency }
                        val convText = others.joinToString("  |  ") { target ->
                            val valConv = CurrencyConverter.convert(numericAmount, selectedCurrency, target, usdToSyp, eurToSyp)
                            CurrencyConverter.format(valConv, target)
                        }
                        Text("يعادل تلقائياً: $convText", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text("أدخل سعر الصرف لعرض التحويل التلقائي", color = palette.expenseRed, fontSize = 11.sp, modifier = Modifier.clickable { onNavigateToRates() })
                    }
                }

                // اختيار المحفظة
                Text("المحفظة:", color = palette.textSecondary, fontSize = 12.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(wallets) { w ->
                        FilterChip(
                            selected = selectedWalletId == w.walletId,
                            onClick = { selectedWalletId = w.walletId },
                            label = { Text("${w.name} (${AppCurrency.fromCode(w.currencyCode).symbol})") }
                        )
                    }
                }

                // الملاحظة + التصنيف التلقائي الذكي للمصروفات
                OutlinedTextField(
                    value = note,
                    onValueChange = { txt ->
                        note = txt
                        if (!isIncome && editingTx == null) {
                            val suggested = financeViewModel.suggestExpenseCategory(txt)
                            if (suggested != null) {
                                selectedCategoryId = suggested.categoryId
                                autoSuggestedName = suggested.name
                            }
                        }
                    },
                    label = { Text("ملاحظة قصيرة (اختياري)") },
                    supportingText = {
                        if (!isIncome && autoSuggestedName != null) {
                            Text("اقتراح تلقائي ذكي: $autoSuggestedName (يمكنك تغييره أدناه)", color = palette.primary)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // اختيار مصدر الدخل أو تصنيف المصروف الواحد فقط
                Text(if (isIncome) "مصدر الدخل:" else "التصنيف (تصنيف واحد فقط):", color = palette.textSecondary, fontSize = 12.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.categoryId,
                            onClick = { selectedCategoryId = cat.categoryId },
                            label = { Text(cat.name) }
                        )
                    }
                }

                // التاريخ السريع
                Text("التاريخ:", color = palette.textSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "الآن / اليوم", 1 to "أمس", 2 to "قبل يومين").forEach { (d, lbl) ->
                        FilterChip(selected = daysAgo == d, onClick = { daysAgo = d }, label = { Text(lbl, fontSize = 11.sp) })
                    }
                }

                // تصوير النقود أو الفاتورة وحفظها داخل التطبيق فقط
                Text(if (isIncome) "صورة النقود (داخل التطبيق فقط):" else "صورة الفاتورة (داخل التطبيق فقط):", color = palette.textSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val out = financeViewModel.preparePrivateCameraPhoto(if (isIncome) "cash" else "receipt")
                            if (out != null) {
                                pendingCameraFile = out.first
                                cameraLauncher.launch(out.second)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("كاميرا", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("صورة", fontSize = 12.sp)
                    }
                }
                if (attachmentPath != null) {
                    Text("✓ تم إرفاق الصورة في خزنة التطبيق الخاصة", color = palette.incomeGreen, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val occurredAt = System.currentTimeMillis() - (daysAgo * 86_400_000L)
                    onSave(selectedWalletId, selectedCategoryId, numericAmount, selectedCurrency, note.ifBlank { null }, attachmentPath, occurredAt)
                },
                enabled = numericAmount > 0.0 && selectedWalletId.isNotBlank() && selectedCategoryId.isNotBlank()
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
EOF_MAHN

# ---------------------------------------------------------
# 2. شاشة المحافظ غير المحدودة والتحويل بين المحافظ
# ---------------------------------------------------------
cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/finance/WalletsScreen.kt
package com.mahn.mony.ui.finance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahn.mony.core.finance.AppCurrency
import com.mahn.mony.core.finance.CurrencyConverter
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.components.LuxuryBackdrop
import com.mahn.mony.ui.components.LuxuryCard
import java.text.SimpleDateFormat
import java.util.*

private val walletTypes = listOf(
    "CASH" to "محفظة نقدية",
    "BANK" to "حساب بنكي",
    "ELECTRONIC" to "محفظة إلكترونية",
    "CUSTOM" to "محفظة مخصصة"
)

@Composable
fun WalletsScreen(
    financeViewModel: FinanceViewModel,
    onOpenCurtain: () -> Unit
) {
    val palette = LocalMahnPalette.current
    val wallets by financeViewModel.wallets.collectAsState()
    val transfers by financeViewModel.transfers.collectAsState()
    val summary by financeViewModel.summary.collectAsState()
    val feedback by financeViewModel.feedback.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var editingWalletId by remember { mutableStateOf<String?>(null) }
    var editWalletName by remember { mutableStateOf("") }

    val walletMap = remember(wallets) { wallets.associateBy { it.walletId } }

    LuxuryBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenCurtain) {
                            Icon(Icons.Rounded.MenuOpen, contentDescription = "الستارة 3D", tint = palette.primary)
                        }
                        Text("المحافظ والتحويلات", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF38BDF8))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { financeViewModel.clearFeedback(); showTransferDialog = true }, enabled = wallets.size >= 2) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تحويل", fontSize = 12.sp)
                        }
                        Button(onClick = { financeViewModel.clearFeedback(); showCreateDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("جديدة", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (feedback.errorMessage != null) {
                item {
                    Surface(color = palette.expenseRed.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.expenseRed), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(feedback.errorMessage!!, color = palette.expenseRed, modifier = Modifier.padding(10.dp), fontSize = 13.sp)
                    }
                }
            }
            if (feedback.successMessage != null) {
                item {
                    Surface(color = palette.incomeGreen.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.incomeGreen), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(feedback.successMessage!!, color = palette.incomeGreen, modifier = Modifier.padding(10.dp), fontSize = 13.sp)
                    }
                }
            }

            item {
                LuxuryCard(padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("إجمالي أرصدة جميع المحافظ (${wallets.size})", color = palette.textSecondary, fontSize = 13.sp)
                        Text(CurrencyConverter.format(summary.totalBalanceSyp, AppCurrency.SYP), color = palette.primary, fontWeight = FontWeight.Black, fontSize = 24.sp)
                        if (summary.usdToSyp > 0.0) {
                            Text(
                                "≈ ${CurrencyConverter.format(summary.totalBalanceUsd, AppCurrency.USD)}  •  ${CurrencyConverter.format(summary.totalBalanceEur, AppCurrency.EUR)}",
                                color = palette.textPrimary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            if (wallets.isEmpty()) {
                item {
                    LuxuryCard {
                        Text("لا توجد محافظ بعد. اضغط «جديدة» لإنشاء محفظتك النقدية أو البنكية أو الإلكترونية.", color = palette.textSecondary)
                    }
                }
            } else {
                items(wallets, key = { it.walletId }) { wallet ->
                    val cur = AppCurrency.fromCode(wallet.currencyCode)
                    val typeLabel = walletTypes.firstOrNull { it.first == wallet.walletType }?.second ?: "محفظة"
                    LuxuryCard(padding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF38BDF8).copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val icon = when (wallet.walletType) {
                                        "BANK" -> Icons.Rounded.AccountBalance
                                        "ELECTRONIC" -> Icons.Rounded.CreditCard
                                        else -> Icons.Rounded.AccountBalanceWallet
                                    }
                                    Icon(icon, contentDescription = null, tint = Color(0xFF38BDF8))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(wallet.name, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("$typeLabel • ${cur.arabicName}", color = palette.textSecondary, fontSize = 11.sp)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(CurrencyConverter.format(wallet.balance, cur), color = Color(0xFF38BDF8), fontWeight = FontWeight.Black, fontSize = 16.sp)
                                Row {
                                    IconButton(onClick = { editingWalletId = wallet.walletId; editWalletName = wallet.name }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = palette.primary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { financeViewModel.deleteWallet(wallet.walletId) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = palette.expenseRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("سجل التحويلات المستقل بين المحافظ", color = palette.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            if (transfers.isEmpty()) {
                item {
                    LuxuryCard { Text("لا توجد تحويلات مسجلة بين المحافظ بعد.", color = palette.textSecondary) }
                }
            } else {
                items(transfers, key = { it.transferId }) { tr ->
                    val fromName = walletMap[tr.fromWalletId]?.name ?: "محفظة"
                    val toName = walletMap[tr.toWalletId]?.name ?: "محفظة"
                    val fmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")) }
                    LuxuryCard(padding = 12.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("من ($fromName) ⬅ إلى ($toName)", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                "${CurrencyConverter.format(tr.sentAmount, AppCurrency.fromCode(tr.sentCurrency))} ⬅ ${CurrencyConverter.format(tr.receivedAmount, AppCurrency.fromCode(tr.receivedCurrency))}",
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.Bold
                            )
                            Text("${fmt.format(Date(tr.occurredAtEpochMs))} • لا يُحتسب كمصروف", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("CASH") }
        var currency by remember { mutableStateOf(AppCurrency.SYP) }
        var initialBalance by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("إنشاء محفظة جديدة", color = palette.primary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المحفظة") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        walletTypes.take(2).forEach { (k, v) -> FilterChip(selected = type == k, onClick = { type = k }, label = { Text(v, fontSize = 11.sp) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        walletTypes.drop(2).forEach { (k, v) -> FilterChip(selected = type == k, onClick = { type = k }, label = { Text(v, fontSize = 11.sp) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppCurrency.entries.forEach { cur -> FilterChip(selected = currency == cur, onClick = { currency = cur }, label = { Text(cur.symbol) }) }
                    }
                    OutlinedTextField(
                        value = initialBalance,
                        onValueChange = { initialBalance = it },
                        label = { Text("الرصيد الافتتاحي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    financeViewModel.createWallet(name, type, type, currency, initialBalance.toDoubleOrNull() ?: 0.0) { showCreateDialog = false }
                }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("إلغاء") } }
        )
    }

    if (editingWalletId != null) {
        AlertDialog(
            onDismissRequest = { editingWalletId = null },
            title = { Text("تعديل اسم المحفظة") },
            text = { OutlinedTextField(value = editWalletName, onValueChange = { editWalletName = it }, label = { Text("الاسم الجديد") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    financeViewModel.updateWallet(editingWalletId!!, editWalletName, "CUSTOM") { editingWalletId = null }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingWalletId = null }) { Text("إلغاء") } }
        )
    }

    if (showTransferDialog && wallets.size >= 2) {
        var fromId by remember { mutableStateOf(wallets.first().walletId) }
        var toId by remember { mutableStateOf(wallets[1].walletId) }
        var amountStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            title = { Text("تحويل أموال بين المحافظ", color = palette.primary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("من المحفظة:", fontSize = 12.sp, color = palette.textSecondary)
                    wallets.forEach { w -> FilterChip(selected = fromId == w.walletId, onClick = { fromId = w.walletId }, label = { Text("${w.name} (${CurrencyConverter.format(w.balance, AppCurrency.fromCode(w.currencyCode))})") }) }
                    Text("إلى المحفظة:", fontSize = 12.sp, color = palette.textSecondary)
                    wallets.forEach { w -> FilterChip(selected = toId == w.walletId, onClick = { toId = w.walletId }, label = { Text("${w.name} (${AppCurrency.fromCode(w.currencyCode).symbol})") }) }
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("المبلغ المرسل") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظة (اختياري)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    financeViewModel.transferBetweenWallets(fromId, toId, amountStr.toDoubleOrNull() ?: 0.0, note.ifBlank { null }) {
                        showTransferDialog = false
                    }
                }) { Text("تحويل الآن") }
            },
            dismissButton = { TextButton(onClick = { showTransferDialog = false }) { Text("إلغاء") } }
        )
    }
}
EOF_MAHN

# ---------------------------------------------------------
# 3. شاشة أسعار الصرف اليدوية + تخصيص التصنيفات ومصادر الدخل
# ---------------------------------------------------------
cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/finance/ExchangeRatesAndCategoriesScreen.kt
package com.mahn.mony.ui.finance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MenuOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.components.GoldLuxuryButton
import com.mahn.mony.ui.components.LuxuryBackdrop
import com.mahn.mony.ui.components.LuxuryCard
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ExchangeRatesAndCategoriesScreen(
    financeViewModel: FinanceViewModel,
    onOpenCurtain: () -> Unit
) {
    val palette = LocalMahnPalette.current
    val latestRate by financeViewModel.latestExchangeRate.collectAsState()
    val history by financeViewModel.exchangeRateHistory.collectAsState()
    val categories by financeViewModel.categories.collectAsState()
    val feedback by financeViewModel.feedback.collectAsState()

    var usdInput by remember(latestRate?.usdToSyp) {
        mutableStateOf(if ((latestRate?.usdToSyp ?: 0.0) > 0.0) latestRate!!.usdToSyp.toLong().toString() else "")
    }
    var eurInput by remember(latestRate?.eurToSyp) {
        mutableStateOf(if ((latestRate?.eurToSyp ?: 0.0) > 0.0) latestRate!!.eurToSyp.toLong().toString() else "")
    }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryFlow by remember { mutableStateOf("EXPENSE") }

    LuxuryBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenCurtain) {
                        Icon(Icons.Rounded.MenuOpen, contentDescription = "الستارة 3D", tint = palette.primary)
                    }
                    Text("أسعار الصرف والتصنيفات", style = MaterialTheme.typography.headlineMedium, color = palette.primary)
                }
            }

            if (feedback.errorMessage != null) {
                item {
                    Surface(color = palette.expenseRed.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.expenseRed), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(feedback.errorMessage!!, color = palette.expenseRed, modifier = Modifier.padding(10.dp), fontSize = 13.sp)
                    }
                }
            }
            if (feedback.successMessage != null) {
                item {
                    Surface(color = palette.incomeGreen.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.incomeGreen), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(feedback.successMessage!!, color = palette.incomeGreen, modifier = Modifier.padding(10.dp), fontSize = 13.sp)
                    }
                }
            }

            // إدخال أسعار الصرف يدوياً
            item {
                LuxuryCard(padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("إدخال وتعديل أسعار الصرف يدوياً", color = palette.primary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("العملة الأساسية: الليرة السورية (ل.س). المعاملات القديمة تحتفظ بسعر الصرف التاريخي المسجل وقتها.", color = palette.textSecondary, fontSize = 12.sp)
                        OutlinedTextField(
                            value = usdInput,
                            onValueChange = { usdInput = it },
                            label = { Text("سعر 1 دولار أمريكي ($) بالليرة السورية") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = eurInput,
                            onValueChange = { eurInput = it },
                            label = { Text("سعر 1 يورو (€) بالليرة السورية") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        GoldLuxuryButton(
                            text = "حفظ أسعار الصرف",
                            onClick = {
                                financeViewModel.saveExchangeRates(
                                    usdToSyp = usdInput.toDoubleOrNull() ?: 0.0,
                                    eurToSyp = eurInput.toDoubleOrNull() ?: 0.0
                                )
                            }
                        )
                    }
                }
            }

            // إضافة مصدر دخل أو تصنيف مصروف مخصص
            item {
                LuxuryCard(padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("تخصيص مصادر الدخل وتصنيفات المصروفات", color = palette.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = newCategoryFlow == "EXPENSE", onClick = { newCategoryFlow = "EXPENSE" }, label = { Text("تصنيف مصروف") })
                            FilterChip(selected = newCategoryFlow == "INCOME", onClick = { newCategoryFlow = "INCOME" }, label = { Text("مصدر دخل") })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newCategoryName,
                                onValueChange = { newCategoryName = it },
                                label = { Text("اسم التصنيف أو المصدر الجديد") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                val col = if (newCategoryFlow == "INCOME") 0xFF10B981 else 0xFFA855F7
                                financeViewModel.createCategory(newCategoryName, newCategoryFlow, col)
                                newCategoryName = ""
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = "إضافة", tint = palette.primary)
                            }
                        }
                    }
                }
            }

            items(categories, key = { it.categoryId }) { cat ->
                LuxuryCard(padding = 10.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(cat.name, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            Text(if (cat.flowType == "INCOME") "مصدر دخل" else "تصنيف مصروف", color = palette.textSecondary, fontSize = 11.sp)
                        }
                        if (!cat.isDefault) {
                            IconButton(onClick = { financeViewModel.deleteCategory(cat.categoryId) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = palette.expenseRed)
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item { Text("سجل أسعار الصرف التاريخية", color = palette.primary, fontWeight = FontWeight.Bold) }
                val fmt = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar"))
                items(history.filter { it.usdToSyp > 0.0 }, key = { it.rateId }) { snap ->
                    LuxuryCard(padding = 10.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("1$ = ${snap.usdToSyp.toLong()} ل.س | 1€ = ${snap.eurToSyp.toLong()} ل.س", color = palette.textPrimary, fontSize = 13.sp)
                            Text(fmt.format(Date(snap.effectiveAtEpochMs)), color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
EOF_MAHN

# ---------------------------------------------------------
# 4. تحديث MahnMonyNavGraph.kt لربط الستارة 3D وجميع شاشات المرحلة 2
# ---------------------------------------------------------
cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/ui/navigation/MahnMonyNavGraph.kt
package com.mahn.mony.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.auth.AuthViewModel
import com.mahn.mony.ui.auth.CreateAccountScreen
import com.mahn.mony.ui.auth.LoginScreen
import com.mahn.mony.ui.components.GoldLuxuryButton
import com.mahn.mony.ui.components.Luxury3DCurtainScaffold
import com.mahn.mony.ui.components.LuxuryCard
import com.mahn.mony.ui.finance.ExchangeRatesAndCategoriesScreen
import com.mahn.mony.ui.finance.FinanceViewModel
import com.mahn.mony.ui.finance.TransactionsScreen
import com.mahn.mony.ui.finance.WalletsScreen
import com.mahn.mony.ui.home.LuxuryDashboardScreen
import com.mahn.mony.ui.settings.AccountSettingsScreen
import com.mahn.mony.ui.splash.CinematicSplashScreen

private object Routes {
    const val SPLASH = "splash"
    const val CREATE_ACCOUNT = "create_account"
    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val INCOME = "income"
    const val EXPENSES = "expenses"
    const val WALLETS = "wallets"
    const val RATES = "rates"
    const val SETTINGS = "settings"
}

@Composable
fun MahnMonyNavGraph(
    authViewModel: AuthViewModel = hiltViewModel(),
    financeViewModel: FinanceViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val allAccounts by authViewModel.allAccounts.collectAsState()
    val activeAccount by authViewModel.activeAccount.collectAsState()
    val sessionLocked by authViewModel.sessionLocked.collectAsState()
    val autoLogoutTriggered by authViewModel.autoLogoutTriggered.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val palette = LocalMahnPalette.current

    var curtainOpen by remember { mutableStateOf(false) }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.SPLASH

    LaunchedEffect(autoLogoutTriggered) {
        if (autoLogoutTriggered) {
            curtainOpen = false
            authViewModel.logout { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } }
        }
    }

    val navigateWithinApp: (String) -> Unit = { target ->
        if (target != currentRoute) {
            navController.navigate(target) {
                popUpTo(Routes.DASHBOARD) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val wrapWith3DCurtain: @Composable (@Composable () -> Unit) -> Unit = { screenContent ->
        Luxury3DCurtainScaffold(
            isOpen = curtainOpen,
            onOpenChange = { curtainOpen = it },
            currentRoute = currentRoute,
            account = activeAccount,
            onNavigate = navigateWithinApp,
            onLockNow = { authViewModel.lockNow() },
            onLogout = {
                authViewModel.logout { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } }
            },
            content = screenContent
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = Routes.SPLASH) {
            composable(Routes.SPLASH) {
                CinematicSplashScreen(
                    viewModel = authViewModel,
                    onNavigateToCreateAccount = { navController.navigate(Routes.CREATE_ACCOUNT) { popUpTo(Routes.SPLASH) { inclusive = true } } },
                    onNavigateToLogin = { navController.navigate(Routes.LOGIN) { popUpTo(Routes.SPLASH) { inclusive = true } } },
                    onNavigateToDashboard = { navController.navigate(Routes.DASHBOARD) { popUpTo(Routes.SPLASH) { inclusive = true } } }
                )
            }
            composable(Routes.CREATE_ACCOUNT) {
                CreateAccountScreen(
                    viewModel = authViewModel,
                    hasExistingAccounts = allAccounts.isNotEmpty(),
                    onAccountCreated = { navController.navigate(Routes.DASHBOARD) { popUpTo(0) { inclusive = true } } },
                    onBackToLogin = { navController.navigate(Routes.LOGIN) { popUpTo(Routes.CREATE_ACCOUNT) { inclusive = true } } }
                )
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    viewModel = authViewModel,
                    onLoginSuccess = { navController.navigate(Routes.DASHBOARD) { popUpTo(0) { inclusive = true } } },
                    onCreateNewAccount = { navController.navigate(Routes.CREATE_ACCOUNT) }
                )
            }
            composable(Routes.DASHBOARD) {
                wrapWith3DCurtain {
                    LuxuryDashboardScreen(
                        account = activeAccount,
                        financeViewModel = financeViewModel,
                        onOpenCurtain = { curtainOpen = true },
                        onNavigate = navigateWithinApp
                    )
                }
            }
            composable(Routes.INCOME) {
                wrapWith3DCurtain {
                    TransactionsScreen(
                        flowType = "INCOME",
                        financeViewModel = financeViewModel,
                        onOpenCurtain = { curtainOpen = true },
                        onNavigateToWallets = { navigateWithinApp(Routes.WALLETS) },
                        onNavigateToRates = { navigateWithinApp(Routes.RATES) }
                    )
                }
            }
            composable(Routes.EXPENSES) {
                wrapWith3DCurtain {
                    TransactionsScreen(
                        flowType = "EXPENSE",
                        financeViewModel = financeViewModel,
                        onOpenCurtain = { curtainOpen = true },
                        onNavigateToWallets = { navigateWithinApp(Routes.WALLETS) },
                        onNavigateToRates = { navigateWithinApp(Routes.RATES) }
                    )
                }
            }
            composable(Routes.WALLETS) {
                wrapWith3DCurtain {
                    WalletsScreen(
                        financeViewModel = financeViewModel,
                        onOpenCurtain = { curtainOpen = true }
                    )
                }
            }
            composable(Routes.RATES) {
                wrapWith3DCurtain {
                    ExchangeRatesAndCategoriesScreen(
                        financeViewModel = financeViewModel,
                        onOpenCurtain = { curtainOpen = true }
                    )
                }
            }
            composable(Routes.SETTINGS) {
                wrapWith3DCurtain {
                    AccountSettingsScreen(
                        viewModel = authViewModel,
                        onBack = { navController.popBackStack() },
                        onLoggedOut = { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } }
                    )
                }
            }
        }

        if (sessionLocked) {
            var unlockPass by remember { mutableStateOf("") }
            Box(modifier = Modifier.fillMaxSize().background(palette.background.copy(alpha = 0.96f)).padding(24.dp), contentAlignment = Alignment.Center) {
                LuxuryCard(padding = 22.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("تم قفل التطبيق تلقائياً", color = palette.primary, fontWeight = FontWeight.Black, fontSize = 20.sp)
                        Text("أدخل كلمة المرور (4 أحرف) للمتابعة", color = palette.textSecondary)
                        OutlinedTextField(
                            value = unlockPass,
                            onValueChange = { if (it.length <= AppMetadataConfig.PASSWORD_EXACT_LENGTH) { unlockPass = it; authViewModel.clearMessages() } },
                            label = { Text("كلمة المرور") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (authState.errorMessage != null) Text(authState.errorMessage!!, color = palette.expenseRed)
                        GoldLuxuryButton(
                            text = "فتح القفل",
                            onClick = { authViewModel.unlockWithPassword(unlockPass); unlockPass = "" }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { authViewModel.logout { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } } },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("تسجيل الخروج", color = palette.expenseRed) }
                    }
                }
            }
        }
    }
}
EOF_MAHN

# ---------------------------------------------------------
# 5. اختبارات المرحلة الثانية (العملات، التحويلات، التصنيف التلقائي)
# ---------------------------------------------------------
cat << 'EOF_MAHN' > app/src/test/java/com/mahn/mony/core/finance/FinanceCoreTest.kt
package com.mahn.mony.core.finance

import com.mahn.mony.data.local.db.entities.CategoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class FinanceCoreTest {

    @Test
    fun currencyConversionBetweenSypUsdAndEurIsAccurate() {
        val usdRate = 15_000.0
        val eurRate = 16_500.0

        assertEquals(150_000.0, CurrencyConverter.toSyp(10.0, AppCurrency.USD, usdRate, eurRate), 0.001)
        assertEquals(20.0, CurrencyConverter.fromSyp(300_000.0, AppCurrency.USD, usdRate, eurRate), 0.001)
        assertEquals(11.0, CurrencyConverter.convert(10.0, AppCurrency.EUR, AppCurrency.USD, usdRate, eurRate), 0.001)
    }

    @Test
    fun zeroExchangeRateReturnsZeroSafelyWithoutNaN() {
        assertEquals(0.0, CurrencyConverter.fromSyp(50_000.0, AppCurrency.USD, 0.0, 0.0), 0.0)
        assertEquals(0.0, CurrencyConverter.toSyp(10.0, AppCurrency.EUR, 0.0, 0.0), 0.0)
    }

    @Test
    fun autoClassifierSuggestsExpectedArabicExpenseCategory() {
        val cats = listOf(
            CategoryEntity(accountId = "a1", name = "الطعام", flowType = "EXPENSE", iconKey = "FOOD", colorHex = 0xFF0000),
            CategoryEntity(accountId = "a1", name = "المواصلات", flowType = "EXPENSE", iconKey = "CAR", colorHex = 0xFF0000),
            CategoryEntity(accountId = "a1", name = "الصحة", flowType = "EXPENSE", iconKey = "MED", colorHex = 0xFF0000)
        )
        assertEquals("الطعام", AutoCategoryClassifier.suggestCategory("غداء في مطعم", cats)?.name)
        assertEquals("المواصلات", AutoCategoryClassifier.suggestCategory("أجرة تاكسي", cats)?.name)
        assertNotNull(AutoCategoryClassifier.suggestCategory("شراء دواء من الصيدلية", cats))
    }
}
EOF_MAHN

echo "✅ اكتمل phase2_part3.sh بنجاح"
