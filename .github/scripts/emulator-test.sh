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
  grep -E "FAILED|Assertion|Exception|Error|expected|Could not|tests completed" /tmp/ui.log | tail -20
  grep -h -A30 "<failure" app/build/outputs/androidTest-results/connected/debug/*.xml 2>/dev/null | head -50
fi
# The test saves its screenshots to shared storage (Pictures/Willow) so they survive the
# uninstall that connectedAndroidTest does at the end of the run.
rm -rf emulator-screenshots
mkdir -p emulator-screenshots
adb pull /sdcard/Pictures/Willow/. emulator-screenshots/ || true
echo "screenshots:"
ls -l emulator-screenshots | head -30
exit "$rc"
