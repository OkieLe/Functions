#!/usr/bin/env bash
set -Eeuo pipefail
scenario="${FAKE_ADB_SCENARIO:-ready}"
if [[ "${1:-}" == devices ]]; then printf 'List of devices attached\nphase6-one\tdevice\n'; exit; fi
[[ "${1:-}" == -s ]] && shift 2
if [[ "${1:-}" == exec-out ]]; then shift; [[ "${1:-} ${2:-}" == 'cat /product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk' ]] && cat "$FAKE_ADB_EXPLORER" && exit; [[ "${1:-} ${2:-}" == 'cat /product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk' ]] && cat "$FAKE_ADB_SMOKE" && exit; [[ "${1:-} ${2:-}" == 'cat /data/app/FunctionsTodo/base.apk' ]] && cat "$FAKE_ADB_TODO" && exit; exit 1; fi
[[ "${1:-}" == shell ]] || exit 90; shift
case "$*" in
 'getprop ro.build.version.sdk') echo 36;; 'getprop ro.build.fingerprint') echo 'Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys';;
 'pm path --user 0 io.github.ole.funcexplorer') echo package:/product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk;; 'pm path --user 0 io.github.ole.funcexplorer.smokeprovider') echo package:/product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk;; 'pm path --user 0 io.github.ole.todo') echo package:/data/app/FunctionsTodo/base.apk;;
 *) echo 'unsupported fake shell command' >&2; exit 91;; esac
