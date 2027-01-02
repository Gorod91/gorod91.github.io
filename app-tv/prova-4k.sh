#!/bin/bash
# Prova dell'app 4K sul simulatore: video e pagina vera, con l'interfaccia a 1080p e poi a 4K. Foto e misure in /tmp/o.
O=/tmp/o/android-$1; mkdir -p $O; P=io.github.gorod91.vodsc2tv
foto() { adb exec-out screencap -p > $O/$1.png; }
apri() { adb shell am start -W -n $P/io.github.gorod91.vodsc2tv.MainActivity; }
adb install -r apk/*.apk
apri
# Appena acceso il simulatore i servizi di Google si aggiornano e il sistema chiude le app che li usano: si aspetta e si riapre.
sleep 40
giro() {
  # Il video e' nostro (src/debug/assets), con un bordo rosso: YouTube sui simulatori online non si lascia vedere.
  adb shell pm clear $P; adb logcat -c
  adb shell am start -W --ez video true -n $P/io.github.gorod91.vodsc2tv.MainActivity; sleep 20; foto $1-1-video
  adb shell dumpsys SurfaceFlinger > $O/$1-superfici.txt; adb shell am force-stop $P
  # La pagina vera si apre soltanto, senza foto: il ramo e' pubblico e si leggerebbero i profili.
  apri; sleep 14
  adb logcat -d | grep -iE "vodsc2tv|chromium|AndroidRuntime|libc " | tail -200 > $O/$1-log.txt
  adb shell am force-stop $P
}
giro hd
adb shell wm size 3840x2160; adb shell wm density 640; sleep 3
giro uhd
true
