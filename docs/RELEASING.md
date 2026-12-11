# Releasing Audio Equalizer Pro

[GitHub Releases](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/releases) is the download page for published builds. GitHub Actions artifacts are for testing and expire after 14 days.

## Version numbers and Android targets

[app.properties](../app.properties) is the source of truth. Use `MAJOR.MINOR.PATCH` for stable releases and `MAJOR.MINOR.PATCH-beta.N` or `MAJOR.MINOR.PATCH-rc.N` for prereleases. The Git tag is the version prefixed with `v`. Increment Android's integer `versionCode` for every new distributable build, even when moving from beta to release candidate or stable. Earlier `betaN` APKs keep their existing identifiers.

**Version code rule (owner, 2026-12-11).** Every build gets its own `versionCode`, higher than every build before it, on main or any branch. No two branches share a code, and no branch uses main's code or a lower one. A branch renumbers to the next free code above main right before it merges. Codes used as of 2026-12-11: up to 61 built on main (1.0.0-beta.15); 62 was set in branch files but never built; main is now 63 (1.0.0-beta.16) after `fix/preset-reset`, `feature/podcast-discovery` and `feature/butterchurn-visualizer` merged. The next build takes 64 or higher.
<!-- 2026-12-11 old: Codes as of 2026-12-11: main 61 (1.0.0-beta.15), `fix/preset-reset` 62 (1.0.0-beta.16), `feature/podcast-discovery` 63 (1.0.0-beta.17), `feature/butterchurn-visualizer` 64 (1.0.0-beta.18). -->

The package ID is `com.purdydesign.audioequalizerpro`. The minimum SDK is 28 (Android 9). The target and compile SDKs are 36 (Android 16). The [README support matrix](../README.md#support-matrix) reflects the values used by the build. An SDK target describes the build configuration. Record Android versions and devices actually checked in each release's notes.

## Release targets

| Stage | Readiness |
|---|---|
| Beta | CI passes and a signed APK and checksum are available. Record outstanding device checks and known issues in the prerelease notes. |
| Release candidate | The candidate passes fresh install and upgrade, EQ profile retention across audio sources, playlist and radio playback, external controls, and portrait and landscape checks. Record the devices used. |
| 1.0.0 stable | Confirm the release candidate fixes on device, verify the signing certificate and APK manifest, and publish from the verified release commit. |

## Prepare a GitHub release

1. Set `versionName` and `versionCode` in `app.properties`. Run `./tools/readme-versions.sh` and add a changelog section.
2. Run CI on the exact release commit. Confirm the unit tests, release signing, and APK packaging succeeded. Download the APK and checksum from that run.
3. Verify the checksum with `sha256sum -c SHA256SUMS.txt`. Confirm the APK manifest with `aapt2 dump badging APK` and the signing certificate with `apksigner verify --print-certs APK`.
4. Prepare a draft GitHub release targeting that commit. Use the matching `v<versionName>` tag and attach the APK and `SHA256SUMS.txt`. Mark betas and candidates as prereleases. Include the changes, device verification status, and known limitations.
   You can also run CI on the draft’s exact target commit with **attach_draft_assets** enabled. It verifies release signing and the checksum before attaching the files.
5. Publish after reviewing the draft, then confirm the public download and checksum.

See [CI signing](BUILDING.md#release-signing-in-ci) and the [device test matrix](TESTING.md#manual-test-matrix).

## Install and upgrade

Download the APK and checksum from the same release. Verify the checksum, then open the APK on Android. Android may ask you to allow installs from the app you used to download or open the file.

An in-place upgrade uses the same package ID and signing certificate and a higher version code. A build signed with a different key cannot replace the installed app. Keep the original installation and build available while diagnosing a signing mismatch.
