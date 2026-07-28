# VERI-04 Clean AOSP Integration Evidence

VERI-04 is satisfied by the authoritative Phase 6 installed report:
`.planning/phases/06-authorized-explorer-foundation/06-INSTALLED-REPORT.md`.

That report records:

- Android 16 AOSP branch revision and manifest SHA-256;
- `sdk_phone64_arm64-bp4a-userdebug` lunch target;
- clean-image installed Explorer and smoke-provider paths under `/product`;
- granted `android.permission.EXECUTE_APP_FUNCTIONS`;
- scoped package visibility and App Functions service availability;
- indexed provider metadata;
- one authorized cross-package smoke dispatch with the expected marker;
- duplicate-dispatch refusal and fresh-review enforcement.

This is clean-image smoke integration evidence for the generic Explorer bundle. Todo-specific installed correlation is covered separately by Phase 11.
