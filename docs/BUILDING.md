# Building Audio Everything Pro

<!-- 2026-12-13: title was "Building Kokerqualizer". -->
Audio Everything Pro builds with **no Gradle and no AndroidX**: `aapt2`, `javac`, `d8`, `zipalign`,
`apksigner`. This document is the canonical pipeline.

> **Status (2026-12-13):** `build-apk.sh` at the repository root implements the pipeline below
> ([audit P4-1](AUDIT-2026-12-04.md#p4-1) closed), and `tools/build-aab.sh` turns its output into a
> signed app bundle. Both run in every CI build (CI #29 to #35 passed, 1.0.0-beta.17 to
> 1.0.0-beta.22). The commands are still shown step by step so a failure can be reproduced and
> understood. CI starts only from **Run workflow**; see the [release guide](RELEASING.md#every-build).

Related: [Architecture](ARCHITECTURE.md) · [Testing](TESTING.md) · [Releasing](#release-build) · [Audit](AUDIT-2026-12-04.md)

## Prerequisites

| Tool | Version | Why |
|---|---|---|
| OpenJDK | 17 or newer | `javac --release 8`, `keytool`, `apksigner` |
| Android SDK platform | `android-36` → `android.jar` | compile classpath (`$ANDROID_HOME/platforms/android-36/android.jar`) |
| Android build-tools | recent (30+) | `aapt2`, `d8`, `zipalign`, `apksigner` |
| `bash` | any | the pipeline |

<!-- 2026-12-13 old: Nothing else. No Gradle wrapper, no Maven, no network access is required once the SDK is present. -->
Plus `python3` and, once, a network connection: since 2026-12-13 the app links the Google Play
Billing Library (`com.android.billingclient:billing:9.2.1`), which only ships as an AAR on Google's
Maven repository. Fetch it before the first build:

```bash
./tools/fetch-libs.sh     # downloads Gradle 9.6.0 (sha256-checked) into .deps/, resolves billing
                          # and its dependencies with AGP 9.5.3, unpacks them into .deps/libs
```

`tools/billing-deps/` is a throwaway Gradle library project used only to resolve versions; the app
itself still builds without Gradle. `tools/libs.py prepare` unpacks each AAR/JAR and writes
`.deps/libs/{jars,res,packages,manifests,libraries}.txt`. `build-apk.sh` then compiles each
library's resources, links them with `--extra-packages` (so their `R` classes exist), merges the
library manifests into the app's (`tools/libs.py merge-manifest` → `build/AndroidManifest.merged.xml`,
billing permission, Play Store `queries`, `ProxyBillingActivity`, AndroidX startup provider),
compiles Java with `--release 11` against the library jars, and dexes the jars with the app.
`.deps/` is in `.gitignore`. CI runs `fetch-libs.sh` before the build.

Set two variables once:

```bash
export ANDROID_HOME="$HOME/android-sdk"          # adjust
export BT="$ANDROID_HOME/build-tools/36.0.0"     # CI installs 36.0.0
export PLATFORM="$ANDROID_HOME/platforms/android-36/android.jar"
```

Verify the toolchain before building:

```bash
"$BT/aapt2" version
javac -version
java -version
ls -l "$PLATFORM"
```

## Source layout

```
AndroidManifest.xml          manifest (package com.buddyapps.kokerqualizer; installed as applicationId)
app.properties               versionCode / versionName / minSdk / targetSdk / compileSdk / applicationId
java/com/buddyapps/kokerqualizer/*.java     89 sources, about 31,500 lines (2026-12-13)
assets/butterchurn/          offline Butterchurn visualizer page (MIT, LICENSE.txt beside it)
res/drawable, res/layout, res/mipmap-anydpi-v26, res/raw, res/values, res/xml
tests/                       plain-Java harness (not shipped in the APK)
tools/                       build-aab.sh, readme-versions.sh, gen-accent-themes.py, check-vector-paths.py
<!-- 2026-12-18 old: tools/                       build-aab.sh, readme-versions.sh, gen-accent-themes.py -->
retired/                     removed code kept as .txt for history (not compiled)
```

`app.properties` is read by the build, not by Android. Defaults to use when generating anything:

```properties
versionCode=69
versionName=1.0.0-beta.22
minSdk=28
targetSdk=36
compileSdk=36
applicationId=com.purdydesign.audioequalizerpro
```

These are the 1.0.0-beta.22 values (2026-12-12). The next build takes `versionCode` 70; see the
[version code rule](RELEASING.md#version-numbers-and-android-targets).

`compileSdk` selects `platforms/android-<compileSdk>/android.jar` and must match the platform the
code is compiled against. `minSdk` and `targetSdk` are passed to `aapt2 link
--min-sdk-version/--target-sdk-version`, and `minSdk` also becomes `d8 --min-api`, so the manifest
and the dex never disagree with `app.properties` ([audit P0-1](AUDIT-2026-12-04.md#p0-1),
[P4-5](AUDIT-2026-12-04.md#p4-5) closed).

## One command

```bash
./build-apk.sh                          # installable: release key if set, else the debug keystore
./build-apk.sh --unsigned               # aligned, unsigned APK in build/ (inspection only)
BUNDLETOOL=/path/bundletool-all.jar ./tools/build-aab.sh   # after build-apk.sh: app bundle for Play
```

`PODCASTINDEX_API_KEY` and `PODCASTINDEX_API_SECRET` in the environment put the Podcast Index key
into the build (CI reads them from repository secrets). Without them the app builds and podcast
search says it isn't set up.

<!-- 2026-12-08 old: The script writes `build/kokerqualizer-<versionName>.apk` and `build/SHA256SUMS.txt`. -->
The script writes `build/audio-everything-pro-<versionName>.apk` and `build/SHA256SUMS.txt`.
`tools/build-aab.sh` writes `build/audio-everything-pro-<versionName>.aab` and
`build/SHA256SUMS-aab.txt` ([details](RELEASING.md#app-bundle)).

**Package ID (2026-12-08).** `applicationId` in `app.properties` (`com.purdydesign.audioequalizerpro`)
is the installed package ID. The script passes it to `aapt2 link --rename-manifest-package` and keeps
`R` in the manifest's own package with `--custom-package`, so the Java code and resources stay in
`com.buddyapps.kokerqualizer`. Leave `applicationId` empty to install under the manifest package. It exits
non-zero on the first failing step, so it is safe to gate a release on it.

The default output is **installable**. With no `KEYSTORE` set it signs with
`$DEBUG_KEYSTORE` (default `~/.android/debug.keystore`), creating it on first use with the standard
`androiddebugkey` / `android` identity Gradle also uses — so `adb install -r` works and repeated
local or CI builds replace each other instead of colliding on the signature. `--unsigned` output
cannot be installed at all (`INSTALL_PARSE_FAILED_NO_CERTIFICATES`); it exists for inspection.

## Compile

### 1. Resources and `R.java`

```bash
rm -rf build && mkdir -p build/res build/gen build/classes build/dex

"$BT/aapt2" compile --dir res -o build/res/
"$BT/aapt2" link \
    -o build/base.apk \
    -I "$PLATFORM" \
    --manifest AndroidManifest.xml \
    --java build/gen \
    --min-sdk-version 28 \
    --target-sdk-version 36 \
    build/res/*.flat
```

`build/base.apk` at this point contains resources and the manifest but no code.

### 2. Java

```bash
find java build/gen -name '*.java' > build/sources.txt

javac --release 8 \
    -Xlint:all -Xlint:-options -Xlint:-deprecation \
    -classpath "$PLATFORM" \
    -d build/classes \
    @build/sources.txt
```

`-Xlint:all` is a project rule, not a suggestion — [CONTRIBUTING.md](../CONTRIBUTING.md) requires a
warning-free compile. If `javac` reports warnings, fix them rather than suppressing them.

### 3. Dex

```bash
"$BT/d8" --release --min-api 28 \
    --lib "$PLATFORM" \
    --output build/dex \
    $(find build/classes -name '*.class')
```

### 4. Package

```bash
cd build
cp base.apk unsigned.apk
zip -uj unsigned.apk dex/classes.dex
"$BT/zipalign" -f -p 4 unsigned.apk aligned.apk
```

Resources must stay uncompressed-and-aligned only where the platform requires it; `-p 4` handles
page alignment for `targetSdk` 30+.

## Sign

Debug builds only need a throwaway key; releases need the project key.

```bash
# one-time, if you have no key yet — NEVER commit this file
keytool -genkeypair -v -keystore koker-release.jks -alias koker \
        -keyalg RSA -keysize 2048 -validity 10000

"$BT/apksigner" sign \
    --ks koker-release.jks --ks-key-alias koker \
    --out audio-everything-pro-<versionName>.apk aligned.apk

"$BT/apksigner" verify --print-certs audio-everything-pro-<versionName>.apk
```

`*.jks` and `*.keystore` are in `.gitignore` ([audit P4-7](AUDIT-2026-12-04.md#p4-7)), so a
release key cannot be committed by accident — but that also means it is not backed up by the repo.
Keep a copy somewhere safe: losing it means you can no longer update an installed release build.

## Install on a device

```bash
adb install -r build/audio-everything-pro-<versionName>.apk
```

If the build already on the phone was signed with a different key, `adb install -r` fails with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`. Export presets from **Backup** first, then
`adb uninstall com.purdydesign.audioequalizerpro` and install fresh — uninstalling deletes app data.
A build with a lower `versionCode` than the installed one also refuses to install over it.

## Verify the artifact

```bash
"$BT/aapt2" dump badging audio-everything-pro-<versionName>.apk | head -20
"$BT/aapt2" dump permissions audio-everything-pro-<versionName>.apk
sha256sum audio-everything-pro-<versionName>.apk > SHA256SUMS.txt
```

Check, every release:

- `versionCode` / `versionName` match `app.properties`
- `targetSdkVersion` is present and current — [P0-1](AUDIT-2026-12-04.md#p0-1)
- the permission list matches [README.md](../README.md#permissions-explained) and
  [PRIVACY.md](PRIVACY.md) — no stragglers like `ACCESS_NETWORK_STATE`
  ([P1-5](AUDIT-2026-12-04.md#p1-5))
- `apksigner verify` passes

<a id="run-the-tests"></a>
## Run the tests

Run the [test harness](TESTING.md#run-it) from the repository root before packaging a release.
The harness exits with status 1 if any check fails.

<a id="release-build"></a>
## Release build

Follow the [release guide](RELEASING.md) to version, verify, and publish a build.

<a id="release-signing-in-ci"></a>
## Vector drawable path check (2026-12-18)

Beta.54 crashed on the Web deck because `res/drawable/web_logo_vimeo.xml` used the compact SVG arc form (`a315.06 315.06 0 003.501-3.1279`), where the two arc flags run into the next number. SVG viewers accept it; Android's `PathParser` splits numbers only at spaces, commas, a minus sign and a second decimal point, so `003.501` is read as one number and the drawable throws when loaded. Apple Music and CNN had the same fault.

CI runs `python3 tools/check-vector-paths.py res` before the build. It counts every `android:pathData` command's numbers the way Android does (XML comments skipped) and fails the run if any count is wrong. Run it locally the same way before pushing new vector artwork. When converting SVG icons, write each arc as seven separated numbers (`a315.06 315.06 0 0 0 3.501 -3.1279`).

## Release signing in CI (2026-12-08)

The CI workflow signs with a release key when the repository has these Actions secrets
(Settings → Secrets and variables → Actions → New repository secret), and with the debug key when it
does not:

| Secret | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | the keystore file (`.jks`), base64-encoded on one line (`base64 -w0 release.jks`) |
| `RELEASE_KEYSTORE_PASSWORD` | the keystore password |
| `RELEASE_KEY_ALIAS` | the key alias inside the keystore |
| `RELEASE_KEY_PASSWORD` | the key password (optional; the keystore password is used when it is missing) |

The workflow decodes the keystore into the runner's temp folder, passes it to `build-apk.sh` through
`KEYSTORE`, `KEYSTORE_PASS`, `KEY_ALIAS` and `KEY_PASS`, and deletes it after the build.

The same step builds the app bundle with the same key; see [App bundle](RELEASING.md#app-bundle).
Other repository secrets: `PODCASTINDEX_API_KEY`, `PODCASTINDEX_API_SECRET` (podcast search).
The key alias in use is `audioeq`.

## Troubleshooting

| Symptom | Cause |
|---|---|
| `aapt2 link` cannot find `@drawable/ic_launcher_knob` (was `@drawable/ic_launcher` before 2026-12-08) | `--dir res` compile step did not run, or `build/res/*.flat` is stale |
| `R.java` symbols missing at `javac` | `--java build/gen` output not on the source list |
| `d8` complains about missing types | `--lib "$PLATFORM"` omitted |
| `INSTALL_PARSE_FAILED_NO_CERTIFICATES` | `zipalign` ran *after* signing; order is align → sign |
| App installs but DSP does nothing | expected on a device without the effect HAL; see the fallback chain in [Architecture](ARCHITECTURE.md#core) |
| `javac` warnings fail the build rule | real warnings; fix them, do not pass `-nowarn` |
| `run ./tools/fetch-libs.sh first` | `.deps/libs` missing; run it once with network access (2026-12-13) |
| `fetch-libs.sh` fails in Gradle | Google Maven unreachable, or `ANDROID_HOME` lacks platform 36 / build-tools 36.0.0 that AGP 9.5.3 asks for |

## See also

- [Testing](TESTING.md) — what the harness covers and how to extend it
- [Architecture](ARCHITECTURE.md) — what you are compiling
- [Roadmap](ROADMAP.md) — build-script and CI work items
- [Audit](AUDIT-2026-12-04.md#p4-1) — why this page exists
