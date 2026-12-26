package com.example.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import com.example.R
import com.example.data.VoicePhase
import kotlin.math.sin

@Composable
fun VoiceOrb(
    phase: VoicePhase,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 156.dp,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceVariant
    val bg = MaterialTheme.colorScheme.background

    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb_transition")

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (phase == VoicePhase.IDLE) 2800 else 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoicePhase.THINKING -> 2200
                    VoicePhase.LISTENING -> 5000
                    VoicePhase.SPEAKING -> 3800
                    VoicePhase.IDLE -> 16000
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rotation",
    )

    val smoothedRms by animateFloatAsState(
        targetValue = if (phase == VoicePhase.LISTENING) rmsLevel else if (phase == VoicePhase.SPEAKING) (0.35f + 0.35f * sin(breathe * Math.PI).toFloat()) else 0f,
        animationSpec = spring(stiffness = 220f),
        label = "rms",
    )

    val activeAccent = when (phase) {
        VoicePhase.LISTENING -> primary
        VoicePhase.THINKING -> secondary
        VoicePhase.SPEAKING -> tertiary
        VoicePhase.IDLE -> primary
    }

    val contentDesc = when (phase) {
        VoicePhase.LISTENING -> stringResource(R.string.cd_mic_stop)
        VoicePhase.SPEAKING -> stringResource(R.string.cd_stop_speaking)
        VoicePhase.THINKING -> stringResource(R.string.status_thinking)
        VoicePhase.IDLE -> stringResource(R.string.cd_mic_start)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(orbSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = activeAccent),
                onClickLabel = contentDesc,
                onClick = onClick,
            )
            .testTag("voice_orb_button"),
    ) {
        Canvas(modifier = Modifier.size(orbSize)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val minDim = size.minDimension
            val coreRadius = minDim * (0.29f + breathe * 0.025f + smoothedRms * 0.055f)

            // Outer ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = 0.28f + smoothedRms * 0.22f),
                        activeAccent.copy(alpha = 0.06f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = minDim * 0.50f,
                ),
                radius = minDim * 0.50f,
                center = center,
            )

            // Outer breathing wave ring
            val outerRingRadius = minDim * (0.41f + breathe * 0.03f + smoothedRms * 0.05f)
            drawCircle(
                color = activeAccent.copy(alpha = if (phase == VoicePhase.IDLE) 0.18f else 0.36f),
                radius = outerRingRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Rotating acoustic arcs
            val arcSize = Size(outerRingRadius * 1.82f, outerRingRadius * 1.82f)
            val arcTopLeft = Offset(center.x - arcSize.width / 2f, center.y - arcSize.height / 2f)
            drawArc(
                color = activeAccent.copy(alpha = 0.78f),
                startAngle = rotation,
                sweepAngle = if (phase == VoicePhase.THINKING) 110f else 82f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = secondary.copy(alpha = if (phase == VoicePhase.IDLE) 0.28f else 0.65f),
                startAngle = rotation + 185f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )

            // Core glowing orb disc
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = 0.96f),
                        if (phase == VoicePhase.THINKING) secondary.copy(alpha = 0.85f) else surfaceHigh,
                    ),
                    start = Offset(center.x - coreRadius, center.y - coreRadius),
                    end = Offset(center.x + coreRadius, center.y + coreRadius),
                ),
                radius = coreRadius,
                center = center,
            )

            // Inner subtle depth rim
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = coreRadius * 0.96f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        val icon = when (phase) {
            VoicePhase.IDLE -> Icons.Rounded.Mic
            VoicePhase.LISTENING -> Icons.Rounded.GraphicEq
            VoicePhase.THINKING -> Icons.Rounded.GraphicEq
            VoicePhase.SPEAKING -> Icons.Rounded.VolumeUp
        }
        val iconTint = if (phase == VoicePhase.IDLE) bg else bg

        Icon(
            imageVector = if (phase == VoicePhase.LISTENING) Icons.Rounded.Stop else icon,
            contentDescription = contentDesc,
            tint = iconTint,
            modifier = Modifier.size(34.dp),
        )
    }
}
