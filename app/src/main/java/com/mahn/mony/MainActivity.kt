package com.mahn.mony

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.mahn.mony.core.security.SessionLockManager
import com.mahn.mony.core.theme.MahnMonyTheme
import com.mahn.mony.ui.auth.AuthViewModel
import com.mahn.mony.ui.navigation.MahnMonyNavGraph
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var sessionLockManager: SessionLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val authViewModel: AuthViewModel = hiltViewModel()
            val uiConfig by authViewModel.uiConfig.collectAsState()
            MahnMonyTheme(uiConfig = uiConfig) {
                Surface(modifier = Modifier.fillMaxSize()) { MahnMonyNavGraph(authViewModel = authViewModel) }
            }
        }
    }

    override fun onStart() { super.onStart(); sessionLockManager.onAppForegrounded() }
    override fun onStop() { super.onStop(); sessionLockManager.onAppBackgrounded() }
    override fun onUserInteraction() { super.onUserInteraction(); sessionLockManager.markUserInteraction() }
}
