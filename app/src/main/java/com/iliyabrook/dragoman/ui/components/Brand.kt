package com.iliyabrook.dragoman.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.ui.theme.Coral
import com.iliyabrook.dragoman.ui.theme.Mint

/**
 * The Dragoman mark: a voice leaving a small dot and becoming a listening
 * curve. It reads at 24 px and scales to the splash screen.
 */
@Composable
fun DragomanMark(
    modifier: Modifier = Modifier,
    dotColor: Color = Coral,
    arcColor: Color = MaterialTheme.colorScheme.onBackground,
    animated: Boolean = false,
) {
    val transition = rememberInfiniteTransition(label = "mark")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    val pulse = if (animated) 0.92f + 0.08f * kotlin.math.sin(phase * Math.PI * 2).toFloat() else 1f

    Canvas(modifier = modifier) {
        val c = Offset(size.width * 0.28f, size.height * 0.5f)
        val unit = size.minDimension
        drawCircle(
            color = dotColor,
            radius = unit * 0.065f * pulse,
            center = c,
        )
        val stroke = unit * 0.052f
        for (i in 1..3) {
            val radius = unit * (0.16f + i * 0.13f)
            drawArc(
                color = if (i == 3) dotColor.copy(alpha = 0.55f) else arcColor.copy(alpha = 0.9f),
                startAngle = -52f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(c.x - radius, c.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun Wordmark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(
        text = "DRAGOMAN",
        modifier = modifier,
        color = color,
        style = style.copy(
            fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 3.2.sp,
        ),
        maxLines = 1,
    )
}

@Composable
fun PaperBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val bg = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface
    val glow = Coral.copy(alpha = 0.07f)
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(surface, bg, bg),
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.06f),
                        radius = size.width * 0.75f,
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width * 0.88f, size.height * 0.06f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Mint.copy(alpha = 0.035f), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.92f),
                        radius = size.width * 0.6f,
                    ),
                    radius = size.width * 0.6f,
                    center = Offset(size.width * 0.1f, size.height * 0.92f),
                )
            },
    ) {
        content()
    }
}

@Composable
fun PrivacyChip(
    modifier: Modifier = Modifier,
    text: String = androidx.compose.ui.res.stringResource(R.string.main_private_chip),
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(Mint)
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
