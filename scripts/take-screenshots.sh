#!/usr/bin/env bash
# Drives the debug APK on a running emulator and saves README screenshots.
# The emulator cannot be shaken, so the ball is tapped instead. Answers are random, so
# most answer shots use the debug-only demo_answer extra (see app/src/debug/.../DemoHook.kt).
# Usage: bash scripts/take-screenshots.sh [output-dir]
set -euo pipefail

PKG=com.nnok.answerball
APK=app/build/outputs/apk/debug/app-debug.apk
OUT=${1:-screenshots}
mkdir -p "$OUT"

adb wait-for-device
adb install -r "$APK"

adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 1

# Clean status bar.
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" | grep -v "^Broadcasting" || true; }
clean_status_bar() {
  demo enter
  demo clock -e hhmm 0930
  demo battery -e level 100 -e plugged false
  demo network -e wifi show -e level 4 -e mobile show -e datatype none -e level 4
  demo notifications -e visible false
}

# SystemUI may still be starting right after boot; give it time.
sleep 10
clean_status_bar

# Taps "Wait" on a system "isn't responding" dialog if one is showing.
dismiss_anr() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || return 0
  adb shell cat /sdcard/ui.xml > /tmp/anr.xml 2>/dev/null || return 0
  grep -q "responding" /tmp/anr.xml || return 0
  local node; node=$(grep -o '<node [^>]*text="Wait"[^>]*>' /tmp/anr.xml | head -1 || true)
  [ -z "$node" ] && return 0
  read -r x1 y1 x2 y2 < <(echo "$node" | sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/')
  echo "dismissing ANR dialog"
  adb shell input tap $(( (x1 + x2) / 2 )) $(( (y1 + y2) / 2 ))
  sleep 1
}

# Re-apply demo mode before every shot: SystemUI sometimes drops it.
shot() { sleep "${2:-1}"; dismiss_anr; clean_status_bar; sleep 0.3; adb exec-out screencap -p > "$OUT/$1.png"; echo "saved $1"; }

# Prints "x y" for the centre of the view with the given resource id, content-desc or text.
find_view() {
  local node="" try
  for try in 1 2 3 4 5 6; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    adb shell cat /sdcard/ui.xml > /tmp/ui.xml 2>/dev/null || true
    node=$(grep -o "<node [^>]*resource-id=\"$PKG:id/$1\"[^>]*>" /tmp/ui.xml | head -1 || true)
    if [ -z "$node" ] && [ -n "${2:-}" ]; then
      node=$(grep -o "<node [^>]*\(content-desc\|text\)=\"$2\"[^>]*>" /tmp/ui.xml | head -1 || true)
    fi
    [ -n "$node" ] && break
    echo "view $1 not found (try $try), waiting" >&2
    grep -o 'text="Wait"' /tmp/ui.xml >/dev/null && adb shell input keyevent KEYCODE_ENTER || true
    sleep 3
  done
  if [ -z "$node" ]; then echo "view $1 not found" >&2; return 1; fi
  read -r x1 y1 x2 y2 < <(echo "$node" | sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/')
  echo "$(( (x1 + x2) / 2 )) $(( (y1 + y2) / 2 ))"
}

tap() { local xy; xy=$(find_view "$@"); adb shell input tap $xy; }

launch() {
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/com.nnok.magic8ball.MainActivity" >/dev/null
}

# launch_answer <index into the answers array>
launch_answer() {
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/com.nnok.magic8ball.MainActivity" --ei demo_answer "$1" >/dev/null
}

adb shell pm clear "$PKG" >/dev/null

# ---- English ----
adb shell cmd locale set-app-locales "$PKG" --locales en
launch
for i in 1 2 3; do sleep 5; dismiss_anr; done

# A real tap, slowed down 8x so a burst of screencaps (about 1 s each on swiftshader)
# catches the shake and the fade-in. The scale is read when the app starts, so relaunch.
# Pick the frames by eye afterwards.
adb shell settings put global animator_duration_scale 8
launch
sleep 3
dismiss_anr
BALL=$(find_view ball)
clean_status_bar
adb shell "input tap $BALL; for i in 01 02 03 04 05 06 07 08 09 10 11 12 13 14 15 16; do screencap -p /sdcard/burst_\$i.png; done"
for i in 01 02 03 04 05 06 07 08 09 10 11 12 13 14 15 16; do adb exec-out cat /sdcard/burst_$i.png > "$OUT/burst_$i.png"; done
sleep 4
shot 03_tapped_en 1  # final frame of the real tap; the README uses burst frames 02 and 04 instead
adb shell settings put global animator_duration_scale 1

launch_answer 0
shot 04_certain_en 3

launch_answer 14
shot 05_concentrate_en 3

launch_answer 15
shot 06_no_en 3

# Language menu.
launch
sleep 3
tap overflow "More options"
sleep 2
tap none "Language"
shot 07_language_en 3
adb shell input keyevent KEYCODE_BACK

# Home last: by now the launcher's post-boot "isn't responding" dialog is gone.
launch
shot 01_home_en 3

# ---- Bengali ----
adb shell cmd locale set-app-locales "$PKG" --locales bn
launch
shot 08_home_bn 3

launch_answer 4
shot 09_answer_bn 3

launch_answer 11
shot 10_answer_bn 3

demo exit
ls -l "$OUT"
