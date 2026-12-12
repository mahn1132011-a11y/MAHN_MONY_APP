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
