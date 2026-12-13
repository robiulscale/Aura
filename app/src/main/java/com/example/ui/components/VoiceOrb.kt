package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AssistantStatus
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbElectricBlue
import com.example.ui.theme.OrbEmerald
import com.example.ui.theme.OrbMagenta
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SiriVoiceOrb(
    status: AssistantStatus,
    rmsNormalized: Float,
    partialTranscript: String,
    isDirectAiVoiceMode: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 128.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_transition")

    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.THINKING -> 2600
                    AssistantStatus.LISTENING -> 4200
                    AssistantStatus.SPEAKING -> 3800
                    AssistantStatus.IDLE -> 9500
                },
                easing = LinearEasing
            )
        ),
        label = "orb_rotation"
    )

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.LISTENING -> 1100
                    AssistantStatus.SPEAKING -> 950
                    AssistantStatus.THINKING -> 1400
                    AssistantStatus.IDLE -> 3200
                },
                easing = LinearEasing
            )
        ),
        label = "orb_wave_phase"
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breathe"
    )

    val animatedRms by animateFloatAsState(
        targetValue = when (status) {
            AssistantStatus.LISTENING -> rmsNormalized.coerceIn(0.15f, 1f)
            AssistantStatus.SPEAKING -> 0.58f
            AssistantStatus.THINKING -> 0.42f
            AssistantStatus.IDLE -> 0.08f
        },
        animationSpec = spring(stiffness = 380f),
        label = "orb_rms"
    )

    val primaryGlow by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.IDLE -> OrbCyan
            AssistantStatus.LISTENING -> OrbMagenta
            AssistantStatus.THINKING -> OrbViolet
            AssistantStatus.SPEAKING -> OrbEmerald
        },
        label = "orb_primary_glow"
    )

    val secondaryGlow by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.IDLE -> OrbViolet
            AssistantStatus.LISTENING -> OrbCyan
            AssistantStatus.THINKING -> OrbCyan
            AssistantStatus.SPEAKING -> OrbCyan
        },
        label = "orb_secondary_glow"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(orbSize)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = primaryGlow),
                    onClick = onClick
                )
                .testTag("voice_orb_button")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = (size.minDimension / 2f) * 0.62f
                val reactiveRadius = baseRadius * (breathe + animatedRms * 0.14f)

                // Outer ambient aura halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.34f + animatedRms * 0.25f),
                            secondaryGlow.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f,
                    center = center
                )

                // Expanding sonar rings when active
                if (status != AssistantStatus.IDLE) {
                    for (ringIdx in 0..1) {
                        val ringPhase = ((phase / (2f * PI.toFloat())) + ringIdx * 0.5f) % 1f
                        val ringRadius = reactiveRadius + ringPhase * (size.minDimension * 0.18f)
                        val ringAlpha = (1f - ringPhase) * (0.45f + animatedRms * 0.25f)
                        drawCircle(
                            color = if (ringIdx == 0) primaryGlow.copy(alpha = ringAlpha)
                            else secondaryGlow.copy(alpha = ringAlpha),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // Rotating iridescent plasma ring
                rotate(degrees = rotationAngle, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                primaryGlow,
                                OrbElectricBlue,
                                secondaryGlow,
                                OrbMagenta,
                                primaryGlow
                            ),
                            center = center
                        ),
                        radius = reactiveRadius,
                        center = center,
                        style = Stroke(width = (4.5f + animatedRms * 4f).dp.toPx())
                    )
                }

                // Translucent deep glass sphere core
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryGlow.copy(alpha = 0.42f),
                            OrbElectricBlue.copy(alpha = 0.28f),
                            Color(0xE6080D1C)
                        ),
                        center = Offset(center.x - reactiveRadius * 0.22f, center.y - reactiveRadius * 0.22f),
                        radius = reactiveRadius * 1.2f
                    ),
                    radius = reactiveRadius * 0.94f,
                    center = center
                )

                // Internal multi-harmonic Siri-like ribbons
                val waveCount = if (status == AssistantStatus.IDLE) 2 else 3
                val amplitude = reactiveRadius * (0.08f + animatedRms * 0.34f)
                for (w in 0 until waveCount) {
                    val waveColor = when (w) {
                        0 -> primaryGlow.copy(alpha = 0.85f)
                        1 -> secondaryGlow.copy(alpha = 0.72f)
                        else -> Color.White.copy(alpha = 0.55f)
                    }
                    val wavePath = Path()
                    val span = reactiveRadius * 1.44f
                    val startX = center.x - span / 2f
                    val steps = 36
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val x = startX + t * span
                        val envelope = sin(t * PI).toFloat()
                        val freq = 2.2f + w * 0.9f
                        val yOffset = sin(t * freq * PI.toFloat() + phase + w * 1.3f) *
                            amplitude * envelope
                        val y = center.y + yOffset
                        if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    drawPath(
                        path = wavePath,
                        color = waveColor,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Specular glass crescent highlight
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.32f),
                            Color.Transparent
                        ),
                        start = Offset(center.x - reactiveRadius * 0.6f, center.y - reactiveRadius * 0.75f),
                        end = Offset(center.x + reactiveRadius * 0.2f, center.y)
                    ),
                    radius = reactiveRadius * 0.86f,
                    center = center
                )
            }

            Icon(
                imageVector = when (status) {
                    AssistantStatus.LISTENING -> Icons.Rounded.Stop
                    AssistantStatus.SPEAKING -> Icons.Rounded.GraphicEq
                    AssistantStatus.THINKING -> Icons.Rounded.GraphicEq
                    AssistantStatus.IDLE -> Icons.Rounded.Mic
                },
                contentDescription = stringResource(R.string.cd_voice_orb),
                tint = TextPrimary.copy(alpha = 0.92f),
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        val caption = when {
            status == AssistantStatus.LISTENING && partialTranscript.isNotBlank() ->
                "“$partialTranscript”"
            status == AssistantStatus.LISTENING && isDirectAiVoiceMode ->
                "Recording AI Voice… Tap orb to send"
            status == AssistantStatus.LISTENING -> "Listening… Tap orb to stop"
            status == AssistantStatus.THINKING -> "Aura is thinking…"
            status == AssistantStatus.SPEAKING -> "Speaking… Tap orb to interrupt"
            isDirectAiVoiceMode -> "AI Voice Mode • Tap orb to record"
            else -> "Tap orb to speak in EN or বাংলা"
        }

        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = if (status == AssistantStatus.LISTENING && partialTranscript.isNotBlank()) {
                OrbCyan
            } else {
                TextSecondary
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
