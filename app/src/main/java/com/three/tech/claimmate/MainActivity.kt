package com.three.tech.claimmate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.designsystem.component.LoadingStateView
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateTheme
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.navigation.ClaimMateAppShell
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition {
            viewModel.uiState.value is MainUiState.Loading
        }
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val themePreference = when (val state = uiState) {
                MainUiState.Loading -> ThemePreference.SYSTEM
                is MainUiState.Ready -> state.themePreference
            }
            val dynamicColorEnabled = when (val state = uiState) {
                MainUiState.Loading -> true
                is MainUiState.Ready -> state.dynamicColorEnabled
            }

            ClaimMateTheme(
                themePreference = themePreference,
                dynamicColor = dynamicColorEnabled,
            ) {
                when (val state = uiState) {
                    MainUiState.Loading -> {
                        LoadingStateView(contentDescription = stringResource(R.string.loading_app))
                    }
                    is MainUiState.Ready -> {
                        ClaimMateAppShell(onboardingCompleted = state.onboardingCompleted)
                    }
                }
            }
        }
    }
}
