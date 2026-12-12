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
import androidx.navigation.compose.rememberNavController
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.auth.AuthViewModel
import com.mahn.mony.ui.auth.CreateAccountScreen
import com.mahn.mony.ui.auth.LoginScreen
import com.mahn.mony.ui.components.GoldLuxuryButton
import com.mahn.mony.ui.components.LuxuryCard
import com.mahn.mony.ui.home.DashboardShellScreen
import com.mahn.mony.ui.settings.AccountSettingsScreen
import com.mahn.mony.ui.splash.CinematicSplashScreen

private object Routes {
    const val SPLASH = "splash"
    const val CREATE_ACCOUNT = "create_account"
    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
}

@Composable
fun MahnMonyNavGraph(authViewModel: AuthViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val allAccounts by authViewModel.allAccounts.collectAsState()
    val sessionLocked by authViewModel.sessionLocked.collectAsState()
    val autoLogoutTriggered by authViewModel.autoLogoutTriggered.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val palette = LocalMahnPalette.current

    LaunchedEffect(autoLogoutTriggered) {
        if (autoLogoutTriggered) {
            authViewModel.logout { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } }
        }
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
                DashboardShellScreen(
                    viewModel = authViewModel,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onLoggedOut = { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } }
                )
            }
            composable(Routes.SETTINGS) {
                AccountSettingsScreen(
                    viewModel = authViewModel,
                    onBack = { navController.popBackStack() },
                    onLoggedOut = { navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } } }
                )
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
                        GoldLuxuryButton("فتح القفل", onClick = { authViewModel.unlockWithPassword(unlockPass); unlockPass = "" })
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
