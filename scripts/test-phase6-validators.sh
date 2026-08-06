#!/usr/bin/env bash
set -Eeuo pipefail

readonly SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
readonly HOST_VALIDATOR="$SCRIPT_DIR/validate-phase6-aosp-bundle.sh"
readonly INSTALLED_VALIDATOR="$SCRIPT_DIR/verify-installed-phase6.sh"
readonly FIXTURE_ROOT="$SCRIPT_DIR/testdata/phase6/incomplete-aosp"
readonly FAKE_ADB="$SCRIPT_DIR/testdata/phase6/fake-adb.sh"

TMP_DIR="$(mktemp -d "${TMPDIR:-/tmp}/phase6-validator-contracts.XXXXXX")"
trap 'rm -rf "$TMP_DIR"' EXIT

FAKE_AAPT_DIR="$TMP_DIR/fake-aapt"
mkdir -p "$FAKE_AAPT_DIR"
printf '%s\n' '#!/usr/bin/env bash' 'set -Eeuo pipefail' \
    '[[ "$1 $2" == "dump badging" ]] || exit 91' \
    'case "${FAKE_AAPT_SCENARIO:-ready}:$(basename "$3")" in' \
    '  inspection_failure:*) exit 1 ;;' \
    '  explorer_mismatch:explorer.apk|provider_mismatch:provider.apk|todo_mismatch:todo.apk) printf "package: name='\''io.github.ole.wrong'\'' versionCode='\''1'\''\\n" ;;' \
    '  *:explorer.apk|*:AppFunctionsExplorer-unsigned.apk) printf "package: name='\''io.github.ole.funcexplorer'\'' versionCode='\''1'\''\\n" ;;' \
    '  *:provider.apk|*:AppFunctionsExplorerSmokeProvider-unsigned.apk) printf "package: name='\''io.github.ole.funcexplorer.smokeprovider'\'' versionCode='\''1'\''\\n" ;;' \
    '  *:todo.apk) printf "package: name='\''io.github.ole.todo'\'' versionCode='\''1'\''\\n" ;;' \
    '  *) exit 92 ;;' 'esac' >"$FAKE_AAPT_DIR/aapt"
chmod +x "$FAKE_AAPT_DIR/aapt"

make_apk_fixture() {
    local name="$1"
    local output="$TMP_DIR/$name"
    local payload="$TMP_DIR/$name-payload"
    mkdir -p "$payload"
    printf 'fixture\n' >"$payload/AndroidManifest.xml"
    (cd "$payload" && zip -q "$output" AndroidManifest.xml)
    printf '%s\n' "$output"
}

EXPLORER_APK_FIXTURE="$(make_apk_fixture explorer.apk)"
PROVIDER_APK_FIXTURE="$(make_apk_fixture provider.apk)"
TODO_APK_FIXTURE="$(make_apk_fixture todo.apk)"

fail() {
    printf 'TEST-FAIL: %s\n' "$*" >&2
    exit 1
}

capture() {
    local name="$1"
    shift
    local status=0
    "$@" >"$TMP_DIR/$name.stdout" 2>"$TMP_DIR/$name.stderr" || status=$?
    printf '%s\n' "$status" >"$TMP_DIR/$name.status"
}

assert_contract() {
    local name="$1" expected_exit="$2" expected_stage="$3" expected_message="$4"
    local actual_exit
    actual_exit="$(<"$TMP_DIR/$name.status")"
    [[ "$actual_exit" == "$expected_exit" ]] \
        || fail "$name exit: expected $expected_exit, got $actual_exit"
    if [[ "$expected_stage" == "PASS" ]]; then
        [[ -s "$TMP_DIR/$name.stdout" ]] || fail "$name stdout: expected PASS output"
        [[ ! -s "$TMP_DIR/$name.stderr" ]] || fail "$name stderr: expected empty output"
    else
        [[ ! -s "$TMP_DIR/$name.stdout" ]] \
            || fail "$name stdout: expected empty output"
        [[ "$(<"$TMP_DIR/$name.stderr")" == "ERROR[$expected_stage]: $expected_message" ]] \
            || fail "$name stderr contract differed"
    fi
}

common_installed_args=(
    --branch-revision android16-test-revision
    --lunch-target aosp_cf_x86_64_phone-trunk_staging-userdebug
    --interactive-user 0
    --source-commit 0123456789abcdef0123456789abcdef01234567
    --explorer-apk "$EXPLORER_APK_FIXTURE"
    --provider-apk "$PROVIDER_APK_FIXTURE"
    --todo-apk "$TODO_APK_FIXTURE"
    --bundle-root "$REPO_ROOT/aosp/packages/apps/funcexplorer"
    --poll-interval-seconds 1
    --max-attempts 3
    --report "$TMP_DIR/installed-report.md"
    --review-evidence "$TMP_DIR/todo-review-evidence.md"
)

printf '%s\n' \
    'Review evidence version: 1' \
    'Todo installed after boot: PASS' \
    'Reviewed package: io.github.ole.todo' \
    'Reviewed function: io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos' \
    'Fixture phrase: phase6-unique-fixture' \
    'Immutable snapshot package: io.github.ole.todo' \
    'Immutable snapshot function: io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos' \
    'Immutable snapshot arguments: phrase=phase6-unique-fixture' \
    'Authorized dispatch count: 1' \
    'No retry or replay after review: PASS' \
    'Returned fixture Todo count: 1' \
    'Returned Todo stable ID: opaque-phase6-id' \
    'Returned Todo description: phase6-unique-fixture' \
    'Returned Todo due date: 2030-01-02' \
    'Returned Todo completed: false' \
    'Todo UI stable ID: opaque-phase6-id' \
    'Todo UI description: phase6-unique-fixture' \
    'Todo UI due date: 2030-01-02' \
    'Todo UI completed: false' \
    'Terminal correlation ID: phase6-correlation' \
    'Reopened history correlation ID: phase6-correlation' \
    'Reopened history package: io.github.ole.todo' \
    'Reopened history function: io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos' \
    'Reopened history outcome: success' \
    'Reopened history diagnostic: SUCCESS/OK' \
    >"$TMP_DIR/todo-review-evidence.md"

run_installed_case() {
    local name="$1" scenario="$2" expected_exit="$3" expected_stage="$4" expected_message="$5"
    shift 5
    capture "$name" env PATH="$FAKE_AAPT_DIR:$PATH" FAKE_AAPT_SCENARIO="$scenario" FAKE_ADB_SCENARIO="$scenario" ADB_BIN="$FAKE_ADB" \
        "$INSTALLED_VALIDATOR" "$@"
    assert_contract "$name" "$expected_exit" "$expected_stage" "$expected_message"
}

capture incomplete_host "$HOST_VALIDATOR" "$FIXTURE_ROOT"
assert_contract incomplete_host 20 HOST_LAYOUT \
    "Required bundle path is missing: permissions/privapp-permissions-funcexplorer.xml"

USES_LIBS_FIXTURE="$TMP_DIR/uses-libs-mismatch"
cp -R "$REPO_ROOT/aosp/packages/apps/funcexplorer" "$USES_LIBS_FIXTURE"
sed '/"androidx.window.sidecar",/d' "$USES_LIBS_FIXTURE/Android.bp" \
    >"$USES_LIBS_FIXTURE/Android.bp.tmp"
mv "$USES_LIBS_FIXTURE/Android.bp.tmp" "$USES_LIBS_FIXTURE/Android.bp"
capture uses_libs_mismatch "$HOST_VALIDATOR" "$USES_LIBS_FIXTURE"
assert_contract uses_libs_mismatch 21 HOST_POLICY \
    "Soong modules violate the product/privilege/signing contract"

run_host_case() {
    local name="$1" expected_exit="$2" expected_stage="$3" expected_message="$4" fixture="$5"
    capture "$name" "$HOST_VALIDATOR" "$fixture"
    assert_contract "$name" "$expected_exit" "$expected_stage" "$expected_message"
}

make_bundle_fixture() {
    local name="$1"
    local fixture="$TMP_DIR/$name"
    cp -R "$REPO_ROOT/aosp/packages/apps/funcexplorer" "$fixture"
    printf '%s\n' "$fixture"
}

TODO_COUPLING_FIXTURE="$(make_bundle_fixture todo-coupling)"
printf '%s\n' '# io.github.ole.todo must not be a product module' \
    >>"$TODO_COUPLING_FIXTURE/funcexplorer-product.mk"
run_host_case todo_coupling 22 HOST_BOUNDARY \
    "Functions Todo coupling is forbidden" "$TODO_COUPLING_FIXTURE"

EXTRA_MODULE_FIXTURE="$(make_bundle_fixture extra-module)"
printf '%s\n' '    AppFunctionsUnexpectedProvider' >>"$EXTRA_MODULE_FIXTURE/funcexplorer-product.mk"
run_host_case extra_product_module 21 HOST_POLICY \
    "Product fragment must include only the generic Explorer modules" "$EXTRA_MODULE_FIXTURE"

BROAD_VISIBILITY_FIXTURE="$(make_bundle_fixture broad-visibility)"
printf '%s\n' '# QUERY_ALL_PACKAGES is forbidden' >>"$BROAD_VISIBILITY_FIXTURE/Android.bp"
run_host_case broad_visibility 22 HOST_BOUNDARY \
    "Broad package visibility policy is forbidden" "$BROAD_VISIBILITY_FIXTURE"

BROKEN_ALLOWLIST_FIXTURE="$(make_bundle_fixture broad-allowlist)"
sed 's#</privapp-permissions>#    <permission name="android.permission.QUERY_ALL_PACKAGES" />\n    </privapp-permissions>#' \
    "$BROKEN_ALLOWLIST_FIXTURE/permissions/privapp-permissions-funcexplorer.xml" \
    >"$BROKEN_ALLOWLIST_FIXTURE/permissions/allowlist.tmp"
mv "$BROKEN_ALLOWLIST_FIXTURE/permissions/allowlist.tmp" \
    "$BROKEN_ALLOWLIST_FIXTURE/permissions/privapp-permissions-funcexplorer.xml"
run_host_case broad_allowlist 21 HOST_POLICY \
    "Permission allowlist must grant only EXECUTE_APP_FUNCTIONS to the Explorer" "$BROKEN_ALLOWLIST_FIXTURE"

NAMED_CHECKOUT_FIXTURE="$(make_bundle_fixture named-checkout)"
printf '%s\n' '# /Users/operator/checkout is not reusable' >>"$NAMED_CHECKOUT_FIXTURE/Android.bp"
run_host_case named_checkout 22 HOST_BOUNDARY \
    "Device-specific or checkout-absolute paths are forbidden" "$NAMED_CHECKOUT_FIXTURE"

FAKE_GIT_DIR="$TMP_DIR/fake-git"
mkdir -p "$FAKE_GIT_DIR"
printf '%s\n' '#!/usr/bin/env bash' 'exit 0' >"$FAKE_GIT_DIR/git"
chmod +x "$FAKE_GIT_DIR/git"
TRACKED_APK_FIXTURE="$(make_bundle_fixture tracked-apk)"
capture tracked_apk env PATH="$FAKE_GIT_DIR:$PATH" "$HOST_VALIDATOR" "$TRACKED_APK_FIXTURE"
assert_contract tracked_apk 26 HOST_GIT \
    "Generated staged APKs must not be tracked by Git"

capture host_provenance "$HOST_VALIDATOR"
[[ "$(<"$TMP_DIR/host_provenance.status")" == "0" ]] \
    || fail "host provenance fixture must validate"
rg -q '^SHA-256: AppFunctionsExplorer-unsigned.apk ' "$TMP_DIR/host_provenance.stdout" \
    || fail "host validator must report Explorer SHA-256 provenance"
rg -q '^SHA-256: AppFunctionsExplorerSmokeProvider-unsigned.apk ' "$TMP_DIR/host_provenance.stdout" \
    || fail "host validator must report smoke-provider SHA-256 provenance"

for input in \
    branch-revision lunch-target interactive-user source-commit explorer-apk \
    provider-apk todo-apk bundle-root poll-interval-seconds max-attempts report review-evidence
do
    omitted=()
    skip_next=false
    for arg in "${common_installed_args[@]}"; do
        if [[ "$skip_next" == "true" ]]; then
            skip_next=false
            continue
        fi
        if [[ "$arg" == "--$input" ]]; then
            skip_next=true
            continue
        fi
        omitted+=("$arg")
    done
    run_installed_case "missing_${input//-/_}" ready 64 INPUT_MISSING \
        "Required identity input is missing: --$input" "${omitted[@]}"
done

run_installed_case zero_devices zero_devices 30 DEVICE_COUNT \
    "Expected exactly one connected target, found 0" "${common_installed_args[@]}"
run_installed_case multiple_devices multiple_devices 30 DEVICE_COUNT \
    "Expected exactly one connected target, found 2" "${common_installed_args[@]}"
run_installed_case wrong_api wrong_api 31 API_LEVEL \
    "Target phase6-one is API 35; API 36 is required" "${common_installed_args[@]}"
run_installed_case missing_service missing_service 34 APP_FUNCTION_SERVICE \
    "App Functions service is unavailable on target phase6-one" "${common_installed_args[@]}"
run_installed_case todo_not_installed todo_not_installed 43 TODO_INSTALL \
    "Todo package io.github.ole.todo is not installed after boot for user 0" \
    "${common_installed_args[@]}"
run_installed_case todo_metadata_absent todo_metadata_absent 40 TODO_METADATA \
    "Exact Todo metadata was not indexed after 3 bounded attempts" \
    "${common_installed_args[@]}"
run_installed_case fallback_granted_appid ready 0 PASS "" \
    "${common_installed_args[@]}"
run_installed_case direct_granted_userid direct_granted_userid 0 PASS "" \
    "${common_installed_args[@]}"
assert_pass_report() {
    [[ -f "$TMP_DIR/installed-report.md" ]] || fail "Todo PASS report was not published"
    rg -q '^\*\*PASS\*\*' "$TMP_DIR/installed-report.md" \
        || fail "Todo PASS report did not declare PASS"
    rg -q 'Review evidence SHA-256' "$TMP_DIR/installed-report.md" \
        || fail "Todo PASS report must bind the review evidence hash"
    for provenance in \
        'Explorer APK SHA-256' 'Smoke provider APK SHA-256' 'Todo APK SHA-256' \
        'Android.bp SHA-256' 'Product fragment SHA-256' \
        'Explorer permission XML SHA-256'; do
        rg -q "$provenance" "$TMP_DIR/installed-report.md" \
            || fail "Todo PASS report must bind $provenance provenance"
    done
    ! rg -q 'phase6-unique-fixture|opaque-phase6-id' "$TMP_DIR/installed-report.md" \
        || fail "Todo PASS report leaked private review values"
}
assert_pass_report

replace_argument_value() {
    local source_name="$1" replacement="$2"
    REPLACED_ARGUMENTS=("${common_installed_args[@]}")
    for index in "${!REPLACED_ARGUMENTS[@]}"; do
        if [[ "${REPLACED_ARGUMENTS[$index]}" == "--$source_name" ]]; then
            REPLACED_ARGUMENTS[$((index + 1))]="$replacement"
            return 0
        fi
    done
    fail "missing common argument: --$source_name"
}

MISSING_POLICY_BUNDLE="$(make_bundle_fixture missing-policy)"
rm "$MISSING_POLICY_BUNDLE/permissions/privapp-permissions-funcexplorer.xml"
replace_argument_value bundle-root "$MISSING_POLICY_BUNDLE"
run_installed_case missing_bundle_policy ready 42 ARTIFACT \
    "AOSP bundle validation failed" "${REPLACED_ARGUMENTS[@]}"

MUTATED_POLICY_BUNDLE="$(make_bundle_fixture mutated-policy)"
printf '%s\n' '# io.github.ole.todo invalidates this generic bundle' \
    >>"$MUTATED_POLICY_BUNDLE/funcexplorer-product.mk"
replace_argument_value bundle-root "$MUTATED_POLICY_BUNDLE"
run_installed_case mutated_bundle_policy ready 42 ARTIFACT \
    "AOSP bundle validation failed" "${REPLACED_ARGUMENTS[@]}"

invalid_apk_args=("${common_installed_args[@]}")
for index in "${!invalid_apk_args[@]}"; do
    [[ "${invalid_apk_args[$index]}" == "--todo-apk" ]] \
        && invalid_apk_args[$((index + 1))]="$FIXTURE_ROOT/Android.bp"
done
run_installed_case text_file_apk ready 42 ARTIFACT \
    "APK archive is unreadable for Todo APK: Android.bp" "${invalid_apk_args[@]}"

for role in explorer provider todo; do
    mismatch_args=("${common_installed_args[@]}")
    case "$role" in
        explorer) label='Explorer APK' ;;
        provider) label='Smoke provider APK' ;;
        todo) label='Todo APK' ;;
    esac
    run_installed_case "${role}_package_mismatch" "${role}_mismatch" 42 ARTIFACT \
        "APK package mismatch for $label" "${mismatch_args[@]}"
done
run_installed_case aapt_inspection_failure inspection_failure 42 ARTIFACT \
    "APK package inspection failed for Explorer APK: explorer.apk" "${common_installed_args[@]}"
run_installed_case fallback_permission_absent fallback_permission_absent 36 PERMISSION \
    "Explorer does not hold android.permission.EXECUTE_APP_FUNCTIONS" \
    "${common_installed_args[@]}"
run_installed_case fallback_permission_denied fallback_permission_denied 36 PERMISSION \
    "Explorer does not hold android.permission.EXECUTE_APP_FUNCTIONS" \
    "${common_installed_args[@]}"
run_installed_case unexpected_permission_output unexpected_permission_output 36 PERMISSION \
    "Explorer does not hold android.permission.EXECUTE_APP_FUNCTIONS" \
    "${common_installed_args[@]}"
run_installed_case missing_uid missing_uid 38 CROSS_PACKAGE_IDENTITY \
    "Explorer and provider must have distinct nonempty UIDs" \
    "${common_installed_args[@]}"
run_installed_case same_uid same_uid 38 CROSS_PACKAGE_IDENTITY \
    "Explorer and provider must have distinct nonempty UIDs" \
    "${common_installed_args[@]}"

LEAKED_EVIDENCE="$TMP_DIR/leaked-report-evidence.md"
cp "$TMP_DIR/todo-review-evidence.md" "$LEAKED_EVIDENCE"
printf '%s\n' 'Machine report fixture phrase: phase6-unique-fixture' >>"$LEAKED_EVIDENCE"
leaked_args=("${common_installed_args[@]}")
for index in "${!leaked_args[@]}"; do
    [[ "${leaked_args[$index]}" == "--review-evidence" ]] && leaked_args[$((index + 1))]="$LEAKED_EVIDENCE"
done
run_installed_case leaked_review ready 41 HUMAN_REVIEW \
    "Review evidence contains forbidden machine-report field: Machine report fixture phrase:" \
    "${leaked_args[@]}"

MISSING_HISTORY_EVIDENCE="$TMP_DIR/missing-history-evidence.md"
sed '/Reopened history correlation ID:/d' "$TMP_DIR/todo-review-evidence.md" >"$MISSING_HISTORY_EVIDENCE"
missing_history_args=("${common_installed_args[@]}")
for index in "${!missing_history_args[@]}"; do
    [[ "${missing_history_args[$index]}" == "--review-evidence" ]] && missing_history_args[$((index + 1))]="$MISSING_HISTORY_EVIDENCE"
done
run_installed_case missing_history ready 41 HUMAN_REVIEW \
    "Review evidence field must appear exactly once: Reopened history correlation ID" \
    "${missing_history_args[@]}"

review_evidence_args() {
    local evidence="$1"
    REVIEW_EVIDENCE_ARGS=("${common_installed_args[@]}")
    for index in "${!REVIEW_EVIDENCE_ARGS[@]}"; do
        if [[ "${REVIEW_EVIDENCE_ARGS[$index]}" == "--review-evidence" ]]; then
            REVIEW_EVIDENCE_ARGS[$((index + 1))]="$evidence"
            return 0
        fi
    done
    return 1
}

reject_review_value() {
    local name="$1" field_name="$2" replacement="$3" expected_message="$4"
    local evidence="$TMP_DIR/${name}.md"
    sed "s|^${field_name}:.*|${field_name}: ${replacement}|" \
        "$TMP_DIR/todo-review-evidence.md" >"$evidence"
    review_evidence_args "$evidence"
    run_installed_case "$name" ready 41 HUMAN_REVIEW "$expected_message" "${REVIEW_EVIDENCE_ARGS[@]}"
}

# Each reviewer-controlled value must be real and every claimed relationship must refuse a mismatch.
reject_review_value blank_fixture_phrase 'Fixture phrase' '' \
    'Review evidence field must have a non-placeholder value: Fixture phrase'
reject_review_value placeholder_returned_id 'Returned Todo stable ID' '<opaque stable ID>' \
    'Review evidence field must have a non-placeholder value: Returned Todo stable ID'
reject_review_value mismatched_snapshot_phrase 'Immutable snapshot arguments' 'query: different-fixture' \
    'Review evidence fixture phrase is not present in the snapshot and returned Todo description'
reject_review_value mismatched_returned_description 'Returned Todo description' 'different-fixture' \
    'Review evidence fixture phrase is not present in the snapshot and returned Todo description'
reject_review_value mismatched_ui_id 'Todo UI stable ID' 'different-id' \
    'Review evidence returned Todo does not match the visible Todo row'
reject_review_value mismatched_ui_description 'Todo UI description' 'different-description' \
    'Review evidence returned Todo does not match the visible Todo row'
reject_review_value mismatched_ui_due_date 'Todo UI due date' '2031-01-02' \
    'Review evidence returned Todo does not match the visible Todo row'
reject_review_value mismatched_ui_completed 'Todo UI completed' 'true' \
    'Review evidence returned Todo does not match the visible Todo row'
reject_review_value mismatched_history_correlation 'Reopened history correlation ID' 'different-correlation' \
    'Review evidence terminal and reopened-history correlations do not match'

DUPLICATE_FIELD_EVIDENCE="$TMP_DIR/duplicate-returned-id-evidence.md"
cp "$TMP_DIR/todo-review-evidence.md" "$DUPLICATE_FIELD_EVIDENCE"
printf '%s\n' 'Returned Todo stable ID: duplicate-id' >>"$DUPLICATE_FIELD_EVIDENCE"
review_evidence_args "$DUPLICATE_FIELD_EVIDENCE"
run_installed_case duplicate_returned_id ready 41 HUMAN_REVIEW \
    'Review evidence field must appear exactly once: Returned Todo stable ID' \
    "${REVIEW_EVIDENCE_ARGS[@]}"

# Prove exit, stage, and message are each independently part of the contract.
: >"$TMP_DIR/arbitrary.stdout"
printf '99\n' >"$TMP_DIR/arbitrary.status"
printf 'ERROR[HOST_LAYOUT]: expected message\n' >"$TMP_DIR/arbitrary.stderr"
if (assert_contract arbitrary 20 HOST_LAYOUT "expected message") >/dev/null 2>&1; then
    fail "arbitrary nonzero exit was incorrectly accepted"
fi
printf '20\n' >"$TMP_DIR/arbitrary.status"
printf 'ERROR[WRONG_STAGE]: expected message\n' >"$TMP_DIR/arbitrary.stderr"
if (assert_contract arbitrary 20 HOST_LAYOUT "expected message") >/dev/null 2>&1; then
    fail "wrong stage code was incorrectly accepted"
fi
printf 'ERROR[HOST_LAYOUT]: wrong message\n' >"$TMP_DIR/arbitrary.stderr"
if (assert_contract arbitrary 20 HOST_LAYOUT "expected message") >/dev/null 2>&1; then
    fail "wrong refusal message was incorrectly accepted"
fi

printf 'PASS: exact reusable AOSP validator refusal contracts\n'
