#!/usr/bin/env bash

set -Eeuo pipefail

readonly SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
readonly EXPECTED_API_LEVEL="36"

fail() {
    printf 'ERROR: %s\n' "$*" >&2
    exit 1
}

require_api_36_device() {
    command -v adb >/dev/null 2>&1 || fail "Required command not found: adb"

    local devices device_count serial state api_level boot_completed
    devices="$(adb devices | awk 'NR > 1 && NF >= 2 { print $1 " " $2 }')"
    device_count="$(printf '%s\n' "$devices" | awk 'NF { count++ } END { print count + 0 }')"
    [[ "$device_count" == "1" ]] || fail "Expected exactly one connected API 36 target, found $device_count"

    read -r serial state <<<"$devices"
    [[ "$state" == "device" ]] || fail "Target $serial is not authorized and ready (state: $state)"
    api_level="$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')"
    [[ "$api_level" == "$EXPECTED_API_LEVEL" ]] || fail "Target $serial is API $api_level; API $EXPECTED_API_LEVEL is required"
    boot_completed="$(adb -s "$serial" shell getprop sys.boot_completed | tr -d '\r')"
    [[ "$boot_completed" == "1" ]] || fail "Target $serial has not completed boot"
}

require_api_36_device
cd "$REPO_ROOT"

# PublicHostFlowTest: public host protocol via normal test-scoped project variants.
# ApiBoundaryTest: portable API and fixture isolation regression coverage.
# AndroidSdkAbiTest: read-only inspection of the normally assembled release AAR.
# DiagnosticHistoryStorageTest: privacy defaults plus bounded, filtered cursor behavior.
# AndroidInvocationNoRetryTest: exact one-attempt bridge behavior.
# DiagnosticHistoryPersistenceTest: SDK-owned API-36 v1→v2 connected migration gate.
./gradlew \
    :agent-sdk-host-fixture:testDebugUnitTest \
    :agent-sdk-api:test \
    :agent-sdk-android:bundleReleaseAar \
    :agent-sdk-android:testDebugUnitTest \
    :agent-sdk-android:connectedDebugAndroidTest
