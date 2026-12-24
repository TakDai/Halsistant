#!/bin/bash
# Déroulé dans l'émulateur : une photo à chaque étape.
A=fr.tombigot.halsistant; mkdir -p photos; J=photos/journal.txt; : > $J
photo(){ sleep "${2:-3}"; adb exec-out screencap -p > "photos/$1.png"; echo "$1 : $(adb shell dumpsys activity activities | grep -m1 -E 'ResumedActivity' | tr -d '\r')" >> $J; }
adb logcat -c; adb shell settings put global window_animation_scale 0
adb install -r app/build/outputs/apk/release/app-release.apk >> $J 2>&1
adb shell am start -W -n $A/.Accueil >> $J; photo 1-adresse 5
adb shell input tap 300 1300; adb shell input text 'pasuneadresse'; adb shell input keyevent 66; photo 2-refusee
for _ in $(seq 14); do adb shell input keyevent 67; done
adb shell input text '10.0.2.2:8443/hub'; adb shell input keyevent 66; photo 3-panneau 6
adb shell am start -W -n $A/.Accueil -a android.intent.action.VIEW --es ecran cameras >> $J; photo 4-cameras
adb shell am start -W -n $A/.Accueil -a android.intent.action.VIEW --es ecran "pirate" >> $J; photo 5-inconnu
adb shell input keyevent 4; photo 6-retour
adb shell input keyevent 4; photo 7-quitte
adb shell am start -W -n $A/.Accueil >> $J; photo 8-revenu
adb shell am start -W -n $A/.Accueil -a android.intent.action.VIEW --es ecran parler >> $J; photo 9-parler 4
adb shell am force-stop $A
adb shell am start -W -n $A/.Accueil -a android.intent.action.VIEW --es ecran maison >> $J; photo 10-raccourci-a-froid 6
adb shell am start -W -n $A/.Accueil -a android.intent.action.VIEW --es ecran projets >> $J; photo 11-lien-externe 6
pkill -f essai/serveur.py; adb shell am force-stop $A
adb shell am start -W -n $A/.Accueil >> $J; photo 12-panne 6
adb shell dumpsys shortcut | grep -A40 "$A" | grep -E 'id=|shortLabel' | head -12 >> $J
adb logcat -d | grep -E "AndroidRuntime|FATAL|$A" | tail -60 > photos/logcat.txt
