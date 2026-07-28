# VERI-05 Installed Evidence Binding

Captured read-only from `emulator-5554` on 2026-07-28.

| Evidence | Value |
|---|---|
| Source lineage | Explorer production sources unchanged from commit `6c0602c` through current tree |
| Build fingerprint | `Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys` |
| Explorer package | `io.github.ole.funcexplorer` |
| Explorer APK SHA-256 | `fdc22922a996b7556119d7faeaffc7a019d5ae9b96dfb040a6a8982f6669e5a6` |
| Todo package | `io.github.ole.todo` |
| Todo APK SHA-256 | `616f8aa10bb5085d357df794320b04cedd7a37f35705bd7f6ec1ed5ef1757b4b` |
| `aosp/.../Android.bp` SHA-256 | `027121b9fbd7c89d8f27bdd34a881b9d8efc14707d3953bd32e2083e17941291` |
| Product fragment SHA-256 | `191ee2678afe05c5b3bf05e5003431c1b31108e538e0c064610398d2a42c5e42` |
| Permission allowlist SHA-256 | `f4786b70dae112ad22c75d0b25ede2284705b4fa6d3bc3e8a34a0b999108f69f` |

This binds the installed Explorer/Todo artifacts and repository integration assets to one device fingerprint. It does not by itself prove a fresh clean AOSP rebuild; that remains VERI-04.
