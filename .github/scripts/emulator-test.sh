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
  { echo "rc=$rc"; grep -E "FAILED|Assertion|Exception|Error|expected|Could not|tests completed|> Task|at com.mangotini|junit" /tmp/ui.log | tail -50; } > /tmp/excerpt.txt
  cat /tmp/excerpt.txt
  curl -s --max-time 30 -H "Title: willow-ui-fail" --data-binary @/tmp/excerpt.txt https://ntfy.sh/willow-ui-2f9c1x > /dev/null || true
fi
mkdir -p emulator-screenshots
adb pull /sdcard/Android/data/com.mangotini.willow/files/screenshots/. emulator-screenshots/ || true
echo "screenshots:"
ls -l emulator-screenshots | head -30
exit "$rc"
