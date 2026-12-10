# Audio Equalizer Pro

<!-- 2026-12-08: renamed from "Kokerqualizer" (the original project's name). Old title: "# Kokerqualizer" -->

<!-- 2026-12-07: in-app YouTube player removed (equalizer only). Old text: "...Car Mode dash, and live-synced YouTube playlist player" -->
<!-- 2026-12-08 old: A standalone, zero-bloat Android graphic equalizer, mastering DSP deck, floating 3D orb companion and Car Mode dash (`com.buddyapps.kokerqualizer`). Built in pure Java against the Android Framework (API 28 minimum, API 36 target / Android 9–16) with zero third-party SDKs, zero ads, and zero trackers. -->
A standalone Android graphic equalizer with a mastering DSP deck, a brushed-metal Pro screen (Volume, Equalizer, Presets and Player tabs) and a Car Mode dash. Package ID `com.purdydesign.audioequalizerpro` (Java code stays in `com.buddyapps.kokerqualizer`). Built in pure Java against the Android Framework (API 28 minimum, API 36 target / Android 9–16) with zero third-party SDKs, zero ads, and zero trackers.

Audio Equalizer Pro by Purdy Design is a modified version of [Kokerqualizer](https://github.com/StallionNz/kokerqualizer) by StallionNz, used under the Apache License 2.0 (see [NOTICE](NOTICE) and the in-app **Licenses and credits** screen).

## Project status

All 40 findings from the [2026-12-04 audit](docs/AUDIT-2026-12-04.md) are closed and every milestone in
the [roadmap](docs/ROADMAP.md) is done. One finding is **deliberately partial**: P2-1 records
recoverable failures in the engine, store, sleep timer and Health Check, while a few UI-layer catches
stay silent on purpose. `MainActivity` finished at 626 lines with ten controllers, and the drawer's
`DrawerPanels.Host` callback surface stays in the activity by design.

See the [changelog](CHANGELOG.md) for recent changes and the [release guide](docs/RELEASING.md) for versioning, release targets, and verification.

## Features

- **Audio DSP Engine (`DynamicsProcessing`)**
  - Switchable **5-band / 10-band / 15-band Pro** EQ with **ISO** (`31 Hz – 16 kHz`), **Car Sub** (`25/45/80 Hz...`), and **15-band 2/3-octave studio** layouts
  - **±18 dB** gain range with **Smart Auto-Gain**, **Volume-Aware Auto-Loudness**, and **Anti-Clipping Limiter**
  - True **3-band Multiband Compressor (`Punch MBC`)** (Low / Mid / High) with automatic two-tier HAL fallback
  - **Bass Boost** with per-preset character (**Tight**, **Deep**, **Boomy**), **Preamp**, **3D Virtualizer**, **L/R Stereo Balance**, **Acoustic Space Reverb** (`Studio`, `Club`, `Hall`, `Cabin`), **Center Stereo Image** mode (single speaker / earbud), and instant **A/B Flat** compare
  - **Dual Audio Hook Mode** (active media sessions + global output mix fallback)
- **AMOLED Neon Green Deck & Custom Canvas Controls**
  - Electric **Neon Shocking Green (`#39FF14`)** default theme with customizable per-preset neon glow colors
  - Switchable **Vertical Sliders** and **Draggable Smooth Spline Curve**, **Smooth Brush** swipe painting, **double-tap to zero**, **long-press 0.1 dB fine tuning**, **2D X/Y Sound Morph Pad**, **Preset Lock**, **Undo/Redo**, **Restore Factory Presets**, and smoothly animated preset transitions
  - **Guided 7-Step Speaker & Car Calibration Wizard** that plays stepped tones and auto-builds a compensated preset
  - **Mic Measurement Assistant** that plays six seconds of pink noise, listens with the microphone, and suggests a conservative per-band correction as a new preset (cut-only by default; speaker, room and microphone are mixed in the result, so it is a starting point rather than a calibrated measurement)
  - **Measurement history** that keeps the last five applied measurements and lets you reload one or compare it A/B against the preset that was active before measuring, following the preset's current name and dropping rows whose preset was deleted
  - Live **Spectrum Bars**, **Oscilloscope Wave**, and **Stereo L/R VU Meter + Clip LED** visualizer with **bass-reactive card glow**
  - Symmetrical 2×3 **Retro Hi-Fi Rotary Knob Rack** with subtle haptic feedback
<!-- 2026-12-08: the floating orb is switched off (Features.FLOATING_ORB) and SYSTEM_ALERT_WINDOW removed for Google Play.
- **Floating 3D Orb Companion**
  - System-wide floating 3D crystal glass orb with depth-of-field bokeh stardust that forms a pulsating glowing **K**, snaps to screen edges, sleeps when the screen is off, and pops open a floating AMOLED control card over any app
-->
- **Pro screen (Dec 2026)**
  - Volume, Equalizer, Presets and Player tabs in dark brushed metal with one accent colour (swatches plus a hue slider)
  - Ten built-in genre presets written for this app, favourites, search and sort
  - **Podcasts**: open **Player → Podcasts → Add RSS feed** to subscribe to a public HTTPS audio feed. Tap an episode to listen through the EQ. Listening positions are saved on the device.
  - **Music player**: the phone's music library, folders, picked files and internet radio (Radio Browser directory), played through the equalizer, with a big now-playing view
- **Adaptive Car Mode & Device Automation**
  - Adaptive portrait & landscape dash with giant pinned preset tiles, **🛣 Highway Boost (+3 dB)**, toggleable live visualizer backdrop, keep-screen-on, and native `MediaSession` Now Playing + song skip controls
  - Per-Bluetooth-device **Auto-Start**, assigned preset, optional **connect media volume**, and auto-launch Car Mode
  - **Wired & USB-C headphone/DAC** auto-switching + automatic return to your **Phone Speaker** preset on disconnect
  - Quick Settings Tile, interactive persistent notification, and Home Screen widget
<!-- 2026-12-07: in-app YouTube player removed.
- **In-App YouTube Playlists & Calibration Tools**
  - Multi-playlist live YouTube sync on startup & every 15 minutes, built-in player with auto-fallback for embed-restricted tracks, persistent Google sign-in cookies, and Car Mode sync
-->
- **Calibration Tools**
  - Built-in **Sound Test Suite** (20 Hz – 20 kHz sine tones, quick sub buttons, auto sub/full sweeps, Pink noise, and L/R speaker check)
  - One-tap **Audio Health Check** for DSP, permissions, battery keepalive, and Samsung Dolby/SoundAlive settings
  - **JSON Preset Backup, Restore & Android Share**

## Installation (Standalone APK)

<!-- 2026-12-08 old steps (upstream release page):
1. Download `kokerqualizer-v2.0.3.apk` from the [GitHub Releases](https://github.com/StallionNz/kokerqualizer/releases) page.
2. Open the APK on any Android 9+ device and allow installation from your browser or file manager if prompted.
3. Verify the APK integrity against `SHA256SUMS.txt` attached to the release.
4. *(Samsung tip)* Turn off Samsung's built-in **Dolby Atmos / Equalizer** in Android Sound settings if it competes with Kokerqualizer, and open **Audio Health Check** inside the app to enable optional permissions (Mic for live visualizer, Bluetooth for car auto-start, Appear on top for the 3D orb, Notification access for song skip).
-->
1. For a published build, open [GitHub Releases](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/releases) and download the APK and `SHA256SUMS.txt` from the same release.
2. Verify the APK with `sha256sum -c SHA256SUMS.txt`, then open it on your Android 9 or newer device. Allow installation from your browser or file manager if prompted.
3. For a branch build, open the matching successful **CI** run under **Actions** and unzip the `audio-equalizer-pro-apk` artifact.

An in-place upgrade requires the same package ID and signing certificate, and a higher Android version code. See the [release guide](docs/RELEASING.md#install-and-upgrade).

A build without the release-key secrets is signed with a debug key: fine for testing, not for the Play Store. See [docs/BUILDING.md](docs/BUILDING.md#release-signing-in-ci).

<a id="permissions-explained"></a>
## Permissions Explained

| Permission | Purpose |
|---|---|
| `MODIFY_AUDIO_SETTINGS` | Applies real-time DSP equalizer, MBC, bass boost, and limiter |
| `RECORD_AUDIO` *(optional)* | Captures live audio mix FFT/waveform for Spectrum, Wave, VU & reactive glow, and records six seconds of pink noise for the Mic Measurement Assistant (analysed in memory only; never stored or uploaded) |
| `BLUETOOTH_CONNECT` *(optional)* | Lists paired car stereos/speakers for automatic profile & volume switching |
| `POST_NOTIFICATIONS` *(optional)* | Persistent preset/bypass notification controls |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keeps DSP processing active reliably in the background |
| `RECEIVE_BOOT_COMPLETED` | Optional start-on-boot |
| `INTERNET` | Radio Browser station directory, station logos and streams, public podcast RSS feeds and episode streams, and public Suno video previews you load |
| `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (≤ Android 12) *(optional)* | Music player: lists the music on the device, read only |

<!-- 2026-12-08: removed with the floating orb. | `SYSTEM_ALERT_WINDOW` *(optional)* | Displays the floating 3D Orb companion over other apps | -->
<!-- 2026-12-08: removed with Car Mode's GPS speed feature. | `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` *(optional)* | Car Mode GPS speed pill and speed-linked highway boost only; never stored or sent | -->

Each permission is optional unless marked otherwise, and decline paths are documented in
[docs/PRIVACY.md](docs/PRIVACY.md#everything-else-the-app-can-see-and-why). The list above is exactly
what `AndroidManifest.xml` declares (2026-12-07: `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` was removed; `INTERNET` was removed and then added back for the music player's Radio tab; 2026-12-08: `SYSTEM_ALERT_WINDOW` and both location permissions were removed with the floating orb and Car Mode GPS speed) — `ACCESS_NETWORK_STATE` was removed in the audit response
([P1-5](docs/AUDIT-2026-12-04.md#p1-5)).

<a id="support-matrix"></a>
## Support matrix

Generated from [`app.properties`](app.properties) by `tools/readme-versions.sh`. CI fails when this
block and the build configuration disagree, so the published levels are the ones the APK is actually
built against ([audit P4-5](docs/AUDIT-2026-12-04.md#p4-5)). Android 9 is the minimum supported version. Device verification is tracked per release.

<!-- versions:start -->
| | |
|---|---|
| Version | 1.0.0-beta.13 (`versionCode` 59) |
| Min SDK | 28 |
| Target SDK | 36 |
| Compile SDK | 36 |
<!-- versions:end -->

## Building From Source

Audio Equalizer Pro uses plain Java 8 and the standard Android 36 SDK (`android.jar`, `aapt2`, `d8`, `apksigner`) with no Gradle dependency. The full pipeline — compile, dex, align, sign, verify, checksum — is documented step by step in **[docs/BUILDING.md](docs/BUILDING.md)**.

```bash
# Requires OpenJDK 17+, Android build-tools (aapt2, d8, zipalign, apksigner), and the
# platform android.jar named by compileSdk in app.properties.
export ANDROID_HOME=$HOME/android-sdk
./build-apk.sh                     # installable (debug key on first run); KEYSTORE=… signs a release

# Project layout:
#   AndroidManifest.xml
#   app.properties                                  ← versionCode / versionName / minSdk / targetSdk / compileSdk / applicationId
#   java/com/buddyapps/kokerqualizer/*.java         ← 52 files, no third-party dependencies
#   res/...                                         ← layouts, drawables, values (strings/colors/theme)
#   tests/KokerUnitTests.java                       ← plain-Java harness, not shipped
```

`app.properties` is the single source of truth for the SDK levels: the script passes `minSdk` and
`targetSdk` to `aapt2 link`, so the APK manifest always matches the repository.

## Documentation

Start at the **[documentation index](docs/README.md)**. Every page is cross-linked and every technical
claim traces back to the [2026-12-04 repository audit](docs/AUDIT-2026-12-04.md).

| Document | Contents |
|---|---|
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Module map, state ownership, intent contract, threading model, where to change what |
| [docs/BUILDING.md](docs/BUILDING.md) | Toolchain, manual compile/dex/sign pipeline, release steps, troubleshooting |
| [docs/RELEASING.md](docs/RELEASING.md) | Version numbers, Android SDK targets, release checkpoints, signing, and publishing |
| [docs/TESTING.md](docs/TESTING.md) | What the harness covers, how to run it, what is untested, manual test matrix |
| [docs/PRIVACY.md](docs/PRIVACY.md) | Exactly what is stored, captured and sent — and what can be turned off |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Milestones derived from the audit — all complete |
| [docs/AUDIT-2026-12-04.md](docs/AUDIT-2026-12-04.md) | 40 prioritised findings (P0–P5), all closed, with evidence and what changed (P2-1 partial by design) |

## Contributing & Security

- Contributions are welcome — please read [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md), and use the [PR checklist](.github/PULL_REQUEST_TEMPLATE.md).
- See [CHANGELOG.md](CHANGELOG.md) for release notes and [SECURITY.md](SECURITY.md) for security reporting.
- Before changing audio or state code, skim [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#deliberate-constraints) — several constraints there are intentional.

## License

Licensed under the [Apache License, Version 2.0](LICENSE). See [NOTICE](NOTICE) for attribution (the app shows both under ⋮ > **Licenses and credits**); the
provenance of the built-in Auto-EQ profile curves is tracked in
[audit finding P4-6](docs/AUDIT-2026-12-04.md#p4-6).
