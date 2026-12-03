package com.argithupash.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.argithupash.app.ui.screens.AnimatedSplashScreen
import com.argithupash.app.ui.screens.LoginScreen
import com.argithupash.app.ui.screens.MainHomeScreen
import com.argithupash.app.ui.theme.ArGithuPashTheme
import com.argithupash.app.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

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
                    val authState by viewModel.authState.collectAsState()

                    var minSplashElapsed by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(1800)
                        minSplashElapsed = true
                    }

                    val showSplash = !minSplashElapsed || authState.isCheckingSession

                    Crossfade(
                        targetState = showSplash to authState.isLoggedIn,
                        animationSpec = tween(durationMillis = 420),
                        label = "root_navigation"
                    ) { (isSplash, isLoggedIn) ->
                        when {
                            isSplash -> {
                                AnimatedSplashScreen()
                            }
                            isLoggedIn -> {
                                MainHomeScreen(viewModel = viewModel)
                            }
                            else -> {
                                LoginScreen(
                                    authState = authState,
                                    onLoginClick = { token -> viewModel.loginWithToken(token) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
