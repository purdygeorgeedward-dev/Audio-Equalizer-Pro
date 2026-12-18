# Releasing Audio Everything Pro

1. **Questions are not instructions.** Answer questions without changing code, behavior, settings, assets, or build and release state unless the owner separately directs the change.

[GitHub Releases](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/releases) is for release notes, tags, and GitHub-generated **source archives only**. Google Play is the only public installer distribution channel. Do not attach APKs or AABs, post installer or CI artifact download links in public release notes, or enable CI’s draft-asset upload. CI artifacts are for the owner’s testing and Play preparation, and expire after 14 days.

**Latest verified build:** [1.0.0-beta.41](releases/v1.0.0-beta.41.md), version code **88**, [CI #58](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/49721194918) build job succeeded December 15, 2026. Optional draft asset attachment failed; keep public releases source-only.

<a id="every-build"></a>
## Every build: the owner's procedure (2026-12-13)

The owner's rule: **all documentation gets updated with every build, including the developer handoff.** A build is not finished until every step below is done. The owner starts every build; nothing builds on push (CI has only **Run workflow**).

1. **Version.** Set `versionName` and the next free `versionCode` in [app.properties](../app.properties) (comment out the old values with the date). Run `./tools/readme-versions.sh` so the README version table matches; CI fails if it doesn't.
2. **CHANGELOG.** Move everything under `[Unreleased]` into a new `[<versionName>] - <date>` section in [CHANGELOG.md](../CHANGELOG.md).
3. **Push the version commit** to main with `[skip ci]`, then **Run workflow** on main (Actions > CI). One run builds the release-signed APK and the signed app bundle (.aab) for Google Play.
4. **Release target branch.** Push `release-<versionName>` at the version commit (for example `release-1.0.0-beta.22` at `9266ef4`). Tags and GitHub release objects are made by the owner; Claude's sessions are refused tag pushes (HTTP 403).
5. **Release notes.** Add `docs/releases/v<versionName>.md` in the layout of the earlier ones: title, tag, target, version code, Pre-release, notes to paste, CI run link. The notes to paste start with the logo banner and the Volume, Equalizer and Presets screenshots (the same `<p align="center">` block as the earlier notes, with raw.githubusercontent.com links to `main`, so the images show on the GitHub release page). Add a row to [docs/releases/README.md](releases/README.md). Never write "not tested on a phone" in release notes.
6. **Push log.** Add a dated entry (Mountain Time, commit hash) to [PUSH_LOG.md](PUSH_LOG.md) for every push, with `[skip ci]` on docs pushes.
7. **Every other doc that the build changed:** [ROADMAP](ROADMAP.md) (current release and open items), [ARCHITECTURE](ARCHITECTURE.md) (new classes or flows), [TESTING](TESTING.md) (check count, new manual checks), [BUILDING](BUILDING.md) (pipeline changes), [README](../README.md) and [PRIVACY](PRIVACY.md) (features, permissions, network use).
8. **Developer handoff.** Update `docs/DEVELOPER_HANDOFF.md` and `docs/DEVELOPER_JOURNAL.md` on the docs branch `docs/developer-handoff-2026-12-11` (current build, last commit, open items, owner's working rules). New sessions start from it.
9. **Report to the owner:** tag, title, exact target branch and commit, release notes, and the CI run. Keep private test-artifact retrieval separate from the public release.

## Version numbers and Android targets

[app.properties](../app.properties) is the source of truth. Use `MAJOR.MINOR.PATCH` for stable releases and `MAJOR.MINOR.PATCH-beta.N` or `MAJOR.MINOR.PATCH-rc.N` for prereleases. The Git tag is the version prefixed with `v`. Increment Android's integer `versionCode` for every new distributable build, even when moving from beta to release candidate or stable. Earlier `betaN` APKs keep their existing identifiers.

**Version code rule (owner, 2026-12-11).** Every build gets its own `versionCode`, higher than every build before it, on main or any branch. No two branches share a code, and no branch uses main's code or a lower one. A branch renumbers to the next free code above main right before it merges.

Codes used (updated 2026-12-15, beta.39): up to 61 built on main (1.0.0-beta.15); 62 set in branch files, never built; 63 beta.16; 64 beta.17; 65 beta.18; 66 beta.19; 67 beta.20; 68 beta.21; 69 beta.22; 70 beta.23; 71 beta.24; 72 beta.25; 73 beta.26; 74 beta.27; 75 beta.28; 76 beta.29; 77 beta.30; 78 beta.31; 79 beta.32; 80 beta.33; 81 beta.34; 82 beta.35; 83 beta.36; 84 beta.37; 85 beta.38; 86 beta.39 (main now). **87 built as beta.40; 88 built as beta.41; 89 reserved for beta.42 pending CI; next new build takes 90.** The Dec 11 handoff on the docs branch also named a "Visualizer Test" build with code 71; no CI run or file in the repo shows it (see the handoff's open items).
<!-- 2026-12-11 old: Codes as of 2026-12-11: main 61 (1.0.0-beta.15), `fix/preset-reset` 62 (1.0.0-beta.16), `feature/podcast-discovery` 63 (1.0.0-beta.17), `feature/butterchurn-visualizer` 64 (1.0.0-beta.18). -->

The package ID is `com.purdydesign.audioequalizerpro`. The minimum SDK is 28 (Android 9). The target and compile SDKs are 36 (Android 16). The [README support matrix](../README.md#support-matrix) reflects the values used by the build. An SDK target describes the build configuration. Record Android versions and devices actually checked in each release's notes.

## Release targets

| Stage | Readiness |
|---|---|
| Beta | CI passes and a signed APK and checksum are available. Record outstanding device checks and known issues in the prerelease notes. |
| Release candidate | The candidate passes fresh install and upgrade, EQ profile retention across audio sources, playlist and radio playback, external controls, and portrait and landscape checks. Record the devices used. |
| 1.0.0 stable | Confirm the release candidate fixes on device, verify the signing certificate and APK manifest, and publish from the verified release commit. |

## Prepare a source-only GitHub release

1. Verify the version name and version code in `app.properties`, the release notes, and the exact CI commit. Verify the signed build separately for owner testing or Play.
2. In the release draft, use the matching `v<versionName>` tag pinned to that commit and paste the version's notes. Mark beta and release candidate entries as **Pre-release**.
3. Leave uploaded assets empty. Do not select `attach_draft_assets`. After publishing, verify the tag resolves to the expected commit and the release has no uploaded binaries. GitHub-generated source ZIP and tar.gz links are expected.

See [CI signing](BUILDING.md#release-signing-in-ci) and the [device test matrix](TESTING.md#manual-test-matrix).

<a id="app-bundle"></a>
## App bundle (.aab) for Google Play (2026-12-12)

Google Play takes only an app bundle. Since `a053521` (first used for 1.0.0-beta.21), every CI run also runs [tools/build-aab.sh](../tools/build-aab.sh) after `build-apk.sh`: it links the resources in proto format, lays out the base module, runs Google's bundletool 1.18.3 (Apache 2.0, downloaded at build time, not part of the app), signs the bundle with the release key (jarsigner, SHA-256) and validates it. Artifact `audio-everything-pro-aab` holds `audio-everything-pro-<versionName>.aab` and `SHA256SUMS-aab.txt`. Without the release key secrets the bundle is left unsigned, and Play refuses it.

Play's first upload goes to a closed test (12 testers for 14 days) before production. The owner holds the first upload until the app is finished. Before that upload, the equalizer service's special-use foreground service needs its Play Console declaration and a demo video.

## Install and upgrade

Use a Google Play testing track or the published Play listing for installs. For owner-only local QA, verify the APK and checksum from the same CI run before sideloading; never point public release readers to the CI binaries.

An in-place upgrade uses the same package ID and signing certificate and a higher version code. A build signed with a different key cannot replace the installed app. Keep the original installation and build available while diagnosing a signing mismatch.
