# Phase 6: Authorized Explorer Foundation - Context

**Gathered:** 2026-07-23
**Status:** Ready for planning

<domain>
## Phase Boundary

Phase 6 delivers an independently buildable App Functions Explorer shell, a reusable generic-AOSP 16 integration bundle that authorizes it as a privileged caller, an always-visible readiness dashboard, and one safe cross-package discovery/execution smoke path. It establishes that the Android 16/API 36 platform boundary works before later phases add the provider-neutral catalog, metadata-driven forms, general invocation flow, durable history, or Functions Todo acceptance coverage.

</domain>

<decisions>
## Implementation Decisions

### App Identity and Module Boundary
- **D-01:** The launcher and app-bar name is **App Functions Explorer**.
- **D-02:** The application ID and package namespace is **`io.github.ole.funcexplorer`**.
- **D-03:** The independent Gradle application module is named **`:explorer`** and must not depend on the existing `:app` provider module.
- **D-04:** The Explorer has a distinct developer-tool identity with its own icon and color accent while following the repository's established Material conventions.

### AOSP Bundle Format
- **D-05:** Platform developers consume one drop-in bundle and inherit one supplied product make fragment; a branch-sensitive Git patch series is not the primary delivery path.
- **D-06:** The bundle lives at **`aosp/packages/apps/funcexplorer/`**.
- **D-07:** A dedicated Gradle task builds an unsigned release APK and stages it into the bundle's expected `prebuilt/` path. The staged APK is generated and remains untracked.
- **D-08:** Both the privileged APK and its permission allowlist target **`/product`** and use the same-partition integration contract.

### Visibility and Authorization Policy
- **D-09:** The default manifest uses a scoped package-visibility query for packages exposing `android.app.appfunctions.AppFunctionService`; it does not request `QUERY_ALL_PACKAGES`.
- **D-10:** If scoped visibility is insufficient on a product, the Explorer fails closed with actionable diagnostics. Broader visibility requires an explicit product-owner policy decision and is never enabled automatically.
- **D-11:** For generic AOSP developer images, the staged release APK is unsigned and `android_app_import` uses the AOSP platform certificate. Production product owners must substitute their approved signing policy.
- **D-12:** Missing App Functions support, execution permission, or package visibility produces a launchable blocked diagnostics state. No discovery or execution route is exposed until prerequisites pass.

### Diagnostics and Smoke Path
- **D-13:** The Phase 6 landing screen is an always-visible readiness dashboard rather than a hidden or failure-only diagnostic surface.
- **D-14:** Diagnostic cards expose exact, copyable evidence: package identity, App Functions support, permission name and grant state, package-query result, API/build identity, and actionable remediation.
- **D-15:** Cross-package smoke proof uses a dedicated verification-only provider with a harmless zero-argument App Function and deterministic result. It must not depend on Functions Todo.
- **D-16:** Running the smoke function requires a fixed review of target, function, and expected harmless behavior followed by one explicit authorization for one call. The dashboard reports stage-by-stage discovery, readiness, dispatch, and result pass/fail.

### Execution Sequencing Override
- **D-17:** Host-side Explorer, fixture-provider, validator, and reusable AOSP-bundle implementation may execute before a concrete AOSP product is selected. Product-specific acceptance-authority selection remains mandatory before the clean-image installed gate, and Phase 6 cannot be marked complete until that gate passes. No product facts may be invented or treated as proven by host tests.

### the agent's Discretion
- Exact Explorer icon artwork, accent color, typography details, and diagnostic-card composition within the distinct developer-tool identity.
- Internal class/package structure and gateway seams, provided preview App Functions APIs remain isolated from presentation code.
- Exact Soong module names, product fragment filename, staged APK filename, and verification-only provider identifiers, provided the locked paths and package identity remain stable.
- The precise copy format and copy affordance used for diagnostic evidence.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone and Phase Contract
- `.planning/PROJECT.md` — Defines v2.0's core value, system-image authorization boundary, Explorer independence, and milestone-wide safety constraints.
- `.planning/REQUIREMENTS.md` — AOSP-01 through AOSP-04 are the committed Phase 6 requirements; later discovery, form, execution, and history requirements are outside this phase.
- `.planning/ROADMAP.md` — Defines the Phase 6 goal, dependency on Phase 05.1, success criteria, and the boundary with Phases 7–11.

### Research Decisions
- `.planning/research/SUMMARY.md` — Reconciles the API 36 versus API 37 surface, recommends the AndroidX alpha10 gateway, and defines the privileged prebuilt integration and early proof strategy.
- `.planning/research/STACK.md` — Provides the verified toolchain, exact Android 16 permission model, package-visibility strategy, and Soong/product integration primitives.
- `.planning/research/PITFALLS.md` — Defines fail-closed authorization, same-partition allowlisting, API-level leakage, package visibility, signing, and installed-proof failure modes.

No external product-specific spec or ADR is locked for this generic integration.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `gradle/libs.versions.toml`: Shared Android, Kotlin, Compose, Lifecycle, coroutines, testing, and AppFunctions alpha10 versions can support the new module without duplicating version declarations.
- `build.gradle.kts`: Root plugin aliases are already declared with `apply false`, allowing `:explorer` to use the established Android application and Compose compiler plugins.
- `app/build.gradle.kts`: Provides the validated compile SDK 37, min/target SDK 36, JDK 17, Compose, packaging, and test configuration baseline.
- `app/src/main/AndroidManifest.xml`: The provider's `android.app.appfunctions.AppFunctionService` intent filter is the concrete component shape that the Explorer's scoped `<queries>` declaration must match.

### Established Patterns
- The repository currently has one Gradle application module declared in `settings.gradle.kts`; Phase 6 adds `include(":explorer")` while preserving `:app` as an independent provider.
- Dependencies are centralized through the version catalog rather than hard-coded per module.
- The existing provider uses a small `Application`-owned dependency graph instead of a DI framework; the Explorer may follow the same lightweight construction style.
- Installed Android 16 behavior, not host-only tests, is the authority for App Functions integration claims.

### Integration Points
- `settings.gradle.kts` and root build configuration add the independent Explorer module.
- `explorer/build.gradle.kts` owns the staging task that places the unsigned release APK under `aosp/packages/apps/funcexplorer/prebuilt/`.
- `explorer/src/main/AndroidManifest.xml` requests the Android 16 execution permission and declares the scoped App Function service query.
- `aosp/packages/apps/funcexplorer/` owns `Android.bp`, the `/product` privileged-permission XML, the reusable product make fragment, staged-prebuilt expectations, and integration documentation.
- Verification-only smoke-provider source and product inclusion must remain outside production Explorer behavior and must not introduce a dependency on Functions Todo.

</code_context>

<specifics>
## Specific Ideas

- The readiness dashboard should function as a human-readable gate: each prerequisite is independently visible rather than collapsed into a generic Ready/Not Ready status.
- The smoke result should be deterministic enough that the dashboard can show which stage failed without relying on logcat interpretation.
- Integration should feel like copying one AOSP package directory and inheriting one product fragment, after staging the current Explorer release APK.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within the Phase 6 scope. Catalog browsing belongs to Phase 7, schema-driven inputs to Phase 8, general confirmation/execution to Phase 9, durable history to Phase 10, and Functions Todo interoperability proof to Phase 11.

</deferred>

---

*Phase: 06-authorized-explorer-foundation*
*Context gathered: 2026-07-23*
