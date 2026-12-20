# Voice Studio

A white, premium-styled Android voice workspace for installed phone Text-to-Speech voices and a resizable floating speech panel.

## Included
- Installed Android TTS voice discovery and preview.
- Separate female and male voice pickers, with a fallback to all installed voices when Android does not expose gender metadata.
- Realistic Mode, which prefers the highest-quality voice available from the selected voice group. Actual sound quality depends on the device's installed TTS engine and voice data.
- Resizable, draggable floating panel with saved voice profiles and a chooser for installed voices.
- Optional overlay and notification permission controls.
- GitHub Actions workflow that builds and uploads a debug APK.

## Limitations
- Android voice gender labels are not standardized; the app cannot guarantee that every device labels voices correctly.
- Realistic Mode selects an available voice; it does not transform a robotic voice into a human recording.
- Cloud/API voice providers and remote audio generation are not integrated in this build yet.
- The app plays generated speech through the phone's audio output. It does not replace another app's microphone input.

## Build
Run `gradle --no-daemon assembleDebug` or open the Actions tab and download the `Voice-Studio-debug-apk` artifact after a successful workflow run.
