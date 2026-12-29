#!/bin/bash
# Prova dell'app 4K sul simulatore: schermata, controllo a righe e video, con l'interfaccia a 1080p e poi a 4K. Foto e misure in /tmp/o.
O=/tmp/o/android-$1; mkdir -p $O; P=io.github.gorod91.vodsc2tv.uhd
foto() { adb exec-out screencap -p > $O/$1.png; }
tasto() { adb shell input keyevent $1; sleep ${2:-2}; }
apri() { adb shell am start -W -n $P/io.github.gorod91.vodsc2tv.MainActivity; }
adb install -r apk/*.apk
apri
# Appena acceso il simulatore i servizi di Google si aggiornano e il sistema chiude le app che li usano: si aspetta e si riapre.
sleep 40
giro() {
  adb shell pm clear $P; adb logcat -c; apri; sleep 14
  # Entra nel primo profilo ma apre solo le prove 4K, che non salvano nulla. Niente foto dove si leggono i profili: il ramo e' pubblico.
  tasto DPAD_CENTER 5
  tasto DPAD_RIGHT; tasto DPAD_CENTER 3; foto $1-2-righe; tasto BACK
  tasto DPAD_LEFT; tasto DPAD_CENTER 22; foto $1-3-video
  adb shell dumpsys SurfaceFlinger > $O/$1-superfici.txt; adb shell dumpsys display | grep -iE "mBaseDisplayInfo|mOverrideDisplayInfo" > $O/$1-schermo.txt
  tasto DPAD_DOWN; foto $1-4-comandi
  adb logcat -d | grep -iE "vodsc2tv|chromium|AndroidRuntime|libc " | tail -200 > $O/$1-log.txt
  adb shell am force-stop $P
}
giro hd
adb shell wm size 3840x2160; adb shell wm density 640; sleep 3
giro uhd
true
