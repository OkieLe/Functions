#!/usr/bin/env bash
set -Eeuo pipefail
readonly ROOT="$(cd "$(dirname "$0")/.." && pwd)"
readonly PHASE="$ROOT/.planning/phases/26-release-privileged-acceptance"
readonly VALIDATOR="$ROOT/scripts/verify-installed-phase6.sh"
readonly FAKE_ADB="$ROOT/scripts/testdata/phase6/fake-adb.sh"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"; rm -f "$PHASE/26-05-AOSP-ACCEPTANCE.md" "$PHASE/26-05-AOSP-REVIEW-EVIDENCE.md" "$PHASE/26-05-AOSP-BUILD-IMAGE-MANIFEST.md"' EXIT
fail() { echo "TEST-FAIL: $*" >&2; exit 1; }
mkdir -p "$TMP/aapt"
printf '%s\n' '#!/usr/bin/env bash' 'case "$(basename "$3")" in explorer.apk|AppFunctionsExplorer-unsigned.apk) echo "package: name='"'"'io.github.ole.funcexplorer'"'"'";; provider.apk|AppFunctionsExplorerSmokeProvider-unsigned.apk) echo "package: name='"'"'io.github.ole.funcexplorer.smokeprovider'"'"'";; todo.apk) echo "package: name='"'"'io.github.ole.todo'"'"'";; *) exit 1;; esac' >"$TMP/aapt/aapt"; chmod +x "$TMP/aapt/aapt"
apk() { mkdir -p "$TMP/$1.dir"; echo fixture >"$TMP/$1.dir/AndroidManifest.xml"; (cd "$TMP/$1.dir" && zip -q "$TMP/$1.apk" AndroidManifest.xml); }
apk explorer; apk provider; apk todo
sha() { shasum -a 256 "$1" | awk '{print $1}'; }
EX="$ROOT/aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk"; SM="$ROOT/aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk"; TO="$TMP/todo.apk"
BUNDLE="$ROOT/aosp/packages/apps/funcexplorer"
cp "$PHASE/26-04-AOSP-REVIEW-EVIDENCE.md" "$PHASE/26-05-AOSP-REVIEW-EVIDENCE.md"
printf '\nSource acceptance report path: .planning/phases/26-release-privileged-acceptance/26-04-AOSP-ACCEPTANCE.md\nSource acceptance report SHA-256: %s\nSource review evidence path: .planning/phases/26-release-privileged-acceptance/26-04-AOSP-REVIEW-EVIDENCE.md\nSource review evidence SHA-256: %s\n' "$(sha "$PHASE/26-04-AOSP-ACCEPTANCE.md")" "$(sha "$PHASE/26-04-AOSP-REVIEW-EVIDENCE.md")" >>"$PHASE/26-05-AOSP-REVIEW-EVIDENCE.md"
manifest() { cat >"$PHASE/26-05-AOSP-BUILD-IMAGE-MANIFEST.md" <<EOF
Manifest schema version: 1
Authorized build/source revision: test-build
Lunch target: sdk_phone64_arm64-bp4a-userdebug
Build-image identifier: test-image
Target fingerprint: Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys
Staged unsigned Explorer SHA-256: $(sha "$EX")
Staged unsigned smoke SHA-256: $(sha "$SM")
Platform-signed Explorer output path: /product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk
Platform-signed Explorer output SHA-256: $(sha "$EX")
Platform-signed smoke output path: /product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk
Platform-signed smoke output SHA-256: $(sha "$SM")
EOF
}
manifest
args=(--branch-revision test --lunch-target sdk_phone64_arm64-bp4a-userdebug --interactive-user 0 --source-commit 0123456789abcdef0123456789abcdef01234567 --explorer-apk "$EX" --provider-apk "$SM" --todo-apk "$TO" --bundle-root "$BUNDLE" --poll-interval-seconds 1 --max-attempts 1 --report "$PHASE/26-05-AOSP-ACCEPTANCE.md" --review-evidence "$PHASE/26-05-AOSP-REVIEW-EVIDENCE.md" --build-image-manifest "$PHASE/26-05-AOSP-BUILD-IMAGE-MANIFEST.md" --trusted-build-manifest-sha256 "$(sha "$PHASE/26-05-AOSP-BUILD-IMAGE-MANIFEST.md")")
env PATH="$TMP/aapt:$PATH" ADB_BIN="$FAKE_ADB" FAKE_ADB_EXPLORER="$EX" FAKE_ADB_SMOKE="$SM" FAKE_ADB_TODO="$TO" "$VALIDATOR" "${args[@]}" >/dev/null || fail 'complete trusted chain must pass'
rg -q '^\*\*PASS\*\*' "$PHASE/26-05-AOSP-ACCEPTANCE.md" || fail 'PASS report missing'
! rg -q 'Explorer$|opaque-' "$PHASE/26-05-AOSP-ACCEPTANCE.md" || fail 'machine report leaked reviewer-private values'
historic_before="$(sha "$PHASE/26-AOSP-ACCEPTANCE.md")"
bad=("${args[@]}"); for i in "${!bad[@]}"; do [[ "${bad[$i]}" == --report ]] && bad[$((i+1))]="$PHASE/26-AOSP-ACCEPTANCE.md"; done
if env PATH="$TMP/aapt:$PATH" ADB_BIN="$FAKE_ADB" FAKE_ADB_EXPLORER="$EX" FAKE_ADB_SMOKE="$SM" FAKE_ADB_TODO="$TO" "$VALIDATOR" "${bad[@]}" >/dev/null 2>&1; then fail 'historical report path accepted'; fi
[[ "$(sha "$PHASE/26-AOSP-ACCEPTANCE.md")" == "$historic_before" ]] || fail 'historical acceptance bytes changed'
bad=("${args[@]}"); for i in "${!bad[@]}"; do [[ "${bad[$i]}" == --trusted-build-manifest-sha256 ]] && bad[$((i+1))]="$(printf '0%.0s' {1..64})"; done
if env PATH="$TMP/aapt:$PATH" ADB_BIN="$FAKE_ADB" FAKE_ADB_EXPLORER="$EX" FAKE_ADB_SMOKE="$SM" FAKE_ADB_TODO="$TO" "$VALIDATOR" "${bad[@]}" >/dev/null 2>&1; then fail 'forged manifest digest accepted'; fi
bad_target="$TMP/bad-target.apk"; cp "$EX" "$bad_target"; printf x >>"$bad_target"
if env PATH="$TMP/aapt:$PATH" ADB_BIN="$FAKE_ADB" FAKE_ADB_EXPLORER="$bad_target" FAKE_ADB_SMOKE="$SM" FAKE_ADB_TODO="$TO" "$VALIDATOR" "${args[@]}" >/dev/null 2>&1; then fail 'target explorer mismatch accepted'; fi
echo 'PASS: exact reusable AOSP validator refusal contracts'
