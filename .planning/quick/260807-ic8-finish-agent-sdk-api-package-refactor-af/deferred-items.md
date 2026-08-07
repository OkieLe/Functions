# Deferred Items

- `ReleaseReadinessDocumentationTest#privilegedAospEvidenceIsExplicitlyDeferredAndNeverPromotedByLocalEvidence` expects every privileged-AOSP release-matrix entry to be `unrun`, but `docs/sdk-release-evidence.md` intentionally records historical AOSP-02 acceptance as `passed`. This is outside the approved `api.model` package refactor.
