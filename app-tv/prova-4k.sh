#!/bin/bash
# Avvia l'app 4K sul simulatore, preme qualche tasto e lascia foto e misure in /tmp/o.
mkdir -p /tmp/o; P=io.github.gorod91.vodsc2tv.uhd
foto() { adb exec-out screencap -p > /tmp/o/$1.png; }
adb install -r app-tv/app/build/outputs/apk/quattrok/debug/*.apk
adb logcat -c
adb shell am start -W -n $P/io.github.gorod91.vodsc2tv.MainActivity
sleep 25; foto 1-avvio
adb shell input keyevent DPAD_CENTER; sleep 6; foto 2-ok
adb shell input keyevent DPAD_DOWN; sleep 2; adb shell input keyevent DPAD_DOWN; sleep 2; foto 3-giu
adb shell input keyevent DPAD_CENTER; sleep 6; foto 4-ok
adb shell dumpsys SurfaceFlinger > /tmp/o/superfici.txt
adb shell dumpsys window | grep -iE "mCurrentFocus|embedded" > /tmp/o/fuoco.txt
adb shell input keyevent BACK; sleep 3; foto 5-indietro
adb logcat -d | grep -iE "vodsc2tv|chromium|AndroidRuntime|SurfaceControlViewHost" | tail -300 > /tmp/o/log.txt
true
