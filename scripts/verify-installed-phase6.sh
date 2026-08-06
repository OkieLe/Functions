#!/usr/bin/env bash
set -Eeuo pipefail

readonly EXPECTED_API=36 EXPLORER_PACKAGE=io.github.ole.funcexplorer
readonly SMOKE_PACKAGE=io.github.ole.funcexplorer.smokeprovider TODO_PACKAGE=io.github.ole.todo
readonly TODO_FUNCTION='io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos'
readonly TODO_SERVICE='io.github.ole.todo.appfunctions.TodoAppFunctionService'
readonly TODO_SERVICE_COMPONENT='io.github.ole.todo/.appfunctions.TodoAppFunctionService'
readonly EXECUTE_PERMISSION=android.permission.EXECUTE_APP_FUNCTIONS
declare branch_revision='' lunch_target='' interactive_user='' source_commit='' explorer_apk='' provider_apk='' todo_apk='' bundle_root='' poll_interval_seconds='' max_attempts='' report='' review_evidence='' serial='' fingerprint='' stage='INPUT' message='' command_line="$0 $*"
declare provenance_rows=''

sha256() { shasum -a 256 "$1" | awk '{print $1}'; }

validate_supplied_apk() {
    local label="$1" apk="$2" expected_package="$3" actual_package
    unzip -tqq "$apk" >/dev/null 2>&1 \
        || fail 42 ARTIFACT "APK archive is unreadable for $label: ${apk##*/}"
    actual_package="$("$AAPT_BIN" dump badging "$apk" 2>/dev/null | sed -n "s/^package: name='\\([^']*\\)'.*/\\1/p" | head -1 || true)"
    [[ -n "$actual_package" ]] \
        || fail 42 ARTIFACT "APK package inspection failed for $label: ${apk##*/}"
    [[ "$actual_package" == "$expected_package" ]] \
        || fail 42 ARTIFACT "APK package mismatch for $label"
}

capture_provenance() {
    local explorer_hash provider_hash todo_hash bp_hash product_hash allowlist_hash
    explorer_hash="$(sha256 "$explorer_apk")"
    provider_hash="$(sha256 "$provider_apk")"
    todo_hash="$(sha256 "$todo_apk")"
    bp_hash="$(sha256 "$bundle_root/Android.bp")"
    product_hash="$(sha256 "$bundle_root/funcexplorer-product.mk")"
    allowlist_hash="$(sha256 "$bundle_root/permissions/privapp-permissions-funcexplorer.xml")"
    provenance_rows="$(printf '| Explorer APK path | `%s` |\n| Explorer APK SHA-256 | `%s` |\n| Smoke provider APK path | `%s` |\n| Smoke provider APK SHA-256 | `%s` |\n| Todo APK path | `%s` |\n| Todo APK SHA-256 | `%s` |\n| Android.bp SHA-256 | `%s` |\n| Product fragment SHA-256 | `%s` |\n| Explorer permission XML SHA-256 | `%s` |' "$explorer_apk" "$explorer_hash" "$provider_apk" "$provider_hash" "$todo_apk" "$todo_hash" "$bp_hash" "$product_hash" "$allowlist_hash")"
}

publish_blocked() {
    [[ -n "$report" ]] || return 0
    local dir tmp
    dir="$(dirname "$report")"; mkdir -p "$dir"; tmp="$(mktemp "$dir/.phase6-blocked.XXXXXX")"
    { printf '# Phase 26 Authorized Todo Acceptance\n\n## Final status\n\n**BLOCKED** — D-12 preflight did not qualify.\n\n';
      printf '| Field | Value |\n|---|---|\n';
      printf '| Stage | `%s` |\n| Message | `%s` |\n| Command | `%s` |\n' "$stage" "$message" "$command_line"
      printf '| Branch revision | `%s` |\n| Source commit | `%s` |\n| Lunch target | `%s` |\n| Interactive user | `%s` |\n| Serial | `%s` |\n| Fingerprint | `%s` |\n' "$branch_revision" "$source_commit" "$lunch_target" "$interactive_user" "$serial" "$fingerprint"
      if [[ -n "$provenance_rows" ]]; then printf '\n## Validated artifact provenance\n\n| Evidence | Value |\n|---|---|\n%s\n' "$provenance_rows"; fi
      printf '\n## Rerun prerequisite\n\nUse one authorized, booted API-36 AOSP target with the required Explorer privilege, manually installed Todo APK, and exact indexed Todo metadata; then rerun this exact command.\n'; } >"$tmp"
    mv "$tmp" "$report"
}
fail() { local code="$1"; stage="$2"; shift 2; message="$*"; publish_blocked; printf 'ERROR[%s]: %s\n' "$stage" "$message" >&2; exit "$code"; }
while (( $# )); do case "$1" in
  --branch-revision) branch_revision="${2:-}"; shift 2;; --lunch-target) lunch_target="${2:-}"; shift 2;; --interactive-user) interactive_user="${2:-}"; shift 2;; --source-commit) source_commit="${2:-}"; shift 2;; --explorer-apk) explorer_apk="${2:-}"; shift 2;; --provider-apk) provider_apk="${2:-}"; shift 2;; --todo-apk) todo_apk="${2:-}"; shift 2;; --bundle-root) bundle_root="${2:-}"; shift 2;; --poll-interval-seconds) poll_interval_seconds="${2:-}"; shift 2;; --max-attempts) max_attempts="${2:-}"; shift 2;; --report) report="${2:-}"; shift 2;; --review-evidence) review_evidence="${2:-}"; shift 2;; *) fail 64 INPUT_UNKNOWN "Unknown argument: $1";; esac; done
names=(branch_revision lunch_target interactive_user source_commit explorer_apk provider_apk todo_apk bundle_root poll_interval_seconds max_attempts report review_evidence)
flags=(branch-revision lunch-target interactive-user source-commit explorer-apk provider-apk todo-apk bundle-root poll-interval-seconds max-attempts report review-evidence)
for i in "${!names[@]}"; do [[ -n "${!names[$i]}" ]] || fail 64 INPUT_MISSING "Required identity input is missing: --${flags[$i]}"; done
[[ "$interactive_user" =~ ^[0-9]+$ && "$poll_interval_seconds" =~ ^[1-9][0-9]*$ && "$max_attempts" =~ ^[1-9][0-9]*$ && "$source_commit" =~ ^[0-9a-fA-F]{40}$ ]] || fail 65 INPUT_INVALID 'Identity inputs are invalid'
for file in "$explorer_apk" "$provider_apk" "$todo_apk" "$review_evidence"; do [[ -f "$file" ]] || fail 65 INPUT_INVALID "Required evidence file is missing: $file"; done
[[ -d "$bundle_root" ]] || fail 65 INPUT_INVALID "Bundle root is missing: $bundle_root"
readonly ADB_BIN="${ADB_BIN:-adb}"; command -v "$ADB_BIN" >/dev/null 2>&1 || [[ -x "$ADB_BIN" ]] || fail 66 TOOL_MISSING "Required command is unavailable: $ADB_BIN"
readonly AAPT_BIN="$(command -v aapt || true)"
[[ -n "$AAPT_BIN" ]] || fail 66 TOOL_MISSING 'Required command is unavailable: aapt'
validate_supplied_apk 'Explorer APK' "$explorer_apk" "$EXPLORER_PACKAGE"
validate_supplied_apk 'Smoke provider APK' "$provider_apk" "$SMOKE_PACKAGE"
validate_supplied_apk 'Todo APK' "$todo_apk" "$TODO_PACKAGE"
"$(dirname "$0")/validate-phase6-aosp-bundle.sh" "$bundle_root" >/dev/null 2>&1 \
    || fail 42 ARTIFACT 'AOSP bundle validation failed'
capture_provenance
devices="$($ADB_BIN devices | awk 'NR>1 && NF>=2 {print $1" "$2}')"; count="$(printf '%s\n' "$devices" | awk 'NF {c++} END {print c+0}')"; [[ "$count" == 1 ]] || fail 30 DEVICE_COUNT "Expected exactly one connected target, found $count"; read -r serial state <<<"$devices"; [[ "$state" == device ]] || fail 30 DEVICE_STATE "Target $serial is not authorized and ready (state: $state)"
shell() { "$ADB_BIN" -s "$serial" shell "$@"; }
api="$(shell getprop ro.build.version.sdk | tr -d '\r')"; [[ "$api" == "$EXPECTED_API" ]] || fail 31 API_LEVEL "Target $serial is API $api; API $EXPECTED_API is required"; [[ "$(shell getprop sys.boot_completed | tr -d '\r')" == 1 ]] || fail 32 BOOT "Target $serial has not completed boot"; actual_user="$(shell am get-current-user | tr -d '\r')"; [[ "$actual_user" == "$interactive_user" ]] || fail 33 USER "Target current user is $actual_user; approved interactive user is $interactive_user"; fingerprint="$(shell getprop ro.build.fingerprint | tr -d '\r')"; [[ -n "$fingerprint" ]] || fail 33 FINGERPRINT "Target $serial returned an empty fingerprint"
service="$(shell service check app_function 2>&1)" || fail 34 APP_FUNCTION_SERVICE "App Functions service is unavailable on target $serial"; grep -Fq found <<<"$service" || fail 34 APP_FUNCTION_SERVICE "App Functions service is unavailable on target $serial"
explorer_path="$(shell pm path --user "$interactive_user" "$EXPLORER_PACKAGE" | tr -d '\r')"; smoke_path="$(shell pm path --user "$interactive_user" "$SMOKE_PACKAGE" | tr -d '\r')"; todo_path="$(shell pm path --user "$interactive_user" "$TODO_PACKAGE" | tr -d '\r')"; [[ "$explorer_path" == package:/product/priv-app/* && "$smoke_path" == package:/product/* ]] || fail 35 PLACEMENT 'Explorer or smoke provider placement is unqualified'; [[ -n "$todo_path" ]] || fail 43 TODO_INSTALL "Todo package $TODO_PACKAGE is not installed after boot for user $interactive_user"
dump="$(shell dumpsys package "$EXPLORER_PACKAGE")" || fail 36 PERMISSION 'Explorer permission evidence is unavailable'; perm="$(shell pm check-permission "$EXECUTE_PERMISSION" "$EXPLORER_PACKAGE" 2>&1 || true)"; if [[ "$perm" != granted ]]; then [[ "$perm" == 'Unknown command: check-permission' ]] && grep -Eq "^[[:space:]]*$EXECUTE_PERMISSION: granted=true" <<<"$dump" || fail 36 PERMISSION "Explorer does not hold $EXECUTE_PERMISSION"; fi; grep -Fq android.app.appfunctions.AppFunctionService <<<"$dump" || fail 37 VISIBILITY 'Explorer installed manifest lacks scoped App Function service visibility'; grep -Fq QUERY_ALL_PACKAGES <<<"$dump" && fail 37 VISIBILITY 'Explorer unexpectedly holds broad package visibility'
uid() { sed -nE 's/^[[:space:]]*(userId|appId)=([0-9]+)[[:space:]]*$/\2/p' | head -1; }; explorer_uid="$(uid <<<"$dump")"; smoke_uid="$(shell dumpsys package "$SMOKE_PACKAGE" | uid)"; [[ -n "$explorer_uid" && -n "$smoke_uid" && "$explorer_uid" != "$smoke_uid" ]] || fail 38 CROSS_PACKAGE_IDENTITY 'Explorer and provider must have distinct nonempty UIDs'; todo_dump="$(shell dumpsys package "$TODO_PACKAGE")" || fail 43 TODO_INSTALL "Todo package $TODO_PACKAGE is not installed after boot for user $interactive_user"; { grep -Fq "$TODO_SERVICE" <<<"$todo_dump" || grep -Fq "$TODO_SERVICE_COMPONENT" <<<"$todo_dump"; } || fail 43 TODO_SERVICE "Todo service metadata is unavailable for $TODO_PACKAGE"
ready=false; for ((attempt=1;attempt<=max_attempts;attempt++)); do metadata="$(shell cmd app_function list-app-functions 2>&1)" || fail 39 METADATA_COMMAND 'App Function metadata listing failed'; if grep -Fq "$TODO_PACKAGE" <<<"$metadata" && grep -Fq "$TODO_FUNCTION" <<<"$metadata"; then ready=true; break; fi; ((attempt==max_attempts)) || sleep "$poll_interval_seconds"; done; [[ "$ready" == true ]] || fail 40 TODO_METADATA "Exact Todo metadata was not indexed after $max_attempts bounded attempts"
grep -Eq '^Machine report (fixture phrase|Todo stable ID):' "$review_evidence" && fail 41 HUMAN_REVIEW "Review evidence contains forbidden machine-report field: $(sed -nE 's/^(Machine report (fixture phrase|Todo stable ID):).*/\1/p' "$review_evidence" | head -1)"
field() {
    local label="$1" value count
    count="$(awk -v label="$label" '
        index($0, label ":") == 1 {
            value = substr($0, length(label) + 2)
            sub(/^[[:space:]]+/, "", value)
            sub(/[[:space:]]+$/, "", value)
            print value
        }
    ' "$review_evidence" | wc -l | tr -d ' ')"
    [[ "$count" == 1 ]] || fail 41 HUMAN_REVIEW "Review evidence field must appear exactly once: $label"
    value="$(awk -v label="$label" '
        index($0, label ":") == 1 {
            value = substr($0, length(label) + 2)
            sub(/^[[:space:]]+/, "", value)
            sub(/[[:space:]]+$/, "", value)
            print value
        }
    ' "$review_evidence")"
    [[ -n "$value" && "$value" != *'<'* && "$value" != *'>'* ]] \
        || fail 41 HUMAN_REVIEW "Review evidence field must have a non-placeholder value: $label"
    printf '%s' "$value"
}

review_version="$(field 'Review evidence version')"
todo_installed="$(field 'Todo installed after boot')"
reviewed_package="$(field 'Reviewed package')"
reviewed_function="$(field 'Reviewed function')"
fixture_phrase="$(field 'Fixture phrase')"
snapshot_package="$(field 'Immutable snapshot package')"
snapshot_function="$(field 'Immutable snapshot function')"
snapshot_arguments="$(field 'Immutable snapshot arguments')"
dispatch_count="$(field 'Authorized dispatch count')"
no_replay="$(field 'No retry or replay after review')"
returned_count="$(field 'Returned fixture Todo count')"
returned_id="$(field 'Returned Todo stable ID')"
returned_description="$(field 'Returned Todo description')"
returned_due_date="$(field 'Returned Todo due date')"
returned_completed="$(field 'Returned Todo completed')"
ui_id="$(field 'Todo UI stable ID')"
ui_description="$(field 'Todo UI description')"
ui_due_date="$(field 'Todo UI due date')"
ui_completed="$(field 'Todo UI completed')"
terminal_correlation="$(field 'Terminal correlation ID')"
history_correlation="$(field 'Reopened history correlation ID')"
history_package="$(field 'Reopened history package')"
history_function="$(field 'Reopened history function')"
history_outcome="$(field 'Reopened history outcome')"
history_diagnostic="$(field 'Reopened history diagnostic')"

[[ "$review_version" == 1 && "$todo_installed" == PASS && "$reviewed_package" == "$TODO_PACKAGE" && "$reviewed_function" == "$TODO_FUNCTION" && "$snapshot_package" == "$TODO_PACKAGE" && "$snapshot_function" == "$TODO_FUNCTION" && "$dispatch_count" == 1 && "$no_replay" == PASS && "$returned_count" == 1 && "$history_package" == "$TODO_PACKAGE" && "$history_function" == "$TODO_FUNCTION" && "$history_outcome" == success ]] \
    || fail 41 HUMAN_REVIEW 'Review evidence fixed facts do not prove the required Todo journey'
[[ "$snapshot_arguments" == *"$fixture_phrase"* && "$returned_description" == *"$fixture_phrase"* ]] \
    || fail 41 HUMAN_REVIEW 'Review evidence fixture phrase is not present in the snapshot and returned Todo description'
[[ "$returned_id" == "$ui_id" && "$returned_description" == "$ui_description" && "$returned_due_date" == "$ui_due_date" && "$returned_completed" == "$ui_completed" ]] \
    || fail 41 HUMAN_REVIEW 'Review evidence returned Todo does not match the visible Todo row'
[[ "$terminal_correlation" == "$history_correlation" ]] \
    || fail 41 HUMAN_REVIEW 'Review evidence terminal and reopened-history correlations do not match'
for f in Android.bp funcexplorer-product.mk permissions/privapp-permissions-funcexplorer.xml; do [[ -f "$bundle_root/$f" ]] || fail 42 ARTIFACT "Bundle evidence file is missing: $f"; done
review_hash="$(sha256 "$review_evidence")"; dir="$(dirname "$report")"; mkdir -p "$dir"; tmp="$(mktemp "$dir/.phase6-pass.XXXXXX")"; { printf '# Phase 26 Authorized Todo Acceptance\n\n## Final status\n\n**PASS** — authorized-image Todo acceptance preflight and separate human review passed.\n\n'; printf '| Evidence | Value |\n|---|---|\n'; printf '| Branch revision | `%s` |\n| Source commit | `%s` |\n| Lunch target | `%s` |\n| Interactive user | `%s` |\n| Fingerprint | `%s` |\n| Explorer placement | `%s` |\n| Smoke placement | `%s` |\n| Todo installed path | `%s` |\n| Explorer UID | `%s` |\n| Smoke UID | `%s` |\n| Metadata attempts | `%s` |\n| Review evidence path | `%s` |\n| Review evidence SHA-256 | `%s` |\n' "$branch_revision" "$source_commit" "$lunch_target" "$interactive_user" "$fingerprint" "$explorer_path" "$smoke_path" "$todo_path" "$explorer_uid" "$smoke_uid" "$attempt" "$review_evidence" "$review_hash"; printf '\n## Validated artifact provenance\n\n| Evidence | Value |\n|---|---|\n%s\n' "$provenance_rows"; } >"$tmp"; mv "$tmp" "$report"; printf 'PASS: installed Phase 26 evidence published atomically to %s\n' "$report"
