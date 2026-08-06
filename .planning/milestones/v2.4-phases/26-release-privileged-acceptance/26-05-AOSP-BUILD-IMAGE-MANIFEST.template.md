# Phase 26 trusted build/image manifest

The authorized build or release pipeline emits this file from its build outputs.
It is not reviewer-authored evidence. Copy its unchanged completed form to
`26-05-AOSP-BUILD-IMAGE-MANIFEST.md`; obtain its SHA-256 separately from the
trusted build/release record. Do not add Todo review values to this manifest.

```text
Manifest schema version: 1
Authorized build/source revision: <authorized immutable revision>
Lunch target: <exact lunch target>
Build-image identifier: <authorized image identifier>
Target fingerprint: <exact booted fingerprint>
Staged unsigned Explorer SHA-256: <64 lowercase hex>
Staged unsigned smoke SHA-256: <64 lowercase hex>
Platform-signed Explorer output path: <product APK path>
Platform-signed Explorer output SHA-256: <64 lowercase hex>
Platform-signed smoke output path: <product APK path>
Platform-signed smoke output SHA-256: <64 lowercase hex>
```

Each label appears exactly once. The staged hashes identify the current unsigned
Explorer and smoke inputs; the signed-output fields identify the platform-signed APKs
placed in the image. The independent trusted digest is passed to the verifier with
`--trusted-build-manifest-sha256`; an in-document digest or operator attestation is
not a trust anchor.
