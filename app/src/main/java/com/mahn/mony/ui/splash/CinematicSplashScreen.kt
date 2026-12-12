package com.mahn.mony.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mahn.mony.core.config.AppMetadataConfig
import com.mahn.mony.core.theme.LocalMahnPalette
import com.mahn.mony.ui.auth.AuthViewModel
import com.mahn.mony.ui.auth.SplashDestination
import kotlinx.coroutines.delay

@Composable
fun CinematicSplashScreen(
    onNavigateToCreateAccount: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val palette = LocalMahnPalette.current
    val rotationAnim = remember { Animatable(-28f) }
    val scaleAnim = remember { Animatable(0.62f) }
    val glowAnim = remember { Animatable(0.2f) }
    var showWelcome by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.triggerSplashStartupSound()
        rotationAnim.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
        scaleAnim.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        glowAnim.animateTo(1f, tween(600))
        showWelcome = true
        delay(2000L)
        when (viewModel.resolveStartDestination()) {
            SplashDestination.CREATE_ACCOUNT -> onNavigateToCreateAccount()
            SplashDestination.LOGIN -> onNavigateToLogin()
            SplashDestination.DASHBOARD -> onNavigateToDashboard()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF040508), palette.background, Color(0xFF070A12)))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(listOf(palette.primary.copy(alpha = 0.28f * glowAnim.value), Color.Transparent), Offset(size.width / 2f, size.height * 0.42f), size.width * 0.72f),
                center = Offset(size.width / 2f, size.height * 0.42f),
                radius = size.width * 0.72f
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier.size(132.dp)
                    .graphicsLayer { rotationY = rotationAnim.value; scaleX = scaleAnim.value; scaleY = scaleAnim.value; cameraDistance = 12f * density }
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(palette.primary, palette.secondary)))
                    .border(2.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Rounded.WorkspacePremium, contentDescription = AppMetadataConfig.APP_NAME, tint = Color(0xFF0A0A0A), modifier = Modifier.size(72.dp))
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = AppMetadataConfig.APP_NAME, style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Black), color = palette.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "الإدارة المالية الشخصية الفاخرة", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Spacer(modifier = Modifier.height(32.dp))
            AnimatedVisibility(visible = showWelcome, enter = fadeIn(tween(450)) + scaleIn(tween(450))) {
                Text(text = "مرحباً", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
    }
}
