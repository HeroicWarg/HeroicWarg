#!/usr/bin/env bash
# Smoke test: install the launcher on an emulator, grant permissions,
# walk through each screen, and save screenshots plus any crash log.
set -u
PKG=com.heroicwarg.launcher
OUT=test-output
mkdir -p "$OUT"

shot() { adb exec-out screencap -p > "$OUT/$1.png"; echo "screenshot $1"; }

adb wait-for-device
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb logcat -c

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant $PKG android.permission.ACCESS_COARSE_LOCATION
adb shell appops set $PKG GET_USAGE_STATS allow
adb shell cmd role add-role-holder android.app.role.HOME $PKG 0 || true
adb emu geo fix 77.5946 12.9716 || true

# Open a couple of apps so usage stats have something to show.
adb shell monkey -p com.android.settings -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3
adb shell input keyevent KEYCODE_HOME; sleep 1
adb shell monkey -p com.android.chrome -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
adb shell am force-stop $PKG

adb shell am start -n $PKG/.MainActivity
sleep 0.8; shot 01-boot
sleep 12; shot 02-home
sleep 20; shot 03-home-later

SIZE=$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}
echo "screen ${W}x${H}"

# Swipe up -> app list
adb shell input swipe $((W/2)) $((H*7/10)) $((W/2)) $((H*3/10)) 200; sleep 2; shot 04-drawer
adb shell input text "set"; sleep 1; shot 05-drawer-search
adb shell input keyevent KEYCODE_BACK; sleep 1   # closes keyboard
adb shell input keyevent KEYCODE_BACK; sleep 1   # back to home

# Long press on the processes panel area -> settings
adb shell input swipe $((W*2/5)) $((H*45/100)) $((W*2/5)) $((H*45/100)) 1200; sleep 2; shot 06-settings
adb shell input swipe $((W/2)) $((H*8/10)) $((W/2)) $((H*2/10)) 300; sleep 1; shot 07-settings-scrolled
adb shell input keyevent KEYCODE_BACK; sleep 1

# Press Home -> should stay on launcher
adb shell input keyevent KEYCODE_HOME; sleep 2; shot 08-after-home-key

adb logcat -d > "$OUT/logcat.txt"
if grep -q "FATAL EXCEPTION" "$OUT/logcat.txt"; then
  grep -A40 "FATAL EXCEPTION" "$OUT/logcat.txt" > "$OUT/crash.txt"
  echo "CRASH DETECTED"; cat "$OUT/crash.txt"
  exit 1
fi
adb shell pidof $PKG || { echo "launcher process not running"; exit 1; }
echo "SMOKE TEST PASSED"
