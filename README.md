# ARCHRUUD Android Apps

A collection of independent Android applications and utilities developed by ARCHRUUD.
Each application has its own source code, documentation and installation script, so it
can be built and used separately.

## Applications

| Application | Description | Version | Documentation |
| :--- | :--- | :--- | :--- |
| [Screen Records](Screenrecoorder/) | Screen recording with optional microphone narration, selectable storage and Quick Settings controls. | 0.1.3 | [README](Screenrecoorder/README.md) · [Install](Screenrecoorder/INSTALL.md) |

## Screen Records

A lightweight screen recorder for Android 13 or newer.

- Green Start and red Stop & Save buttons.
- Start and stop using an Android Quick Settings tile or recording notification.
- Optional microphone narration, disabled by default for every recording.
- MP4 output with H.264 video and optional AAC audio.
- Four selectable storage locations, including the camera folder.
- English and Norwegian Bokmål.
- Local recording without an account, analytics or automatic uploads.

### Install

You need:

- An Android device running Android 13 (API 33) or newer.
- Android Studio or Android SDK, including SDK Platform 36 and Platform Tools.
- Java 17 or newer.
- USB debugging enabled on your Android device, and an authorized USB connection.

Clone or download this repository. From the repository root, run:

```bash
cd Screenrecoorder
bash installer.sh
```

The installer builds the debug APK and installs or updates the application on the
connected device. Alternatively, open the `Screenrecoorder` directory in Android
Studio, select your device and click Run.

See the [detailed installation guide](Screenrecoorder/INSTALL.md) for SDK setup
and troubleshooting. Each recording requires Android's screen-capture approval.
The microphone is used only when explicitly selected for the current recording.

## Languages

English is the default language for the applications and their documentation.
Individual apps can offer additional languages. See the
[Screen Records language guide](Screenrecoorder/LANGUAGES.md) for translation instructions.

## More applications

New Android apps will be added in their own directories, with an individual README,
installation instructions and version information. The application table above
will be updated as new projects are added.

---

Created and maintained by ARCHRUUD.
