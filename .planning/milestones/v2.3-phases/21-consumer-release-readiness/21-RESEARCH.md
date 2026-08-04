# Phase 21: Consumer Release Readiness - Research

**Researched:** 2026-08-04
**Domain:** Android/Kotlin SDK release contracts, artifact-only consumption, and runtime evidence
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Compatibility baseline
- **D-01:** Guard two release contracts separately: the Android-free agent-sdk-api ABI and the two supported Android AppFunctionSdk.create facade factories. — **Reversibility:** costly — changing either published boundary affects external host consumers and their migration path.
- **D-02:** An unintended API/ABI diff fails normal SDK release verification; baseline updates require an explicit reviewed change.
- **D-03:** An intentional compatibility-baseline update requires both a reviewed API diff and consumer migration guidance. — **Reversibility:** costly — the checked baseline and migration guidance become the public release record.
- **D-04:** Preserve focused release contract tests for stable public semantics that ABI/API snapshots cannot detect: outcome codes, one-shot invocation/no replay, and diagnostics privacy/fail-open behavior.

### Released-artifact consumer fixture
- **D-05:** Use an artifact-only standalone host fixture: it compiles against produced API JAR and minified Android AAR outputs, with no project(...) SDK dependency, internal API, or SDK test-support import. — **Reversibility:** costly — relaxing this boundary would no longer prove external consumer usability.
- **D-06:** Produce the release artifacts in the same verification build, then resolve only those packaged outputs from the clean consumer fixture.
- **D-07:** The fixture must compile and run a small API-36 smoke test that constructs the SDK from the minified artifact and completes a controlled public workflow.
- **D-08:** The smoke test verifies supported construction and public workflow behavior only; privileged dispatch is tracked separately in the reliability evidence matrix.

### Reliability evidence matrix
- **D-09:** Maintain a structured claim × environment matrix with passed, unrun, not applicable, and blocked statuses; every row includes a short reason plus a command or evidence artifact.
- **D-10:** Each matrix row maps a concrete release claim (such as compatibility, artifact consumption, invocation, or diagnostics/history) to each applicable environment: local JVM, Robolectric, API-36 device/emulator, and privileged AOSP.
- **D-11:** Keep the matrix as a version-controlled SDK release document, updated whenever its cited command or evidence changes.
- **D-12:** Privileged-AOSP proof remains explicitly unrun and non-blocking for v2.3, with its prerequisite and owner documented; it is a deferred privileged-host integration concern rather than evidence that may be omitted.

### Explorer-fit assessment
- **D-13:** Update the existing Explorer adoption guide with a flow-by-flow v2.3 public-SDK assessment backed by a compilable public-only fixture; do not add an Explorer-module integration. — **Reversibility:** costly — this guide becomes the canonical handoff for the later production migration.
- **D-14:** For catalog, confirmation, invocation, diagnostics, and history, explicitly label fit as directly supported, host adaptation required, or deferred/out of scope. Do not imply undocumented SDK workarounds.
- **D-15:** Provide one checked public-API scenario per assessed flow in the non-privileged, non-production fixture.

### the agent's Discretion
- Exact Gradle task names, artifact-resolution mechanics, compatibility-diff tooling configuration, matrix document name/layout, and test-fixture implementation may follow existing project patterns, provided the locked consumer boundary and evidence semantics hold.

### Deferred Ideas (OUT OF SCOPE)

None — discussion stayed within phase scope. Privileged-AOSP host proof and production Explorer migration remain explicitly deferred milestone work.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| REL-01 | Detect unintended public API or ABI changes after v2.3. | Existing KGP ABI dump/check plus focused AAR facade inspection and reviewed update process. |
| REL-02 | Run a standalone host using only minified released artifacts and public APIs. | Artifact-only Android fixture, producer-task wiring, API-36 Robolectric smoke. |
| REL-03 | Distinguish local, Robolectric, API-36, and privileged-AOSP evidence. | Version-controlled claim × environment matrix with explicit status, command, owner, and prerequisite. |
| REL-04 | Assess Explorer fit without production migration. | One public-only fixture scenario per flow and rewritten adoption guide. |
</phase_requirements>

## Summary

This phase is release verification, not a new SDK design or Explorer migration. The repository already contains the Android-free ABI baseline at agent-sdk-api/api/agent-sdk-api.api, enabled Kotlin ABI validation, a minified Android release AAR, and AAR inspection that guards exactly two AppFunctionSdk.create factories. [VERIFIED: codebase]

Make the clean host fixture consume build outputs, not SDK projects; run its public-only smoke at Robolectric API 36; then bind ABI, facade, semantic, artifact, guide, and matrix checks into release verification. Gradle documents task-output dependency inference and resolvable configurations for artifact consumption. [CITED: https://docs.gradle.org/current/userguide/incremental_build.html] [CITED: https://docs.gradle.org/current/userguide/cross_project_publications.html]

ABI snapshots cannot prove R8 facade retention or semantics such as closed outcome codes, one-shot/no-replay, and fail-open diagnostics. Those existing focused tests remain required release contracts and must be accurately represented in the matrix. [VERIFIED: codebase]

**Primary recommendation:** Evolve agent-sdk-host-fixture into an artifact-only Android consumer test fixture and add an aggregate release-readiness verification that runs the two compatibility guards, semantic tests, fixture smoke, documentation-fit checks, and matrix validation. [VERIFIED: codebase]

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| API-JAR ABI compatibility | Build/release tooling | API module | Checked dump owns Android-free host contract. [VERIFIED: codebase] |
| Android facade compatibility | Build/release tooling | Release AAR | R8-minified AAR is Android consumer boundary. [VERIFIED: codebase] |
| Artifact-only host smoke | Android test fixture | Build/release tooling | Fixture proves packaged consumer usability. [VERIFIED: 21-CONTEXT.md] |
| Semantic guarantees | SDK contract tests | Evidence matrix | Tests prove behavior; matrix reports which runtime tier ran it. [VERIFIED: codebase] |
| Explorer handoff | Documentation | Public fixture | Guide maps host flow fit without production migration. [VERIFIED: 21-CONTEXT.md] |

## Project Constraints (from AGENTS.md)

- Preserve Android 16+, persistence, opaque ID, date, and provider-only project constraints. [VERIFIED: AGENTS.md]
- Product changes must use a GSD workflow; implementation belongs under gsd-execute-phase. [VERIFIED: AGENTS.md]
- No project skills were found under .codex/skills or .agents/skills. [VERIFIED: codebase]

## Standard Stack

### Core

| Library/tool | Version | Purpose | Why Standard |
|--------------|---------|---------|--------------|
| Kotlin Gradle built-in ABI validation | Kotlin 2.2.10 | Diff checked API-JAR ABI baseline. | Already enabled; compares current/reference ABI dumps. [VERIFIED: codebase] [CITED: https://kotlinlang.org/docs/gradle-binary-compatibility-validation.html?preview=true] |
| AGP release AAR + R8 | AGP 9.3.0 | Produce minified Android artifact. | R8 transforms release code, therefore release artifact must be tested. [VERIFIED: codebase] [CITED: https://developer.android.com/topic/performance/app-optimization/enable-app-optimization] |
| Robolectric/JUnit | 4.16.1 / 4.13.2 | API-36 public smoke locally. | Existing project uses this API-36 factory testing pattern. [VERIFIED: codebase] |

### Supporting

| Tool/pattern | Purpose | When to Use |
|--------------|---------|-------------|
| javap classes.jar inspection | Verify two static factory signatures. | Every release AAR check; never whole-AAR allowlist. [VERIFIED: codebase] |
| Gradle output-backed configurations | Consume explicit generated JAR/AAR with no SDK project dependency. | Fixture test classpaths after producer tasks. [CITED: https://docs.gradle.org/current/userguide/incremental_build.html] |
| Markdown claim matrix | Status/reason/evidence/prerequisite/owner record. | Every release claim in all applicable environments. [VERIFIED: 21-CONTEXT.md] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Direct output dependencies | Temporary local Maven repository | May be necessary for AAR metadata but adds staging; still must use generated outputs. [CITED: https://developer.android.com/build/publish-library] [ASSUMED] |
| Artifact fixture | Explorer integration | Violates D-13 and proves migration rather than independent consumer fit. [VERIFIED: 21-CONTEXT.md] |
| Focused facade check | Whole-AAR class allowlist | Incorrectly freezes unsupported Kotlin-private implementation bytecode. [VERIFIED: codebase] |

**Installation:** No new package is required; use pinned project tooling. [VERIFIED: gradle/libs.versions.toml]

## Architecture Patterns

### System Architecture Diagram

~~~text
API source -> API JAR -> checked ABI dump/check -----\
Android source -> release minified AAR -> facade check -+-> release gate
                                      \                 |
                                       -> artifact fixture -> Robolectric API-36 smoke
                                                        |
                                                        -> Explorer guide + evidence matrix
~~~

The fixture receives only generated API JAR and minified AAR as SDK inputs. It may use ordinary Android test infrastructure, but no SDK project dependency, internal import, or agent-sdk-test-support import. [VERIFIED: 21-CONTEXT.md]

### Pattern 1: Separate compatibility owners

Run the exact Kotlin 2.2.10 ABI-check task against the checked API dump; separately inspect release AAR classes.jar for exactly two factories. Normal verification fails on any unreviewed API diff. Updating the baseline requires reviewed diff and consumer migration guidance. [VERIFIED: codebase] [CITED: https://kotlinlang.org/docs/whatsnew22.html] [VERIFIED: 21-CONTEXT.md]

### Pattern 2: Build then consume outputs

Define fixture artifact configurations that point to agent-sdk-api/build/libs/agent-sdk-api.jar and agent-sdk-android/build/outputs/aar/agent-sdk-android-release.aar. Make fixture compile/test depend on jar and bundleReleaseAar. Do not attach either via project SDK dependency. [VERIFIED: codebase] [CITED: https://docs.gradle.org/current/userguide/incremental_build.html]

### Pattern 3: One public scenario per Explorer flow

Keep catalog, confirmation, invocation, diagnostics, and history scenarios in the non-production fixture. The guide labels each directly supported, host adaptation required, or deferred/out of scope, and links its named test. [VERIFIED: 21-CONTEXT.md]

### Anti-Patterns to Avoid

- **Debug-variant test:** bypasses R8 transformations. [CITED: https://developer.android.com/topic/performance/app-optimization/enable-app-optimization]
- **Fixture project/test-support/internal dependency:** can compile source variants rather than published boundary. [VERIFIED: 21-CONTEXT.md]
- **Robolectric as privileged proof:** privileged AOSP must remain explicitly unrun. [VERIFIED: 21-CONTEXT.md]
- **Mechanical dump update:** changes public release record with no migration guidance. [VERIFIED: 21-CONTEXT.md]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Binary API comparison | Custom source-text diff | KGP ABI dump/check | ABI is binary surface; KGP generates and compares dumps. [CITED: https://kotlinlang.org/docs/gradle-binary-compatibility-validation.html?preview=true] |
| Release shrinking | Debug proxy/custom shrinker | Existing AGP/R8 release AAR | R8 shrinks, optimizes, and obfuscates. [CITED: https://developer.android.com/topic/performance/app-optimization/enable-app-optimization] |
| Privileged proof emulation | Synthetic passing claim | Explicit unrun matrix row | Missing host cannot become runtime proof. [VERIFIED: 21-CONTEXT.md] |

**Key insight:** ABI compatibility, packaged-artifact usability, and runtime evidence are independent proof obligations. [VERIFIED: 21-CONTEXT.md]

## Common Pitfalls

### Pitfall 1: Fixture resolves source instead of artifact

**What goes wrong:** project dependencies, test-support, or internal imports let it pass without real consumer proof. [VERIFIED: 21-CONTEXT.md]

**How to avoid:** dedicated artifact configurations plus a dependency/import guard. [VERIFIED: 21-CONTEXT.md]

### Pitfall 2: Incorrect ABI scope

**What goes wrong:** whole-AAR allowlist freezes internals; API-JAR-only check misses Android facade. [VERIFIED: codebase]

**How to avoid:** pair KGP API dump with exact two-factory AAR inspection. [VERIFIED: codebase]

### Pitfall 3: Unknown evidence appears covered

**What goes wrong:** local/Robolectric passes imply device or privileged coverage. [VERIFIED: 21-CONTEXT.md]

**How to avoid:** every applicable matrix cell is passed, unrun, not applicable, or blocked, with reason and evidence. [VERIFIED: 21-CONTEXT.md]

### Pitfall 4: Guide stays on retired v2.2 API

**What goes wrong:** current guide mentions direct AppFunctionClient, DiscoveryResult, select, validateArguments, and invoke plus a missing test name. [VERIFIED: codebase]

**How to avoid:** rewrite around AppFunctionSdkClient, DiscoveryOutcome, session.choose, chosen.prepare, prepared.invoke, and compiled scenarios. [VERIFIED: codebase]

## Code Examples

### Release artifact smoke

~~~kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReleasedArtifactSmokeTest {
    @Test fun publicFactoryConstructsAClientFromTheReleaseAar() = runTest {
        val client = AppFunctionSdk.create(ApplicationProvider.getApplicationContext())
        assertTrue(client.diagnosticHistory().records.isEmpty())
    }
}
~~~

Extend it with controlled staged public flow only; privileged dispatch is not proved here. [VERIFIED: 21-CONTEXT.md] [VERIFIED: codebase]

### Matrix schema

| Release claim | Environment | Status | Reason | Command/evidence | Prerequisite/owner |
|---------------|-------------|--------|--------|------------------|--------------------|
| Artifact construction | Robolectric API 36 | passed/unrun | State why | named Gradle test | fixture owner |
| Exact privileged dispatch | privileged AOSP | unrun | host/image unavailable | deferred evidence | future AOSP owner |

Use only the four D-09 statuses. [VERIFIED: 21-CONTEXT.md]

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| v2.2 direct operations | staged discover -> choose -> prepare -> invoke | v2.3 | Guide/fixture must show explicit confirmation and one-shot authority. [VERIFIED: docs/sdk-v2.3-migration.md] |
| Source consumer test | generated JAR + minified AAR fixture | Phase 21 | Tests actual future-host boundary. [VERIFIED: 21-CONTEXT.md] |
| Implicit evidence | explicit claim × environment statuses | Phase 21 | Privileged proof visible/non-blocking. [VERIFIED: 21-CONTEXT.md] |

**Deprecated/outdated:** Replace the Explorer adoption guide rather than patching snippets; it documents retired direct APIs and a nonexistent test. [VERIFIED: codebase]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | Direct JAR/AAR file dependencies can reach needed Android fixture compile/runtime classpaths. | Architecture | RESOLVED: do not use direct files; a fixture-owned local Maven repository supplies generated POM metadata for the generated outputs. |
| A2 | Temporary local Maven staging still satisfies produced-output-only boundary. | Alternatives | RESOLVED: staging copies only the generated JAR/AAR and generated POM metadata under the host-fixture build directory; the nested consumer has no SDK `project(...)`, internal-package, or SDK test-support edge. |
| A3 | Exact ABI/aggregate task names need confirmation under pinned Kotlin. | Validation | RESOLVED: the pinned Kotlin plugin exposes `checkLegacyAbi`, `dumpLegacyAbi`, and `updateLegacyAbi`; the release aggregate uses `:agent-sdk-api:checkLegacyAbi`. |

## Open Questions (RESOLVED)

1. **Exact ABI task names — resolved**
   - The pinned repository toolchain reports `checkLegacyAbi`, `dumpLegacyAbi`, and `updateLegacyAbi` for `:agent-sdk-api`; normal release verification uses `:agent-sdk-api:checkLegacyAbi`, while an intentional baseline update uses `:agent-sdk-api:updateLegacyAbi` only after the reviewed API diff and migration-guide change required by D-01 through D-03. [VERIFIED: pinned Gradle task listing]

2. **AAR runtime dependencies — resolved**
   - Direct AAR file dependencies do not carry the Android runtime metadata needed by an independent Android/Robolectric consumer. The selected route is a host-fixture task that depends on `:agent-sdk-api:jar` and `:agent-sdk-android:bundleReleaseAar`, stages `agent-sdk-api/build/libs/agent-sdk-api.jar` and `agent-sdk-android/build/outputs/aar/agent-sdk-android-release.aar` plus generated POM metadata in `agent-sdk-host-fixture/build/phase21-artifact-repository`, and passes that repository path to the independent nested Android build. [VERIFIED: codebase outputs and pinned Gradle/AGP route]
   - The generated Android POM declares only the published API artifact and the Android runtime dependencies used by the AAR (`androidx.appfunctions:appfunctions`, coroutines Android, Kotlin serialization JSON, Room runtime, and Room KTX). The independent consumer declares ordinary test runtime dependencies (JUnit, Robolectric, AndroidX test core, and coroutines test) itself. It declares neither an SDK `project(...)` edge nor `agent-sdk-test-support`, and it imports no SDK internal package. This satisfies D-05 and D-06 while preserving an actual packaged-artifact boundary. [VERIFIED: module dependency graph]

3. **Privileged AOSP owner/image — resolved as deferred evidence**
   - Privileged-AOSP dispatch is not a current release gate or current pass. The matrix records it as `unrun`, non-blocking, with the generic prerequisite “authorized privileged AOSP product image plus privileged host integration environment”; it remains deferred privileged-host integration work. Do not invent a present owner, host, image, command result, or pass. [VERIFIED: D-12]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| Java | Android build | ✓ | OpenJDK 21.0.12 | Use project JDK 17 if AGP needs it. [VERIFIED: environment] |
| Gradle wrapper | verification | ⚠ | Present; sandbox cannot create ~/.gradle lock | Approved host Gradle execution. [VERIFIED: environment] |
| adb | device evidence | ⚠ | 37.0.1 present; sandbox blocks daemon | Host adb outside sandbox. [VERIFIED: environment] |
| API-36 device/emulator | runtime rows | ✗ | no connection confirmed | unrun/blocked; Robolectric is not substitute. [VERIFIED: environment] |
| Privileged AOSP | privileged rows | ✗ | no evidence | non-blocking unrun. [VERIFIED: 21-CONTEXT.md] |

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2 + Robolectric 4.16.1 + AndroidX tests. [VERIFIED: gradle/libs.versions.toml] |
| Config file | Per-module build.gradle.kts. [VERIFIED: codebase] |
| Quick run | ./gradlew :agent-sdk-api:checkLegacyAbi :agent-sdk-android:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest. [VERIFIED: pinned Gradle task listing and module task wiring] |
| Full suite | ./gradlew releaseReadinessCheck, plus :agent-sdk-android:connectedDebugAndroidTest when an API-36 device exists. [VERIFIED: selected aggregate route; device evidence remains environment-specific] |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| REL-01 | API ABI baseline rejects change. | build contract | :agent-sdk-api:checkLegacyAbi | ✅ baseline/config; aggregate gap |
| REL-01 | AAR preserves two factories. | release artifact | :agent-sdk-android:testDebugUnitTest --tests *AndroidSdkAbiTest | ✅ |
| REL-01 | codes/no-replay/privacy/fail-open. | unit/Robolectric | API check + Android unit tests | ✅ focused tests |
| REL-02 | generated artifacts compile/run at API 36. | Robolectric integration | fixture ReleasedArtifactSmokeTest | ❌ Wave 0 |
| REL-03 | matrix has complete evidence. | docs lint/review | rg or docs test | ❌ Wave 0 |
| REL-04 | five flow scenario + guide dispositions. | fixture/docs | fixture test task | ❌ Wave 0 |

### Sampling Rate

- **Per task commit:** narrow affected test/task plus git diff --check. [VERIFIED: project convention]
- **Per wave merge:** API check, Android unit tests, fixture unit tests. [ASSUMED]
- **Phase gate:** release aggregate green; device/privileged rows truthfully statused. [VERIFIED: 21-CONTEXT.md]

### Wave 0 Gaps

- [ ] Artifact fixture Gradle configurations/classpath and dependency/import guard. [VERIFIED: 21-CONTEXT.md]
- [ ] ReleasedArtifactSmokeTest at API 36 with construction and controlled public flow. [VERIFIED: codebase]
- [ ] Versioned reliability matrix plus optional structural lint. [VERIFIED: 21-CONTEXT.md]
- [ ] Aggregate release readiness task. [ASSUMED]
- [ ] Explorer guide rewrite and named links to five fixture scenarios. [VERIFIED: 21-CONTEXT.md]

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | No | No auth flows change. [VERIFIED: requirements] |
| V3 Session Management | No | Existing in-memory authority only receives verification. [VERIFIED: 18-CONTEXT.md] |
| V4 Access Control | Yes | No internal authority/test seams in consumer fixture; facade checked. [VERIFIED: codebase] |
| V5 Input Validation | Yes | Fixture uses controlled public values; preparation retains validation boundary. [VERIFIED: codebase] |
| V6 Cryptography | No new crypto | Do not add custom release signing/cursor/secret mechanisms. [VERIFIED: scope] |

### Known Threat Patterns for this stack

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Hidden SDK project/internal classpath | Tampering / Elevation | Artifact configuration and import/dependency guard. [VERIFIED: 21-CONTEXT.md] |
| R8 changes promised facade | Tampering / DoS | Build minified AAR and inspect exact factories. [VERIFIED: codebase] |
| Unrun evidence shown as pass | Repudiation | Matrix needs status, reason, evidence, prerequisite, owner. [VERIFIED: 21-CONTEXT.md] |
| Guide suggests replay | Tampering | Preserve explicit staged one-shot public workflow. [VERIFIED: requirements] |

## Sources

### Primary (HIGH confidence)

- Project code and Phase 21 context — current baseline, AAR, fixture, guide, tests, and decisions. [VERIFIED: codebase]
- https://kotlinlang.org/docs/gradle-binary-compatibility-validation.html?preview=true — ABI validation. [CITED: kotlinlang.org]
- https://kotlinlang.org/docs/whatsnew22.html — Kotlin 2.2 legacy ABI tasks. [CITED: kotlinlang.org]
- https://docs.gradle.org/current/userguide/incremental_build.html — output dependency inference. [CITED: docs.gradle.org]
- https://docs.gradle.org/current/userguide/cross_project_publications.html — artifact configurations. [CITED: docs.gradle.org]
- https://developer.android.com/topic/performance/app-optimization/enable-app-optimization — R8 release behavior. [CITED: developer.android.com]

### Secondary (MEDIUM confidence)

- https://developer.android.com/build/publish-library — Android library publication context. [CITED: developer.android.com]

### Tertiary (LOW confidence)

- A1-A3 only; each is explicitly gated in the assumptions log. [VERIFIED: Assumptions Log]

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — pinned, already used, and cross-checked with official docs. [VERIFIED: codebase]
- Architecture: HIGH — the selected fixture-owned Maven staging route uses the known generated JAR/AAR output paths and explicit ordinary runtime metadata; Wave 0 is regression proof of this route, not execution-time discovery. [VERIFIED: codebase outputs and module dependency graph]
- Pitfalls: HIGH — locked decisions and observed source/guide state. [VERIFIED: 21-CONTEXT.md]

**Research date:** 2026-08-04
**Valid until:** 2026-09-03; re-check experimental Kotlin ABI task names before implementation. [CITED: kotlinlang.org]
