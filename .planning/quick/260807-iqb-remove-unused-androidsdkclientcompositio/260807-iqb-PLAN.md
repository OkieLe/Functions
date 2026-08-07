---
quick_id: 260807-iqb
description: Remove unused private AndroidSdkClientComposition factories while preserving the released Android SDK factories and test coverage
status: planned
---

# Quick Task Plan

## Objective

Remove the private legacy `create(context, dependencies, testDiscovery)` and
`createStaged(...)` factories from `AndroidSdkClientComposition`. Preserve the
two supported public `create` overloads and the existing scripted invocation
coverage by having the test-only fixture construct the same private staged
client path without either retired factory.

## Verified Current Surface

`AppFunctionSdk` is the only production caller of
`AndroidSdkClientComposition`, and it invokes only the supported
`create(Context)` and `create(Context, DiagnosticsConfiguration)` overloads.
The private three-argument `create` has no caller. `createStaged` has one
current reflective unit-test caller in `TestInvocationPlatform.client`; this
must be migrated as part of the removal rather than left as a broken lookup.
The focused main/test/androidTest source scan has no other direct or
reflective occurrence of either private factory name/signature.

## Task 1 — Retire the private factories and preserve scripted staged-client tests

**Files:**
`agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt`,
`agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt`.

1. In `AndroidSdkClientComposition`, delete the unused private legacy-client
   factory that accepts `Context`, `AndroidInvocationDependencies`, and the
   test discovery callback, and delete the private `createStaged` factory.
   Remove imports that become unused. Keep the supported `@JvmStatic`
   `create(Context)` and `create(Context, DiagnosticsConfiguration)` overloads,
   their production dependency wiring, and the private
   `AndroidDiscoveryClient`/`StagedAndroidClient` behavior unchanged.
2. Update `TestInvocationPlatform.client` to build the same private
   `AndroidDiscoveryClient` and wrap it in `StagedAndroidClient` through its
   existing test-only reflection mechanism, supplying the present scripted
   dependencies, discovery callback, diagnostics configuration, store factory,
   and terminal-idle callback. Preserve all current diagnostics failure modes,
   invocation observations, and returned `AppFunctionSdkClient` behavior; do
   not expose either private implementation as a production API to avoid a
   test-only SDK seam.
3. Perform a focused source-reference scan over
   `agent-sdk-api/src/main`, `agent-sdk-api/src/test`, and
   `agent-sdk-api/src/androidTest` for `createStaged` and for the removed
   private `create` signature. It must find neither declaration nor direct or
   reflective lookup after the fixture migration. Confirm separately that the
   two supported `AndroidSdkClientComposition.create` production calls in
   `AppFunctionSdk` remain intact.

**Verify:**
Run `rg -n -g '*.kt' -g '*.java' 'createStaged|create\\(context: Context, dependencies: AndroidInvocationDependencies' agent-sdk-api/src/main agent-sdk-api/src/test agent-sdk-api/src/androidTest` and require no matches; then run `./gradlew :agent-sdk-api:testDebugUnitTest`.

**Done:** both retired private factories and their imports are absent; no
main, unit-test, or instrumented-test source directly or reflectively refers
to either removed factory; `TestInvocationPlatform` still exercises the exact
staged private-client route with its scripted hooks; and all
`agent-sdk-api` debug unit tests pass while both public Android SDK factory
overloads remain supported.

## Completion Criteria

- `AndroidSdkClientComposition` exposes only its supported public creation
  overloads plus private implementation classes, without the two obsolete
  private factories.
- The scripted Android invocation test helper retains its behavior without a
  `createStaged` method lookup.
- A focused main/test/androidTest reference scan proves the removed symbols
  have no remaining callers.
- `:agent-sdk-api:testDebugUnitTest` passes.
