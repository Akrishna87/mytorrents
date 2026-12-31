set -euo pipefail
P=io.github.akrishna87.mytorrents
api=$(adb shell getprop ro.build.version.sdk | tr -d '\r'); echo "ANDROID API $api"
adb install published.apk; adb shell am start -W -n $P/.MainActivity; sleep 5
adb install -r new1.apk; echo "OK public key -> private key"
adb install -r new2.apk; echo "OK private key -> next private-key build"
if adb install -r plain.apk > out.txt 2>&1; then r=accepted; else r=refused; fi
cat out.txt; echo "OK a build with only the public key is $r"
if [ "$api" -ge 28 ]; then [ $r = refused ]; grep -q INSTALL_FAILED_UPDATE_INCOMPATIBLE out.txt; fi
adb logcat -c || true; adb shell am start -W -n $P/.MainActivity; sleep 8; adb shell pidof $P
if adb logcat -d | grep -A2 "FATAL EXCEPTION" | grep "$P"; then exit 1; fi
echo "ROTATION OK on API $api"
