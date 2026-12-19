# AI Cartoon Animation Studio

Android-native Kotlin + Jetpack Compose starter for a 60-second 2D cutout-cartoon creator.

## Current state
This commit establishes the Android project, Material 3 navigation shell, local API-key settings UI, native Android TTS preview, script input, mode selection, and gallery document picker.

**Not production complete yet:** Gemini network verification/timeline parsing, PNG alpha-channel validation, real-time cutout animation composition, TTS audio muxing, and 720p MP4 export still require implementation and device testing. The UI deliberately reports that export is unavailable rather than pretending a file was saved.

## Android permissions
Only INTERNET is declared. Gallery import should use Android's Storage Access Framework (OpenMultipleDocuments), so broad storage permission is unnecessary. Native TTS does not require an audio permission. Accessibility service is intentionally omitted because this app does not need to automate other apps or control the system UI.

## Build
Open with Android Studio (JDK 17), or run:
```bash
./gradlew assembleDebug
```

The Gemini key is currently stored in app-private SharedPreferences as a starter implementation. Before release, replace this with AndroidX Security Crypto/Keystore-backed storage and add a real Gemini verification request.
