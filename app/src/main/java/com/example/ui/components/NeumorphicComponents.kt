package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmoledBorderSubtle
import com.example.ui.theme.AmoledCard
import com.example.ui.theme.AmoledDeepWell
import com.example.ui.theme.AmoledElevated
import com.example.ui.theme.AmoledShadowLight
import com.example.ui.theme.AmoledWell
import com.example.ui.theme.CeramicCard
import com.example.ui.theme.CeramicDeepWell
import com.example.ui.theme.CeramicWell
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAmoledBlackMode
import com.example.ui.theme.LocalHardwareAccent
import com.example.ui.theme.ShadowDark
import com.example.ui.theme.ShadowLight
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Tactile raised surface modifier supporting pure AMOLED Black sculpted carbon hardware
 * by default (and Ceramic Light when toggled).
 */
fun Modifier.neumorphicRaised(
    cornerRadius: Dp = 20.dp,
    elevation: Dp = 6.dp,
    isPressed: Boolean = false,
    accentFill: Color? = null
): Modifier = composed {
    val isAmoled = LocalAmoledBlackMode.current
    val animatedElev by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else elevation,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "neumorphic_elev"
    )
    this.drawBehind {
        val radiusPx = cornerRadius.toPx()
        val offsetPx = animatedElev.toPx()

        if (isAmoled) {
            // Bottom-Right deep pitch-black shadow
            drawRoundRect(
                color = AmoledBlack.copy(alpha = 0.95f),
                topLeft = Offset(offsetPx, offsetPx),
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            // Top-Left titanium-carbon specular highlight
            drawRoundRect(
                color = AmoledShadowLight.copy(alpha = if (isPressed) 0.35f else 0.72f),
                topLeft = Offset(-offsetPx * 0.65f, -offsetPx * 0.65f),
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            val surfaceBrush = when {
                accentFill != null -> Brush.linearGradient(
                    colors = listOf(accentFill, accentFill.copy(alpha = 0.82f)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                isPressed -> Brush.linearGradient(
                    colors = listOf(AmoledWell, AmoledCard),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                else -> Brush.linearGradient(
                    colors = listOf(AmoledElevated, AmoledCard, Color(0xFF080A0F)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            }
            drawRoundRect(
                brush = surfaceBrush,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            drawRoundRect(
                color = if (accentFill != null) {
                    Color.White.copy(alpha = 0.28f)
                } else {
                    AmoledBorderSubtle
                },
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1.1.dp.toPx())
            )
        } else {
            drawRoundRect(
                color = ShadowDark.copy(alpha = if (isPressed) 0.35f else 0.65f),
                topLeft = Offset(offsetPx, offsetPx),
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            drawRoundRect(
                color = ShadowLight.copy(alpha = if (isPressed) 0.65f else 0.96f),
                topLeft = Offset(-offsetPx * 0.85f, -offsetPx * 0.85f),
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            val surfaceBrush = when {
                accentFill != null -> Brush.linearGradient(
                    colors = listOf(accentFill.copy(alpha = 0.95f), accentFill),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                isPressed -> Brush.linearGradient(
                    colors = listOf(CeramicWell, CeramicCard),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                else -> Brush.linearGradient(
                    colors = listOf(Color(0xFFF8FAFD), Color(0xFFE9EEF6)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            }
            drawRoundRect(
                brush = surfaceBrush,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = if (accentFill != null) 0.35f else 0.85f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}

/**
 * Recessed inner well modifier supporting pure AMOLED Black wells by default.
 */
fun Modifier.neumorphicRecessed(
    cornerRadius: Dp = 20.dp
): Modifier = composed {
    val isAmoled = LocalAmoledBlackMode.current
    this.drawBehind {
        val radiusPx = cornerRadius.toPx()
        if (isAmoled) {
            // Subtle bottom-right titanium rim catch-light
            drawRoundRect(
                color = AmoledShadowLight.copy(alpha = 0.55f),
                topLeft = Offset(1.2.dp.toPx(), 1.2.dp.toPx()),
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            // Deep AMOLED Black concave well
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(AmoledDeepWell, AmoledWell, Color(0xFF0B0E14)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            drawRoundRect(
                color = AmoledBorderSubtle.copy(alpha = 0.8f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1.dp.toPx())
            )
        } else {
            drawRoundRect(
                color = ShadowLight.copy(alpha = 0.92f),
                topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(CeramicDeepWell, CeramicWell, Color(0xFFF2F5FA)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            drawRoundRect(
                color = ShadowDark.copy(alpha = 0.55f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
fun NeumorphicPillToggle(
    isLeftActive: Boolean,
    leftLabel: String,
    rightLabel: String,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "neumorphic_pill_toggle"
) {
    val accent = LocalHardwareAccent.current
    Box(
        modifier = modifier
            .height(44.dp)
            .neumorphicRecessed(cornerRadius = 22.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable { onToggle(!isLeftActive) }
            .padding(4.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (isLeftActive) {
                            Modifier.neumorphicRaised(
                                cornerRadius = 18.dp,
                                elevation = 3.dp,
                                accentFill = accent.primary
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = leftLabel,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.9.sp,
                    color = if (isLeftActive) Color.White else InkSecondary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (!isLeftActive) {
                            Modifier.neumorphicRaised(
                                cornerRadius = 18.dp,
                                elevation = 3.dp,
                                accentFill = accent.primary
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rightLabel,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.9.sp,
                    color = if (!isLeftActive) Color.White else InkSecondary
                )
            }
        }
    }
}

@Composable
fun NeumorphicSegmentedPills(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalHardwareAccent.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val textColor by animateColorAsState(
                targetValue = if (selected) Color.White else InkSecondary,
                label = "pill_text_color"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .neumorphicRaised(
                        cornerRadius = 22.dp,
                        elevation = if (selected) 3.dp else 5.dp,
                        isPressed = selected,
                        accentFill = if (selected) accent.primary else null
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onSelect(index) }
                    .padding(horizontal = 8.dp)
                    .testTag("segmented_pill_$index"),
                contentAlignment = Alignment.Center
            ) {
                if (!selected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .border(
                                width = 1.dp,
                                color = accent.primary.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(18.dp)
                            )
                    )
                }
                Text(
                    text = label,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = textColor
                )
            }
        }
    }
}

@Composable
fun TelemetrySparklineMiniCard(
    valueText: String,
    unitLabel: String,
    dataPoints: List<Float>,
    modifier: Modifier = Modifier
) {
    val accent = LocalHardwareAccent.current
    Column(
        modifier = modifier
            .height(86.dp)
            .neumorphicRaised(cornerRadius = 16.dp, elevation = 5.dp)
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = InkPrimary
            )
            Text(
                text = unitLabel,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
                color = accent.primary
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            if (dataPoints.size >= 2) {
                val minVal = (dataPoints.minOrNull() ?: 0f) * 0.92f
                val maxVal = ((dataPoints.maxOrNull() ?: 1f) * 1.08f).coerceAtLeast(minVal + 0.1f)
                val range = (maxVal - minVal).coerceAtLeast(0.01f)
                val stepX = size.width / (dataPoints.size - 1).coerceAtLeast(1)

                val linePath = Path()
                val fillPath = Path()

                dataPoints.forEachIndexed { idx, sample ->
                    val x = idx * stepX
                    val normY = ((sample - minVal) / range).coerceIn(0f, 1f)
                    val y = size.height - (normY * size.height * 0.85f) - (size.height * 0.08f)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, size.height)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == dataPoints.lastIndex) {
                        fillPath.lineTo(x, size.height)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.primary.copy(alpha = 0.32f),
                            Color.Transparent
                        )
                    )
                )
                drawPath(
                    path = linePath,
                    color = accent.primary,
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .width(24.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent.primary.copy(alpha = 0.65f))
        )
    }
}

@Composable
fun NeumorphicStepperPill(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalHardwareAccent.current
    Row(
        modifier = modifier
            .height(48.dp)
            .neumorphicRaised(cornerRadius = 24.dp, elevation = 5.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .neumorphicRaised(cornerRadius = 17.dp, elevation = 3.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDecrement
                )
                .testTag("stepper_minus_$label"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "−",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = InkSecondary
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = InkPrimary
            )
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 0.7.sp,
                color = InkMuted
            )
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .neumorphicRaised(cornerRadius = 17.dp, elevation = 3.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onIncrement
                )
                .testTag("stepper_plus_$label"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = accent.primary
            )
        }
    }
}
