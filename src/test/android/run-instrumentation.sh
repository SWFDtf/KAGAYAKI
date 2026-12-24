#!/bin/bash
# Instrumentierungstest der Android-Huelle (#5441, #5471, #5472, #5474, #5478, #5504) auf einem Emulator.
# Aufruf im Repo nach ./gradlew buildAndroid:  src/test/android/run-instrumentation.sh emulator-<port>
# Loescht die App vom genannten Geraet und schaltet dort die Cutout-Emulation ein.
set -euo pipefail
serial=${1:?Emulator-Seriennummer angeben}
case "$serial" in emulator-*) ;; *) echo "Nur fuer Emulatoren"; exit 2;; esac
here=$(cd "$(dirname "$0")" && pwd)
project=$here/../../../build/android
sdk=${ANDROID_HOME:-$HOME/Library/Android/sdk}
adb() { "$sdk/platform-tools/adb" -s "$serial" "$@"; }

package=$(sed -n 's/.*applicationId = "\(.*\)"/\1/p' "$project/app/build.gradle.kts")
mkdir -p "$project/app/src/androidTest/java/de/swfdtf/mobiletest"
cp "$here/KagayakiInstrumentation.java" "$project/app/src/androidTest/java/de/swfdtf/mobiletest/"
cat >> "$project/app/build.gradle.kts" <<GRADLE

android { defaultConfig { testInstrumentationRunner = "de.swfdtf.mobiletest.KagayakiInstrumentation" } }
GRADLE
(cd "$project" && ./gradlew -q --no-daemon assembleDebug assembleDebugAndroidTest)
apk=$project/app/build/outputs/apk/debug/app-debug.apk
testApk=$project/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

run() {
  out=$(adb shell am instrument -w -e phase "$1" "$package.test/de.swfdtf.mobiletest.KagayakiInstrumentation")
  echo "$out"
  grep -q "OK $1" <<<"$out"
}
install() { adb install -r "$apk" >/dev/null; adb install -r -t "$testApk" >/dev/null; }

adb uninstall "$package" >/dev/null 2>&1 || true
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell cmd overlay enable com.android.internal.display.cutout.emulation.tall
install
run lifecycle
run shell
adb shell bmgr enable true >/dev/null
adb shell bmgr transport com.android.localtransport/.LocalTransport >/dev/null
adb shell pm clear "$package" >/dev/null
run save
adb shell bmgr backupnow "$package"
adb uninstall "$package" >/dev/null
install
run restored
