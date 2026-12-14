# F-Droid submission package

Ready-to-copy material for the `fdroiddata` merge request. The authoritative recipe is
[metadata/com.carstalker.app.yml](metadata/com.carstalker.app.yml); the verification evidence is in
[VERIFICATION.md](VERIFICATION.md).

## Route

**Merge request opened:** <https://gitlab.com/fdroid/fdroiddata/-/merge_requests/62284>
(branch `clifarr:com.carstalker.app` → `fdroid:master`). No request-for-packaging issue exists for
CarStalker, so no duplicate RFP was opened.

## Eligibility

F-Droid requires three months of public active development unless an exception applies. CarStalker
started public development on 2026-11-23; the usual eligibility date is **2027-02-23**. No
exception is substantiated yet. Options:

- Open the MR on or after 2027-02-23.
- Open it earlier and state the release history, asking for early consideration. Reviewers may
  accept or ask to wait; this is their decision, not something the recipe can prove.

## Merge request title

```text
New App: CarStalker (com.carstalker.app)
```

## Merge request body

```markdown
CarStalker is an MIT-licensed Android OBD-II diagnostic and vehicle-monitoring application. It
connects to local Bluetooth Classic/BLE, USB and Wi-Fi ELM327 adapters and provides live
dashboards, guided diagnostics, background drive recordings, CSV export, custom PIDs and PDF
reports. A demo mode lets reviewers explore the whole app without a vehicle or adapter.

- Source: https://github.com/clifarr/carstalker
- Licence: MIT (app and dependencies; see THIRD_PARTY_NOTICES.md)
- Version: 0.6.3 (versionCode 112), commit cdf546f89ee302e2f8cdd9e92b6b4d9fda03aa64
- No account, ads, analytics, telemetry or proprietary service. The INTERNET permission is used
  only to reach a Wi-Fi adapter on the local network.
- Dependencies are AndroidX/Kotlin (Apache-2.0) and usb-serial-for-android (MIT, JitPack tag
  v3.8.1). No Google Play Services, Firebase or ad/analytics SDKs.
- The recipe builds from the full source SHA with the project's Gradle 8.11.1 wrapper, no subdir
  (the Gradle root is the repo root) and an explicit output path for the app module.
- `Binaries` and `AllowedAPKSigningKeys` enable developer-signed reproducible builds. The published
  APK (SHA-256 c9ec4b4cd4de5f09e10f744031eb4cf3092d1507d30cc81f328c98ce635abcd3) was rebuilt
  by the fdroiddata MR pipeline on `buildserver-trixie` and verified against the release asset;
  the allowed signer was confirmed and the binary scanner found no extra signing blocks.
- Fastlane metadata (title, descriptions, icon, screenshots, changelog 110) is in the build commit
  and imported by fdroid update.
- Relevant permissions: Bluetooth (Classic/BLE), legacy location for BLE scanning on Android 8-11
  only, USB host, local-network INTERNET, Wi-Fi state, foreground service, wake lock and
  notifications for background recording.
- Meaningful differences from existing OBD apps: guided diagnostic workflows that show evidence,
  competing explanations and confidence rather than a bare verdict; offline recordings with
  measured pause reporting; PDF reports; and no ads, analytics or account.
- Eligibility: public development started 2026-11-23. The three-month date is 2027-02-23; this MR
  is submitted for early consideration with the release history.
```

Adapt the eligibility paragraph to the actual submission date and remove the early-consideration
sentence if the MR is opened after 2027-02-23.

## Steps

```bash
# 1. Fork fdroiddata on GitLab, then:
git clone https://gitlab.com/<your-user>/fdroiddata.git
cd fdroiddata
git switch -c com.carstalker.app
cp /path/to/carstalker/fdroid/metadata/com.carstalker.app.yml metadata/com.carstalker.app.yml

# 2. Validate against the current fdroiddata checkout.
fdroid readmeta
fdroid rewritemeta com.carstalker.app
git diff --stat
fdroid lint com.carstalker.app
fdroid checkupdates --allow-dirty com.carstalker.app
fdroid scanner com.carstalker.app

# 3. Build in the supported environment (Linux or the buildserver container).
fdroid build com.carstalker.app:112

# 4. Commit and push, then open the merge request with the title and body above.
git add metadata/com.carstalker.app.yml
git commit -m "New App: CarStalker (com.carstalker.app)"
git push -o merge_request.create -o merge_request.title="New App: CarStalker (com.carstalker.app)" \
  origin com.carstalker.app
```

`fdroid build` on macOS is not a supported environment; use a Linux machine or the official
buildserver. The recipe was linted, scanned and update-checked locally (see
[VERIFICATION.md](VERIFICATION.md)); the `fdroid build` result was recorded on the official buildserver (see VERIFICATION.md).

## Signing and migration

The recipe uses the developer key:

- `AllowedAPKSigningKeys: 52b79a796af078342835368fc5ceda84bec2e2234e90bc3f406651eda681f47e`
- `Binaries: https://github.com/clifarr/carstalker/releases/download/v%v/carstalker-v%v.apk`

If F-Droid's rebuild matches the published APK, F-Droid distributes the developer-signed APK and
users can move between GitHub/Obtainium and F-Droid without uninstalling. If a release is not
reproducible, remove the `Binaries` entry for that build; F-Droid then signs it with its own key
and switching channels requires an uninstall. The 0.6.0, 0.6.1 and 0.6.2 APKs are not the
submission target; 0.6.3 is reproducible and passes the binary scanner.

## After acceptance

- Add the F-Droid badge and listing link to the README and `docs/install.md`.
- Keep `Builds`, `CurrentVersion` and `CurrentVersionCode` in step with each tag.
  `AutoUpdateMode: Version` and `UpdateCheckMode: Tags` propose new build entries automatically;
  review the diff.
- Keep `vcsInfo.include = false` and build release APKs from a clean checkout. Run the
  `apksigcopier` check from [docs/release.md](../docs/release.md) before publishing each release.
