#!/usr/bin/env bash
# Drives the app on a booted emulator and saves screenshots + UI dumps into qa/.
set -x
PKG=com.mohk227.glassdepth
APK=android/app/build/outputs/apk/debug/app-debug.apk
mkdir -p qa/shots qa/logs

adb wait-for-device
adb shell settings put global window_animation_scale 0 || true
adb install -r "$APK" || adb install "$APK"
adb shell pm list packages | grep glassdepth

adb shell am start -W -n $PKG/.MainActivity
sleep 6
adb exec-out screencap -p > qa/shots/01-main.png
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml qa/logs/ui-main.xml >/dev/null 2>&1

adb push qa/sample.jpg /sdcard/Pictures/sample.jpg
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/sample.jpg || true
sleep 3

python3 qa/tap_text.py "اختار صورة"
sleep 6
adb exec-out screencap -p > qa/shots/02-picker.png
adb shell uiautomator dump /sdcard/ui2.xml >/dev/null 2>&1
adb pull /sdcard/ui2.xml qa/logs/ui-picker.xml >/dev/null 2>&1

python3 qa/tap_text.py "sample" || python3 qa/tap_text.py "jpg" || true
sleep 4
adb exec-out screencap -p > qa/shots/03-picked.png

for i in 1 2 3 4 5 6 7 8 9 10 11 12; do
  sleep 10
  adb exec-out screencap -p > qa/shots/04-after-cut.png
done
adb shell uiautomator dump /sdcard/ui3.xml >/dev/null 2>&1
adb pull /sdcard/ui3.xml qa/logs/ui-after-cut.xml >/dev/null 2>&1

adb shell am start -a android.service.wallpaper.CHANGE_LIVE_WALLPAPER --ecn android.service.wallpaper.extra.LIVE_WALLPAPER_COMPONENT $PKG/$PKG.DepthWallpaperService
sleep 10
adb exec-out screencap -p > qa/shots/05-wallpaper-preview.png
adb shell uiautomator dump /sdcard/ui4.xml >/dev/null 2>&1
adb pull /sdcard/ui4.xml qa/logs/ui-wallpaper.xml >/dev/null 2>&1

adb shell input keyevent KEYCODE_HOME
sleep 8
adb exec-out screencap -p > qa/shots/06-home.png

adb logcat -d > qa/logs/logcat.txt
echo done
