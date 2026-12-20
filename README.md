# Voice Studio

White-interface Android starter app for installed Android Text-to-Speech voices, preview playback, and a floating TTS panel.

## Included
- Detects installed Android TTS voices on the device.
- Separate Female and Male candidate lists, with preview buttons.
- Text-to-speech preview using the phone's Android TTS engine.
- Floating panel using Display over other apps permission.
- Permissions page for overlay, optional notifications, and Shizuku app launch.
- GitHub Actions debug APK workflow.

## Important audio limitation
Ordinary Android apps cannot use a public API to inject generated audio directly into another app's microphone input. Shizuku does not automatically create a virtual microphone or bypass this restriction. This app plays TTS through the phone audio output. Another device may hear that output acoustically if the phone microphone picks it up, depending on the device and environment. Direct Free Fire microphone replacement is not implemented or guaranteed.

Voice availability and gender labels depend on the installed TTS engine. Android engines do not always provide reliable gender metadata, so candidate lists may contain voices of different genders. Install more voice data in Android Text-to-Speech settings for more choices.

## Build
Run gradle assembleDebug or use the Actions tab to download the Voice-Studio-debug-apk artifact.
