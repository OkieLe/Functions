# App Functions Explorer AOSP bundle

This package-owned directory is a reusable Android 16+ product component. It
installs Explorer as a `/product/priv-app`, installs a non-privileged smoke
provider as generic platform preflight support, and installs Explorer's
same-partition privileged-permission allowlist. It intentionally does not bundle
an application-specific acceptance provider.

Host checks establish repository consistency only. They do not prove a selected
image builds or boots, product placement, permission grants, package visibility,
metadata indexing, or Binder execution. Installed acceptance remains a separate
authorized-image operator activity.

## Bundle layout and generated inputs

```text
funcexplorer/
├── Android.bp
├── funcexplorer-product.mk
├── permissions/privapp-permissions-funcexplorer.xml
└── prebuilt/
    ├── AppFunctionsExplorer-unsigned.apk
    └── AppFunctionsExplorerSmokeProvider-unsigned.apk
```

The APKs in `prebuilt/` are generated, ignored inputs. Never commit them.
`Android.bp` imports the unsigned APKs with `certificate: "platform"`, so Soong
signs them for the selected image. Stage fresh inputs from this repository with:

```bash
./gradlew :explorer:stageAospPrebuilts
./scripts/validate-phase6-aosp-bundle.sh
./scripts/test-phase6-validators.sh
```

The validator checks package identity, unsigned state, Git ignore policy, and—if
the corresponding release output is present—that the staged file still matches
it. It prints SHA-256 values for staged inputs and bundle policy files; retain
those values with later acceptance evidence. A passing host check is never final
product acceptance.

## Generic AOSP integration

Copy this directory as one unit into `packages/apps/funcexplorer` of the
authorized Android source tree. Inherit the package-owned fragment from the
selected product configuration:

```make
$(call inherit-product, packages/apps/funcexplorer/funcexplorer-product.mk)
```

The fragment contains exactly these generic modules:

- `AppFunctionsExplorer`
- `AppFunctionsExplorerSmokeProvider`
- `privapp-permissions-funcexplorer.xml`

It deliberately does not select a device, product, checkout location, or
application-specific provider. The authorized-image operator supplies the
branch-specific build, deployment, and boot procedure, then records those exact
commands and identities with the acceptance result.

## Privileged boundary and platform preflight

Explorer imports as a platform-signed `/product/priv-app`. It is the only
privileged module and the allowlist grants only
`android.permission.EXECUTE_APP_FUNCTIONS` to
`io.github.ole.funcexplorer`. Explorer retains the scoped query for the App
Function service action; the bundle never enables `QUERY_ALL_PACKAGES` or another
broad package-enumeration fallback.

`AppFunctionsExplorerSmokeProvider` is generic platform preflight only. It is
installed on `/product` but is not privileged and must not be treated as final
provider acceptance. Use it only to establish that the product can expose and
discover a harmless App Function before the separate acceptance procedure.

After the image boots, preflight the installed Explorer, allowlist, and smoke
provider with the selected product's documented tooling. Record the actual
`/product` paths, Explorer permission result, scoped visibility observation, and
smoke metadata result. These observations establish platform readiness, not
application acceptance.

## Separate Todo acceptance

Only after the generic product preflight passes, manually install the shipped
Todo APK on the booted image. This is a recorded post-boot action, not a product
fragment dependency. Confirm the exact installed package
`io.github.ole.todo` and its indexed App Function metadata before opening
Explorer. The review then follows the acceptance procedure: record a unique
fixture phrase, inspect the immutable approval snapshot, authorize exactly one
`searchTodos` dispatch, verify the returned Todo and visible Todo row correlate,
and relaunch Explorer to match the terminal SDK history correlation.

The Todo package, its metadata, the human review file, and the one-dispatch
journey belong to final acceptance evidence. First run the host bundle validator,
then copy the Phase 26 review-evidence template to
`26-04-AOSP-REVIEW-EVIDENCE.md`, complete every field, and run the hardened
installed verifier with the actual staged Explorer and smoke APKs, shipped Todo
APK, matching `--bundle-root`, `--review-evidence` path, and
`--report .planning/phases/26-release-privileged-acceptance/26-04-AOSP-ACCEPTANCE.md`.
The machine report retains only the review file path/SHA-256 and role/policy
paths and SHA-256 values; it must never contain the fixture phrase or opaque Todo
ID. `26-AOSP-ACCEPTANCE.md` and `26-AOSP-REVIEW-EVIDENCE.md` are immutable
historical records and must not be overwritten. These records never change the
reusable bundle's product contents or authorization policy.

## Evidence boundaries

## Trusted build/image handoff (26-05)

REL-01 remains an artifact-only consumer check. It does not establish the identity
of a booted target. The generic product bundle also remains Explorer plus its
non-privileged smoke provider; it does not add Todo or broaden Explorer's authority.

For the fresh authorized-image record, the only permitted output paths are:

- `.planning/phases/26-release-privileged-acceptance/26-05-AOSP-ACCEPTANCE.md`
- `.planning/phases/26-release-privileged-acceptance/26-05-AOSP-REVIEW-EVIDENCE.md`
- `.planning/phases/26-release-privileged-acceptance/26-05-AOSP-BUILD-IMAGE-MANIFEST.md`

The authorized build/release system, not the reviewer, emits the manifest from its
exact staged unsigned inputs and platform-signed product outputs. Copy that produced
file unchanged to the third path and obtain its SHA-256 independently from the
trusted build/release record. Editing the file or calculating a replacement digest
locally does not establish trust. An operator attestation is supplementary narrative,
never a substitute for this manifest/digest chain.

Hash each installed APK by binary-safe `adb exec-out`, then `adb pull`, then a
validated device-side hash fallback. The target Explorer and smoke hashes must equal
the manifest's signed-output hashes; the target Todo hash must equal the shipped Todo
APK. Run the verifier once with the exact staged inputs, manifest, independent digest,
and the three canonical paths, including `--build-image-manifest` and
`--trusted-build-manifest-sha256`.

The first approved `searchTodos` journey remains the completed 26-04 record. A
26-05 identity-verifier run is evidence-only: it must not dispatch, retry, replay, or
request another approval. The fresh human-controlled review file must retain the
journey facts and exactly these source bindings for current bytes: the canonical
26-04 acceptance/report paths and both SHA-256 values. The verifier recomputes those
hashes and requires the source report's lunch target and fingerprint to match both the
trusted manifest and selected target. Any unavailable manifest/digest/target hash or
source binding/identity fact produces a retained 26-05 BLOCKED report under D-12.

Residual verification debt: current canonical 26-04 source bytes are recomputed, but
their hashes are not independently pinned in the trusted build/release manifest. Keep
this user-recorded limitation visible to final verification; do not fabricate an
immutable source-evidence anchor to clear it.

Preserve the following with the authorized-image report:

- source revision, selected product identity, boot/deployment command, user, and
  build fingerprint;
- SHA-256 values printed by the host validator for staged APKs and AOSP policy
  files, plus any available release-output comparison result;
- actual Explorer, smoke, and permission-XML product paths; Explorer's restricted
  permission result; scoped visibility and metadata-preflight observations; and
- the separate Todo installation/preflight record and human one-dispatch review.

The platform certificate is a developer-image input policy, not a production
signing recommendation. Product owners must apply their approved signing and
restricted-permission policy and repeat the full authorized-image acceptance
before release.
