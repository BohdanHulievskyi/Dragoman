package com.iliyabrook.dragoman.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.data.AppSettings
import com.iliyabrook.dragoman.data.TranscriptSegment
import com.iliyabrook.dragoman.data.TranslationState
import com.iliyabrook.dragoman.ui.theme.Coral
import com.iliyabrook.dragoman.ui.theme.Mint
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
fun TranscriptStage(
    state: TranslationState,
    settings: AppSettings,
    onSpeak: (String) -> Unit,
    onCopy: (String) -> Unit,
    onSharePostcard: (TranscriptSegment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val segments = state.segments
    val hasContent = segments.isNotEmpty() || (state.isRunning && state.partialText.isNotBlank())

    LaunchedEffect(segments.size, state.partialText) {
        if (segments.isNotEmpty() || state.partialText.isNotBlank()) {
            delay(70)
            val target = max(0, listState.layoutInfo.totalItemsCount - 1)
            if (target >= 0) listState.animateScrollToItem(target)
        }
    }

    if (!hasContent) {
        EmptyStage(modifier = modifier)
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(22.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    top = 26.dp,
                    bottom = 14.dp,
                ),
            ) {
                items(segments, key = { it.id }) { segment ->
                    val latest = segment.id == segments.lastOrNull()?.id
                    SegmentBlock(
                        segment = segment,
                        isLatest = latest,
                        settings = settings,
                        onSpeak = onSpeak,
                        onCopy = onCopy,
                        onSharePostcard = onSharePostcard,
                        modifier = Modifier.animateItem(),
                    )
                }
                if (state.isRunning && state.partialText.isNotBlank()) {
                    item(key = "partial") {
                        PartialLine(text = state.partialText)
                    }
                }
            }

            // Fade the oldest visible line into the header instead of clipping
            // it with a hard edge.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.background.copy(alpha = 0f),
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun EmptyStage(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DragomanMark(
            modifier = Modifier.size(108.dp),
            animated = true,
        )
        Spacer(modifier = Modifier.height(26.dp))
        Text(
            text = stringResource(R.string.main_empty_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.main_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 28.dp),
        )
        Spacer(modifier = Modifier.height(18.dp))
        PrivacyChip()
    }
}

@Composable
private fun SegmentBlock(
    segment: TranscriptSegment,
    isLatest: Boolean,
    settings: AppSettings,
    onSpeak: (String) -> Unit,
    onCopy: (String) -> Unit,
    onSharePostcard: (TranscriptSegment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val scale = settings.textScale
    val translationStyle = if (isLatest) {
        MaterialTheme.typography.headlineLarge.copy(
            fontSize = (MaterialTheme.typography.headlineLarge.fontSize.value * scale).sp,
            lineHeight = (MaterialTheme.typography.headlineLarge.lineHeight.value * scale).sp,
        )
    } else {
        MaterialTheme.typography.titleLarge.copy(
            fontSize = (MaterialTheme.typography.titleLarge.fontSize.value * scale).sp,
            lineHeight = (MaterialTheme.typography.titleLarge.lineHeight.value * scale).sp,
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (isLatest) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(Coral)
                )
            }
            Text(
                text = timeFormat.format(Date(segment.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Text(
                text = LanguageCatalog.nativeName(segment.sourceLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
            if (segment.isTyped) {
                Text(
                    text = stringResource(R.string.main_typed).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        if (settings.showOriginalText) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = segment.original,
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = if (isLatest) 0.92f else 0.62f
                ),
                maxLines = if (isLatest) 4 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(7.dp))

        when {
            segment.translated != null -> {
                SelectionContainer {
                    Text(
                        text = segment.translated,
                        style = translationStyle,
                        color = MaterialTheme.colorScheme.onBackground.copy(
                            alpha = if (isLatest) 1f else 0.62f
                        ),
                        fontWeight = if (isLatest) FontWeight.Medium else FontWeight.Normal,
                    )
                }
            }
            segment.failed -> {
                Text(
                    text = stringResource(R.string.main_translation_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            else -> {
                TranslatingLine()
            }
        }

        if (isLatest && segment.translated != null) {
            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { onSpeak(segment.translated) }) {
                    Icon(
                        Icons.Default.VolumeUp,
                        contentDescription = stringResource(R.string.action_speak),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = { onCopy(segment.translated) }) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = { onSharePostcard(segment) }) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = stringResource(R.string.postcard_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TranslatingLine() {
    val transition = rememberInfiniteTransition(label = "translating")
    val alpha by transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "alpha",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(Coral.copy(alpha = alpha))
        )
        Text(
            text = stringResource(R.string.main_translating),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
        )
    }
}

@Composable
private fun PartialLine(text: String) {
    val transition = rememberInfiniteTransition(label = "caret")
    val caret by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(620),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "caret",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f, fill = false),
        )
        Box(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .width(2.dp)
                .height(17.dp)
                .background(Coral.copy(alpha = 0.25f + caret * 0.75f))
        )
    }
}

@Composable
fun LiveWaveform(
    level: Float,
    active: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Coral,
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )
    Canvas(modifier = modifier) {
        val count = 18
        val gap = size.width / (count * 2f)
        val barWidth = gap * 0.9f
        val centerY = size.height / 2f
        for (i in 0 until count) {
            val shape = sin((phase + i * 0.55f).toDouble()).toFloat()
            val energy = if (active) {
                (0.16f + level * 0.84f) * (0.45f + 0.55f * kotlin.math.abs(shape))
            } else {
                0.12f + 0.06f * kotlin.math.abs(shape)
            }
            val h = max(2f, min(size.height, size.height * energy))
            drawRoundRect(
                color = color.copy(alpha = if (active) 0.9f else 0.28f),
                topLeft = Offset(i * gap * 2f, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun ListeningStatus(
    state: TranslationState,
    audioLevel: Float,
    modifier: Modifier = Modifier,
) {
    val startedAt = state.startedAt
    val elapsed by androidx.compose.runtime.produceState(
        initialValue = 0L,
        key1 = startedAt,
    ) {
        if (startedAt == null) {
            value = 0L
            return@produceState
        }
        while (true) {
            value = System.currentTimeMillis() - startedAt
            delay(1000)
        }
    }
    AnimatedVisibility(
        visible = state.isRunning,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiveWaveform(
                level = audioLevel,
                active = !state.isPaused,
                modifier = Modifier
                    .width(72.dp)
                    .height(22.dp),
            )
            Text(
                text = stringResource(
                    if (state.isPaused) R.string.main_paused else R.string.main_listening
                ).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (state.isPaused) MaterialTheme.colorScheme.onSurfaceVariant else Mint,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = formatElapsed(elapsed),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
        }
    }
}

private fun formatElapsed(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val minutes = total / 60
    val seconds = total % 60
    return "%02d:%02d".format(minutes, seconds)
}
