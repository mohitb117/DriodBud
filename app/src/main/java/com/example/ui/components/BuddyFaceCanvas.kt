package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.model.BuddyMode
import com.example.ui.theme.BuddyCoral
import com.example.ui.theme.BuddyPeach
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianSurface
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun BuddyFaceCanvas(
    mode: BuddyMode,
    isSpeaking: Boolean = false,
    onPokeBuddy: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pokeCount by remember { mutableIntStateOf(0) }
    var isBlinking by remember { mutableStateOf(false) }
    var isHappyPoke by remember { mutableStateOf(false) }
    var lookOffsetX by remember { mutableStateOf(0f) }

    // Natural organic blinking + subtle gaze curiosity
    LaunchedEffect(mode) {
        while (true) {
            val waitMs = when (mode) {
                BuddyMode.CODING -> 4200L
                BuddyMode.BREAK -> 2600L
                else -> 3200L
            }
            delay(waitMs)
            isBlinking = true
            delay(130L)
            isBlinking = false
            if (mode == BuddyMode.CHILL || mode == BuddyMode.VIDEO) {
                delay(900L)
                lookOffsetX = listOf(-1f, 0f, 1f, 0f).random()
                delay(1400L)
                lookOffsetX = 0f
            } else {
                lookOffsetX = 0f
            }
        }
    }

    LaunchedEffect(pokeCount) {
        if (pokeCount > 0) {
            isHappyPoke = true
            delay(900L)
            isHappyPoke = false
        }
    }

    val accent by animateColorAsState(
        targetValue = mode.accentColor,
        animationSpec = tween(durationMillis = 480),
        label = "buddy_accent"
    )

    val eyeOpenScale by animateFloatAsState(
        targetValue = if (isBlinking && !isHappyPoke) 0.08f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "eye_blink"
    )

    val gazeX by animateFloatAsState(
        targetValue = lookOffsetX,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "gaze_x"
    )

    val pokeBounce by animateFloatAsState(
        targetValue = if (isHappyPoke) 1.07f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "poke_bounce"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "buddy_motion")
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    BuddyMode.MUSIC -> 900
                    BuddyMode.ALERT -> 700
                    BuddyMode.CODING -> 3600
                    else -> 2800
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath_phase"
    )

    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_phase"
    )

    val speakMouth by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speak_mouth"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Android Buddy face in ${mode.displayName} mode. Tap to interact."
            }
            .testTag("buddy_face_canvas")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                pokeCount++
                onPokeBuddy()
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = min(size.width, size.height)
            val centerX = size.width / 2f
            val centerY = size.height / 2f

            val bobAmplitude = when (mode) {
                BuddyMode.MUSIC -> minDim * 0.032f
                BuddyMode.ALERT -> minDim * 0.025f
                else -> minDim * 0.014f
            }
            val bobY = sin(breathPhase) * bobAmplitude

            // Outer ambient halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.24f + pulsePhase * 0.12f),
                        accent.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(centerX, centerY + bobY),
                    radius = minDim * 0.56f
                ),
                radius = minDim * 0.56f,
                center = Offset(centerX, centerY + bobY)
            )

            // Mode-specific outer rings / accessories behind visor
            if (mode == BuddyMode.ALERT || mode == BuddyMode.MEETING) {
                val ringRadius = minDim * (0.41f + pulsePhase * 0.08f)
                drawCircle(
                    color = accent.copy(alpha = (1f - pulsePhase) * 0.35f),
                    radius = ringRadius,
                    center = Offset(centerX, centerY + bobY),
                    style = Stroke(width = minDim * 0.012f)
                )
            }

            // Hardware visor body
            val visorWidth = minDim * 0.80f * pokeBounce
            val visorHeight = minDim * 0.62f * pokeBounce
            val visorLeft = centerX - visorWidth / 2f
            val visorTop = centerY - visorHeight / 2f + bobY
            val visorCorner = CornerRadius(minDim * 0.19f, minDim * 0.19f)

            // Cute headphones for MUSIC mode
            if (mode == BuddyMode.MUSIC) {
                drawHeadphones(
                    centerX = centerX,
                    visorTop = visorTop,
                    visorWidth = visorWidth,
                    visorHeight = visorHeight,
                    accent = accent,
                    bobY = bobY * 0.35f,
                    strokeWidth = minDim * 0.032f
                )
            } else {
                // Little buddy antennae
                drawAntennae(
                    centerX = centerX,
                    visorTop = visorTop,
                    visorWidth = visorWidth,
                    minDim = minDim,
                    accent = accent,
                    phase = breathPhase
                )
            }

            // Outer metallic casing
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF283248), Color(0xFF151A28)),
                    start = Offset(visorLeft, visorTop),
                    end = Offset(visorLeft + visorWidth, visorTop + visorHeight)
                ),
                topLeft = Offset(visorLeft - minDim * 0.025f, visorTop - minDim * 0.025f),
                size = Size(visorWidth + minDim * 0.05f, visorHeight + minDim * 0.05f),
                cornerRadius = CornerRadius(minDim * 0.21f, minDim * 0.21f)
            )

            // Inner deep OLED screen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1420), ObsidianBase),
                    startY = visorTop,
                    endY = visorTop + visorHeight
                ),
                topLeft = Offset(visorLeft, visorTop),
                size = Size(visorWidth, visorHeight),
                cornerRadius = visorCorner
            )

            // Subtle phosphor rim border
            drawRoundRect(
                color = accent.copy(alpha = 0.55f + pulsePhase * 0.2f),
                topLeft = Offset(visorLeft, visorTop),
                size = Size(visorWidth, visorHeight),
                cornerRadius = visorCorner,
                style = Stroke(width = minDim * 0.013f)
            )

            // Top glass reflection arc
            val glarePath = Path().apply {
                moveTo(visorLeft + visorWidth * 0.16f, visorTop + visorHeight * 0.14f)
                quadraticTo(
                    centerX,
                    visorTop + visorHeight * 0.04f,
                    visorLeft + visorWidth * 0.84f,
                    visorTop + visorHeight * 0.14f
                )
            }
            drawPath(
                path = glarePath,
                color = Color.White.copy(alpha = 0.07f),
                style = Stroke(width = minDim * 0.024f, cap = StrokeCap.Round)
            )

            // Subtle OLED scanlines
            val scanCount = 8
            for (i in 1 until scanCount) {
                val lineY = visorTop + (visorHeight * i / scanCount)
                drawLine(
                    color = Color.White.copy(alpha = 0.018f),
                    start = Offset(visorLeft + visorWidth * 0.08f, lineY),
                    end = Offset(visorLeft + visorWidth * 0.92f, lineY),
                    strokeWidth = 1.5f
                )
            }

            // Face geometry coordinates
            val eyeSpacing = visorWidth * 0.23f
            val eyeY = visorTop + visorHeight * 0.43f
            val leftEyeX = centerX - eyeSpacing + gazeX * visorWidth * 0.04f
            val rightEyeX = centerX + eyeSpacing + gazeX * visorWidth * 0.04f
            val eyeRadius = visorWidth * 0.095f

            // Cute blushing cheeks (always warm in BREAK, MUSIC, or when poked!)
            val showCheeks = isHappyPoke || mode == BuddyMode.BREAK || mode == BuddyMode.MUSIC || mode == BuddyMode.CHILL
            if (showCheeks) {
                val cheekAlpha = if (isHappyPoke || mode == BuddyMode.BREAK) 0.42f else 0.18f
                val cheekColor = if (mode == BuddyMode.BREAK) BuddyPeach else BuddyCoral
                val cheekY = visorTop + visorHeight * 0.61f
                drawOval(
                    color = cheekColor.copy(alpha = cheekAlpha),
                    topLeft = Offset(leftEyeX - eyeRadius * 1.45f, cheekY - eyeRadius * 0.35f),
                    size = Size(eyeRadius * 1.15f, eyeRadius * 0.62f)
                )
                drawOval(
                    color = cheekColor.copy(alpha = cheekAlpha),
                    topLeft = Offset(rightEyeX + eyeRadius * 0.3f, cheekY - eyeRadius * 0.35f),
                    size = Size(eyeRadius * 1.15f, eyeRadius * 0.62f)
                )
            }

            // Eyes per mode (or joyful arches when poked!)
            val effectiveMode = if (isHappyPoke) BuddyMode.MUSIC else mode
            drawBuddyEyes(
                mode = effectiveMode,
                leftEye = Offset(leftEyeX, eyeY),
                rightEye = Offset(rightEyeX, eyeY),
                eyeRadius = eyeRadius,
                eyeOpenScale = eyeOpenScale,
                accent = accent,
                phase = breathPhase,
                pulse = pulsePhase
            )

            // Mouth / Equalizer / Expression
            val mouthY = visorTop + visorHeight * 0.68f
            drawBuddyMouth(
                mode = effectiveMode,
                center = Offset(centerX + gazeX * visorWidth * 0.02f, mouthY),
                width = visorWidth * 0.24f,
                accent = accent,
                isSpeaking = isSpeaking,
                speakOpen = speakMouth,
                phase = breathPhase
            )

            // Mode-specific floating ambient micro-icons inside visor corners
            drawModeCornerDetails(
                mode = mode,
                visorLeft = visorLeft,
                visorTop = visorTop,
                visorWidth = visorWidth,
                visorHeight = visorHeight,
                accent = accent,
                phase = breathPhase,
                pulse = pulsePhase
            )
        }
    }
}

private fun DrawScope.drawAntennae(
    centerX: Float,
    visorTop: Float,
    visorWidth: Float,
    minDim: Float,
    accent: Color,
    phase: Float
) {
    val sway = sin(phase) * minDim * 0.015f
    val stemStroke = minDim * 0.018f
    val leftBase = Offset(centerX - visorWidth * 0.31f, visorTop)
    val leftTip = Offset(centerX - visorWidth * 0.38f + sway, visorTop - minDim * 0.095f)
    val rightBase = Offset(centerX + visorWidth * 0.31f, visorTop)
    val rightTip = Offset(centerX + visorWidth * 0.38f - sway, visorTop - minDim * 0.095f)

    drawLine(Color(0xFF394661), leftBase, leftTip, strokeWidth = stemStroke, cap = StrokeCap.Round)
    drawLine(Color(0xFF394661), rightBase, rightTip, strokeWidth = stemStroke, cap = StrokeCap.Round)

    drawCircle(accent.copy(alpha = 0.3f), radius = minDim * 0.04f, center = leftTip)
    drawCircle(accent, radius = minDim * 0.021f, center = leftTip)
    drawCircle(accent.copy(alpha = 0.3f), radius = minDim * 0.04f, center = rightTip)
    drawCircle(accent, radius = minDim * 0.021f, center = rightTip)
}

private fun DrawScope.drawHeadphones(
    centerX: Float,
    visorTop: Float,
    visorWidth: Float,
    visorHeight: Float,
    accent: Color,
    bobY: Float,
    strokeWidth: Float
) {
    val arcRect = Rect(
        left = centerX - visorWidth * 0.56f,
        top = visorTop - visorHeight * 0.22f + bobY,
        right = centerX + visorWidth * 0.56f,
        bottom = visorTop + visorHeight * 0.92f + bobY
    )
    drawArc(
        color = Color(0xFF323E58),
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = arcRect.topLeft,
        size = arcRect.size,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
    val cupWidth = visorWidth * 0.09f
    val cupHeight = visorHeight * 0.36f
    val cupY = visorTop + visorHeight * 0.31f + bobY
    drawRoundRect(
        color = accent,
        topLeft = Offset(centerX - visorWidth * 0.585f, cupY),
        size = Size(cupWidth, cupHeight),
        cornerRadius = CornerRadius(cupWidth * 0.5f, cupWidth * 0.5f)
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(centerX + visorWidth * 0.585f - cupWidth, cupY),
        size = Size(cupWidth, cupHeight),
        cornerRadius = CornerRadius(cupWidth * 0.5f, cupWidth * 0.5f)
    )
}

private fun DrawScope.drawBuddyEyes(
    mode: BuddyMode,
    leftEye: Offset,
    rightEye: Offset,
    eyeRadius: Float,
    eyeOpenScale: Float,
    accent: Color,
    phase: Float,
    pulse: Float
) {
    val strokeW = eyeRadius * 0.38f

    when (mode) {
        BuddyMode.MUSIC, BuddyMode.BREAK -> {
            // Joyful / cozy arched phosphor eyes (^ ^)
            listOf(leftEye, rightEye).forEach { center ->
                val archPath = Path().apply {
                    moveTo(center.x - eyeRadius, center.y + eyeRadius * 0.22f)
                    quadraticTo(
                        center.x,
                        center.y - eyeRadius * (if (mode == BuddyMode.MUSIC) 1.05f else 0.72f),
                        center.x + eyeRadius,
                        center.y + eyeRadius * 0.22f
                    )
                }
                drawPath(
                    path = archPath,
                    color = accent.copy(alpha = 0.28f),
                    style = Stroke(width = strokeW * 1.9f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = archPath,
                    color = accent,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        BuddyMode.CODING -> {
            // Sharp focused cyber-visor eyes with subtle brow slant
            val eyeH = (eyeRadius * 1.15f * eyeOpenScale).coerceAtLeast(eyeRadius * 0.2f)
            val eyeW = eyeRadius * 1.9f
            listOf(leftEye to 1f, rightEye to -1f).forEach { (center, side) ->
                drawRoundRect(
                    color = accent.copy(alpha = 0.25f),
                    topLeft = Offset(center.x - eyeW * 0.56f, center.y - eyeH * 0.6f),
                    size = Size(eyeW * 1.12f, eyeH * 1.2f),
                    cornerRadius = CornerRadius(eyeH * 0.45f, eyeH * 0.45f)
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(center.x - eyeW / 2f, center.y - eyeH / 2f),
                    size = Size(eyeW, eyeH),
                    cornerRadius = CornerRadius(eyeH * 0.4f, eyeH * 0.4f)
                )
                // Determined brow line
                drawLine(
                    color = ObsidianSurface,
                    start = Offset(center.x - eyeW * 0.55f, center.y - eyeH * (0.48f - side * 0.22f)),
                    end = Offset(center.x + eyeW * 0.55f, center.y - eyeH * (0.48f + side * 0.22f)),
                    strokeWidth = eyeRadius * 0.45f,
                    cap = StrokeCap.Round
                )
            }
        }

        BuddyMode.VIDEO -> {
            // Big sparkly captivated eyes reflecting cinema screen glow
            val eyeH = (eyeRadius * 2.15f * eyeOpenScale).coerceAtLeast(eyeRadius * 0.2f)
            val eyeW = eyeRadius * 1.85f
            listOf(leftEye, rightEye).forEach { center ->
                drawOval(
                    color = accent.copy(alpha = 0.24f),
                    topLeft = Offset(center.x - eyeW * 0.58f, center.y - eyeH * 0.58f),
                    size = Size(eyeW * 1.16f, eyeH * 1.16f)
                )
                drawOval(
                    color = accent,
                    topLeft = Offset(center.x - eyeW / 2f, center.y - eyeH / 2f),
                    size = Size(eyeW, eyeH)
                )
                if (eyeOpenScale > 0.45f) {
                    val shimmer = 0.78f + 0.22f * sin(phase * 2f)
                    drawCircle(
                        color = Color.White.copy(alpha = shimmer),
                        radius = eyeRadius * 0.34f,
                        center = Offset(center.x - eyeRadius * 0.28f, center.y - eyeRadius * 0.32f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = shimmer * 0.7f),
                        radius = eyeRadius * 0.16f,
                        center = Offset(center.x + eyeRadius * 0.3f, center.y + eyeRadius * 0.26f)
                    )
                }
            }
        }

        BuddyMode.ALERT -> {
            // Wide excited alert eyes with glowing inner ring
            val scale = 1f + pulse * 0.12f
            val r = eyeRadius * 1.05f * scale
            listOf(leftEye, rightEye).forEach { center ->
                drawCircle(color = accent.copy(alpha = 0.26f), radius = r * 1.25f, center = center)
                drawCircle(color = accent, radius = r, center = center)
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = r * 0.32f,
                    center = Offset(center.x - r * 0.24f, center.y - r * 0.24f)
                )
            }
        }

        else -> {
            // CHILL & MEETING: Soft rounded luminous pill eyes
            val eyeH = (eyeRadius * 2.05f * eyeOpenScale).coerceAtLeast(eyeRadius * 0.22f)
            val eyeW = eyeRadius * 1.55f
            listOf(leftEye, rightEye).forEach { center ->
                drawRoundRect(
                    color = accent.copy(alpha = 0.25f),
                    topLeft = Offset(center.x - eyeW * 0.58f, center.y - eyeH * 0.58f),
                    size = Size(eyeW * 1.16f, eyeH * 1.16f),
                    cornerRadius = CornerRadius(eyeW * 0.6f, eyeW * 0.6f)
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(center.x - eyeW / 2f, center.y - eyeH / 2f),
                    size = Size(eyeW, eyeH),
                    cornerRadius = CornerRadius(eyeW * 0.5f, eyeW * 0.5f)
                )
                if (eyeOpenScale > 0.45f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.82f),
                        radius = eyeRadius * 0.24f,
                        center = Offset(center.x - eyeW * 0.18f, center.y - eyeH * 0.2f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBuddyMouth(
    mode: BuddyMode,
    center: Offset,
    width: Float,
    accent: Color,
    isSpeaking: Boolean,
    speakOpen: Float,
    phase: Float
) {
    val strokeW = width * 0.14f

    if (isSpeaking) {
        val h = width * (0.18f + speakOpen * 0.28f)
        drawRoundRect(
            color = accent,
            topLeft = Offset(center.x - width * 0.32f, center.y - h / 2f),
            size = Size(width * 0.64f, h),
            cornerRadius = CornerRadius(h / 2f, h / 2f)
        )
        return
    }

    when (mode) {
        BuddyMode.MUSIC -> {
            // 5-bar dancing equalizer smile!
            val bars = 5
            val barWidth = width * 0.13f
            val gap = width * 0.08f
            val totalW = bars * barWidth + (bars - 1) * gap
            val startX = center.x - totalW / 2f
            for (i in 0 until bars) {
                val wave = abs(sin(phase * 1.5f + i * 0.85f))
                val barH = width * (0.16f + wave * 0.42f)
                val x = startX + i * (barWidth + gap)
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(x, center.y - barH / 2f),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        BuddyMode.CODING -> {
            // Crisp minimal focus line with subtle upward edge
            val path = Path().apply {
                moveTo(center.x - width * 0.34f, center.y)
                lineTo(center.x + width * 0.24f, center.y)
                lineTo(center.x + width * 0.38f, center.y - width * 0.09f)
            }
            drawPath(
                path = path,
                color = accent,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        BuddyMode.VIDEO -> {
            // Cute delighted "o" / happy smile
            val path = Path().apply {
                moveTo(center.x - width * 0.28f, center.y - width * 0.05f)
                quadraticTo(
                    center.x,
                    center.y + width * 0.34f,
                    center.x + width * 0.28f,
                    center.y - width * 0.05f
                )
            }
            drawPath(
                path = path,
                color = accent,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }

        BuddyMode.ALERT -> {
            // Excited open oval mouth
            drawOval(
                color = accent,
                topLeft = Offset(center.x - width * 0.22f, center.y - width * 0.16f),
                size = Size(width * 0.44f, width * 0.32f),
                style = Stroke(width = strokeW)
            )
        }

        else -> {
            // Warm friendly curved smile (CHILL, BREAK, MEETING)
            val curveDepth = if (mode == BuddyMode.MEETING) 0.18f else 0.32f
            val path = Path().apply {
                moveTo(center.x - width * 0.36f, center.y - width * 0.06f)
                quadraticTo(
                    center.x,
                    center.y + width * curveDepth,
                    center.x + width * 0.36f,
                    center.y - width * 0.06f
                )
            }
            drawPath(
                path = path,
                color = accent.copy(alpha = 0.24f),
                style = Stroke(width = strokeW * 1.8f, cap = StrokeCap.Round)
            )
            drawPath(
                path = path,
                color = accent,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawModeCornerDetails(
    mode: BuddyMode,
    visorLeft: Float,
    visorTop: Float,
    visorWidth: Float,
    visorHeight: Float,
    accent: Color,
    phase: Float,
    pulse: Float
) {
    val dotR = visorWidth * 0.018f
    when (mode) {
        BuddyMode.CODING -> {
            // Blinking terminal prompt cursor dot in bottom-right of OLED
            if (pulse > 0.45f) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.85f),
                    topLeft = Offset(
                        visorLeft + visorWidth * 0.84f,
                        visorTop + visorHeight * 0.78f
                    ),
                    size = Size(visorWidth * 0.055f, visorHeight * 0.03f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }

        BuddyMode.BREAK -> {
            // Gentle rising steam wisps in bottom-right corner
            val baseX = visorLeft + visorWidth * 0.84f
            val baseY = visorTop + visorHeight * 0.82f
            for (i in 0..1) {
                val xOff = i * visorWidth * 0.045f
                val drift = sin(phase + i * 1.4f) * visorWidth * 0.015f
                val p = Path().apply {
                    moveTo(baseX + xOff, baseY)
                    quadraticTo(
                        baseX + xOff + drift,
                        baseY - visorHeight * 0.07f,
                        baseX + xOff - drift,
                        baseY - visorHeight * 0.14f
                    )
                }
                drawPath(
                    path = p,
                    color = accent.copy(alpha = 0.6f),
                    style = Stroke(width = dotR * 0.9f, cap = StrokeCap.Round)
                )
            }
        }

        BuddyMode.MUSIC -> {
            // Floating rhythmic dots
            val noteX = visorLeft + visorWidth * 0.84f
            val noteY = visorTop + visorHeight * (0.24f + 0.04f * cos(phase * 2f))
            drawCircle(color = accent.copy(alpha = 0.75f), radius = dotR * 1.2f, center = Offset(noteX, noteY))
            drawLine(
                color = accent.copy(alpha = 0.75f),
                start = Offset(noteX + dotR, noteY),
                end = Offset(noteX + dotR, noteY - visorHeight * 0.09f),
                strokeWidth = dotR * 0.8f,
                cap = StrokeCap.Round
            )
        }

        BuddyMode.ALERT -> {
            // Pulsing corner spark dot
            drawCircle(
                color = accent.copy(alpha = 0.35f + pulse * 0.55f),
                radius = dotR * 1.6f,
                center = Offset(visorLeft + visorWidth * 0.85f, visorTop + visorHeight * 0.22f)
            )
        }

        else -> {
            // Subtle power LED dot in top-right corner
            drawCircle(
                color = accent.copy(alpha = 0.45f + pulse * 0.35f),
                radius = dotR,
                center = Offset(visorLeft + visorWidth * 0.86f, visorTop + visorHeight * 0.20f)
            )
        }
    }
}
