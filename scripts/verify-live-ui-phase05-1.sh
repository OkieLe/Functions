#!/usr/bin/env bash

set -Eeuo pipefail

readonly PACKAGE_NAME="io.github.ole.todo"
readonly MAIN_ACTIVITY="io.github.ole.todo/.ui.MainActivity"
readonly FUNCTION_PREFIX="io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#"
readonly EXPECTED_API="36"
readonly DEFAULT_APK="app/build/outputs/apk/debug/app-debug.apk"
readonly DEFAULT_REPORT=".planning/phases/05.1-address-milestone-audit-tech-debt/05.1-INSTALLED-REPORT.md"
readonly FIXED_BUILD_MANIFEST=".planning/phases/05.1-address-milestone-audit-tech-debt/05.1-FIXED-BUILD.md"
readonly DEFAULT_JAVA_HOME="/opt/homebrew/Cellar/openjdk@21/21.0.11/libexec/openjdk.jdk/Contents/Home"
readonly STATE_FILE="${PHASE05_1_STATE_FILE:-${TMPDIR:-/tmp}/functions-todo-phase05-1-${USER:-user}.json}"

readonly CREATE_ID="${FUNCTION_PREFIX}createTodo"
readonly COMPLETE_ID="${FUNCTION_PREFIX}completeTodo"
readonly DELETE_ID="${FUNCTION_PREFIX}deleteTodo"
readonly RESCHEDULE_ID="${FUNCTION_PREFIX}changeTodoDueDate"
readonly LIST_BEFORE_ID="${FUNCTION_PREFIX}listTodosBefore"
readonly SEARCH_ID="${FUNCTION_PREFIX}searchTodos"

readonly CREATE_DESCRIPTION="P051 live create"
readonly DUPLICATE_DESCRIPTION="P051 duplicate exact row"
readonly DELETE_DESCRIPTION="P051 live delete"
readonly DEADLINE_BEFORE_DESCRIPTION="P051 deadline before"
readonly DEADLINE_BOUNDARY_DESCRIPTION="P051 deadline boundary"
readonly SEARCH_DESCRIPTION="P051 Unicode Café recovery"
readonly RECOVERY_DESCRIPTION="P051 failure recovery"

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

make_params() {
    (( $# % 2 == 0 )) || fail "make_params requires key/value pairs"
    python3 -c '
import json, sys
items = sys.argv[1:]
print(json.dumps(dict(zip(items[0::2], items[1::2], strict=True)), separators=(",", ":")))
' "$@"
}

state_init() {
    python3 -c 'import json, pathlib, sys; pathlib.Path(sys.argv[1]).write_text(json.dumps({}), encoding="utf-8")' "$STATE_FILE"
}

state_set() {
    local key="$1" value="$2"
    python3 -c '
import json, pathlib, sys
path = pathlib.Path(sys.argv[1])
data = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {}
data[sys.argv[2]] = sys.argv[3]
temporary = path.with_suffix(path.suffix + ".tmp")
temporary.write_text(json.dumps(data, sort_keys=True), encoding="utf-8")
temporary.replace(path)
' "$STATE_FILE" "$key" "$value"
}

state_get() {
    local key="$1"
    [[ -f "$STATE_FILE" ]] || fail "No prepared Phase 05.1 state. Run prepare first."
    python3 -c '
import json, pathlib, sys
data = json.loads(pathlib.Path(sys.argv[1]).read_text(encoding="utf-8"))
value = data.get(sys.argv[2])
if not isinstance(value, str) or not value:
    raise SystemExit(f"Missing prepared state: {sys.argv[2]}")
print(value)
' "$STATE_FILE" "$key"
}

device_inventory() {
    adb devices | awk 'NR > 1 && NF >= 2 { print $1 " " $2 }'
}

select_exact_target() {
    local devices device_count device_state
    devices="$(device_inventory)"
    device_count="$(printf '%s\n' "$devices" | awk 'NF { count++ } END { print count + 0 }')"
    [[ "$device_count" == "1" ]] || fail "Expected exactly one connected target, found $device_count"
    read -r serial device_state <<<"$devices"
    [[ "$device_state" == "device" ]] || fail "Target $serial is not authorized and ready (state: $device_state)"
    api_level="$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')"
    [[ "$api_level" == "$EXPECTED_API" ]] || fail "Target $serial is API $api_level; API $EXPECTED_API is required"
    [[ "$(adb -s "$serial" shell getprop sys.boot_completed | tr -d '\r')" == "1" ]] \
        || fail "Target $serial has not completed boot"
}

assert_prepared_target() {
    local prepared_serial
    select_exact_target
    prepared_serial="$(state_get serial)"
    [[ "$serial" == "$prepared_serial" ]] || fail "Prepared target was $prepared_serial, current target is $serial"
    adb -s "$serial" shell pm path "$PACKAGE_NAME" | grep -Fq 'package:' \
        || fail "$PACKAGE_NAME is no longer installed"
}

assert_foreground() {
    local resumed
    resumed="$(adb -s "$serial" shell dumpsys activity activities \
        | grep -E 'mResumedActivity|topResumedActivity' || true)"
    [[ "$resumed" == *"$PACKAGE_NAME"* && "$resumed" == *"MainActivity"* ]] \
        || fail "Todo MainActivity is not the resumed foreground activity: ${resumed:-none}"
}

launch_and_assert_foreground() {
    adb -s "$serial" shell am start -W -n "$MAIN_ACTIVITY" >/dev/null \
        || fail "Could not launch $MAIN_ACTIVITY"
    assert_foreground
}

json_assert() {
    local mode="$1"
    shift
    python3 -c '
import json, re, sys
mode, *expected = sys.argv[1:]
raw = sys.stdin.read()
if mode == "error":
    category = expected[0]
    codes = {"INVALID_ARGUMENT": "1001", "ELEMENT_NOT_FOUND": "1500"}
    normalized = re.sub(r"[^A-Z0-9]", "", raw.upper())
    if category.replace("_", "") not in normalized and not re.search(rf"\bcode\s+{codes[category]}\b", raw, re.I):
        raise SystemExit(f"Expected typed failure {category}, got: {raw!r}")
    print(raw.strip())
    raise SystemExit(0)
payload = json.loads(raw)
def one(value, name):
    if not isinstance(value, list) or len(value) != 1:
        raise SystemExit(f"{name} must be a one-element list")
    return value[0]
def returned():
    return one(payload.get("androidAppfunctionsReturnValue"), "androidAppfunctionsReturnValue")
def todo(value):
    result = {key: one(value.get(key), key) for key in ("todoId", "description", "dueDate", "completed")}
    if not re.fullmatch(r"[0-9a-fA-F-]{36}", result["todoId"]):
        raise SystemExit("todoId is not an opaque UUID")
    return result
if mode == "metadata":
    package, *wanted = expected
    found = []
    for document in payload.get(package, []):
        for key, value in document.items():
            if key.startswith("AppFunctionStaticMetadata-"):
                found.append(one(value.get("functionId"), "functionId"))
    if len(found) != len(set(found)) or set(found) != set(wanted) or len(found) != len(wanted):
        raise SystemExit(f"Installed inventory mismatch: {sorted(found)!r}")
    print("\n".join(wanted))
elif mode == "todo":
    description, due_date, completed = expected
    result = todo(returned())
    wanted = {"description": description, "dueDate": due_date, "completed": completed == "true"}
    if any(result[key] != value for key, value in wanted.items()):
        raise SystemExit(f"Todo result differs: {result!r}")
    print(result["todoId"])
elif mode == "todo-id":
    todo_id, description, due_date, completed = expected
    result = todo(returned())
    wanted = {"todoId": todo_id, "description": description, "dueDate": due_date, "completed": completed == "true"}
    if result != wanted:
        raise SystemExit(f"Todo result differs: expected {wanted!r}, got {result!r}")
    print(json.dumps(result, sort_keys=True))
elif mode in ("query", "query-contains", "query-excludes"):
    value = returned()
    raw_todos = value.get("todos")
    if len(raw_todos) == 1 and isinstance(raw_todos[0], list):
        raw_todos = raw_todos[0]
    todos = [todo(item) for item in raw_todos]
    count = one(value.get("count"), "count")
    if count != len(todos):
        raise SystemExit("Query count mismatch")
    ids = [item["todoId"] for item in todos]
    if mode == "query-contains" and expected[0] not in ids:
        raise SystemExit(f"Expected ID absent from query: {expected[0]}")
    if mode == "query-excludes" and expected[0] in ids:
        raise SystemExit(f"Excluded ID present in query: {expected[0]}")
    print(json.dumps(todos, sort_keys=True, separators=(",", ":")))
else:
    raise SystemExit(f"Unknown assertion mode: {mode}")
' "$mode" "$@"
}

invoke_once() {
    local function_id="$1" parameters="$2" allow_failure="${3:-false}" result invoke_exit=0
    assert_prepared_target
    assert_foreground
    [[ "$function_id" == "${FUNCTION_PREFIX}"* ]] || fail "Refusing unexpected function ID: $function_id"
    python3 -c 'import json,sys; assert isinstance(json.loads(sys.argv[1]), dict)' "$parameters" \
        || fail "Refusing malformed parameters JSON"
    [[ "$parameters" != *"'"* ]] || fail "Parameters contain an unsupported shell quote"
    result="$(adb -s "$serial" shell \
        "cmd app_function execute-app-function --package $PACKAGE_NAME --function '$function_id' --parameters '$parameters'" 2>&1)" \
        || invoke_exit=$?
    assert_foreground
    if (( invoke_exit != 0 )) && [[ "$allow_failure" != "true" ]]; then
        fail "Live invocation failed for $function_id: $result"
    fi
    printf '%s\n' "$result"
}

create_fixture() {
    local key="$1" description="$2" due_date="$3" result todo_id
    result="$(invoke_once "$CREATE_ID" "$(make_params description "$description" dueDate "$due_date")")"
    todo_id="$(json_assert todo "$description" "$due_date" false <<<"$result")"
    state_set "$key" "$todo_id"
    printf '%s\n' "$result"
    printf 'CAPTURED_STABLE_ID %s=%s\n' "$key" "$todo_id"
}

prepare() {
    local apk_path="${1:-$DEFAULT_APK}" report_path="${2:-$DEFAULT_REPORT}"
    local help_output metadata_json inventory metadata_timestamp="" fingerprint apk_hash
    local expected_apk_hash uninstall_output package_output package_exit=0 run_started install_timestamp
    select_exact_target
    help_output="$(adb -s "$serial" shell cmd app_function help 2>&1 || true)"
    grep -Fq 'list-app-functions' <<<"$help_output" || fail "App Functions metadata listing is unavailable"
    grep -Fq 'execute-app-function' <<<"$help_output" || fail "App Functions execution is unavailable"
    export JAVA_HOME="${JAVA_HOME:-$DEFAULT_JAVA_HOME}"
    [[ -x "$JAVA_HOME/bin/java" ]] || fail "Java 21 runtime not found at $JAVA_HOME"
    "$JAVA_HOME/bin/java" -version 2>&1 | head -1 | grep -Fq '21.' || fail "Java 21 is required"
    run_started="$(utc_now)"
    ./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug
    [[ -f "$apk_path" ]] || fail "Fresh debug APK was not produced at $apk_path"
    [[ -f "$FIXED_BUILD_MANIFEST" ]] || fail "Missing verified build manifest: $FIXED_BUILD_MANIFEST"
    expected_apk_hash="$(python3 -c '
import pathlib, re, sys
text = pathlib.Path(sys.argv[1]).read_text(encoding="utf-8")
match = re.search(r"APK SHA-256\s*\|\s*`?([0-9a-f]{64})`?", text, re.I)
if not match:
    raise SystemExit("manifest has no APK SHA-256")
print(match.group(1).lower())
' "$FIXED_BUILD_MANIFEST")" || fail "Could not read verified APK hash"
    apk_hash="$(shasum -a 256 "$apk_path" | awk '{print $1}')"
    [[ "$apk_hash" == "$expected_apk_hash" ]] \
        || fail "Candidate APK hash $apk_hash differs from verified Plan 06 hash $expected_apk_hash"
    [[ -f "$report_path" ]] || fail "Missing pre-fix report to preserve: $report_path"
    grep -Fq 'Pre-fix attempt history' "$report_path" \
        || fail "Plan 04 must preserve pre-fix attempt history before prepare"
    uninstall_output="$(adb -s "$serial" uninstall "$PACKAGE_NAME" 2>&1)" || true
    package_output="$(adb -s "$serial" shell pm path "$PACKAGE_NAME" 2>&1)" || package_exit=$?
    [[ "$package_output" != *'package:'* ]] || fail "Could not establish package absence after uninstall: $uninstall_output"
    (( package_exit == 0 )) || [[ -z "$package_output" ]] || fail "Could not verify package removal: $package_output"
    adb -s "$serial" install "$apk_path" | grep -Fq 'Success' || fail "Fresh APK installation failed"
    install_timestamp="$(utc_now)"
    for attempt in 1 2 3 4 5 6 7 8 9 10; do
        metadata_json="$(adb -s "$serial" shell cmd app_function list-app-functions)" \
            || fail "App Function metadata listing failed"
        if inventory="$(json_assert metadata "$PACKAGE_NAME" "$CREATE_ID" "$COMPLETE_ID" "$DELETE_ID" \
            "$RESCHEDULE_ID" "$LIST_BEFORE_ID" "$SEARCH_ID" <<<"$metadata_json" 2>/dev/null)"; then
            metadata_timestamp="$(utc_now)"
            break
        fi
        [[ "$attempt" == 10 ]] || sleep 1
    done
    [[ -n "$metadata_timestamp" ]] || fail "Exact six-function inventory was not indexed after bounded polling"
    launch_and_assert_foreground
    fingerprint="$(adb -s "$serial" shell getprop ro.build.fingerprint | tr -d '\r')"
    [[ -n "$fingerprint" ]] || fail "Target returned an empty build fingerprint"
    state_init
    state_set serial "$serial"
    state_set report_path "$report_path"
    state_set apk_hash "$apk_hash"
    state_set baseline_night "$(adb -s "$serial" shell cmd uimode night 2>/dev/null | tr -d '\r' || true)"
    state_set baseline_rotation "$(adb -s "$serial" shell settings get system user_rotation | tr -d '\r')"
    state_set baseline_accelerometer "$(adb -s "$serial" shell settings get system accelerometer_rotation | tr -d '\r')"
    state_set baseline_font_scale "$(adb -s "$serial" shell settings get system font_scale | tr -d '\r')"
    write_report "$report_path" "$run_started" "$install_timestamp" "$metadata_timestamp" \
        "$serial" "$fingerprint" "$apk_path" "$apk_hash" "$inventory"
    printf 'PREPARED: fresh API 36 install is foreground; human observations remain pending.\n'
}

write_report() {
    local report_path="$1" run_started="$2" install_timestamp="$3" metadata_timestamp="$4"
    local target_serial="$5" fingerprint="$6" apk_path="$7" apk_hash="$8" inventory="$9" report_tmp
    report_tmp="$(mktemp "${report_path}.tmp.XXXXXX")"
    python3 -c '
import pathlib, sys
output_path, prior_path, started, installed, indexed, serial, fingerprint, apk, apk_hash, inventory = sys.argv[1:]
prior = pathlib.Path(prior_path).read_text(encoding="utf-8")
rows = "\n".join(f"| `{item}` | prepared |" for item in inventory.splitlines())
text = f"""# Phase 05.1 Foreground Installed Addendum

## Status

**PREPARED — HUMAN OBSERVATION PENDING.** This addendum records normalized fresh-install and foreground-provider preflight only. It contains no human PASS claim.

## Normalized preflight

| Evidence | Value |
|---|---|
| Boundary | authorized adb provider proof on Android 16/API 36 |
| Run started | `{started}` |
| Fresh install completed | `{installed}` |
| Exact metadata indexed | `{indexed}` |
| Target serial | `{serial}` |
| Build fingerprint | `{fingerprint}` |
| APK | `{apk}` |
| APK SHA-256 | `{apk_hash}` |
| Foreground activity | `io.github.ole.todo/.ui.MainActivity` resumed |
| Human observation | pending |

## Exact six-function inventory

| Function ID | Preflight disposition |
|---|---|
{rows}

## Evidence boundary

- Every live helper call rechecks the exact prepared target and resumed foreground activity before and after one `execute-app-function` invocation.
- Fixtures are fixed synthetic descriptions and ISO dates; stable IDs are captured only from structured `createTodo` results.
- Raw logs, screenshots, recordings, and unrelated device data are not retained.
- The historical Phase 5 report remains authoritative and unchanged with **PASS WITH EXECUTION-HISTORY CAVEAT**.
- This is authorized adb provider preparation, not external-Agent discovery/execution proof. Real TalkBack proof also remains unresolved.
"""
text += "\n\n## Preserved pre-fix report\n\n" + prior
pathlib.Path(output_path).write_text(text, encoding="utf-8")
' "$report_tmp" "$report_path" "$run_started" "$install_timestamp" "$metadata_timestamp" "$target_serial" \
        "$fingerprint" "$apk_path" "$apk_hash" "$inventory"
    mv "$report_tmp" "$report_path"
}

config_show() {
    assert_prepared_target
    printf 'night=%s\n' "$(adb -s "$serial" shell cmd uimode night 2>/dev/null | tr -d '\r' || true)"
    printf 'accelerometer_rotation=%s\n' "$(adb -s "$serial" shell settings get system accelerometer_rotation | tr -d '\r')"
    printf 'user_rotation=%s\n' "$(adb -s "$serial" shell settings get system user_rotation | tr -d '\r')"
    printf 'font_scale=%s\n' "$(adb -s "$serial" shell settings get system font_scale | tr -d '\r')"
    assert_foreground
}

config_set() {
    assert_prepared_target
    case "$1" in
        light) adb -s "$serial" shell cmd uimode night no >/dev/null ;;
        dark) adb -s "$serial" shell cmd uimode night yes >/dev/null ;;
        portrait)
            adb -s "$serial" shell settings put system accelerometer_rotation 0
            adb -s "$serial" shell settings put system user_rotation 0
            ;;
        landscape)
            adb -s "$serial" shell settings put system accelerometer_rotation 0
            adb -s "$serial" shell settings put system user_rotation 1
            ;;
        large-font) adb -s "$serial" shell settings put system font_scale 1.3 ;;
        *) fail "Unknown configuration: $1" ;;
    esac
    launch_and_assert_foreground
    config_show
}

config_restore() {
    assert_prepared_target
    local night rotation accelerometer font_scale
    night="$(state_get baseline_night)"
    rotation="$(state_get baseline_rotation)"
    accelerometer="$(state_get baseline_accelerometer)"
    font_scale="$(state_get baseline_font_scale)"
    if [[ "$night" == *yes* ]]; then
        adb -s "$serial" shell cmd uimode night yes >/dev/null
    elif [[ "$night" == *no* ]]; then
        adb -s "$serial" shell cmd uimode night no >/dev/null
    else
        adb -s "$serial" shell cmd uimode night auto >/dev/null
    fi
    adb -s "$serial" shell settings put system user_rotation "$rotation"
    adb -s "$serial" shell settings put system accelerometer_rotation "$accelerometer"
    adb -s "$serial" shell settings put system font_scale "$font_scale"
    launch_and_assert_foreground
    config_show
}

snapshot() {
    local result
    result="$(invoke_once "$SEARCH_ID" "$(make_params query P051)")"
    json_assert query <<<"$result"
}

finalize() {
    assert_prepared_target
    assert_foreground
    config_restore >/dev/null
    printf 'FINALIZED: configuration restored; UAT results must be recorded separately by the human observer.\n'
}

usage() {
    cat <<'USAGE'
Usage: scripts/verify-live-ui-phase05-1.sh <subcommand>

  prepare [apk] [report]        Fresh build/install, exact inventory, foreground launch, report
  fixture-create               LIVE-01 create fixture; captures create_id
  fixture-duplicate-a          First duplicate fixture; captures duplicate_a_id
  fixture-duplicate-b          Second duplicate fixture; captures duplicate_b_id
  fixture-delete               Delete fixture; captures delete_id
  fixture-deadline-before      Deadline included fixture; captures deadline_before_id
  fixture-deadline-boundary    Deadline excluded boundary; captures deadline_boundary_id
  fixture-search               Search fixture; captures search_id
  live-complete                Complete duplicate A by its captured stable ID
  live-reschedule              Reschedule duplicate B by its captured stable ID
  live-delete                  Delete the dedicated fixture by captured stable ID
  live-deadline                Invoke listTodosBefore once and prove included/excluded IDs
  live-search                  Invoke searchTodos once and prove the fixture ID
  live-invalid                 Invoke one invalid create and require INVALID_ARGUMENT
  live-recovery                Invoke one valid recovery create and capture its stable ID
  recreate                     Recreate MainActivity without an App Function call
  snapshot                     One structured synthetic-state search
  config-show                  Inspect current configuration and foreground state
  config-light|config-dark     Apply theme configuration
  config-portrait|config-landscape|config-large-font
  config-restore               Restore configuration captured by prepare
  finalize                     Restore configuration; never claims human PASS
USAGE
}

main() {
    require_command adb
    require_command awk
    require_command grep
    require_command mktemp
    require_command mv
    require_command python3
    require_command shasum
    [[ -x ./gradlew ]] || fail "Run this verifier from the repository root"
    case "${1:-}" in
        prepare) shift; prepare "$@" ;;
        fixture-create) create_fixture create_id "$CREATE_DESCRIPTION" 2040-01-10 ;;
        fixture-duplicate-a) create_fixture duplicate_a_id "$DUPLICATE_DESCRIPTION" 2040-01-11 ;;
        fixture-duplicate-b) create_fixture duplicate_b_id "$DUPLICATE_DESCRIPTION" 2040-01-11 ;;
        fixture-delete) create_fixture delete_id "$DELETE_DESCRIPTION" 2040-01-12 ;;
        fixture-deadline-before) create_fixture deadline_before_id "$DEADLINE_BEFORE_DESCRIPTION" 2040-02-01 ;;
        fixture-deadline-boundary) create_fixture deadline_boundary_id "$DEADLINE_BOUNDARY_DESCRIPTION" 2040-03-01 ;;
        fixture-search) create_fixture search_id "$SEARCH_DESCRIPTION" 2040-04-01 ;;
        live-complete)
            id="$(state_get duplicate_a_id)"
            json_assert todo-id "$id" "$DUPLICATE_DESCRIPTION" 2040-01-11 true \
                <<<"$(invoke_once "$COMPLETE_ID" "$(make_params todoId "$id")")"
            ;;
        live-reschedule)
            id="$(state_get duplicate_b_id)"
            json_assert todo-id "$id" "$DUPLICATE_DESCRIPTION" 2040-05-01 false \
                <<<"$(invoke_once "$RESCHEDULE_ID" "$(make_params todoId "$id" dueDate 2040-05-01)")"
            ;;
        live-delete)
            id="$(state_get delete_id)"
            json_assert todo-id "$id" "$DELETE_DESCRIPTION" 2040-01-12 false \
                <<<"$(invoke_once "$DELETE_ID" "$(make_params todoId "$id")")"
            ;;
        live-deadline)
            included="$(state_get deadline_before_id)"; excluded="$(state_get deadline_boundary_id)"
            result="$(invoke_once "$LIST_BEFORE_ID" "$(make_params date 2040-03-01)")"
            json_assert query-contains "$included" <<<"$result" >/dev/null
            json_assert query-excludes "$excluded" <<<"$result"
            ;;
        live-search)
            id="$(state_get search_id)"
            json_assert query-contains "$id" <<<"$(invoke_once "$SEARCH_ID" "$(make_params query CAFÉ)")"
            ;;
        live-invalid)
            json_assert error INVALID_ARGUMENT \
                <<<"$(invoke_once "$CREATE_ID" "$(make_params description '   ' dueDate 2040-01-01)" true)"
            ;;
        live-recovery) create_fixture recovery_id "$RECOVERY_DESCRIPTION" 2040-06-01 ;;
        recreate)
            assert_prepared_target
            adb -s "$serial" shell am start -W -n "$MAIN_ACTIVITY" >/dev/null
            assert_foreground
            printf 'RECREATED: no App Function call was issued.\n'
            ;;
        snapshot) snapshot ;;
        config-show) config_show ;;
        config-light) config_set light ;;
        config-dark) config_set dark ;;
        config-portrait) config_set portrait ;;
        config-landscape) config_set landscape ;;
        config-large-font) config_set large-font ;;
        config-restore) config_restore ;;
        finalize) finalize ;;
        *) usage; [[ -n "${1:-}" ]] && exit 1 ;;
    esac
}

main "$@"
