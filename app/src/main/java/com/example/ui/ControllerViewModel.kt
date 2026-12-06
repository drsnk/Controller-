package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ControlWidgetEntity
import com.example.data.ControlWidgetType
import com.example.data.ControllerDatabase
import com.example.data.ControllerProfileEntity
import com.example.data.ControllerRepository
import com.example.data.PairedPcHostEntity
import com.example.data.TrackpadShape
import com.example.protocol.ControllerTransportEngine
import com.example.protocol.GamepadHidReport
import com.example.protocol.GyroTargetAxis
import com.example.protocol.GyroscopeSensorEngine
import com.example.protocol.GyroscopeTelemetryState
import com.example.protocol.PcInputBinding
import com.example.protocol.PollingRatePreset
import com.example.protocol.ResponseCurveType
import com.example.protocol.TransportProtocolMode
import com.example.protocol.TransportTelemetryState
import com.example.ui.theme.HardwareAccentTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

data class InputMappingLogEntry(
    val id: Long,
    val widgetLabel: String,
    val bindingTag: String,
    val rawDeflection: String,
    val curvedOutput: String,
    val hexByteSummary: String
)

data class LiveControllerInputsState(
    val activeButtonMask: Int = 0,
    val dpadMask: Int = 0,
    val leftTriggerNorm: Float = 0.0f,
    val rightTriggerNorm: Float = 0.0f,
    val rotaryDialNorm: Float = 0.50f,
    val leftStickX: Float = 0f,
    val leftStickY: Float = 0f,
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f,
    val touchLeftStickX: Float = 0f,
    val touchLeftStickY: Float = 0f,
    val touchRightStickX: Float = 0f,
    val touchRightStickY: Float = 0f,
    val gyroOffsetX: Float = 0f,
    val gyroOffsetY: Float = 0f,
    val stickyFaders: Boolean = true,
    val turboOverdriveEnabled: Boolean = true,
    val aimAssistEnabled: Boolean = true,
    val isLayoutEditMode: Boolean = false,
    val selectedEditWidgetId: Int? = null,
    val amoledBlackMode: Boolean = true,
    val activeAccentTheme: HardwareAccentTheme = HardwareAccentTheme.CORAL_RED,
    val recentInputLogs: List<InputMappingLogEntry> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ControllerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ControllerDatabase.getInstance(application)
    private val repository = ControllerRepository(database.controllerDao())
    val transportEngine = ControllerTransportEngine(application)

    private val _liveInputs = MutableStateFlow(LiveControllerInputsState())
    val liveInputs: StateFlow<LiveControllerInputsState> = _liveInputs.asStateFlow()

    val gyroEngine = GyroscopeSensorEngine(application) { gyroX, gyroY, targetAxis ->
        onGyroscopeFrameReceived(gyroX, gyroY, targetAxis)
    }
    val gyroState: StateFlow<GyroscopeTelemetryState> = gyroEngine.state

    val profiles: StateFlow<List<ControllerProfileEntity>> = repository.allProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfile: StateFlow<ControllerProfileEntity?> = repository.allProfiles
        .combine(MutableStateFlow(Unit)) { list, _ ->
            list.firstOrNull { it.isActive } ?: list.firstOrNull()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeWidgets: StateFlow<List<ControlWidgetEntity>> = activeProfile
        .flatMapLatest { profile ->
            if (profile != null) {
                repository.observeWidgetsForProfile(profile.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pairedHosts: StateFlow<List<PairedPcHostEntity>> = repository.pairedHosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val telemetry: StateFlow<TransportTelemetryState> = transportEngine.telemetry
    val latestHidReport: StateFlow<GamepadHidReport> = transportEngine.latestReport

    private var turboJob: Job? = null
    private var logSequence = 1L
    private var lastGyroLogStep = 0

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            activeProfile.collect { profile ->
                if (profile != null) {
                    val accent = HardwareAccentTheme.entries.firstOrNull {
                        it.name == profile.accentThemeName
                    } ?: HardwareAccentTheme.XBOX_NEXUS
                    _liveInputs.value = _liveInputs.value.copy(activeAccentTheme = accent)
                }
            }
        }
        syncInputsToTransport()
    }

    // Gyroscope Control Actions
    fun toggleGyroscope(enabled: Boolean) {
        gyroEngine.setGyroEnabled(enabled)
        appendInputLog(
            widgetLabel = "GYRO SENSOR",
            bindingTag = gyroState.value.targetAxis.shortBadge,
            rawDeflection = if (enabled) "ENABLED" else "DISABLED",
            curvedOutput = if (enabled) "SENSOR_DELAY_GAME" else "STANDBY",
            hexByteSummary = if (enabled) "ON" else "OFF"
        )
    }

    fun recenterGyroscope() {
        gyroEngine.recenterGyro()
        appendInputLog(
            widgetLabel = "GYRO ZERO",
            bindingTag = "CALIBRATE",
            rawDeflection = "0.0°, 0.0°",
            curvedOutput = "RECENTERED",
            hexByteSummary = "0x00"
        )
    }

    fun setGyroTargetAxis(target: GyroTargetAxis) {
        gyroEngine.setTargetAxis(target)
        recomputeBlendedSticks()
    }

    fun setGyroSensitivity(sensitivity: Float) {
        gyroEngine.setSensitivity(sensitivity)
    }

    fun setGyroInvertAxes(invertX: Boolean, invertY: Boolean) {
        gyroEngine.setInvertAxes(invertX, invertY)
    }

    private fun onGyroscopeFrameReceived(
        rawGyroX: Float,
        rawGyroY: Float,
        targetAxis: GyroTargetAxis
    ) {
        val profile = activeProfile.value
        val curve = ResponseCurveType.entries.firstOrNull { it.name == profile?.responseCurveName }
            ?: ResponseCurveType.S_CURVE_TACTICAL
        val deadzone = (profile?.globalDeadzone ?: 0.05f) * 0.45f

        val shapedX = curve.transform(rawGyroX, deadzone)
        val shapedY = curve.transform(rawGyroY, deadzone)

        _liveInputs.value = _liveInputs.value.copy(
            gyroOffsetX = shapedX,
            gyroOffsetY = shapedY
        )
        recomputeBlendedSticks(targetAxis)

        val step = ((abs(shapedX) + abs(shapedY)) * 12).toInt()
        if (step > 1 && step != lastGyroLogStep && step % 3 == 0) {
            lastGyroLogStep = step
            appendInputLog(
                widgetLabel = "GYRO TILT",
                bindingTag = targetAxis.shortBadge,
                rawDeflection = "(%.2f, %.2f)".format(rawGyroX, rawGyroY),
                curvedOutput = "(%.2f, %.2f)".format(shapedX, shapedY),
                hexByteSummary = "X:%d Y:%d".format(
                    GamepadHidReport.floatToSignedAxisByte(shapedX),
                    GamepadHidReport.floatToSignedAxisByte(shapedY)
                )
            )
        }
    }

    private fun recomputeBlendedSticks(
        targetAxis: GyroTargetAxis = gyroState.value.targetAxis
    ) {
        val cur = _liveInputs.value
        val gyroActive = gyroState.value.isEnabled
        val gx = if (gyroActive) cur.gyroOffsetX else 0f
        val gy = if (gyroActive) cur.gyroOffsetY else 0f

        val finalLx = if (gyroActive && targetAxis == GyroTargetAxis.LEFT_STICK_STEER) {
            (cur.touchLeftStickX + gx).coerceIn(-1f, 1f)
        } else {
            cur.touchLeftStickX
        }
        val finalLy = if (gyroActive && targetAxis == GyroTargetAxis.LEFT_STICK_STEER) {
            (cur.touchLeftStickY + gy).coerceIn(-1f, 1f)
        } else {
            cur.touchLeftStickY
        }

        val finalRx = if (gyroActive && targetAxis == GyroTargetAxis.RIGHT_STICK_AIM) {
            (cur.touchRightStickX + gx).coerceIn(-1f, 1f)
        } else {
            cur.touchRightStickX
        }
        val finalRy = if (gyroActive && targetAxis == GyroTargetAxis.RIGHT_STICK_AIM) {
            (cur.touchRightStickY + gy).coerceIn(-1f, 1f)
        } else {
            cur.touchRightStickY
        }

        val finalRotary = if (gyroActive && targetAxis == GyroTargetAxis.ROTARY_TRIM) {
            (0.50f + gx * 0.50f).coerceIn(0f, 1f)
        } else {
            cur.rotaryDialNorm
        }

        _liveInputs.value = cur.copy(
            leftStickX = finalLx,
            leftStickY = finalLy,
            rightStickX = finalRx,
            rightStickY = finalRy,
            rotaryDialNorm = finalRotary
        )
        syncInputsToTransport()
    }

    fun selectProfile(profileId: Int) {
        viewModelScope.launch {
            repository.selectActiveProfile(profileId)
            _liveInputs.value = _liveInputs.value.copy(selectedEditWidgetId = null)
        }
    }

    fun setAmoledBlackMode(enabled: Boolean) {
        _liveInputs.value = _liveInputs.value.copy(amoledBlackMode = enabled)
    }

    fun setHardwareAccentTheme(theme: HardwareAccentTheme) {
        _liveInputs.value = _liveInputs.value.copy(activeAccentTheme = theme)
        val currentProfile = activeProfile.value
        if (currentProfile != null) {
            viewModelScope.launch {
                repository.updateProfile(currentProfile.copy(accentThemeName = theme.name))
            }
        }
    }

    fun toggleEditLayoutMode(editMode: Boolean) {
        _liveInputs.value = _liveInputs.value.copy(
            isLayoutEditMode = editMode,
            selectedEditWidgetId = if (editMode) {
                _liveInputs.value.selectedEditWidgetId
                    ?: activeWidgets.value.firstOrNull { it.resolvedType.isSwappableStickOrPad }?.id
                    ?: activeWidgets.value.firstOrNull()?.id
            } else {
                null
            }
        )
    }

    fun selectWidgetForEditing(widgetId: Int?) {
        _liveInputs.value = _liveInputs.value.copy(selectedEditWidgetId = widgetId)
    }

    fun moveWidgetNormalized(widget: ControlWidgetEntity, newNormX: Float, newNormY: Float) {
        val clampedX = newNormX.coerceIn(0.06f, 0.94f)
        val clampedY = newNormY.coerceIn(0.08f, 0.92f)
        viewModelScope.launch {
            repository.updateWidget(
                widget.copy(
                    normX = clampedX,
                    normY = clampedY
                )
            )
        }
    }

    fun swapWidgetJoystickAndTrackpad(widget: ControlWidgetEntity) {
        viewModelScope.launch {
            repository.swapJoystickAndTrackpad(widget)
            appendInputLog(
                widgetLabel = widget.label,
                bindingTag = "SWAP MODULE",
                rawDeflection = widget.resolvedType.shortBadge,
                curvedOutput = if (widget.resolvedType == ControlWidgetType.THUMB_JOYSTICK) "TRACKPAD" else "JOYSTICK",
                hexByteSummary = "HOT-SWAPPED"
            )
        }
    }

    fun swapAllSticksAndTrackpadsOnDeck() {
        val currentWidgets = activeWidgets.value
        val swappable = currentWidgets.filter { it.resolvedType.isSwappableStickOrPad }
        viewModelScope.launch {
            swappable.forEach { widget ->
                repository.swapJoystickAndTrackpad(widget)
            }
        }
    }

    fun interchangeTwoWidgets(first: ControlWidgetEntity, second: ControlWidgetEntity) {
        viewModelScope.launch {
            repository.interchangeWidgetPositions(first, second)
            appendInputLog(
                widgetLabel = "${first.label} ⇄ ${second.label}",
                bindingTag = "INTERCHANGE",
                rawDeflection = "(${(first.normX * 100).toInt()}%, ${(first.normY * 100).toInt()}%)",
                curvedOutput = "(${(second.normX * 100).toInt()}%, ${(second.normY * 100).toInt()}%)",
                hexByteSummary = "POS SWAPPED"
            )
        }
    }

    fun updateWidgetProperties(updated: ControlWidgetEntity) {
        viewModelScope.launch {
            repository.updateWidget(updated)
        }
    }

    fun addWidgetToActiveProfile(
        type: ControlWidgetType,
        binding: PcInputBinding,
        label: String,
        trackpadShape: TrackpadShape = TrackpadShape.ROUNDED_SQUARE
    ) {
        val profileId = activeProfile.value?.id ?: return
        viewModelScope.launch {
            repository.addCustomWidget(profileId, type, binding, label, trackpadShape)
        }
    }

    fun deleteSelectedWidget(widgetId: Int) {
        viewModelScope.launch {
            repository.deleteWidget(widgetId)
            if (_liveInputs.value.selectedEditWidgetId == widgetId) {
                _liveInputs.value = _liveInputs.value.copy(selectedEditWidgetId = null)
            }
        }
    }

    fun resetActiveProfileLayout() {
        val profileId = activeProfile.value?.id ?: return
        viewModelScope.launch {
            repository.resetProfileLayout(profileId)
            _liveInputs.value = _liveInputs.value.copy(selectedEditWidgetId = null)
        }
    }

    fun updateGlobalCurveAndDeadzone(curve: ResponseCurveType, deadzone: Float) {
        val currentProfile = activeProfile.value ?: return
        viewModelScope.launch {
            repository.updateProfile(
                currentProfile.copy(
                    responseCurveName = curve.name,
                    globalDeadzone = deadzone.coerceIn(0f, 0.35f)
                )
            )
        }
    }

    fun setStickyFaders(sticky: Boolean) {
        _liveInputs.value = _liveInputs.value.copy(stickyFaders = sticky)
    }

    fun setTurboOverdrive(enabled: Boolean) {
        _liveInputs.value = _liveInputs.value.copy(turboOverdriveEnabled = enabled)
    }

    fun onStickOrTrackpadDeflection(widget: ControlWidgetEntity, rawX: Float, rawY: Float) {
        val profile = activeProfile.value
        val isRightStick = when (widget.resolvedBinding) {
            PcInputBinding.RIGHT_STICK_XY -> true
            PcInputBinding.LEFT_STICK_XY -> false
            else -> widget.label.contains("RS", ignoreCase = true) ||
                widget.label.contains("R3", ignoreCase = true) ||
                widget.label.contains("R-PAD", ignoreCase = true) ||
                widget.label.contains("AIM", ignoreCase = true)
        }

        val baseCurve = ResponseCurveType.entries.firstOrNull { it.name == profile?.responseCurveName }
            ?: widget.resolvedCurve
        val curve = if (isRightStick && _liveInputs.value.aimAssistEnabled) {
            ResponseCurveType.EXPONENTIAL_PRECISION
        } else {
            baseCurve
        }
        val deadzone = profile?.globalDeadzone ?: widget.deadzone

        var shapedX = curve.transform(rawX, deadzone)
        var shapedY = curve.transform(rawY, deadzone)

        // When Aim Assist is ON for Right Stick / RS Trackpad, apply fine micro-aim precision stabilization
        if (isRightStick && _liveInputs.value.aimAssistEnabled) {
            val linearX = ResponseCurveType.LINEAR.transform(rawX, deadzone)
            val linearY = ResponseCurveType.LINEAR.transform(rawY, deadzone)
            shapedX = (0.72f * shapedX + 0.28f * linearX).coerceIn(-1f, 1f)
            shapedY = (0.72f * shapedY + 0.28f * linearY).coerceIn(-1f, 1f)
        }

        _liveInputs.value = if (isRightStick) {
            _liveInputs.value.copy(touchRightStickX = shapedX, touchRightStickY = shapedY)
        } else {
            _liveInputs.value.copy(touchLeftStickX = shapedX, touchLeftStickY = shapedY)
        }
        recomputeBlendedSticks()

        val bx = GamepadHidReport.floatToSignedAxisByte(shapedX)
        val by = GamepadHidReport.floatToSignedAxisByte(shapedY)
        if ((bx != 0 || by != 0) && (bx % 18 == 0 || by % 18 == 0)) {
            appendInputLog(
                widgetLabel = widget.label,
                bindingTag = if (isRightStick) "RS_XY" else "LS_XY",
                rawDeflection = "(%.2f, %.2f)".format(rawX, rawY),
                curvedOutput = "(%.2f, %.2f)".format(shapedX, shapedY),
                hexByteSummary = "X:%d Y:%d".format(bx, by)
            )
        }
    }

    fun onButtonPressStateChanged(widget: ControlWidgetEntity, pressed: Boolean) {
        val binding = widget.resolvedBinding

        // 1. On-Deck "Turbo on/off" Toggle Button
        if (binding == PcInputBinding.TOGGLE_TURBO) {
            if (pressed) {
                val nextTurbo = !_liveInputs.value.turboOverdriveEnabled
                _liveInputs.value = _liveInputs.value.copy(turboOverdriveEnabled = nextTurbo)
                if (!nextTurbo) {
                    turboJob?.cancel()
                }
                appendInputLog(
                    widgetLabel = widget.label,
                    bindingTag = "TURBO",
                    rawDeflection = "TOGGLE",
                    curvedOutput = if (nextTurbo) "TURBO ON (15Hz)" else "TURBO OFF",
                    hexByteSummary = if (nextTurbo) "0x01" else "0x00"
                )
            }
            return
        }

        // 2. On-Deck "Aim assist on/off" Toggle Button
        if (binding == PcInputBinding.TOGGLE_AIM_ASSIST) {
            if (pressed) {
                val nextAimAssist = !_liveInputs.value.aimAssistEnabled
                _liveInputs.value = _liveInputs.value.copy(aimAssistEnabled = nextAimAssist)
                appendInputLog(
                    widgetLabel = widget.label,
                    bindingTag = "AIM+",
                    rawDeflection = "TOGGLE",
                    curvedOutput = if (nextAimAssist) "AIM ASSIST ON" else "AIM ASSIST OFF",
                    hexByteSummary = if (nextAimAssist) "0x01" else "0x00"
                )
            }
            return
        }

        if (binding == PcInputBinding.AXIS_L2_TRIGGER) {
            _liveInputs.value = _liveInputs.value.copy(leftTriggerNorm = if (pressed) 1.0f else 0.0f)
            syncInputsToTransport()
            if (pressed) {
                appendInputLog(widget.label, "L2_AXIS", "1.00", "255 FULL", "0xFF")
            }
            return
        }
        if (binding == PcInputBinding.AXIS_R2_TRIGGER) {
            _liveInputs.value = _liveInputs.value.copy(rightTriggerNorm = if (pressed) 1.0f else 0.0f)
            syncInputsToTransport()
            if (pressed) {
                appendInputLog(widget.label, "R2_AXIS", "1.00", "255 FULL", "0xFF")
            }
            return
        }

        val maskBit = binding.bitMask
        val isDpadButton = binding == PcInputBinding.DPAD_UP ||
            binding == PcInputBinding.DPAD_DOWN ||
            binding == PcInputBinding.DPAD_LEFT ||
            binding == PcInputBinding.DPAD_RIGHT

        if (isDpadButton) {
            val curDpad = _liveInputs.value.dpadMask
            val nextDpad = if (pressed) (curDpad or maskBit) else (curDpad and maskBit.inv())
            _liveInputs.value = _liveInputs.value.copy(dpadMask = nextDpad)
            syncInputsToTransport()
            if (pressed) {
                appendInputLog(
                    widgetLabel = widget.label,
                    bindingTag = binding.shortTag,
                    rawDeflection = "1.00 (DOWN)",
                    curvedOutput = "DPAD ${binding.shortTag}",
                    hexByteSummary = "MASK 0x%04X".format(_liveInputs.value.activeButtonMask or nextDpad)
                )
            }
            return
        }

        val currentMask = _liveInputs.value.activeButtonMask
        val updatedMask = if (pressed) {
            currentMask or maskBit
        } else {
            currentMask and maskBit.inv()
        }

        _liveInputs.value = _liveInputs.value.copy(activeButtonMask = updatedMask)
        syncInputsToTransport()

        if (pressed) {
            appendInputLog(
                widgetLabel = widget.label,
                bindingTag = binding.shortTag,
                rawDeflection = "1.00 (DOWN)",
                curvedOutput = if (widget.turboEnabled && _liveInputs.value.turboOverdriveEnabled) {
                    "TURBO ${widget.turboRateHz}Hz"
                } else {
                    "DIGITAL ON"
                },
                hexByteSummary = "MASK 0x%04X".format(updatedMask or _liveInputs.value.dpadMask)
            )
        }

        if (pressed && widget.turboEnabled && _liveInputs.value.turboOverdriveEnabled && maskBit != 0) {
            turboJob?.cancel()
            turboJob = viewModelScope.launch {
                val halfPeriodMs = (500L / widget.turboRateHz.coerceIn(5, 30)).coerceAtLeast(16L)
                var pulseOn = true
                while (isActive) {
                    delay(halfPeriodMs)
                    pulseOn = !pulseOn
                    val base = _liveInputs.value.activeButtonMask
                    val pulsed = if (pulseOn) (base or maskBit) else (base and maskBit.inv())
                    _liveInputs.value = _liveInputs.value.copy(activeButtonMask = pulsed)
                    syncInputsToTransport()
                }
            }
        } else if (!pressed) {
            turboJob?.cancel()
        }
    }

    fun onDpadDirectionChanged(newDpadMask: Int) {
        val prev = _liveInputs.value.dpadMask
        _liveInputs.value = _liveInputs.value.copy(dpadMask = newDpadMask)
        syncInputsToTransport()
        if (newDpadMask != 0 && newDpadMask != prev) {
            val dirLabels = buildList {
                if ((newDpadMask and PcInputBinding.DPAD_UP.bitMask) != 0) add("UP")
                if ((newDpadMask and PcInputBinding.DPAD_DOWN.bitMask) != 0) add("DN")
                if ((newDpadMask and PcInputBinding.DPAD_LEFT.bitMask) != 0) add("LT")
                if ((newDpadMask and PcInputBinding.DPAD_RIGHT.bitMask) != 0) add("RT")
            }.joinToString("+")
            appendInputLog(
                widgetLabel = "D-PAD",
                bindingTag = dirLabels,
                rawDeflection = "4-WAY VECTOR",
                curvedOutput = "HAT $dirLabels",
                hexByteSummary = "0x%04X".format(newDpadMask)
            )
        }
    }

    fun onRotaryDialChanged(widget: ControlWidgetEntity?, newNormalizedValue: Float) {
        val clamped = newNormalizedValue.coerceIn(0f, 1f)
        val profile = activeProfile.value
        val curve = widget?.resolvedCurve
            ?: ResponseCurveType.entries.firstOrNull { it.name == profile?.responseCurveName }
            ?: ResponseCurveType.S_CURVE_TACTICAL
        val deadzone = widget?.deadzone ?: profile?.globalDeadzone ?: 0.05f

        val centered = (clamped - 0.5f) * 2f
        val curvedCentered = curve.transform(centered, deadzone * 0.4f)
        val shapedNormalized = ((curvedCentered / 2f) + 0.5f).coerceIn(0f, 1f)

        _liveInputs.value = _liveInputs.value.copy(rotaryDialNorm = shapedNormalized)
        syncInputsToTransport()
    }

    fun onRotaryCenterClicked() {
        _liveInputs.value = _liveInputs.value.copy(rotaryDialNorm = 0.50f)
        syncInputsToTransport()
    }

    fun onVerticalFaderChanged(widget: ControlWidgetEntity, newValue: Float) {
        val clamped = newValue.coerceIn(0f, 1f)
        val curve = widget.resolvedCurve
        val shaped = curve.transform(clamped, widget.deadzone * 0.5f).coerceIn(0f, 1f)
        val isLeft = widget.resolvedBinding == PcInputBinding.AXIS_L2_TRIGGER ||
            widget.label.contains("L2", ignoreCase = true) ||
            widget.label.contains("LT", ignoreCase = true)

        _liveInputs.value = if (isLeft) {
            _liveInputs.value.copy(leftTriggerNorm = shaped)
        } else {
            _liveInputs.value.copy(rightTriggerNorm = shaped)
        }
        syncInputsToTransport()
    }

    private fun syncInputsToTransport() {
        val state = _liveInputs.value
        val combinedButtons = state.activeButtonMask or state.dpadMask
        val l2Byte = GamepadHidReport.floatToUnsignedByte(state.leftTriggerNorm)
        val r2Byte = GamepadHidReport.floatToUnsignedByte(state.rightTriggerNorm)
        val dialByte = GamepadHidReport.floatToUnsignedByte(state.rotaryDialNorm)

        val lx = GamepadHidReport.floatToSignedAxisByte(state.leftStickX)
        val ly = GamepadHidReport.floatToSignedAxisByte(state.leftStickY)
        val rx = GamepadHidReport.floatToSignedAxisByte(state.rightStickX)
        val ry = GamepadHidReport.floatToSignedAxisByte(state.rightStickY)

        transportEngine.updateInputState(
            buttonsMask = combinedButtons,
            leftStickX = lx,
            leftStickY = ly,
            rightStickX = rx,
            rightStickY = ry,
            leftTrigger = l2Byte,
            rightTrigger = r2Byte,
            rotaryDial = dialByte
        )
    }

    private fun appendInputLog(
        widgetLabel: String,
        bindingTag: String,
        rawDeflection: String,
        curvedOutput: String,
        hexByteSummary: String
    ) {
        val entry = InputMappingLogEntry(
            id = logSequence++,
            widgetLabel = widgetLabel,
            bindingTag = bindingTag,
            rawDeflection = rawDeflection,
            curvedOutput = curvedOutput,
            hexByteSummary = hexByteSummary
        )
        val updated = (listOf(entry) + _liveInputs.value.recentInputLogs).take(18)
        _liveInputs.value = _liveInputs.value.copy(recentInputLogs = updated)
    }

    fun setEngineLinkActive(active: Boolean) {
        transportEngine.setEngineActive(active)
    }

    fun setPollingRatePreset(preset: PollingRatePreset) {
        transportEngine.setPollingPreset(preset)
    }

    fun setTransportProtocolMode(mode: TransportProtocolMode) {
        transportEngine.setProtocolMode(mode)
    }

    fun setHidCompatibilityProfile(profile: com.example.protocol.HidCompatibilityProfile) {
        transportEngine.setHidCompatibilityProfile(profile)
    }

    fun registerBluetoothHidProfile() {
        transportEngine.registerBluetoothHidGamepad()
    }

    fun refreshBluetoothDevices() {
        transportEngine.refreshBluetoothState()
    }

    fun connectBluetoothHost(address: String) {
        transportEngine.connectToPairedBtHost(address)
    }

    fun saveAndConnectPcHost(hostName: String, ipAddress: String, port: Int, protocol: TransportProtocolMode) {
        transportEngine.updateUdpTarget(ipAddress, port)
        transportEngine.setProtocolMode(protocol)
        viewModelScope.launch {
            repository.addOrUpdateHost(hostName, ipAddress, port, protocol.name)
        }
    }

    fun selectSavedPcHost(host: PairedPcHostEntity) {
        transportEngine.updateUdpTarget(host.hostAddress, host.port)
    }

    fun removeSavedHost(id: Int) {
        viewModelScope.launch {
            repository.deleteHost(id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        gyroEngine.shutdown()
        transportEngine.shutdown()
    }
}
