# Release runbook — Dragoman 1.0.0

## 1. Version

- `versionCode = 1`
- `versionName = "1.0.0"`
- Package: `com.iliyabrook.dragoman`
- Min SDK 29, target SDK 36.

Increase `versionCode` for every Play upload. Never reuse it.

## 2. Signing

The upload key is in `keystore/dragoman-release.jks` (ignored by git) and its
passwords are in `keystore.properties` (ignored by git).

**Back up both files somewhere safe and offline.** If you lose the upload key,
you cannot update an existing Play listing unless Play App Signing recovery is
available. For a new listing, enroll in Play App Signing and keep this as the
upload key.

Certificate fingerprint (SHA-256):

```
5e312fbea1f607ec96cfb12cbf2273086f4adca592a78aed366c157f2bc87070
```

## 3. Build

```bash
./gradlew clean
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleRelease
./gradlew bundleRelease
```

Outputs:

```
app/build/outputs/apk/release/app-release.apk
app/build/outputs/bundle/release/app-release.aab
```

Verify:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
aapt2 dump badging app/build/outputs/apk/release/app-release.apk | head
```

## 4. Device QA checklist

Test on a clean install (uninstall first), on Android 10–16 if possible.

- [ ] Welcome screen renders; skip and complete both paths.
- [ ] Language picker search, source restrictions, target list, swap.
- [ ] Prepare card downloads the speech model with progress and resumes after
      a network interruption.
- [ ] Typed translation works with auto-detect on and off.
- [ ] Share transcript produces readable text.
- [ ] Postcard export renders (Latin and RTL text), shares a PNG.
- [ ] Microphone mode: start, captions, voice, stop.
- [ ] Device mode: projection consent, capture, captions, stop.
- [ ] Floating subtitles: permission dialog, band appears, drags, closes.
- [ ] Notification: pause/resume/stop; service survives screen off.
- [ ] TTS language missing: banner and Android voice settings shortcut.
- [ ] Theme: light, dark, system; app language: en/ru/uk/es/de/fr.
- [ ] Delete speech models; clear session; replay welcome.
- [ ] Rotate the phone; captions and controls remain usable.
- [ ] Font scale 1.3; captions do not clip.
- [ ] Airplane mode after models are ready: live translation still works.
- [ ] Airplane mode before models: clear error, retry after network returns.

## 5. Play Console

1. Create the app, package `com.iliyabrook.dragoman`, default language English (US).
2. Upload the AAB to **Internal testing** first.
3. Store listing: copy from `store/STORE_LISTING.md`.
4. Graphics: icon 512, feature graphic 1024×500, 8 phone screenshots 1080×1920.
5. Data safety: no data collected; declare ML Kit per current SDK index; no ads.
6. Content rating questionnaire: Everyone; no user-generated content, no ads.
7. Privacy policy URL (publish `PRIVACY.md` at a public URL).
8. App access: no login required; note the model download on first launch.
9. Test end-to-end translation on a device with Google Play services. ML Kit
   translation models require GMS; speech recognition itself is local.
10. Pricing: paid app, suggested $5.99; no in-app products.
11. Countries: all; ensure model hosts (Hugging Face, Google) are reachable.
12. Rollout: internal → closed → production.

## 6. Release notes (Play)

```
Dragoman 1.0.0

Live, private interpretation in your pocket.

• On-device speech recognition and translation
• Floating bilingual subtitles over other apps
• Type in 50+ languages with automatic detection
• A quiet voice, ordered translations, and adjustable speed
• Private by design: no account, no cloud, no ads
• Works offline after models are downloaded

Thank you for listening with us.
```

## 7. Post-release

- Watch Android vitals for ANRs/crashes (the app has no crash SDK; use Play
  vitals).
- Keep an eye on model host availability; Hugging Face paths are pinned.
- If ML Kit changes language support, update `LanguageCatalog`.
- If you add a source language, add its `LanguageModelConfig` and a sample
  phrase, then update the store copy and welcome note.
