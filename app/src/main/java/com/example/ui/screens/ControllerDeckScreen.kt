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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.filled.Palette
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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

private data class QuickSpawnOption(
    val type: ControlWidgetType,
    val binding: PcInputBinding,
    val label: String,
    val shape: TrackpadShape = TrackpadShape.ROUNDED_SQUARE
)

private val QUICK_BUTTON_SPAWN_OPTIONS = listOf(
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.XINPUT_A, "A"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.XINPUT_B, "B"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.XINPUT_X, "X"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.XINPUT_Y, "Y"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.XINPUT_LB, "L1"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.XINPUT_RB, "R1"),
    QuickSpawnOption(ControlWidgetType.CIRCULAR_WELL, PcInputBinding.AXIS_L2_TRIGGER, "L2"),
    QuickSpawnOption(ControlWidgetType.CIRCULAR_WELL, PcInputBinding.AXIS_R2_TRIGGER, "R2"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_OUTLINE, PcInputBinding.XINPUT_L3, "L3"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_OUTLINE, PcInputBinding.XINPUT_R3, "R3"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.DPAD_UP, "up"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.DPAD_DOWN, "down"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.DPAD_LEFT, "left"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.DPAD_RIGHT, "right"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.XINPUT_START, "Menu"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.XINPUT_BACK, "Options"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.XINPUT_GUIDE, "Xbox"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.TOGGLE_TURBO, "Turbo"),
    QuickSpawnOption(ControlWidgetType.KEYCAP_SOLID, PcInputBinding.TOGGLE_AIM_ASSIST, "Aim")
)

private val QUICK_ANALOG_SPAWN_OPTIONS = listOf(
    QuickSpawnOption(
        ControlWidgetType.TOUCH_TRACKPAD,
        PcInputBinding.LEFT_STICK_XY,
        "LS",
        TrackpadShape.WIDE_RECT
    ),
    QuickSpawnOption(
        ControlWidgetType.TOUCH_TRACKPAD,
        PcInputBinding.RIGHT_STICK_XY,
        "RS",
        TrackpadShape.WIDE_RECT
    ),
    QuickSpawnOption(ControlWidgetType.THUMB_JOYSTICK, PcInputBinding.LEFT_STICK_XY, "LS"),
    QuickSpawnOption(ControlWidgetType.THUMB_JOYSTICK, PcInputBinding.RIGHT_STICK_XY, "RS"),
    QuickSpawnOption(ControlWidgetType.DPAD_CROSS, PcInputBinding.DPAD_UP, "D-PAD"),
    QuickSpawnOption(ControlWidgetType.ANALOG_FADER, PcInputBinding.AXIS_L2_TRIGGER, "L2"),
    QuickSpawnOption(ControlWidgetType.ANALOG_FADER, PcInputBinding.AXIS_R2_TRIGGER, "R2"),
    QuickSpawnOption(ControlWidgetType.ROTARY_ENCODER, PcInputBinding.ROTARY_DIAL_AXIS, "DIAL")
)

private val WIDGET_COLOR_SWATCHES = listOf(
    0L to Color(0xFF94A3B8),       // Theme Default
    0xFFF472B6L to Color(0xFFF472B6), // Pink
    0xFFEF4444L to Color(0xFFEF4444), // Red
    0xFFF59E0BL to Color(0xFFF59E0B), // Amber Orange
    0xFF22C55EL to Color(0xFF22C55E), // Emerald Green
    0xFF5865F2L to Color(0xFF5865F2), // Indigo Blue
    0xFF38BDF8L to Color(0xFF38BDF8)  // Cyan
)

/**
 * Full-Screen Landscape Gamepad Controller Home Screen.
 * Starts as an empty borderless canvas onto which the user can add, position, resize,
 * color, and combine their own buttons, joysticks, and trackpads in their own layout.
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
    onAddComboButton: (List<PcInputBinding>, String, ControlWidgetType) -> Unit = { _, _, _ -> },
    onToggleComboBinding: (ControlWidgetEntity, PcInputBinding) -> Unit = { _, _ -> },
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
    var isAddControlPaletteOpen by rememberSaveable { mutableStateOf(false) }
    var showInterchangeStrip by remember { mutableStateOf(false) }
    var showComboPickerStrip by remember { mutableStateOf(true) }
    var showColorStyleStrip by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (isAmoled) AmoledBlack else CeramicSurface)
            .testTag("full_screen_landscape_controller")
    ) {
        val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current

        // 1. Borderless Edge-to-Edge AMOLED Black Canvas (renders Gyro Reticle when Gyro is ON & Edit Grid in Edit Mode)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (gyroState.isEnabled) {
                val gyroCenter = Offset(w * 0.50f, h * 0.52f)
                val ringRadius = minOf(w, h) * 0.14f

                drawCircle(
                    color = accent.primary.copy(alpha = 0.28f),
                    radius = ringRadius,
                    center = gyroCenter,
                    style = Stroke(width = 1.4.dp.toPx())
                )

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

            if (liveInputs.isLayoutEditMode || isAddControlPaletteOpen) {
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

        // 2. Empty Screen Prompt when no controls have been added yet
        if (widgets.isEmpty() && !isAddControlPaletteOpen) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .height(48.dp)
                    .neumorphicRaised(
                        cornerRadius = 24.dp,
                        elevation = 6.dp,
                        accentFill = accent.primary
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .clickable {
                        onToggleEditMode(true)
                        isAddControlPaletteOpen = true
                    }
                    .padding(horizontal = 20.dp)
                    .testTag("empty_canvas_add_controls_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Buttons to Empty Screen",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "ADD BUTTONS",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 0.8.sp,
                        color = Color.White
                    )
                }
            }
        }

        // 3. Render All User-Added Controller Buttons, Joysticks, and Trackpads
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
                        val comboBindings = widget.resolvedComboBindings
                        val isPressed = comboBindings.isNotEmpty() && comboBindings.all { b ->
                            when (b) {
                                PcInputBinding.TOGGLE_TURBO -> liveInputs.turboOverdriveEnabled
                                PcInputBinding.TOGGLE_AIM_ASSIST -> liveInputs.aimAssistEnabled
                                PcInputBinding.AXIS_L2_TRIGGER -> liveInputs.leftTriggerNorm > 0.5f
                                PcInputBinding.AXIS_R2_TRIGGER -> liveInputs.rightTriggerNorm > 0.5f
                                PcInputBinding.DPAD_UP,
                                PcInputBinding.DPAD_DOWN,
                                PcInputBinding.DPAD_LEFT,
                                PcInputBinding.DPAD_RIGHT -> (liveInputs.dpadMask and b.bitMask) != 0
                                else -> (liveInputs.activeButtonMask and b.bitMask) != 0
                            }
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

        // 4. Integrated On-Controller Top Bridge Icon Dock:
        // [+] • [EDIT] • [GYRO] • [RECENTER] • [SWAP] • [SETTINGS]
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Add Button / Control Palette Toggle (+)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .neumorphicRaised(
                        cornerRadius = 17.dp,
                        elevation = 4.dp,
                        accentFill = if (isAddControlPaletteOpen) accent.primary else null
                    )
                    .clip(CircleShape)
                    .clickable {
                        val nextOpen = !isAddControlPaletteOpen
                        isAddControlPaletteOpen = nextOpen
                        if (nextOpen && !liveInputs.isLayoutEditMode) {
                            onToggleEditMode(true)
                        }
                    }
                    .testTag("on_controller_add_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isAddControlPaletteOpen) Icons.Default.Close else Icons.Default.Add,
                    contentDescription = "Add Control to Layout",
                    tint = if (isAddControlPaletteOpen) Color.White else accent.primary,
                    modifier = Modifier.size(17.dp)
                )
            }

            // 2. Edit / Lock Layout Icon Button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .neumorphicRaised(
                        cornerRadius = 17.dp,
                        elevation = 4.dp,
                        accentFill = if (liveInputs.isLayoutEditMode) accent.primary else null
                    )
                    .clip(CircleShape)
                    .clickable {
                        val nextEdit = !liveInputs.isLayoutEditMode
                        onToggleEditMode(nextEdit)
                        if (!nextEdit) {
                            isAddControlPaletteOpen = false
                        }
                    }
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

            // 3. Gyroscope Motion ON / OFF Icon Button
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

            // 4. One-Tap Gyro Recenter Icon Button (when Gyro is ON)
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

            // 5. Quick Swap Joysticks ⇄ Trackpads Icon Button (when sticks/pads exist)
            if (widgets.any { it.resolvedType.isSwappableStickOrPad }) {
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
            }

            // 6. Main On-Controller Settings Icon Button with status LED dot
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

        // 5. Floating On-Canvas Add Control Palette (Tap any button, combo, stick, or trackpad to place it onto the screen)
        AnimatedVisibility(
            visible = isAddControlPaletteOpen,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 50.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .neumorphicRaised(cornerRadius = 22.dp, elevation = 8.dp)
                    .border(1.2.dp, accent.primary.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Single Gamepad Buttons + Multi-Button Combo Spawner
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Spawn Multi-Button Combo Key
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .neumorphicRaised(
                                cornerRadius = 16.dp,
                                elevation = 3.dp,
                                accentFill = accent.primary
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onAddComboButton(
                                    listOf(PcInputBinding.XINPUT_LB, PcInputBinding.XINPUT_RB),
                                    "",
                                    ControlWidgetType.KEYCAP_SOLID
                                )
                                showComboPickerStrip = true
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("palette_add_combo_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Combo Button",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "COMBO BTN",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = Color.White
                            )
                        }
                    }

                    QUICK_BUTTON_SPAWN_OPTIONS.forEach { opt ->
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .neumorphicRaised(cornerRadius = 16.dp, elevation = 3.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onAddWidget(opt.type, opt.binding, opt.label, opt.shape)
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("palette_spawn_${opt.label.lowercase()}"),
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
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = opt.label.uppercase(),
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                }

                // Row 2: Joysticks, Trackpads, D-Pad, Triggers & Clear Canvas
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_ANALOG_SPAWN_OPTIONS.forEach { opt ->
                        val tagText = when (opt.type) {
                            ControlWidgetType.TOUCH_TRACKPAD -> "${opt.label} PAD"
                            ControlWidgetType.THUMB_JOYSTICK -> "${opt.label} STICK"
                            ControlWidgetType.ANALOG_FADER -> "${opt.label} SLIDER"
                            else -> opt.label
                        }
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .neumorphicRaised(cornerRadius = 16.dp, elevation = 3.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onAddWidget(opt.type, opt.binding, opt.label, opt.shape)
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
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = tagText,
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = InkPrimary
                                )
                            }
                        }
                    }

                    if (widgets.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .neumorphicRaised(cornerRadius = 16.dp, elevation = 3.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onResetLayout() }
                                .padding(horizontal = 10.dp)
                                .testTag("palette_clear_all_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Clear All Controls",
                                    tint = InkSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "CLEAR ALL",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Compact Bottom Floating Inspector HUD (shown in EDIT mode when a control is selected)
        AnimatedVisibility(
            visible = liveInputs.isLayoutEditMode && widgets.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
        ) {
            val selectedWidget = widgets.firstOrNull { it.id == liveInputs.selectedEditWidgetId }
                ?: widgets.firstOrNull()

            if (selectedWidget != null) {
                val isButtonWidget = selectedWidget.resolvedType != ControlWidgetType.THUMB_JOYSTICK &&
                    selectedWidget.resolvedType != ControlWidgetType.TOUCH_TRACKPAD &&
                    selectedWidget.resolvedType != ControlWidgetType.DPAD_CROSS &&
                    selectedWidget.resolvedType != ControlWidgetType.ROTARY_ENCODER &&
                    selectedWidget.resolvedType != ControlWidgetType.ANALOG_FADER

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
                            text = selectedWidget.label.take(9).uppercase(),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = accent.primary
                        )

                        // Toggle Add Palette button right from the bottom HUD
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .neumorphicRaised(
                                    cornerRadius = 16.dp,
                                    elevation = 3.dp,
                                    accentFill = if (isAddControlPaletteOpen) accent.primary else null
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { isAddControlPaletteOpen = !isAddControlPaletteOpen }
                                .padding(horizontal = 10.dp)
                                .testTag("hud_toggle_add_palette"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Controls",
                                    tint = if (isAddControlPaletteOpen) Color.White else accent.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "ADD",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (isAddControlPaletteOpen) Color.White else InkPrimary
                                )
                            }
                        }

                        // Spawn New Custom Combination Button (+ COMBO) directly on deck
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .neumorphicRaised(
                                    cornerRadius = 16.dp,
                                    elevation = 3.dp,
                                    accentFill = accent.primary
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onAddComboButton(
                                        listOf(PcInputBinding.XINPUT_LB, PcInputBinding.XINPUT_RB),
                                        "",
                                        ControlWidgetType.KEYCAP_SOLID
                                    )
                                    showComboPickerStrip = true
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("hud_add_combo_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Combo Button",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "COMBO",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = Color.White
                                )
                            }
                        }

                        // Toggle Combo Button Assignment Row for selected button
                        if (isButtonWidget) {
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .neumorphicRaised(
                                        cornerRadius = 16.dp,
                                        elevation = 3.dp,
                                        accentFill = if (showComboPickerStrip) accent.primaryDark else null
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { showComboPickerStrip = !showComboPickerStrip }
                                    .padding(horizontal = 8.dp)
                                    .testTag("hud_toggle_combo_picker"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "SET COMBO",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = if (showComboPickerStrip) Color.White else accent.primary
                                )
                            }
                        }

                        // Color & Shape Style Toggle
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .neumorphicRaised(
                                    cornerRadius = 16.dp,
                                    elevation = 3.dp,
                                    accentFill = if (showColorStyleStrip) accent.primary else null
                                )
                                .clip(CircleShape)
                                .clickable { showColorStyleStrip = !showColorStyleStrip }
                                .testTag("hud_toggle_color_style"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Color & Button Shape",
                                tint = if (showColorStyleStrip) Color.White else accent.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        // Swap Joystick <-> Trackpad Icon Button
                        if (selectedWidget.resolvedType.isSwappableStickOrPad) {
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
                        if (widgets.size > 1) {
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
                        }

                        // Delete Selected Control (always available so user can remove any control)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .neumorphicRaised(cornerRadius = 16.dp, elevation = 3.dp)
                                .clip(CircleShape)
                                .clickable { onDeleteWidget(selectedWidget.id) }
                                .testTag("hud_delete_selected_widget"),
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

                    // Color Swatch & Button Shape Strip
                    AnimatedVisibility(visible = showColorStyleStrip) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WIDGET_COLOR_SWATCHES.forEach { (hexVal, colorPreview) ->
                                val isCurrentColor = selectedWidget.customColorHex == hexVal
                                Box(
                                    modifier = Modifier
                                        .size(if (isCurrentColor) 24.dp else 19.dp)
                                        .clip(CircleShape)
                                        .background(if (hexVal == 0L) accent.primary else colorPreview)
                                        .border(
                                            width = if (isCurrentColor) 2.dp else 1.dp,
                                            color = Color.White,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            onUpdateWidget(
                                                selectedWidget.copy(customColorHex = hexVal)
                                            )
                                        }
                                )
                            }

                            if (isButtonWidget) {
                                val buttonShapes = listOf(
                                    ControlWidgetType.KEYCAP_SOLID,
                                    ControlWidgetType.KEYCAP_OUTLINE,
                                    ControlWidgetType.CIRCULAR_WELL,
                                    ControlWidgetType.PILL_INDICATOR
                                )
                                buttonShapes.forEach { shapeType ->
                                    val isCurrentShape = selectedWidget.resolvedType == shapeType
                                    Box(
                                        modifier = Modifier
                                            .height(26.dp)
                                            .neumorphicRaised(
                                                cornerRadius = 13.dp,
                                                elevation = 2.dp,
                                                accentFill = if (isCurrentShape) accent.primary else null
                                            )
                                            .clip(RoundedCornerShape(13.dp))
                                            .clickable {
                                                onUpdateWidget(
                                                    selectedWidget.copy(widgetType = shapeType.name)
                                                )
                                            }
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = shapeType.shortBadge,
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = if (isCurrentShape) Color.White else InkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Multi-Button Combination Selector Strip for the selected custom button
                    AnimatedVisibility(visible = isButtonWidget && showComboPickerStrip) {
                        val activeComboBindings = selectedWidget.resolvedComboBindings
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PcInputBinding.combinableBindings.forEach { bindingOption ->
                                val isBound = activeComboBindings.contains(bindingOption)
                                Box(
                                    modifier = Modifier
                                        .height(26.dp)
                                        .neumorphicRaised(
                                            cornerRadius = 13.dp,
                                            elevation = 2.dp,
                                            accentFill = if (isBound) accent.primary else null
                                        )
                                        .clip(RoundedCornerShape(13.dp))
                                        .clickable {
                                            onToggleComboBinding(selectedWidget, bindingOption)
                                        }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = bindingOption.shortTag,
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = if (isBound) Color.White else InkPrimary
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showInterchangeStrip && widgets.size > 1) {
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

    // 7. Full-Featured Landscape Settings Dialog Overlay
    if (isSettingsDialogOpen) {
        ControllerSettingsOverlayDialog(
            activeProfile = activeProfile,
            widgets = widgets,
            savedHosts = savedHosts,
            liveInputs = liveInputs,
            gyroState = gyroState,
            telemetry = telemetry,
            latestReport = latestReport,
            onDismiss = { isSettingsDialogOpen = false },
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
            onAddWidget = { type, bind, label, shape ->
                onAddWidget(type, bind, label, shape)
                isSettingsDialogOpen = false
            },
            onAddComboButton = { comboBindings, label, type ->
                onAddComboButton(comboBindings, label, type)
                onToggleEditMode(true)
                isSettingsDialogOpen = false
            },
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
    activeProfile: ControllerProfileEntity?,
    widgets: List<ControlWidgetEntity>,
    savedHosts: List<PairedPcHostEntity>,
    liveInputs: LiveControllerInputsState,
    gyroState: GyroscopeTelemetryState,
    telemetry: TransportTelemetryState,
    latestReport: GamepadHidReport,
    onDismiss: () -> Unit,
    onSelectAccentTheme: (HardwareAccentTheme) -> Unit,
    onToggleAmoledBlack: (Boolean) -> Unit,
    onToggleEngineActive: (Boolean) -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onSwapJoystickAndTrackpad: (ControlWidgetEntity) -> Unit,
    onSwapAllSticksAndTrackpads: () -> Unit,
    onUpdateWidget: (ControlWidgetEntity) -> Unit,
    onAddWidget: (ControlWidgetType, PcInputBinding, String, TrackpadShape) -> Unit,
    onAddComboButton: (List<PcInputBinding>, String, ControlWidgetType) -> Unit,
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
    var builderComboSelection by remember {
        mutableStateOf(listOf(PcInputBinding.XINPUT_LB, PcInputBinding.XINPUT_RB))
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
                                text = "TactilePad (${widgets.size} Controls)",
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

                                // Custom Multi-Button Combination Creator Card
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .neumorphicRaised(cornerRadius = 20.dp, elevation = 5.dp)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "CUSTOM COMBO BUTTON (${PcInputBinding.formatComboLabel(builderComboSelection)})",
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = accent.primary
                                        )

                                        Box(
                                            modifier = Modifier
                                                .height(34.dp)
                                                .neumorphicRaised(
                                                    cornerRadius = 17.dp,
                                                    elevation = 3.dp,
                                                    accentFill = accent.primary
                                                )
                                                .clip(RoundedCornerShape(17.dp))
                                                .clickable {
                                                    onAddComboButton(
                                                        builderComboSelection,
                                                        PcInputBinding.formatComboLabel(builderComboSelection),
                                                        ControlWidgetType.KEYCAP_SOLID
                                                    )
                                                }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_spawn_combo_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = "Add Combo Button",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "ADD ${PcInputBinding.formatComboLabel(builderComboSelection)}",
                                                    fontFamily = SpaceGroteskFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PcInputBinding.combinableBindings.forEach { bindingOption ->
                                            val isSelected = builderComboSelection.contains(bindingOption)
                                            Box(
                                                modifier = Modifier
                                                    .height(32.dp)
                                                    .neumorphicRaised(
                                                        cornerRadius = 16.dp,
                                                        elevation = 2.dp,
                                                        accentFill = if (isSelected) accent.primary else null
                                                    )
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable {
                                                        val next = builderComboSelection.toMutableList()
                                                        if (next.contains(bindingOption)) {
                                                            if (next.size > 1) {
                                                                next.remove(bindingOption)
                                                            }
                                                        } else {
                                                            next.add(bindingOption)
                                                        }
                                                        builderComboSelection = next
                                                    }
                                                    .padding(horizontal = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = bindingOption.shortTag,
                                                    fontFamily = SpaceGroteskFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = if (isSelected) Color.White else InkPrimary
                                                )
                                            }
                                        }
                                    }
                                }

                                // Quick Action Icon Bar: Edit Deck • Swap Sticks/Pads • Clear Deck • Spawn Any Control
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
                                                text = "EDIT LAYOUT",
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
                                            .clickable { onResetLayout() }
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.RestartAlt,
                                                contentDescription = "Clear Layout",
                                                tint = InkSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "CLEAR SCREEN",
                                                fontFamily = SpaceGroteskFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = InkPrimary
                                            )
                                        }
                                    }

                                    (QUICK_ANALOG_SPAWN_OPTIONS + QUICK_BUTTON_SPAWN_OPTIONS).forEach { opt ->
                                        val tagText = when (opt.type) {
                                            ControlWidgetType.TOUCH_TRACKPAD -> "${opt.label} PAD"
                                            ControlWidgetType.THUMB_JOYSTICK -> "${opt.label} STICK"
                                            ControlWidgetType.ANALOG_FADER -> "${opt.label} SLIDER"
                                            else -> opt.label.uppercase()
                                        }
                                        Box(
                                            modifier = Modifier
                                                .height(36.dp)
                                                .neumorphicRaised(cornerRadius = 18.dp, elevation = 3.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable {
                                                    onAddWidget(opt.type, opt.binding, opt.label, opt.shape)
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
                                                    text = tagText,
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
