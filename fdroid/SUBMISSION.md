# F-Droid submission package

Ready-to-copy material for the `fdroiddata` merge request. The authoritative recipe is
[metadata/com.carstalker.app.yml](metadata/com.carstalker.app.yml); the verification evidence is in
[VERIFICATION.md](VERIFICATION.md).

## Status

MR [!62284](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/62284) was opened on 2026-12-14
and closed the same day by maintainer `linsui`:

> Closing because:
> - Merge Request template is not followed.
> - This app doesn't meet the policy that it needs to be maintained for more than 6 months.

Nothing technical was cited. The pipeline was fully green, including `fdroid build` (reproducible
build verified against the published APK with the allowed signer) and `check apk`.

## Next submission

- **Eligibility date: 2027-05-23.** The inclusion policy requires six months of public active
  development; public development started 2026-11-23. (The f-droid.org policy page said three
  months when this package was first prepared; it now says six, and the fdroiddata MR template
  states six.)
- Use the fdroiddata merge-request template (`Default.md`) verbatim, filling every section and
  ticking the checklist. The body below is that template, filled in.
- Title format required by the template: `New app: CarStalker`.
- Update `Builds`, `CurrentVersion` and `CurrentVersionCode` to the newest release before
  submitting.

## Merge request title

```text
New app: CarStalker
```

## Merge request body

```markdown
<!--TEMPLATE FOR NEW APP INCLUSION! For updates or other types of MRs replace the text below-->

## Abstract for new app inclusion

### Please introduce the functions and usage of your app in summary, and also attach some screenshots.

CarStalker is an OBD-II diagnostic and vehicle-monitoring app. It talks to a Bluetooth
Classic/BLE, USB or Wi-Fi ELM327 adapter and provides live dashboards, trouble-code reading and
clearing, readiness monitors, Mode 06 self-tests, freeze frames, guided diagnostic workflows,
background drive recordings to CSV, offline recording playback, custom PIDs and PDF reports.

A built-in demo mode simulates a 2013 BRZ, so reviewers can exercise every screen without a car or
an adapter.

Screenshots: https://github.com/clifarr/carstalker/tree/main/fastlane/metadata/android/en-US/images/phoneScreenshots

### Please elaborate why you wrote this app. Please highlight the unique functions it provides over other similar apps in F-Droid.

I wrote it because existing OBD apps either bury live data under ads and accounts, or stop at a
dashboard and code list. CarStalker adds guided diagnostic workflows that use live data and the
ECU's own self-tests to rank plausible causes, show competing explanations, state a confidence
level and suggest one next check, while saying what the result cannot prove.

Other differences:

* No account, ads, analytics, telemetry or proprietary service; works fully offline except for the
  local adapter connection.
* Background recordings report measured sampling pauses instead of claiming a clean run, and store
  them in the file metadata.
* Reproducible builds with the upstream signing key, verified by this repository's CI.
* About 2 MB download.

## Checklist

### Policy

**Please check if the app meets all the policies before opening the MR**

* [x] The app complies with the [inclusion policy](https://f-droid.org/docs/Inclusion_Policy). **We require the app the be actively maintained for at least 6 month in public.** If the exceptions apply here, please declare that.
  * Active in public since 2026-11-23; six months reached on 2027-05-23. Six tagged releases and a green MR pipeline are linked in the verification report.
* [x] The original app author has been notified (and does not oppose the inclusion). If you are not the author, please paste the link of the reply from the author.
  * I am the author.
* [x] The upstream app source code repo contains the app metadata in a [Fastlane](https://gitlab.com/snippets/1895688) or [Triple-T](https://gitlab.com/snippets/1901490) folder structure. The summary and description must be included and images, icon, and changelog should also be provided for better user experience. The `en-US` locale must be included.
  * `fastlane/metadata/android/en-US/` with title, short and full description, icon, eight phone screenshots and per-version changelogs.

### Docs

* [x] Please read [the guide](https://gitlab.com/fdroid/fdroiddata/-/blob/master/CONTRIBUTING.md) first if this is your first contribution.
* [x] Please make sure your metadata follows the best practice in [our templates](https://gitlab.com/fdroid/fdroiddata/tree/master/templates).
* [x] Please read the [Build Metadata Reference](https://f-droid.org/docs/Build_Metadata_Reference/) and make sure your metadata is valid.
  * `fdroid lint`, `fdroid rewritemeta`, `schema validation` and `fdroid build` pass in this repository's CI.
* [x] Please read the [Quick Start Guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/).

### Merge Request Setup

* [x] The title of this merge request should follow "New app: app name" format.
* [x] Please make sure your fdroiddata fork is public and your branch is not protected. See <https://docs.gitlab.com/user/project/repository/branches/protected/>.
* [x] Please read [our Git guide](https://gitlab.com/fdroid/wiki/-/wikis/Tips-for-fdroiddata-contributors/Git-Usage) if you don't know how to rebase your branch. Don't rebase your branch if there is no conflict.
* [x] All related [fdroiddata](https://gitlab.com/fdroid/fdroiddata/issues) and [RFP issues](https://gitlab.com/fdroid/rfp/issues) have been referenced in this merge request
  * No existing RFP or fdroiddata issue exists for this app.
* [x] Please only submit one app in one MR.

### Metadata

* [x] Metadata must be put in `metadata/<applicationId>.yml`.
* [x] Metadata must be a valid YAML file.
* [x] Metadata must use LF as line ending.
* [x] Don't add summary/description/changelog/images or anything that should be provided in upstream repo. Please check the Changes tab to make sure there is no other unrelated files added in the MR.
* [x] Releases are tagged and auto update is enabled unless there is a special reason.
* [x] There is an issue tracker and contact info of the author so that we can report bugs and contact the author.
* [x] An AuthorName must be added. It doesn't need to be the real name.
* [x] External repos are added as git submodules instead of srclibs. You can update git submodules without opening an MR in this repo and the submodule is covered by our scanner.
  * No external repositories.
* [x] Enable [Reproducible Builds](https://f-droid.org/docs/Reproducible_Builds/). We'll use your signature for improved security/reliability, also allowing users to switch between different channels. Do note that if you don't enable reproducible build then the apk will be signed with our key so you can't enable it later. If you can't enable this, please add the reasons here.
  * `Binaries` and `AllowedAPKSigningKeys` are set; the pipeline's `fdroid build` verified the published APK against a rebuild.
* [x] Setup abi split if the APK is large and the splitted ones can be much smaller.
  * The APK is about 2 MB; no split needed.
* [x] Only the latest versions should be kept in the metadata before it's merged. If you update the metadata, please replace the old versions with the new ones.
* [x] Don't add any disabled versions in the metadata.
* [x] The `commit` field should be the full hash. Please don't use tag or branch in commit.
```

## Steps

```bash
# 1. Fork fdroiddata on GitLab (fork is public), then:
git clone https://gitlab.com/<your-user>/fdroiddata.git
cd fdroiddata
git switch -c com.carstalker.app
git fetch upstream master
git checkout -b com.carstalker.app upstream/master
cp /path/to/carstalker/fdroid/metadata/com.carstalker.app.yml metadata/com.carstalker.app.yml

# 2. Validate against the current fdroiddata checkout.
fdroid readmeta
fdroid rewritemeta com.carstalker.app
git diff --stat
fdroid lint com.carstalker.app
fdroid checkupdates --allow-dirty com.carstalker.app
fdroid scanner com.carstalker.app

# 3. Build in the supported environment (Linux or the buildserver container).
fdroid build com.carstalker.app:<versionCode>

# 4. Commit and push, then open the merge request with the title and body above.
git add metadata/com.carstalker.app.yml
git commit -m "New app: CarStalker"
git push -o merge_request.create \
  -o merge_request.title="New app: CarStalker" \
  -o merge_request.description="$(cat /tmp/mr-body.md)" \
  origin com.carstalker.app
```

The branch must be based on a current `fdroid/master` commit; do not create it from a shallow
clone, or `git merge-base` in CI returns nothing and the build job silently skips.

## Signing and migration

The recipe uses the developer key:

- `AllowedAPKSigningKeys: 52b79a796af078342835368fc5ceda84bec2e2234e90bc3f406651eda681f47e`
- `Binaries: https://github.com/clifarr/carstalker/releases/download/v%v/carstalker-v%v.apk`

If F-Droid's rebuild matches the published APK, F-Droid distributes the developer-signed APK and
users can move between GitHub/Obtainium and F-Droid without uninstalling. If a release is not
reproducible, remove the `Binaries` entry for that build; F-Droid then signs it with its own key
and switching channels requires an uninstall. 0.6.3 is reproducible and passes the binary scanner.

## After acceptance

- Add the F-Droid badge and listing link to the README and `docs/install.md`.
- Keep `Builds`, `CurrentVersion` and `CurrentVersionCode` in step with each tag.
  `AutoUpdateMode: Version` and `UpdateCheckMode: Tags` propose new build entries automatically;
  review the diff.
- Keep `vcsInfo.include = false`, the `compileReleaseArtProfile` task disabled and
  `android.includeDependencyInfoInApks=false`. Run the `apksigcopier` check from
  [docs/release.md](../docs/release.md) before publishing each release.
