#!/usr/bin/env bash
# Runs the device tests (AGENTS.md L13) on one phone or emulator, and says whether they passed.
#
#   scripts/device/run-device-tests.sh <serial> [path to an encri debug APK]
#
# With encri installed, AgainstEncriTest drives encri's own screens to unlock the vault and let the
# test in, and it needs the vault's passphrase for that, in ENCRI_PASSPHRASE. The screen must be on
# and not behind a secure keyguard. Without encri, that class skips and the stand-in suite still runs.
#
# Not connectedDebugAndroidTest, for two reasons, both measured in encri: it uninstalls the test APK
# when it finishes, which drops the grant encri keeps for this install (encri D120 keys a grant on
# the install), and over wireless adb its exit status says failed when every test passed. So the APK
# is installed with -r, which keeps the grant, and the runner's own summary decides.
#
# LeasesAcrossAppsTest needs a second app (L29): the same test APK built again under another package, a
# different uid to encri. It runs in that app between AgainstEncriTest, which leaves this app holding a lease,
# and a last check here that the lease outlived the other app's lock.
#
# ADB overrides the adb command, e.g. ADB="adb -P 5038" for a phone on the host's USB (encri's notes).
set -euo pipefail

serial=${1:?usage: run-device-tests.sh <serial> [encri-debug.apk]}
encri_apk=${2:-}
# shellcheck disable=SC2206 # ADB may carry arguments of its own, as ADB="adb -P 5038".
adb=(${ADB:-adb} -s "$serial")
root=$(cd "$(dirname "$0")/../.." && pwd)
apk="$root/encri-client/build/outputs/apk/androidTest/debug/encri-client-debug-androidTest.apk"
first=com.systemhalted.encri.client.test
another=com.systemhalted.encri.client.test.another

if [ -n "$encri_apk" ]; then "${adb[@]}" install -r "$encri_apk" > /dev/null; fi
(cd "$root" && ./gradlew --quiet :encri-client:assembleDebugAndroidTest)
"${adb[@]}" install -r -t "$apk" > /dev/null
(cd "$root" && ./gradlew --quiet :encri-client:assembleDebugAndroidTest -PdeviceTestPackage="$another")
"${adb[@]}" install -r -t "$apk" > /dev/null
"${adb[@]}" shell input keyevent KEYCODE_WAKEUP

args=()
if [ -n "${ENCRI_PASSPHRASE:-}" ]; then
  case "$ENCRI_PASSPHRASE" in *\'*) echo "run-device-tests: a passphrase with a ' cannot be passed through adb shell" >&2; exit 2 ;; esac
  args=(-e encriPassphrase "'$ENCRI_PASSPHRASE'")
fi

report=$(mktemp)
trap 'rm -f "$report"' EXIT
status=0
leases=LeasesAcrossAppsTest
for run in "$first CrossProcessTest" "$first AgainstEncriTest" \
  "$another $leases#anotherAppsLeaseOpensNothingHereAndALockHereEndsOnlyThisAppsOwn" \
  "$first $leases#thisAppsLeaseOutlivesAnotherAppsLock"; do
  read -r package class <<< "$run"
  # One class per run: a comma-separated list of classes has been seen to run only the first (encri's notes).
  "${adb[@]}" shell am instrument -w -r "${args[@]}" \
    -e class "com.systemhalted.encri.client.device.$class" "$package/androidx.test.runner.AndroidJUnitRunner" \
    > "$report" 2>&1 || true
  class=${class%%#*}${package#"$first"}
  failed=$(grep -c 'INSTRUMENTATION_STATUS_CODE: -2' "$report" || true)
  skipped=$(grep -c 'INSTRUMENTATION_STATUS_CODE: -4' "$report" || true)
  if grep -q '^OK (' "$report"; then
    printf '%-28s %s, %s skipped\n' "$class" "$(grep '^OK (' "$report")" "$skipped"
    if [ "$skipped" != 0 ]; then grep -m1 'AssumptionViolatedException' "$report" | sed 's/^.*Exception: /  because: /'; fi
  else
    printf '%-28s FAILED: %s failed\n' "$class" "$failed"
    grep -E 'test=|stack=' "$report" | grep -B1 'stack=' | grep -v '^--' | head -20
    status=1
  fi
done
exit $status
