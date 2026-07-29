# Phase 6: Authorized Explorer Foundation - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-23
**Phase:** 06-authorized-explorer-foundation
**Areas discussed:** App identity and module boundary, AOSP bundle format, Visibility and authorization policy, Diagnostics and smoke path

---

## App Identity and Module Boundary

| Decision | Options Considered | Selected |
|----------|--------------------|----------|
| User-facing name | App Functions Explorer; Functions Explorer; App Functions Inspector; freeform | App Functions Explorer |
| Package identity | `io.github.ole.appfunctionsexplorer`; `com.android.appfunctionsexplorer`; product-configurable ID; freeform | `io.github.ole.funcexplorer` |
| Gradle module | `:explorer`; `:func-explorer`; standalone nested build; freeform | `:explorer` |
| Visual relationship | Distinct developer tool; sibling of Functions Todo; minimal AOSP utility; freeform | Distinct developer-tool identity |

**User's choices:** Use the milestone name in the UI, the explicit `io.github.ole.funcexplorer` package, and a concise independent `:explorer` module. Give the Explorer its own icon and accent while retaining repository Material conventions.

---

## AOSP Bundle Format

| Decision | Options Considered | Selected |
|----------|--------------------|----------|
| Consumption model | Drop-in bundle plus product include; Git patch series; manual guide; both bundle and patch | Drop-in bundle plus product include |
| Repository path | `aosp/app-functions-explorer/`; `aosp/funcexplorer/`; `explorer/aosp/`; freeform | `aosp/packages/apps/funcexplorer/` |
| APK handoff | Gradle staging task; committed APK; Soong source build; freeform | Gradle staging task; APK untracked |
| System partition | `/product`; `/system_ext`; both variants; freeform | `/product` |

**User's choices:** A platform developer copies one package directory into AOSP and inherits one supplied product fragment. A dedicated Gradle task stages an unsigned release APK into its expected prebuilt location. The privileged app and allowlist share the product partition.

---

## Visibility and Authorization Policy

| Decision | Options Considered | Selected |
|----------|--------------------|----------|
| Default package visibility | Scoped App Function service query; `QUERY_ALL_PACKAGES`; explicit provider list; freeform | Scoped service query |
| Insufficient scoped visibility | Fail closed; optional broad variant; broaden automatically; freeform | Fail closed with diagnostics |
| Generic image signing | Soong platform certificate; Gradle-presigned APK; unspecified; freeform | Soong platform certificate |
| Missing prerequisite behavior | Blocked diagnostics screen; exit dialog; degraded metadata-only mode; freeform | Blocked diagnostics screen |

**User's choices:** Request only provider-relevant visibility by default and never broaden it automatically. Product owners must deliberately approve any wider policy. Generic developer images use Soong platform signing, while production products replace that policy. Missing support, permission, or visibility remains launchable for diagnosis but exposes no discovery or execution route.

---

## Diagnostics and Smoke Path

| Decision | Options Considered | Selected |
|----------|--------------------|----------|
| Healthy landing state | Readiness dashboard; compact summary; failure-only diagnostics; freeform | Readiness dashboard |
| Evidence detail | Exact copyable evidence; human summary only; raw dump style; freeform | Exact copyable evidence |
| Smoke provider | Dedicated test-only provider; Functions Todo; product-configured provider; freeform | Dedicated test-only provider |
| Smoke trigger | Fixed review then run; direct run button; automatic launch call; instrumentation only; freeform | Fixed review then run |

**User's choices:** Keep readiness visible even when healthy. Each card exposes exact technical evidence and remediation. A verification-only provider supplies a harmless deterministic zero-argument call. The Explorer shows a fixed review and requires one explicit authorization before one smoke dispatch, then reports each stage.

---

## the agent's Discretion

- Exact icon artwork, accent color, and diagnostic-card composition.
- Internal Explorer package/class structure and preview-API gateway design.
- Soong module filenames and smoke-provider identifiers within the locked integration paths and boundaries.
- Exact copy affordance and formatting for diagnostic evidence.

## Deferred Ideas

None. Later roadmap phases already own the provider-neutral catalog, schema-driven forms, general invocation flow, durable history, and Functions Todo interoperability proof.
