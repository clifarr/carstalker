# F-Droid submission

This directory holds everything needed for the official F-Droid repository:

- [metadata/com.carstalker.app.yml](metadata/com.carstalker.app.yml) — the recipe to copy into
  [fdroiddata](https://gitlab.com/fdroid/fdroiddata).
- [SUBMISSION.md](SUBMISSION.md) — merge-request title, body, exact steps and eligibility status.
- [VERIFICATION.md](VERIFICATION.md) — dependency, licence, privacy, recipe, test and
  reproducibility evidence.

The authoritative recipe lives in fdroiddata after acceptance; this copy is reviewed with the code
so a change in the build system is visible in the same pull request.

## Current state

| Item | Status |
| --- | --- |
| Recipe (`fdroid lint`, `fdroid scanner`, `fdroid checkupdates`) | Passes locally |
| Fastlane metadata in the build commit | Imported by `fdroid update` |
| Reproducible build of 0.6.3 | Verified by the fdroiddata MR pipeline |
| `fdroid build` and `check apk` | Passed on the MR pipeline |
| Eligibility (6 months of public development) | 2027-05-23, or an accepted exception |
| Merge request | !62284 closed 2026-12-14 (app age; template). Resubmit on/after 2027-05-23. |

## Signing

The recipe uses `Binaries` and `AllowedAPKSigningKeys`, so F-Droid distributes the developer-signed
APK when its rebuild matches the published one. Users can then move between GitHub/Obtainium and
F-Droid without uninstalling.

- Certificate: `CN=CarStalker`, SHA-256
  `52b79a796af078342835368fc5ceda84bec2e2234e90bc3f406651eda681f47e`.
- 0.6.0 and 0.6.1 were not reproducible. 0.6.2 disabled AGP's platform-dependent
  baseline-profile compiler. 0.6.3 also removes the Gradle "Dependencies metadata" signing
  block that the F-Droid binary scanner rejects. 0.6.3 is the submission target.
- If a release fails `apksigcopier compare`, remove its `Binaries` entry. F-Droid then signs it
  with its own key, and switching between channels needs an uninstall; say so in the release
  notes.

## Per-release checklist

- Bump `versionCode`/`versionName` in `app/build.gradle.kts`.
- Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
- Build from a clean checkout: `./gradlew --no-build-cache clean :app:assembleRelease`.
- Tag `vX.Y.Z`, push, and publish the signed APK, AAB and `SHA256SUMS`.
- Verify the published APK:

  ```bash
  apksigcopier compare --unsigned carstalker-vX.Y.Z.apk \
    app/build/outputs/apk/release/app-release-unsigned.apk
  ```

  Exit 0 with no output means the payload matches. Do not publish a `Binaries` entry for a
  release that fails.
- Update `Builds`, `CurrentVersion` and `CurrentVersionCode` in the recipe here and in the
  fdroiddata fork. `AutoUpdateMode: Version` + `UpdateCheckMode: Tags` propose new entries
  automatically; review them.

## Dependencies and anti-features

- No Google Play Services, Firebase, analytics, crash reporting or advertising SDKs.
- `usb-serial-for-android` is fetched from JitPack (MIT, tag `v3.8.1`); the repository is
  restricted to `com.github.mik3y`. JitPack is an allowed trusted Maven source.
- `INTERNET` is used only to reach a Wi-Fi ELM327 adapter on the local network; there is no server
  component.
- No non-free assets, fonts or proprietary data. DTC descriptions come from CC0-licensed data;
  see `THIRD_PARTY_NOTICES.md`.
- Anti-features: none.
