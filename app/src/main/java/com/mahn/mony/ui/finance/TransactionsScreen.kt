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
