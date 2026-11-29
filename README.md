# Dragoman

> **The live interpreter.** Private, on-device live translation for streams, calls, and the people around you.

Dragoman turns speech into bilingual subtitles and a quiet translated voice, without sending your conversations to a server. It listens to the microphone or to another app's audio, recognizes speech locally, translates on-device, and can read the result aloud or float it over the video you are watching.

**One-time purchase. No account. No cloud. No ads.**

---

## Why it feels different

Most translators are a text box with a blue button. Dragoman is built around one gesture: a warm, breathing ear. Tap it, and the room becomes readable. The newest line is set in a large editorial serif; older lines become a quiet transcript. The language pair is a passport you can flip. Nothing is hidden behind a dashboard.

- **One gesture** — tap the ear to listen, tap again to stop.
- **A reading experience, not a control panel** — translations are typeset, not dumped into a card.
- **A voice, not a beep** — translations are spoken in order, with optional ducking.
- **Unmistakable identity** — ink, paper, coral, and a listening mark; no generic Material-blue translator.

## Features

- **Live speech translation** from the microphone or another app's audio.
- **Fully on-device pipeline**: Sherpa-ONNX streaming speech recognition + Google ML Kit translation + Android TTS.
- **7 voice languages** — English, Russian, Spanish, German, French, Chinese, Korean.
- **50+ typed/translated languages** — type in any language and let Dragoman detect it.
- **Floating subtitles** over other apps (Android overlay permission required).
- **A quiet voice** — adjustable speed, pitch, volume, audio ducking, and mute-mic-while-speaking.
- **Transcript** — a rolling session history with copy, share, and a typeset postcard export.
- **Private by design** — no account, no analytics, no ads, no server. Speech and text stay on the phone; only model files are downloaded.
- **Works offline** after the models are downloaded.
- **English, Russian, Ukrainian, Spanish, German, and French UI** with per-app language support.
- **Light, dark, and system themes**, large caption controls, RTL-aware typography.

## Screens

| Welcome | Listening | Language picker |
| --- | --- | --- |
| ![Welcome](store/screenshots/01-welcome.png) | ![Listening](store/screenshots/02-listening.png) | ![Languages](store/screenshots/03-languages.png) |

| Type to translate | Floating subtitles | Privacy |
| --- | --- | --- |
| ![Type](store/screenshots/04-type.png) | ![Overlay](store/screenshots/05-overlay.png) | ![Privacy](store/screenshots/06-privacy.png) |

| Share a moment | Make it yours |
| --- | --- |
| ![Postcard](store/screenshots/07-postcard.png) | ![Settings](store/screenshots/08-settings.png) |

## How it works

```
Microphone / device audio (AudioRecord + AudioPlaybackCapture)
        |
Streaming speech recognition (Sherpa-ONNX, on-device)
        |
On-device translation (Google ML Kit, models cached locally)
        |
Bilingual captions + optional TTS (USAGE_ASSISTANT, excluded from capture)
        |
Floating subtitle band (WindowManager overlay, optional)
```

The foreground service is the orchestrator. Compose screens and the overlay observe a single `TranslationUiState`; the service owns audio capture, recognition, translation ordering, and TTS.

## Requirements

- Android 10+ (API 29); Android 13+ recommended for notification permission.
- A device with Google Play services for the ML Kit translation models. Speech recognition works without Google services; translation models are downloaded once from Google ML Kit.
- ~200 MB free for an English speech model; other speech models range from ~28 MB to ~188 MB. Translation models are about 30 MB per language pair.
- Headphones are recommended for microphone mode (feedback prevention). Device-audio mode captures only apps that allow playback capture.

## Build

```bash
# Debug
./gradlew assembleDebug

# Unit tests
./gradlew testDebugUnitTest

# Release APK / AAB (requires keystore.properties)
./gradlew assembleRelease
./gradlew bundleRelease
```

`app/libs/sherpa-onnx.aar` is a local dependency and must be present.

### Signing

Create `keystore.properties` in the project root:

```properties
storeFile=keystore/dragoman-release.jks
storePassword=...
keyAlias=dragoman
keyPassword=...
```

The repository ignores `keystore/` and `keystore.properties`. Back up the upload key; losing it means you cannot update the app under the same identity (unless Play App Signing recovery applies).

## Project structure

```
app/src/main/java/com/iliyabrook/dragoman/
├── MainActivity.kt                 # Navigation, onboarding gate, splash
├── DragomanApp.kt                  # Application + notification channel
├── asr/                            # Sherpa-ONNX streaming recognizer
├── audio/                          # Mic + device audio capture, diagnostics
├── data/                           # Settings, model downloads, session state
├── overlay/                        # Floating subtitle band
├── service/                        # Foreground listening pipeline
├── share/                          # Transcript / postcard sharing
├── translation/                    # ML Kit translator + language detector
├── tts/                            # Ordered TTS queue with audio focus
└── ui/
    ├── components/                 # Brand, orb, transcript, sheets, postcard
    ├── screens/                    # Welcome, main, settings, privacy, licenses
    ├── theme/                      # Ink/paper palette, Fraunces + Manrope
    ├── utils/                      # Language catalog, sample phrases
    └── viewmodel/                  # Main + settings state
```

## Design notes

- **Type**: Fraunces (display/translation) and Manrope (UI), both SIL OFL.
- **Palette**: ink `#18222E`, paper `#F8F2E8`, coral `#E4572E`, mint `#0F766E`.
- **Mark**: a voice leaving a dot and becoming a listening curve. It is the app icon, splash, empty state, and postcard seal.
- **Motion**: the orb's rings breathe and respond to real RMS audio; captions animate in; the language passport flips.
- **Tone**: calm, literary, private. No exclamation marks, no growth-hack copy.

## Known limitations

- **System audio capture** uses Android's AudioPlaybackCapture. Apps can opt out (some streaming and music apps do). If the app you are watching allows capture, it works; otherwise use microphone mode with speakers or a loopback cable.
- **Voice input** is available for 7 languages because each language needs a local streaming ASR model. Typed input covers 50+ languages.
- **TTS voices** are supplied by the device. If a target language has no installed voice, captions still work; Dragoman offers a shortcut to Android's voice settings.
- **Offline translation** requires the ML Kit model for a language pair to have been downloaded once. After that, no network is used for translation.
- **ML Kit** is a Google SDK and may collect anonymous usage metrics; speech and text are processed on-device. See the privacy screen for details.
- **Emulator testing**: ML Kit model downloads need Google Play services; use a Google APIs image for end-to-end tests.

## Privacy

Read [PRIVACY.md](PRIVACY.md). Short version: no account, no server, no analytics, no ads. Audio, recognized text, translations, and typed input are processed on the device. The network is used only to download speech and translation models.

## License

MIT. See [LICENSE](LICENSE). Fonts and third-party components retain their own licenses; see the in-app **Open source** screen and `app/src/main/assets/licenses/`.
