set -euo pipefail
P=io.github.akrishna87.mytorrents
mkdir -p out
api=$(adb shell getprop ro.build.version.sdk | tr -d '\r'); echo "ANDROID API $api"
look() { # is the app drawn, alive and not crashed?
  adb shell am start -n $P/.MainActivity; sleep 12
  timeout 30 adb exec-out screencap -p > out/$1.png || true
  timeout 40 adb shell uiautomator dump /sdcard/ui.xml || true; timeout 20 adb pull /sdcard/ui.xml out/$1.xml || true
  echo "SCREEN $1: $(grep -o 'text="[^"]\+"' out/$1.xml | head -8 | tr '\n' ' ')"
  adb logcat -d > out/$1.log; grep -A12 "FATAL EXCEPTION\|ANR in\|torrent engine" out/$1.log | head -40 || true
  adb shell pidof $P
}
adb install published.apk; look 1-published
adb shell pm grant $P android.permission.WRITE_EXTERNAL_STORAGE; adb shell input keyevent KEYCODE_BACK; look 2-granted
adb install -r new1.apk; echo "OK public key -> private key"
adb install -r new2.apk; echo "OK private key -> next private-key build"
if adb install -r plain.apk > out.txt 2>&1; then r=accepted; else r=refused; fi
cat out.txt; echo "OK a build with only the public key is $r"
look 3-after
grep -q "No torrents yet" out/3-after.xml
echo "ROTATION OK on API $api"
