package com.iliyabrook.dragoman.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.iliyabrook.dragoman.ui.theme.Coral
import com.iliyabrook.dragoman.ui.theme.CoralSoft
import com.iliyabrook.dragoman.ui.theme.Ink
import com.iliyabrook.dragoman.ui.theme.Mint
import kotlin.math.sin

/**
 * The one button that matters: a listening ear. Its rings breathe with the
 * actual microphone level, so the app feels alive without a waveform graph.
 */
@Composable
fun ListenOrb(
    isRunning: Boolean,
    isStarting: Boolean,
    audioLevel: Float,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(140),
        label = "orbScale",
    )
    val level by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = tween(120),
        label = "audioLevel",
    )
    val pulse = rememberInfiniteTransition(label = "orbPulse")
    val breath by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400),
            repeatMode = RepeatMode.Restart,
        ),
        label = "breath",
    )

    Box(
        modifier = modifier
            .size(148.dp)
            .scale(scale)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !isStarting,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val base = size.minDimension / 2
            val active = isRunning && !isStarting

            // Outer rings, gently alive while listening.
            for (i in 1..3) {
                val t = ((breath + i * 0.21f) % 1f)
                val radius = base * (0.68f + i * 0.10f) + (if (active) t * base * 0.10f else 0f)
                val alpha = if (active) (1f - t) * 0.22f else 0.06f * (4 - i)
                drawCircle(
                    color = Coral.copy(alpha = alpha),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }

            // A second ring that reacts to actual speech.
            if (active) {
                val r = base * (0.62f + level * 0.24f)
                drawCircle(
                    color = Mint.copy(alpha = 0.25f + level * 0.25f),
                    radius = r,
                    center = center,
                    style = Stroke(width = (1.5 + level * 2.2).dp.toPx()),
                )
            }

            // The warm body of the orb.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (active) Color(0xFFFF8A65) else Coral,
                        if (active) Coral else Color(0xFFC94320),
                    ),
                    center = Offset(center.x - base * 0.18f, center.y - base * 0.24f),
                    radius = base * 0.72f,
                ),
                radius = base * 0.62f,
                center = center,
            )

            // A small engraved highlight keeps it from looking like a flat FAB.
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = base * 0.48f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        when {
            isStarting -> CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                color = Color.White,
                strokeWidth = 2.5.dp,
            )
            isRunning -> Icon(
                imageVector = Icons.Default.Stop,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp),
            )
            else -> Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}
