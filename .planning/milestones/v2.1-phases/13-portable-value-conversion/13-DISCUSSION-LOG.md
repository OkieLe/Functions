# Phase 13: Portable Value Conversion - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-30
**Phase:** 13-Portable Value Conversion
**Areas discussed:** portable value semantics, validation diagnostics, bounded result conversion

---

## Portable value semantics

| Option | Description | Selected |
|--------|-------------|----------|
| Preserve omission, null, and value | Request objects represent all three states independently. | ✓ |
| Preserve native number types | `Int`, `Long`, `Float`, and `Double` retain their type identity. | ✓ |
| Distinct byte arrays | Binary data remains a byte-array value, not text encoding. | ✓ |
| Exact numeric schema matching | No implicit numeric widening or narrowing. | ✓ |

**User's choice:** Preserve the stated portable semantics.
**Notes:** Result payload is a top-level object; response objects and lists preserve explicit nulls; object order is normalized and keys are nonblank.

---

## Validation diagnostics

| Option | Description | Selected |
|--------|-------------|----------|
| Pre-dispatch whole-request rejection | Invalid, unsupported, malformed, or over-budget arguments fail before dispatch. | ✓ |
| JSON Pointer paths | Diagnostics identify affected fields using escaped JSON Pointer. | ✓ |
| Stable codes without raw values | Diagnostics expose reason code and structural details but never raw payload values. | ✓ |
| Fixed published limits | Callers can inspect fixed, versioned conversion limits. | ✓ |

**User's choice:** Adopt all stated diagnostic constraints.
**Notes:** UTF-8 bytes measure string and total payload budgets. Non-finite input numbers are rejected.

---

## Bounded result conversion

| Option | Description | Selected |
|--------|-------------|----------|
| Loss-aware subtree markers | Preserve convertible siblings and replace unsupported, schema-mismatched, or over-budget subtrees with explicit loss nodes. | ✓ |
| One terminal budget marker | Stop at the exact offending subtree and add one `LIMIT_EXCEEDED` marker. | ✓ |
| Non-finite result loss | Non-finite platform numbers become explicit loss nodes. | ✓ |

**User's choice:** Adopt all stated result-conversion constraints.
**Notes:** Result schema mismatch is loss-aware rather than a whole-result failure.

---

## the agent's Discretion

- Exact type names, limit values, reason-code vocabulary, serialization form, and Android transport mappings will be resolved through fresh research and planning.

## Deferred Ideas

- Invocation behavior belongs to Phase 14.
- Persistent diagnostic history and payload-capture controls remain later scope.
