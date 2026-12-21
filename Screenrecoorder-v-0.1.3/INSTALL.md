# Installation and build

## Requirements

- Android 13 or later (API 33+).
- Android Studio or Android SDK command-line tools.
- Android SDK Platform 36 and Android SDK Platform Tools.
- A JDK compatible with Android Gradle Plugin 8.13.2 (Java 17 or newer).
- Internet access on the development computer for first-time Gradle and dependency
  downloads. The Android application itself does not need Internet permission.
- An authorized Android device connected over USB for automatic installation.

## Arch Linux / terminal

1. Install Android Studio and configure its SDK Manager with Android SDK Platform 36
   and Android SDK Platform Tools. Enable Developer options and USB debugging on
   your phone. Connect the phone and approve the USB debugging prompt.
2. Check that the SDK is available. The installer looks for `ANDROID_HOME`,
   `ANDROID_SDK_ROOT`, or `$HOME/Android/Sdk`, in that order. For a custom SDK path,
   set it before running the installer, for example:

   ```bash
   export ANDROID_HOME="$HOME/Android/Sdk"
   ```

3. Enter the Screenrecoorder directory in the Androids_Apps repository and run:

   ```bash
   bash installer.sh
   ```

   The script verifies the SDK and finds exactly one authorized Android device,
   builds the debug APK and installs or updates the existing application.

4. Open ARCHRUUD Screen Records on the phone.

## Android Studio

Open the `Screenrecoorder` directory itself as a Gradle project, sync Gradle, select
the Android device and click Run. There is no dependency on the parent repository
or on another Android app.

## Build without installing

```bash
bash gradlew assembleDebug
```

The generated debug APK is located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it via Android Studio or `adb install -r app/build/outputs/apk/debug/app-debug.apk`
with one authorized device. Updating an installed APK requires a matching signing key.
Avoid uninstalling an existing application just to work around a signing mismatch,
since uninstalling can remove its settings.

## Test

```bash
bash test.sh
```

The test runner needs Java with the Java compiler module available. It executes
pure-Java policy checks and parses the Android source with a Java syntax parser.
A full Android SDK build and actual device tests are separate validation steps.

### Suggested device smoke test

1. Record 10 seconds without the mic, stop through the notification and play the
   resulting file. Verify that it contains no audio.
2. Choose a different folder and confirm the next recording is saved there.
3. Enable microphone for one manual recording, grant permission if needed, narrate,
   stop and play the result. Verify the next recording is silent unless you check
   the microphone option again.
4. Start with the Quick Settings tile and stop with the tile.
5. Cancel screen capture; verify that no new recording starts.

Debug build output and Gradle caches are deliberately excluded from Git. If you
later distribute a release APK, create and securely manage your own release signing
key outside the repository.
