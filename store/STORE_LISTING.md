# Google Play listing вЂ” Dragoman

## App identity

- **Title (30 chars):** `Dragoman: Live Interpreter` (26)
- **Short description (80 chars):** `Private, on-device live translation for streams, calls, and real life.` (71)
- **Category:** Tools
- **Tags:** translation, live captions, interpreter, accessibility, offline translator
- **Content rating:** Everyone
- **Price:** one-time paid app, suggested **$5.99** (or local equivalent). No in-app purchases, no subscription.
- **Package:** `com.iliyabrook.dragoman`
- **Privacy policy:** `https://dragoman.app/privacy` (publish `PRIVACY.md`)
- **Support email:** `support@dragoman.app`

## Full description

**Hear the world in your language.**

Dragoman is a live interpreter for the moments a text box can't help with: a stream in another language, a call with a client, a dinner table where three languages are moving at once.

Tap the ear. Dragoman listens, recognizes speech on your phone, translates it on your phone, and sets the result as calm bilingual captions вЂ” or reads it quietly into your headphones.

**Private by design.**
No account. No cloud. No ads. No trackers. Your speech and text are processed on your device. The network is used only to download models; after that, Dragoman works offline.

**Made for real conversations.**
- Microphone mode for the people around you.
- Device mode for streams, calls, and video (where the app allows audio capture).
- Floating subtitles over other apps, so the translation sits on top of the video.
- A rolling transcript you can copy, share, or turn into a typeset postcard.

**A voice that waits its turn.**
Translations are spoken in order, at your speed, with optional audio ducking. If your phone doesn't have a voice for a language, captions still work and Dragoman points you to Android's voice settings.

**Universal input.**
Voice recognition supports 7 languages offline. Typed input supports 50+ languages with automatic detection. Read in any of them.

**Small, honest details.**
- Light, dark, and system themes.
- English, Russian, Ukrainian, Spanish, German, and French UI.
- Adjustable caption size.
- No sign-up screen. No trial timer. No "upgrade to hear this sentence."

**Voice languages:** English, Russian, Spanish, German, French, Chinese, Korean.

**Translation and typed input:** 50+ languages, including Arabic, Hindi, Japanese, Korean, Portuguese, Turkish, Ukrainian, Polish, Dutch, Swedish, Czech, Romanian, Hungarian, Greek, Danish, Finnish, Norwegian, Thai, Vietnamese, Indonesian, Malay, Hebrew, Bulgarian, Georgian, and more.

**A note on devices:** Dragoman uses Google ML Kit for its on-device translation models, so translation requires Google Play services. Speech recognition itself is fully local, and no Google account is needed. Models download once; after that, translation works offline.

**A note on device audio:** Android lets apps opt out of audio capture. Dragoman works with the apps that allow it; if a streaming app blocks capture, use microphone mode with speakers or a loopback cable.

**One purchase. Yours.**
Dragoman is a paid app with no subscription. Models download once and stay on your phone.

---

## What's new (1.0.0)

- First release.
- On-device speech recognition and translation.
- Floating bilingual subtitles over other apps.
- Typed translation with automatic language detection.
- Typeset postcard sharing.
- English, Russian, Ukrainian, Spanish, German, and French UI.

## Data safety answers (draft вЂ” verify in Play Console)

- **Does your app collect or share any of the required user data types?** No.
- **Is all of the user data encrypted in transit?** Yes (HTTPS model downloads).
- **Does your app provide a way for users to request that their data be deleted?** Yes вЂ” clear session / delete models / uninstall. No server data exists.
- **Data processed ephemerally:** Audio and text are processed on-device and are not sent to a server.
- **Third-party SDKs:** Google ML Kit (on-device translation/language ID). ML Kit may collect anonymous diagnostics; review the current Play SDK index disclosure and update this answer if required.
- **Permissions:** microphone, notifications, media projection, overlay, internet.

## Graphic assets

- `store/icon-512.png` вЂ” 512Г—512 app icon.
- `store/feature-graphic.png` вЂ” 1024Г—500 feature graphic.
- `store/screenshots/01-welcome.png` … `08-settings.png` — 1080×1920 phone screenshots (Play requires 2–8; 8 supplied).
- `store/screenshots/07-postcard.png` — postcard sharing.
- `store/screenshots/08-settings.png` — settings and privacy controls.
- `store/promo-video.md` вЂ” optional 15вЂ“30s script.

## Review notes

- The app is a paid app; test with a licensed account or internal testing track.
- First launch downloads a speech model (English ~188 MB) and a translation model (~30 MB per pair). Use Wi-Fi.
- Device-audio mode requires the Android screen-capture consent dialog; this is expected.
- Overlay permission is requested only when the user enables floating subtitles.
- No login is required.
