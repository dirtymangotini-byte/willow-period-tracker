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
adb exec-out run-as com.mangotini.willow tar -cf - -C files/screenshots . 2>/dev/null | tar -xf - -C emulator-screenshots 2>/dev/null || true
echo "screenshots:"
ls -l emulator-screenshots | head -30
exit "$rc"
