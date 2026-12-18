# AI Assistant for Coding

A mobile-first Gemini-powered coding chat application packaged with Capacitor.

## Features
- Gemini API key verification and live model discovery.
- Chat sessions saved locally on the device.
- Text prompts, image attachments, and text/code file attachments.
- Speech-to-text dictation, voice conversation mode, and selectable system text-to-speech voices.
- Android debug APK build through GitHub Actions.

## Run locally
`npm install`
`npm run build`

## Build APK
Open **Actions → Build Android APK → Run workflow**. The generated debug APK is uploaded as an Actions artifact.

## Gemini API
Create a key at https://aistudio.google.com/app/apikey. The key is stored locally in the app's browser storage and sent directly to Google's Gemini API. Never share your key or commit it to this repository.

## Model labels
The app lists models returned by the Gemini API and supports generation-capable models. The API model-list response does not provide reliable per-user billing status, so the app does not falsely label models as free or paid. Check current pricing and free-tier eligibility in Google AI Studio / Gemini API billing documentation before use.

## Notes
- Voice availability and quality depend on voices installed on the Android device.
- The current voice-call feature uses device speech recognition and speech synthesis, not a hosted real-time duplex voice model.
- Text/code files and images are sent to Gemini. Other file types are currently shown as attachments but are not parsed.
- This project is an original interface inspired by common AI chat layouts, not a pixel-for-pixel copy of ChatGPT.
