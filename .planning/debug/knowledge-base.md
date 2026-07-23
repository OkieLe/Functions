---
status: resolved
updated: 2026-07-23
---

# GSD Debug Knowledge Base

Resolved debug sessions. Used by `gsd-debugger` to surface known-pattern hypotheses at the start of new investigations.

---

## completed-header-alignment — Material TextButton inset misaligned the Completed label
- **Date:** 2026-07-21
- **Error patterns:** Completed header, alignment, TextButton padding, 12dp inset
- **Root cause:** Material 3 TextButton applied default 12dp start content padding while ordinary section headers were direct Text children.
- **Fix:** Set zero internal content padding on the existing full-row TextButton and add separate unmerged-label and merged-action geometry assertions.
- **Files changed:** app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt, app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt
---
