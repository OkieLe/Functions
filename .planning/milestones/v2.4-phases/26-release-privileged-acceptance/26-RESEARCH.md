# Phase 26: Release & Privileged Acceptance - Research

**Researched:** 2026-08-06  
**Domain:** Android release-artifact boundary and privileged Android 16/AOSP acceptance  
**Confidence:** MEDIUM

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Release artifact consumer
- **D-01:** REL-01 remains mandatory, but no new standalone release-consumer module is required. Extend the existing isolated staged-artifact fixture as needed to exercise the migrated public SDK workflow; it must not use source or internal SDK dependencies. — **Reversibility:** costly — adding a separate consumer later would duplicate artifact staging and consumer-contract maintenance.

#### Generic AOSP product integration
- **D-02:** Keep AOSP integration assets generic and reusable: no named device/product, checkout-specific path, or broad package visibility. Maintain a package-owned product fragment, `Android.bp`, privileged-permission allowlist, and scoped App Function service visibility for Explorer.
- **D-03:** Explorer is installed as `/product/priv-app` and is the only component granted `android.permission.EXECUTE_APP_FUNCTIONS`; retain its scoped App Function visibility. The bundled smoke provider remains a supporting `/product` platform-preflight component only. — **Reversibility:** costly — changing the restricted permission or product placement alters the privileged authorization contract.
- **D-04:** Generated APKs stay untracked. Validate their relationship to release outputs when available and retain SHA-256 provenance in acceptance evidence; do not version generated APKs in Git.

#### Real Todo fixture and one-call acceptance
- **D-05:** The final acceptance journey must use the exact shipped Todo package `io.github.ole.todo` and its declared App Function service. The Todo app is manually installed after boot as an explicit, recorded preflight; it is not embedded in the generic Explorer product fragment. The preflight verifies the exact package and metadata. — **Reversibility:** costly — moving the fixture into the product bundle changes the reusable integration boundary and product contents.
- **D-06:** Accept the existing Todo data state without mandatory APK provenance capture or reset. The acceptance procedure must instead require a documented, unique fixture phrase and visually confirm the matching Todo before dispatch.
- **D-07:** Invoke exactly one `searchTodos` call in Explorer. The returned result must contain exactly one Todo for the fixture phrase, including opaque stable ID, expected description, due date, and completion state, and the Todo UI must visibly show that same row.
- **D-08:** Review evidence must show the exact Todo package, `searchTodos` function ID, fixture phrase, immutable SDK approval snapshot, one authorized dispatch, returned match count, and matching stable-ID correlation. No automatic retry or replay is permitted. — **Reversibility:** one-way — weakening the one-dispatch review record would contradict the published staged-workflow safety contract.

#### Evidence, privacy, and blocked runs
- **D-09:** A passing authorized run requires both a machine-validated installed report and a human review-evidence file. The machine report records branch revision, source commit, lunch target, fingerprint, interactive user, App Functions service evidence, Explorer/provider placement and UIDs, permission state, metadata polling bounds, and APK/bundle-file hashes.
- **D-10:** Reopened SDK history must show the same terminal correlation ID, `io.github.ole.todo`, exact `searchTodos` function ID, success outcome, and diagnostic code/message. Fixture phrase and Todo stable ID belong only in human/Todo UI evidence, never in persisted SDK diagnostics. The machine report records the human evidence path and SHA-256 hash rather than copying its payloads.
- **D-11:** Missing/unavailable reopened history or a missing matching correlation ID fails the acceptance run. Local artifact tests, bundle validators, smoke-provider preflight, and ordinary API-36 emulator runs are supporting evidence only; none clears AOSP-02.
- **D-12:** If an authorized Android 16+/AOSP environment is unavailable, Phase 26 is blocked rather than complete. Preserve a structured blocked record with failed preflight stage/message, available target observations, source commit/artifact hashes, invoked command, and concrete rerun prerequisite. Preserve that record and create a separate identity-bound passing report when a later authorized run succeeds.

### the agent's Discretion
- The planner may choose the exact fixture phrase format, machine-report schema/file name, script command names, Gradle fixture test seam, and the narrowest source/test refactor required to replace obsolete smoke-only acceptance assumptions.
- The planner may retain smoke-provider checks only where they diagnose generic platform preflight; they must never be presented as final Todo acceptance or a fallback pass.

### Deferred Ideas (OUT OF SCOPE)
None — discussion stayed within Phase 26's release and privileged-acceptance scope.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| REL-01 | A staged public SDK API JAR/AAR consumer-contract test, using a deterministic test-local fake, proves the final public boundary supports the migrated Explorer workflow without source or internal SDK dependencies. This artifact-only evidence does not prove privileged Android runtime behavior; that proof remains exclusively AOSP-02. | Extend the staged `agent-sdk-host-fixture` consumer with the permitted provider-neutral deterministic fake and strict source/build guards, while exercising the public discovery → selection → preparation → immutable confirmation → one invocation → diagnostic-history shape. [VERIFIED: user decision] |
| AOSP-01 | Repository AOSP integration assets and validation reflect the migrated Explorer package, dependency, permissions, and scoped discovery model. | Evolve generic Soong/product/allowlist documentation and validators; retain `/product/priv-app`, only Explorer's restricted permission, scoped service query, ignored staged APKs, and smoke as preflight only. [VERIFIED: codebase grep] |
| AOSP-02 | On an authorized Android 16+/AOSP image, a verifier completes package entry → discovery → review → exactly one Todo invocation → visible result and reopened SDK history. | Replace smoke-only installed-review contract with the exact Todo package/function and separate machine/human evidence; fail closed or publish a structured blocked record. [VERIFIED: codebase grep] |
</phase_requirements>

## Project Constraints (from AGENTS.md)

- Target Android 16+; Todo and invocation history must remain local and restart-persistent. [VERIFIED: codebase grep]
- Existing Todo mutations use opaque stable IDs and due dates are calendar-only values. [VERIFIED: codebase grep]
- This repository supplies the Todo provider, not an external Agent. [VERIFIED: codebase grep]
- Make changes through the active GSD phase workflow and preserve the existing Android/Kotlin/Compose/Room/App Functions stack. [VERIFIED: codebase grep]

## Summary

Phase 26 is a proof-boundary phase, not a feature expansion. The codebase already has the correct three seams: the staged-artifact host fixture, a generic AOSP bundle plus host validator, and an installed verifier that atomically emits evidence only after machine and human gates pass. The planner should evolve these seams in place, replacing their stale smoke-only acceptance language with an exact Todo journey. [VERIFIED: codebase grep]

The final proof has two irreducible layers. REL-01 is a local artifact-consumer contract: it consumes generated API/AAR artifacts and public SDK APIs only, with an explicitly permitted deterministic test-local fake behind strict source/build guards. AOSP-02 is a privileged runtime claim: it additionally requires the selected Android 16 image to boot, install Explorer as a product privileged app, grant the restricted execution permission, expose the Todo metadata, and produce a human-reviewed single dispatch plus a reopened SDK history match. REL-01 artifact or Robolectric checks do not establish the latter. [VERIFIED: user decision] [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager]

**Primary recommendation:** Keep the generic Explorer product bundle unchanged in purpose, make the isolated fixture emulate the migrated public host flow, and make the installed-report verifier distinguish smoke preflight from a mandatory exact-Todo, exactly-one-dispatch human acceptance record. [VERIFIED: codebase grep]

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|--------------|----------------|-----------|
| Public SDK release-consumer proof | Build/test | Android runtime | A fixture-owned Gradle repository must resolve only packaged artifacts; Robolectric exercises the public facade without granting privileged runtime authority. [VERIFIED: codebase grep] |
| Generic privileged Explorer integration | AOSP product/build | Android package manager | `Android.bp`, product fragment, and same-partition allowlist declare desired placement and permission; the booted image proves actual installation/grant. [VERIFIED: codebase grep] |
| Scoped cross-package function discovery | Explorer client | Android system service/package manager | Explorer asks for only the App Function service action; system discovery further requires package-query visibility and the restricted execution permission. [VERIFIED: codebase grep] [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] |
| One-call Todo acceptance | Human-reviewed Explorer UI | Todo provider/SDK diagnostics | Human confirmation is the authorization boundary; Explorer displays the result while SDK-owned history stores the fixed-redacted terminal record. [VERIFIED: codebase grep] |
| Evidence integrity and privacy | Installed verifier | Human reviewer | Script validates machine facts and evidence hash/path; human evidence retains fixture phrase/stable ID outside persisted SDK diagnostics. [VERIFIED: codebase grep] |

## Standard Stack

### Core

| Library / Tool | Version | Purpose | Why Standard |
|----------------|---------|---------|--------------|
| Existing Gradle staged-artifact fixture | repository `sdkArtifactVersion` | REL-01 artifact-only dependency resolution and test seam | It already stages the generated API JAR and Android AAR into fixture-owned Maven coordinates and launches an isolated API-36 Robolectric consumer. [VERIFIED: codebase grep] |
| Android App Functions API | Android 16/API 36 path | Cross-package discovery and execution for the privileged Explorer | Cross-package search/execution require the execution permission and query visibility; metadata may change between search and execute, so the SDK's exact recheck remains essential. [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] |
| AOSP Soong/product configuration | selected authorized Android 16 branch | Product placement and restricted permission allowlist | Current bundle uses `android_app_import`, `product_specific`, and a product make fragment; the selected branch/product remains the authority for final image paths. [VERIFIED: codebase grep] [CITED: https://source.android.com/docs/setup/build/building] |
| `adb`, `pm`, and `dumpsys` | installed SDK platform-tools (ADB 37.0.1 detected) | Installed package path, UID, permission, service, and metadata evidence | Android documents `adb shell pm` and `dumpsys package` as supported inspection interfaces. [VERIFIED: local environment] [CITED: https://developer.android.com/tools/adb] [CITED: https://developer.android.com/tools/dumpsys] |

### Supporting

| Tool | Purpose | When to Use |
|------|---------|-------------|
| `scripts/validate-phase6-aosp-bundle.sh` (rename only if useful) | Enforces generic bundle layout, signing-input, visibility, package, and ignored-APK contracts. [VERIFIED: codebase grep] | Every staged AOSP bundle update; it is supporting evidence, not AOSP-02 proof. [VERIFIED: codebase grep] |
| `scripts/verify-installed-phase6.sh` (evolve or replace) | Performs installed machine preflight, validates exact human evidence lines, hashes inputs, and atomically publishes a report. [VERIFIED: codebase grep] | Only against one authorized, booted Android 16 target. [VERIFIED: codebase grep] |
| `scripts/test-phase6-validators.sh` | Guards fail-closed argument/stage/permission refusal contracts; it passed during research. [VERIFIED: local execution] | Every change to installed-verifier parser or validator behavior. [VERIFIED: codebase grep] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Existing isolated fixture | New release-consumer module | Contradicts D-01 and duplicates staging/consumer maintenance. [VERIFIED: user CONTEXT.md] |
| Human-guided Todo acceptance | Scripted `cmd app_function execute-app-function` final call | Cannot prove Explorer package entry, immutable review, explicit approval, visible result, or reopened Explorer history. [VERIFIED: user CONTEXT.md] |
| Service-scoped query | `QUERY_ALL_PACKAGES` | Contradicts D-02 and existing source guards; it would widen visibility beyond the locked contract. [VERIFIED: user CONTEXT.md] [VERIFIED: codebase grep] |

**Installation:** No external package installation is required. [VERIFIED: codebase grep]

## Architecture Patterns

### System Architecture Diagram

```mermaid
flowchart LR
  A[Generated API JAR + Android AAR] --> B[Isolated artifact fixture]
  B --> C[Public staged workflow contract]
  D[Generic AOSP bundle] --> E[Selected Android 16 product image]
  E --> F[Explorer /product/priv-app]
  E --> G[Smoke provider /product preflight]
  H[Manual Todo APK install: io.github.ole.todo] --> I[Todo metadata indexed]
  F --> J[Exact package entry]
  J --> K[Scoped discovery]
  K --> L[searchTodos form + immutable review]
  L -->|one explicit approval| M[SDK cross-package dispatch]
  M --> N[Visible Todo result and Todo UI row]
  M --> O[Fixed-redacted SDK history]
  N --> P[Human evidence: phrase + stable ID]
  O --> Q[Reopened history correlation]
  P --> R[Installed verifier]
  Q --> R
  R --> S{Authorized environment?}
  S -->|yes, all gates pass| T[identity-bound PASS report]
  S -->|no / any missing gate| U[structured BLOCKED/FAIL record]
```

The product bundle must stay provider-neutral even though the final acceptance uses one manually installed Todo APK. [VERIFIED: user CONTEXT.md]

### Recommended Project Structure

```text
agent-sdk-host-fixture/                  # staged public-artifact workflow contract
  isolated-artifact-consumer/            # no source/internal SDK dependencies
aosp/packages/apps/funcexplorer/         # generic reusable Explorer product bundle
scripts/
  validate-phase6-aosp-bundle.sh          # static bundle rules
  verify-installed-phase6.sh              # machine preflight + evidence publication
  test-phase6-validators.sh               # verifier refusal-contract tests
.planning/phases/26-release-privileged-acceptance/
  26-*-REPORT.md / 26-*-REVIEW.md         # acceptance or blocked evidence
```

### Pattern 1: Artifact-only public host flow
**What:** Stage current release outputs into the fixture repository, then compile/run an isolated Android test project that has no `project(":agent-sdk-*")` dependency and calls only `AppFunctionSdk`/`AppFunctionSdkClient` APIs. [VERIFIED: codebase grep]

**When to use:** REL-01 always; it is the binary-consumption proof. [VERIFIED: user CONTEXT.md]

**Implementation direction:** Add the authorized provider-neutral deterministic test-local fake inside the fixture, with source and build guards that prove it consumes only staged public contracts and cannot mint Android authority; use it to assert the Explorer-shaped sequence and one-shot invocation. It is REL-01 evidence only and must not be described as privileged Android runtime behavior. Do not add production Todo knowledge to Explorer, which current boundary tests intentionally prohibit. [VERIFIED: user decision]

### Pattern 2: Preflight vs. acceptance evidence separation
**What:** Retain smoke provider checks solely for product/service/permission/indexing diagnostics, then require a separate manually installed `io.github.ole.todo` preflight and real Explorer UI journey for the final result. [VERIFIED: user CONTEXT.md]

**When to use:** Every authorized AOSP execution; smoke success must not produce an AOSP-02 pass. [VERIFIED: user CONTEXT.md]

### Pattern 3: Atomic evidence publication
**What:** Validate all machine inputs and exact human-review fields before atomically replacing the final report; include SHA-256 for mutable local artifacts and the hash/path—not payload—of human evidence. [VERIFIED: codebase grep] [VERIFIED: user CONTEXT.md]

**When to use:** Passing report and blocked-run record creation. [VERIFIED: user CONTEXT.md]

### Anti-Patterns to Avoid

- **Smoke as final acceptance:** It proves only generic preflight and violates D-05/D-11. [VERIFIED: user CONTEXT.md]
- **Automated/replayed UI dispatch:** It removes the required single explicit authorization and violates D-07/D-08. [VERIFIED: user CONTEXT.md]
- **Todo fixture inside generic AOSP bundle:** It couples a reusable product component to the acceptance provider and violates D-02/D-05. [VERIFIED: user CONTEXT.md]
- **Persisting fixture phrase or Todo ID in SDK diagnostics/report:** It violates the fixed-redacted history boundary in D-10. [VERIFIED: user CONTEXT.md]
- **Promoting a blocked local/ordinary emulator run to pass:** It violates D-11/D-12. [VERIFIED: user CONTEXT.md]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| App Function discovery/execution | New raw Explorer transport path | Existing public SDK staged workflow | It already owns discovery, exact recheck, at-most-once consumption, typed outcomes, and diagnostics; Explorer must remain public-SDK-only. [VERIFIED: codebase grep] |
| Privileged-permission inspection | Custom root/device probing | `pm check-permission` with `dumpsys package` fallback | Existing verifier supports both observed forms and fails closed. [VERIFIED: codebase grep] [CITED: https://developer.android.com/tools/adb] |
| APK identity/signing parsing | Custom ZIP/package parser | Existing `aapt dump badging`, ZIP signature check, `cmp`, `shasum` validator flow | It already validates staged package identity, unsigned inputs, source-output freshness, and provenance. [VERIFIED: codebase grep] |
| Evidence report mutation | In-place partial report writes | Existing temp-file then atomic move pattern | A failed gate must not leave a misleading pass report. [VERIFIED: codebase grep] |

**Key insight:** preserve existing specialized verifier and SDK behavior, but update their acceptance vocabulary and exact contracts; Phase 26 is primarily a truthfulness and evidence-binding migration. [VERIFIED: codebase grep]

## Common Pitfalls

### Pitfall 1: Stale metadata treated as authority
**What goes wrong:** Discovery may list a function whose provider/app state changes before the one allowed execution. [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager]

**How to avoid:** Keep the SDK's existing prepare/invocation exact-target recheck; the acceptance procedure must select once and never substitute or replay. [VERIFIED: codebase grep] [VERIFIED: user CONTEXT.md]

### Pitfall 2: Human proof that cannot be machine-correlated
**What goes wrong:** Screenshots/transcripts show a Todo row but do not bind it to the terminal SDK diagnostic. [VERIFIED: user CONTEXT.md]

**How to avoid:** Require a review template with package, full function ID, phrase, immutable snapshot, dispatch count, count=1, full returned Todo fields, and stable-ID row correlation; require the machine report to validate the reopened history correlation and hash the human file. [VERIFIED: user CONTEXT.md]

### Pitfall 3: Report succeeds without a qualified image
**What goes wrong:** A connected API-36 emulator or host test is mistaken for the authorized product. [VERIFIED: user CONTEXT.md]

**How to avoid:** Gate on exactly one device, API 36, boot completion, recorded user/fingerprint, Explorer `/product/priv-app` path, permission grant, scoped visibility, and bound source/artifact inputs. [VERIFIED: codebase grep]

### Pitfall 4: Stale Phase 6 names and smoke-only documentation
**What goes wrong:** Existing README, report heading, review lines, and fixture data identify “Phase 6” and accept the smoke provider as a terminal proof. [VERIFIED: codebase grep]

**How to avoid:** Plan an intentionally narrow, coordinated rename/refactor across script, test data/fake adb, README, release matrix, and release-readiness tests—while retaining smoke as named preflight only. [VERIFIED: codebase grep] [VERIFIED: user CONTEXT.md]

## Code Examples

### Installed preflight shape

```bash
# Source: existing installed-verifier pattern plus Android adb/dumpsys documentation.
adb shell pm path --user "$INTERACTIVE_USER" io.github.ole.funcexplorer
adb shell pm check-permission android.permission.EXECUTE_APP_FUNCTIONS io.github.ole.funcexplorer
adb shell dumpsys package io.github.ole.funcexplorer
adb shell cmd app_function list-app-functions
# Then manually install io.github.ole.todo, poll for its exact service/function metadata,
# and perform one reviewed Explorer UI dispatch—not cmd app_function execution.
```

[VERIFIED: codebase grep] [CITED: https://developer.android.com/tools/adb] [CITED: https://developer.android.com/tools/dumpsys]

### Human evidence contract direction

```text
Reviewed package: io.github.ole.todo
Reviewed function: io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos
Fixture phrase: <unique recorded value>
Immutable SDK approval snapshot: PASS
Authorized dispatch count: 1
Returned match count: 1
Todo result: <stable-id | description | YYYY-MM-DD | completion>
Todo UI stable-ID correlation: PASS
Reopened SDK history correlation: <terminal correlation UUID>
```

This is a recommended human-file schema under D-08–D-10; final field labels are planner discretion. [VERIFIED: user CONTEXT.md] [ASSUMED]

## State of the Art

| Old Approach | Current Approach | Impact |
|--------------|------------------|--------|
| Existing release matrix labels privileged AOSP “unrun” and non-blocking. | Phase 26 makes an authorized AOSP pass mandatory or records the phase as blocked. | Documentation and release-readiness assertions must be migrated in the same change set. [VERIFIED: codebase grep] [VERIFIED: user CONTEXT.md] |
| Installed verifier validates one deterministic smoke result. | Final acceptance must validate a manually installed real Todo `searchTodos` journey plus reopened SDK history. | Smoke is retained only as preflight. [VERIFIED: codebase grep] [VERIFIED: user CONTEXT.md] |
| Isolated consumer checks invalid-package discovery/diagnostics/history. | REL-01 must cover the migrated Explorer-shaped public staged workflow without source/internal SDK dependencies. | Extend fixture contract rather than adding a new consumer module. [VERIFIED: codebase grep] [VERIFIED: user CONTEXT.md] |

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | Resolved by user decision: the isolated consumer may contain a deterministic provider-neutral test-local fake implementing staged public contracts. It is not a packaged runtime seam and remains subject to strict source/build guards. | Architecture Patterns | REL-01 may proceed as an artifact-consumer public-contract test; it cannot mint authority or claim privileged Android runtime behavior, which remains AOSP-02. |
| A2 | The proposed human-evidence labels can be used directly. | Code Examples | Parser/test data must be adjusted if implementation chooses different locked-equivalent labels. |

## Open Questions — RESOLVED

1. **Authorized Android 16+/AOSP product and operator:** No authorized target/operator is presently available in this environment. Per D-12, Plan 03 must emit the structured blocked record with available observations, hashes, invoked command, and concrete rerun prerequisite, then keep the phase open. This is an honest blocked-run route, not an acceptance substitute. [VERIFIED: local environment] [VERIFIED: user CONTEXT.md]

2. **Successful public descriptor/prepared-call fixture:** The user authorized a deterministic provider-neutral test-local fake as REL-01's artifact-consumer seam. `io.github.ole.agentsdk.testsupport.ScriptedAppFunctionSdkClient` remains prohibited because it is a source-project test-support module, and `ApiBoundaryTest` rejects that import from isolated fixture sources. The permitted fake must implement only staged public contracts and pass strict source/build guards; it cannot authorize Android-private authority, reflection, a source dependency, or a privileged-runtime claim. [VERIFIED: user decision] [VERIFIED: codebase grep]

## Environment Availability

| Dependency | Required By | Available | Version / Observation | Fallback |
|------------|-------------|-----------|-----------------------|----------|
| JDK | Gradle/Android tests | ✓ | OpenJDK 21.0.12 detected. [VERIFIED: local environment] | — |
| Android SDK `aapt` | Static APK identity validation | ✓ | Build-tools 37.0.0 detected. [VERIFIED: local environment] | Validator’s SDK lookup. [VERIFIED: codebase grep] |
| `adb` binary | Installed AOSP acceptance | ✓ binary / ✗ usable target | ADB 37.0.1 detected, but sandbox daemon startup was denied; no device evidence was collected. [VERIFIED: local environment] | None; authorized external environment is mandatory. [VERIFIED: user CONTEXT.md] |
| Gradle wrapper | Artifact fixture/full validation | ✗ in sandbox | Wrapper lock under `~/.gradle` was not writable in this sandbox. [VERIFIED: local environment] | Run in the normal authorized developer environment. [ASSUMED] |

**Missing dependencies with no fallback:** authorized Android 16+/AOSP image with the selected product's deployment access. [VERIFIED: user CONTEXT.md]

**Missing dependencies with fallback:** none for AOSP-02. [VERIFIED: user CONTEXT.md]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit + Robolectric API 36 for the staged fixture; shell refusal-contract tests for installed verifier. [VERIFIED: codebase grep] |
| Config file | Module Gradle scripts; no separate test config found. [VERIFIED: codebase grep] |
| Quick run command | `./scripts/test-phase6-validators.sh` (passed during research). [VERIFIED: local execution] |
| Full suite command | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :explorer:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest` [VERIFIED: codebase grep] |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| REL-01 | Staged-only fixture resolves artifacts and exercises migrated public workflow | Robolectric/integration | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe` | ⚠️ Extend existing fixture test. [VERIFIED: codebase grep] |
| AOSP-01 | Generic bundle/allowlist/visibility/ignored-APK/static artifact contracts | shell + unit | `./scripts/validate-phase6-aosp-bundle.sh && ./scripts/test-phase6-validators.sh` | ✅ Existing, needs semantic migration. [VERIFIED: codebase grep] |
| AOSP-02 | Qualified image preflight + manual single Todo invocation + reopened history correlation | machine script + manual UAT | evolved `verify-installed-phase6.sh` with human review file | ⚠️ Existing script is smoke-only and needs refactor; actual pass requires authorized AOSP target. [VERIFIED: codebase grep] |

### Sampling Rate

- **Per task commit:** `./scripts/test-phase6-validators.sh` plus affected module unit test. [VERIFIED: codebase grep]
- **Per wave merge:** full fixture/artifact and Explorer unit test command. [VERIFIED: codebase grep]
- **Phase gate:** qualified AOSP-02 pass report, or a D-12 blocked record if authority is unavailable. [VERIFIED: user CONTEXT.md]

### Wave 0 Gaps

- [ ] Staged API JAR/AAR public-contract fixture using the permitted deterministic provider-neutral test-local fake, with strict source/build guards and no privileged-runtime claim — covers REL-01. [VERIFIED: user decision]
- [ ] Refusal fixtures for Todo metadata/preflight, missing history, mismatched correlation, `count != 1`, and accidental second dispatch — covers AOSP-02. [VERIFIED: user CONTEXT.md]
- [ ] Documentation/readiness test migration from non-blocking smoke-only privileged proof to mandatory Todo acceptance/blocked evidence — covers REL-01/AOSP-02. [VERIFIED: codebase grep] [VERIFIED: user CONTEXT.md]

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | No account/authentication flow is in Phase 26. [VERIFIED: codebase grep] |
| V3 Session Management | no | The interactive-user value identifies installed evidence, not an application session. [VERIFIED: codebase grep] |
| V4 Access Control | yes | `/product/priv-app` placement, the sole `EXECUTE_APP_FUNCTIONS` allowlist entry, and service-scoped package visibility. [VERIFIED: codebase grep] |
| V5 Input Validation | yes | Strict script flag validation, positive polling bounds, full commit format, exact review lines, and exact package/function constants. [VERIFIED: codebase grep] |
| V6 Cryptography | yes | Use existing SHA-256 tooling for evidence integrity; do not create a custom digest implementation. [VERIFIED: codebase grep] |

### Known Threat Patterns for the Stack

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Over-broad package discovery | Information disclosure / elevation | Retain only service-scoped `<queries>` and reject `QUERY_ALL_PACKAGES`. [VERIFIED: codebase grep] |
| Unauthorized cross-package invocation | Elevation of privilege | Restrict `EXECUTE_APP_FUNCTIONS` to Explorer and verify image-time grant before acceptance. [VERIFIED: codebase grep] [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager] |
| Evidence substitution/stale APK | Tampering | Verify package identity, source/staged freshness when output exists, and SHA-256 provenance. [VERIFIED: codebase grep] |
| Sensitive fixture data in durable diagnostics | Information disclosure | Keep phrase/stable ID in human/Todo UI evidence only; persist fixed-redacted SDK terminal diagnostics. [VERIFIED: user CONTEXT.md] |

## Sources

### Primary (MEDIUM confidence)
- [Android AppFunctionManager API documentation](https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager) — cross-package search/execution permission, visibility, enabled-state, and metadata-freshness constraints.
- [Android Debug Bridge documentation](https://developer.android.com/tools/adb) — `adb shell pm` usage.
- [Android dumpsys documentation](https://developer.android.com/tools/dumpsys) — package-state/UID inspection.
- [AOSP build setup documentation](https://source.android.com/docs/setup/build/building) — `envsetup`, `lunch`, and target identity.

### Secondary (HIGH confidence for repository state)
- Current staged fixture, Explorer module, AOSP bundle, validators, README, release matrix, manifests, and Phase 25 boundary tests — direct repository inspection and one successful shell validator run.

### Tertiary (LOW confidence)
- None beyond A1/A2 in the assumptions log.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — no new dependency selection; recommendations reuse inspected repository seams. [VERIFIED: codebase grep]
- Architecture: MEDIUM — official Android constraints plus direct codebase evidence; the former fixture happy-path seam is resolved by the authorized deterministic test-local fake, while privileged runtime proof remains an AOSP-02 environment gate. [VERIFIED: user decision] [CITED: https://developer.android.com/sdk/api_diff/b-dp2/changes/android.app.appfunctions.AppFunctionManager]
- Pitfalls: HIGH — directly constrained by locked user decisions and current verifier/source contracts. [VERIFIED: user CONTEXT.md] [VERIFIED: codebase grep]

**Research date:** 2026-08-06  
**Valid until:** Phase execution begins; recheck Android App Functions/AOSP documentation if the selected branch or build surface changes.
