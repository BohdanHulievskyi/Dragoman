# Changelog

## 1.0.0 — 29 November 2026

First release of Dragoman.

### Added

- Complete visual identity: ink/paper/coral palette, Fraunces + Manrope
  typography, listening mark, adaptive icon, splash screen.
- Two-screen welcome flow with live sample translation and language setup.
- Live translation from microphone or device audio (Android AudioPlaybackCapture).
- On-device translation through Google ML Kit; models download once and then
  work offline. Replaces the previous online Yandex endpoint and the 1.3 GB
  NLLB model.
- 7 local speech languages and 50+ translation/typed languages with automatic
  language detection.
- Floating bilingual subtitle band over other apps, with drag and close.
- Ordered TTS queue with sentence splitting, audio ducking, volume, pitch,
  speed, and a missing-voice banner that links to Android voice settings.
- Typeset session transcript, text sharing, and PNG postcard sharing.
- New settings: voice, subtitles, caption size, overlay, auto-detect, theme,
  app language, privacy, storage, diagnostics.
- English, Russian, Ukrainian, Spanish, German, and French UI.
- Privacy policy screen, open-source licenses screen, CI workflow.
- Signed release APK/AAB and store assets.

### Fixed

- Android 11+ TTS package visibility (`<queries>` for `TTS_SERVICE`).
- Translation ordering now matches the recognized speech order.
- Failed translations no longer stall the spoken queue.
- Speech model downloads resume after an interrupted connection.
- Model status no longer flashes "not downloaded" when files are cached.
- Foreground service returns `START_NOT_STICKY` and stops cleanly when the task
  is removed.
- Removed ONNX/NLLB memory pressure that caused low-memory kills on 2 GB
  devices.
