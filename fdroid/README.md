# F-Droid submission

This directory holds the [fdroiddata](https://gitlab.com/fdroid/fdroiddata) metadata for
CarStalker. It is a copy kept in this repository so the build recipe is reviewed with the code;
the authoritative file lives in the `fdroiddata` repository after the merge request is accepted.

## Submit

1. Fork <https://gitlab.com/fdroid/fdroiddata>.
2. Copy `metadata/com.carstalker.app.yml` to `metadata/com.carstalker.app.yml` in the fork.
3. Validate and build the recipe:

   ```bash
   fdroid lint com.carstalker.app
   fdroid build com.carstalker.app:109
   ```

   `fdroid build` needs the Android SDK and the build tools listed in the metadata. It builds the
   `v0.6.0` tag from source, without the release keystore, and signs the result with a throwaway
   test key.
4. Open a merge request titled `New App: CarStalker (com.carstalker.app)`.

F-Droid reviews new apps manually; expect a few weeks and questions about the adapter protocols
and the location permission on Android 11 and lower (used only for Bluetooth scanning).

## Signing

F-Droid signs its builds with its own key, so the F-Droid APK has a different signature from the
GitHub release APK. Android refuses to install one over the other:

- Users moving from the GitHub APK to F-Droid must uninstall first, which deletes app data
  (settings, recordings).
- Users moving from F-Droid to a GitHub APK must do the same.

[Reproducible builds](https://f-droid.org/en/docs/Reproducible_Builds/) avoid this by letting
F-Droid distribute the developer-signed APK. If that is wanted later:

1. Make the release APK reproducible (deterministic timestamps, no local paths in the APK).
2. Add `AllowedAPKSigningKeys` with the release certificate's SHA-256 fingerprint
   (`52b79a796af078342835368fc5ceda84bec2e2234e90bc3f406651eda681f47e`) to the metadata.
3. Provide a `Binaries:` URL template for the GitHub release APK so F-Droid can verify the build.

## Per-release checklist

- Bump `versionCode`/`versionName` in `app/build.gradle.kts`.
- Tag `vX.Y.Z` and push the tag.
- Publish the GitHub release with the signed APK, AAB and `SHA256SUMS`.
- Add a `Builds` entry for the new tag to `metadata/com.carstalker.app.yml` (or let
  `AutoUpdateMode: Version` + `UpdateCheckMode: Tags` pick it up, then update
  `CurrentVersion`/`CurrentVersionCode`).
- Copy the metadata file here and to the fdroiddata fork.

## Dependencies and anti-features

- No Google Play Services, Firebase, analytics, crash reporting or advertising SDKs.
- `usb-serial-for-android` is fetched from JitPack, which F-Droid's build server allows.
- `INTERNET` is used only to reach a Wi-Fi ELM327 adapter on the local network; there is no
  server component.
- No non-free assets, fonts or proprietary data. DTC descriptions come from CC0-licensed data;
  see `THIRD_PARTY_NOTICES.md`.
