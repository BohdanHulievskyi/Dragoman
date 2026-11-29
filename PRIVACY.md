# Dragoman Privacy Policy

**Effective date: 29 November 2026**

Dragoman is a live interpreter that runs on your Android device. It is designed so that your conversations are not collected, uploaded, or used to train anything.

## What stays on your phone

- Microphone audio and device audio captured for live translation.
- Recognized text, translations, and the session transcript.
- Text you type into the translator.
- Your language pair, voice, subtitle, and theme settings.

These are processed on your device by the speech recognizer, the translation model, and Android's text-to-speech engine. Dragoman does not operate a server for your conversations and does not upload audio, recognized text, translations, or typed text.

## What touches the network

Dragoman uses the network only to download model files:

- **Speech models** are downloaded from Hugging Face (`huggingface.co`) when you prepare a voice language.
- **Translation models** are downloaded by Google ML Kit from Google's servers the first time you use a language pair.

Those requests contain model names and standard network metadata (such as IP address and user agent). They do not contain your audio, recognized speech, translations, or typed text.

Google ML Kit is a third-party SDK. Google states that ML Kit may collect anonymous usage metrics and diagnostics. See [Google's ML Kit terms](https://developers.google.com/ml-kit/terms) and [Google's privacy policy](https://policies.google.com/privacy) for details. Dragoman itself does not include analytics, advertising, crash reporting, or account systems.

## What we do not collect

- No account, email, or phone number.
- No analytics or usage events.
- No advertising identifier.
- No crash reports.
- No transcripts or conversation history sent off the device.
- No ads and no trackers.

## Permissions

| Permission | Why |
| --- | --- |
| Microphone | Listen to you or the people around you. |
| Notifications | Show the ongoing listening notification on Android 13+. |
| Media projection / foreground service | Capture audio from another app when you choose **Device** as the source. |
| Display over other apps | Show the optional floating subtitle band. |
| Internet | Download speech and translation models. |

You can use Dragoman with the microphone without granting overlay or notification permission; device-audio capture requires the system screen-capture consent each session.

## Retention and deletion

Session transcripts live in memory and are discarded when the app process ends; you can also clear them at any time. Downloaded models stay in the app's private storage until you delete them in **Settings → Privacy → Delete speech models** or uninstall the app. Uninstalling removes all local Dragoman data.

## Children

Dragoman is a general-purpose tool and is not directed at children under 13. It does not knowingly collect personal information from anyone.

## Changes

If this policy changes, the effective date above will be updated. Material changes will be noted in the app's release notes.

## Contact

Questions about privacy: **privacy@dragoman.app**
