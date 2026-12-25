package com.looper.base.screen.splash

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.base.screen.splash.data.SplashPhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.koin.androidx.compose.koinViewModel
import kotlin.time.Duration.Companion.milliseconds

private val MinSplashDuration = 2000.milliseconds

@Composable
fun SplashScreen(
    viewModel: SplashViewModel = koinViewModel(),
    navigate: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.phase == SplashPhase.WaitingForNetwork) {
        SplashNoInternet(
            onOpenSettings = {
                context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            },
        )

        return
    }

    LaunchedEffect(key1 = Unit) {
        delay(duration = MinSplashDuration)

        viewModel.uiState.first { splashState -> splashState.phase == SplashPhase.ReadyToNavigate }

        navigate()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color = Color.Yellow),
    ) {

    }
}
