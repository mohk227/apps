#!/usr/bin/env bash
# Drives the app on a booted emulator and saves screenshots + UI dumps into qa/.
set -x
PKG=com.mohk227.glassdepth
APK=android/app/build/outputs/apk/debug/app-debug.apk
mkdir -p qa/shots qa/logs

shot() {
  adb exec-out screencap -p > "qa/shots/$1.png"
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml "qa/logs/$1.xml" >/dev/null 2>&1
  echo "shot $1"
}

adb start-server || true
adb devices
timeout 240 adb wait-for-device || true
adb shell settings put global window_animation_scale 0 || true
adb install -r "$APK" || adb install "$APK"
adb shell pm list packages | grep glassdepth
adb shell wm size

adb shell am start -W -n $PKG/.MainActivity
sleep 8
shot 01-wallpaper

python3 qa/tap_text.py "الودجتس" || true
sleep 3
shot 02-widgets

adb shell input swipe 540 1500 540 600 300
sleep 2
shot 03-widgets-scrolled

python3 qa/tap_text.py "الإعدادات" || true
sleep 3
shot 04-settings

python3 qa/tap_text.py "الخلفية" || true
sleep 2
python3 qa/tap_text.py "مفرّغ" || true
sleep 2
shot 05-outline

python3 qa/tap_text.py "عمود" || true
sleep 2
shot 06-column

python3 qa/tap_text.py "فوق" || true
python3 qa/tap_text.py "مقسّم" || true
sleep 2
shot 07-split-top

adb shell am start -a android.service.wallpaper.CHANGE_LIVE_WALLPAPER --ecn android.service.wallpaper.extra.LIVE_WALLPAPER_COMPONENT $PKG/$PKG.DepthWallpaperService
sleep 8
shot 08-wallpaper-preview

adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input keyevent KEYCODE_HOME
sleep 6
shot 09-home

adb logcat -d > qa/logs/logcat.txt
echo done
