---
phase: quick
plan: 260806-djh
type: execute
wave: 1
depends_on: []
files_modified:
  - aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk
  - aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk
autonomous: true
requirements: [QUICK-260806-DJH]
must_haves:
  truths:
    - "The AOSP bundle contains current unsigned release APKs for both the Explorer and its verification-only smoke provider."
    - "Each staged prebuilt has its stable documented filename and matches the matching Gradle release output."
    - "The repository host bundle policy and validator refusal-contract tests pass before the bundle is copied into an AOSP checkout."
    - "Generated APKs remain ignored and untracked rather than becoming a source-control change."
  artifacts:
    - path: "aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk"
      provides: "Current unsigned Explorer release input for Soong platform signing"
      contains: "APK package io.github.ole.funcexplorer"
    - path: "aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk"
      provides: "Current unsigned verification-only provider release input for Soong platform signing"
      contains: "APK package io.github.ole.funcexplorer.smokeprovider"
  key_links:
    - from: "explorer/build.gradle.kts"
      to: "aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk"
      via: "stageAospPrebuilts copies explorer-release-unsigned.apk after confirming it has no APK signature entries"
      pattern: "AppFunctionsExplorer-unsigned.apk"
    - from: "explorer/build.gradle.kts"
      to: "aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk"
      via: "stageAospPrebuilts builds the smoke-provider release and copies its verified unsigned output under the stable AOSP name"
      pattern: "AppFunctionsExplorerSmokeProvider-unsigned.apk"
    - from: "scripts/validate-phase6-aosp-bundle.sh"
      to: "aosp/packages/apps/funcexplorer"
      via: "Host policy checks package identities, unsigned inputs, stable names, Soong/allowlist policy, source boundaries, stale outputs, and Git ignore state"
      pattern: "HOST_STALE"
---

<objective>
Stage the current unsigned Explorer and smoke-provider release APKs into the reusable AOSP bundle, then prove the host-side bundle contract before emulator verification begins.

Purpose: Give the verifier one coherent current AOSP source bundle while preserving the boundary that Soong, rather than Gradle, signs these inputs.
Output: Two ignored generated APKs at the documented AOSP prebuilt paths and passing host validator evidence.
</objective>

<execution_context>
@/Users/lxing/.codex/gsd-core/workflows/execute-plan.md
@/Users/lxing/.codex/gsd-core/templates/summary.md
</execution_context>

<context>
@AGENTS.md
@.planning/STATE.md
@aosp/packages/apps/funcexplorer/README.md
@explorer/build.gradle.kts
@explorer-smoke-provider/build.gradle.kts
@scripts/validate-phase6-aosp-bundle.sh
@scripts/test-phase6-validators.sh

<interfaces>
- `:explorer:stageAospPrebuilts` depends on both release assemblies, verifies both release inputs are unsigned, removes prior staged APK files, and copies only the two stable names below.
- The staging targets are `aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk` and `aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk`.
- `validate-phase6-aosp-bundle.sh` is the documented host bundle validator; `test-phase6-validators.sh` validates its refusal contracts. Neither is installed-product or Binder acceptance evidence.
- `aosp/packages/apps/funcexplorer/prebuilt/.gitignore` ignores `*.apk`; generated prebuilt APKs must never be added to Git.
</interfaces>
</context>

<tasks>

<task type="tracer">
  <name>Task 1: Build and stage both current unsigned AOSP prebuilts</name>
  <files>aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk, aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk</files>
  <action>Begin with `git status --short` and preserve all unrelated working-tree changes. From the repository root, run exactly `./gradlew :explorer:stageAospPrebuilts`. Use the existing task unchanged: it must build `:explorer:assembleRelease` and `:explorer-smoke-provider:assembleRelease`, reject a missing or signed input, replace only staged APK files in the prebuilt directory, and write the two exact stable AOSP paths. Do not modify Kotlin, manifests, Gradle configuration, AOSP Blueprint files, allowlist XML, or application source. Do not add either generated APK to Git; these are intentionally ignored runtime artifacts for the subsequent emulator verification.</action>
  <verify>
    <automated>./gradlew :explorer:stageAospPrebuilts &amp;&amp; test -f aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk &amp;&amp; test -f aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk &amp;&amp; cmp -s explorer/build/outputs/apk/release/explorer-release-unsigned.apk aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk &amp;&amp; cmp -s explorer-smoke-provider/build/outputs/apk/release/explorer-smoke-provider-release-unsigned.apk aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk</automated>
  </verify>
  <done>Both exact AOSP prebuilt paths exist and byte-match their current unsigned Gradle release outputs; no application source or bundle policy file is changed, and neither APK is tracked.</done>
</task>

<task type="auto">
  <name>Task 2: Validate the staged bundle and generated-artifact boundary</name>
  <files>aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk, aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk</files>
  <action>Run the two documented repository-root checks in order: `./scripts/validate-phase6-aosp-bundle.sh` followed by `./scripts/test-phase6-validators.sh`. The first must validate actual packages, unsigned state, module and allowlist policy, stable staged filenames, current-output byte identity when release outputs exist, source-boundary policy, and ignore state. The second must preserve validator failure contracts. Finally inspect `git status --short` and `git check-ignore -v` for both target paths; report generated prebuilt files as ignored artifacts only, and do not stage or commit them.</action>
  <verify>
    <automated>./scripts/validate-phase6-aosp-bundle.sh &amp;&amp; ./scripts/test-phase6-validators.sh &amp;&amp; git check-ignore -q aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk &amp;&amp; git check-ignore -q aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk &amp;&amp; ! git ls-files --error-unmatch aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk &gt;/dev/null 2&gt;&amp;1 &amp;&amp; ! git ls-files --error-unmatch aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk &gt;/dev/null 2&gt;&amp;1</automated>
  </verify>
  <done>The host bundle validator and its test validator pass, while both generated APKs are demonstrably ignored and untracked; the bundle is ready to copy as a unit into the selected AOSP tree for later clean-image verification.</done>
</task>

</tasks>

<threat_model>
## Trust Boundaries

| Boundary | Description |
|----------|-------------|
| Gradle release outputs → AOSP prebuilt directory | Only current unsigned APKs may become Soong signing inputs. |
| Reusable source bundle → selected AOSP product | Host validation establishes bundle consistency but cannot establish product image installation or runtime permission behavior. |
| Generated APKs → Git working tree | Build outputs must remain ignored so binary staging cannot accidentally alter the source-controlled bundle contract. |

## STRIDE Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation Plan |
|-----------|----------|-----------|----------|-------------|-----------------|
| T-quick-djh-01 | Tampering | Staged APK inputs | medium | mitigate | Use `stageAospPrebuilts` signature checks plus byte comparisons and the host validator's stale-output check. |
| T-quick-djh-02 | Spoofing | APK package identity | medium | mitigate | Run the host validator, which uses `aapt` to require the Explorer and smoke-provider application IDs. |
| T-quick-djh-03 | Elevation of Privilege | AOSP signing and allowlist bundle | high | mitigate | Validate Soong platform-certificate import configuration, product partition placement, Explorer-only privileged status, and the exact permission allowlist before AOSP integration. |
| T-quick-djh-04 | Tampering | Source-control boundary | low | mitigate | Prove both generated APKs are ignored and untracked; do not stage or commit them. |
</threat_model>

<verification>
- `./gradlew :explorer:stageAospPrebuilts`
- `cmp -s explorer/build/outputs/apk/release/explorer-release-unsigned.apk aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk`
- `cmp -s explorer-smoke-provider/build/outputs/apk/release/explorer-smoke-provider-release-unsigned.apk aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk`
- `./scripts/validate-phase6-aosp-bundle.sh`
- `./scripts/test-phase6-validators.sh`
- `git check-ignore -v aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk`
</verification>

<success_criteria>
- The two stated prebuilt APK paths exist and byte-match the current unsigned release outputs.
- The host AOSP bundle validator and validator-contract suite both pass.
- The generated APKs are ignored and not tracked by Git.
- No application source or AOSP policy/configuration source is modified.
</success_criteria>

<source_audit>
SOURCE | ID | Feature/Requirement | Plan | Status | Notes
--- | --- | --- | --- | --- | ---
GOAL | QUICK-260806-DJH | Stage current unsigned AOSP prebuilts for emulator verification | 260806-djh | COVERED | Existing Gradle staging produces both required stable paths and tasks validate them.
REQ | — | No ROADMAP requirement is assigned to this ad-hoc quick task | — | EXCLUDED | The quick task supports Phase 25/26 verification preparation without changing the roadmap.
RESEARCH | README | AOSP bundle must receive unsigned stable-name inputs and pass host validation before product integration | 260806-djh | COVERED | The plan uses the documented Gradle staging task and both documented host validators.
CONTEXT | User request | Update prebuilt APKs while an emulator is prepared | 260806-djh | COVERED | The plan stages both outputs only and keeps generated binaries uncommitted.
</source_audit>

<output>
Create `.planning/quick/260806-djh-stage-current-unsigned-aosp-prebuilts-fo/260806-djh-SUMMARY.md` with `status: complete` when implementation finishes.
</output>
