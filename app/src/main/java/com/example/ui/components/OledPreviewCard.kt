package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OledMoodBitmaps
import com.example.model.RobotCommand
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OledBezel
import com.example.ui.theme.OledPixelGlow
import com.example.ui.theme.OledPixelOff
import com.example.ui.theme.OledPixelOn
import com.example.ui.theme.OledScreenBg

@Composable
fun OledPreviewCard(
    command: RobotCommand?,
    isThinking: Boolean,
    onResend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "oled_animations")
    val shimmerRow by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "oled_thinking_scan"
    )
    val glowBreath by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "oled_glow_breath"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("oled_preview_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val badgeIcon = when (command) {
                        is RobotCommand.Mood -> Icons.Rounded.Mood
                        is RobotCommand.Draw -> Icons.Rounded.Brush
                        is RobotCommand.Text -> Icons.Rounded.TextFields
                        null -> Icons.Rounded.AutoAwesome
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "16×16 OLED Preview",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                isThinking -> "Qwen is drawing on OLED..."
                                command is RobotCommand.Mood -> "Expression: ${command.mood.displayName}"
                                command is RobotCommand.Draw -> {
                                    val litCount = command.grid.count { it == '1' }
                                    "Pixel Art • $litCount / 256 active pixels"
                                }
                                command is RobotCommand.Text -> "OLED Banner • \"${command.value}\""
                                else -> "128×64 Robot Face Mirror"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (command != null) {
                    IconButton(
                        onClick = onResend,
                        modifier = Modifier.testTag("resend_oled_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Resend command to Arduino OLED",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Hardware OLED Bezel Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(OledBezel, OledScreenBg)
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                OledPixelOn.copy(alpha = 0.45f),
                                OledPixelOff
                            )
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = command,
                    label = "oled_content_transition"
                ) { activeCommand ->
                    when (activeCommand) {
                        is RobotCommand.Text -> {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 260.dp)
                                    .aspectRatio(1.6f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OledScreenBg)
                                    .border(1.dp, OledPixelOff, RoundedCornerShape(10.dp))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activeCommand.value.uppercase(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    letterSpacing = 2.sp,
                                    color = OledPixelGlow,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }

                        else -> {
                            val grid = when (activeCommand) {
                                is RobotCommand.Draw -> activeCommand.grid
                                is RobotCommand.Mood -> OledMoodBitmaps.gridForMood(activeCommand.mood)
                                null -> OledMoodBitmaps.gridForMood(null)
                                is RobotCommand.Text -> ""
                            }

                            PixelMatrix16x16(
                                grid = grid,
                                isThinking = isThinking,
                                scanRow = shimmerRow,
                                glowAlpha = glowBreath,
                                modifier = Modifier
                                    .widthIn(max = 228.dp)
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .testTag("oled_pixel_matrix")
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RES: 16×16 MATRIX -> 128×64 OLED",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = when {
                        isThinking -> "THINKING..."
                        command is RobotCommand.Mood -> "MODE: MOOD"
                        command is RobotCommand.Draw -> "MODE: DRAW"
                        command is RobotCommand.Text -> "MODE: TEXT"
                        else -> "IDLE"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PixelMatrix16x16(
    grid: String,
    isThinking: Boolean,
    scanRow: Float,
    glowAlpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cells = 16
        val gap = size.minDimension * 0.012f
        val totalGap = gap * (cells - 1)
        val cellSize = (size.minDimension - totalGap) / cells
        val corner = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)

        for (row in 0 until cells) {
            val scanProximity = if (isThinking) {
                (1f - kotlin.math.abs(row - scanRow) / 2.5f).coerceIn(0f, 1f)
            } else {
                0f
            }

            for (col in 0 until cells) {
                val index = row * cells + col
                val isOn = index < grid.length && grid[index] == '1'
                val x = col * (cellSize + gap)
                val y = row * (cellSize + gap)

                if (isOn) {
                    drawRoundRect(
                        color = OledPixelOn.copy(alpha = glowAlpha),
                        topLeft = Offset(x - gap * 0.4f, y - gap * 0.4f),
                        size = Size(cellSize + gap * 0.8f, cellSize + gap * 0.8f),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = OledPixelGlow,
                        topLeft = Offset(x, y),
                        size = Size(cellSize, cellSize),
                        cornerRadius = corner
                    )
                } else {
                    val scanTint = if (scanProximity > 0f) {
                        OledPixelOn.copy(alpha = 0.25f * scanProximity)
                    } else {
                        OledPixelOff
                    }
                    drawRoundRect(
                        color = scanTint,
                        topLeft = Offset(x, y),
                        size = Size(cellSize, cellSize),
                        cornerRadius = corner
                    )
                }
            }
        }
    }
}
