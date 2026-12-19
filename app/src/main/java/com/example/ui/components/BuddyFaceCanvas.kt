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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.model.BuddyMode
import com.example.ui.theme.BuddyAmber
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
            delay(950L)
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

    val pokeJump by animateFloatAsState(
        targetValue = if (isHappyPoke) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "poke_jump"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "buddy_motion")

    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    BuddyMode.MUSIC -> 820
                    BuddyMode.ALERT -> 640
                    BuddyMode.CODING -> 1900
                    else -> 2600
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath_phase"
    )

    // Fast secondary cycle for typing hands, popcorn munching, wave flicks, etc.
    val actionPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    BuddyMode.CODING -> 420
                    BuddyMode.MUSIC -> 620
                    BuddyMode.ALERT -> 480
                    BuddyMode.VIDEO -> 1800
                    BuddyMode.BREAK -> 2200
                    else -> 1600
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "action_phase"
    )

    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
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
                contentDescription = "Full-body animated Android Buddy in ${mode.displayName} mode. Tap to interact."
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
            val baseFloorY = size.height * 0.90f

            // Whole-body groove / bounce kinematics
            val jumpLift = pokeJump * minDim * 0.08f +
                if (mode == BuddyMode.ALERT) abs(sin(breathPhase)) * minDim * 0.048f else 0f

            val bobAmplitude = when (mode) {
                BuddyMode.MUSIC -> minDim * 0.028f
                BuddyMode.CODING -> minDim * 0.010f
                BuddyMode.ALERT -> minDim * 0.020f
                else -> minDim * 0.014f
            }
            val bobY = sin(breathPhase) * bobAmplitude - jumpLift

            val grooveSwayX = when (mode) {
                BuddyMode.MUSIC -> sin(breathPhase) * minDim * 0.036f
                BuddyMode.BREAK -> sin(breathPhase * 0.5f) * minDim * 0.018f
                else -> 0f
            }
            val headTiltDeg = when {
                isHappyPoke -> sin(actionPhase * 2f) * 7f
                mode == BuddyMode.MUSIC -> sin(breathPhase) * 8.5f
                mode == BuddyMode.BREAK -> sin(breathPhase * 0.5f) * 5.5f
                mode == BuddyMode.CODING -> 2.5f + sin(actionPhase) * 1.5f
                mode == BuddyMode.ALERT -> sin(actionPhase) * 6f
                else -> sin(breathPhase * 0.5f) * 2.2f
            }

            // Ambient backdrop aura behind full character
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.24f + pulsePhase * 0.10f),
                        accent.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(centerX + grooveSwayX, size.height * 0.46f + bobY),
                    radius = minDim * 0.52f
                ),
                radius = minDim * 0.52f,
                center = Offset(centerX + grooveSwayX, size.height * 0.46f + bobY)
            )

            // Desk floor shadow (shrinks subtly when Buddy jumps!)
            val shadowScale = (1f - (jumpLift / (minDim * 0.28f))).coerceIn(0.65f, 1.05f)
            drawOval(
                color = Color.Black.copy(alpha = 0.42f * shadowScale),
                topLeft = Offset(
                    centerX + grooveSwayX * 0.6f - minDim * 0.27f * shadowScale,
                    baseFloorY - minDim * 0.035f
                ),
                size = Size(minDim * 0.54f * shadowScale, minDim * 0.075f)
            )
            // Subtle accent floor reflection glow
            drawOval(
                color = accent.copy(alpha = 0.14f * shadowScale),
                topLeft = Offset(
                    centerX + grooveSwayX * 0.6f - minDim * 0.21f * shadowScale,
                    baseFloorY - minDim * 0.025f
                ),
                size = Size(minDim * 0.42f * shadowScale, minDim * 0.05f)
            )

            // Mode radar / halo rings for ALERT & MEETING
            if (mode == BuddyMode.ALERT || mode == BuddyMode.MEETING) {
                val ringRadius = minDim * (0.37f + pulsePhase * 0.08f)
                drawCircle(
                    color = accent.copy(alpha = (1f - pulsePhase) * 0.34f),
                    radius = ringRadius,
                    center = Offset(centerX + grooveSwayX, size.height * 0.43f + bobY),
                    style = Stroke(width = minDim * 0.011f)
                )
            }

            // Core character proportions (cute chibi desk-robot proportions: big expressive head + compact cute body)
            val bodyCenterX = centerX + grooveSwayX
            val torsoWidth = minDim * 0.34f
            val torsoHeight = minDim * 0.24f
            val torsoTop = baseFloorY - minDim * 0.33f + bobY * 0.85f
            val torsoLeft = bodyCenterX - torsoWidth / 2f

            val headWidth = minDim * 0.54f
            val headHeight = minDim * 0.41f
            val headCenterY = torsoTop - headHeight * 0.52f + bobY * 0.2f
            val headLeft = bodyCenterX - headWidth / 2f
            val headTop = headCenterY - headHeight / 2f

            // 1. Animated cute little feet
            drawBuddyFeet(
                mode = mode,
                bodyCenterX = bodyCenterX,
                torsoBottom = torsoTop + torsoHeight,
                minDim = minDim,
                accent = accent,
                breathPhase = breathPhase,
                actionPhase = actionPhase,
                isHappyPoke = isHappyPoke
            )

            // 2. Neck connector joint
            drawRoundRect(
                color = Color(0xFF1F273A),
                topLeft = Offset(bodyCenterX - minDim * 0.06f, torsoTop - minDim * 0.05f),
                size = Size(minDim * 0.12f, minDim * 0.08f),
                cornerRadius = CornerRadius(minDim * 0.03f, minDim * 0.03f)
            )

            // 3. Cute rounded robot torso + glowing chest core
            drawBuddyTorso(
                mode = mode,
                torsoLeft = torsoLeft,
                torsoTop = torsoTop,
                torsoWidth = torsoWidth,
                torsoHeight = torsoHeight,
                minDim = minDim,
                accent = accent,
                pulse = pulsePhase,
                actionPhase = actionPhase
            )

            // 4. Articulated arms & mode-specific action props!
            drawBuddyArmsAndProps(
                mode = mode,
                bodyCenterX = bodyCenterX,
                torsoTop = torsoTop,
                torsoWidth = torsoWidth,
                torsoHeight = torsoHeight,
                baseFloorY = baseFloorY,
                minDim = minDim,
                accent = accent,
                breathPhase = breathPhase,
                actionPhase = actionPhase,
                pulse = pulsePhase,
                isHappyPoke = isHappyPoke
            )

            // 5. Expressive tilted head + OLED visor face
            rotate(
                degrees = headTiltDeg,
                pivot = Offset(bodyCenterX, headCenterY + headHeight * 0.25f)
            ) {
                // Headphones or antennae
                if (mode == BuddyMode.MUSIC) {
                    drawHeadphones(
                        centerX = bodyCenterX,
                        visorTop = headTop,
                        visorWidth = headWidth,
                        visorHeight = headHeight,
                        accent = accent,
                        bobY = sin(breathPhase) * minDim * 0.008f,
                        strokeWidth = minDim * 0.022f
                    )
                } else {
                    drawAntennae(
                        centerX = bodyCenterX,
                        visorTop = headTop,
                        visorWidth = headWidth,
                        minDim = minDim,
                        accent = accent,
                        phase = breathPhase
                    )
                }

                // Outer metallic visor shell
                val shellPad = minDim * 0.020f
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF2D3850), Color(0xFF161C2C)),
                        start = Offset(headLeft, headTop),
                        end = Offset(headLeft + headWidth, headTop + headHeight)
                    ),
                    topLeft = Offset(headLeft - shellPad, headTop - shellPad),
                    size = Size(headWidth + shellPad * 2f, headHeight + shellPad * 2f),
                    cornerRadius = CornerRadius(minDim * 0.145f, minDim * 0.145f)
                )

                // Deep OLED display glass
                val visorCorner = CornerRadius(minDim * 0.13f, minDim * 0.13f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0E1420), ObsidianBase),
                        startY = headTop,
                        endY = headTop + headHeight
                    ),
                    topLeft = Offset(headLeft, headTop),
                    size = Size(headWidth, headHeight),
                    cornerRadius = visorCorner
                )

                // Luminous rim
                drawRoundRect(
                    color = accent.copy(alpha = 0.58f + pulsePhase * 0.22f),
                    topLeft = Offset(headLeft, headTop),
                    size = Size(headWidth, headHeight),
                    cornerRadius = visorCorner,
                    style = Stroke(width = minDim * 0.010f)
                )

                // Glass reflection arc
                val glarePath = Path().apply {
                    moveTo(headLeft + headWidth * 0.16f, headTop + headHeight * 0.14f)
                    quadraticTo(
                        bodyCenterX,
                        headTop + headHeight * 0.04f,
                        headLeft + headWidth * 0.84f,
                        headTop + headHeight * 0.14f
                    )
                }
                drawPath(
                    path = glarePath,
                    color = Color.White.copy(alpha = 0.08f),
                    style = Stroke(width = minDim * 0.018f, cap = StrokeCap.Round)
                )

                // Subtle OLED scanlines
                for (i in 1..6) {
                    val lineY = headTop + (headHeight * i / 7f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.018f),
                        start = Offset(headLeft + headWidth * 0.08f, lineY),
                        end = Offset(headLeft + headWidth * 0.92f, lineY),
                        strokeWidth = 1.2f
                    )
                }

                // Face geometry inside visor
                val eyeSpacing = headWidth * 0.23f
                val eyeY = headTop + headHeight * 0.44f
                val leftEyeX = bodyCenterX - eyeSpacing + gazeX * headWidth * 0.04f
                val rightEyeX = bodyCenterX + eyeSpacing + gazeX * headWidth * 0.04f
                val eyeRadius = headWidth * 0.095f

                // Blushing cheeks
                val showCheeks = isHappyPoke || mode == BuddyMode.BREAK || mode == BuddyMode.MUSIC || mode == BuddyMode.CHILL
                if (showCheeks) {
                    val cheekAlpha = if (isHappyPoke || mode == BuddyMode.BREAK) 0.45f else 0.20f
                    val cheekColor = if (mode == BuddyMode.BREAK) BuddyPeach else BuddyCoral
                    val cheekY = headTop + headHeight * 0.62f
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

                drawBuddyMouth(
                    mode = effectiveMode,
                    center = Offset(bodyCenterX + gazeX * headWidth * 0.02f, headTop + headHeight * 0.69f),
                    width = headWidth * 0.25f,
                    accent = accent,
                    isSpeaking = isSpeaking,
                    speakOpen = speakMouth,
                    phase = breathPhase
                )
            }

            // 6. Floating ambient action particles (music notes, code brackets, steam, sparks, poke hearts)
            drawFloatingActionParticles(
                mode = mode,
                centerX = bodyCenterX,
                headTop = headTop,
                torsoTop = torsoTop,
                minDim = minDim,
                accent = accent,
                phase = breathPhase,
                actionPhase = actionPhase,
                isHappyPoke = isHappyPoke
            )
        }
    }
}

private fun DrawScope.drawBuddyFeet(
    mode: BuddyMode,
    bodyCenterX: Float,
    torsoBottom: Float,
    minDim: Float,
    accent: Color,
    breathPhase: Float,
    actionPhase: Float,
    isHappyPoke: Boolean
) {
    val footW = minDim * 0.115f
    val footH = minDim * 0.068f
    val spacing = minDim * 0.092f

    val leftLift = when {
        isHappyPoke -> abs(sin(actionPhase * 2f)) * minDim * 0.03f
        mode == BuddyMode.MUSIC -> (sin(breathPhase).coerceAtLeast(0f)) * minDim * 0.034f
        mode == BuddyMode.ALERT -> abs(sin(breathPhase)) * minDim * 0.028f
        else -> 0f
    }
    val rightLift = when {
        isHappyPoke -> abs(cos(actionPhase * 2f)) * minDim * 0.03f
        mode == BuddyMode.MUSIC -> (-sin(breathPhase).coerceAtLeast(0f)) * minDim * 0.034f
        mode == BuddyMode.ALERT -> abs(sin(breathPhase)) * minDim * 0.028f
        mode == BuddyMode.CHILL -> (sin(actionPhase).coerceAtLeast(0f)) * minDim * 0.012f
        else -> 0f
    }

    val footBaseY = torsoBottom - minDim * 0.012f

    listOf(
        (bodyCenterX - spacing - footW / 2f) to leftLift,
        (bodyCenterX + spacing - footW / 2f) to rightLift
    ).forEach { (fx, lift) ->
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF2B354D), Color(0xFF171D2E)),
                startY = footBaseY - lift,
                endY = footBaseY + footH - lift
            ),
            topLeft = Offset(fx, footBaseY - lift),
            size = Size(footW, footH),
            cornerRadius = CornerRadius(footH * 0.55f, footH * 0.55f)
        )
        // Little glowing shoe stripe
        drawRoundRect(
            color = accent.copy(alpha = 0.65f),
            topLeft = Offset(fx + footW * 0.2f, footBaseY + footH * 0.68f - lift),
            size = Size(footW * 0.6f, footH * 0.16f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

private fun DrawScope.drawBuddyTorso(
    mode: BuddyMode,
    torsoLeft: Float,
    torsoTop: Float,
    torsoWidth: Float,
    torsoHeight: Float,
    minDim: Float,
    accent: Color,
    pulse: Float,
    actionPhase: Float
) {
    val corner = CornerRadius(minDim * 0.11f, minDim * 0.11f)

    // Rounded tactile shell
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF2C364E), Color(0xFF161C2C)),
            start = Offset(torsoLeft, torsoTop),
            end = Offset(torsoLeft + torsoWidth, torsoTop + torsoHeight)
        ),
        topLeft = Offset(torsoLeft, torsoTop),
        size = Size(torsoWidth, torsoHeight),
        cornerRadius = corner
    )

    // Subtle rim border
    drawRoundRect(
        color = accent.copy(alpha = 0.30f),
        topLeft = Offset(torsoLeft, torsoTop),
        size = Size(torsoWidth, torsoHeight),
        cornerRadius = corner,
        style = Stroke(width = minDim * 0.008f)
    )

    // Inner chest OLED badge
    val chestW = torsoWidth * 0.54f
    val chestH = torsoHeight * 0.44f
    val chestLeft = torsoLeft + (torsoWidth - chestW) / 2f
    val chestTop = torsoTop + torsoHeight * 0.27f

    drawRoundRect(
        color = ObsidianBase,
        topLeft = Offset(chestLeft, chestTop),
        size = Size(chestW, chestH),
        cornerRadius = CornerRadius(chestH * 0.42f, chestH * 0.42f)
    )

    when (mode) {
        BuddyMode.MUSIC -> {
            // Mini chest spectrum bars
            val bars = 4
            val bw = chestW * 0.13f
            val gap = chestW * 0.08f
            val totalW = bars * bw + (bars - 1) * gap
            val sx = chestLeft + (chestW - totalW) / 2f
            for (i in 0 until bars) {
                val h = chestH * (0.28f + abs(sin(actionPhase + i * 0.9f)) * 0.52f)
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(sx + i * (bw + gap), chestTop + chestH - h - chestH * 0.12f),
                    size = Size(bw, h),
                    cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                )
            }
        }

        BuddyMode.CODING -> {
            // Live loading/compiling progress bar on chest
            val fillFrac = (0.35f + 0.55f * ((sin(actionPhase * 0.5f) + 1f) / 2f))
            drawRoundRect(
                color = accent.copy(alpha = 0.22f),
                topLeft = Offset(chestLeft + chestW * 0.14f, chestTop + chestH * 0.38f),
                size = Size(chestW * 0.72f, chestH * 0.24f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(chestLeft + chestW * 0.14f, chestTop + chestH * 0.38f),
                size = Size(chestW * 0.72f * fillFrac, chestH * 0.24f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }

        else -> {
            // Glowing chest core dot + mini status dashes
            val cx = chestLeft + chestW / 2f
            val cy = chestTop + chestH / 2f
            drawCircle(
                color = accent.copy(alpha = 0.28f + pulse * 0.25f),
                radius = chestH * 0.34f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = accent,
                radius = chestH * 0.19f,
                center = Offset(cx, cy)
            )
        }
    }
}

private fun DrawScope.drawBuddyArmsAndProps(
    mode: BuddyMode,
    bodyCenterX: Float,
    torsoTop: Float,
    torsoWidth: Float,
    torsoHeight: Float,
    baseFloorY: Float,
    minDim: Float,
    accent: Color,
    breathPhase: Float,
    actionPhase: Float,
    pulse: Float,
    isHappyPoke: Boolean
) {
    val armStroke = minDim * 0.056f
    val handRadius = minDim * 0.036f
    val leftShoulder = Offset(bodyCenterX - torsoWidth * 0.48f, torsoTop + torsoHeight * 0.28f)
    val rightShoulder = Offset(bodyCenterX + torsoWidth * 0.48f, torsoTop + torsoHeight * 0.28f)

    if (isHappyPoke) {
        // Both arms thrown joyfully upward waving!
        val wave = sin(actionPhase * 2.5f) * minDim * 0.045f
        val leftHand = Offset(leftShoulder.x - minDim * 0.11f + wave, leftShoulder.y - minDim * 0.16f)
        val rightHand = Offset(rightShoulder.x + minDim * 0.11f - wave, rightShoulder.y - minDim * 0.16f)
        drawArticulatedArm(leftShoulder, leftHand, armStroke, handRadius, accent)
        drawArticulatedArm(rightShoulder, rightHand, armStroke, handRadius, accent)
        return
    }

    when (mode) {
        BuddyMode.CODING -> {
            // Holographic glowing mini desk keyboard right in front of Buddy!
            val kbW = minDim * 0.44f
            val kbH = minDim * 0.085f
            val kbLeft = bodyCenterX - kbW / 2f
            val kbTop = baseFloorY - minDim * 0.105f

            // Keyboard holographic glow base
            drawRoundRect(
                color = accent.copy(alpha = 0.20f),
                topLeft = Offset(kbLeft - 4f, kbTop - 4f),
                size = Size(kbW + 8f, kbH + 8f),
                cornerRadius = CornerRadius(minDim * 0.03f, minDim * 0.03f)
            )
            drawRoundRect(
                color = Color(0xFF151C2D),
                topLeft = Offset(kbLeft, kbTop),
                size = Size(kbW, kbH),
                cornerRadius = CornerRadius(minDim * 0.025f, minDim * 0.025f)
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.72f),
                topLeft = Offset(kbLeft, kbTop),
                size = Size(kbW, kbH),
                cornerRadius = CornerRadius(minDim * 0.025f, minDim * 0.025f),
                style = Stroke(width = minDim * 0.007f)
            )
            // Glowing keycaps lighting up as Buddy types!
            val keyCols = 6
            val keyW = kbW * 0.11f
            val keyGap = (kbW - keyCols * keyW) / (keyCols + 1)
            val activeKey = ((actionPhase / (2f * PI.toFloat())) * keyCols).toInt() % keyCols
            for (c in 0 until keyCols) {
                val kx = kbLeft + keyGap + c * (keyW + keyGap)
                val lit = c == activeKey || c == (activeKey + 3) % keyCols
                drawRoundRect(
                    color = if (lit) accent else accent.copy(alpha = 0.26f),
                    topLeft = Offset(kx, kbTop + kbH * 0.24f),
                    size = Size(keyW, kbH * 0.26f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.24f),
                    topLeft = Offset(kx, kbTop + kbH * 0.58f),
                    size = Size(keyW, kbH * 0.22f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }

            // Fast alternating typing hands!
            val leftTap = abs(sin(actionPhase)) * minDim * 0.042f
            val rightTap = abs(cos(actionPhase)) * minDim * 0.042f
            val leftHand = Offset(bodyCenterX - kbW * 0.24f, kbTop + minDim * 0.01f - leftTap)
            val rightHand = Offset(bodyCenterX + kbW * 0.24f, kbTop + minDim * 0.01f - rightTap)
            drawArticulatedArm(leftShoulder, leftHand, armStroke, handRadius, accent)
            drawArticulatedArm(rightShoulder, rightHand, armStroke, handRadius, accent)
        }

        BuddyMode.MUSIC -> {
            // Jamming dance arms pumping to the beat!
            val beat = sin(breathPhase)
            val leftHand = Offset(
                leftShoulder.x - minDim * 0.11f,
                leftShoulder.y - minDim * 0.09f - beat * minDim * 0.06f
            )
            val rightHand = Offset(
                rightShoulder.x + minDim * 0.11f,
                rightShoulder.y + minDim * 0.02f + beat * minDim * 0.06f
            )
            drawArticulatedArm(leftShoulder, leftHand, armStroke, handRadius, accent)
            drawArticulatedArm(rightShoulder, rightHand, armStroke, handRadius, accent)
        }

        BuddyMode.VIDEO -> {
            // Holding a cute striped popcorn bucket + munching motion!
            val bucketW = minDim * 0.135f
            val bucketH = minDim * 0.135f
            val bucketCenter = Offset(leftShoulder.x - minDim * 0.05f, torsoTop + torsoHeight * 0.64f)

            // Left arm cradling popcorn bucket
            drawArticulatedArm(leftShoulder, bucketCenter, armStroke, handRadius, accent)

            // Popcorn bucket trapezoid
            val bucketPath = Path().apply {
                moveTo(bucketCenter.x - bucketW * 0.55f, bucketCenter.y - bucketH * 0.35f)
                lineTo(bucketCenter.x + bucketW * 0.55f, bucketCenter.y - bucketH * 0.35f)
                lineTo(bucketCenter.x + bucketW * 0.42f, bucketCenter.y + bucketH * 0.55f)
                lineTo(bucketCenter.x - bucketW * 0.42f, bucketCenter.y + bucketH * 0.55f)
                close()
            }
            drawPath(bucketPath, color = BuddyCoral)
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(bucketCenter.x, bucketCenter.y - bucketH * 0.35f),
                end = Offset(bucketCenter.x, bucketCenter.y + bucketH * 0.55f),
                strokeWidth = bucketW * 0.16f
            )
            // Fluffy golden popcorn puffs on top
            val popY = bucketCenter.y - bucketH * 0.42f
            drawCircle(BuddyAmber, radius = bucketW * 0.22f, center = Offset(bucketCenter.x - bucketW * 0.24f, popY))
            drawCircle(Color(0xFFFFE08A), radius = bucketW * 0.24f, center = Offset(bucketCenter.x, popY - bucketH * 0.1f))
            drawCircle(BuddyAmber, radius = bucketW * 0.21f, center = Offset(bucketCenter.x + bucketW * 0.24f, popY))

            // Right hand moving smoothly from bucket up to mouth to munch popcorn!
            val munchT = ((sin(actionPhase) + 1f) / 2f)
            val rightHand = Offset(
                rightShoulder.x + minDim * (0.04f - munchT * 0.12f),
                rightShoulder.y + minDim * (0.08f - munchT * 0.15f)
            )
            drawArticulatedArm(rightShoulder, rightHand, armStroke, handRadius, accent)
            if (munchT > 0.35f) {
                drawCircle(Color(0xFFFFE08A), radius = minDim * 0.018f, center = Offset(rightHand.x - minDim * 0.02f, rightHand.y - minDim * 0.02f))
            }
        }

        BuddyMode.BREAK -> {
            // Left arm stretching overhead happily, right arm holding a warm steaming tea/coffee mug!
            val stretchWave = sin(actionPhase) * minDim * 0.025f
            val leftHand = Offset(
                leftShoulder.x - minDim * 0.08f,
                leftShoulder.y - minDim * 0.15f + stretchWave
            )
            drawArticulatedArm(leftShoulder, leftHand, armStroke, handRadius, accent)

            val sipLift = ((sin(actionPhase) + 1f) / 2f) * minDim * 0.045f
            val mugPos = Offset(
                rightShoulder.x + minDim * 0.095f,
                rightShoulder.y + minDim * 0.04f - sipLift
            )
            drawArticulatedArm(rightShoulder, mugPos, armStroke, handRadius, accent)

            // Cute glowing tea/coffee mug
            val mugW = minDim * 0.105f
            val mugH = minDim * 0.10f
            drawRoundRect(
                color = BuddyPeach,
                topLeft = Offset(mugPos.x - mugW / 2f, mugPos.y - mugH / 2f),
                size = Size(mugW, mugH),
                cornerRadius = CornerRadius(minDim * 0.022f, minDim * 0.022f)
            )
            // Mug handle
            drawCircle(
                color = BuddyPeach,
                radius = mugH * 0.28f,
                center = Offset(mugPos.x + mugW * 0.52f, mugPos.y),
                style = Stroke(width = minDim * 0.015f)
            )
            // Rising steam curls above mug
            for (s in 0..1) {
                val sx = mugPos.x - mugW * 0.18f + s * mugW * 0.36f
                val drift = sin(actionPhase + s * 1.5f) * minDim * 0.014f
                val steam = Path().apply {
                    moveTo(sx, mugPos.y - mugH * 0.62f)
                    quadraticTo(sx + drift, mugPos.y - mugH * 1.05f, sx - drift, mugPos.y - mugH * 1.45f)
                }
                drawPath(
                    path = steam,
                    color = Color.White.copy(alpha = 0.55f),
                    style = Stroke(width = minDim * 0.010f, cap = StrokeCap.Round)
                )
            }
        }

        BuddyMode.MEETING -> {
            // Holding a calm glowing tablet/clipboard & jotting notes
            val boardCenter = Offset(leftShoulder.x - minDim * 0.02f, torsoTop + torsoHeight * 0.56f)
            drawArticulatedArm(leftShoulder, boardCenter, armStroke, handRadius, accent)

            val bw = minDim * 0.13f
            val bh = minDim * 0.145f
            drawRoundRect(
                color = Color(0xFF1F273B),
                topLeft = Offset(boardCenter.x - bw / 2f, boardCenter.y - bh / 2f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(minDim * 0.02f, minDim * 0.02f)
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.7f),
                topLeft = Offset(boardCenter.x - bw / 2f, boardCenter.y - bh / 2f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(minDim * 0.02f, minDim * 0.02f),
                style = Stroke(width = minDim * 0.007f)
            )
            // Mini note lines on clipboard
            for (l in 0..2) {
                val ly = boardCenter.y - bh * 0.22f + l * bh * 0.22f
                drawLine(
                    color = accent.copy(alpha = 0.75f),
                    start = Offset(boardCenter.x - bw * 0.30f, ly),
                    end = Offset(boardCenter.x + bw * (0.28f - l * 0.08f), ly),
                    strokeWidth = minDim * 0.009f,
                    cap = StrokeCap.Round
                )
            }

            // Right hand gently writing/tapping notes
            val jot = sin(actionPhase) * minDim * 0.02f
            val rightHand = Offset(boardCenter.x + bw * 0.42f + jot, boardCenter.y + jot * 0.5f)
            drawArticulatedArm(rightShoulder, rightHand, armStroke, handRadius, accent)
        }

        BuddyMode.ALERT -> {
            // Excitedly waving both arms holding an incoming webhook beacon envelope!
            val shake = sin(actionPhase * 2f) * minDim * 0.032f
            val leftHand = Offset(leftShoulder.x - minDim * 0.11f, leftShoulder.y - minDim * 0.13f + shake)
            val rightHand = Offset(rightShoulder.x + minDim * 0.12f, rightShoulder.y - minDim * 0.14f - shake)
            drawArticulatedArm(leftShoulder, leftHand, armStroke, handRadius, accent)
            drawArticulatedArm(rightShoulder, rightHand, armStroke, handRadius, accent)

            // Glowing webhook envelope in right hand
            val ew = minDim * 0.12f
            val eh = minDim * 0.085f
            drawRoundRect(
                color = accent,
                topLeft = Offset(rightHand.x - ew / 2f, rightHand.y - eh - minDim * 0.015f),
                size = Size(ew, eh),
                cornerRadius = CornerRadius(minDim * 0.015f, minDim * 0.015f)
            )
            val flap = Path().apply {
                moveTo(rightHand.x - ew * 0.44f, rightHand.y - eh - minDim * 0.01f)
                lineTo(rightHand.x, rightHand.y - eh * 0.48f - minDim * 0.015f)
                lineTo(rightHand.x + ew * 0.44f, rightHand.y - eh - minDim * 0.01f)
            }
            drawPath(
                path = flap,
                color = ObsidianBase,
                style = Stroke(width = minDim * 0.010f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        BuddyMode.CHILL -> {
            // Relaxed left arm swaying, right arm doing a friendly cozy wave!
            val sway = sin(breathPhase) * minDim * 0.018f
            val leftHand = Offset(leftShoulder.x - minDim * 0.075f, leftShoulder.y + minDim * 0.12f + sway)
            val waveOsc = sin(actionPhase) * minDim * 0.042f
            val rightHand = Offset(
                rightShoulder.x + minDim * 0.115f + waveOsc * 0.6f,
                rightShoulder.y - minDim * 0.085f + waveOsc * 0.25f
            )
            drawArticulatedArm(leftShoulder, leftHand, armStroke, handRadius, accent)
            drawArticulatedArm(rightShoulder, rightHand, armStroke, handRadius, accent)
        }
    }
}

private fun DrawScope.drawArticulatedArm(
    shoulder: Offset,
    hand: Offset,
    strokeWidth: Float,
    handRadius: Float,
    accent: Color
) {
    val midX = (shoulder.x + hand.x) / 2f + (if (hand.x < shoulder.x) -strokeWidth * 0.4f else strokeWidth * 0.4f)
    val midY = (shoulder.y + hand.y) / 2f + strokeWidth * 0.35f
    val armPath = Path().apply {
        moveTo(shoulder.x, shoulder.y)
        quadraticTo(midX, midY, hand.x, hand.y)
    }
    drawPath(
        path = armPath,
        color = Color(0xFF28334B),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
    // Little mitten hand with phosphor tip
    drawCircle(color = Color(0xFF34415E), radius = handRadius, center = hand)
    drawCircle(color = accent.copy(alpha = 0.85f), radius = handRadius * 0.48f, center = hand)
}

private fun DrawScope.drawFloatingActionParticles(
    mode: BuddyMode,
    centerX: Float,
    headTop: Float,
    torsoTop: Float,
    minDim: Float,
    accent: Color,
    phase: Float,
    actionPhase: Float,
    isHappyPoke: Boolean
) {
    if (isHappyPoke) {
        // Joyful sparkle bursts around Buddy when poked!
        for (i in 0..3) {
            val angle = i * (PI.toFloat() / 2f) + actionPhase * 0.4f
            val r = minDim * 0.36f
            val sx = centerX + cos(angle) * r
            val sy = headTop + minDim * 0.18f + sin(angle) * r * 0.7f
            drawCircle(BuddyCoral.copy(alpha = 0.8f), radius = minDim * 0.016f, center = Offset(sx, sy))
            drawCircle(accent.copy(alpha = 0.7f), radius = minDim * 0.010f, center = Offset(sx + minDim * 0.03f, sy - minDim * 0.02f))
        }
        return
    }

    when (mode) {
        BuddyMode.MUSIC -> {
            // Two drifting musical notes
            for (i in 0..1) {
                val side = if (i == 0) -1f else 1f
                val rise = ((actionPhase + i * 2.5f) % (2f * PI.toFloat())) / (2f * PI.toFloat())
                val nx = centerX + side * minDim * (0.34f + sin(phase + i) * 0.03f)
                val ny = torsoTop - rise * minDim * 0.34f
                val alpha = (1f - rise).coerceIn(0f, 0.9f)
                drawCircle(accent.copy(alpha = alpha), radius = minDim * 0.018f, center = Offset(nx, ny))
                drawLine(
                    color = accent.copy(alpha = alpha),
                    start = Offset(nx + minDim * 0.015f, ny),
                    end = Offset(nx + minDim * 0.015f, ny - minDim * 0.055f),
                    strokeWidth = minDim * 0.010f,
                    cap = StrokeCap.Round
                )
            }
        }

        BuddyMode.CODING -> {
            // Subtle floating glowing code sparks rising above the keyboard
            for (i in 0..2) {
                val rise = ((actionPhase * 0.5f + i * 2.1f) % (2f * PI.toFloat())) / (2f * PI.toFloat())
                val x = centerX + (i - 1) * minDim * 0.16f
                val y = torsoTop + minDim * 0.24f - rise * minDim * 0.28f
                val alpha = (1f - rise).coerceIn(0f, 0.75f)
                drawRoundRect(
                    color = accent.copy(alpha = alpha),
                    topLeft = Offset(x - minDim * 0.018f, y),
                    size = Size(minDim * 0.036f, minDim * 0.010f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }

        BuddyMode.VIDEO -> {
            // Gentle twinkling cinema sparkles
            val sAlpha = 0.35f + 0.55f * abs(sin(phase))
            drawCircle(BuddyAmber.copy(alpha = sAlpha), radius = minDim * 0.013f, center = Offset(centerX - minDim * 0.36f, headTop + minDim * 0.1f))
            drawCircle(Color.White.copy(alpha = sAlpha * 0.8f), radius = minDim * 0.010f, center = Offset(centerX + minDim * 0.37f, headTop + minDim * 0.16f))
        }

        else -> Unit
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
    val sway = sin(phase) * minDim * 0.013f
    val stemStroke = minDim * 0.015f
    val leftBase = Offset(centerX - visorWidth * 0.30f, visorTop)
    val leftTip = Offset(centerX - visorWidth * 0.37f + sway, visorTop - minDim * 0.075f)
    val rightBase = Offset(centerX + visorWidth * 0.30f, visorTop)
    val rightTip = Offset(centerX + visorWidth * 0.37f - sway, visorTop - minDim * 0.075f)

    drawLine(Color(0xFF394661), leftBase, leftTip, strokeWidth = stemStroke, cap = StrokeCap.Round)
    drawLine(Color(0xFF394661), rightBase, rightTip, strokeWidth = stemStroke, cap = StrokeCap.Round)

    drawCircle(accent.copy(alpha = 0.32f), radius = minDim * 0.032f, center = leftTip)
    drawCircle(accent, radius = minDim * 0.017f, center = leftTip)
    drawCircle(accent.copy(alpha = 0.32f), radius = minDim * 0.032f, center = rightTip)
    drawCircle(accent, radius = minDim * 0.017f, center = rightTip)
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
    val cupWidth = visorWidth * 0.10f
    val cupHeight = visorHeight * 0.38f
    val cupY = visorTop + visorHeight * 0.31f + bobY
    drawRoundRect(
        color = accent,
        topLeft = Offset(centerX - visorWidth * 0.59f, cupY),
        size = Size(cupWidth, cupHeight),
        cornerRadius = CornerRadius(cupWidth * 0.5f, cupWidth * 0.5f)
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(centerX + visorWidth * 0.59f - cupWidth, cupY),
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
            drawOval(
                color = accent,
                topLeft = Offset(center.x - width * 0.22f, center.y - width * 0.16f),
                size = Size(width * 0.44f, width * 0.32f),
                style = Stroke(width = strokeW)
            )
        }

        else -> {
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
