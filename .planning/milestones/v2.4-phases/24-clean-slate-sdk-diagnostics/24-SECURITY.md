---
phase: 24
slug: clean-slate-sdk-diagnostics
status: verified
threats_open: 0
asvs_level: 1
created: 2026-08-05
---

# Phase 24 — Security

## Trust Boundaries

| Boundary | Description | Data Crossing |
|----------|-------------|---------------|
| Invocation outcome to diagnostic Room entity | Private invocation facts become durable diagnostics. | Redacted allowlisted summary only. |
| Public history query to stored page/cursor | Host-controlled selectors/cursors address namespace-scoped records. | Normalized selector and HMAC-bound cursor. |
| Retired files to new SDK store | Legacy SDK/Explorer databases are untrusted historical inputs. | No read, import, migration, cleanup, or dual-write. |
| Todo database to SDK diagnostic lifecycle | App-owned Todo state coexists with SDK-local files. | Independent private database files. |

## Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation | Status |
|-----------|----------|-----------|----------|-------------|------------|--------|
| T-24-01 | I | Diagnostic entity mapping | high | mitigate | Write-time fixed allowlist and bounded message; redaction tests passed. | closed |
| T-24-02 | T/I | DiagnosticCursorCodec | high | mitigate | HMAC query/namespace binding and typed invalid-cursor behavior; storage tests passed. | closed |
| T-24-03 | T/I | Diagnostic store identity | high | mitigate | Distinct v1 filename and bare Room builder; API 36 ignored-file/reopen test passed. | closed |
| T-24-04 | D | DiagnosticController | medium | mitigate | Fail-open observation and unavailable-history semantics preserved. | closed |
| T-24-05 | E | Isolated artifact consumer | high | mitigate | Staged AAR probe restricts usage to public SDK APIs. | closed |
| T-24-06 | T/I | Todo database isolation | high | mitigate | API 36 Todo isolation test and confirmed UAT preserve Todo state. | closed |
| T-24-07 | T/I | Explorer history boundary | high | mitigate | Explorer production history was untouched; only ignored-file inputs are used. | closed |

## Accepted Risks Log

No accepted risks.

## Security Audit Trail

| Audit Date | Threats Total | Closed | Open | Run By |
|------------|---------------|--------|------|--------|
| 2026-08-05 | 7 | 7 | 0 | GSD L1 verification |

## Sign-Off

- [x] All threats have a disposition.
- [x] Accepted risks documented.
- [x] `threats_open: 0` confirmed.
- [x] `status: verified` set in frontmatter.

**Approval:** verified 2026-08-05
