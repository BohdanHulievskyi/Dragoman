package com.iliyabrook.dragoman

import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.iliyabrook.dragoman.ui.components.DragomanMark
import com.iliyabrook.dragoman.ui.components.PaperBackground
import com.iliyabrook.dragoman.ui.components.Wordmark
import com.iliyabrook.dragoman.data.TranslationUiState
import com.iliyabrook.dragoman.overlay.SubtitleOverlayController
import com.iliyabrook.dragoman.ui.screens.LicensesScreen
import com.iliyabrook.dragoman.ui.screens.MainScreen
import com.iliyabrook.dragoman.ui.screens.OnboardingScreen
import com.iliyabrook.dragoman.ui.screens.PrivacyScreen
import com.iliyabrook.dragoman.ui.screens.SettingsScreen
import com.iliyabrook.dragoman.ui.theme.DragomanTheme
import com.iliyabrook.dragoman.ui.viewmodel.MainViewModel
import com.iliyabrook.dragoman.ui.viewmodel.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()

    @Inject lateinit var demoState: TranslationUiState
    @Inject lateinit var demoOverlay: SubtitleOverlayController

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition {
            settingsViewModel.settings.value == null
        }
        enableEdgeToEdge()

        if (BuildConfig.DEBUG) {
            when (intent.getStringExtra("demo")) {
                "seed" -> seedDemo()
                "overlay" -> {
                    seedDemo()
                    window.decorView.post {
                        if (Settings.canDrawOverlays(this)) {
                            demoOverlay.show(this) { demoOverlay.hide() }
                            demoOverlay.update(demoState.state.value)
                        }
                    }
                }
            }
        }

        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val current = settings

            if (current == null) {
                DragomanTheme {
                    LoadingScreen()
                }
                return@setContent
            }

            DragomanTheme(themeMode = current.themeMode) {
                val navController = rememberNavController()
                val start = if (current.onboardingComplete) "main" else "onboarding"

                NavHost(navController = navController, startDestination = start) {
                    composable("onboarding") {
                        OnboardingScreen(
                            initialSource = current.sourceLanguage,
                            initialTarget = current.targetLanguage,
                            onComplete = { source, target ->
                                settingsViewModel.completeOnboarding(source, target)
                                navController.navigate("main") {
                                    popUpTo("onboarding") { inclusive = true }
                                }
                            },
                        )
                    }
                    composable("main") {
                        val mainViewModel: MainViewModel = hiltViewModel()
                        MainScreen(
                            viewModel = mainViewModel,
                            onNavigateToSettings = {
                                navController.navigate("settings")
                            },
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() },
                            onPrivacy = { navController.navigate("privacy") },
                            onLicenses = { navController.navigate("licenses") },
                            onReplayWelcome = {
                                settingsViewModel.resetWelcome()
                                navController.navigate("onboarding") {
                                    popUpTo("main")
                                }
                            },
                        )
                    }
                    composable("privacy") {
                        PrivacyScreen(onBack = { navController.popBackStack() })
                    }
                    composable("licenses") {
                        LicensesScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }

    private fun seedDemo() {
        demoState.clearSession()
        demoState.setRunning(true)
        val pairs = listOf(
            "I used to think that the world was speaking a language I would never learn." to
                "Solía pensar que el mundo hablaba un idioma que nunca aprendería.",
            "Then someone translated one sentence, and the room opened." to
                "Entonces alguien tradujo una frase, y la sala se abrió.",
            "Every voice deserves to be understood." to
                "Cada voz merece ser entendida.",
        )
        pairs.forEachIndexed { index, (original, translated) ->
            val id = index.toLong()
            demoState.addSegment(id, original, "en", "es")
            demoState.setTranslation(id, translated)
        }
        demoState.updatePartial("And the conversation keeps going")
    }
}

@Composable
private fun LoadingScreen() {
    PaperBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            DragomanMark(
                modifier = Modifier.size(96.dp),
                animated = true,
            )
            Text(
                text = "DRAGOMAN",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 22.dp),
            )
        }
    }
}
