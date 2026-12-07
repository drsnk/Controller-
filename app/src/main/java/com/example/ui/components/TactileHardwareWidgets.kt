package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlWidgetType
import com.example.data.TrackpadShape
import com.example.protocol.PcInputBinding
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmoledBorderSubtle
import com.example.ui.theme.AmoledCard
import com.example.ui.theme.AmoledDeepWell
import com.example.ui.theme.AmoledElevated
import com.example.ui.theme.AmoledShadowLight
import com.example.ui.theme.AmoledWell
import com.example.ui.theme.CeramicDeepWell
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAmoledBlackMode
import com.example.ui.theme.LocalHardwareAccent
import com.example.ui.theme.ShadowDark
import com.example.ui.theme.ShadowLight
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive 360° Analog Thumb Joystick (`THUMB_JOYSTICK`).
 * Features a recessed gate well, glowing anodized deflection ring, movable concave thumb cap
 * that follows the user's thumb in real time and springs back to center on release,
 * and can be swapped with a Touch Trackpad with one tap!
 */
@Composable
fun TactileThumbJoystick(
    stickX: Float, // -1f..1f
    stickY: Float, // -1f..1f
    label: String,
    subLabel: String,
    isEditMode: Boolean,
    isSelectedInEdit: Boolean,
    onDeflectionChanged: (Float, Float) -> Unit,
    onStickClick: () -> Unit,
    modifier: Modifier = Modifier,
    baseSize: Dp = 116.dp
) {
    val accent = LocalHardwareAccent.current
    val isAmoled = LocalAmoledBlackMode.current
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .size(baseSize)
            .then(
                if (isSelectedInEdit) {
                    Modifier.border(2.dp, accent.primary, CircleShape)
                } else {
                    Modifier
                }
            )
            .pointerInput(isEditMode) {
                if (!isEditMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = (minOf(size.width, size.height) / 2f) * 0.72f
                        var reachedEdge = false

                        fun updateStick(pos: Offset) {
                            val dx = pos.x - center.x
                            val dy = pos.y - center.y
                            val dist = hypot(dx, dy)
                            val clampedDist = dist.coerceAtMost(maxRadius)
                            if (dist >= maxRadius * 0.94f && !reachedEdge) {
                                reachedEdge = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (dist < maxRadius * 0.80f) {
                                reachedEdge = false
                            }
                            val angle = atan2(dy, dx)
                            val normX = if (maxRadius > 0f) {
                                ((clampedDist * cos(angle)) / maxRadius).coerceIn(-1f, 1f)
                            } else 0f
                            val normY = if (maxRadius > 0f) {
                                ((clampedDist * sin(angle)) / maxRadius).coerceIn(-1f, 1f)
                            } else 0f
                            onDeflectionChanged(normX, normY)
                        }

                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        updateStick(down.position)

                        do {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.pressed }
                            if (active != null) {
                                updateStick(active.position)
                                active.consume()
                            }
                        } while (event.changes.any { it.pressed })

                        // Spring back to neutral (0, 0) on release
                        onDeflectionChanged(0f, 0f)
                    }
                }
            }
            .testTag("tactile_joystick_$label"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f

            // 1. Outer Joystick Well Bevel
            drawCircle(
                color = if (isAmoled) AmoledDeepWell else CeramicDeepWell,
                radius = outerR * 0.94f,
                center = center
            )
            drawCircle(
                color = if (isAmoled) AmoledBorderSubtle else ShadowDark,
                radius = outerR * 0.94f,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )

            // 2. Glowing LED Gate Ring (intensifies as stick is deflected)
            val deflectionMag = hypot(stickX, stickY).coerceIn(0f, 1f)
            drawCircle(
                color = accent.primary.copy(alpha = 0.25f + 0.65f * deflectionMag),
                radius = outerR * 0.84f,
                center = center,
                style = Stroke(width = (1.6f + 1.8f * deflectionMag).dp.toPx())
            )

            // Crosshair guide lines in well
            val crossR = outerR * 0.80f
            drawLine(
                color = accent.primary.copy(alpha = 0.16f),
                start = Offset(center.x - crossR, center.y),
                end = Offset(center.x + crossR, center.y),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = accent.primary.copy(alpha = 0.16f),
                start = Offset(center.x, center.y - crossR),
                end = Offset(center.x, center.y + crossR),
                strokeWidth = 1.dp.toPx()
            )

            // 3. Movable Concave Thumbstick Cap
            val maxTravel = outerR * 0.36f
            val capCenter = Offset(
                x = center.x + (stickX.coerceIn(-1f, 1f) * maxTravel),
                y = center.y + (stickY.coerceIn(-1f, 1f) * maxTravel)
            )
            val capR = outerR * 0.54f

            // Stick Stem Shadow
            drawCircle(
                color = Color.Black.copy(alpha = if (isAmoled) 0.85f else 0.35f),
                radius = capR,
                center = capCenter + Offset(4.dp.toPx(), 5.dp.toPx())
            )

            // Outer Textured Grip Dome
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isAmoled) {
                        listOf(Color(0xFF232B3A), AmoledElevated, AmoledCard)
                    } else {
                        listOf(Color.White, Color(0xFFE3E9F3))
                    },
                    center = capCenter - Offset(capR * 0.2f, capR * 0.2f),
                    radius = capR * 1.2f
                ),
                radius = capR,
                center = capCenter
            )
            drawCircle(
                color = accent.primary.copy(alpha = 0.75f),
                radius = capR,
                center = capCenter,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Inner Concave Thumb Well
            val innerDomeR = capR * 0.68f
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (isAmoled) {
                        listOf(AmoledWell, AmoledElevated)
                    } else {
                        listOf(CeramicDeepWell, Color.White)
                    },
                    start = capCenter - Offset(innerDomeR, innerDomeR),
                    end = capCenter + Offset(innerDomeR, innerDomeR)
                ),
                radius = innerDomeR,
                center = capCenter
            )
        }

        // Minimal Stick Engraving
        Text(
            text = label.take(2).uppercase(),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = InkPrimary.copy(alpha = 0.75f)
        )
    }
}

/**
 * Customizable Haptic Touch Trackpad (`TOUCH_TRACKPAD`) that can be swapped with any Joystick
 * and adjusted in both Size (`widthScale`, `heightScale`) and Shape (`ROUNDED_SQUARE`, `CIRCLE`, `WIDE_RECT`, `OCTAGON`).
 */
@Composable
fun CustomizableTouchTrackpad(
    padX: Float, // -1f..1f
    padY: Float, // -1f..1f
    label: String,
    subLabel: String,
    shapeType: TrackpadShape,
    widthScale: Float,
    heightScale: Float,
    isEditMode: Boolean,
    isSelectedInEdit: Boolean,
    onTouchChanged: (Float, Float, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    baseSize: Dp = 112.dp,
    customColor: Color? = null
) {
    val accent = LocalHardwareAccent.current
    val resolvedColor = customColor ?: accent.primary
    val isAmoled = LocalAmoledBlackMode.current
    val haptics = LocalHapticFeedback.current
    var isTouching by remember { mutableStateOf(false) }

    val padWidth = (baseSize * widthScale.coerceIn(0.6f, 2.20f))
    val padHeight = (baseSize * heightScale.coerceIn(0.6f, 1.85f))

    val clipShape = when (shapeType) {
        TrackpadShape.CIRCLE -> CircleShape
        TrackpadShape.WIDE_RECT -> RoundedCornerShape(16.dp)
        TrackpadShape.OCTAGON -> RoundedCornerShape(24.dp)
        TrackpadShape.ROUNDED_SQUARE -> RoundedCornerShape(22.dp)
    }

    Box(
        modifier = modifier
            .width(padWidth)
            .height(padHeight)
            .clip(clipShape)
            .then(
                if (isSelectedInEdit) {
                    Modifier.border(2.dp, resolvedColor, clipShape)
                } else {
                    Modifier.border(
                        1.6.dp,
                        resolvedColor.copy(alpha = if (isTouching) 0.95f else 0.58f),
                        clipShape
                    )
                }
            )
            .pointerInput(isEditMode) {
                if (!isEditMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isTouching = true
                        var lastGridX = -99
                        var lastGridY = -99

                        fun updateTrackpad(pos: Offset) {
                            val normX = (((pos.x / size.width.coerceAtLeast(1)) - 0.5f) * 2f)
                                .coerceIn(-1f, 1f)
                            val normY = (((pos.y / size.height.coerceAtLeast(1)) - 0.5f) * 2f)
                                .coerceIn(-1f, 1f)

                            val gx = (normX * 5).roundToInt()
                            val gy = (normY * 5).roundToInt()
                            if (gx != lastGridX || gy != lastGridY) {
                                lastGridX = gx
                                lastGridY = gy
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onTouchChanged(normX, normY, true)
                        }

                        updateTrackpad(down.position)

                        do {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.pressed }
                            if (active != null) {
                                updateTrackpad(active.position)
                                active.consume()
                            }
                        } while (event.changes.any { it.pressed })

                        isTouching = false
                        onTouchChanged(0f, 0f, false)
                    }
                }
            }
            .testTag("tactile_trackpad_$label"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Trackpad Matte Surface Background
            drawRect(
                brush = Brush.linearGradient(
                    colors = if (isAmoled) {
                        if (customColor != null) {
                            listOf(
                                customColor.copy(alpha = 0.22f),
                                AmoledCard,
                                customColor.copy(alpha = 0.12f)
                            )
                        } else {
                            listOf(AmoledDeepWell, AmoledCard, Color(0xFF111622))
                        }
                    } else {
                        listOf(CeramicDeepWell, Color(0xFFEDF1F8))
                    },
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )

            // 2. If OCTAGON shape, draw inner precision octagonal gate border
            if (shapeType == TrackpadShape.OCTAGON) {
                val inset = minOf(w, h) * 0.10f
                val cut = minOf(w, h) * 0.24f
                val octPath = Path().apply {
                    moveTo(inset + cut, inset)
                    lineTo(w - inset - cut, inset)
                    lineTo(w - inset, inset + cut)
                    lineTo(w - inset, h - inset - cut)
                    lineTo(w - inset - cut, h - inset)
                    lineTo(inset + cut, h - inset)
                    lineTo(inset, h - inset - cut)
                    lineTo(inset, inset + cut)
                    close()
                }
                drawPath(
                    path = octPath,
                    color = resolvedColor.copy(alpha = 0.48f),
                    style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
                )
            }

            // 3. Laser-etched Haptic Trackpad Micro-Grid Lines
            val cols = 6
            val rows = 6
            val stepX = w / cols
            val stepY = h / rows
            for (c in 1 until cols) {
                drawLine(
                    color = resolvedColor.copy(alpha = 0.16f),
                    start = Offset(c * stepX, 6.dp.toPx()),
                    end = Offset(c * stepX, h - 6.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            for (r in 1 until rows) {
                drawLine(
                    color = resolvedColor.copy(alpha = 0.16f),
                    start = Offset(6.dp.toPx(), r * stepY),
                    end = Offset(w - 6.dp.toPx(), r * stepY),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // 4. Live Glowing Finger Contact Crosshair & Ripple
            val contactX = ((padX.coerceIn(-1f, 1f) * 0.42f + 0.5f) * w)
            val contactY = ((padY.coerceIn(-1f, 1f) * 0.42f + 0.5f) * h)
            val contactPos = Offset(contactX, contactY)

            if (isTouching || padX != 0f || padY != 0f) {
                drawCircle(
                    color = resolvedColor.copy(alpha = 0.26f),
                    radius = 20.dp.toPx(),
                    center = contactPos
                )
                drawLine(
                    color = resolvedColor.copy(alpha = 0.58f),
                    start = Offset(contactX, 0f),
                    end = Offset(contactX, h),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    color = resolvedColor.copy(alpha = 0.58f),
                    start = Offset(0f, contactY),
                    end = Offset(w, contactY),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            drawCircle(
                color = resolvedColor,
                radius = if (isTouching) 6.dp.toPx() else 3.5.dp.toPx(),
                center = contactPos
            )
        }

        // Minimal Trackpad Icon + 2-char Axis Tag
        val shortPadTag = when {
            label.contains("RS", ignoreCase = true) || label.contains("R-", ignoreCase = true) -> "RS"
            label.contains("LS", ignoreCase = true) || label.contains("L-", ignoreCase = true) -> "LS"
            else -> label.take(2).uppercase()
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = label,
                tint = resolvedColor,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = shortPadTag,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = InkPrimary.copy(alpha = 0.85f)
            )
        }
    }
}

/**
 * Interactive Tactile Rotary Encoder Dial with radial tick marks and glowing LED progress arc.
 */
@Composable
fun TactileRotaryEncoderDial(
    normalizedValue: Float,
    label: String,
    subLabel: String,
    isEditMode: Boolean,
    isSelectedInEdit: Boolean,
    onValueChange: (Float) -> Unit,
    onCenterClick: () -> Unit,
    modifier: Modifier = Modifier,
    dialSize: Dp = 148.dp
) {
    val accent = LocalHardwareAccent.current
    val isAmoled = LocalAmoledBlackMode.current
    val haptics = LocalHapticFeedback.current
    var lastHapticStep by remember { mutableStateOf((normalizedValue * 20).toInt()) }

    Box(
        modifier = modifier
            .size(dialSize)
            .then(
                if (isSelectedInEdit) {
                    Modifier.border(2.dp, accent.primary, CircleShape)
                } else {
                    Modifier
                }
            )
            .pointerInput(isEditMode) {
                if (!isEditMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val distFromCenter = hypot(down.position.x - center.x, down.position.y - center.y)
                        val innerCenterRadius = size.width * 0.18f

                        if (distFromCenter <= innerCenterRadius) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCenterClick()
                        } else {
                            fun updateFromPointer(pos: Offset) {
                                val dx = pos.x - center.x
                                val dy = pos.y - center.y
                                var angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                if (angleDeg < 0f) angleDeg += 360f
                                val shifted = (angleDeg - 135f + 360f) % 360f
                                val clamped = when {
                                    shifted <= 270f -> shifted / 270f
                                    shifted < 315f -> 1f
                                    else -> 0f
                                }
                                val step = (clamped * 24).toInt()
                                if (step != lastHapticStep) {
                                    lastHapticStep = step
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onValueChange(clamped)
                            }
                            updateFromPointer(down.position)
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull()
                                if (change != null && change.pressed) {
                                    updateFromPointer(change.position)
                                    change.consume()
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                }
            }
            .testTag("tactile_rotary_dial"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f

            // Outer Ring
            drawCircle(
                color = if (isAmoled) AmoledBlack else ShadowDark.copy(alpha = 0.55f),
                radius = outerRadius * 0.94f,
                center = center + Offset(4.dp.toPx(), 4.dp.toPx())
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (isAmoled) {
                        listOf(AmoledElevated, AmoledCard)
                    } else {
                        listOf(Color(0xFFF7F9FC), Color(0xFFE5EBF4))
                    },
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                ),
                radius = outerRadius * 0.94f,
                center = center
            )

            // Recessed LED Channel Ring
            val channelRadius = outerRadius * 0.76f
            val channelStroke = 8.dp.toPx()
            drawArc(
                color = if (isAmoled) AmoledDeepWell else CeramicDeepWell,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(center.x - channelRadius, center.y - channelRadius),
                size = Size(channelRadius * 2f, channelRadius * 2f),
                style = Stroke(width = channelStroke, cap = StrokeCap.Round)
            )

            val activeSweep = (normalizedValue.coerceIn(0f, 1f) * 270f).coerceAtLeast(4f)
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accent.glow, accent.primary, accent.primaryDark, accent.glow),
                    center = center
                ),
                startAngle = 135f,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = Offset(center.x - channelRadius, center.y - channelRadius),
                size = Size(channelRadius * 2f, channelRadius * 2f),
                style = Stroke(width = channelStroke * 0.78f, cap = StrokeCap.Round)
            )

            // Radial Tick Marks
            val tickCount = 24
            val tickInnerR = outerRadius * 0.84f
            val tickOuterR = outerRadius * 0.90f
            for (i in 0..tickCount) {
                val fraction = i.toFloat() / tickCount
                val angleRad = Math.toRadians((135f + fraction * 270f).toDouble())
                val isMajor = i % 6 == 0
                val isLit = fraction <= normalizedValue + 0.01f
                val r1 = if (isMajor) tickInnerR - 2.dp.toPx() else tickInnerR
                val p1 = Offset(
                    center.x + (r1 * cos(angleRad)).toFloat(),
                    center.y + (r1 * sin(angleRad)).toFloat()
                )
                val p2 = Offset(
                    center.x + (tickOuterR * cos(angleRad)).toFloat(),
                    center.y + (tickOuterR * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = if (isLit) accent.primary else InkMuted.copy(alpha = 0.55f),
                    start = p1,
                    end = p2,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Raised Inner Knob Cap
            val knobRadius = outerRadius * 0.62f
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (isAmoled) {
                        listOf(Color(0xFF212838), AmoledCard)
                    } else {
                        listOf(Color.White, Color(0xFFE7ECF5))
                    },
                    start = Offset(center.x - knobRadius, center.y - knobRadius),
                    end = Offset(center.x + knobRadius, center.y + knobRadius)
                ),
                radius = knobRadius,
                center = center
            )
            drawCircle(
                color = if (isAmoled) AmoledBorderSubtle else Color.White,
                radius = knobRadius,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            val innerRingRadius = knobRadius * 0.64f
            drawCircle(
                color = accent.primary.copy(alpha = 0.65f),
                radius = innerRingRadius,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            val pointerAngleRad = Math.toRadians((135f + normalizedValue * 270f).toDouble())
            val notchStartR = innerRingRadius + 4.dp.toPx()
            val notchEndR = knobRadius - 5.dp.toPx()
            drawLine(
                color = accent.primary,
                start = Offset(
                    center.x + (notchStartR * cos(pointerAngleRad)).toFloat(),
                    center.y + (notchStartR * sin(pointerAngleRad)).toFloat()
                ),
                end = Offset(
                    center.x + (notchEndR * cos(pointerAngleRad)).toFloat(),
                    center.y + (notchEndR * sin(pointerAngleRad)).toFloat()
                ),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.PowerSettingsNew,
                contentDescription = label,
                tint = accent.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "${(normalizedValue * 100).roundToInt()}%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = InkPrimary
            )
        }
    }
}

/**
 * Sculpted 4-Way Neumorphic D-Pad Cross supporting AMOLED Black carbon hardware.
 */
@Composable
fun SculptedDpadCross(
    activeDirectionsMask: Int,
    isEditMode: Boolean,
    isSelectedInEdit: Boolean,
    onDirectionStateChanged: (Int) -> Unit,
    onCenterPressed: () -> Unit,
    modifier: Modifier = Modifier,
    crossSize: Dp = 132.dp
) {
    val accent = LocalHardwareAccent.current
    val isAmoled = LocalAmoledBlackMode.current
    val haptics = LocalHapticFeedback.current

    val isUp = (activeDirectionsMask and PcInputBinding.DPAD_UP.bitMask) != 0
    val isDown = (activeDirectionsMask and PcInputBinding.DPAD_DOWN.bitMask) != 0
    val isLeft = (activeDirectionsMask and PcInputBinding.DPAD_LEFT.bitMask) != 0
    val isRight = (activeDirectionsMask and PcInputBinding.DPAD_RIGHT.bitMask) != 0

    Box(
        modifier = modifier
            .size(crossSize)
            .then(
                if (isSelectedInEdit) {
                    Modifier.border(2.dp, accent.primary, RoundedCornerShape(28.dp))
                } else {
                    Modifier
                }
            )
            .pointerInput(isEditMode) {
                if (!isEditMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        var previousMask = 0

                        fun resolveMask(pos: Offset): Int {
                            val dx = pos.x - center.x
                            val dy = pos.y - center.y
                            val dist = hypot(dx, dy)
                            val deadRadius = minOf(size.width, size.height) * 0.14f
                            if (dist < deadRadius) return 0
                            var mask = 0
                            val normX = dx / (size.width * 0.5f)
                            val normY = dy / (size.height * 0.5f)
                            if (normY < -0.25f) mask = mask or PcInputBinding.DPAD_UP.bitMask
                            if (normY > 0.25f) mask = mask or PcInputBinding.DPAD_DOWN.bitMask
                            if (normX < -0.25f) mask = mask or PcInputBinding.DPAD_LEFT.bitMask
                            if (normX > 0.25f) mask = mask or PcInputBinding.DPAD_RIGHT.bitMask
                            return mask
                        }

                        val distFromCenter = hypot(down.position.x - center.x, down.position.y - center.y)
                        if (distFromCenter < minOf(size.width, size.height) * 0.14f) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCenterPressed()
                        } else {
                            val initialMask = resolveMask(down.position)
                            previousMask = initialMask
                            if (initialMask != 0) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onDirectionStateChanged(initialMask)

                            do {
                                val event = awaitPointerEvent()
                                val activeChange = event.changes.firstOrNull { it.pressed }
                                if (activeChange != null) {
                                    val newMask = resolveMask(activeChange.position)
                                    if (newMask != previousMask) {
                                        previousMask = newMask
                                        if (newMask != 0) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onDirectionStateChanged(newMask)
                                    }
                                    activeChange.consume()
                                }
                            } while (event.changes.any { it.pressed })

                            onDirectionStateChanged(0)
                        }
                    }
                }
            }
            .testTag("sculpted_dpad_cross"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val armThickness = w * 0.37f
            val armRadius = armThickness / 2f
            val vLeft = (w - armThickness) / 2f
            val hTop = (h - armThickness) / 2f
            val shadowOffset = 4.dp.toPx()

            drawRoundRect(
                color = if (isAmoled) AmoledBlack else ShadowDark.copy(alpha = 0.6f),
                topLeft = Offset(vLeft + shadowOffset, shadowOffset),
                size = Size(armThickness, h),
                cornerRadius = CornerRadius(armRadius, armRadius)
            )
            drawRoundRect(
                color = if (isAmoled) AmoledBlack else ShadowDark.copy(alpha = 0.6f),
                topLeft = Offset(shadowOffset, hTop + shadowOffset),
                size = Size(w, armThickness),
                cornerRadius = CornerRadius(armRadius, armRadius)
            )

            drawRoundRect(
                color = if (isAmoled) AmoledShadowLight else ShadowLight,
                topLeft = Offset(vLeft - shadowOffset * 0.5f, -shadowOffset * 0.5f),
                size = Size(armThickness, h),
                cornerRadius = CornerRadius(armRadius, armRadius)
            )
            drawRoundRect(
                color = if (isAmoled) AmoledShadowLight else ShadowLight,
                topLeft = Offset(-shadowOffset * 0.5f, hTop - shadowOffset * 0.5f),
                size = Size(w, armThickness),
                cornerRadius = CornerRadius(armRadius, armRadius)
            )

            val crossBrush = Brush.linearGradient(
                colors = if (isAmoled) {
                    listOf(AmoledElevated, AmoledCard)
                } else {
                    listOf(Color(0xFFF7F9FC), Color(0xFFE7ECF5))
                },
                start = Offset.Zero,
                end = Offset(w, h)
            )
            drawRoundRect(
                brush = crossBrush,
                topLeft = Offset(vLeft, 0f),
                size = Size(armThickness, h),
                cornerRadius = CornerRadius(armRadius, armRadius)
            )
            drawRoundRect(
                brush = crossBrush,
                topLeft = Offset(0f, hTop),
                size = Size(w, armThickness),
                cornerRadius = CornerRadius(armRadius, armRadius)
            )

            val center = Offset(w / 2f, h / 2f)
            val dotDist = w * 0.195f
            val dotRadius = 2.dp.toPx()
            drawCircle(
                color = if (isUp) accent.primary else InkMuted.copy(alpha = 0.5f),
                radius = dotRadius,
                center = Offset(center.x, center.y - dotDist)
            )
            drawCircle(
                color = if (isDown) accent.primary else InkMuted.copy(alpha = 0.5f),
                radius = dotRadius,
                center = Offset(center.x, center.y + dotDist)
            )
            drawCircle(
                color = if (isLeft) accent.primary else InkMuted.copy(alpha = 0.5f),
                radius = dotRadius,
                center = Offset(center.x - dotDist, center.y)
            )
            drawCircle(
                color = if (isRight) accent.primary else InkMuted.copy(alpha = 0.5f),
                radius = dotRadius,
                center = Offset(center.x + dotDist, center.y)
            )
        }

        DpadWellPad(
            icon = Icons.Default.KeyboardArrowUp,
            isActive = isUp,
            accentColor = accent.primary,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        )
        DpadWellPad(
            icon = Icons.Default.KeyboardArrowDown,
            isActive = isDown,
            accentColor = accent.primary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )
        DpadWellPad(
            icon = Icons.Default.KeyboardArrowLeft,
            isActive = isLeft,
            accentColor = accent.primary,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp)
        )
        DpadWellPad(
            icon = Icons.Default.KeyboardArrowRight,
            isActive = isRight,
            accentColor = accent.primary,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp)
        )

        Box(
            modifier = Modifier
                .size(28.dp)
                .neumorphicRaised(cornerRadius = 14.dp, elevation = 3.dp)
                .border(1.dp, accent.primary.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Games,
                contentDescription = "Center Stick Click",
                tint = accent.primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun DpadWellPad(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(30.dp)
            .then(
                if (isActive) {
                    Modifier.neumorphicRaised(
                        cornerRadius = 15.dp,
                        elevation = 2.dp,
                        accentFill = accentColor
                    )
                } else {
                    Modifier.neumorphicRecessed(cornerRadius = 15.dp)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) Color.White else InkSecondary,
            modifier = Modifier.size(17.dp)
        )
    }
}

/**
 * Recessed Vertical Analog Fader (L2 / R2 / Throttle / Brake).
 */
@Composable
fun RecessedVerticalFader(
    normalizedValue: Float,
    label: String,
    subLabel: String,
    autoReturnToZero: Boolean,
    isEditMode: Boolean,
    isSelectedInEdit: Boolean,
    onValueChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
    faderHeight: Dp = 136.dp
) {
    val accent = LocalHardwareAccent.current
    val isAmoled = LocalAmoledBlackMode.current
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .width(46.dp)
            .height(faderHeight)
            .neumorphicRaised(cornerRadius = 23.dp, elevation = 5.dp)
            .then(
                if (isSelectedInEdit) {
                    Modifier.border(2.dp, accent.primary, RoundedCornerShape(23.dp))
                } else {
                    Modifier
                }
            )
            .padding(vertical = 8.dp, horizontal = 6.dp)
            .pointerInput(isEditMode, autoReturnToZero) {
                if (!isEditMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val trackHeight = size.height * 0.72f
                        val trackTop = size.height * 0.06f

                        fun computeFader(y: Float): Float {
                            val rel = ((y - trackTop) / trackHeight).coerceIn(0f, 1f)
                            return (1f - rel).coerceIn(0f, 1f)
                        }

                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChanged(computeFader(down.position.y))

                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.pressed }
                            if (change != null) {
                                onValueChanged(computeFader(change.position.y))
                                change.consume()
                            }
                        } while (event.changes.any { it.pressed })

                        if (autoReturnToZero) {
                            onValueChanged(0f)
                        }
                    }
                }
            }
            .testTag("vertical_fader_$label"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val topY = 6.dp.toPx()
                val bottomY = size.height - 6.dp.toPx()
                val trackLen = (bottomY - topY).coerceAtLeast(1f)
                val thumbY = bottomY - (normalizedValue.coerceIn(0f, 1f) * trackLen)

                drawLine(
                    color = if (isAmoled) AmoledDeepWell else CeramicDeepWell,
                    start = Offset(centerX, topY),
                    end = Offset(centerX, bottomY),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                drawLine(
                    color = accent.primary,
                    start = Offset(centerX, bottomY),
                    end = Offset(centerX, thumbY),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                drawCircle(
                    color = if (isAmoled) AmoledElevated else Color.White,
                    radius = 9.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
                drawCircle(
                    color = accent.primary,
                    radius = 5.5.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = accent.primary
        )
    }
}

/**
 * Tactile Hardware Action Keycap, Circular Face Button, & Shoulder Pill.
 * Supports custom rectangular aspect ratios (widthScale, heightScale) and per-widget custom color accents.
 */
fun resolveHardwareIconForButton(
    label: String,
    binding: PcInputBinding?
): androidx.compose.ui.graphics.vector.ImageVector? {
    val clean = label.trim().lowercase()
    if (clean.contains("+")) return null
    return when {
        binding == PcInputBinding.DPAD_UP || clean == "up" -> Icons.Default.KeyboardArrowUp
        binding == PcInputBinding.DPAD_DOWN || clean == "down" -> Icons.Default.KeyboardArrowDown
        binding == PcInputBinding.DPAD_LEFT || clean == "left" -> Icons.Default.KeyboardArrowLeft
        binding == PcInputBinding.DPAD_RIGHT || clean == "right" -> Icons.Default.KeyboardArrowRight
        binding == PcInputBinding.XINPUT_GUIDE || clean == "xbox" || clean == "guide" -> Icons.Default.SportsEsports
        binding == PcInputBinding.TOGGLE_TURBO || clean.startsWith("turbo") -> Icons.Default.Bolt
        binding == PcInputBinding.TOGGLE_AIM_ASSIST || clean.startsWith("aim") -> Icons.Default.GpsFixed
        binding == PcInputBinding.XINPUT_START || clean == "menu" || clean == "start" || clean == "+" || clean == "qam" -> Icons.Default.Menu
        binding == PcInputBinding.XINPUT_BACK || clean == "options" || clean == "view" || clean == "−" || clean == "stm" -> Icons.Default.Tune
        binding == PcInputBinding.SPECIAL_FUNCTION || clean == "special" -> Icons.Default.AutoAwesome
        else -> null
    }
}

@Composable
fun TactileKeycapButton(
    widgetType: ControlWidgetType,
    label: String,
    subLabel: String,
    isPressed: Boolean,
    isTurbo: Boolean,
    isEditMode: Boolean,
    isSelectedInEdit: Boolean,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    widthScale: Float = 1.0f,
    heightScale: Float = 1.0f,
    customColor: Color? = null,
    showSubLabelAlways: Boolean = false,
    binding: PcInputBinding? = null
) {
    val accent = LocalHardwareAccent.current
    val resolvedColor = customColor ?: accent.primary
    val haptics = LocalHapticFeedback.current
    val iconVector = resolveHardwareIconForButton(label, binding)
    val isToggleButton = !label.contains("+") && (
        binding == PcInputBinding.TOGGLE_TURBO ||
            binding == PcInputBinding.TOGGLE_AIM_ASSIST
        )

    val pointerModifier = Modifier.pointerInput(isEditMode) {
        if (!isEditMode) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPressChanged(true)
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
                onPressChanged(false)
            }
        }
    }

    when (widgetType) {
        ControlWidgetType.CIRCULAR_WELL -> {
            val circleSize = 56.dp * widthScale.coerceIn(0.6f, 1.8f)
            Box(
                modifier = modifier
                    .size(circleSize)
                    .neumorphicRecessed(cornerRadius = circleSize / 2)
                    .then(
                        if (isSelectedInEdit) {
                            Modifier.border(2.dp, resolvedColor, CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .then(pointerModifier)
                    .padding(4.dp)
                    .testTag("keycap_circular_$label"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .neumorphicRaised(
                            cornerRadius = (circleSize - 8.dp) / 2,
                            elevation = if (isPressed) 1.dp else 4.dp,
                            isPressed = isPressed,
                            accentFill = if (isPressed) resolvedColor else null
                        )
                        .border(
                            width = 1.4.dp,
                            color = if (isPressed) Color.White else resolvedColor.copy(alpha = 0.8f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconVector != null) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = label,
                            tint = if (isPressed) Color.White else InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = label,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = when {
                                label.length > 6 -> 9.sp
                                label.length > 3 -> 11.sp
                                else -> 14.sp
                            },
                            color = if (isPressed) Color.White else InkPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        ControlWidgetType.PILL_INDICATOR -> {
            val pillW = 74.dp * widthScale.coerceIn(0.6f, 2.5f)
            val pillH = 38.dp * heightScale.coerceIn(0.6f, 2.0f)
            Box(
                modifier = modifier
                    .width(pillW)
                    .height(pillH)
                    .neumorphicRaised(
                        cornerRadius = 19.dp,
                        elevation = if (isPressed) 1.5.dp else 4.dp,
                        isPressed = isPressed,
                        accentFill = if (isPressed) resolvedColor else null
                    )
                    .then(
                        if (isSelectedInEdit) {
                            Modifier.border(2.dp, resolvedColor, RoundedCornerShape(19.dp))
                        } else {
                            Modifier
                        }
                    )
                    .then(pointerModifier)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("keycap_pill_$label"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (iconVector != null) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = label,
                            tint = if (isPressed) Color.White else InkPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Text(
                            text = label,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (label.length > 6) 9.sp else 11.sp,
                            letterSpacing = 0.6.sp,
                            color = if (isPressed) Color.White else InkPrimary,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isPressed) Color.White else resolvedColor)
                    )
                }
            }
        }

        ControlWidgetType.KEYCAP_OUTLINE -> {
            val keyW = 54.dp * widthScale.coerceIn(0.6f, 2.8f)
            val keyH = 54.dp * heightScale.coerceIn(0.6f, 2.2f)
            Box(
                modifier = modifier
                    .width(keyW)
                    .height(keyH)
                    .neumorphicRaised(
                        cornerRadius = 11.dp,
                        elevation = if (isPressed) 1.5.dp else 3.dp,
                        isPressed = isPressed
                    )
                    .then(
                        if (isSelectedInEdit) {
                            Modifier.border(2.dp, resolvedColor, RoundedCornerShape(11.dp))
                        } else {
                            Modifier
                        }
                    )
                    .then(pointerModifier)
                    .padding(2.5.dp)
                    .testTag("keycap_outline_$label"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isPressed) {
                                resolvedColor
                            } else if (customColor != null) {
                                resolvedColor.copy(alpha = 0.22f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .border(
                            width = 1.4.dp,
                            color = resolvedColor.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconVector != null) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = label,
                            tint = if (isPressed) Color.White else InkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = label,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = when {
                                label.length > 6 -> 9.sp
                                label.length > 3 -> 11.sp
                                else -> 12.sp
                            },
                            color = if (isPressed) Color.White else InkPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        else -> {
            // KEYCAP_SOLID (supports square action buttons, icon buttons, combo buttons, wide bars like "Xbox", and large corner pads like "L1"/"R1")
            val keyW = 56.dp * widthScale.coerceIn(0.6f, 3.0f)
            val keyH = 56.dp * heightScale.coerceIn(0.6f, 2.2f)
            val isLargePad = widthScale >= 1.8f && heightScale >= 1.2f

            Box(
                modifier = modifier
                    .width(keyW)
                    .height(keyH)
                    .neumorphicRaised(
                        cornerRadius = 13.dp,
                        elevation = if (isPressed) 1.5.dp else 4.dp,
                        isPressed = isPressed
                    )
                    .then(
                        if (isSelectedInEdit) {
                            Modifier.border(2.dp, Color.White, RoundedCornerShape(13.dp))
                        } else {
                            Modifier
                        }
                    )
                    .then(pointerModifier)
                    .padding(2.5.dp)
                    .testTag("keycap_solid_$label"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                colors = if (isPressed) {
                                    listOf(resolvedColor, resolvedColor.copy(alpha = 0.78f))
                                } else {
                                    listOf(
                                        resolvedColor.copy(alpha = 0.90f),
                                        resolvedColor.copy(alpha = 0.72f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = if (isPressed) 1.6.dp else 1.dp,
                            color = if (isPressed) Color.White else Color.White.copy(alpha = 0.30f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconVector != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = label,
                                tint = Color.White,
                                modifier = Modifier.size(if (widthScale >= 1.8f) 20.dp else 18.dp)
                            )
                            if (isToggleButton) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isPressed) Color(0xFF4ADE80) else Color.Black.copy(alpha = 0.45f)
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = label,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = when {
                                isLargePad -> 20.sp
                                label.length > 6 -> 9.sp
                                label.length > 3 -> 11.sp
                                else -> 15.sp
                            },
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
