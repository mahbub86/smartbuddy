package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoTertiary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OledBezel
import com.example.ui.theme.OledPixelGlow
import com.example.ui.theme.OledPixelOff
import com.example.ui.theme.OledScreenBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnimatedSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val plugProgress = remember { Animatable(0f) }
    val pulseProgress = remember { Animatable(0f) }
    val wakeProgress = remember { Animatable(0f) }
    val bounceScale = remember { Animatable(0.88f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ambient")
    val ambientShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_shift"
    )

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        plugProgress.snapTo(0f)
        pulseProgress.snapTo(0f)
        wakeProgress.snapTo(0f)
        bounceScale.snapTo(0.88f)

        launch {
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        delay(280)
        // Slide plug-in cable smoothly into the robot's side power port
        plugProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
        // Send bright electric energy surge along the connected cable
        pulseProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
        )
        // Power on robot OLED eyes & cheerful smile
        wakeProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        delay(1050)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(420)) + scaleOut(targetScale = 1.05f, animationSpec = tween(420)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CobaltContainer,
                            CyanContainer.copy(alpha = 0.7f),
                            Color.White
                        )
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinished
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
                .testTag("animated_splash_screen"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(300.dp)
                        .testTag("splash_robot_cable_canvas")
                ) {
                    val w = size.width
                    val h = size.height
                    val centerX = w * 0.58f
                    val centerY = h * 0.46f

                    // Glowing radial energy backdrop behind robot
                    val haloRadius = w * (0.36f + ambientShift * 0.05f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                CobaltPrimary.copy(alpha = 0.22f + wakeProgress.value * 0.16f),
                                CyanSecondary.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(centerX, centerY),
                            radius = haloRadius * 1.45f
                        ),
                        radius = haloRadius * 1.45f,
                        center = Offset(centerX, centerY)
                    )

                    val headW = w * 0.48f * bounceScale.value
                    val headH = h * 0.40f * bounceScale.value
                    val headLeft = centerX - headW / 2f
                    val headTop = centerY - headH / 2f

                    // Robot Antenna
                    val antennaBase = Offset(centerX, headTop)
                    val antennaTop = Offset(centerX, headTop - h * 0.095f)
                    drawLine(
                        brush = Brush.verticalGradient(listOf(CyanSecondary, CobaltPrimary)),
                        start = antennaTop,
                        end = antennaBase,
                        strokeWidth = w * 0.026f,
                        cap = StrokeCap.Round
                    )
                    if (wakeProgress.value > 0.25f) {
                        drawCircle(
                            color = OledPixelGlow.copy(alpha = 0.35f * wakeProgress.value),
                            radius = w * 0.068f,
                            center = antennaTop
                        )
                    }
                    drawCircle(
                        color = if (wakeProgress.value > 0.25f) OledPixelGlow else CobaltPrimary.copy(alpha = 0.5f),
                        radius = w * (0.034f + wakeProgress.value * 0.008f),
                        center = antennaTop
                    )

                    // Side Power Socket on Robot's Left Edge
                    val socketX = headLeft - w * 0.040f
                    val socketY = centerY + headH * 0.08f
                    val socketW = w * 0.048f
                    val socketH = h * 0.11f
                    drawRoundRect(
                        color = Color(0xFF1E293B),
                        topLeft = Offset(socketX, socketY - socketH / 2f),
                        size = Size(socketW, socketH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )

                    // Animated Plug-In Cable sliding in to connect to socket
                    val cableTravelOffset = (1f - plugProgress.value) * (w * 0.25f)
                    val plugTipX = socketX - cableTravelOffset
                    val plugBodyW = w * 0.115f
                    val plugBodyH = h * 0.092f
                    val plugLeft = plugTipX - plugBodyW

                    // Curved power cable path from bottom-left into plug body
                    val cablePath = Path().apply {
                        moveTo(w * 0.03f, h * 0.90f)
                        cubicTo(
                            w * 0.05f, h * 0.66f,
                            plugLeft - w * 0.11f, socketY + h * 0.16f,
                            plugLeft + 4f, socketY
                        )
                    }

                    // Base cable stroke
                    drawPath(
                        path = cablePath,
                        color = Color(0xFF1E293B),
                        style = Stroke(
                            width = w * 0.032f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Glowing electric surge along the cable after plug connects
                    if (plugProgress.value > 0.90f && pulseProgress.value > 0f) {
                        val measure = PathMeasure()
                        measure.setPath(cablePath, false)
                        val totalLen = measure.length
                        val segmentStart = ((pulseProgress.value - 0.38f).coerceAtLeast(0f)) * totalLen
                        val segmentEnd = (pulseProgress.value * totalLen).coerceAtMost(totalLen)
                        val pulseSegment = Path()
                        if (segmentEnd > segmentStart) {
                            measure.getSegment(segmentStart, segmentEnd, pulseSegment, true)
                            drawPath(
                                path = pulseSegment,
                                brush = Brush.linearGradient(
                                    colors = listOf(CobaltPrimary, OledPixelGlow, EmeraldSuccess)
                                ),
                                style = Stroke(
                                    width = w * 0.036f,
                                    cap = StrokeCap.Round
                                )
                            )
                        }
                    }

                    // Metal Plug Prongs
                    val prongLen = w * 0.036f
                    val prongGap = plugBodyH * 0.26f
                    drawLine(
                        color = Color(0xFF94A3B8),
                        start = Offset(plugTipX, socketY - prongGap),
                        end = Offset(plugTipX + prongLen, socketY - prongGap),
                        strokeWidth = w * 0.016f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF94A3B8),
                        start = Offset(plugTipX, socketY + prongGap),
                        end = Offset(plugTipX + prongLen, socketY + prongGap),
                        strokeWidth = w * 0.016f,
                        cap = StrokeCap.Round
                    )

                    // Plug Connector Housing
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(CobaltPrimary, IndigoTertiary, CyanSecondary),
                            start = Offset(plugLeft, socketY - plugBodyH / 2f),
                            end = Offset(plugTipX, socketY + plugBodyH / 2f)
                        ),
                        topLeft = Offset(plugLeft, socketY - plugBodyH / 2f),
                        size = Size(plugBodyW, plugBodyH),
                        cornerRadius = CornerRadius(16f, 16f)
                    )

                    // Connection Spark Ring when plug clicks in
                    if (plugProgress.value > 0.92f && pulseProgress.value < 0.90f) {
                        val sparkAlpha = (1f - pulseProgress.value).coerceIn(0f, 1f)
                        val sparkRadius = w * (0.04f + pulseProgress.value * 0.11f)
                        drawCircle(
                            color = OledPixelGlow.copy(alpha = sparkAlpha * 0.85f),
                            radius = sparkRadius,
                            center = Offset(socketX, socketY),
                            style = Stroke(width = 5f)
                        )
                    }

                    // Robot Head Chassis (Crisp White + Vibrant Cobalt-Cyan Gradient Rim)
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(headLeft, headTop),
                        size = Size(headW, headH),
                        cornerRadius = CornerRadius(w * 0.095f, w * 0.095f)
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(CobaltPrimary, IndigoTertiary, CyanSecondary)
                        ),
                        topLeft = Offset(headLeft, headTop),
                        size = Size(headW, headH),
                        cornerRadius = CornerRadius(w * 0.095f, w * 0.095f),
                        style = Stroke(width = w * 0.024f)
                    )

                    // Robot Inner OLED Visor
                    val visorPad = headW * 0.11f
                    val visorLeft = headLeft + visorPad
                    val visorTop = headTop + headH * 0.17f
                    val visorW = headW - visorPad * 2f
                    val visorH = headH * 0.66f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(OledBezel, OledScreenBg)),
                        topLeft = Offset(visorLeft, visorTop),
                        size = Size(visorW, visorH),
                        cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
                    )

                    // Visor Eyes & Smile
                    val eyeY = visorTop + visorH * 0.42f
                    val leftEyeX = visorLeft + visorW * 0.30f
                    val rightEyeX = visorLeft + visorW * 0.70f
                    val eyeRadius = visorW * 0.105f

                    if (wakeProgress.value < 0.15f) {
                        val dashHalf = visorW * 0.085f
                        drawLine(
                            color = OledPixelOff,
                            start = Offset(leftEyeX - dashHalf, eyeY),
                            end = Offset(leftEyeX + dashHalf, eyeY),
                            strokeWidth = w * 0.018f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = OledPixelOff,
                            start = Offset(rightEyeX - dashHalf, eyeY),
                            end = Offset(rightEyeX + dashHalf, eyeY),
                            strokeWidth = w * 0.018f,
                            cap = StrokeCap.Round
                        )
                    } else {
                        val glowAlpha = wakeProgress.value.coerceIn(0f, 1f)
                        drawCircle(
                            color = OledPixelGlow.copy(alpha = 0.32f * glowAlpha),
                            radius = eyeRadius * 1.75f,
                            center = Offset(leftEyeX, eyeY)
                        )
                        drawCircle(
                            color = OledPixelGlow.copy(alpha = 0.32f * glowAlpha),
                            radius = eyeRadius * 1.75f,
                            center = Offset(rightEyeX, eyeY)
                        )
                        drawCircle(
                            color = OledPixelGlow.copy(alpha = glowAlpha),
                            radius = eyeRadius * (0.6f + 0.4f * glowAlpha),
                            center = Offset(leftEyeX, eyeY)
                        )
                        drawCircle(
                            color = OledPixelGlow.copy(alpha = glowAlpha),
                            radius = eyeRadius * (0.6f + 0.4f * glowAlpha),
                            center = Offset(rightEyeX, eyeY)
                        )

                        val smilePath = Path().apply {
                            moveTo(visorLeft + visorW * 0.32f, visorTop + visorH * 0.68f)
                            quadraticTo(
                                visorLeft + visorW * 0.50f,
                                visorTop + visorH * (0.68f + 0.17f * glowAlpha),
                                visorLeft + visorW * 0.68f,
                                visorTop + visorH * 0.68f
                            )
                        }
                        drawPath(
                            path = smilePath,
                            color = OledPixelGlow.copy(alpha = glowAlpha),
                            style = Stroke(width = w * 0.020f, cap = StrokeCap.Round)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Smart Buddy AI",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                val statusText = when {
                    plugProgress.value < 0.92f -> "PLUGGING IN POWER CABLE..."
                    pulseProgress.value < 0.92f -> "SURGING OLED BRAIN..."
                    else -> "BUDDY ONLINE • TAP TO CONTINUE"
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (wakeProgress.value > 0.5f) {
                        EmeraldContainer
                    } else {
                        CobaltContainer
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = if (wakeProgress.value > 0.5f) EmeraldSuccess else CobaltPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = statusText,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = if (wakeProgress.value > 0.5f) {
                                EmeraldSuccess
                            } else {
                                CobaltPrimary
                            }
                        )
                    }
                }
            }
        }
    }
}
