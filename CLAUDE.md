# CLAUDE.md

Developer notes for **Dragoman**, an Android live interpreter.

## Project

- Package: `com.iliyabrook.dragoman`
- Min SDK 29, target/compile SDK 36
- Kotlin + Jetpack Compose Material 3, Hilt, DataStore, Navigation Compose
- On-device ASR: Sherpa-ONNX (`app/libs/sherpa-onnx.aar`)
- On-device translation: Google ML Kit Translate (`17.0.3`)
- Language detection: ML Kit Language ID (`17.0.6`)
- TTS: Android `TextToSpeech` with an ordered queue
- Floating subtitles: `WindowManager` overlay (`SYSTEM_ALERT_WINDOW`)

## Commands

```bash
./gradlew assembleDebug          # Debug APK
./gradlew testDebugUnitTest      # Unit tests
./gradlew lintDebug              # Lint
./gradlew assembleRelease        # Signed APK (needs keystore.properties)
./gradlew bundleRelease          # Signed AAB
```

`keystore.properties` and `keystore/` are local-only and gitignored.

## Architecture

```
MainActivity
  └─ NavHost: onboarding / main / settings / privacy / licenses
       └─ MainScreen
            ├─ MainViewModel ── TranslationUiState (singleton StateFlow)
            ├─ TypeTranslationSheet ── MlKitTranslator + LanguageDetector
            └─ TranslationService (foreground)
                  ├─ AudioCaptureManager (mic / AudioPlaybackCapture)
                  ├─ SherpaOnnxRecognizer
                  ├─ MlKitTranslator
                  ├─ TtsEngine
                  └─ SubtitleOverlayController
```

- `TranslationService` owns the live pipeline. It assigns segment IDs, translates
  in parallel, updates captions by ID, and flushes TTS in order.
- `TranslationUiState` is the single bridge between the service, Compose, and the
  overlay. It keeps the last 120 segments.
- `MainViewModel` prepares models, initializes ASR/TTS, and handles typed
  translation. `preparePipeline()` is the explicit download path; `refreshPipeline()`
  only loads what is already on disk.
- `MlKitTranslator` must be used on a device with Google Play services. Its
  `prepare()` returns `PLAY_SERVICES_UNAVAILABLE` early on devices without GMS.
- TTS uses `USAGE_ASSISTANT`, which Android excludes from playback capture. This
  prevents the recognizer from hearing the app's own voice.

## Conventions

- No hardcoded UI strings in Compose; use `strings.xml`. Overlay status labels
  are localized too.
- The source language is restricted to the 7 speech-ready languages
  (`LanguageCatalog.speechLanguages`). Target/typed languages come from `all`.
- `LanguageCatalog.normalize()` handles ML Kit aliases (`iw` → `he`, `in` → `id`).
- Model downloads resume through `DownloadUtils` and write through `.tmp` files.
- Keep `TranslationUiState` updates on the main thread; it is thread-safe via
  `MutableStateFlow.update`.
- The overlay view is a plain Android view, not Compose, because it lives in a
  service. Keep it cheap and post updates to the main looper.

## Debug demo

Debug builds accept `--es demo seed` / `--es demo overlay` on `MainActivity`.
This seeds a transcript (and optionally the overlay) for screenshots/QA. It is
compiled out of release behavior by `BuildConfig.DEBUG`.

## Release

See `store/RELEASE.md`. Signing key: `keystore/dragoman-release.jks`
(alias `dragoman`), password in `keystore.properties`. Back up both.
