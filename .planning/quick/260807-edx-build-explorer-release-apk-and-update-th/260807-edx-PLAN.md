---
phase: quick
plan: 260807-edx
type: execute
wave: 1
depends_on: []
files_modified:
  - aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk
  - .planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-SUMMARY.md
autonomous: true
requirements: [QUICK-260807-EDX]
must_haves:
  truths:
    - "The checked-in Explorer AOSP prebuilt exactly matches the newly built unsigned Explorer release APK."
    - "The prebuilt carries package identity io.github.ole.funcexplorer and contains no APK signature metadata before Soong signs it."
    - "The smoke-provider prebuilt remains byte-for-byte unchanged while the Explorer prebuilt update records auditable before-and-after hashes."
    - "The forced binary add and quick-task artifacts land in one scoped commit without capturing the pending SDK API review finding."
  artifacts:
    - path: "aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk"
      provides: "Current unsigned Explorer release input for the AOSP AppFunctionsExplorer module"
      contains: "APK package io.github.ole.funcexplorer"
    - path: ".planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-SUMMARY.md"
      provides: "Recorded baseline and replacement SHA-256 evidence"
  key_links:
    - from: "explorer/build/outputs/apk/release/explorer-release-unsigned.apk"
      to: "aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk"
      via: "byte-for-byte replacement after package and unsigned-state inspection"
      pattern: "io.github.ole.funcexplorer"
---

<objective>
Build the Explorer release APK and safely refresh only its AOSP prebuilt, preserving the smoke-provider artifact and the user's unrelated pending debug evidence.

Purpose: Keep the product-owned AOSP Explorer input synchronized with the release build while preserving a narrow, auditable binary update.
Output: One committed Explorer prebuilt update plus this quick task's plan and completion summary containing hash evidence.
</objective>

<execution_context>
@/Users/lxing/.codex/gsd-core/workflows/execute-plan.md
@/Users/lxing/.codex/gsd-core/templates/summary.md
</execution_context>

<context>
@AGENTS.md
@explorer/build.gradle.kts
@aosp/packages/apps/funcexplorer/README.md
@aosp/packages/apps/funcexplorer/prebuilt/.gitignore
@.planning/quick/260806-djh-stage-current-unsigned-aosp-prebuilts-fo/260806-djh-SUMMARY.md

<interfaces>
- `:explorer:assembleRelease` produces `explorer/build/outputs/apk/release/explorer-release-unsigned.apk`.
- Explorer's `applicationId` is `io.github.ole.funcexplorer`; the AOSP module accepts `prebuilt/AppFunctionsExplorer-unsigned.apk` and applies platform signing in Soong.
- The existing `stageAospPrebuilts` task is intentionally excluded: it builds and refreshes both APKs, whereas this task must preserve `AppFunctionsExplorerSmokeProvider-unsigned.apk` exactly.
- `aosp/packages/apps/funcexplorer/prebuilt/.gitignore` ignores APKs, so the single approved Explorer binary requires an explicit forced Git add after validation.
- `.planning/debug/sdk-api-review-findings.md` is unrelated, untracked pending human-verification evidence and is outside this task's commit.
</interfaces>
</context>

<tasks>

<task type="tracer">
  <name>Task 1: Build, validate, and commit the Explorer-only AOSP prebuilt refresh</name>
  <files>aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk, .planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-SUMMARY.md</files>
  <action>Start with `git status --short` and record SHA-256 values for both current AOSP prebuilt APKs before building. Run `./gradlew :explorer:assembleRelease` from the repository root, then require the expected unsigned output at `explorer/build/outputs/apk/release/explorer-release-unsigned.apk`. Inspect that output with the Android SDK `aapt dump badging` command to require package `io.github.ole.funcexplorer`, and inspect its ZIP entry list to require no `META-INF` signing entries ending in RSA, DSA, EC, or SF. Copy that validated output through a repository-private temporary path into only `aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk`; neither invoke `stageAospPrebuilts` nor write the smoke-provider destination. Confirm the Explorer destination byte-matches the release output, recompute both prebuilt hashes, and require the smoke-provider hash is unchanged. Record the Explorer before and after hashes, smoke-provider baseline/final equality, build command, package result, unsigned inspection result, and byte comparison in the completion summary. Before committing, inspect the staged diff and require it contains only the forced Explorer APK, this quick task's PLAN.md, and its SUMMARY.md; leave `.planning/debug/sdk-api-review-findings.md` untracked and unstaged. Use `git add -f` only for the ignored Explorer APK, add the two quick-task artifacts normally, and create one atomic commit with intent `chore(quick-260807-edx): refresh Explorer AOSP prebuilt`.</action>
  <verify>
    <automated>./gradlew :explorer:assembleRelease &amp;&amp; test -f explorer/build/outputs/apk/release/explorer-release-unsigned.apk &amp;&amp; aapt dump badging explorer/build/outputs/apk/release/explorer-release-unsigned.apk | rg -x "package: name='io.github.ole.funcexplorer'.*" &amp;&amp; ! unzip -Z1 explorer/build/outputs/apk/release/explorer-release-unsigned.apk | rg -i '^META-INF/[^/]+\.(RSA|DSA|EC|SF)$' &amp;&amp; cmp -s explorer/build/outputs/apk/release/explorer-release-unsigned.apk aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk &amp;&amp; test "$(shasum -a 256 aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk | awk '{print $1}')" = "$(rg -o '[a-f0-9]{64}' .planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-SUMMARY.md | tail -1)" &amp;&amp; git show --name-only --format='' HEAD | sort | diff -u - &lt;(printf '%s\n' .planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-PLAN.md .planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-SUMMARY.md aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk | sort) &amp;&amp; git status --short | rg -qx '\?\? \.planning/debug/sdk-api-review-findings\.md'</automated>
  </verify>
  <done>The committed Explorer prebuilt is byte-identical to the fresh unsigned release APK and has the expected package identity; the summary records before-and-after hashes, the smoke-provider bytes are preserved, and the commit has exactly the Explorer binary and this quick task's artifacts.</done>
</task>

</tasks>

<threat_model>
## Trust Boundaries

| Boundary | Description |
|----------|-------------|
| Gradle release output → AOSP prebuilt | An untrusted build artifact becomes a Soong platform-signing input only after identity and unsigned-state checks. |
| Explorer prebuilt refresh → smoke-provider prebuilt | This task may update the Explorer binary but must preserve the adjacent smoke fixture. |
| Working tree → scoped commit | The pending debug evidence and all unrelated paths must remain outside the binary-update commit. |

## STRIDE Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation Plan |
|-----------|----------|-----------|----------|-------------|-----------------|
| T-quick-edx-01 | Spoofing | Explorer release APK | high | mitigate | Require `aapt dump badging` to report the immutable Explorer application ID before copying or staging. |
| T-quick-edx-02 | Tampering | AOSP prebuilt binary | high | mitigate | Require unsigned ZIP metadata, byte equality with the build output, and before/after SHA-256 evidence in the summary. |
| T-quick-edx-03 | Tampering | Smoke-provider prebuilt | medium | mitigate | Capture its baseline SHA-256 and require its final SHA-256 is identical; avoid the dual-artifact staging task. |
| T-quick-edx-04 | Information Disclosure | Pending debug review artifact | medium | mitigate | Inspect the staged name set and retain `.planning/debug/sdk-api-review-findings.md` as untracked, unstaged user-owned evidence. |
| T-quick-edx-05 | Elevation of Privilege | Soong signing input | high | mitigate | Preserve the documented unsigned release input; AOSP, not Gradle, is responsible for platform signing. |
</threat_model>

<verification>
- `./gradlew :explorer:assembleRelease`
- `aapt dump badging` confirms `io.github.ole.funcexplorer` for the release output.
- `unzip -Z1` finds no APK signing metadata in the release output.
- `cmp -s` confirms the Explorer release output and AOSP prebuilt are identical.
- SHA-256 evidence proves the smoke-provider prebuilt has not changed and the summary captures both Explorer hashes.
- The committed name set contains only the approved Explorer binary and quick-task artifacts; the pending debug file remains untracked.
</verification>

<success_criteria>
- Explorer's committed AOSP prebuilt equals the fresh unsigned release output and declares the expected application ID.
- The Explorer and smoke-provider before/after SHA-256 values are recorded, with smoke-provider equality enforced.
- The release APK has no legacy APK signature entries before Soong signing.
- The final commit is narrowly limited to the Explorer binary, PLAN.md, and SUMMARY.md.
</success_criteria>

<source_audit>
SOURCE | ID | Feature/Requirement | Plan | Status | Notes
--- | --- | --- | --- | --- | ---
GOAL | QUICK-260807-EDX | Build Explorer release APK and refresh the Explorer AOSP prebuilt | 260807-edx | COVERED | The sole tracer builds, validates, copies, documents, and commits the Explorer artifact.
REQ | — | No ROADMAP requirement is assigned to this ad-hoc quick task | — | EXCLUDED | This task updates a release artifact rather than a roadmap feature.
RESEARCH | explorer/build.gradle.kts | Release output path and Explorer package ID | 260807-edx | COVERED | The task validates the exact output path and declared application ID.
RESEARCH | AOSP README | AOSP prebuilt is unsigned before Soong platform signing | 260807-edx | COVERED | ZIP signing-metadata inspection precedes replacement and the plan excludes the dual staging task.
CONTEXT | User request | Explorer-only replacement, smoke preservation, hash evidence, scoped binary/artifact commit | 260807-edx | COVERED | Every requested boundary is enforced by the sole task and its automated check.
</source_audit>

<output>
Create `.planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-SUMMARY.md` with `status: complete` and baseline/replacement SHA-256 evidence when implementation finishes.
</output>
