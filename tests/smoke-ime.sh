#!/usr/bin/env bash
set -euo pipefail
package=id.oskeys.keyboard
apk=dist/OSkeys-1.1.0.apk
mkdir -p smoke
adb install -r "$apk"
# Android 10 can update the IME list asynchronously after package installation.
adb shell am start -W -n "$package/.SettingsActivity" | tee smoke/activity.txt
grep -q 'Status: ok' smoke/activity.txt
ime=""
for i in $(seq 1 35); do
    adb shell ime list -a -s | tr -d '\r' > smoke/ime-list.txt
    ime="$(grep -E "^$package/" smoke/ime-list.txt | head -n 1 || true)"
    if [[ -n "$ime" ]]; then break; fi
    sleep 1
done
cat smoke/ime-list.txt
if [[ -z "$ime" ]]; then
    adb shell dumpsys package "$package" | tee smoke/package.txt
    adb shell cmd package query-services --brief -a android.view.InputMethod | tee smoke/services.txt || true
    adb logcat -d -s InputMethodManagerService PackageManager AndroidRuntime | tee smoke/ime-logcat.txt
    exit 1
fi
adb shell ime enable "$ime"
adb shell ime set "$ime"
adb shell settings get secure default_input_method | tr -d '\r' | tee smoke/default-ime.txt
grep -Fx "$ime" smoke/default-ime.txt
adb shell am start -W -n "$package/.SettingsActivity" | tee smoke/activity.txt
grep -q 'Status: ok' smoke/activity.txt
# Click the dedicated native, real system-keyboard test field (not the preview).
adb shell uiautomator dump /sdcard/oskeys.xml >/dev/null
adb pull /sdcard/oskeys.xml smoke/settings.xml >/dev/null
point="$(python3 - <<'PY'
import xml.etree.ElementTree as ET,re
root=ET.parse('smoke/settings.xml')
n=next(n for n in root.iter('node') if n.get('content-desc')=='Uji keyboard sistem')
x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds')))
print((x1+x2)//2,(y1+y2)//2)
PY
)"
adb shell input tap $point
for i in $(seq 1 20); do
    adb shell dumpsys input_method > smoke/input-method.txt
    if grep -Eq 'mInputShown=true|mIsInputViewShown=true' smoke/input-method.txt; then break; fi
    sleep 1
done
grep -Eq 'mInputShown=true|mIsInputViewShown=true' smoke/input-method.txt
grep -F "$ime" smoke/input-method.txt >/dev/null
adb exec-out screencap -p > smoke/keyboard-android10.png
adb shell uiautomator dump /sdcard/oskeys-ime.xml >/dev/null
adb pull /sdcard/oskeys-ime.xml smoke/keyboard.xml >/dev/null
# The system hierarchy sometimes omits IME windows. If exposed, verify a real QWERTY tap lands in the editor.
keypoint="$(python3 - <<'PY'
import xml.etree.ElementTree as ET,re
nodes=ET.parse('smoke/keyboard.xml').iter('node')
matches=[]
for n in nodes:
    if n.get('content-desc') in ('H','h') and n.get('clickable')=='true':
        coords=list(map(int,re.findall(r'\d+',n.get('bounds',''))))
        if len(coords)==4: matches.append(coords)
if matches:
    x1,y1,x2,y2=max(matches,key=lambda v:v[1])
    print((x1+x2)//2,(y1+y2)//2)
PY
)"
if [[ -n "$keypoint" ]]; then
    adb shell input tap $keypoint
    adb shell uiautomator dump /sdcard/oskeys-typed.xml >/dev/null
    adb pull /sdcard/oskeys-typed.xml smoke/typed.xml >/dev/null
    python3 - <<'PY'
import xml.etree.ElementTree as ET
nodes=ET.parse('smoke/typed.xml').iter('node')
assert any(n.get('content-desc')=='Uji keyboard sistem' and n.get('text','').lower()=='h' for n in nodes), 'IME key did not reach editor'
print('Real IME touch input passed')
PY
else
    echo "IME exposed no accessible H key; registration, activation, and visibility passed." | tee smoke/touch-note.txt
fi
echo "Android 10 IME smoke test passed."
