#!/bin/bash
# Test sur émulateur : pose le widget, change de position, ouvre le coach. Captures dans shots/.
mkdir -p shots; P=io.github.aug769.coach
snap() { adb exec-out screencap -p > shots/$1.png; }
tap() { # touche le premier élément dont le texte ou la description contient $1
  adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml > shots/ui.xml
  python3 - "$1" <<'PY' | xargs -r adb shell input tap
import re,sys
for n in re.findall(r'<node[^>]*>', open('shots/ui.xml', encoding='utf8').read()):
    if re.search(r'(text|content-desc)="[^"]*(' + sys.argv[1] + ')', n):
        a = list(map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())); print((a[0]+a[2])//2, (a[1]+a[3])//2); break
PY
}
adb logcat -c
adb install -r ${APK:-out/app-debug.apk}
adb shell input keyevent HOME; sleep 3
adb shell am start -n $P/.AddWidget; sleep 4; snap 1-ajout
tap 'Add to home|Add automatically|Ajouter|Add'; sleep 5; adb shell input keyevent HOME; sleep 3; snap 2-widget
adb shell dumpsys appwidget | grep -A3 "$P" | head -20 | tee shots/appwidget.txt
tap 'Autre'; sleep 3; snap 3-autre
tap 'trouve le coup'; sleep 12; snap 4-ouvert
for t in 'Use without an account|without an account|Accept' 'No thanks|Not now' 'Got it'; do tap "$t"; sleep 4; done; sleep 8; snap 5-coach
adb shell dumpsys activity activities | grep -m5 -i 'ResumedActivity' | tee shots/activity.txt
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime|$P" | tail -60 > shots/log.txt
! grep -A3 "FATAL EXCEPTION" shots/log.txt | grep "$P"
