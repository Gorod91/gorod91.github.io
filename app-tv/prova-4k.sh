#!/bin/bash
# Avvia l'app 4K sul simulatore, preme qualche tasto e lascia foto e misure in /tmp/o.
O=/tmp/o/android-$1; mkdir -p $O; P=io.github.gorod91.vodsc2tv.uhd
foto() { adb exec-out screencap -p > $O/$1.png; }
adb install -r apk/*.apk
adb shell pm disable-user --user 0 com.android.vending >/dev/null
adb shell dumpsys webviewupdate | head -20 > $O/webview.txt
adb logcat -G 8M; adb logcat -c
adb shell am start -W -n $P/io.github.gorod91.vodsc2tv.MainActivity
# Appena acceso il simulatore i servizi di Google si aggiornano e il sistema chiude le app che li usano: si aspetta e si riapre.
sleep 45; adb shell am start -W -n $P/io.github.gorod91.vodsc2tv.MainActivity
sleep 25; foto 1-avvio
adb shell input keyevent DPAD_CENTER; sleep 6; foto 2-ok
adb shell input keyevent DPAD_DOWN; sleep 2; adb shell input keyevent DPAD_DOWN; sleep 2; foto 3-giu
adb shell input keyevent DPAD_CENTER; sleep 6; foto 4-ok
adb shell dumpsys SurfaceFlinger > $O/superfici.txt
adb shell dumpsys window | grep -iE "mCurrentFocus|embedded" > $O/fuoco.txt
adb shell input keyevent BACK; sleep 3; foto 5-indietro
adb logcat -b all -d | grep -iE "vodsc2tv|chromium|AndroidRuntime|SurfaceControlViewHost|libc |DEBUG|am_(kill|proc_died|crash)|lowmemory|webview" | tail -600 > $O/log.txt
true
