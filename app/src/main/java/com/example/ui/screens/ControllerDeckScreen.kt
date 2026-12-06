package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ControlWidgetEntity
import com.example.data.ControlWidgetType
import com.example.data.ControllerProfileEntity
import com.example.data.PairedPcHostEntity
import com.example.data.TrackpadShape
import com.example.protocol.GamepadHidReport
import com.example.protocol.GyroTargetAxis
import com.example.protocol.GyroscopeTelemetryState
import com.example.protocol.PcInputBinding
import com.example.protocol.PollingRatePreset
import com.example.protocol.ResponseCurveType
import com.example.protocol.TransportProtocolMode
import com.example.protocol.TransportTelemetryState
import com.example.ui.LiveControllerInputsState
import com.example.ui.components.CustomizableTouchTrackpad
import com.example.ui.components.NeumorphicPillToggle
import com.example.ui.components.NeumorphicSegmentedPills
import com.example.ui.components.RecessedVerticalFader
import com.example.ui.components.SculptedDpadCross
import com.example.ui.components.TactileKeycapButton
import com.example.ui.components.TactileRotaryEncoderDial
import com.example.ui.components.TactileThumbJoystick
import com.example.ui.components.TelemetrySparklineMiniCard
import com.example.ui.components.neumorphicRaised
import com.example.ui.components.neumorphicRecessed
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmoledCard
import com.example.ui.theme.CeramicSurface
import com.example.ui.theme.HardwareAccentTheme
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LedOnlineGreen
import com.example.ui.theme.LedWarningAmber
import com.example.ui.theme.LocalAmoledBlackMode
import com.example.ui.theme.LocalHardwareAccent
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SettingsModalSection(val title: String) {
    TEMPLATES_AND_LAYOUT("Deck"),
    GYRO_AND_MAPPING("Gyro"),
    PAIRING_PROTOCOLS("Link"),
    TELEMETRY("Stats")
}

/**
 * Full-Screen Landscape Gamepad Controller Home Screen.
 * Uses 100% of the landscape viewport exclusively for the controller, its movable/interchangeable
 * buttons, joysticks, trackpads, and real-time gyroscope motion aiming, with an integrated
 * on-controller Settings button and Gyro ON/OFF button at the top-center bridge.
 */
@Composable
fun ControllerDeckScreen(
    profiles: List<ControllerProfileEntity>,
    activeProfile: ControllerProfileEntity?,
    widgets: List<ControlWidgetEntity>,
    savedHosts: List<PairedPcHostEntity>,
    liveInputs: LiveControllerInputsState,
    gyroState: GyroscopeTelemetryState,
    telemetry: TransportTelemetryState,
    latestReport: GamepadHidReport,
    onSelectProfile: (Int) -> Unit,
    onSelectAccentTheme: (HardwareAccentTheme) -> Unit,
    onToggleAmoledBlack: (Boolean) -> Unit,
    onToggleEngineActive: (Boolean) -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onSelectEditWidget: (Int?) -> Unit,
    onMoveWidget: (ControlWidgetEntity, Float, Float) -> Unit,
    onSwapJoystickAndTrackpad: (ControlWidgetEntity) -> Unit,
    onSwapAllSticksAndTrackpads: () -> Unit,
    onInterchangeTwoWidgets: (ControlWidgetEntity, ControlWidgetEntity) -> Unit,
    onUpdateWidget: (ControlWidgetEntity) -> Unit,
    onAddWidget: (ControlWidgetType, PcInputBinding, String, TrackpadShape) -> Unit,
    onDeleteWidget: (Int) -> Unit,
    onResetLayout: () -> Unit,
    onStickOrTrackpadDeflection: (ControlWidgetEntity, Float, Float) -> Unit,
    onButtonPressChanged: (ControlWidgetEntity, Boolean) -> Unit,
    onDpadDirectionChanged: (Int) -> Unit,
    onRotaryValueChanged: (ControlWidgetEntity?, Float) -> Unit,
    onRotaryCenterClick: () -> Unit,
    onVerticalFaderChanged: (ControlWidgetEntity, Float) -> Unit,
    onToggleGyro: (Boolean) -> Unit,
    onRecenterGyro: () -> Unit,
    onSetGyroTargetAxis: (GyroTargetAxis) -> Unit,
    onSetGyroSensitivity: (Float) -> Unit,
    onSetGyroInvertAxes: (Boolean, Boolean) -> Unit,
    onToggleTurboOverdrive: (Boolean) -> Unit,
    onToggleStickyFaders: (Boolean) -> Unit,
    onSelectPollingPreset: (PollingRatePreset) -> Unit,
    onUpdateGlobalCurveAndDeadzone: (ResponseCurveType, Float) -> Unit,
    onSetProtocolMode: (TransportProtocolMode) -> Unit,
    onSetHidCompatibilityProfile: (com.example.protocol.HidCompatibilityProfile) -> Unit,
    onRegisterBluetoothHid: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    onConnectBtHost: (String) -> Unit,
    onSaveAndConnectUdpHost: (String, String, Int, TransportProtocolMode) -> Unit,
    onSelectSavedHost: (PairedPcHostEntity) -> Unit,
    onDeleteSavedHost: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalHardwareAccent.current
    val isAmoled = LocalAmoledBlackMode.current
    var isSettingsDialogOpen by rememberSaveable { mutableStateOf(false) }
    var showInterchangeStrip by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (isAmoled) AmoledBlack else CeramicSurface)
            .testTag("full_screen_landscape_controller")
    ) {
        val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current

        // 1. Full-Bleed Sculpted AMOLED Black Ergonomic Gamepad Chassis Canvas + Live Gyro Horizon Reticle
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val shellPath = Path().apply {
                moveTo(w * 0.10f, h * 0.025f)
                lineTo(w * 0.36f, h * 0.025f)
                lineTo(w * 0.41f, h * 0.075f)
                lineTo(w * 0.59f, h * 0.075f)
                lineTo(w * 0.64f, h * 0.025f)
                lineTo(w * 0.90f, h * 0.025f)
                quadraticTo(w * 0.99f, h * 0.04f, w * 0.985f, h * 0.30f)
                lineTo(w * 0.965f, h * 0.86f)
                quadraticTo(w * 0.945f, h * 0.985f, w * 0.78f, h * 0.97f)
                lineTo(w * 0.61f, h * 0.87f)
                lineTo(w * 0.39f, h * 0.87f)
                lineTo(w * 0.22f, h * 0.97f)
                quadraticTo(w * 0.055f, h * 0.985f, w * 0.035f, h * 0.86f)
                lineTo(w * 0.015f, h * 0.30f)
                quadraticTo(w * 0.01f, h * 0.04f, w * 0.10f, h * 0.025f)
                close()
            }

            drawPath(
                path = shellPath,
                brush = Brush.verticalGradient(
                    colors = if (isAmoled) {
                        listOf(
                            Color(0xFF111620),
                            Color(0xFF07090E),
                            Color(0xFF020305)
                        )
                    } else {
                        listOf(Color(0xFFF6F8FC), Color(0xFFE5EBF5))
                    }
                )
            )

            drawPath(
                path = shellPath,
                color = accent.primary.copy(alpha = 0.34f),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Top Console Lightbar LED Strip
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accent.primary,
                        accent.glow,
                        accent.primary,
                        Color.Transparent
                    )
                ),
                topLeft = Offset(w * 0.36f, h * 0.035f),
                size = Size(w * 0.28f, 3.5.dp.toPx()),
                cornerRadius = CornerRadius(4f, 4f)
            )

            // Live Gyroscope Horizon & Motion Aim Reticle when Gyro is ON
            if (gyroState.isEnabled) {
                val gyroCenter = Offset(w * 0.50f, h * 0.52f)
                val ringRadius = minOf(w, h) * 0.14f

                drawCircle(
                    color = accent.primary.copy(alpha = 0.28f),
                    radius = ringRadius,
                    center = gyroCenter,
                    style = Stroke(width = 1.4.dp.toPx())
                )

                // Tilted artificial horizon bar reflecting phone roll/pitch
                val tiltAngleRad = Math.toRadians((gyroState.normX * 28f).toDouble())
                val horizonSpan = ringRadius * 0.82f
                val hx = (horizonSpan * cos(tiltAngleRad)).toFloat()
                val hy = (horizonSpan * sin(tiltAngleRad)).toFloat()
                val pitchOffset = (gyroState.normY * ringRadius * 0.45f)

                drawLine(
                    color = accent.primary.copy(alpha = 0.45f),
                    start = Offset(gyroCenter.x - hx, gyroCenter.y + pitchOffset - hy),
                    end = Offset(gyroCenter.x + hx, gyroCenter.y + pitchOffset + hy),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Moving Gyro Aim Reticle Dot
                val dotPos = Offset(
                    x = gyroCenter.x + (gyroState.normX.coerceIn(-1f, 1f) * ringRadius * 0.78f),
                    y = gyroCenter.y + (gyroState.normY.coerceIn(-1f, 1f) * ringRadius * 0.78f)
                )
                drawCircle(
                    color = accent.glow.copy(alpha = 0.35f),
                    radius = 10.dp.toPx(),
                    center = dotPos
                )
                drawCircle(
                    color = accent.primary,
                    radius = 4.5.dp.toPx(),
                    center = dotPos
                )
            }

            if (liveInputs.isLayoutEditMode) {
                val cols = 14
                val rows = 8
                val stepX = w / cols
                val stepY = h / rows
                for (c in 1 until cols) {
                    drawLine(
                        color = accent.primary.copy(alpha = 0.14f),
                        start = Offset(c * stepX, 0f),
                        end = Offset(c * stepX, h),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                for (r in 1 until rows) {
                    drawLine(
                        color = accent.primary.copy(alpha = 0.14f),
                        start = Offset(0f, r * stepY),
                        end = Offset(w, r * stepY),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
        }

        // 2. Render All Movable & Interchangeable Controller Buttons, Joysticks, and Trackpads
        widgets.forEach { widget ->
            val isSelectedInEdit =
                liveInputs.isLayoutEditMode && liveInputs.selectedEditWidgetId == widget.id
            val currentWidget by rememberUpdatedState(widget)
            val customColor = if (widget.customColorHex != 0L) Color(widget.customColorHex) else null

            val effWScale = (widget.widthScale * widget.scale).coerceIn(0.55f, 3.0f)
            val effHScale = (widget.heightScale * widget.scale).coerceIn(0.55f, 2.2f)

            val baseWidthDp = when (widget.resolvedType) {
                ControlWidgetType.THUMB_JOYSTICK -> 110.dp * widget.scale.coerceIn(0.7f, 1.4f)
                ControlWidgetType.TOUCH_TRACKPAD -> 112.dp * effWScale.coerceIn(0.6f, 2.20f)
                ControlWidgetType.DPAD_CROSS -> 120.dp * widget.scale.coerceIn(0.7f, 1.4f)
                ControlWidgetType.ROTARY_ENCODER -> 128.dp * widget.scale.coerceIn(0.7f, 1.4f)
                ControlWidgetType.ANALOG_FADER -> 46.dp
                ControlWidgetType.CIRCULAR_WELL -> 56.dp * effWScale.coerceIn(0.6f, 1.8f)
                ControlWidgetType.PILL_INDICATOR -> 74.dp * effWScale.coerceIn(0.6f, 2.5f)
                ControlWidgetType.KEYCAP_OUTLINE -> 54.dp * effWScale.coerceIn(0.6f, 2.8f)
                else -> 56.dp * effWScale.coerceIn(0.6f, 3.0f)
            }
            val baseHeightDp = when (widget.resolvedType) {
                ControlWidgetType.TOUCH_TRACKPAD -> 112.dp * effHScale.coerceIn(0.6f, 1.85f)
                ControlWidgetType.ANALOG_FADER -> 128.dp * widget.scale.coerceIn(0.7f, 1.4f)
                ControlWidgetType.PILL_INDICATOR -> 38.dp * effHScale.coerceIn(0.6f, 2.0f)
                ControlWidgetType.KEYCAP_OUTLINE -> 54.dp * effHScale.coerceIn(0.6f, 2.2f)
                ControlWidgetType.KEYCAP_SOLID -> 56.dp * effHScale.coerceIn(0.6f, 2.2f)
                else -> baseWidthDp
            }

            val halfW = with(density) { (baseWidthDp / 2f).toPx() }
            val halfH = with(density) { (baseHeightDp / 2f).toPx() }

            val centerX = (widget.normX * canvasWidthPx)
                .coerceIn(halfW + 4f, (canvasWidthPx - halfW - 4f).coerceAtLeast(halfW + 4f))
            val centerY = (widget.normY * canvasHeightPx)
                .coerceIn(halfH + 4f, (canvasHeightPx - halfH - 4f).coerceAtLeast(halfH + 4f))

            val editDragModifier = if (liveInputs.isLayoutEditMode) {
                Modifier
                    .clickable { onSelectEditWidget(widget.id) }
                    .pointerInput(widget.id, canvasWidthPx, canvasHeightPx) {
                        var dragNormX = currentWidget.normX
                        var dragNormY = currentWidget.normY
                        detectDragGestures(
                            onDragStart = {
                                dragNormX = currentWidget.normX
                                dragNormY = currentWidget.normY
                                onSelectEditWidget(currentWidget.id)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragNormX = (dragNormX + dragAmount.x / canvasWidthPx).coerceIn(0.04f, 0.96f)
                                dragNormY = (dragNormY + dragAmount.y / canvasHeightPx).coerceIn(0.05f, 0.95f)
                                onMoveWidget(currentWidget, dragNormX, dragNormY)
                            }
                        )
                    }
            } else {
                Modifier
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (centerX - halfW).roundToInt(),
                            y = (centerY - halfH).roundToInt()
                        )
                    }
                    .then(editDragModifier)
            ) {
                when (widget.resolvedType) {
                    ControlWidgetType.THUMB_JOYSTICK -> {
                        val isRight = when (widget.resolvedBinding) {
                            PcInputBinding.RIGHT_STICK_XY -> true
                            PcInputBinding.LEFT_STICK_XY -> false
                            else -> widget.label.contains("RS", ignoreCase = true) ||
                                widget.label.contains("R3", ignoreCase = true)
                        }
                        val sx = if (isRight) liveInputs.rightStickX else liveInputs.leftStickX
                        val sy = if (isRight) liveInputs.rightStickY else liveInputs.leftStickY

                        TactileThumbJoystick(
                            stickX = sx,
                            stickY = sy,
                            label = widget.label,
                            subLabel = widget.subLabel,
                            isEditMode = liveInputs.isLayoutEditMode,
                            isSelectedInEdit = isSelectedInEdit,
                            onDeflectionChanged = { nx, ny ->
                                onStickOrTrackpadDeflection(widget, nx, ny)
                            },
                            onStickClick = {
                                onButtonPressChanged(widget, true)
                            },
                            baseSize = baseWidthDp
                        )
                    }

                    ControlWidgetType.TOUCH_TRACKPAD -> {
                        val isRight = when (widget.resolvedBinding) {
                            PcInputBinding.RIGHT_STICK_XY -> true
                            PcInputBinding.LEFT_STICK_XY -> false
                            else -> widget.label.contains("RS", ignoreCase = true) ||
                                widget.label.contains("R-PAD", ignoreCase = true) ||
                                widget.label.contains("AIM", ignoreCase = true) ||
                                widget.label.contains("TOUCH", ignoreCase = true)
                        }
                        val px = if (isRight) liveInputs.rightStickX else liveInputs.leftStickX
                        val py = if (isRight) liveInputs.rightStickY else liveInputs.leftStickY

                        CustomizableTouchTrackpad(
                            padX = px,
                            padY = py,
                            label = widget.label,
                            subLabel = widget.subLabel,
                            shapeType = widget.resolvedTrackpadShape,
                            widthScale = effWScale,
                            heightScale = effHScale,
                            isEditMode = liveInputs.isLayoutEditMode,
                            isSelectedInEdit = isSelectedInEdit,
                            onTouchChanged = { nx, ny, _ ->
                                onStickOrTrackpadDeflection(widget, nx, ny)
                            },
                            baseSize = 112.dp,
                            customColor = customColor
                        )
                    }

                    ControlWidgetType.DPAD_CROSS -> {
                        SculptedDpadCross(
                            activeDirectionsMask = liveInputs.dpadMask,
                            isEditMode = liveInputs.isLayoutEditMode,
                            isSelectedInEdit = isSelectedInEdit,
                            onDirectionStateChanged = onDpadDirectionChanged,
                            onCenterPressed = {
                                onButtonPressChanged(widget, true)
                            },
                            crossSize = baseWidthDp
                        )
                    }

                    ControlWidgetType.ROTARY_ENCODER -> {
                        TactileRotaryEncoderDial(
                            normalizedValue = liveInputs.rotaryDialNorm,
                            label = widget.label,
                            subLabel = widget.subLabel,
                            isEditMode = liveInputs.isLayoutEditMode,
                            isSelectedInEdit = isSelectedInEdit,
                            onValueChange = { norm -> onRotaryValueChanged(widget, norm) },
                            onCenterClick = onRotaryCenterClick,
                            dialSize = baseWidthDp
                        )
                    }

                    ControlWidgetType.ANALOG_FADER -> {
                        val isLeftFader = widget.resolvedBinding == PcInputBinding.AXIS_L2_TRIGGER ||
                            widget.label.contains("L2", ignoreCase = true) ||
                            widget.label.contains("LT", ignoreCase = true)
                        val faderVal = if (isLeftFader) {
                            liveInputs.leftTriggerNorm
                        } else {
                            liveInputs.rightTriggerNorm
                        }
                        RecessedVerticalFader(
                            normalizedValue = faderVal,
                            label = widget.label,
                            subLabel = widget.subLabel,
                            autoReturnToZero = !liveInputs.stickyFaders,
                            isEditMode = liveInputs.isLayoutEditMode,
                            isSelectedInEdit = isSelectedInEdit,
                            onValueChanged = { norm -> onVerticalFaderChanged(widget, norm) },
                            faderHeight = baseHeightDp
                        )
                    }

                    else -> {
                        val binding = widget.resolvedBinding
                        val isPressed = when (binding) {
                            PcInputBinding.TOGGLE_TURBO -> liveInputs.turboOverdriveEnabled
                            PcInputBinding.TOGGLE_AIM_ASSIST -> liveInputs.aimAssistEnabled
                            PcInputBinding.AXIS_L2_TRIGGER -> liveInputs.leftTriggerNorm > 0.5f
                            PcInputBinding.AXIS_R2_TRIGGER -> liveInputs.rightTriggerNorm > 0.5f
                            PcInputBinding.DPAD_UP,
                            PcInputBinding.DPAD_DOWN,
                            PcInputBinding.DPAD_LEFT,
                            PcInputBinding.DPAD_RIGHT -> (liveInputs.dpadMask and binding.bitMask) != 0
                            else -> (liveInputs.activeButtonMask and binding.bitMask) != 0
                        }

                        TactileKeycapButton(
                            widgetType = widget.resolvedType,
                            label = widget.label,
                            subLabel = "",
                            isPressed = isPressed,
                            isTurbo = widget.turboEnabled,
                            isEditMode = liveInputs.isLayoutEditMode,
                            isSelectedInEdit = isSelectedInEdit,
                            onPressChanged = { down -> onButtonPressChanged(widget, down) },
                            widthScale = effWScale,
                            heightScale = effHScale,
                            customColor = customColor,
                            showSubLabelAlways = false,
                            binding = binding
                        )
                    }
                }
            }
        }

        // 3. Integrated On-Controller Top Bridge Icon Dock (Icon-only, zero text clutter):
        // [EDIT] • [GYRO] • [RECENTER] • [SWAP] • [SETTINGS]
        val isFpsTemplate = activeProfile?.templateType == "FPS" ||
            activeProfile?.name.equals("fps", ignoreCase = true)
        val bridgeModifier = if (isFpsTemplate) {
            Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = with(density) { (canvasWidthPx * 0.245f).toDp() },
                    top = 8.dp
                )
        } else {
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        }

        Row(
            modifier = bridgeModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Edit / Lock Layout Icon Button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .neumorphicRaised(
                        cornerRadius = 17.dp,
                        elevation = 4.dp,
                        accentFill = if (liveInputs.isLayoutEditMode) accent.primary else null
                    )
                    .clip(CircleShape)
                    .clickable { onToggleEditMode(!liveInputs.isLayoutEditMode) }
                    .testTag("on_controller_edit_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (liveInputs.isLayoutEditMode) Icons.Default.Check else Icons.Default.Edit,
                    contentDescription = "Edit Layout",
                    tint = if (liveInputs.isLayoutEditMode) Color.White else accent.primary,
                    modifier = Modifier.size(15.dp)
                )
            }

            // 2. Gyroscope Motion ON / OFF Icon Button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .neumorphicRaised(
                        cornerRadius = 17.dp,
                        elevation = 4.dp,
                        accentFill = if (gyroState.isEnabled) accent.primary else null
                    )
                    .clip(CircleShape)
                    .clickable { onToggleGyro(!gyroState.isEnabled) }
                    .testTag("on_controller_gyro_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Explore,
                    contentDescription = "Gyroscope Toggle",
                    tint = if (gyroState.isEnabled) Color.White else accent.primary,
                    modifier = Modifier.size(16.dp)
                )
            }

            // 3. One-Tap Gyro Recenter Icon Button (when Gyro is ON)
            if (gyroState.isEnabled) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .neumorphicRaised(cornerRadius = 17.dp, elevation = 3.dp)
                        .clip(CircleShape)
                        .clickable { onRecenterGyro() }
                        .testTag("on_controller_gyro_recenter"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = "Recenter Gyroscope",
                        tint = accent.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 4. Quick Swap Joysticks ⇄ Trackpads Icon Button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .neumorphicRaised(cornerRadius = 17.dp, elevation = 4.dp)
                    .clip(CircleShape)
                    .clickable { onSwapAllSticksAndTrackpads() }
                    .testTag("on_controller_swap_sticks_pads_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Swap Joysticks and Trackpads",
                    tint = accent.primary,
                    modifier = Modifier.size(16.dp)
                )
            }

            // 5. Main On-Controller Settings Icon Button with status LED dot
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .neumorphicRaised(
                        cornerRadius = 18.dp,
                        elevation = 5.dp,
                        accentFill = accent.primary
                    )
                    .border(1.3.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    .clip(CircleShape)
                    .clickable { isSettingsDialogOpen = true }
                    .testTag("on_controller_settings_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Controller Settings",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 5.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (telemetry.isEngineActive) LedOnlineGreen else LedWarningAmber)
                )
            }
        }

        // 4. Compact Icon-First Bottom Floating Inspector HUD (ONLY shown when EDIT mode is active)
        AnimatedVisibility(
            visible = liveInputs.isLayoutEditMode,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
        ) {
            val selectedWidget = widgets.firstOrNull { it.id == liveInputs.selectedEditWidgetId }
                ?: widgets.firstOrNull()

            if (selectedWidget != null) {
                Column(
                    modifier = Modifier
                        .neumorphicRaised(cornerRadius = 20.dp, elevation = 6.dp)
                        .border(1.2.dp, accent.primary.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = selectedWidget.label.take(4).uppercase(),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = accent.primary
                        )

                        // Swap Joystick <-> Trackpad Icon Button
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .neumorphicRaised(
                                    cornerRadius = 16.dp,
                                    elevation = 3.dp,
                                    accentFill = accent.primary
                                )
                                .clip(CircleShape)
                                .clickable { onSwapJoystickAndTrackpad(selectedWidget) }
                                .testTag("hud_swap_stick_trackpad"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "Swap Stick or Trackpad",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Cycle Trackpad Shape Icon Button
                        if (selectedWidget.resolvedType == ControlWidgetType.TOUCH_TRACKPAD) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .neumorphicRaised(cornerRadius = 16.dp, elevation = 3.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val shapes = TrackpadShape.entries
                                        val nextIdx = (shapes.indexOf(selectedWidget.resolvedTrackpadShape) + 1) % shapes.size
                                        val nextShape = shapes[nextIdx]
                                        onUpdateWidget(
                                            selectedWidget.copy(trackpadShape = nextShape.name)
                                        )
                                    }
                                    .testTag("hud_cycle_trackpad_shape"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = "Cycle Trackpad Shape",
                                    tint = accent.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        CompactHudStepper(
                            label = "W ${(selectedWidget.widthScale * 100).roundToInt()}",
                            onMinus = {
                                onUpdateWidget(
                                    selectedWidget.copy(
                                        widthScale = (selectedWidget.widthScale - 0.10f).coerceAtLeast(0.60f)
                                    )
                                )
                            },
                            onPlus = {
                                onUpdateWidget(
                                    selectedWidget.copy(
                                        widthScale = (selectedWidget.widthScale + 0.10f).coerceAtMost(3.00f)
                                    )
                                )
                            }
                        )

                        CompactHudStepper(
                            label = "H ${(selectedWidget.heightScale * 100).roundToInt()}",
                            onMinus = {
                                onUpdateWidget(
                                    selectedWidget.copy(
                                        heightScale = (selectedWidget.heightScale - 0.10f).coerceAtLeast(0.60f)
                                    )
                                )
                            },
                            onPlus = {
                                onUpdateWidget(
                                    selectedWidget.copy(
                                        heightScale = (selectedWidget.heightScale + 0.10f).coerceAtMost(2.20f)
                                    )
                                )
                            }
                        )

                        CompactHudStepper(
                            label = "S ${(selectedWidget.scale * 100).roundToInt()}",
                            onMinus = {
                                onUpdateWidget(
                                    selectedWidget.copy(
                                        scale = (selectedWidget.scale - 0.08f).coerceAtLeast(0.70f)
                                    )
                                )
                            },
                            onPlus = {
                                onUpdateWidget(
                                    selectedWidget.copy(
                                        scale = (selectedWidget.scale + 0.08f).coerceAtMost(1.40f)
                                    )
                                )
                            }
                        )

                        // Interchange Position Icon Toggle
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .neumorphicRaised(
                                    cornerRadius = 16.dp,
                                    elevation = 3.dp,
                                    accentFill = if (showInterchangeStrip) accent.primary else null
                                )
                                .clip(CircleShape)
                                .clickable { showInterchangeStrip = !showInterchangeStrip },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CompareArrows,
                                contentDescription = "Interchange Positions",
                                tint = if (showInterchangeStrip) Color.White else accent.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (widgets.size > 4) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .neumorphicRaised(cornerRadius = 16.dp, elevation = 3.dp)
                                    .clip(CircleShape)
                                    .clickable { onDeleteWidget(selectedWidget.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Control",
                                    tint = InkSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showInterchangeStrip) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            widgets.filter { it.id != selectedWidget.id }.forEach { other ->
                                Box(
                                    modifier = Modifier
                                        .height(26.dp)
                                        .neumorphicRaised(cornerRadius = 13.dp, elevation = 2.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .clickable {
                                            onInterchangeTwoWidgets(selectedWidget, other)
                                        }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = other.label.take(4).uppercase(),
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 5. Full-Featured Landscape Settings Dialog Overlay
    if (isSettingsDialogOpen) {
        ControllerSettingsOverlayDialog(
            profiles = profiles,
            activeProfile = activeProfile,
            widgets = widgets,
            savedHosts = savedHosts,
            liveInputs = liveInputs,
            gyroState = gyroState,
            telemetry = telemetry,
            latestReport = latestReport,
            onDismiss = { isSettingsDialogOpen = false },
            onSelectProfile = onSelectProfile,
            onSelectAccentTheme = onSelectAccentTheme,
            onToggleAmoledBlack = onToggleAmoledBlack,
            onToggleEngineActive = onToggleEngineActive,
            onToggleEditMode = { edit ->
                onToggleEditMode(edit)
                if (edit) isSettingsDialogOpen = false
            },
            onSwapJoystickAndTrackpad = onSwapJoystickAndTrackpad,
            onSwapAllSticksAndTrackpads = onSwapAllSticksAndTrackpads,
            onUpdateWidget = onUpdateWidget,
            onAddWidget = onAddWidget,
            onResetLayout = onResetLayout,
            onToggleGyro = onToggleGyro,
            onRecenterGyro = onRecenterGyro,
            onSetGyroTargetAxis = onSetGyroTargetAxis,
            onSetGyroSensitivity = onSetGyroSensitivity,
            onSetGyroInvertAxes = onSetGyroInvertAxes,
            onToggleTurboOverdrive = onToggleTurboOverdrive,
            onToggleStickyFaders = onToggleStickyFaders,
            onSelectPollingPreset = onSelectPollingPreset,
            onUpdateGlobalCurveAndDeadzone = onUpdateGlobalCurveAndDeadzone,
            onSetProtocolMode = onSetProtocolMode,
            onSetHidCompatibilityProfile = onSetHidCompatibilityProfile,
            onRegisterBluetoothHid = onRegisterBluetoothHid,
            onRefreshBluetooth = onRefreshBluetooth,
            onConnectBtHost = onConnectBtHost,
            onSaveAndConnectUdpHost = onSaveAndConnectUdpHost,
            onSelectSavedHost = onSelectSavedHost,
            onDeleteSavedHost = onDeleteSavedHost
        )
    }
}

@Composable
private fun CompactHudStepper(
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    val accent = LocalHardwareAccent.current
    Row(
        modifier = Modifier
            .height(32.dp)
            .neumorphicRecessed(cornerRadius = 16.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(onClick = onMinus),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "−",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = InkPrimary
            )
        }
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = InkPrimary
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(onClick = onPlus),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = accent.primary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControllerSettingsOverlayDialog(
    profiles: List<ControllerProfileEntity>,
    activeProfile: ControllerProfileEntity?,
    widgets: List<ControlWidgetEntity>,
    savedHosts: List<PairedPcHostEntity>,
    liveInputs: LiveControllerInputsState,
    gyroState: GyroscopeTelemetryState,
    telemetry: TransportTelemetryState,
    latestReport: GamepadHidReport,
    onDismiss: () -> Unit,
    onSelectProfile: (Int) -> Unit,
    onSelectAccentTheme: (HardwareAccentTheme) -> Unit,
    onToggleAmoledBlack: (Boolean) -> Unit,
    onToggleEngineActive: (Boolean) -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onSwapJoystickAndTrackpad: (ControlWidgetEntity) -> Unit,
    onSwapAllSticksAndTrackpads: () -> Unit,
    onUpdateWidget: (ControlWidgetEntity) -> Unit,
    onAddWidget: (ControlWidgetType, PcInputBinding, String, TrackpadShape) -> Unit,
    onResetLayout: () -> Unit,
    onToggleGyro: (Boolean) -> Unit,
    onRecenterGyro: () -> Unit,
    onSetGyroTargetAxis: (GyroTargetAxis) -> Unit,
    onSetGyroSensitivity: (Float) -> Unit,
    onSetGyroInvertAxes: (Boolean, Boolean) -> Unit,
    onToggleTurboOverdrive: (Boolean) -> Unit,
    onToggleStickyFaders: (Boolean) -> Unit,
    onSelectPollingPreset: (PollingRatePreset) -> Unit,
    onUpdateGlobalCurveAndDeadzone: (ResponseCurveType, Float) -> Unit,
    onSetProtocolMode: (TransportProtocolMode) -> Unit,
    onSetHidCompatibilityProfile: (com.example.protocol.HidCompatibilityProfile) -> Unit,
    onRegisterBluetoothHid: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    onConnectBtHost: (String) -> Unit,
    onSaveAndConnectUdpHost: (String, String, Int, TransportProtocolMode) -> Unit,
    onSelectSavedHost: (PairedPcHostEntity) -> Unit,
    onDeleteSavedHost: (Int) -> Unit
) {
    val accent = LocalHardwareAccent.current
    val isAmoled = LocalAmoledBlackMode.current
    var currentSection by rememberSaveable {
        mutableStateOf(SettingsModalSection.TEMPLATES_AND_LAYOUT)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .padding(horizontal = 24.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .neumorphicRaised(cornerRadius = 28.dp, elevation = 8.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (isAmoled) AmoledCard else CeramicSurface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .neumorphicRaised(
                                    cornerRadius = 12.dp,
                                    elevation = 3.dp,
                                    accentFill = accent.primary
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = activeProfile?.name ?: "TactilePad",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = InkPrimary
                            )
                            Text(
                                text = "%.1f ms • ${telemetry.actualReportRateHz} Hz".format(
                                    telemetry.currentLatencyMs
                                ),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = accent.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsModalSection.entries.forEach { section ->
                            val selected = section == currentSection
                            val sectionIcon = when (section) {
                                SettingsModalSection.TEMPLATES_AND_LAYOUT -> Icons.Default.Dashboard
                                SettingsModalSection.GYRO_AND_MAPPING -> Icons.Default.Explore
                                SettingsModalSection.PAIRING_PROTOCOLS -> Icons.Default.Bluetooth
                                SettingsModalSection.TELEMETRY -> Icons.Default.Speed
                            }
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .neumorphicRaised(
                                        cornerRadius = 18.dp,
                                        elevation = 3.dp,
                                        accentFill = if (selected) accent.primary else null
                                    )
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { currentSection = section }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = sectionIcon,
                                        contentDescription = section.title,
                                        tint = if (selected) Color.White else accent.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = section.title,
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (selected) Color.White else InkPrimary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeumorphicPillToggle(
                            isLeftActive = telemetry.isEngineActive,
                            leftLabel = "ON",
                            rightLabel = "OFF",
                            onToggle = onToggleEngineActive,
                            modifier = Modifier.width(88.dp)
                        )

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .neumorphicRaised(cornerRadius = 18.dp, elevation = 3.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                                .testTag("close_settings_modal_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Settings",
                                tint = InkPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (currentSection) {
                        SettingsModalSection.TEMPLATES_AND_LAYOUT -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GyroscopeSettingsCard(
                                    gyroState = gyroState,
                                    onToggleGyro = onToggleGyro,
                                    onRecenterGyro = onRecenterGyro,
                                    onSetGyroTargetAxis = onSetGyroTargetAxis,
                                    onSetGyroSensitivity = onSetGyroSensitivity,
                                    onSetGyroInvertAxes = onSetGyroInvertAxes
                                )

                                // Compact Template Selector Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    profiles.forEach { profile ->
                                        val isSelected = profile.id == activeProfile?.id
                                        Row(
                                            modifier = Modifier
                                                .height(42.dp)
                                                .neumorphicRaised(
                                                    cornerRadius = 21.dp,
                                                    elevation = 4.dp,
                                                    accentFill = if (isSelected) accent.primary else null
                                                )
                                                .clip(RoundedCornerShape(21.dp))
                                                .clickable { onSelectProfile(profile.id) }
                                                .padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SportsEsports,
                                                contentDescription = null,
                                                tint = if (isSelected) Color.White else accent.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = profile.resolvedTemplate.title,
                                                fontFamily = SpaceGroteskFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isSelected) Color.White else InkPrimary
                                            )
                                        }
                                    }
                                }

                                // Quick Action Icon Bar: Edit Deck • Swap Sticks/Pads • Reset Deck • Spawn Controls
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(40.dp)
                                            .neumorphicRaised(
                                                cornerRadius = 20.dp,
                                                elevation = 4.dp,
                                                accentFill = accent.primary
                                            )
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { onToggleEditMode(true) }
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit Layout",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "EDIT",
                                                fontFamily = SpaceGroteskFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = Color.White
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .height(40.dp)
                                            .neumorphicRaised(cornerRadius = 20.dp, elevation = 4.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { onSwapAllSticksAndTrackpads() }
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SwapHoriz,
                                                contentDescription = "Swap Sticks and Trackpads",
                                                tint = accent.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "STICK⇄PAD",
                                                fontFamily = SpaceGroteskFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = InkPrimary
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .neumorphicRaised(cornerRadius = 20.dp, elevation = 4.dp)
                                            .clip(CircleShape)
                                            .clickable { onResetLayout() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RestartAlt,
                                            contentDescription = "Reset Layout",
                                            tint = InkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    val spawnOptions = listOf(
                                        Triple(ControlWidgetType.TOUCH_TRACKPAD, PcInputBinding.RIGHT_STICK_XY, "PAD"),
                                        Triple(ControlWidgetType.THUMB_JOYSTICK, PcInputBinding.LEFT_STICK_XY, "STK"),
                                        Triple(ControlWidgetType.CIRCULAR_WELL, PcInputBinding.XINPUT_A, "BTN"),
                                        Triple(ControlWidgetType.PILL_INDICATOR, PcInputBinding.XINPUT_LB, "BMP"),
                                        Triple(ControlWidgetType.ROTARY_ENCODER, PcInputBinding.ROTARY_DIAL_AXIS, "DIAL"),
                                        Triple(ControlWidgetType.ANALOG_FADER, PcInputBinding.AXIS_R2_TRIGGER, "R2")
                                    )
                                    spawnOptions.forEach { (type, bind, tag) ->
                                        Box(
                                            modifier = Modifier
                                                .height(36.dp)
                                                .neumorphicRaised(cornerRadius = 18.dp, elevation = 3.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable {
                                                    onAddWidget(type, bind, tag, TrackpadShape.ROUNDED_SQUARE)
                                                }
                                                .padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = null,
                                                    tint = accent.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = type.shortBadge,
                                                    fontFamily = SpaceGroteskFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    color = InkPrimary
                                                )
                                            }
                                        }
                                    }
                                }

                                widgets.filter { it.resolvedType.isSwappableStickOrPad }.forEach { stickOrPad ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .neumorphicRecessed(cornerRadius = 16.dp)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stickOrPad.label,
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = InkPrimary
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .neumorphicRaised(
                                                        cornerRadius = 15.dp,
                                                        elevation = 2.dp,
                                                        accentFill = accent.primary
                                                    )
                                                    .clip(CircleShape)
                                                    .clickable { onSwapJoystickAndTrackpad(stickOrPad) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.SwapHoriz,
                                                    contentDescription = "Swap Stick or Pad",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }

                                            TrackpadShape.entries.forEach { shapeOption ->
                                                val activeShape = stickOrPad.resolvedTrackpadShape == shapeOption
                                                Box(
                                                    modifier = Modifier
                                                        .height(28.dp)
                                                        .neumorphicRaised(
                                                            cornerRadius = 14.dp,
                                                            elevation = 2.dp,
                                                            accentFill = if (activeShape) accent.primaryDark else null
                                                        )
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable {
                                                            onUpdateWidget(
                                                                stickOrPad.copy(
                                                                    widgetType = ControlWidgetType.TOUCH_TRACKPAD.name,
                                                                    trackpadShape = shapeOption.name
                                                                )
                                                            )
                                                        }
                                                        .padding(horizontal = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = shapeOption.shortTag,
                                                        fontFamily = SpaceGroteskFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.sp,
                                                        color = if (activeShape) Color.White else InkPrimary
                                                    )
                                                }
                                            }

                                            CompactHudStepper(
                                                label = "W ${(stickOrPad.widthScale * 100).roundToInt()}",
                                                onMinus = {
                                                    onUpdateWidget(
                                                        stickOrPad.copy(
                                                            widthScale = (stickOrPad.widthScale - 0.10f).coerceAtLeast(0.60f)
                                                        )
                                                    )
                                                },
                                                onPlus = {
                                                    onUpdateWidget(
                                                        stickOrPad.copy(
                                                            widthScale = (stickOrPad.widthScale + 0.10f).coerceAtMost(1.85f)
                                                        )
                                                    )
                                                }
                                            )

                                            CompactHudStepper(
                                                label = "H ${(stickOrPad.heightScale * 100).roundToInt()}",
                                                onMinus = {
                                                    onUpdateWidget(
                                                        stickOrPad.copy(
                                                            heightScale = (stickOrPad.heightScale - 0.10f).coerceAtLeast(0.60f)
                                                        )
                                                    )
                                                },
                                                onPlus = {
                                                    onUpdateWidget(
                                                        stickOrPad.copy(
                                                            heightScale = (stickOrPad.heightScale + 0.10f).coerceAtMost(1.65f)
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .neumorphicRecessed(cornerRadius = 18.dp)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "AMOLED",
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = InkPrimary
                                        )
                                        Switch(
                                            checked = isAmoled,
                                            onCheckedChange = onToggleAmoledBlack,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = accent.primary
                                            )
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HardwareAccentTheme.entries.forEach { themeOption ->
                                            val isSelected = themeOption == liveInputs.activeAccentTheme
                                            Box(
                                                modifier = Modifier
                                                    .size(if (isSelected) 24.dp else 18.dp)
                                                    .clip(CircleShape)
                                                    .background(themeOption.primary)
                                                    .border(
                                                        width = if (isSelected) 2.dp else 1.dp,
                                                        color = Color.White,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { onSelectAccentTheme(themeOption) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsModalSection.GYRO_AND_MAPPING -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GyroscopeSettingsCard(
                                    gyroState = gyroState,
                                    onToggleGyro = onToggleGyro,
                                    onRecenterGyro = onRecenterGyro,
                                    onSetGyroTargetAxis = onSetGyroTargetAxis,
                                    onSetGyroSensitivity = onSetGyroSensitivity,
                                    onSetGyroInvertAxes = onSetGyroInvertAxes
                                )

                                InputMappingStudioScreen(
                                    activeProfile = activeProfile,
                                    widgets = widgets,
                                    liveInputs = liveInputs,
                                    onUpdateGlobalCurveAndDeadzone = onUpdateGlobalCurveAndDeadzone,
                                    onUpdateWidget = onUpdateWidget,
                                    onToggleStickyFaders = onToggleStickyFaders,
                                    modifier = Modifier.height(620.dp)
                                )
                            }
                        }

                        SettingsModalSection.PAIRING_PROTOCOLS -> {
                            PairingProtocolsScreen(
                                telemetry = telemetry,
                                savedHosts = savedHosts,
                                onSetProtocolMode = onSetProtocolMode,
                                onSetHidCompatibilityProfile = onSetHidCompatibilityProfile,
                                onSetPollingPreset = onSelectPollingPreset,
                                onRegisterBluetoothHid = onRegisterBluetoothHid,
                                onRefreshBluetooth = onRefreshBluetooth,
                                onConnectBtHost = onConnectBtHost,
                                onSaveAndConnectUdpHost = onSaveAndConnectUdpHost,
                                onSelectSavedHost = onSelectSavedHost,
                                onDeleteSavedHost = onDeleteSavedHost
                            )
                        }

                        SettingsModalSection.TELEMETRY -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TelemetrySparklineMiniCard(
                                        valueText = "%.1f".format(telemetry.currentLatencyMs),
                                        unitLabel = "MS",
                                        dataPoints = telemetry.latencyHistoryMs,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TelemetrySparklineMiniCard(
                                        valueText = "${telemetry.actualReportRateHz}",
                                        unitLabel = "HZ",
                                        dataPoints = telemetry.rateHistoryHz,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TelemetrySparklineMiniCard(
                                        valueText = "${telemetry.throughputHistoryBps.lastOrNull()?.roundToInt() ?: 138}",
                                        unitLabel = "B/S",
                                        dataPoints = telemetry.throughputHistoryBps,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                val pollingPresets = listOf(
                                    PollingRatePreset.RATE_125HZ,
                                    PollingRatePreset.RATE_500HZ,
                                    PollingRatePreset.RATE_1000HZ
                                )
                                val currentIdx = pollingPresets.indexOf(telemetry.pollingPreset).coerceAtLeast(1)
                                NeumorphicSegmentedPills(
                                    options = listOf("125 Hz", "500 Hz", "1000 Hz"),
                                    selectedIndex = currentIdx,
                                    onSelect = { index ->
                                        onSelectPollingPreset(pollingPresets[index])
                                    }
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .neumorphicRecessed(cornerRadius = 16.dp)
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = latestReport.toHexInspectionString(),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = accent.primary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "TURBO",
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = InkPrimary
                                        )
                                        Switch(
                                            checked = liveInputs.turboOverdriveEnabled,
                                            onCheckedChange = onToggleTurboOverdrive
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GyroscopeSettingsCard(
    gyroState: GyroscopeTelemetryState,
    onToggleGyro: (Boolean) -> Unit,
    onRecenterGyro: () -> Unit,
    onSetGyroTargetAxis: (GyroTargetAxis) -> Unit,
    onSetGyroSensitivity: (Float) -> Unit,
    onSetGyroInvertAxes: (Boolean, Boolean) -> Unit
) {
    val accent = LocalHardwareAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .neumorphicRecessed(cornerRadius = 18.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .neumorphicRaised(
                    cornerRadius = 17.dp,
                    elevation = 3.dp,
                    accentFill = if (gyroState.isEnabled) accent.primary else null
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Explore,
                contentDescription = "Gyroscope",
                tint = if (gyroState.isEnabled) Color.White else accent.primary,
                modifier = Modifier.size(18.dp)
            )
        }

        NeumorphicPillToggle(
            isLeftActive = gyroState.isEnabled,
            leftLabel = "ON",
            rightLabel = "OFF",
            onToggle = onToggleGyro,
            modifier = Modifier.width(88.dp),
            testTag = "settings_gyro_toggle"
        )

        Box(
            modifier = Modifier
                .size(32.dp)
                .neumorphicRaised(cornerRadius = 16.dp, elevation = 3.dp)
                .clip(CircleShape)
                .clickable { onRecenterGyro() }
                .testTag("settings_recenter_gyro_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CenterFocusStrong,
                contentDescription = "Recenter Gyroscope",
                tint = accent.primary,
                modifier = Modifier.size(16.dp)
            )
        }

        GyroTargetAxis.entries.forEach { target ->
            val isSelected = target == gyroState.targetAxis
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .neumorphicRaised(
                        cornerRadius = 15.dp,
                        elevation = 2.dp,
                        accentFill = if (isSelected) accent.primary else null
                    )
                    .clip(RoundedCornerShape(15.dp))
                    .clickable { onSetGyroTargetAxis(target) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = target.shortBadge,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (isSelected) Color.White else InkPrimary
                )
            }
        }

        CompactHudStepper(
            label = "${(gyroState.sensitivity * 100).roundToInt()}%",
            onMinus = {
                onSetGyroSensitivity((gyroState.sensitivity - 0.15f).coerceAtLeast(0.40f))
            },
            onPlus = {
                onSetGyroSensitivity((gyroState.sensitivity + 0.15f).coerceAtMost(3.00f))
            }
        )

        Box(
            modifier = Modifier
                .height(30.dp)
                .neumorphicRaised(
                    cornerRadius = 15.dp,
                    elevation = 2.dp,
                    accentFill = if (gyroState.invertX) accent.primaryDark else null
                )
                .clip(RoundedCornerShape(15.dp))
                .clickable { onSetGyroInvertAxes(!gyroState.invertX, gyroState.invertY) }
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Invert X",
                    tint = if (gyroState.invertX) Color.White else accent.primary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "X",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (gyroState.invertX) Color.White else InkPrimary
                )
            }
        }

        Box(
            modifier = Modifier
                .height(30.dp)
                .neumorphicRaised(
                    cornerRadius = 15.dp,
                    elevation = 2.dp,
                    accentFill = if (gyroState.invertY) accent.primaryDark else null
                )
                .clip(RoundedCornerShape(15.dp))
                .clickable { onSetGyroInvertAxes(gyroState.invertX, !gyroState.invertY) }
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = "Invert Y",
                    tint = if (gyroState.invertY) Color.White else accent.primary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Y",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (gyroState.invertY) Color.White else InkPrimary
                )
            }
        }
    }
}
