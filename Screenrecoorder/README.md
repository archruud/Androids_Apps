# ARCHRUUD Screen Records

A lightweight, standalone screen recorder for Android. Built for recording tutorials,
demonstrating app behavior, and sharing reproducible visual bug reports.

**Version:** 0.1.3  
**Android:** 13 (API 33) or newer  
**Languages:** English (default), Norwegian Bokmål

## Features

- Start and stop screen capture with a large green/red button.
- Start a silent recording or stop a running recording using an Android Quick Settings tile.
- Visible recording notification with a Stop & Save action.
- Optional microphone narration, explicitly enabled for each recording.
- MP4 files with H.264 video and optional AAC mono audio.
- Four selectable storage destinations; your folder choice is remembered.
- Open or share the last completed recording from the app.
- No account, network access, analytics, accessibility service, or automatic upload.

## Installation

[Installation and build guide](INSTALL.md) · [Norwegian quick start](NORSK.md)

With Android Studio, SDK Platform 36, Android SDK Platform Tools and an authorized
USB connection already set up, open a terminal in this directory:

```bash
bash installer.sh
```

Alternatively, open this directory in Android Studio and run the app on your device.

## How to use

1. Open **ARCHRUUD Screen Records**.
2. Choose a folder using **Save to**.
3. For optional narration, check **Record microphone**. This is a one-time opt-in,
   not a persistent setting. It is cleared when you begin a recording attempt.
4. Tap **START RECORDING** and approve Android's screen-capture prompt.
   Android may also request notification or microphone permission, as needed.
5. Demonstrate the screen you want to record. The visible foreground recording
   service continues while you use other apps.
6. Tap the red **STOP & SAVE** button, the corresponding notification action,
   or the active Quick Settings tile.
7. Open the saved file using **Open last video**, your file manager, or the photo
   gallery (for media folders). Review the recording before sharing it.

To use the tile, tap **Add Quick Settings tile**. A new recording started from
the tile is always silent, even if you previously enabled microphone narration.
Android controls the tile and system recording-indicator appearance.

## Output

| Destination | Location |
| --- | --- |
| Camera (default) | `DCIM/Camera/` |
| Screen recordings album | `DCIM/Screen Records/` |
| Movies | `Movies/Screen Records/` |
| Downloads | `Download/Screen Records/` |

Filename example:

```text
screenrecords_2026-12-21_10-08-53.mp4
```

Video resolution is scaled to a maximum short side of approximately 1080 pixels and
a maximum long side of 1920 pixels, preserving the display aspect ratio as closely as
possible. The recorder requests 30 fps and a variable configured bitrate of 2–6
Mbit/s depending on the dimensions. Actual frame rate and encoder behavior depend on
the phone. When selected, microphone recording requests AAC mono at 48 kHz.

A changed destination applies only to future recordings; it does not move earlier files.

## Privacy and permissions

- Screen recording uses Android MediaProjection and requires the system's approval
  for each new session; the app does not bypass protected screens or consent.
- Microphone access is optional and requested only for a manually selected narration
  session. If permission is denied, that session does not start. Microphone audio
  may include ambient sounds and should be reviewed before sharing.
- No direct system-audio or phone-call audio capture is implemented.
- The recording notification and Android system indicator are visible during capture.
- Shared media is stored locally through MediaStore. The app itself does not upload
  recordings. Existing device or gallery backup settings may independently sync
  files in shared media folders, especially the Camera folder.
- Android notification permission is required by this app for visible recording.

## Compatibility and known limitations

- Minimum SDK: API 33. Compile/target SDK: API 36.
- A successful build/install and screen + microphone recording have been confirmed
  by the project owner on a Google Pixel 10 Pro Fold. Other devices and every
  storage/permission combination have not been physically verified.
- Protected Android windows may appear blank. Locking the screen or using Android's
  stop-sharing control can terminate a recording.
- For foldable devices, keep the fold state and display orientation stable during a
  recording. Changing display size may result in letterboxing.
- Very short or interrupted sessions may not produce a valid video. An abruptly
  terminated process may leave an incomplete pending media entry.
- Android may silence or reserve the microphone when another app or a call uses it.
- The included build is a debug source project, not a pre-signed release APK.

## Development

The app is written in Java 17 using native Android APIs, with the Gradle wrapper
and Android Gradle Plugin configured in this directory. Its Android application ID
is `org.archruud.screenrecords`.

```bash
bash test.sh
bash gradlew assembleDebug
```

The pure-Java test suite checks session gating, safe stop tokens, filename format,
encoder size/bitrate rules, storage choices and microphone opt-in policy. Android
device behavior still needs physical validation.

- [Installation and build](INSTALL.md)
- [Language guide](LANGUAGES.md)
- [Norwegian quick start](NORSK.md)
- [Changelog](CHANGELOG.md)

Do not commit generated builds, local SDK configuration, signing keys or personal
screen recordings.

**License:** No license for the original application source has been selected yet.
