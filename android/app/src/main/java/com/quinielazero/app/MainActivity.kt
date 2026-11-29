package com.quinielazero.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.quinielazero.app.ui.QuinielaViewModel
import com.quinielazero.app.ui.screens.QuinielaZeroRoot
import com.quinielazero.app.ui.theme.QuinielaZeroTheme

class MainActivity : ComponentActivity() {
    private val viewModel: QuinielaViewModel by viewModels()

    private val requestNotifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { requestNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        setContent {
            val state by viewModel.uiState.collectAsState()
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.onAppResumed()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            QuinielaZeroTheme(themeMode = state.config.themeMode) {
                QuinielaZeroRoot(
                    state = state,
                    viewModel = viewModel,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            runCatching { requestNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        }
                    }
                )
            }
        }
    }
}
