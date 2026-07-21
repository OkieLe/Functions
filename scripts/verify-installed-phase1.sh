#!/usr/bin/env bash

set -Eeuo pipefail

readonly PACKAGE_NAME="io.github.ole.todo"
readonly FUNCTION_ID="io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo"
readonly EXPECTED_API="36"
readonly DEFAULT_APK="app/build/outputs/apk/debug/app-debug.apk"
readonly DUE_DATE="2030-01-02"

fail() {
    printf 'ERROR: %s\n' "$*" >&2
    exit 1
}

require_command() {
    command -v "$1" >/dev/null 2>&1 || fail "Required command not found: $1"
}

utc_now() {
    date -u '+%Y-%m-%dT%H:%M:%SZ'
}

require_command adb
require_command awk
require_command grep
require_command python3
require_command shasum

readonly APK_PATH="${1:-$DEFAULT_APK}"
[[ -f "$APK_PATH" ]] || fail "Debug APK not found at $APK_PATH; build it before running this verifier"

devices="$(adb devices | awk 'NR > 1 && NF >= 2 { print $1 " " $2 }')"
device_count="$(printf '%s\n' "$devices" | awk 'NF { count++ } END { print count + 0 }')"
[[ "$device_count" == "1" ]] || fail "Expected exactly one connected target, found $device_count"

read -r serial device_state <<<"$devices"
[[ "$device_state" == "device" ]] || fail "Target $serial is not authorized and ready (state: $device_state)"

api_level="$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')"
[[ "$api_level" == "$EXPECTED_API" ]] || fail "Target $serial is API $api_level; API $EXPECTED_API is required"

boot_completed="$(adb -s "$serial" shell getprop sys.boot_completed | tr -d '\r')"
[[ "$boot_completed" == "1" ]] || fail "Target $serial has not completed boot (sys.boot_completed=$boot_completed)"

fingerprint="$(adb -s "$serial" shell getprop ro.build.fingerprint | tr -d '\r')"
[[ -n "$fingerprint" ]] || fail "Target $serial returned an empty build fingerprint"

# API 36 prints valid help but exits 255, so capability text is the reliable
# success signal; transport/service failures do not contain both commands.
app_function_help="$(adb -s "$serial" shell cmd app_function help 2>&1 || true)"
grep -Fq 'list-app-functions' <<<"$app_function_help" || fail "App Functions shell does not support metadata listing"
grep -Fq 'execute-app-function' <<<"$app_function_help" || fail "App Functions shell does not support execution"

install_timestamp="$(utc_now)"
install_output="$(adb -s "$serial" install -r "$APK_PATH")" || fail "APK installation failed"
grep -Fq 'Success' <<<"$install_output" || fail "APK installation did not report success"

metadata_timestamp=""
metadata_json=""
for attempt in 1 2 3 4 5 6 7 8 9 10; do
    metadata_json="$(adb -s "$serial" shell cmd app_function list-app-functions)" || fail "App Function metadata listing failed"
    if grep -Fq "\"$PACKAGE_NAME\"" <<<"$metadata_json" && grep -Fq "$FUNCTION_ID" <<<"$metadata_json"; then
        metadata_timestamp="$(utc_now)"
        break
    fi
    if [[ "$attempt" != "10" ]]; then
        sleep 1
    fi
done
[[ -n "$metadata_timestamp" ]] || fail "Installed metadata did not list $FUNCTION_ID for $PACKAGE_NAME"

invocation_suffix="$(date -u '+%Y%m%dT%H%M%SZ')"
description="Phase 1 installed $invocation_suffix"
parameters="{\"description\":\"$description\",\"dueDate\":\"$DUE_DATE\"}"

activity_closed_timestamp="$(utc_now)"
adb -s "$serial" shell am force-stop "$PACKAGE_NAME" >/dev/null || fail "Could not close Todo - AI before invocation"

invocation_timestamp="$(utc_now)"
remote_command="cmd app_function execute-app-function --package $PACKAGE_NAME --function '$FUNCTION_ID' --parameters '$parameters'"
result_json="$(adb -s "$serial" shell "$remote_command")" || fail "Installed createTodo invocation failed"

parsed_result="$(python3 -c '
import json
import re
import sys

try:
    payload = json.load(sys.stdin)
    result = payload["androidAppfunctionsReturnValue"][0]
    todo_id = result["todoId"][0]
    description = result["description"][0]
    due_date = result["dueDate"][0]
    completed = result["completed"][0]
except (KeyError, IndexError, TypeError, ValueError, json.JSONDecodeError) as error:
    raise SystemExit(f"Unrecognized structured result: {error}")

if not re.fullmatch(r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}", todo_id):
    raise SystemExit("Returned todoId is not a UUID")
if description != sys.argv[1] or due_date != sys.argv[2] or completed is not False:
    raise SystemExit("Returned Todo fields do not match the invocation")
print(todo_id, description, due_date, str(completed).lower(), sep="\t")
' "$description" "$DUE_DATE" <<<"$result_json")" || fail "createTodo returned an invalid structured result"

IFS=$'\t' read -r returned_id returned_description returned_due_date returned_completed <<<"$parsed_result"

first_reopen_timestamp="$(utc_now)"
adb -s "$serial" shell am start -W -n "$PACKAGE_NAME/.ui.MainActivity" >/dev/null || fail "Could not reopen Todo - AI"

printf '%s\n' \
    'INSTALLED PHASE 1 EVIDENCE' \
    "Target serial: $serial" \
    "API level: $api_level" \
    "Boot completed: $boot_completed" \
    "Target fingerprint: $fingerprint" \
    "APK path: $APK_PATH" \
    "APK SHA-256: $(shasum -a 256 "$APK_PATH" | awk '{ print $1 }')" \
    "Install timestamp: $install_timestamp" \
    "Metadata timestamp: $metadata_timestamp" \
    "Package name: $PACKAGE_NAME" \
    "Function ID: $FUNCTION_ID" \
    "Input description: $description" \
    "Input due date: $DUE_DATE" \
    "Activity closed timestamp: $activity_closed_timestamp" \
    "Invocation timestamp: $invocation_timestamp" \
    "Returned stable ID: $returned_id" \
    "Returned description: $returned_description" \
    "Returned due date: $returned_due_date" \
    "Returned completed: $returned_completed" \
    "First reopen launched timestamp: $first_reopen_timestamp" \
    'NEXT: Visually correlate the reopened row before recording PASS. Do not infer reboot persistence.'
