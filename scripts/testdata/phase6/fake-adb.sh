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
    *) printf 'fake-adb: unsupported shell command: %s\n' "$*" >&2; exit 91 ;;
esac

