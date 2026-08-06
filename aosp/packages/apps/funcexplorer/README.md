# App Functions Explorer AOSP bundle

This package-owned directory is a reusable Android 16+ product component. It
installs Explorer as a `/product/priv-app`, installs a non-privileged smoke
provider as generic platform preflight support, and installs Explorer's
same-partition privileged-permission allowlist. It intentionally does not bundle
an application-specific acceptance provider.

`scripts/validate-phase6-aosp-bundle.sh` provides static repository consistency
validation for this reusable generic bundle only. It establishes neither an
installed target identity nor a runtime invocation or dispatch result.
This host-only closeout requires and claims no trusted build/image manifest,
independent digest, target APK hash, ADB activity, acceptance report, or human
review.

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
```

The validator checks checked-in bundle layout, package identity, unsigned state,
Git ignore policy, and generic product policy. It can print SHA-256 values as
ordinary console output, but those values are not acceptance material. A passing
host check does not establish target acceptance.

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
application-specific provider.

## Privileged boundary and platform preflight

Explorer imports as a platform-signed `/product/priv-app`. It is the only
privileged module and the allowlist grants only
`android.permission.EXECUTE_APP_FUNCTIONS` to
`io.github.ole.funcexplorer`. Explorer retains the scoped query for the App
Function service action; the bundle never enables `QUERY_ALL_PACKAGES` or another
broad package-enumeration fallback.

`AppFunctionsExplorerSmokeProvider` is generic platform preflight support. It
is installed on `/product` but is not privileged and must not be treated as a
Todo provider or as evidence of final provider acceptance.

## Closeout boundary

The generic product bundle remains Explorer plus its non-privileged smoke
provider; it does not add Todo or broaden Explorer's authority. This closeout
does not create, copy, validate, retain, or otherwise consume a manifest,
digest, target hash, device result, acceptance report, or review record.
Historical Phase 26 records remain untouched and outside the validator's scope.

The platform certificate is a developer-image input policy, not a production
signing recommendation. Product owners remain responsible for their approved
signing and restricted-permission policy.
