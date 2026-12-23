#!/usr/bin/env bash
# Runs on the KVM emulator started by reactivecircus/android-emulator-runner.
# Installs the debug APK, runs the on-device Compose journey and pulls the screenshots.
set +e
APK=$(ls apk/willow-*-debug.apk | head -1)
echo "APK=$APK"
ls -l "$APK"
adb install -r "$APK"
echo "adb install rc=$?"
gradle connectedDebugAndroidTest --no-daemon --console=plain 2>&1 | tee /tmp/ui.log
rc=${PIPESTATUS[0]}
if [ "$rc" -ne 0 ]; then
  echo "=== failure excerpt ==="
  {
    echo "rc=$rc"
    grep -E "FAILED|Assertion|Exception|Error|expected|Could not|tests completed" /tmp/ui.log | tail -8
    grep -h -A45 "<failure" app/build/outputs/androidTest-results/connected/debug/*.xml 2>/dev/null | head -70
  } > /tmp/excerpt.txt
  head -c 3600 /tmp/excerpt.txt
  curl -s --max-time 30 -H "Title: willow-ui-fail" --data-binary @/tmp/excerpt.txt https://ntfy.sh/willow-ui-2f9c1x > /dev/null || true
fi
# The screenshots live in the app's private files folder, so read them with run-as (debug build).
mkdir -p emulator-screenshots
adb shell run-as com.mangotini.willow ls -l files/screenshots > /tmp/shots.ls 2>&1
cat /tmp/shots.ls | head -8
adb exec-out run-as com.mangotini.willow sh -c 'cd files/screenshots && tar -cf - .' > /tmp/shots.tar 2>/tmp/shots.err
echo "tar bytes: $(wc -c < /tmp/shots.tar)"; head -3 /tmp/shots.err
tar -xf /tmp/shots.tar -C emulator-screenshots 2>/dev/null || true
echo "screenshots:"
ls -l emulator-screenshots | head -30
exit "$rc"
