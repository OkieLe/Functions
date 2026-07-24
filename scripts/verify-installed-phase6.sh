#!/usr/bin/env bash
set -Eeuo pipefail

readonly EXPECTED_API="36"
readonly EXPLORER_PACKAGE="io.github.ole.funcexplorer"
readonly PROVIDER_PACKAGE="io.github.ole.funcexplorer.smokeprovider"
readonly FUNCTION_ID="${PROVIDER_PACKAGE}.BaseExplorerSmokeAppFunctionService#proveCrossPackageExecution"
readonly EXPECTED_MARKER="APP_FUNCTIONS_EXPLORER_SMOKE_OK_V1"
readonly EXECUTE_PERMISSION="android.permission.EXECUTE_APP_FUNCTIONS"

fail() {
    local exit_code="$1" stage="$2"
    shift 2
    printf 'ERROR[%s]: %s\n' "$stage" "$*" >&2
    exit "$exit_code"
}

declare branch_revision="" lunch_target="" interactive_user="" source_commit=""
declare explorer_apk="" provider_apk="" bundle_root="" poll_interval_seconds=""
declare max_attempts="" report="" review_evidence=""

while (( $# > 0 )); do
    case "$1" in
        --branch-revision) branch_revision="${2:-}"; shift 2 ;;
        --lunch-target) lunch_target="${2:-}"; shift 2 ;;
        --interactive-user) interactive_user="${2:-}"; shift 2 ;;
        --source-commit) source_commit="${2:-}"; shift 2 ;;
        --explorer-apk) explorer_apk="${2:-}"; shift 2 ;;
        --provider-apk) provider_apk="${2:-}"; shift 2 ;;
        --bundle-root) bundle_root="${2:-}"; shift 2 ;;
        --poll-interval-seconds) poll_interval_seconds="${2:-}"; shift 2 ;;
        --max-attempts) max_attempts="${2:-}"; shift 2 ;;
        --report) report="${2:-}"; shift 2 ;;
        --review-evidence) review_evidence="${2:-}"; shift 2 ;;
        *) fail 64 INPUT_UNKNOWN "Unknown argument: $1" ;;
    esac
done

required_inputs=(
    branch_revision lunch_target interactive_user source_commit explorer_apk provider_apk
    bundle_root poll_interval_seconds max_attempts report review_evidence
)
required_flags=(
    branch-revision lunch-target interactive-user source-commit explorer-apk provider-apk
    bundle-root poll-interval-seconds max-attempts report review-evidence
)
for index in "${!required_inputs[@]}"; do
    name="${required_inputs[$index]}"
    [[ -n "${!name}" ]] || fail 64 INPUT_MISSING \
        "Required identity input is missing: --${required_flags[$index]}"
done

[[ "$interactive_user" =~ ^[0-9]+$ ]] \
    || fail 65 INPUT_INVALID "Interactive user must be a nonnegative integer"
[[ "$poll_interval_seconds" =~ ^[1-9][0-9]*$ ]] \
    || fail 65 INPUT_INVALID "Metadata poll interval must be a positive integer"
[[ "$max_attempts" =~ ^[1-9][0-9]*$ ]] \
    || fail 65 INPUT_INVALID "Metadata maximum attempts must be a positive integer"
[[ "$source_commit" =~ ^[0-9a-fA-F]{40}$ ]] \
    || fail 65 INPUT_INVALID "Source commit must be a full 40-character Git object ID"
for input_file in "$explorer_apk" "$provider_apk" "$review_evidence"; do
    [[ -f "$input_file" ]] || fail 65 INPUT_INVALID "Required evidence file is missing: $input_file"
done
[[ -d "$bundle_root" ]] || fail 65 INPUT_INVALID "Bundle root is missing: $bundle_root"

readonly ADB_BIN="${ADB_BIN:-adb}"
command -v "$ADB_BIN" >/dev/null 2>&1 \
    || [[ -x "$ADB_BIN" ]] \
    || fail 66 TOOL_MISSING "Required command is unavailable: $ADB_BIN"

devices="$("$ADB_BIN" devices | awk 'NR > 1 && NF >= 2 { print $1 " " $2 }')"
device_count="$(printf '%s\n' "$devices" | awk 'NF { count++ } END { print count + 0 }')"
[[ "$device_count" == "1" ]] \
    || fail 30 DEVICE_COUNT "Expected exactly one connected target, found $device_count"
read -r serial device_state <<<"$devices"
[[ "$device_state" == "device" ]] \
    || fail 30 DEVICE_STATE "Target $serial is not authorized and ready (state: $device_state)"

adb_shell() {
    "$ADB_BIN" -s "$serial" shell "$@"
}

api_level="$(adb_shell getprop ro.build.version.sdk | tr -d '\r')"
[[ "$api_level" == "$EXPECTED_API" ]] \
    || fail 31 API_LEVEL "Target $serial is API $api_level; API $EXPECTED_API is required"
boot_completed="$(adb_shell getprop sys.boot_completed | tr -d '\r')"
[[ "$boot_completed" == "1" ]] \
    || fail 32 BOOT "Target $serial has not completed boot"
actual_user="$(adb_shell am get-current-user | tr -d '\r')"
[[ "$actual_user" == "$interactive_user" ]] \
    || fail 33 USER "Target current user is $actual_user; approved interactive user is $interactive_user"
fingerprint="$(adb_shell getprop ro.build.fingerprint | tr -d '\r')"
[[ -n "$fingerprint" ]] || fail 33 FINGERPRINT "Target $serial returned an empty fingerprint"

service_output="$(adb_shell service check app_function 2>&1)" \
    || fail 34 APP_FUNCTION_SERVICE "App Functions service is unavailable on target $serial"
grep -Fq 'found' <<<"$service_output" \
    || fail 34 APP_FUNCTION_SERVICE "App Functions service is unavailable on target $serial"

explorer_path="$(adb_shell pm path --user "$interactive_user" "$EXPLORER_PACKAGE" | tr -d '\r')"
provider_path="$(adb_shell pm path --user "$interactive_user" "$PROVIDER_PACKAGE" | tr -d '\r')"
[[ "$explorer_path" == package:/product/priv-app/* ]] \
    || fail 35 PLACEMENT "Explorer is not installed under /product/priv-app for user $interactive_user"
[[ "$provider_path" == package:/product/* ]] \
    || fail 35 PLACEMENT "Smoke provider is not installed under /product for user $interactive_user"

permission_output=""
permission_status=0
permission_output="$(adb_shell pm check-permission "$EXECUTE_PERMISSION" "$EXPLORER_PACKAGE" 2>&1)" \
    || permission_status=$?
permission_output="$(tr -d '\r' <<<"$permission_output")"

package_dump="$(adb_shell dumpsys package "$EXPLORER_PACKAGE" 2>&1)" \
    || fail 36 PERMISSION "Explorer permission evidence is unavailable"
if [[ "$permission_status" == "0" && "$permission_output" == "granted" ]]; then
    permission_state="granted"
elif [[ "$permission_output" == "Unknown command: check-permission" ]]; then
    grep -Eq "^[[:space:]]*${EXECUTE_PERMISSION}: granted=true([,[:space:]]|$)" <<<"$package_dump" \
        || fail 36 PERMISSION "Explorer does not hold $EXECUTE_PERMISSION"
    permission_state="granted"
else
    fail 36 PERMISSION "Explorer does not hold $EXECUTE_PERMISSION"
fi

grep -Fq 'android.app.appfunctions.AppFunctionService' <<<"$package_dump" \
    || fail 37 VISIBILITY "Explorer installed manifest lacks scoped App Function service visibility"
grep -Fq 'QUERY_ALL_PACKAGES' <<<"$package_dump" \
    && fail 37 VISIBILITY "Explorer unexpectedly holds broad package visibility"

parse_package_uid() {
    sed -nE 's/^[[:space:]]*(userId|appId)=([0-9]+)[[:space:]]*$/\2/p' | head -1
}

explorer_uid="$(parse_package_uid <<<"$package_dump")"
provider_dump="$(adb_shell dumpsys package "$PROVIDER_PACKAGE" 2>&1)" \
    || fail 38 CROSS_PACKAGE_IDENTITY "Explorer and provider must have distinct nonempty UIDs"
provider_uid="$(parse_package_uid <<<"$provider_dump")"
[[ -n "$explorer_uid" && -n "$provider_uid" && "$explorer_uid" != "$provider_uid" ]] \
    || fail 38 CROSS_PACKAGE_IDENTITY "Explorer and provider must have distinct nonempty UIDs"

metadata=""
metadata_ready=false
for (( attempt = 1; attempt <= max_attempts; attempt++ )); do
    metadata="$(adb_shell cmd app_function list-app-functions 2>&1)" \
        || fail 39 METADATA_COMMAND "App Function metadata listing failed"
    if grep -Fq "$PROVIDER_PACKAGE" <<<"$metadata" && grep -Fq "$FUNCTION_ID" <<<"$metadata"; then
        metadata_ready=true
        break
    fi
    (( attempt == max_attempts )) || sleep "$poll_interval_seconds"
done
[[ "$metadata_ready" == "true" ]] \
    || fail 40 METADATA_INDEX "Exact smoke metadata was not indexed after $max_attempts bounded attempts"

declare -a review_contract=(
    "Readiness dashboard cards: PASS"
    "Scoped visibility card: PASS"
    "Enabled-state card: PASS"
    "Reviewed package: $PROVIDER_PACKAGE"
    "Reviewed function: $FUNCTION_ID"
    "Reviewed arguments: zero"
    "Authorized dispatch count: 1"
    "Result marker: $EXPECTED_MARKER"
    "Duplicate dispatch blocked: PASS"
    "Fresh review required: PASS"
)
for evidence in "${review_contract[@]}"; do
    grep -Fxq "$evidence" "$review_evidence" \
        || fail 41 HUMAN_REVIEW "Review evidence is missing exact line: $evidence"
done

for bundle_file in \
    Android.bp funcexplorer-product.mk permissions/privapp-permissions-funcexplorer.xml
do
    [[ -f "$bundle_root/$bundle_file" ]] \
        || fail 42 ARTIFACT "Bundle evidence file is missing: $bundle_file"
done

sha256() {
    shasum -a 256 "$1" | awk '{ print $1 }'
}

explorer_hash="$(sha256 "$explorer_apk")"
provider_hash="$(sha256 "$provider_apk")"
bp_hash="$(sha256 "$bundle_root/Android.bp")"
product_hash="$(sha256 "$bundle_root/funcexplorer-product.mk")"
allowlist_hash="$(sha256 "$bundle_root/permissions/privapp-permissions-funcexplorer.xml")"
completed_at="$(date -u '+%Y-%m-%dT%H:%M:%SZ')"

report_dir="$(dirname "$report")"
mkdir -p "$report_dir"
report_tmp="$(mktemp "$report_dir/.phase6-installed-report.XXXXXX")"
trap 'rm -f "${report_tmp:-}"' EXIT
{
    printf '# Phase 6 Installed Verification Report\n\n'
    printf '## Final status\n\n'
    printf '**PASS** — machine preflight and exact human review evidence passed for the recorded clean image.\n\n'
    printf 'This report, not host validation, is the installed-product evidence contract under D-17.\n\n'
    printf '## Acceptance identity\n\n'
    printf '| Evidence | Value |\n|---|---|\n'
    printf '| Branch revision | `%s` |\n' "$branch_revision"
    printf '| Lunch target | `%s` |\n' "$lunch_target"
    printf '| Interactive user | `%s` |\n' "$interactive_user"
    printf '| Fingerprint | `%s` |\n' "$fingerprint"
    printf '| Source commit | `%s` |\n' "$source_commit"
    printf '| App Functions service | `%s` |\n' "$service_output"
    printf '| Completed | `%s` |\n\n' "$completed_at"
    printf '## Installed evidence\n\n'
    printf '| Check | Evidence |\n|---|---|\n'
    printf '| Explorer placement | `%s` |\n' "$explorer_path"
    printf '| Provider placement | `%s` |\n' "$provider_path"
    printf '| Permission | `%s` |\n' "$permission_state"
    printf '| Explorer UID | `%s` |\n' "$explorer_uid"
    printf '| Provider UID | `%s` |\n' "$provider_uid"
    printf '| Metadata attempts | `%s` maximum, `%ss` interval |\n\n' "$max_attempts" "$poll_interval_seconds"
    printf '## Artifact SHA-256\n\n'
    printf '| Artifact | SHA-256 |\n|---|---|\n'
    printf '| Explorer APK | `%s` |\n' "$explorer_hash"
    printf '| Provider APK | `%s` |\n' "$provider_hash"
    printf '| Android.bp | `%s` |\n' "$bp_hash"
    printf '| Product fragment | `%s` |\n' "$product_hash"
    printf '| Permission allowlist | `%s` |\n\n' "$allowlist_hash"
    printf '## Human review and authorization\n\n'
    sed 's/^/- /' "$review_evidence"
} >"$report_tmp"
mv "$report_tmp" "$report"
report_tmp=""
trap - EXIT

printf 'PASS: installed Phase 6 evidence published atomically to %s\n' "$report"
