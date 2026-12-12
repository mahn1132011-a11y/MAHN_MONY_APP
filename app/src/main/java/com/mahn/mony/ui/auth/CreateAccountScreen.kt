package com.mahn.mony.ui.auth

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.components.AccountLogoBadge
import com.mahn.mony.ui.components.AccountLogoLibrary
import com.mahn.mony.ui.components.GoldLuxuryButton
import com.mahn.mony.ui.components.LuxuryBackdrop
import com.mahn.mony.ui.components.LuxuryCard

@Composable
fun CreateAccountScreen(
    viewModel: AuthViewModel,
    hasExistingAccounts: Boolean,
    onAccountCreated: () -> Unit,
    onBackToLogin: () -> Unit
) {
    val palette = LocalMahnPalette.current
    val authState by viewModel.authState.collectAsState()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedLogoId by remember { mutableStateOf(AccountLogoLibrary.logos.first().id) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }

    LuxuryBackdrop {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(AppMetadataConfig.APP_NAME, color = palette.primary, fontWeight = FontWeight.Black, fontSize = 24.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text("إنشاء حساب مالي جديد", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            Text("كل حساب معزول بالكامل ببياناته وثيمه الخاص", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(20.dp))

            LuxuryCard {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(92.dp).clickable { imagePicker.launch("image/*") },
                        shape = RoundedCornerShape(46.dp),
                        color = palette.surface,
                        border = BorderStroke(2.dp, palette.primary)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (pickedAvatarUri != null) {
                                AsyncImage(model = pickedAvatarUri, contentDescription = "الصورة المختارة", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = "اختيار صورة شخصية", tint = palette.primary, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(if (pickedAvatarUri == null) "اضغط لاختيار صورة شخصية واحدة (اختياري)" else "تم اختيار الصورة — تُحفظ داخل التطبيق فقط", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = username,
                        onValueChange = { if (it.length <= AppMetadataConfig.USERNAME_EXACT_LENGTH) { username = it; viewModel.clearMessages() } },
                        label = { Text("اسم المستخدم (6 أحرف بالضبط)") },
                        supportingText = { Text("${username.trim().length} / 6 أحرف") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.primary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { if (it.length <= AppMetadataConfig.PASSWORD_EXACT_LENGTH) { password = it; viewModel.clearMessages() } },
                        label = { Text("كلمة المرور (4 أحرف بالضبط)") },
                        supportingText = { Text("${password.length} / 4 أحرف — تُحفظ مشفّرة بالكامل") },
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
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            LuxuryCard {
                Column {
                    Text("اختر شعار الحساب (شعار واحد من المكتبة)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
                        items(AccountLogoLibrary.logos) { logo ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(74.dp).clickable { selectedLogoId = logo.id }) {
                                AccountLogoBadge(logoId = logo.id, size = 54.dp, isSelected = selectedLogoId == logo.id)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(logo.arabicName, fontSize = 11.sp, maxLines = 1, color = if (selectedLogoId == logo.id) palette.primary else palette.textSecondary)
                            }
                        }
                    }
                }
            }

            if (authState.errorMessage != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(color = palette.expenseRed.copy(alpha = 0.16f), border = BorderStroke(1.dp, palette.expenseRed), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(authState.errorMessage!!, color = palette.expenseRed, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            if (authState.isLoading) {
                CircularProgressIndicator(color = palette.primary)
            } else {
                GoldLuxuryButton("إنشاء الحساب والدخول", onClick = { viewModel.createAccount(username, password, selectedLogoId, pickedAvatarUri, onAccountCreated) })
            }

            if (hasExistingAccounts) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = onBackToLogin, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("العودة إلى شاشة تسجيل الدخول", color = palette.primary)
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = {}, enabled = false) {
                    Text("يجب إنشاء حساب أولاً لاستخدام التطبيق", color = palette.textSecondary)
                }
            }
        }
    }
}
