package com.three.tech.claimmate

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.designsystem.component.LoadingStateView
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateTheme
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.core.platform.ReminderWorker
import com.three.tech.claimmate.navigation.ClaimMateAppShell
import com.three.tech.claimmate.navigation.DeepLinkTarget
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var pendingSharedUri by mutableStateOf<String?>(null)
    private var pendingDeepLink by mutableStateOf<DeepLinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition {
            viewModel.uiState.value is MainUiState.Loading
        }
        handleIncomingIntent(intent)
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
                        ClaimMateAppShell(
                            onboardingCompleted = state.onboardingCompleted,
                            pendingSharedUri = pendingSharedUri,
                            onSharedUriConsumed = { pendingSharedUri = null },
                            pendingDeepLink = pendingDeepLink,
                            onDeepLinkConsumed = { pendingDeepLink = null },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.reconcileReminders()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND) {
            val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            val mime = intent.type?.lowercase().orEmpty()
            if (streamUri != null && (mime.startsWith("image/") || mime == "application/pdf")) {
                pendingSharedUri = streamUri.toString()
            }
        }
        val ownerType = intent.getStringExtra(ReminderWorker.EXTRA_OWNER_TYPE)
        val ownerId = intent.getStringExtra(ReminderWorker.EXTRA_OWNER_ID)
        if (!ownerType.isNullOrBlank() && !ownerId.isNullOrBlank()) {
            pendingDeepLink = DeepLinkTarget(ownerType = ownerType, ownerId = ownerId)
        }
    }
}
