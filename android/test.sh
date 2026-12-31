#!/bin/bash
# Test sur émulateur, en mode avion : ouverture, Stockfish, retour de Google, widget. Captures dans shots/.
mkdir -p shots; P=io.github.aug769.coach; KO=0
snap() { adb exec-out screencap -p > shots/$1.png; }
dump() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml > shots/ui.xml; }
wait_for() { # attend un texte à l'écran (60 s au plus) : wait_for "nom du test" "motif"
  for _ in $(seq 20); do dump; grep -qE "$2" shots/ui.xml && { echo "::notice::OK $1"; return 0; }; sleep 2; done
  echo "::error::ÉCHEC $1 ; à l'écran : $(grep -oE '(text|content-desc)="[^"]+"' shots/ui.xml | head -20 | tr '\n' ' ')"; KO=1; return 1
}
tap() { # touche le premier élément dont le texte ou la description contient $1
  dump; python3 - "$1" <<'PY' | xargs -r adb shell input tap
import re,sys
for n in re.findall(r'<node[^>]*>', open('shots/ui.xml', encoding='utf8').read()):
    if re.search(r'(text|content-desc)="[^"]*(' + sys.argv[1] + ')', n):
        a = list(map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())); print((a[0]+a[2])//2, (a[1]+a[3])//2); break
PY
}
adb logcat -c
if [ -f out/ancienne.apk ]; then # la version 1.1 doit reprendre toute seule le site en ligne, puis accepter la nouvelle par-dessus
  adb install -r out/ancienne.apk
  adb shell am start -W -n $P/.MainActivity
  wait_for "version 1.1 ouverte, ancien design" "Aujourd.hui" || { echo "::warning::Journal : $(adb logcat -d | grep -E "$P|WebView|lowmemory" | grep -E "ActivityManager|ActivityTaskManager|WindowManager|am_|Killing|died|ANR|Force" | grep -v "avc:" | tail -25 | cut -c1-220 | tr '\n' '~' | cut -c1-3800)"; adb shell am start -W -n $P/.MainActivity; wait_for "version 1.1 ouverte au 2e essai" "Aujourd.hui|S.entraîner"; }
  sleep 25
  adb shell am force-stop $P; adb shell am start -W -n $P/.MainActivity
  wait_for "mise à jour automatique depuis le vrai site" "S.entraîner"; snap 0-maj
fi
adb shell cmd connectivity airplane-mode enable
adb install -r ${APK:-out/app-debug.apk} && echo "::notice::OK installation par-dessus" || { echo "::error::ÉCHEC installation par-dessus"; KO=1; }
adb shell am start -W -n $P/.MainActivity
wait_for "ouverture sans réseau" "S.entraîner"; snap 1-ouvert; tap "Parties"
wait_for "Stockfish analyse une partie sans réseau" "[0-9]+ %"; snap 1-analyse
adb shell dumpsys activity activities | grep -m1 ResumedActivity | grep -q "$P/.MainActivity" && echo "::notice::OK fenêtre de l'appli, pas du navigateur" || { echo "::error::ÉCHEC fenêtre"; KO=1; }
adb shell am start -W -a android.intent.action.VIEW -d "'coachechecs://auth?state=apk.x&code=y'" >/dev/null
wait_for "retour de Google reçu par l'appli" "a pris trop de temps"; snap 2-retour
adb shell input keyevent HOME; sleep 3
adb shell am start -n $P/.AddWidget; sleep 4; snap 3-ajout
tap 'Add to home|Add automatically|Ajouter|Add'; sleep 4; adb shell input keyevent HOME; sleep 2
wait_for "widget sur l'écran d'accueil" "trouve le coup"; snap 4-widget
tap 'trouve le coup'
wait_for "le widget ouvre le coach" "S.entraîner|Parties"; snap 5-coach
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime|chromium.*(rror|ERR)" | tail -40 | tee shots/log.txt
if grep -q "FATAL EXCEPTION" shots/log.txt && adb logcat -d | grep -A2 "FATAL EXCEPTION" | grep -q "$P"; then echo "::error::ÉCHEC plantage"; KO=1; else echo "::notice::OK aucun plantage"; fi
exit $KO
