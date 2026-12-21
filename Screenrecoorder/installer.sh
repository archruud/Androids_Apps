#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
if [[ ! -d "$sdk" ]]; then
    echo "Android SDK not found. Open the project in Android Studio instead."
    exit 1
fi
export ANDROID_HOME="$sdk"
export ANDROID_SDK_ROOT="$sdk"
adb="$sdk/platform-tools/adb"
if [[ ! -x "$adb" ]]; then
    echo "ADB not found. Use Android Studio → Run."
    exit 1
fi
if [[ ! -d "$sdk/platforms/android-36" ]]; then
    echo "Android SDK Platform 36 missing. Install it via Android Studio SDK Manager."
    exit 1
fi
if [[ -z "${JAVA_HOME:-}" && -x /opt/android-studio/jbr/bin/java ]]; then
    export JAVA_HOME=/opt/android-studio/jbr
fi
mapfile -t devices < <("$adb" devices | awk 'NR>1 && $2=="device"{print $1}')
if [[ ${#devices[@]} -ne 1 ]]; then
    echo "Connect exactly one authorized Android device via USB."
    exit 1
fi
echo "Building Screen Records..."
bash gradlew assembleDebug
apk=app/build/outputs/apk/debug/app-debug.apk
[[ -f "$apk" ]] || { echo "APK was not built."; exit 1; }
"$adb" -s "${devices[0]}" install -r "$apk"
echo "Installed ARCHRUUD Screen Records 0.1.3. Open Screen Records on your phone."
