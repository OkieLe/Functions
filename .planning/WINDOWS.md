---
schema_version: 1
open_count: 13
waived_count: 0
fixed_count: 1
total_count: 14
last_updated: 2026-08-07T02:57:36.085Z
---

# Broken Windows Ledger

> Cross-phase defect register. `/gsd-ship` blocks while `open_count > 0`.
> Waive with `gsd-tools windows waive <id> "<reason>"` (reason required).
> Mark fixed with `gsd-tools windows fixed <id>`.

| id | phase | kind | file | line | description | status | reason | recorded_at | resolved_at |
|----|-------|------|------|------|-------------|--------|--------|-------------|-------------|
| 1 | 15 | unrun-verify | agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt |  | Connected Room reopen verification was unrun because the attached device is API 35 and the SDK requires API 36+ | open |  | 2026-07-31T03:05:46.691Z |  |
| 2 | 15 | unrun-verify | agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt |  | connectedDebugAndroidTest could not run because the attached device is API 35 and minSdk is 36 | open |  | 2026-07-31T03:16:39.645Z |  |
| 3 | 16 | unrun-verify | agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt |  | Connected API-36+ migration/reopen verification was not run because no qualifying emulator or device is attached. | open |  | 2026-07-31T06:18:09.534Z |  |
| 4 | 19 | unrun-verify | .planning/phases/19-exact-invocation-reliability/19-API37-PROBE.md |  | API-37 probe compile command is unrun because the executor sandbox denied Gradle shared-cache/native-library access | open |  | 2026-08-03T06:57:21.586Z |  |
| 5 | 19 | unrun-verify | agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt |  | Full Phase 19 Gradle gate was unrun because concurrent uncommitted AndroidInvocationBridgeTest changes do not compile. | fixed |  | 2026-08-03T07:30:33.912Z | 2026-08-03T07:31:50.474Z |
| 6 | 20 | unrun-verify | agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryMigrationTest.kt |  | Connected API-36+ migration instrumentation was unrun because no device or emulator was attached. | open |  | 2026-08-04T02:54:09.737Z |  |
| 7 | 22 | deviation | agent-sdk-host-fixture/build.gradle.kts |  | Stage artifacts before Android unit-test metadata resolution | open |  | 2026-08-05T02:03:27.617Z |  |
| 8 | 23 | unrun-verify | agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedReleaseDiagnosticsRuntimeTest.kt |  | Real Android provider discovery→choose→prepare→invoke diagnostic-append/readback proof is deferred to Phase 26 authorized Android 16+/AOSP acceptance; it was not passed by the isolated Robolectric consumer. | open |  | 2026-08-05T06:21:13.346Z |  |
| 9 | 23 | deviation | agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt |  | Escaped the Kotlin dollar sign in the RED assertion so the intentional inventory failure could compile. | open |  | 2026-08-05T07:28:06.963Z |  |
| 10 | 23 | deviation | agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt |  | Exact R8 mapping evidence is required for source FQCNs rewritten in the release artifact. | open |  | 2026-08-05T07:55:06.603Z |  |
| 11 | 23 | deviation | agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt |  | Plan compileTestKotlin alias was ambiguous; used compileDebugUnitTestKotlin. | open |  | 2026-08-05T08:15:49.231Z |  |
| 12 | 23 | deviation | agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt |  | Avoided assigning a following function body to a bodyless escaped owner during private source inventory. | open |  | 2026-08-05T08:35:13.476Z |  |
| 13 | 25 | stub | explorer/src/main/java/io/github/ole/funcexplorer/workflow/ExplorerWorkflowScreen.kt |  | Intentional single tracer argument until Plan 25-02 adds the supported metadata form projection | open |  | 2026-08-06T01:16:40.404Z |  |
| 14 | quick | unrun-verify | explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt |  | API-36 emulator/device visual navigation and light/dark acceptance remains pending | open |  | 2026-08-07T02:57:36.085Z |  |

````json
[
  {
    "id": 1,
    "kind": "unrun-verify",
    "phase": "15",
    "file": "agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt",
    "line": null,
    "description": "Connected Room reopen verification was unrun because the attached device is API 35 and the SDK requires API 36+",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-07-31T03:05:46.691Z",
    "resolved_at": null
  },
  {
    "id": 2,
    "kind": "unrun-verify",
    "phase": "15",
    "file": "agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt",
    "line": null,
    "description": "connectedDebugAndroidTest could not run because the attached device is API 35 and minSdk is 36",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-07-31T03:16:39.645Z",
    "resolved_at": null
  },
  {
    "id": 3,
    "kind": "unrun-verify",
    "phase": "16",
    "file": "agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt",
    "line": null,
    "description": "Connected API-36+ migration/reopen verification was not run because no qualifying emulator or device is attached.",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-07-31T06:18:09.534Z",
    "resolved_at": null
  },
  {
    "id": 4,
    "kind": "unrun-verify",
    "phase": "19",
    "file": ".planning/phases/19-exact-invocation-reliability/19-API37-PROBE.md",
    "line": null,
    "description": "API-37 probe compile command is unrun because the executor sandbox denied Gradle shared-cache/native-library access",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-03T06:57:21.586Z",
    "resolved_at": null
  },
  {
    "id": 5,
    "kind": "unrun-verify",
    "phase": "19",
    "file": "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt",
    "line": null,
    "description": "Full Phase 19 Gradle gate was unrun because concurrent uncommitted AndroidInvocationBridgeTest changes do not compile.",
    "status": "fixed",
    "reason": "",
    "recorded_at": "2026-08-03T07:30:33.912Z",
    "resolved_at": "2026-08-03T07:31:50.474Z"
  },
  {
    "id": 6,
    "kind": "unrun-verify",
    "phase": "20",
    "file": "agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryMigrationTest.kt",
    "line": null,
    "description": "Connected API-36+ migration instrumentation was unrun because no device or emulator was attached.",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-04T02:54:09.737Z",
    "resolved_at": null
  },
  {
    "id": 7,
    "kind": "deviation",
    "phase": "22",
    "file": "agent-sdk-host-fixture/build.gradle.kts",
    "line": null,
    "description": "Stage artifacts before Android unit-test metadata resolution",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-05T02:03:27.617Z",
    "resolved_at": null
  },
  {
    "id": 8,
    "kind": "unrun-verify",
    "phase": "23",
    "file": "agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedReleaseDiagnosticsRuntimeTest.kt",
    "line": null,
    "description": "Real Android provider discovery→choose→prepare→invoke diagnostic-append/readback proof is deferred to Phase 26 authorized Android 16+/AOSP acceptance; it was not passed by the isolated Robolectric consumer.",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-05T06:21:13.346Z",
    "resolved_at": null
  },
  {
    "id": 9,
    "kind": "deviation",
    "phase": "23",
    "file": "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt",
    "line": null,
    "description": "Escaped the Kotlin dollar sign in the RED assertion so the intentional inventory failure could compile.",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-05T07:28:06.963Z",
    "resolved_at": null
  },
  {
    "id": 10,
    "kind": "deviation",
    "phase": "23",
    "file": "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt",
    "line": null,
    "description": "Exact R8 mapping evidence is required for source FQCNs rewritten in the release artifact.",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-05T07:55:06.603Z",
    "resolved_at": null
  },
  {
    "id": 11,
    "kind": "deviation",
    "phase": "23",
    "file": "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt",
    "line": null,
    "description": "Plan compileTestKotlin alias was ambiguous; used compileDebugUnitTestKotlin.",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-05T08:15:49.231Z",
    "resolved_at": null
  },
  {
    "id": 12,
    "kind": "deviation",
    "phase": "23",
    "file": "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt",
    "line": null,
    "description": "Avoided assigning a following function body to a bodyless escaped owner during private source inventory.",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-05T08:35:13.476Z",
    "resolved_at": null
  },
  {
    "id": 13,
    "kind": "stub",
    "phase": "25",
    "file": "explorer/src/main/java/io/github/ole/funcexplorer/workflow/ExplorerWorkflowScreen.kt",
    "line": null,
    "description": "Intentional single tracer argument until Plan 25-02 adds the supported metadata form projection",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-06T01:16:40.404Z",
    "resolved_at": null
  },
  {
    "id": 14,
    "kind": "unrun-verify",
    "phase": "quick",
    "file": "explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt",
    "line": null,
    "description": "API-36 emulator/device visual navigation and light/dark acceptance remains pending",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-08-07T02:57:36.085Z",
    "resolved_at": null
  }
]
````
