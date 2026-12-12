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
