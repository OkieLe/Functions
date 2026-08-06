#!/usr/bin/env bash
set -Eeuo pipefail

scenario="${FAKE_ADB_SCENARIO:-ready}"

if [[ "${1:-}" == "devices" ]]; then
    printf 'List of devices attached\n'
    case "$scenario" in
        zero_devices) ;;
        multiple_devices)
            printf 'phase6-one\tdevice\n'
            printf 'phase6-two\tdevice\n'
            ;;
        *) printf 'phase6-one\tdevice\n' ;;
    esac
    exit 0
fi

if [[ "${1:-}" == "-s" ]]; then
    shift 2
fi

[[ "${1:-}" == "shell" ]] || {
    printf 'fake-adb: unsupported command\n' >&2
    exit 90
}
shift

case "$*" in
    "getprop ro.build.version.sdk")
        [[ "$scenario" == "wrong_api" ]] && printf '35\n' || printf '36\n'
        ;;
    "getprop sys.boot_completed") printf '1\n' ;;
    "getprop ro.build.fingerprint") printf 'aosp/phase6/generic:16/test/dev-keys\n' ;;
    "am get-current-user") printf '0\n' ;;
    "service check app_function")
        if [[ "$scenario" == "missing_service" ]]; then
            printf 'Service app_function: not found\n'
            exit 1
        fi
        printf 'Service app_function: found\n'
        ;;
    "pm path --user 0 io.github.ole.funcexplorer")
        printf 'package:/product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk\n'
        ;;
    "pm path --user 0 io.github.ole.funcexplorer.smokeprovider")
        printf 'package:/product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk\n'
        ;;
    "pm path --user 0 io.github.ole.todo")
        [[ "$scenario" == "todo_not_installed" ]] || printf 'package:/data/app/~~phase6/FunctionsTodo/base.apk\n'
        ;;
    "pm check-permission android.permission.EXECUTE_APP_FUNCTIONS io.github.ole.funcexplorer")
        case "$scenario" in
            direct_granted_userid) printf 'granted\n' ;;
            unexpected_permission_output)
                printf 'permission state unavailable\n'
                exit 1
                ;;
            *)
                printf 'Unknown command: check-permission\n'
                exit 1
                ;;
        esac
        ;;
    "dumpsys package io.github.ole.funcexplorer")
        printf 'Queries:\n  android.app.appfunctions.AppFunctionService\n'
        case "$scenario" in
            fallback_permission_absent) ;;
            fallback_permission_denied)
                printf '  android.permission.EXECUTE_APP_FUNCTIONS: granted=false, flags=[]\n'
                ;;
            *)
                printf '  android.permission.EXECUTE_APP_FUNCTIONS: granted=true, flags=[]\n'
                ;;
        esac
        case "$scenario" in
            direct_granted_userid) printf '  userId=10101\n' ;;
            missing_uid) printf '  appId=not-numeric\n' ;;
            *) printf '  appId=10101\n' ;;
        esac
        ;;
    "dumpsys package io.github.ole.funcexplorer.smokeprovider")
        [[ "$scenario" == "same_uid" ]] \
            && printf '  appId=10101\n' \
            || printf '  appId=10117\n'
        ;;
    "dumpsys package io.github.ole.todo")
        printf '  appId=10222\n'
        printf '  android.app.appfunctions.AppFunctionService\n'
        printf '  io.github.ole.todo/.appfunctions.TodoAppFunctionService\n'
        ;;
    "cmd app_function list-app-functions")
        printf 'io.github.ole.funcexplorer.smokeprovider\n'
        printf 'io.github.ole.funcexplorer.smokeprovider.BaseExplorerSmokeAppFunctionService#proveCrossPackageExecution\n'
        if [[ "$scenario" != "todo_metadata_absent" ]]; then
            printf 'io.github.ole.todo\n'
            printf 'io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos\n'
        fi
        ;;
    *) printf 'fake-adb: unsupported shell command: %s\n' "$*" >&2; exit 91 ;;
esac
