---
status: complete
quick_id: 260728-elh
---

# Summary

Converted the requested Explorer text actions to accessible Material icon buttons:

- Readiness refresh and readiness-card copy.
- Catalog refresh, empty-state refresh, and expand/collapse controls.
- Function detail and function form back navigation.
- Invocation history clear action.

Preserved existing callbacks and test tags, added the Material extended-icons dependency, and supplied explicit accessibility descriptions for each icon-only action.

Verification: focused UI tests and the full `:explorer:testDebugUnitTest` suite passed.

