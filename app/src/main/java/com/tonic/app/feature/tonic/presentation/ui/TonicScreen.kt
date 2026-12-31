package com.tonic.app.feature.tonic.presentation.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEffect
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Thin adapter between the Android platform and [TonicView].
 *
 * Owns the system permission launcher and settings intent, keeps the ViewModel's permission state
 * in sync with the system on resume, collects state with lifecycle awareness and handles one-time
 * effects inside [LaunchedEffect].
 */
@Composable
fun TonicScreen(
    viewModel: TonicViewModel = koinViewModel(),
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val canAskAgain = activity
            ?.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) == true
        viewModel.onEvent(
            TonicUiEvent.PermissionResult(granted = granted, canAskAgain = canAskAgain),
        )
    }

    DisposableEffect(lifecycleOwner, context, viewModel) {
        fun syncPermissionState() {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = granted))
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                syncPermissionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            syncPermissionState()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)

    LaunchedEffect(viewModel, context) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TonicUiEffect.RequestMicrophonePermission -> {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }

                TonicUiEffect.OpenAppSettings -> {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    try {
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        // The device has no app-details settings screen to open.
                    }
                }

                TonicUiEffect.OpenSettingsScreen -> currentOnOpenSettings()
            }
        }
    }

    TonicView(
        state = state,
        onEvent = viewModel::onEvent,
    )
}
