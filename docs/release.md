# Releasing CarStalker

## Versioning

- `versionCode` must increase for every release.
- `versionName` is semantic. Beta tags use `vX.Y.Z-betaN` (for example `v0.3.0-beta1`).
- `RELEASE_CHANNEL` is `beta` in `app/build.gradle.kts`; change it to `stable` when the beta ends.

## Before tagging

```bash
./gradlew :core:test :app:testDebugUnitTest :app:lintRelease
./gradlew :app:assembleRelease :app:bundleRelease
# With an emulator or device attached:
./gradlew :app:connectedDebugAndroidTest
```

- CI also runs the instrumented smoke tests on an API 35 emulator for every push and pull request.

- Install the release APK on a device or emulator.
- Test demo mode and, if possible, a real adapter.
- Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
- Add the release to [CHANGELOG.md](../CHANGELOG.md).
- Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` for the store listing.
- Update the beta notes in [store-listing.md](store-listing.md) if needed.
- Commit and push.

## GitHub Actions secrets

The release workflow signs the APK and AAB with the upload key. Add these repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Base64 of the release keystore. On macOS: `base64 -i ~/.carstalker/carstalker-release.jks \| pbcopy` |
| `STORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

Never commit the keystore or `keystore.properties`. The workflow writes `keystore.properties` from the secrets, builds, and deletes it afterward.

The **Release APK** workflow is disabled until the secrets are configured. After adding them, enable it with:

```bash
gh workflow enable "Release APK" --repo clifarr/carstalker
```

## Release

> The first release can be created manually with `gh release create` before the signing secrets are configured. Subsequent releases use the workflow below.

1. Tag and push:

   ```bash
   git tag v0.3.0-beta1
   git push origin v0.3.0-beta1
   ```

2. The **Release APK** workflow runs tests and lint, builds the signed APK and AAB, generates `SHA256SUMS`, and creates a GitHub Release with all three files. Keep release assets immutable: publish a new patch release instead of replacing an existing APK, because F-Droid's `Binaries` verification pins the checksum of each published asset.
3. Verify the release locally:

   ```bash
   apksigner verify --print-certs carstalker-v0.3.0-beta1.apk
   shasum -a 256 carstalker-v0.3.0-beta1.apk
   ```

4. Announce the release.

## Reproducible builds

The F-Droid recipe uses `Binaries` and `AllowedAPKSigningKeys`, so F-Droid distributes the
developer-signed APK only when its own rebuild matches it byte for byte. Three rules keep that
possible:

- **Build release APKs from a clean checkout, never from an incremental build directory.**
  Run `./gradlew --no-build-cache clean :app:assembleRelease` (or let CI, which always starts
  clean, build it). An incremental build can produce a different `classes.dex` from the
  same source.
- **Keep `vcsInfo.include = false`** in `app/build.gradle.kts`. AGP otherwise embeds
  `META-INF/version-control-info.textproto` with the revision and a dirty flag, which makes the
  APK depend on the checkout state and can never match an F-Droid rebuild.
- **Keep the `compileReleaseArtProfile` task disabled.** AGP's merged baseline profile is written
  with a platform-dependent entry order, so a Linux build differs from a macOS build even when
  the DEX and resources match. The profile is a startup optimization; `ProfileInstaller` skips it
  when the asset is absent. Re-enabling it requires a cross-platform reproducibility check.

Verify a published APK against a clean rebuild before announcing the release:

```bash
git clone https://github.com/clifarr/carstalker.git /tmp/verify
cd /tmp/verify && git checkout vX.Y.Z
./gradlew --no-build-cache clean :app:assembleRelease   # unsigned
pip install apksigcopier
apksigcopier compare --unsigned /path/to/carstalker-vX.Y.Z.apk \
  app/build/outputs/apk/release/app-release-unsigned.apk
```

`apksigcopier compare` must print nothing and exit 0. If it fails, do not publish a `Binaries`
entry for that release; F-Droid would reject the verification.

## F-Droid

The build recipe and the submission checklist live in [fdroid/](../fdroid). The metadata is a
copy of the file that goes into the [fdroiddata](https://gitlab.com/fdroid/fdroiddata)
repository; keep the `Builds` entry, `CurrentVersion` and `CurrentVersionCode` in step with each
tag.

From 0.6.1 on, the recipe uses `Binaries` and `AllowedAPKSigningKeys`, so F-Droid distributes the
developer-signed APK when its rebuild matches. Users can then move between GitHub/Obtainium and
F-Droid without uninstalling or losing data. If a release is not reproducible, drop the `Binaries`
entry for that build; F-Droid then signs it with its own key and switching between channels needs
an uninstall, which must be stated in the release notes.

## Play Store later

- Upload `app/build/outputs/bundle/release/app-release.aab` to Play Console.
- Use <https://clifarr.github.io/carstalker/privacy-policy.html> as the privacy policy URL.
- Complete the app content forms using [store-listing.md](store-listing.md).
- Start with internal and closed testing. If the account is a new personal account created after 13 November 2023, keep at least 12 testers opted in for 14 continuous days before applying for production access.
- Use a staged rollout: 5% → 20% → 50% → 100%.

## Signing key

- Back up `~/.carstalker/carstalker-release.jks` and the passwords somewhere secure.
- Use the same key for every APK release. If the key is lost, users must uninstall before installing a build signed with a new key.
- Play App Signing can protect the Play distribution, but direct APK users still rely on the upload key.
