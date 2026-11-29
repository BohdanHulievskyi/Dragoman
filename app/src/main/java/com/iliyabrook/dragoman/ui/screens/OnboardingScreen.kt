package com.iliyabrook.dragoman.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.ui.components.DragomanMark
import com.iliyabrook.dragoman.ui.components.LanguagePairCard
import com.iliyabrook.dragoman.ui.components.LanguagePickerSheet
import com.iliyabrook.dragoman.ui.components.PaperBackground
import com.iliyabrook.dragoman.ui.components.PickerMode
import com.iliyabrook.dragoman.ui.components.PrivacyChip
import com.iliyabrook.dragoman.ui.components.Wordmark
import com.iliyabrook.dragoman.ui.theme.Coral
import com.iliyabrook.dragoman.ui.theme.CoralSoft
import com.iliyabrook.dragoman.ui.theme.Mint
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import com.iliyabrook.dragoman.ui.utils.SamplePhrases

@Composable
fun OnboardingScreen(
    initialSource: String,
    initialTarget: String,
    onComplete: (source: String, target: String) -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var source by rememberSaveable { mutableStateOf(initialSource) }
    var target by rememberSaveable { mutableStateOf(initialTarget) }
    var picker by remember { mutableStateOf<PickerMode?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    PaperBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Wordmark()
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = { onComplete(source, target) },
                    enabled = page == 0
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    (slideInHorizontally(tween(420)) { it / 5 } + fadeIn(tween(300)))
                        .togetherWith(slideOutHorizontally(tween(300)) { -it / 6 } + fadeOut(tween(180)))
                },
                label = "onboardingPage",
                modifier = Modifier.weight(1f),
            ) { current ->
                if (current == 0) {
                    WelcomePage(
                        source = source,
                        target = target,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LanguagePage(
                        source = source,
                        target = target,
                        error = error,
                        onSourceClick = { picker = PickerMode.SOURCE },
                        onTargetClick = { picker = PickerMode.TARGET },
                        onSwap = {
                            if (LanguageCatalog.isSpeechReady(target)) {
                                val oldSource = source
                                source = target
                                target = oldSource
                                error = null
                            } else {
                                error = "voice"
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            PageDots(page = page)
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    if (page == 0) {
                        page = 1
                    } else {
                        if (source == target) {
                            error = "same"
                        } else {
                            onComplete(source, target)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Coral,
                    contentColor = androidx.compose.ui.graphics.Color.White,
                ),
            ) {
                Text(
                    text = stringResource(
                        if (page == 0) R.string.action_get_started
                        else R.string.onboarding_finish
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = stringResource(R.string.onboarding_privacy),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
            )
        }
    }

    when (picker) {
        PickerMode.SOURCE -> LanguagePickerSheet(
            mode = PickerMode.SOURCE,
            selectedCode = source,
            onSelect = {
                if (it == target) target = LanguageCatalog.alternateTarget(it, target)
                source = it
                error = null
            },
            onDismiss = { picker = null },
        )
        PickerMode.TARGET -> LanguagePickerSheet(
            mode = PickerMode.TARGET,
            selectedCode = target,
            onSelect = {
                if (it == source) {
                    source = LanguageCatalog.speechLanguages
                        .firstOrNull { lang -> lang.code != it }?.code ?: "en"
                }
                target = it
                error = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}

@Composable
private fun WelcomePage(
    source: String,
    target: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DragomanMark(
            modifier = Modifier.size(92.dp),
            animated = true,
        )
        Spacer(modifier = Modifier.height(26.dp))
        Text(
            text = stringResource(R.string.onboarding_title_1),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.onboarding_body_1),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(modifier = Modifier.height(26.dp))
        SampleCaption(source = source, target = target)
        Spacer(modifier = Modifier.height(18.dp))
        PrivacyChip()
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SampleCaption(source: String, target: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(Coral)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = stringResource(R.string.onboarding_sample_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Coral,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${LanguageCatalog.nativeName(source)} \u2192 ${
                        LanguageCatalog.nativeName(target)
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = SamplePhrases.inLanguage(source),
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = SamplePhrases.inLanguage(target),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun LanguagePage(
    source: String,
    target: String,
    error: String?,
    onSourceClick: () -> Unit,
    onTargetClick: () -> Unit,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 22.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_title_2),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_body_2),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(24.dp))
        LanguagePairCard(
            sourceCode = source,
            targetCode = target,
            onSourceClick = onSourceClick,
            onTargetClick = onTargetClick,
            onSwap = onSwap,
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    if (error == "same") R.string.language_same_error
                    else R.string.language_swap_unavailable
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Mint.copy(alpha = 0.08f))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Mint)
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = stringResource(R.string.onboarding_voice_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PageDots(page: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(2) { index ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(if (page == index) 24.dp else 8.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        if (page == index) Coral
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                    )
            )
        }
    }
}
