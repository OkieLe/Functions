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
    [[ ! -s "$TMP_DIR/$name.stdout" ]] \
        || fail "$name stdout: expected empty output"
    [[ "$(<"$TMP_DIR/$name.stderr")" == "ERROR[$expected_stage]: $expected_message" ]] \
        || fail "$name stderr contract differed"
}

common_installed_args=(
    --branch-revision android16-test-revision
    --lunch-target aosp_cf_x86_64_phone-trunk_staging-userdebug
    --interactive-user 0
    --source-commit 0123456789abcdef0123456789abcdef01234567
    --explorer-apk "$FIXTURE_ROOT/Android.bp"
    --provider-apk "$FIXTURE_ROOT/funcexplorer-product.mk"
    --bundle-root "$FIXTURE_ROOT"
    --poll-interval-seconds 1
    --max-attempts 3
    --report "$TMP_DIR/installed-report.md"
    --review-evidence "$FIXTURE_ROOT/privapp-permissions-funcexplorer.xml"
)

run_installed_case() {
    local name="$1" scenario="$2" expected_exit="$3" expected_stage="$4" expected_message="$5"
    shift 5
    capture "$name" env FAKE_ADB_SCENARIO="$scenario" ADB_BIN="$FAKE_ADB" \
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
    provider-apk bundle-root poll-interval-seconds max-attempts report review-evidence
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
run_installed_case fallback_granted_appid ready 41 HUMAN_REVIEW \
    "Review evidence is missing exact line: Readiness dashboard cards: PASS" \
    "${common_installed_args[@]}"
run_installed_case direct_granted_userid direct_granted_userid 41 HUMAN_REVIEW \
    "Review evidence is missing exact line: Readiness dashboard cards: PASS" \
    "${common_installed_args[@]}"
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
