# App Functions Explorer AOSP bundle

This directory is a reusable source bundle for an Android 16 product build. It
defines the Explorer, an optional verification-only provider, and the Explorer's
same-partition privileged-permission allowlist.

The repository's host checks validate bundle consistency only. They do not prove
that a selected product builds, boots, places the modules on `/product`, grants
the restricted permission, exposes indexed metadata, permits scoped package
visibility, or executes an App Function over Binder. Those claims require the
approved clean-image acceptance sequence described below.

## Bundle layout

```text
funcexplorer/
├── Android.bp
├── funcexplorer-product.mk
├── permissions/
│   └── privapp-permissions-funcexplorer.xml
└── prebuilt/
    ├── AppFunctionsExplorer-unsigned.apk
    └── AppFunctionsExplorerSmokeProvider-unsigned.apk
```

The APKs under `prebuilt/` are generated, ignored build outputs. Do not commit
them. `Android.bp` imports the unsigned inputs and delegates signing to Soong.

## 1. Stage current unsigned APKs

From the application repository root, run:

```bash
./gradlew :explorer:stageAospPrebuilts
./scripts/validate-phase6-aosp-bundle.sh
./scripts/test-phase6-validators.sh
```

The staging task assembles both release variants, rejects missing or signed
inputs, removes stale generated APKs from the prebuilt directory, and writes
exactly these stable names:

- `prebuilt/AppFunctionsExplorer-unsigned.apk`
- `prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk`

The host validator checks package identities, unsigned input state, Soong and
allowlist policy, stable filenames, source boundaries, and Git ignore state. A
passing host validator is not installed-product evidence.

## 2. Copy one bundle into an AOSP tree

After initializing the selected Android 16 source tree, copy the directory as
one unit:

```bash
cp -R <application-repository-root>/aosp/packages/apps/funcexplorer \
  "$ANDROID_BUILD_TOP/packages/apps/"
```

The resulting AOSP path must be:

```text
packages/apps/funcexplorer
```

Do not copy individual files to different partitions or rewrite their relative
paths. The APK imports and permission XML deliberately share the
`product_specific: true` contract.

## 3. Inherit one product fragment

Add one inherit statement to the selected product makefile:

```make
$(call inherit-product, packages/apps/funcexplorer/funcexplorer-product.mk)
```

The fragment includes these three Soong modules:

- `AppFunctionsExplorer`
- `AppFunctionsExplorerSmokeProvider`
- `privapp-permissions-funcexplorer.xml`

`AppFunctionsExplorerSmokeProvider` is a verification-only fixture. It exposes
one harmless, zero-argument function with a bounded deterministic result.
Developer images use it for independent cross-package smoke evidence. Production
owners must explicitly decide whether to retain that module; removing it also
removes the Phase 6 smoke target and requires an approved replacement acceptance
strategy.

## 4. Build the selected product

Use the branch revision and lunch target approved for the clean-image record:

```bash
source build/envsetup.sh
lunch "<approved-lunch-target>"
m AppFunctionsExplorer \
  AppFunctionsExplorerSmokeProvider \
  privapp-permissions-funcexplorer.xml
m
```

The full product build, not the module-only command, is the image-integration
gate. On a conventional Soong product image the modules are expected in these
partition locations:

```text
/product/priv-app/AppFunctionsExplorer/AppFunctionsExplorer.apk
/product/app/AppFunctionsExplorerSmokeProvider/AppFunctionsExplorerSmokeProvider.apk
/product/etc/permissions/privapp-permissions-funcexplorer.xml
```

The selected branch remains authoritative for the exact generated paths. Record
and verify the paths from the built and booted image; do not treat the examples
above as proof that a product emitted them.

## 5. Signing and privileged authorization policy

Both APK imports use:

```bp
certificate: "platform",
product_specific: true,
```

Only the Explorer import is privileged. The permission XML is installed on the
same `/product` partition and grants exactly:

```text
android.permission.EXECUTE_APP_FUNCTIONS
```

to exactly:

```text
io.github.ole.funcexplorer
```

The platform certificate is the generic developer-image policy for these
unsigned inputs. It is not a production signing recommendation. Before shipping,
the product owner must substitute the organization's approved signing policy,
confirm the restricted-permission eligibility model, and re-run the complete
clean-image acceptance sequence. Do not mark the imports as presigned while a
Soong certificate is configured.

## 6. Package visibility policy

The Explorer manifest declares only a scoped query for applications exposing the
App Function service action. The bundle does not enable broad package
enumeration. If scoped visibility is insufficient on the selected product, the
Explorer must remain blocked and report its diagnostics.

Any broader visibility mechanism is a separate product-owner security decision.
It must be reviewed and integrated outside this reusable bundle; it is never an
automatic fallback.

## 7. Deploy, boot, and create clean-image evidence

There is no product-neutral image deployment command. The acceptance authority
must record and run the selected product's exact documented deployment and boot
command, then use:

```bash
adb wait-for-device
adb shell getprop sys.boot_completed
adb shell getprop ro.build.fingerprint
adb shell am get-current-user
adb shell service check app_function
adb shell pm path io.github.ole.funcexplorer
adb shell pm path io.github.ole.funcexplorer.smokeprovider
adb shell pm check-permission \
  android.permission.EXECUTE_APP_FUNCTIONS \
  io.github.ole.funcexplorer
adb shell cmd app_function list-app-functions
```

The record is incomplete unless it contains all of the following:

- exact Android 16 branch and immutable revision;
- exact lunch target and the product's deployment/boot command;
- intended interactive user and the actual current user;
- App Functions flag configuration and system-service state;
- build fingerprint and application-repository source commit;
- SHA-256 values for both APKs, `Android.bp`, the product fragment, and the
  permission XML;
- actual `/product` paths for both packages and the permission XML;
- the Explorer permission result;
- scoped package-visibility evidence;
- the exact indexed provider package and function metadata;
- readiness-dashboard review evidence;
- one explicit human authorization, one dispatch, the expected bounded result,
  duplicate-dispatch refusal, and proof that a fresh review is required.

Create the exact human review file required by
`scripts/verify-installed-phase6.sh`, then run the verifier from the application
repository root with values approved for that product:

```bash
./scripts/verify-installed-phase6.sh \
  --branch-revision "<approved-android-16-revision>" \
  --lunch-target "<approved-lunch-target>" \
  --interactive-user "<approved-user-id>" \
  --source-commit "<full-40-character-source-commit>" \
  --explorer-apk "<path-to-built-explorer-apk>" \
  --provider-apk "<path-to-built-provider-apk>" \
  --bundle-root "aosp/packages/apps/funcexplorer" \
  --poll-interval-seconds "<approved-positive-interval>" \
  --max-attempts "<approved-positive-attempt-count>" \
  --review-evidence "<path-to-human-review-evidence>" \
  --report "<path-to-installed-verification-report>"
```

The verifier requires exactly one connected Android 16 target and publishes its
report only after every machine gate and exact human-produced review line passes.
It does not drive or bypass the Explorer authorization UI.

## Evidence authority

Use each layer only for the claims it can support:

| Evidence | What it establishes | What it does not establish |
|---|---|---|
| Gradle staging | Current unsigned release outputs were copied to stable generated names | AOSP parsing, image placement, signing, or runtime behavior |
| Host bundle validator | Repository bundle, package, signing-input, allowlist, and Git contracts agree | Product viability, boot permission grant, visibility, indexing, or Binder execution |
| Module build | The selected branch can parse and build the named modules | Full product inclusion or a clean boot |
| Full image plus installed verifier | Evidence bound to the recorded branch, target, user, fingerprint, commit, hashes, and human review | Portability to a different product or production signing policy |

Product authority selection and final installed acceptance remain separate,
mandatory gates. This reusable bundle must not be used to infer facts about an
unselected or untested product.
