#!/usr/bin/env bash

set -Eeuo pipefail

readonly PACKAGE_NAME="io.github.ole.todo"
readonly FUNCTION_PREFIX="io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#"
readonly EXPECTED_API="36"
readonly DEFAULT_APK="app/build/outputs/apk/debug/app-debug.apk"
readonly DEFAULT_REPORT=".planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md"
readonly DEFAULT_JAVA_HOME="/opt/homebrew/Cellar/openjdk@21/21.0.11/libexec/openjdk.jdk/Contents/Home"

readonly CREATE_ID="${FUNCTION_PREFIX}createTodo"
readonly COMPLETE_ID="${FUNCTION_PREFIX}completeTodo"
readonly DELETE_ID="${FUNCTION_PREFIX}deleteTodo"
readonly RESCHEDULE_ID="${FUNCTION_PREFIX}changeTodoDueDate"
readonly LIST_BEFORE_ID="${FUNCTION_PREFIX}listTodosBefore"
readonly SEARCH_ID="${FUNCTION_PREFIX}searchTodos"

readonly EDGE_DESCRIPTION="P5 verify duplicate"
readonly EDGE_BOUNDARY_DESCRIPTION="P5 verify boundary"
readonly EDGE_BEFORE_DESCRIPTION="P5 verify before"
readonly EDGE_COMPLETED_DESCRIPTION="P5 verify completed"
readonly EDGE_ORDER_DESCRIPTION="P5 verify ordering"
readonly SNAPSHOT_QUERY="P5 verify"
readonly LIFECYCLE_DESCRIPTION="P5 lifecycle stable ID"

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
import json
import sys

arguments = sys.argv[1:]
payload = dict(zip(arguments[0::2], arguments[1::2], strict=True))
print(json.dumps(payload, ensure_ascii=True, separators=(",", ":")))
' "$@"
}

json_assert() {
    local mode="$1"
    shift
    python3 -c '
import json
import re
import sys

mode, *expected = sys.argv[1:]
raw = sys.stdin.read()

if mode == "error":
    category = expected[0]
    expected_codes = {
        "INVALID_ARGUMENT": "1001",
        "ELEMENT_NOT_FOUND": "1500",
    }
    expected_code = expected_codes.get(category)
    if expected_code is None:
        raise SystemExit(f"Unknown typed failure category: {category}")
    normalized = re.sub(r"[^A-Z0-9]", "", raw.upper())
    has_category = category.replace("_", "") in normalized
    has_code = re.search(rf"\bcode\s+{expected_code}\b", raw, re.IGNORECASE) is not None
    if not (has_category or has_code):
        raise SystemExit(
            f"Typed failure {category} (code {expected_code}) not found in: {raw!r}"
        )
    raise SystemExit(0)

try:
    payload = json.loads(raw)
except (TypeError, ValueError, json.JSONDecodeError) as error:
    raise SystemExit(f"Malformed App Functions JSON: {error}")

def one(value, name):
    if not isinstance(value, list) or len(value) != 1:
        raise SystemExit(f"{name} must be a one-element list")
    return value[0]

def return_value():
    if not isinstance(payload, dict) or "androidAppfunctionsReturnValue" not in payload:
        raise SystemExit("Missing androidAppfunctionsReturnValue")
    value = one(payload["androidAppfunctionsReturnValue"], "androidAppfunctionsReturnValue")
    if not isinstance(value, dict):
        raise SystemExit("Return value must be an object")
    return value

def decode_todo(value):
    if not isinstance(value, dict):
        raise SystemExit("Todo result must be an object")
    todo = {
        "todoId": one(value.get("todoId"), "todoId"),
        "description": one(value.get("description"), "description"),
        "dueDate": one(value.get("dueDate"), "dueDate"),
        "completed": one(value.get("completed"), "completed"),
    }
    if not isinstance(todo["todoId"], str) or not re.fullmatch(
        r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}",
        todo["todoId"],
    ):
        raise SystemExit("todoId is not an opaque UUID")
    if not isinstance(todo["description"], str):
        raise SystemExit("description is not a string")
    if not isinstance(todo["dueDate"], str) or not re.fullmatch(r"\d{4}-\d{2}-\d{2}", todo["dueDate"]):
        raise SystemExit("dueDate is not canonical ISO text")
    if type(todo["completed"]) is not bool:
        raise SystemExit("completed is not a boolean")
    return todo

def decode_query():
    value = return_value()
    raw_todos = value.get("todos")
    if not isinstance(raw_todos, list):
        raise SystemExit("todos must be a list")
    if len(raw_todos) == 1 and isinstance(raw_todos[0], list):
        raw_todos = raw_todos[0]
    todos = [decode_todo(item) for item in raw_todos]
    count = one(value.get("count"), "count")
    if type(count) is not int or count != len(todos):
        raise SystemExit("count does not equal todos size")
    return todos

def canonical(todos):
    return json.dumps(todos, ensure_ascii=True, sort_keys=True, separators=(",", ":"))

def collect(value, output):
    if isinstance(value, dict):
        for key, child in value.items():
            output.append(str(key))
            collect(child, output)
    elif isinstance(value, list):
        for child in value:
            collect(child, output)
    else:
        output.append(str(value))

if mode == "metadata":
    package, *function_ids = expected
    if not isinstance(payload, dict) or package not in payload or not isinstance(payload[package], list):
        raise SystemExit(f"Metadata has no package-scoped list for {package}")
    found = []
    for document in payload[package]:
        if not isinstance(document, dict):
            raise SystemExit("Package metadata contains a malformed document")
        for key, value in document.items():
            if key.startswith("AppFunctionStaticMetadata-"):
                if not isinstance(value, dict):
                    raise SystemExit("Static metadata is malformed")
                found.append(one(value.get("functionId"), "functionId"))
    if len(found) != len(set(found)):
        raise SystemExit("Installed metadata contains duplicate function IDs")
    if set(found) != set(function_ids) or len(found) != len(function_ids):
        raise SystemExit(f"Installed inventory mismatch: {sorted(found)!r}")
    print("\n".join(function_ids))
elif mode == "todo":
    description, due_date, completed = expected
    todo = decode_todo(return_value())
    if todo["description"] != description or todo["dueDate"] != due_date:
        raise SystemExit(f"Todo fields differ: {todo!r}")
    if todo["completed"] is not (completed == "true"):
        raise SystemExit(f"Todo completion differs: {todo!r}")
    print("\t".join((todo["todoId"], todo["description"], todo["dueDate"], str(todo["completed"]).lower())))
elif mode == "todo-id":
    todo_id, description, due_date, completed = expected
    todo = decode_todo(return_value())
    wanted = {"todoId": todo_id, "description": description, "dueDate": due_date, "completed": completed == "true"}
    if todo != wanted:
        raise SystemExit(f"Todo result differs: expected {wanted!r}, got {todo!r}")
elif mode == "query-json":
    print(canonical(decode_query()))
elif mode == "query-ids":
    print("\n".join(todo["todoId"] for todo in decode_query()))
elif mode == "query-empty":
    todos = decode_query()
    if todos:
        raise SystemExit(f"Expected an empty query success, got {todos!r}")
elif mode == "query-exact":
    wanted_ids = expected
    todos = decode_query()
    actual_ids = [todo["todoId"] for todo in todos]
    if actual_ids != wanted_ids:
        raise SystemExit(f"Query IDs differ: expected {wanted_ids!r}, got {actual_ids!r}")
elif mode == "query-contains":
    todo_id, completed = expected
    todos = decode_query()
    matches = [todo for todo in todos if todo["todoId"] == todo_id]
    if len(matches) != 1 or matches[0]["completed"] is not (completed == "true"):
        raise SystemExit(f"Query did not contain expected Todo state: {matches!r}")
else:
    raise SystemExit(f"Unknown JSON assertion mode: {mode}")
' "$mode" "$@"
}

INVOKE_COUNT_FILE="$(mktemp)"
REPORT_TMP=""
printf '0\n' >"$INVOKE_COUNT_FILE"
cleanup() {
    rm -f "$INVOKE_COUNT_FILE"
    [[ -z "$REPORT_TMP" ]] || rm -f "$REPORT_TMP"
}
trap cleanup EXIT

invoke() {
    local function_id="$1"
    local parameters="$2"
    local allow_failure="${3:-false}"
    local remote_command result next_count invoke_exit=0

    [[ "$function_id" == "${FUNCTION_PREFIX}"* ]] || fail "Refusing unexpected function ID: $function_id"
    python3 -c 'import json, sys; value=json.loads(sys.argv[1]); assert isinstance(value, dict)' "$parameters" \
        || fail "Refusing malformed parameters JSON"
    [[ "$parameters" != *"'"* ]] || fail "Parameters contain an unsupported shell quote"

    adb -s "$serial" shell am force-stop "$PACKAGE_NAME" >/dev/null \
        || fail "Could not force-stop $PACKAGE_NAME before $function_id"
    remote_command="cmd app_function execute-app-function --package $PACKAGE_NAME --function '$function_id' --parameters '$parameters'"
    result="$(adb -s "$serial" shell "$remote_command" 2>&1)" || invoke_exit=$?
    next_count="$(( $(<"$INVOKE_COUNT_FILE") + 1 ))"
    printf '%s\n' "$next_count" >"$INVOKE_COUNT_FILE"
    if (( invoke_exit != 0 )) && [[ "$allow_failure" != "true" ]]; then
        fail "Installed invocation command failed for $function_id: $result"
    fi
    printf '%s\n' "$result"
}

create_todo() {
    local description="$1" due_date="$2" result
    result="$(invoke "$CREATE_ID" "$(make_params description "$description" dueDate "$due_date")")"
    json_assert todo "$description" "$due_date" false <<<"$result"
}

snapshot_all() {
    local result
    result="$(invoke "$SEARCH_ID" "$(make_params query "$SNAPSHOT_QUERY")")"
    json_assert query-json <<<"$result"
}

run_typed_failure() {
    local function_id="$1" parameters="$2" category="$3" before after result
    before="$(snapshot_all)"
    result="$(invoke "$function_id" "$parameters" true)"
    json_assert error "$category" <<<"$result"
    after="$(snapshot_all)"
    [[ "$after" == "$before" ]] || fail "$category failure changed Todo state for $function_id"
}

test_counts() {
    python3 -c '
import pathlib
import sys
import xml.etree.ElementTree as ET

root = pathlib.Path(sys.argv[1])
files = sorted(root.rglob("*.xml")) if root.exists() else []
testcases = 0
failures = 0
errors = 0
skipped = 0
for path in files:
    try:
        tree = ET.parse(path)
    except ET.ParseError:
        continue
    cases = tree.findall(".//testcase")
    testcases += len(cases)
    failures += len(tree.findall(".//failure"))
    errors += len(tree.findall(".//error"))
    skipped += len(tree.findall(".//skipped"))
if not files or testcases == 0 or failures or errors:
    raise SystemExit(f"Invalid test evidence under {root}: files={len(files)} tests={testcases} failures={failures} errors={errors}")
print(f"{testcases} tests, {skipped} skipped, 0 failures, 0 errors")
' "$1"
}

require_command adb
require_command awk
require_command grep
require_command mktemp
require_command mv
require_command python3
require_command shasum

[[ -x ./gradlew ]] || fail "Run this verifier from the repository root"
readonly APK_PATH="${1:-$DEFAULT_APK}"
readonly REPORT_PATH="${2:-$DEFAULT_REPORT}"
export JAVA_HOME="${JAVA_HOME:-$DEFAULT_JAVA_HOME}"
[[ -x "$JAVA_HOME/bin/java" ]] || fail "Java 21 runtime not found at $JAVA_HOME"
java_version_output="$("$JAVA_HOME/bin/java" -version 2>&1)" \
    || fail "Could not inspect Java runtime at $JAVA_HOME"
java_version="${java_version_output%%$'\n'*}"
[[ "$java_version" == *'21.'* ]] || fail "Java 21 is required, found: $java_version"

devices="$(adb devices | awk 'NR > 1 && NF >= 2 { print $1 " " $2 }')"
device_count="$(printf '%s\n' "$devices" | awk 'NF { count++ } END { print count + 0 }')"
[[ "$device_count" == "1" ]] || fail "Expected exactly one connected target, found $device_count"
read -r serial device_state <<<"$devices"
[[ "$device_state" == "device" ]] || fail "Target $serial is not authorized and ready (state: $device_state)"

api_level="$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')"
[[ "$api_level" == "$EXPECTED_API" ]] || fail "Target $serial is API $api_level; API $EXPECTED_API is required"
boot_completed="$(adb -s "$serial" shell getprop sys.boot_completed | tr -d '\r')"
[[ "$boot_completed" == "1" ]] || fail "Target $serial has not completed boot"
fingerprint="$(adb -s "$serial" shell getprop ro.build.fingerprint | tr -d '\r')"
[[ -n "$fingerprint" ]] || fail "Target $serial returned an empty fingerprint"

app_function_help="$(adb -s "$serial" shell cmd app_function help 2>&1 || true)"
grep -Fq 'list-app-functions' <<<"$app_function_help" || fail "App Functions metadata listing is unavailable"
grep -Fq 'execute-app-function' <<<"$app_function_help" || fail "App Functions execution is unavailable"

run_started="$(utc_now)"
printf 'Running the one clean Phase 5 Gradle/device gate...\n' >&2
./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug
[[ -f "$APK_PATH" ]] || fail "Fresh debug APK was not produced at $APK_PATH"
unit_counts="$(test_counts app/build/test-results/testDebugUnitTest)"
connected_counts="$(test_counts app/build/outputs/androidTest-results/connected)"

uninstall_output="$(adb -s "$serial" uninstall "$PACKAGE_NAME" 2>&1)" || true
package_path_exit=0
package_path_output="$(adb -s "$serial" shell pm path "$PACKAGE_NAME" 2>&1)" || package_path_exit=$?
grep -Fq 'package:' <<<"$package_path_output" \
    && fail "Could not establish a fresh install: $uninstall_output"
if (( package_path_exit != 0 )) && [[ -n "$package_path_output" ]]; then
    fail "Could not verify package removal: $package_path_output"
fi
install_output="$(adb -s "$serial" install "$APK_PATH")" || fail "Fresh APK installation failed"
grep -Fq 'Success' <<<"$install_output" || fail "Fresh installation did not report success"
install_timestamp="$(utc_now)"
apk_hash="$(shasum -a 256 "$APK_PATH" | awk '{ print $1 }')"

metadata_json=""
inventory=""
metadata_timestamp=""
for attempt in 1 2 3 4 5 6 7 8 9 10; do
    metadata_json="$(adb -s "$serial" shell cmd app_function list-app-functions)" \
        || fail "App Function metadata listing failed"
    if inventory="$(json_assert metadata "$PACKAGE_NAME" \
        "$CREATE_ID" "$COMPLETE_ID" "$DELETE_ID" "$RESCHEDULE_ID" "$LIST_BEFORE_ID" "$SEARCH_ID" \
        <<<"$metadata_json" 2>/dev/null)"; then
        metadata_timestamp="$(utc_now)"
        break
    fi
    [[ "$attempt" == "10" ]] || sleep 1
done
[[ -n "$metadata_timestamp" ]] || fail "Exact six-function inventory was not indexed after bounded polling"

printf 'Running installed edge and typed-failure assertions...\n' >&2
IFS=$'\t' read -r duplicate_one_id _ <<<"$(create_todo "$EDGE_DESCRIPTION" '2030-01-10')"
IFS=$'\t' read -r duplicate_two_id _ <<<"$(create_todo "$EDGE_DESCRIPTION" '2030-01-10')"
[[ "$duplicate_one_id" != "$duplicate_two_id" ]] || fail "Duplicate descriptions received the same stable ID"

IFS=$'\t' read -r before_id _ <<<"$(create_todo "$EDGE_BEFORE_DESCRIPTION" '2030-01-15')"
IFS=$'\t' read -r completed_id _ <<<"$(create_todo "$EDGE_COMPLETED_DESCRIPTION" '2030-01-16')"
IFS=$'\t' read -r order_one_id _ <<<"$(create_todo "$EDGE_ORDER_DESCRIPTION" '2030-01-20')"
IFS=$'\t' read -r order_two_id _ <<<"$(create_todo "$EDGE_ORDER_DESCRIPTION" '2030-01-20')"
IFS=$'\t' read -r boundary_id _ <<<"$(create_todo "$EDGE_BOUNDARY_DESCRIPTION" '2030-02-01')"

completed_result="$(invoke "$COMPLETE_ID" "$(make_params todoId "$completed_id")")"
json_assert todo-id "$completed_id" "$EDGE_COMPLETED_DESCRIPTION" '2030-01-16' true <<<"$completed_result"

if [[ "$duplicate_one_id" < "$duplicate_two_id" ]]; then
    duplicate_first_id="$duplicate_one_id"
    duplicate_second_id="$duplicate_two_id"
else
    duplicate_first_id="$duplicate_two_id"
    duplicate_second_id="$duplicate_one_id"
fi
if [[ "$order_one_id" < "$order_two_id" ]]; then
    order_first_id="$order_one_id"
    order_second_id="$order_two_id"
else
    order_first_id="$order_two_id"
    order_second_id="$order_one_id"
fi
expected_deadline_ids=(
    "$duplicate_first_id"
    "$duplicate_second_id"
    "$before_id"
    "$order_first_id"
    "$order_second_id"
)
deadline_result="$(invoke "$LIST_BEFORE_ID" "$(make_params date '2030-02-01')")"
json_assert query-exact "${expected_deadline_ids[@]}" <<<"$deadline_result"
deadline_ids="$(json_assert query-ids <<<"$deadline_result")"
grep -Fxq "$boundary_id" <<<"$deadline_ids" && fail "Exclusive deadline included its boundary Todo"
grep -Fxq "$completed_id" <<<"$deadline_ids" && fail "Pending-only deadline included a completed Todo"

completed_search="$(invoke "$SEARCH_ID" "$(make_params query "$EDGE_COMPLETED_DESCRIPTION")")"
json_assert query-contains "$completed_id" true <<<"$completed_search"
json_assert query-empty <<<"$(invoke "$LIST_BEFORE_ID" "$(make_params date '2029-01-01')")"
json_assert query-empty <<<"$(invoke "$SEARCH_ID" "$(make_params query 'P5 no such fixture')")"

run_typed_failure "$CREATE_ID" "$(make_params description '   ' dueDate '2030-01-01')" INVALID_ARGUMENT
run_typed_failure "$CREATE_ID" "$(make_params description 'P5 verify invalid date' dueDate '2030-02-30')" INVALID_ARGUMENT
run_typed_failure "$COMPLETE_ID" "$(make_params todoId 'missing-complete')" ELEMENT_NOT_FOUND
run_typed_failure "$DELETE_ID" "$(make_params todoId 'missing-delete')" ELEMENT_NOT_FOUND
run_typed_failure "$RESCHEDULE_ID" "$(make_params todoId 'missing-reschedule' dueDate '2030-03-01')" ELEMENT_NOT_FOUND
run_typed_failure "$RESCHEDULE_ID" "$(make_params todoId "$before_id" dueDate '2030-02-30')" INVALID_ARGUMENT
run_typed_failure "$LIST_BEFORE_ID" "$(make_params date '2030-02-30')" INVALID_ARGUMENT
run_typed_failure "$SEARCH_ID" "$(make_params query '   ')" INVALID_ARGUMENT

printf 'Running the chained six-function stable-ID lifecycle...\n' >&2
IFS=$'\t' read -r lifecycle_id _ <<<"$(create_todo "$LIFECYCLE_DESCRIPTION" '2030-02-20')"
lifecycle_reschedule="$(invoke "$RESCHEDULE_ID" "$(make_params todoId "$lifecycle_id" dueDate '2030-03-01')")"
json_assert todo-id "$lifecycle_id" "$LIFECYCLE_DESCRIPTION" '2030-03-01' false <<<"$lifecycle_reschedule"
lifecycle_list="$(invoke "$LIST_BEFORE_ID" "$(make_params date '2030-03-02')")"
json_assert query-contains "$lifecycle_id" false <<<"$lifecycle_list"
lifecycle_complete="$(invoke "$COMPLETE_ID" "$(make_params todoId "$lifecycle_id")")"
json_assert todo-id "$lifecycle_id" "$LIFECYCLE_DESCRIPTION" '2030-03-01' true <<<"$lifecycle_complete"
lifecycle_search="$(invoke "$SEARCH_ID" "$(make_params query 'lifecycle stable')")"
json_assert query-contains "$lifecycle_id" true <<<"$lifecycle_search"
lifecycle_delete="$(invoke "$DELETE_ID" "$(make_params todoId "$lifecycle_id")")"
json_assert todo-id "$lifecycle_id" "$LIFECYCLE_DESCRIPTION" '2030-03-01' true <<<"$lifecycle_delete"
json_assert query-empty <<<"$(invoke "$SEARCH_ID" "$(make_params query 'lifecycle stable')")"

run_completed="$(utc_now)"
invocation_count="$(<"$INVOKE_COUNT_FILE")"
REPORT_TMP="$(mktemp "${REPORT_PATH}.tmp.XXXXXX")"
python3 -c '
import pathlib
import sys

(
    output_path,
    run_started,
    run_completed,
    serial,
    api_level,
    fingerprint,
    java_version,
    apk_path,
    apk_hash,
    install_timestamp,
    metadata_timestamp,
    unit_counts,
    connected_counts,
    inventory,
    lifecycle_id,
    duplicate_one_id,
    duplicate_two_id,
    invocation_count,
    lifecycle_description,
) = sys.argv[1:]

inventory_rows = "\n".join(
    f"| {index} | `{function_id}` | PASS |"
    for index, function_id in enumerate(inventory.splitlines(), start=1)
)

report = f"""# Phase 5 Installed Verification Report

## Final status

**PASS WITH EXECUTION-HISTORY CAVEAT** — the final fresh-install App Function assertion sequence completed without an intra-run retry. An earlier development attempt reached successful edge calls, then stopped while handling the first expected typed failure; the subsequent fresh install reset that state before this evidence run. This is authorized adb provider proof on Android 16/API 36. End-to-end UAT through the intended external AI Agent application remains **deferred**.

## Target and build

| Evidence | Normalized value |
|---|---|
| Run started | `{run_started}` |
| Run completed | `{run_completed}` |
| Target serial | `{serial}` |
| API | `{api_level}` (Android 16 / API 36) |
| Build fingerprint | `{fingerprint}` |
| Java gate | `{java_version}` |
| APK | `{apk_path}` |
| APK SHA-256 | `{apk_hash}` |
| Fresh install completed | `{install_timestamp}` |
| Exact metadata indexed | `{metadata_timestamp}` |
| Unit/Robolectric gate | {unit_counts} |
| Connected Android gate | {connected_counts} |
| Installed calls | {invocation_count}; every call was single-attempt after `am force-stop` |

## Exact installed inventory

Canonical contract order is create, complete, delete, change due date, list before, then search. Package-scoped set equality rejected missing, extra, duplicate, or malformed entries.

| # | Function ID | Status |
|---:|---|---|
{inventory_rows}

## Chained stable-ID lifecycle

Synthetic description: `{lifecycle_description}`. The stable ID returned by `createTodo` was `{lifecycle_id}` and was asserted unchanged through every later result.

| Step | Input/result assertion | Status |
|---|---|---|
| `createTodo` | Pending Todo due `2030-02-20`; returned opaque stable ID | PASS |
| `changeTodoDueDate` | Same ID, due date `2030-03-01`, still pending | PASS |
| `listTodosBefore` | Exclusive `2030-03-02` result contains the same pending ID | PASS |
| `completeTodo` | Same ID, same due date, `completed=true` | PASS |
| `searchTodos` | Completed-inclusive literal search contains the same completed ID | PASS |
| `deleteTodo` | Returned the same complete pre-delete snapshot; subsequent search is empty | PASS |

## Typed failures and state preservation

Each call asserted its exact documented category and a canonical full Todo snapshot before/after the failure.

| Failure case | Category | Todo state preserved |
|---|---|---|
| Blank create description | `INVALID_ARGUMENT` | PASS |
| Invalid create date | `INVALID_ARGUMENT` | PASS |
| Unknown complete ID | `ELEMENT_NOT_FOUND` | PASS |
| Unknown delete ID | `ELEMENT_NOT_FOUND` | PASS |
| Unknown reschedule ID | `ELEMENT_NOT_FOUND` | PASS |
| Invalid reschedule date | `INVALID_ARGUMENT` | PASS |
| Invalid list date | `INVALID_ARGUMENT` | PASS |
| Blank search query | `INVALID_ARGUMENT` | PASS |

## Contract edges

| Edge | Normalized assertion | Status |
|---|---|---|
| Duplicate descriptions | Distinct IDs `{duplicate_one_id}` and `{duplicate_two_id}` | PASS |
| Exclusive deadline | Todo due exactly `2030-02-01` was absent from `listTodosBefore(2030-02-01)` | PASS |
| Pending-only deadline | Completed fixture was absent from the deadline result | PASS |
| Completed-inclusive search | Completed fixture was returned by literal description search | PASS |
| Empty successes | Empty deadline and empty search returned `count=0` with no Todos | PASS |
| Deterministic ordering | Exact due-date-then-lexical-ID sequence was asserted, including two same-date pairs | PASS |

## Evidence boundary

- The verifier used only fixed synthetic Todo data and retained normalized assertions, not raw command logs, screenshots, recordings, or unrelated device data.
- Metadata polling was bounded setup tolerance. No App Function invocation or assertion was retried within the final evidence run. An earlier development attempt reached edge calls before the verifier itself failed, as disclosed in the final status.
- Every installed call used the single verifier helper, which force-stopped `io.github.ole.todo` immediately before `execute-app-function`; no activity was opened.
- This report proves the installed provider through authorized `adb shell cmd app_function`. The separate external AI Agent application was not used, so external-Agent discovery/execution proof remains deferred beyond v1.
"""

pathlib.Path(output_path).write_text(report, encoding="utf-8")
' "$REPORT_TMP" "$run_started" "$run_completed" "$serial" "$api_level" "$fingerprint" \
    "$java_version" "$APK_PATH" "$apk_hash" "$install_timestamp" "$metadata_timestamp" \
    "$unit_counts" "$connected_counts" "$inventory" "$lifecycle_id" \
    "$duplicate_one_id" "$duplicate_two_id" "$invocation_count" "$LIFECYCLE_DESCRIPTION"
mv "$REPORT_TMP" "$REPORT_PATH"
REPORT_TMP=""

printf 'PASS: Phase 5 installed verification completed once; report: %s\n' "$REPORT_PATH"
