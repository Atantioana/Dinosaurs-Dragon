package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePhase
import com.example.ui.FieldCodexSheet
import com.example.ui.GameControlsOverlay
import com.example.ui.GameStatusOverlay
import com.example.ui.GameViewModel
import com.example.ui.SpeciesPickerSheet
import com.example.ui.TitleScreen
import com.example.ui.WorldCanvasRenderer
import com.example.ui.theme.ApexRealmTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            ApexRealmTheme {
                ApexRealmRoot(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (viewModel.simulation.phase == GamePhase.PLAYING) {
            viewModel.togglePause()
        }
    }
}

@Composable
private fun ApexRealmRoot(viewModel: GameViewModel) {
    val hud by viewModel.hud.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val selectedOrder by viewModel.selectedOrder.collectAsStateWithLifecycle()
    val selectedVariant by viewModel.selectedVariant.collectAsStateWithLifecycle()
    val showSpeciesSheet by viewModel.showSpeciesSheet.collectAsStateWithLifecycle()
    val showCodex by viewModel.showCodex.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    var frameTick by remember { mutableLongStateOf(0L) }

    // 60fps simulation game loop driven cleanly by Compose frame clock
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = (nanos - lastNanos) / 1_000_000_000f
                    viewModel.onFrame(dt)
                    frameTick = nanos
                }
                lastNanos = nanos
            }
        }
    }

    // Tactile haptics for bites, roars, dives, and evolutions
    LaunchedEffect(Unit) {
        viewModel.haptics.collect { strong ->
            haptic.performHapticFeedback(
                if (strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
            )
        }
    }

    // Proper system Back navigation across all states & overlays
    BackHandler(enabled = showSpeciesSheet || showCodex || hud.phase != GamePhase.TITLE) {
        when {
            showSpeciesSheet -> viewModel.closeSpeciesSheet()
            showCodex -> viewModel.closeCodex()
            hud.phase == GamePhase.PLAYING -> viewModel.togglePause()
            hud.phase == GamePhase.PAUSED -> viewModel.togglePause()
            else -> viewModel.returnToTitle()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent live world Canvas behind both Title and Active Gameplay!
        WorldCanvasRenderer(
            simulation = viewModel.simulation,
            frameTick = frameTick,
            modifier = Modifier.fillMaxSize(),
        )

        when (hud.phase) {
            GamePhase.TITLE -> {
                TitleScreen(
                    prefs = prefs,
                    selectedOrder = selectedOrder,
                    selectedVariant = selectedVariant,
                    soundEnabled = prefs.soundEnabled,
                    onSelectOrder = viewModel::selectOrder,
                    onOpenSpeciesSheet = { viewModel.openSpeciesSheet() },
                    onOpenCodex = viewModel::openCodex,
                    onToggleSound = viewModel::toggleSound,
                    onEnterWorld = viewModel::startHunt,
                )
            }
            GamePhase.PLAYING -> {
                GameControlsOverlay(
                    hud = hud,
                    soundEnabled = prefs.soundEnabled,
                    onJoystickChange = viewModel::updateJoystick,
                    onPrimaryAttack = viewModel::triggerPrimary,
                    onSpecialAttack = viewModel::triggerSpecial,
                    onDashChange = viewModel::setDashHeld,
                    onPause = viewModel::togglePause,
                    onToggleSound = viewModel::toggleSound,
                )
            }
            GamePhase.PAUSED, GamePhase.DEFEATED, GamePhase.VICTORY -> {
                GameStatusOverlay(
                    hud = hud,
                    bestScore = prefs.bestScore,
                    onResume = viewModel::togglePause,
                    onRestart = viewModel::startHunt,
                    onContinueEndless = viewModel::continueEndless,
                    onMainMenu = viewModel::returnToTitle,
                )
            }
        }

        if (showSpeciesSheet) {
            SpeciesPickerSheet(
                selectedOrder = selectedOrder,
                selectedVariant = selectedVariant,
                onSelectOrder = viewModel::selectOrder,
                onSelectVariant = viewModel::selectVariant,
                onStartHunt = viewModel::startHunt,
                onDismiss = viewModel::closeSpeciesSheet,
            )
        }

        if (showCodex) {
            FieldCodexSheet(
                defeatedBossIds = prefs.defeatedBossIds,
                onSelectOrderToPlay = { order ->
                    viewModel.closeCodex()
                    viewModel.openSpeciesSheet(order)
                },
                onDismiss = viewModel::closeCodex,
            )
        }
    }
}
