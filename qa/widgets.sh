#!/usr/bin/env bash
# Tries to place a GlassDepth widget on the launcher home screen and screenshot it.
set -x
PKG=com.mohk227.glassdepth
mkdir -p qa/shots qa/logs

shot() {
  adb exec-out screencap -p > "qa/shots/$1.png"
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml "qa/logs/$1.xml" >/dev/null 2>&1
  echo "shot $1"
}

adb shell input keyevent KEYCODE_HOME
sleep 4
shot 10-home-empty

adb shell input swipe 540 1400 540 1400 1500
sleep 4
shot 11-home-menu

python3 qa/tap_text.py "Widgets" || python3 qa/tap_text.py "الودجتس" || true
sleep 5
shot 12-widgets-picker

for i in 1 2 3 4 5 6 7 8; do
  python3 qa/tap_text.py "لا شيء" >/dev/null 2>&1 || true
  if adb shell cat /sdcard/ui.xml 2>/dev/null | grep -q "جلاس ديبث"; then
    echo "found app in picker on try $i"
    break
  fi
  adb shell input swipe 540 1500 540 800 400
  sleep 2
done
shot 13-picker-our-app

python3 qa/drag_text.py "جلاس ديبث" 540 900 2600 || true
sleep 6
shot 14-after-drag
adb shell input keyevent KEYCODE_HOME
sleep 4
shot 15-home-with-widget
