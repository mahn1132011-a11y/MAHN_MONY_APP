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
