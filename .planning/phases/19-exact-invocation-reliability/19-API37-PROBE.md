# API-37 exact-evidence probe

**Observed on:** 2026-08-03

## Inspected API-37 surface

The resolved Android platform API-37 surface exposes
`android.app.appfunctions.AppFunctionManager.getAppFunctionStates(
List<AppFunctionName>, Executor, OutcomeReceiver<List<AppFunctionState>, Exception>)`.
For each requested name, `AppFunctionState` exposes `getFunctionName()`,
`isEnabled()`, and `getActivityIds()`.

`AppFunctionMetadata` separately exposes the static identity and schema surface:
`getName()` (`AppFunctionName.packageName` and `functionIdentifier`),
`getSchemaMetadata()` (`category`, `name`, and `version`), and `getScope()`.

## Observed artifact

- Module configuration: `agent-sdk-android/build.gradle.kts` declares `compileSdk = 37`.
- Resolved platform stub: `/Users/lxing/Library/Android/sdk/platforms/android-37.0/android.jar`
  (SHA-256 `bf1b4387cc7ca94fc6ef684f040d9d16fbf16248e181819f020736ea2053f177`).
- Resolved Jetpack App Functions artifact: `androidx.appfunctions:appfunctions:1.0.0-alpha10`
  at Gradle-cache AAR
  `.../androidx.appfunctions/appfunctions/1.0.0-alpha10/.../appfunctions-1.0.0-alpha10.aar`.
- Surface inspection: `javap -classpath "$ANDROID_HOME/platforms/android-37.0/android.jar" -p android.app.appfunctions.AppFunctionManager android.app.appfunctions.AppFunctionState android.app.appfunctions.AppFunctionMetadata`.

## Availability result

**Current enabled-state evidence is available.** Plan 19-02 may privately request the
original `AppFunctionName` through `getAppFunctionStates`, require exactly one state
witness for that same name, and compare its `isEnabled()` value with the issued and
fresh normalized enabled-state evidence. Missing, duplicate, mismatched, or failed
state lookup is not proof and must fail closed as `StaleSelection`.

**A per-function state/version revision token is unavailable.** The inspected
`AppFunctionState` has no generation, revision, version, timestamp, or opaque change
token accessor; `AppFunctionMetadata` also has no such accessor. The schema version
is contract metadata, not a runtime revision token. No guessed, derived, or public
SDK token may be introduced.

## Fingerprint rule

Use the D-17 **stable-field-only** branch. Plan 19-02's private canonical fingerprint
must compare the exact package name, function ID, normalized schema, normalized
enabled state, and existing dispatch-relevant metadata. It may use the API-37 current
state call only to obtain/validate the private enabled-state witness; it must not add a
platform version-token field because none is reliably exposed by this resolved API-37
surface. Android state objects and any normalized private evidence remain inside
`agent-sdk-android` and are never exposed in the public SDK contract.

## Compile command

```sh
./gradlew :agent-sdk-android:compileDebugUnitTestKotlin
```

The command is the reproducible module compile for this probe. In this executor
sandbox it could not be run to completion because Gradle was denied access to its
shared wrapper-cache lock / native library outside the workspace; rerun the command
in the normal project environment before treating this as runtime evidence. The API
surface conclusion above is based on the exact installed API-37 compile artifact, not
on documentation inference.
