package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ControllerViewModel
import com.example.ui.screens.ControllerDeckScreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CeramicSurface
import com.example.ui.theme.LocalAmoledBlackMode
import com.example.ui.theme.TactilePadTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        setContent {
            val controllerViewModel: ControllerViewModel = viewModel()
            val liveInputs by controllerViewModel.liveInputs.collectAsStateWithLifecycle()

            TactilePadTheme(
                accentTheme = liveInputs.activeAccentTheme,
                amoledBlackMode = liveInputs.amoledBlackMode
            ) {
                TactilePadApp(viewModel = controllerViewModel)
            }
        }
    }
}

@Composable
fun TactilePadApp(viewModel: ControllerViewModel) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val widgets by viewModel.activeWidgets.collectAsStateWithLifecycle()
    val savedHosts by viewModel.pairedHosts.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val latestReport by viewModel.latestHidReport.collectAsStateWithLifecycle()
    val liveInputs by viewModel.liveInputs.collectAsStateWithLifecycle()
    val gyroState by viewModel.gyroState.collectAsStateWithLifecycle()

    val isAmoled = LocalAmoledBlackMode.current
    val bgColor = if (isAmoled) AmoledBlack else CeramicSurface

    BackHandler(enabled = liveInputs.isLayoutEditMode) {
        viewModel.toggleEditLayoutMode(false)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .safeDrawingPadding()
    ) {
        ControllerDeckScreen(
            profiles = profiles,
            activeProfile = activeProfile,
            widgets = widgets,
            savedHosts = savedHosts,
            liveInputs = liveInputs,
            gyroState = gyroState,
            telemetry = telemetry,
            latestReport = latestReport,
            onSelectProfile = viewModel::selectProfile,
            onSelectAccentTheme = viewModel::setHardwareAccentTheme,
            onToggleAmoledBlack = viewModel::setAmoledBlackMode,
            onToggleEngineActive = viewModel::setEngineLinkActive,
            onToggleEditMode = viewModel::toggleEditLayoutMode,
            onSelectEditWidget = viewModel::selectWidgetForEditing,
            onMoveWidget = viewModel::moveWidgetNormalized,
            onSwapJoystickAndTrackpad = viewModel::swapWidgetJoystickAndTrackpad,
            onSwapAllSticksAndTrackpads = viewModel::swapAllSticksAndTrackpadsOnDeck,
            onInterchangeTwoWidgets = viewModel::interchangeTwoWidgets,
            onUpdateWidget = viewModel::updateWidgetProperties,
            onAddWidget = viewModel::addWidgetToActiveProfile,
            onAddComboButton = viewModel::addComboButtonToActiveProfile,
            onToggleComboBinding = viewModel::toggleComboBindingOnWidget,
            onDeleteWidget = viewModel::deleteSelectedWidget,
            onResetLayout = viewModel::resetActiveProfileLayout,
            onStickOrTrackpadDeflection = viewModel::onStickOrTrackpadDeflection,
            onButtonPressChanged = viewModel::onButtonPressStateChanged,
            onDpadDirectionChanged = viewModel::onDpadDirectionChanged,
            onRotaryValueChanged = viewModel::onRotaryDialChanged,
            onRotaryCenterClick = viewModel::onRotaryCenterClicked,
            onVerticalFaderChanged = viewModel::onVerticalFaderChanged,
            onToggleGyro = viewModel::toggleGyroscope,
            onRecenterGyro = viewModel::recenterGyroscope,
            onSetGyroTargetAxis = viewModel::setGyroTargetAxis,
            onSetGyroSensitivity = viewModel::setGyroSensitivity,
            onSetGyroInvertAxes = viewModel::setGyroInvertAxes,
            onToggleTurboOverdrive = viewModel::setTurboOverdrive,
            onToggleStickyFaders = viewModel::setStickyFaders,
            onSelectPollingPreset = viewModel::setPollingRatePreset,
            onUpdateGlobalCurveAndDeadzone = viewModel::updateGlobalCurveAndDeadzone,
            onSetProtocolMode = viewModel::setTransportProtocolMode,
            onSetHidCompatibilityProfile = viewModel::setHidCompatibilityProfile,
            onRegisterBluetoothHid = viewModel::registerBluetoothHidProfile,
            onRefreshBluetooth = viewModel::refreshBluetoothDevices,
            onConnectBtHost = viewModel::connectBluetoothHost,
            onSaveAndConnectUdpHost = viewModel::saveAndConnectPcHost,
            onSelectSavedHost = viewModel::selectSavedPcHost,
            onDeleteSavedHost = viewModel::removeSavedHost
        )
    }
}
