#!/usr/bin/env bash
set -Eeuo pipefail

readonly EXPECTED_API=36 EXPLORER_PACKAGE=io.github.ole.funcexplorer
readonly SMOKE_PACKAGE=io.github.ole.funcexplorer.smokeprovider TODO_PACKAGE=io.github.ole.todo
readonly TODO_FUNCTION='io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos'
readonly PHASE_DIR='.planning/phases/26-release-privileged-acceptance'
readonly REPORT_NAME='26-05-AOSP-ACCEPTANCE.md' REVIEW_NAME='26-05-AOSP-REVIEW-EVIDENCE.md' MANIFEST_NAME='26-05-AOSP-BUILD-IMAGE-MANIFEST.md'
declare branch_revision='' lunch_target='' interactive_user='' source_commit='' explorer_apk='' provider_apk='' todo_apk='' bundle_root='' poll_interval_seconds='' max_attempts='' report='' review_evidence='' build_image_manifest='' trusted_build_manifest_sha256='' serial='' fingerprint='' stage='INPUT' message='' command_line="$0 $*" provenance_rows='' manifest_rows='' source_rows=''

sha256() { shasum -a 256 "$1" | awk '{print $1}'; }
is_sha256() { [[ "$1" =~ ^[0-9a-f]{64}$ ]]; }
fail() { local code="$1"; stage="$2"; shift 2; message="$*"; publish_blocked; printf 'ERROR[%s]: %s\n' "$stage" "$message" >&2; exit "$code"; }

repo_path() { python3 -c 'import os,sys; print(os.path.realpath(sys.argv[1]))' "$1"; }
require_fresh_path() {
    local value="$1" expected="$2" actual
    actual="$(repo_path "$value")"
    [[ "$actual" == "$(repo_path "$PHASE_DIR/$expected")" ]] || fail 65 OUTPUT_PATH "Only the fresh Phase 26 path is permitted: $PHASE_DIR/$expected"
}
field_from() {
    local file="$1" label="$2" value count
    count="$(awk -v l="$label" 'index($0,l ":")==1 {n++} END{print n+0}' "$file")"
    [[ "$count" == 1 ]] || fail 45 MANIFEST "Field must appear exactly once: $label"
    value="$(awk -v l="$label" 'index($0,l ":")==1 {v=substr($0,length(l)+2); sub(/^[[:space:]]+/,"",v); sub(/[[:space:]]+$/,"",v); print v}' "$file")"
    [[ -n "$value" && "$value" != *'<'* && "$value" != *'>'* ]] || fail 45 MANIFEST "Field must have a non-placeholder value: $label"
    printf '%s' "$value"
}
validate_apk() {
    local label="$1" apk="$2" package="$3" actual
    unzip -tqq "$apk" >/dev/null 2>&1 || fail 42 ARTIFACT "APK archive is unreadable for $label: ${apk##*/}"
    actual="$("$AAPT_BIN" dump badging "$apk" 2>/dev/null | sed -n "s/^package: name='\\([^']*\\)'.*/\\1/p" | head -1 || true)"
    [[ "$actual" == "$package" ]] || fail 42 ARTIFACT "APK package mismatch for $label"
}
capture_provenance() {
    provenance_rows="$(printf '| Explorer APK SHA-256 | `%s` |\n| Smoke provider APK SHA-256 | `%s` |\n| Todo APK SHA-256 | `%s` |' "$(sha256 "$explorer_apk")" "$(sha256 "$provider_apk")" "$(sha256 "$todo_apk")")"
}
publish_blocked() {
    [[ -n "$report" && "${output_paths_valid:-false}" == true ]] || return 0
    local dir tmp; dir="$(dirname "$report")"; mkdir -p "$dir"; tmp="$(mktemp "$dir/.phase6-blocked.XXXXXX")"
    { printf '# Phase 26 Trusted-Manifest Acceptance\n\n## Final status\n\n**BLOCKED** — D-12 preflight did not qualify.\n\n| Field | Value |\n|---|---|\n| Stage | `%s` |\n| Message | `%s` |\n| Fingerprint | `%s` |\n' "$stage" "$message" "$fingerprint"; [[ -n "$provenance_rows" ]] && printf '%s\n' "$provenance_rows"; [[ -n "$manifest_rows" ]] && printf '%s\n' "$manifest_rows"; [[ -n "$source_rows" ]] && printf '%s\n' "$source_rows"; printf '\n## Rerun prerequisite\n\nProvide the authorized image, unchanged build-produced manifest, independently published manifest digest, target package hashes, and canonical completed-source binding.\n'; } >"$tmp"
    mv "$tmp" "$report"
}
while (( $# )); do case "$1" in
 --branch-revision) branch_revision="${2:-}"; shift 2;; --lunch-target) lunch_target="${2:-}"; shift 2;; --interactive-user) interactive_user="${2:-}"; shift 2;; --source-commit) source_commit="${2:-}"; shift 2;; --explorer-apk) explorer_apk="${2:-}"; shift 2;; --provider-apk) provider_apk="${2:-}"; shift 2;; --todo-apk) todo_apk="${2:-}"; shift 2;; --bundle-root) bundle_root="${2:-}"; shift 2;; --poll-interval-seconds) poll_interval_seconds="${2:-}"; shift 2;; --max-attempts) max_attempts="${2:-}"; shift 2;; --report) report="${2:-}"; shift 2;; --review-evidence) review_evidence="${2:-}"; shift 2;; --build-image-manifest) build_image_manifest="${2:-}"; shift 2;; --trusted-build-manifest-sha256) trusted_build_manifest_sha256="${2:-}"; shift 2;; *) fail 64 INPUT_UNKNOWN "Unknown argument: $1";; esac; done
for v in branch_revision lunch_target interactive_user source_commit explorer_apk provider_apk todo_apk bundle_root poll_interval_seconds max_attempts report review_evidence build_image_manifest trusted_build_manifest_sha256; do [[ -n "${!v}" ]] || fail 64 INPUT_MISSING "Required identity input is missing: --${v//_/-}"; done
trusted_build_manifest_sha256="$(printf '%s' "$trusted_build_manifest_sha256" | tr 'A-F' 'a-f')"; is_sha256 "$trusted_build_manifest_sha256" || fail 65 INPUT_INVALID 'Trusted manifest digest must be a normalized 64-hex SHA-256'
require_fresh_path "$report" "$REPORT_NAME"; require_fresh_path "$review_evidence" "$REVIEW_NAME"; require_fresh_path "$build_image_manifest" "$MANIFEST_NAME"; output_paths_valid=true
for file in "$explorer_apk" "$provider_apk" "$todo_apk" "$review_evidence" "$build_image_manifest"; do [[ -f "$file" ]] || fail 65 INPUT_INVALID "Required evidence file is missing: $file"; done
[[ -d "$bundle_root" ]] || fail 65 INPUT_INVALID 'Bundle root is missing'
readonly ADB_BIN="${ADB_BIN:-adb}" AAPT_BIN="$(command -v aapt || true)"; [[ -n "$AAPT_BIN" ]] || fail 66 TOOL_MISSING 'Required command is unavailable: aapt'
validate_apk 'Explorer APK' "$explorer_apk" "$EXPLORER_PACKAGE"; validate_apk 'Smoke provider APK' "$provider_apk" "$SMOKE_PACKAGE"; validate_apk 'Todo APK' "$todo_apk" "$TODO_PACKAGE"; "$(dirname "$0")/validate-phase6-aosp-bundle.sh" "$bundle_root" >/dev/null || fail 42 ARTIFACT 'AOSP bundle validation failed'; capture_provenance
[[ "$(sha256 "$build_image_manifest")" == "$trusted_build_manifest_sha256" ]] || fail 45 MANIFEST 'Build/image manifest does not match independently supplied trusted digest'
schema="$(field_from "$build_image_manifest" 'Manifest schema version')"; authorized_revision="$(field_from "$build_image_manifest" 'Authorized build/source revision')"; manifest_lunch="$(field_from "$build_image_manifest" 'Lunch target')"; image_id="$(field_from "$build_image_manifest" 'Build-image identifier')"; manifest_fingerprint="$(field_from "$build_image_manifest" 'Target fingerprint')"; staged_explorer="$(field_from "$build_image_manifest" 'Staged unsigned Explorer SHA-256')"; staged_smoke="$(field_from "$build_image_manifest" 'Staged unsigned smoke SHA-256')"; signed_explorer_path="$(field_from "$build_image_manifest" 'Platform-signed Explorer output path')"; signed_explorer="$(field_from "$build_image_manifest" 'Platform-signed Explorer output SHA-256')"; signed_smoke_path="$(field_from "$build_image_manifest" 'Platform-signed smoke output path')"; signed_smoke="$(field_from "$build_image_manifest" 'Platform-signed smoke output SHA-256')"
for h in "$staged_explorer" "$staged_smoke" "$signed_explorer" "$signed_smoke"; do is_sha256 "$(printf '%s' "$h" | tr 'A-F' 'a-f')" || fail 45 MANIFEST 'Manifest SHA-256 field is invalid'; done
[[ "$schema" == 1 && "$manifest_lunch" == "$lunch_target" && "$(sha256 "$explorer_apk")" == "$staged_explorer" && "$(sha256 "$provider_apk")" == "$staged_smoke" ]] || fail 45 MANIFEST 'Manifest identity or staged-input mapping does not match supplied inputs'
manifest_rows="| Trusted manifest SHA-256 | $trusted_build_manifest_sha256 |\n| Authorized build/source revision | $authorized_revision |\n| Build-image identifier | $image_id |\n| Manifest lunch target | $manifest_lunch |\n| Manifest target fingerprint | $manifest_fingerprint |\n| Platform-signed Explorer output SHA-256 | $signed_explorer |\n| Platform-signed smoke output SHA-256 | $signed_smoke |"
devices="$($ADB_BIN devices | awk 'NR>1 && NF>=2 {print $1" "$2}')"; read -r serial state <<<"$devices"; [[ -n "$serial" && "$state" == device ]] || fail 30 DEVICE_COUNT 'Expected exactly one connected target, found 0'
shell() { "$ADB_BIN" -s "$serial" shell "$@"; }; [[ "$(shell getprop ro.build.version.sdk | tr -d '\r')" == "$EXPECTED_API" ]] || fail 31 API_LEVEL "Target $serial is API $(shell getprop ro.build.version.sdk); API $EXPECTED_API is required"; fingerprint="$(shell getprop ro.build.fingerprint | tr -d '\r')"; [[ "$fingerprint" == "$manifest_fingerprint" ]] || fail 45 MANIFEST 'Manifest target fingerprint does not match selected target'
path_for() { shell pm path --user "$interactive_user" "$1" | sed -n 's/^package://p' | head -1; }
target_sha256() { local path="$1" tmp out; tmp="$(mktemp)"; if "$ADB_BIN" -s "$serial" exec-out cat "$path" >"$tmp" 2>/dev/null && [[ -s "$tmp" ]]; then sha256 "$tmp"; rm -f "$tmp"; return; fi; rm -f "$tmp"; out="$(shell sha256sum "$path" 2>/dev/null || true)"; [[ "$out" =~ ^([0-9a-fA-F]{64})[[:space:]] ]] && printf '%s' "${BASH_REMATCH[1]}" | tr 'A-F' 'a-f' || return 1; }
explorer_path="$(path_for "$EXPLORER_PACKAGE")"; smoke_path="$(path_for "$SMOKE_PACKAGE")"; todo_path="$(path_for "$TODO_PACKAGE")"; [[ -n "$explorer_path" && -n "$smoke_path" && -n "$todo_path" ]] || fail 43 TODO_INSTALL 'Required target package is not installed'
target_explorer="$(target_sha256 "$explorer_path")" || fail 44 TARGET_HASH 'Unable to derive target Explorer APK SHA-256'; target_smoke="$(target_sha256 "$smoke_path")" || fail 44 TARGET_HASH 'Unable to derive target smoke APK SHA-256'; target_todo="$(target_sha256 "$todo_path")" || fail 44 TARGET_HASH 'Unable to derive target Todo APK SHA-256'
[[ "$target_explorer" == "$signed_explorer" && "$target_smoke" == "$signed_smoke" && "$target_todo" == "$(sha256 "$todo_apk")" ]] || fail 44 TARGET_HASH 'Target-installed APK digest does not match trusted identity'
source_acceptance="$(repo_path "$PHASE_DIR/26-04-AOSP-ACCEPTANCE.md")"; source_review="$(repo_path "$PHASE_DIR/26-04-AOSP-REVIEW-EVIDENCE.md")"; [[ "$(field_from "$review_evidence" 'Source acceptance report path')" == "$PHASE_DIR/26-04-AOSP-ACCEPTANCE.md" && "$(field_from "$review_evidence" 'Source review evidence path')" == "$PHASE_DIR/26-04-AOSP-REVIEW-EVIDENCE.md" ]] || fail 41 HUMAN_REVIEW 'Review evidence source paths must be canonical completed 26-04 records'
[[ "$(field_from "$review_evidence" 'Source acceptance report SHA-256')" == "$(sha256 "$source_acceptance")" && "$(field_from "$review_evidence" 'Source review evidence SHA-256')" == "$(sha256 "$source_review")" ]] || fail 41 HUMAN_REVIEW 'Review evidence source hashes do not match completed 26-04 records'
source_lunch="$(sed -n 's/^| Lunch target | `\(.*\)` |$/\1/p' "$source_acceptance")"; source_fingerprint="$(sed -n 's/^| Fingerprint | `\(.*\)` |$/\1/p' "$source_acceptance")"; [[ "$(printf '%s\n' "$source_lunch" | wc -l | tr -d ' ')" == 1 && "$(printf '%s\n' "$source_fingerprint" | wc -l | tr -d ' ')" == 1 && "$source_lunch" == "$manifest_lunch" && "$source_fingerprint" == "$manifest_fingerprint" ]] || fail 41 HUMAN_REVIEW 'Completed-source target identity does not match trusted manifest'
source_rows="| Source acceptance report path | $PHASE_DIR/26-04-AOSP-ACCEPTANCE.md |\n| Source acceptance report SHA-256 | $(sha256 "$source_acceptance") |\n| Source review evidence path | $PHASE_DIR/26-04-AOSP-REVIEW-EVIDENCE.md |\n| Source review evidence SHA-256 | $(sha256 "$source_review") |\n| Completed-source target identity | matched |"
grep -q '^Authorized dispatch count: 1$' "$review_evidence" && grep -q '^No retry or replay after review: PASS$' "$review_evidence" || fail 41 HUMAN_REVIEW 'Fresh evidence does not preserve the single approved journey'
tmp="$(mktemp "$(dirname "$report")/.phase6-pass.XXXXXX")"; { printf '# Phase 26 Trusted-Manifest Acceptance\n\n## Final status\n\n**PASS** — trusted build/image and target-installed identity chain qualified; completed 26-04 review was read as provenance only, with no Todo dispatch.\n\n| Evidence | Value |\n|---|---|\n| Selected target fingerprint | `%s` |\n| Target Explorer SHA-256 | `%s` |\n| Target smoke SHA-256 | `%s` |\n| Target Todo SHA-256 | `%s` |\n%s\n%s\n%s\n' "$fingerprint" "$target_explorer" "$target_smoke" "$target_todo" "$provenance_rows" "$manifest_rows" "$source_rows"; } >"$tmp"; mv "$tmp" "$report"; printf 'PASS: trusted installed Phase 26 evidence published to %s\n' "$report"
