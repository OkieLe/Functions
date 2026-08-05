---
phase: 23-private-android-reliability
reviewed: 2026-08-05T16:42:00+08:00
depth: deep
files_reviewed: 2
files_reviewed_list:
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/KotlinLocalDeclarationFixture.kt
findings:
  critical: 1
  warning: 0
  info: 0
  total: 1
status: issues_found
---

# Phase 23: Code Review Report

**Reviewed:** 2026-08-05T16:42:00+08:00
**Depth:** deep
**Files Reviewed:** 2
**Status:** issues_found

## Summary

Plan 23-09 correctly fixes the prior `fun interface` omission and moves local-scope rejection ahead of visibility/FQCN derivation. However, the declaration reader's ASCII-only token and identifier grammar still lets a compiler-valid local declaration with a Unicode identifier disappear from the inventory without an error. The asserted exhaustive source-to-manifest proof therefore remains false.

The focused compiler-backed Android AAR privacy test passed, but it does not exercise this valid Kotlin identifier form.

## Narrative Findings (AI reviewer)

## Critical Issues

### CR-01: Unicode-named local Kotlin classes silently evade the inventory

**File:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt:213,262,320`

**Issue:** `TOKEN` and `isIdentifier()` accept only `[A-Za-z_][A-Za-z0-9_]*`. Kotlin permits Unicode identifiers, so a compiled source such as `fun outer() { class 局部 }` tokenizes as `fun`, `outer`, `{`, `class`, `{`, `}`. At `class`, `readDeclaration()` cannot obtain a name and returns `null`; no unsupported-header check applies, and the reader completes with no type and no error. This is exactly the silent valid-local-declaration escape that Plan 23-09 was intended to close, and it prevents the omitted declaration from reaching either the manifest or the AAR consumer-denial matrix.

**Fix:** Use a Kotlin-aware lexer/PSI for declarations, or at minimum tokenize valid Unicode and escaped Kotlin identifiers and fail closed whenever a `class`/`interface`/`object` header cannot be fully parsed. Add a compiler-backed fixture such as:

```kotlin
fun outer() {
    class 局部
}
```

and assert the reader rejects it at the `class 局部` header with the precise source location. Apply the same identifier handling to package/type-owner FQCN derivation so supported non-local Unicode declarations cannot yield a guessed or partial JVM name.

---

_Reviewed: 2026-08-05T16:42:00+08:00_
_Reviewer: the agent (gsd-code-reviewer)_
_Depth: deep_
