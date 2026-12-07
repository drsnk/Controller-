package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlWidgetEntity
import com.example.data.ControllerProfileEntity
import com.example.protocol.PcInputBinding
import com.example.protocol.ResponseCurveType
import com.example.ui.LiveControllerInputsState
import com.example.ui.components.NeumorphicPillToggle
import com.example.ui.components.NeumorphicStepperPill
import com.example.ui.components.neumorphicRaised
import com.example.ui.components.neumorphicRecessed
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalHardwareAccent
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

@Composable
fun InputMappingStudioScreen(
    activeProfile: ControllerProfileEntity?,
    widgets: List<ControlWidgetEntity>,
    liveInputs: LiveControllerInputsState,
    onUpdateGlobalCurveAndDeadzone: (ResponseCurveType, Float) -> Unit,
    onUpdateWidget: (ControlWidgetEntity) -> Unit,
    onToggleStickyFaders: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalHardwareAccent.current
    val scrollState = rememberScrollState()
    val currentCurve = ResponseCurveType.entries.firstOrNull {
        it.name == activeProfile?.responseCurveName
    } ?: ResponseCurveType.S_CURVE_TACTICAL
    val currentDeadzone = activeProfile?.globalDeadzone ?: 0.06f
    var expandedWidgetId by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Analog Response Curve & Deadzone Shaper Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neumorphicRaised(cornerRadius = 24.dp, elevation = 6.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ANALOG RESPONSE CURVE & DEADZONE ENGINE",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        color = accent.primary
                    )
                    Text(
                        text = "${currentCurve.displayName} • ${currentCurve.description}",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = InkPrimary
                    )
                }
                Icon(
                    imageVector = Icons.Default.Timeline,
                    contentDescription = null,
                    tint = accent.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Live Interactive Curve Graph Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .neumorphicRecessed(cornerRadius = 18.dp)
                    .padding(14.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Grid lines
                    for (i in 1..3) {
                        val frac = i / 4f
                        drawLine(
                            color = InkMuted.copy(alpha = 0.2f),
                            start = Offset(w * frac, 0f),
                            end = Offset(w * frac, h),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = InkMuted.copy(alpha = 0.2f),
                            start = Offset(0f, h * frac),
                            end = Offset(w, h * frac),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // 1:1 Linear Reference Diagonal
                    drawLine(
                        color = InkMuted.copy(alpha = 0.35f),
                        start = Offset(0f, h),
                        end = Offset(w, 0f),
                        strokeWidth = 1.2.dp.toPx()
                    )

                    // Deadzone Vertical Cutoff Line
                    val dzX = (currentDeadzone.coerceIn(0f, 0.45f) * w)
                    drawLine(
                        color = accent.primary.copy(alpha = 0.45f),
                        start = Offset(dzX, 0f),
                        end = Offset(dzX, h),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    // Plot Active Response Curve
                    val curvePath = Path()
                    val fillPath = Path()
                    val steps = 48
                    for (s in 0..steps) {
                        val rawX = s.toFloat() / steps
                        val shapedY = currentCurve.transform(rawX, currentDeadzone).coerceIn(0f, 1f)
                        val px = rawX * w
                        val py = h - (shapedY * h)
                        if (s == 0) {
                            curvePath.moveTo(px, py)
                            fillPath.moveTo(px, h)
                            fillPath.lineTo(px, py)
                        } else {
                            curvePath.lineTo(px, py)
                            fillPath.lineTo(px, py)
                        }
                        if (s == steps) {
                            fillPath.lineTo(px, h)
                            fillPath.close()
                        }
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accent.primary.copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        )
                    )
                    drawPath(
                        path = curvePath,
                        color = accent.primary,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Live Deflection Dot riding along the curve based on current R2 trigger or Rotary Dial
                    val liveSampleX = liveInputs.rightTriggerNorm.coerceIn(0f, 1f)
                    val liveSampleY = currentCurve.transform(liveSampleX, currentDeadzone).coerceIn(0f, 1f)
                    val dotCenter = Offset(liveSampleX * w, h - (liveSampleY * h))
                    drawCircle(
                        color = Color.White,
                        radius = 7.dp.toPx(),
                        center = dotCenter
                    )
                    drawCircle(
                        color = accent.primary,
                        radius = 4.5.dp.toPx(),
                        center = dotCenter
                    )
                }
            }

            // 4 Response Curve Selector Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResponseCurveType.entries.forEach { curve ->
                    val selected = curve == currentCurve
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .neumorphicRaised(
                                cornerRadius = 19.dp,
                                elevation = 3.dp,
                                accentFill = if (selected) accent.primary else null
                            )
                            .clip(RoundedCornerShape(19.dp))
                            .clickable {
                                onUpdateGlobalCurveAndDeadzone(curve, currentDeadzone)
                            }
                            .padding(horizontal = 14.dp)
                            .testTag("curve_chip_${curve.name}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = curve.displayName,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (selected) Color.White else InkPrimary
                        )
                    }
                }
            }

            // Deadzone Stepper Pill (- 6% +) & Fader Behavior Toggle ("TRIM HOLD | TRIGGER")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeumorphicStepperPill(
                    label = "DEADZONE",
                    valueText = "${(currentDeadzone * 100).roundToInt()}%",
                    onDecrement = {
                        onUpdateGlobalCurveAndDeadzone(
                            currentCurve,
                            (currentDeadzone - 0.02f).coerceAtLeast(0f)
                        )
                    },
                    onIncrement = {
                        onUpdateGlobalCurveAndDeadzone(
                            currentCurve,
                            (currentDeadzone + 0.02f).coerceAtMost(0.30f)
                        )
                    }
                )

                NeumorphicPillToggle(
                    isLeftActive = liveInputs.stickyFaders,
                    leftLabel = "HOLD",
                    rightLabel = "SPRING",
                    onToggle = onToggleStickyFaders,
                    modifier = Modifier.width(142.dp),
                    testTag = "fader_mode_toggle"
                )
            }
        }

        // 2. Real-Time Control-to-PC Input Mapping Matrix
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neumorphicRaised(cornerRadius = 24.dp, elevation = 6.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ACTIVE DECK INPUT MAPPING MATRIX (${widgets.size} CONTROLS)",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = accent.primary
            )

            widgets.forEach { widget ->
                val isExpanded = expandedWidgetId == widget.id
                val currentComboList = widget.resolvedComboBindings
                val isStickOrDialOrFader = widget.resolvedType == com.example.data.ControlWidgetType.THUMB_JOYSTICK ||
                    widget.resolvedType == com.example.data.ControlWidgetType.TOUCH_TRACKPAD ||
                    widget.resolvedType == com.example.data.ControlWidgetType.DPAD_CROSS ||
                    widget.resolvedType == com.example.data.ControlWidgetType.ROTARY_ENCODER ||
                    widget.resolvedType == com.example.data.ControlWidgetType.ANALOG_FADER

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicRecessed(cornerRadius = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            expandedWidgetId = if (isExpanded) null else widget.id
                        }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    .size(38.dp)
                                    .neumorphicRaised(
                                        cornerRadius = 12.dp,
                                        elevation = 3.dp,
                                        accentFill = accent.primary
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = widget.label.take(5),
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (widget.label.length > 3) 9.sp else 11.sp,
                                    color = Color.White
                                )
                            }

                            Column {
                                Text(
                                    text = "${widget.label} • ${if (widget.isComboButton) "Combo (${currentComboList.size} Buttons)" else widget.resolvedType.displayName}",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Target: ${widget.comboDisplaySummary} • Pos (${(widget.normX * 100).roundToInt()}%, ${(widget.normY * 100).roundToInt()}%)",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = InkSecondary
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (widget.isComboButton) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.primary.copy(alpha = 0.22f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "COMBO",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = accent.primary
                                    )
                                }
                            }
                            if (widget.turboEnabled) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.primary.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${widget.turboRateHz}Hz",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = accent.primary
                                    )
                                }
                            }
                            Text(
                                text = if (isExpanded) "DONE" else "COMBO / REMAP",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = accent.primary
                            )
                        }
                    }

                    if (isExpanded) {
                        if (!isStickOrDialOrFader) {
                            Text(
                                text = "TAP MULTIPLE BUTTONS TO COMBINE INTO ONE BUTTON (${widget.comboDisplaySummary})",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.7.sp,
                                color = accent.primary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val options = if (isStickOrDialOrFader) {
                                PcInputBinding.entries
                            } else {
                                PcInputBinding.combinableBindings
                            }
                            options.forEach { binding ->
                                val active = currentComboList.contains(binding)
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .neumorphicRaised(
                                            cornerRadius = 16.dp,
                                            elevation = 2.dp,
                                            accentFill = if (active) accent.primary else null
                                        )
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (isStickOrDialOrFader) {
                                                onUpdateWidget(
                                                    widget.copy(
                                                        bindingCode = binding.code,
                                                        label = binding.shortTag
                                                    )
                                                )
                                            } else {
                                                val updatedList = currentComboList.toMutableList()
                                                if (updatedList.contains(binding)) {
                                                    if (updatedList.size > 1) {
                                                        updatedList.remove(binding)
                                                    }
                                                } else {
                                                    updatedList.removeAll { !it.isCombinableButton }
                                                    updatedList.add(binding)
                                                }
                                                onUpdateWidget(
                                                    widget.copy(
                                                        bindingCode = PcInputBinding.encodeComboCodes(updatedList),
                                                        label = PcInputBinding.formatComboLabel(updatedList),
                                                        subLabel = if (updatedList.size > 1) "COMBO" else widget.subLabel
                                                    )
                                                )
                                            }
                                        }
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = binding.shortTag,
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (active) Color.White else InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Live Real-Time Input Mapping Event Log
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neumorphicRaised(cornerRadius = 24.dp, elevation = 6.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "REAL-TIME INPUT PIPELINE EVENT STREAM",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = accent.primary
            )

            if (liveInputs.recentInputLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicRecessed(cornerRadius = 14.dp)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Touch any button, D-pad, rotary dial, or fader on the Deck to inspect live raw -> curved -> HID report transformations.",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 12.sp,
                        color = InkSecondary
                    )
                }
            } else {
                liveInputs.recentInputLogs.take(8).forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicRecessed(cornerRadius = 12.dp)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "[${entry.widgetLabel} → ${entry.bindingTag}]",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = InkPrimary
                        )
                        Text(
                            text = "${entry.rawDeflection} → ${entry.curvedOutput}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = InkSecondary
                        )
                        Text(
                            text = entry.hexByteSummary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = accent.primary
                        )
                    }
                }
            }
        }
    }
}
