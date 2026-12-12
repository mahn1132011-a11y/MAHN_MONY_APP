package com.mahn.mony.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.components.*

@Composable
fun LoginScreen(viewModel: AuthViewModel, onLoginSuccess: () -> Unit, onCreateNewAccount: () -> Unit) {
    val palette = LocalMahnPalette.current
    val accounts by viewModel.allAccounts.collectAsState()
    val lastSelectedId by viewModel.lastSelectedAccountId.collectAsState()
    val authState by viewModel.authState.collectAsState()
    val selectedAccount = remember(accounts, lastSelectedId) {
        accounts.firstOrNull { it.accountId == lastSelectedId } ?: accounts.firstOrNull()
    }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(selectedAccount?.accountId) { password = "" }

    LuxuryBackdrop {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(AppMetadataConfig.APP_NAME, color = palette.primary, fontWeight = FontWeight.Black, fontSize = 26.sp)
            Text("بوابة الدخول الآمنة", style = MaterialTheme.typography.titleMedium, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(18.dp))

            if (accounts.size > 1) {
                Text("اختر الحساب:", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    items(accounts, key = { it.accountId }) { acc ->
                        val isSelected = acc.accountId == selectedAccount?.accountId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) palette.primary.copy(alpha = 0.18f) else palette.card,
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) palette.primary else palette.border),
                            modifier = Modifier.clickable { viewModel.selectAccountForLogin(acc.accountId) }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                AccountLogoBadge(logoId = acc.logoId, size = 28.dp, isSelected = isSelected)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(acc.username, color = if (isSelected) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (selectedAccount != null) {
                LuxuryCard(padding = 22.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AccountAvatarView(avatarPath = selectedAccount.avatarPath, size = 96.dp)
                            AccountLogoBadge(logoId = selectedAccount.logoId, size = 34.dp, isSelected = true)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(selectedAccount.username, style = MaterialTheme.typography.headlineMedium, color = palette.primary, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("أدخل كلمة المرور المكوّنة من 4 أحرف", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { if (it.length <= AppMetadataConfig.PASSWORD_EXACT_LENGTH) { password = it; viewModel.clearMessages() } },
                            label = { Text("كلمة المرور") },
                            supportingText = { Text("${password.length} / 4 أحرف") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.primary) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "إظهار أو إخفاء كلمة المرور")
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        if (authState.errorMessage != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(color = palette.expenseRed.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.expenseRed), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.expenseRed)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (authState.lockoutSecondsRemaining > 0L) "الحساب مقفل مؤقتاً: يرجى الانتظار ${authState.lockoutSecondsRemaining} ثانية" else authState.errorMessage!!,
                                        color = palette.expenseRed,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        if (authState.isLoading) {
                            CircularProgressIndicator(color = palette.primary)
                        } else {
                            GoldLuxuryButton(
                                text = "تسجيل الدخول",
                                onClick = { viewModel.login(selectedAccount.accountId, password, onLoginSuccess) },
                                enabled = authState.lockoutSecondsRemaining == 0L
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            OutlinedButton(onClick = onCreateNewAccount, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.border)) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = palette.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("إنشاء حساب جديد مستقل", color = palette.primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}
