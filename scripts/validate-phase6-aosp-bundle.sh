#!/usr/bin/env bash
set -Eeuo pipefail

readonly SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
readonly DEFAULT_BUNDLE_ROOT="$REPO_ROOT/aosp/packages/apps/funcexplorer"
readonly EXPLORER_PACKAGE="io.github.ole.funcexplorer"
readonly PROVIDER_PACKAGE="io.github.ole.funcexplorer.smokeprovider"
readonly EXECUTE_PERMISSION="android.permission.EXECUTE_APP_FUNCTIONS"
readonly EXPLORER_APK="AppFunctionsExplorer-unsigned.apk"
readonly PROVIDER_APK="AppFunctionsExplorerSmokeProvider-unsigned.apk"

fail() {
    local exit_code="$1" stage="$2"
    shift 2
    printf 'ERROR[%s]: %s\n' "$stage" "$*" >&2
    exit "$exit_code"
}

require_file() {
    local relative="$1"
    [[ -f "$BUNDLE_ROOT/$relative" ]] \
        || fail 20 HOST_LAYOUT "Required bundle path is missing: $relative"
}

require_literal() {
    local file="$1" literal="$2" message="$3"
    grep -Fq "$literal" "$file" || fail 21 HOST_POLICY "$message"
}

reject_pattern() {
    local pattern="$1" message="$2"
    if grep -EIRq --exclude='*.apk' --exclude='README.md' "$pattern" \
        "$BUNDLE_ROOT" "$REPO_ROOT/explorer/src/main" \
        "$REPO_ROOT/explorer/build.gradle.kts" \
        "$REPO_ROOT/explorer-smoke-provider/build.gradle.kts"; then
        fail 22 HOST_BOUNDARY "$message"
    fi
}

find_aapt() {
    if command -v aapt >/dev/null 2>&1; then
        command -v aapt
        return
    fi
    local sdk_root="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
    local candidate
    candidate="$(find "$sdk_root/build-tools" -mindepth 2 -maxdepth 2 -type f -name aapt 2>/dev/null \
        | sort -V | tail -1)"
    [[ -n "$candidate" ]] || fail 23 HOST_TOOL "Required Android tool is unavailable: aapt"
    printf '%s\n' "$candidate"
}

assert_apk_package() {
    local apk="$1" expected="$2" actual
    actual="$("$AAPT_BIN" dump badging "$apk" 2>/dev/null | sed -n "s/^package: name='\\([^']*\\)'.*/\\1/p" | head -1)"
    [[ "$actual" == "$expected" ]] \
        || fail 24 HOST_APK "APK package mismatch for ${apk##*/}: expected $expected, found ${actual:-unknown}"
}

assert_unsigned() {
    local apk="$1"
    if unzip -Z1 "$apk" | grep -Eiq '^META-INF/[^/]+\.(RSA|DSA|EC|SF)$'; then
        fail 25 HOST_SIGNING "Staged APK must be unsigned before Soong: ${apk##*/}"
    fi
}

report_sha256() {
    local file="$1"
    local digest
    digest="$(shasum -a 256 "$file" | awk '{print $1}')"
    printf 'SHA-256: %s %s\n' "${file##*/}" "$digest"
}

BUNDLE_ROOT="${1:-$DEFAULT_BUNDLE_ROOT}"
[[ -d "$BUNDLE_ROOT" ]] || fail 20 HOST_LAYOUT "Bundle directory is missing: $BUNDLE_ROOT"
BUNDLE_ROOT="$(cd "$BUNDLE_ROOT" && pwd)"

# Keep this order stable: the negative fixture deliberately fails on the first path.
require_file permissions/privapp-permissions-funcexplorer.xml
require_file Android.bp
require_file funcexplorer-product.mk
require_file prebuilt/.gitignore
require_file "prebuilt/$EXPLORER_APK"
require_file "prebuilt/$PROVIDER_APK"

readonly BP="$BUNDLE_ROOT/Android.bp"
readonly PRODUCT_MK="$BUNDLE_ROOT/funcexplorer-product.mk"
readonly ALLOWLIST="$BUNDLE_ROOT/permissions/privapp-permissions-funcexplorer.xml"
readonly EXPLORER_APK_PATH="$BUNDLE_ROOT/prebuilt/$EXPLORER_APK"
readonly PROVIDER_APK_PATH="$BUNDLE_ROOT/prebuilt/$PROVIDER_APK"

require_literal "$BP" 'name: "AppFunctionsExplorer"' "Explorer Soong module name is missing"
require_literal "$BP" "apk: \"prebuilt/$EXPLORER_APK\"" "Explorer staged filename differs from Android.bp"
require_literal "$BP" 'name: "AppFunctionsExplorerSmokeProvider"' "Provider Soong module name is missing"
require_literal "$BP" "apk: \"prebuilt/$PROVIDER_APK\"" "Provider staged filename differs from Android.bp"
require_literal "$BP" 'name: "privapp-permissions-funcexplorer.xml"' "Allowlist Soong module is missing"
require_literal "$BP" 'src: "permissions/privapp-permissions-funcexplorer.xml"' "Allowlist source path is incorrect"

python3 - "$BP" <<'PY' 2>/dev/null || fail 21 HOST_POLICY "Soong modules violate the product/privilege/signing contract"
import pathlib
import re
import sys

text = pathlib.Path(sys.argv[1]).read_text(encoding="utf-8")
blocks = {
    name: body
    for body in re.findall(r"(?:android_app_import|prebuilt_etc)\s*\{(.*?)\n\}", text, re.S)
    for name in re.findall(r'name:\s*"([^"]+)"', body)
}
expected = {
    "AppFunctionsExplorer",
    "AppFunctionsExplorerSmokeProvider",
    "privapp-permissions-funcexplorer.xml",
}
if set(blocks) != expected:
    raise SystemExit("module set mismatch")
if any('product_specific: true' not in blocks[name] for name in expected):
    raise SystemExit("missing product_specific")
if 'privileged: true' not in blocks["AppFunctionsExplorer"]:
    raise SystemExit("Explorer is not privileged")
if 'privileged: true' in blocks["AppFunctionsExplorerSmokeProvider"]:
    raise SystemExit("fixture must not be privileged")
for name in ("AppFunctionsExplorer", "AppFunctionsExplorerSmokeProvider"):
    if 'certificate: "platform"' not in blocks[name] or "presigned:" in blocks[name]:
        raise SystemExit("invalid signing policy")
expected_optional_uses_libs = {
    "AppFunctionsExplorer": [
        "com.android.extensions.appfunctions",
        "androidx.window.extensions",
        "androidx.window.sidecar",
    ],
    "AppFunctionsExplorerSmokeProvider": [
        "com.android.extensions.appfunctions",
    ],
}
for name, expected_libraries in expected_optional_uses_libs.items():
    match = re.search(r"optional_uses_libs:\s*\[(.*?)\]", blocks[name], re.S)
    actual_libraries = re.findall(r'"([^"]+)"', match.group(1)) if match else []
    if actual_libraries != expected_libraries:
        raise SystemExit(1)
PY

for module in AppFunctionsExplorer AppFunctionsExplorerSmokeProvider privapp-permissions-funcexplorer.xml; do
    require_literal "$PRODUCT_MK" "$module" "Product fragment omits required module: $module"
done

python3 - "$PRODUCT_MK" <<'PY' 2>/dev/null \
    || fail 21 HOST_POLICY "Product fragment must include only the generic Explorer modules"
import pathlib
import re
import sys

lines = [line.split("#", 1)[0].strip() for line in pathlib.Path(sys.argv[1]).read_text().splitlines()]
modules = [line.rstrip("\\").strip() for line in lines if line and not line.startswith("PRODUCT_PACKAGES")]
if modules != [
    "AppFunctionsExplorer",
    "AppFunctionsExplorerSmokeProvider",
    "privapp-permissions-funcexplorer.xml",
]:
    raise SystemExit(1)
PY

python3 - "$ALLOWLIST" "$EXPLORER_PACKAGE" "$EXECUTE_PERMISSION" <<'PY' 2>/dev/null \
    || fail 21 HOST_POLICY "Permission allowlist must grant only EXECUTE_APP_FUNCTIONS to the Explorer"
import sys
import xml.etree.ElementTree as ET

root = ET.parse(sys.argv[1]).getroot()
entries = root.findall("privapp-permissions")
if len(entries) != 1 or entries[0].attrib.get("package") != sys.argv[2]:
    raise SystemExit("package mismatch")
permissions = [item.attrib.get("name") for item in entries[0].findall("permission")]
if permissions != [sys.argv[3]]:
    raise SystemExit("permission mismatch")
PY

reject_pattern 'QUERY_ALL_PACKAGES' "Broad package visibility policy is forbidden"
reject_pattern 'io\.github\.ole\.todo|Todo(AppFunction|Repository|Entity|Dto|Service)?' \
    "Functions Todo coupling is forbidden"
reject_pattern 'project\s*\(\s*["'\'']:(app|explorer)["'\'']\s*\)' \
    "Explorer and fixture must not declare project dependencies"
reject_pattern '(^|[[:space:]="'\''])(/Users/|/home/|device/|vendor/)|PRODUCT_DEVICE|TARGET_DEVICE' \
    "Device-specific or checkout-absolute paths are forbidden"

require_literal "$BUNDLE_ROOT/prebuilt/.gitignore" '*.apk' \
    "Generated APK ignore policy is missing"
require_literal "$BUNDLE_ROOT/prebuilt/.gitignore" '!.gitignore' \
    "Generated APK ignore policy must retain its ignore file"

require_literal "$REPO_ROOT/explorer/src/main/AndroidManifest.xml" "$EXECUTE_PERMISSION" \
    "Explorer manifest does not request EXECUTE_APP_FUNCTIONS"
require_literal "$REPO_ROOT/explorer/src/main/AndroidManifest.xml" \
    "android.app.appfunctions.AppFunctionService" \
    "Explorer manifest does not declare scoped App Function service visibility"

readonly AAPT_BIN="$(find_aapt)"
assert_apk_package "$EXPLORER_APK_PATH" "$EXPLORER_PACKAGE"
assert_apk_package "$PROVIDER_APK_PATH" "$PROVIDER_PACKAGE"
assert_unsigned "$EXPLORER_APK_PATH"
assert_unsigned "$PROVIDER_APK_PATH"

if git -C "$REPO_ROOT" ls-files --error-unmatch \
    "${EXPLORER_APK_PATH#"$REPO_ROOT/"}" >/dev/null 2>&1 \
    || git -C "$REPO_ROOT" ls-files --error-unmatch \
    "${PROVIDER_APK_PATH#"$REPO_ROOT/"}" >/dev/null 2>&1; then
    fail 26 HOST_GIT "Generated staged APKs must not be tracked by Git"
fi
for apk in "$EXPLORER_APK_PATH" "$PROVIDER_APK_PATH"; do
    git -C "$REPO_ROOT" check-ignore -q "${apk#"$REPO_ROOT/"}" \
        || fail 26 HOST_GIT "Generated staged APK is not ignored by Git: ${apk##*/}"
done

declare -a source_pairs=(
    "$REPO_ROOT/explorer/build/outputs/apk/release/explorer-release-unsigned.apk|$EXPLORER_APK_PATH"
    "$REPO_ROOT/explorer-smoke-provider/build/outputs/apk/release/explorer-smoke-provider-release-unsigned.apk|$PROVIDER_APK_PATH"
)
for pair in "${source_pairs[@]}"; do
    source_apk="${pair%%|*}"
    staged_apk="${pair#*|}"
    if [[ -f "$source_apk" ]] && ! cmp -s "$source_apk" "$staged_apk"; then
        fail 27 HOST_STALE "Staged APK does not match the current release output: ${staged_apk##*/}"
    fi
done

printf 'PASS: reusable AOSP host bundle contract is consistent.\n'
printf 'NOTE: host validation does not prove product placement, grants, visibility, indexing, or Binder execution.\n'
for evidence_input in "$EXPLORER_APK_PATH" "$PROVIDER_APK_PATH" "$BP" "$PRODUCT_MK" "$ALLOWLIST"; do
    report_sha256 "$evidence_input"
done
