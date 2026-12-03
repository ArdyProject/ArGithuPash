package com.argithupash.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.argithupash.app.ui.screens.LoginScreen
import com.argithupash.app.ui.screens.MainHomeScreen
import com.argithupash.app.ui.theme.ArGithuPashTheme
import com.argithupash.app.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArGithuPashTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: MainViewModel = viewModel()
                    val uiState by viewModel.uiState.collectAsState()

                    if (!uiState.isLoggedIn) {
                        LoginScreen(
                            isLoading = uiState.isLoggingIn,
                            errorMessage = uiState.loginError,
                            onLoginClick = { token ->
                                viewModel.loginWithToken(token)
                            }
                        )
                    } else {
                        MainHomeScreen(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}
