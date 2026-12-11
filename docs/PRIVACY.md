# Privacy

<!-- 2026-12-08 renamed; old: "Kokerqualizer is a local audio tool." -->
Audio Equalizer Pro is a local audio tool. It has no backend, no account, no analytics and no advertising
identifier. This page states exactly what is touched, so the claim is checkable against the source
rather than taken on trust.

Related: [Security policy](../SECURITY.md) · [Architecture](ARCHITECTURE.md) · [Audit](AUDIT-2026-12-04.md) · [README permissions](../README.md#permissions-explained)

## Summary

| | |
|---|---|
| Server operated by the project | **None** |
| Telemetry, analytics, crash reporting | **None** — no SDKs of any kind are linked |
| Data sold or shared | No data sold. Searches and media requests go directly to the services described below. |
| Data leaving the device | The Player contacts radio and podcast services for searches and playback, and loads Suno video links you choose (see [Network](#network)) |
| Data stored | Presets, settings, automation rules — in private app storage, excluded from backup |
| Account required | No |
| Ads | No |

<!-- 2026-12-07 (later), superseded by the row below: | Data leaving the device | **None** — the app has no network permission (2026-12-07: the in-app YouTube player and playlist sync were removed) | -->

## What is stored, and where

All of it is `MODE_PRIVATE` `SharedPreferences` JSON, readable only by the app (and by root or a
debug build). `android:allowBackup="false"` means it is **not** included in cloud or adb backups.

| Stored | File | Why |
|---|---|---|
| Equalizer presets, their colours/tags/notes | `kokerqualizer_prefs` → `presets_json` | Your tuning |
| Global DSP settings | `kokerqualizer_prefs` → `settings_json` | Last-used configuration |
| Bluetooth device rules | `kokerqualizer_prefs` → `bt_rules_json` | Auto-start per car/stereo |
| Per-app preset rules | `kokerqualizer_prefs` → `app_rules_json` | Switch presets per music app |
| Widget authentication token | `koker_widget_auth_prefs` → `token` | Proves widget broadcasts came from this app ([WidgetActionAuth](../java/com/buddyapps/kokerqualizer/WidgetActionAuth.java)) |
| Measurement history | `kokerqualizer_measure_prefs` → `history_json` | Last five applied measurements: preset id/name, the preset active before measuring, cut/boost summary and time. No audio. Rows are reconciled with the preset library when shown, so a rename is picked up and a deleted preset's row is removed ([MeasurementHistory](../java/com/buddyapps/kokerqualizer/MeasurementHistory.java)) |

<!-- 2026-12-07 removed with the YouTube player:
| YouTube playlists, playback state, history, queue | `kokerqualizer_yt_prefs` → `*_json` | Resume and recent tracks |
-->

Bluetooth **MAC addresses** are stored in the rules so the app can recognise your car. Downloads
backups deliberately omit raw MACs (2.0.2 changelog). Deleting app data or uninstalling removes
everything listed above.

Diagnostics never touch the disk or the network. [`KokerLog`](../java/com/buddyapps/kokerqualizer/KokerLog.java)
([audit P2-1](AUDIT-2026-12-04.md#p2-1)) keeps at most 40 recent recoverable errors — a tag, a short
message and an exception class — in RAM for the life of the process, so the Audio Health Check can
show why an effect failed. It is cleared when the process dies, is not exported, and is never sent
anywhere. `Logcat` output is emitted only when the system log level or the debug flag allows it.

<a id="microphone--audio-capture"></a>
## Microphone / audio capture

`RECORD_AUDIO` has exactly two uses, both on-device:

1. **Visualiser** — Android's `Visualizer` API delivers a derived waveform/FFT of the current output
   mix. The app does not receive raw samples from it and does not buffer or transmit what it gets.
2. **Mic Measurement Assistant** — when you start a measurement, the app plays six seconds of pink
   noise through the current output and records the microphone through `AudioRecord` to compute a
   correction curve. The PCM samples live in memory for the duration of the run (a few hundred
   kilobytes of FFT frames), are reduced to ten band levels, and are released when the run ends.
   Nothing is written to a file, to preferences, to another app or to the network. The result is
   shown on screen; saving it stores only the resulting preset gains, never the audio. Creating the
   preset also adds one small history entry (preset id and name, the preset that was active before
   measuring, the cut/boost summary and a timestamp) so the result can be reloaded and compared A/B;
   that entry contains no audio and can be deleted from the panel.

Implementation: [`MeasurementAnalyzer`](../java/com/buddyapps/kokerqualizer/MeasurementAnalyzer.java)
and [`MicMeasurementSession`](../java/com/buddyapps/kokerqualizer/MicMeasurementSession.java),
described in [Architecture](ARCHITECTURE.md#measurement-assistant). The measurement is stopped on
`onPause`, on leaving the panel and on `onDestroy`, and the previous EQ on/off state is restored.

The permission is optional: decline it and the app works, the visualisers stay flat and the
measurement panel explains what it needs. See [audit P2-5](AUDIT-2026-12-04.md#p2-5) — capture
currently keeps running when nothing is watching, which is a battery issue rather than a privacy
one.

## Network

<!-- 2026-12-07 (later): superseded by the Radio section below.
The app makes no network requests and declares no network permission (2026-12-07). The in-app
YouTube player and playlist sync, which were the only network users, were removed along with the
`INTERNET` permission. There is no server owned by the project and no telemetry.
-->

The music player uses `INTERNET` for **Radio**, public podcast feeds and episode streams, and optional Suno video previews. The app has no project server or telemetry.

In the personal-test build only, **Look up missing covers** defaults off. Enabling it sends the
artist and album (or artist and song title for a single) for local tracks with no embedded art to
MusicBrainz. A successful match sends only the release identifier to the Cover Art Archive.
No audio, filenames, file paths, account information, or playlist contents are uploaded. The app
keeps retrieved images in memory and does not alter the music files.

Podcasts uses Apple Podcasts directory metadata for Discover. Selecting Top 20 in Discover fetches the public U.S. chart; submitted search text goes to Apple only when you tap Search or submit from the keyboard. No account, subscriptions, or listening history is sent with these requests. Discover loads visible cover art from the publishers’ public HTTPS feeds and image hosts. Covers are cached in memory; opening Discover does not download episodes. Selecting a show opens its public HTTPS feed directly from its publisher. Episodes play from the publisher, and subscriptions and positions are stored on your device.

When you load a public Suno song link, the app requests that song page and streams the video listed there from Suno’s CDN. The preview is muted and the link stays in memory for the current session.

When you open Radio, search, or tap a station, the app makes these requests:

1. **Station directory:** [Radio Browser](https://www.radio-browser.info/), a free community
   directory, over HTTPS. The app looks up the directory's servers by DNS, then sends your search
   words (or nothing, for the popular list) and a plain user agent (`AudioEqualizerPro/<version>
   (Android)`). When you play a station it calls the directory's `/json/url/<station>` endpoint,
   which the directory uses to count plays. No account, ID or device data is sent.
2. **Station logos:** each station's own logo address, as listed in the directory. Kept in memory
   only (Settings › Clear station logos empties it).
3. **The stream itself:** from the station's own server. Many stations only stream over plain
   `http`, so the app allows cleartext connections (`res/xml/network_security_config.xml`).

Any of these servers sees your IP address, as with any web request. The player only plays: it never
records, downloads or saves a stream. Favorites and stations you add are stored in private app
storage.

## Music library

`READ_MEDIA_AUDIO` (Android 13+) or `READ_EXTERNAL_STORAGE` (Android 12 and older) lets the player
list the music already on the device. It is asked for only when you tap Add › Whole music library or
open Folders, it is read only, and nothing leaves the device. Files you pick with Add › Pick files…
need no permission.

<!-- 2026-12-07: previous Network and Cookies sections, kept for history:
## Network

The app makes network requests in exactly two situations, both user-initiated or user-configured:

1. **In-app YouTube player** — a `WebView` loads YouTube/Google pages over HTTPS. Those pages are
   third parties; Google's own privacy policy applies to them.
2. **Playlist sync** — the app fetches the public playlist pages you added, over HTTPS, to read track
   lists. These requests carry **only the WebView cookies for the exact host being fetched**
   ([audit P1-4](AUDIT-2026-12-04.md#p1-4) closed), so a sync never forwards another site's session.

There is no other endpoint. The app does not call a server owned by the project, does not phone home on
start, and does not sync presets anywhere.

`INTERNET` is the only network permission declared. `ACCESS_NETWORK_STATE` was removed after
[audit P1-5](AUDIT-2026-12-04.md#p1-5), because nothing in the app ever read connectivity state.

## Cookies

YouTube sign-in state lives in Android's standard `WebView` `CookieManager`, on-device only. Signing
out of YouTube inside the player, or clearing app data, removes it. Nothing copies those cookies off
the device.

Cookies are written to disk on lifecycle boundaries only (activity pause/stop, app shutdown), not on
every page load, after [audit P1-4](AUDIT-2026-12-04.md#p1-4).

<a id="everything-else-the-app-can-see-and-why"></a>-->

## Everything else the app can see, and why

| Capability | Why it exists | Can you turn it off |
|---|---|---|
| Notification access | Read the current media session for Now Playing / skip controls | Yes — permission never granted |
| Bluetooth | List paired car stereos for automation | Yes |
| Boot completed | Restore the effect after reboot | Yes — no automation set, no action |

<!-- 2026-12-08: removed (Car Mode GPS speed switched off). | Location (coarse + fine) | GPS speed pill and speed-linked highway boost in Car Mode | Yes; Car Mode works without it | -->
<!-- 2026-12-08: removed (floating orb switched off). | Display over other apps | Floating 3D orb | Yes | -->
<!-- 2026-12-07: permission removed; row kept for history:
| Ignore battery optimizations | Keep DSP alive in the background | Yes |
-->

<!-- 2026-12-08 old (location permissions removed; Car Mode GPS speed switched off in Features.java):
Location is the one worth calling out: it is used for speed only, never stored, never sent anywhere,
and only while Car Mode is open ([`CarExtrasHelper`](../java/com/buddyapps/kokerqualizer/CarExtrasHelper.java)).
-->
Since 2026-12-08 the app asks for no location permission: Car Mode's GPS speed feature is switched off.

## Exports and sharing

- **JSON backup / share** writes presets to a file you pick (typically `Downloads/Audio Equalizer Pro/` (`Downloads/Kokerqualizer/` before 2026-12-08)) or
  hands them to another app via the share sheet. That file leaves the app's sandbox and is no longer
  protected by `MODE_PRIVATE` — treat it as public once exported.
- **Share codes** (`KOKER1:…`) encode a preset into a string. Anyone you send it to gets the preset;
  nothing else travels with it.

## Children and sensitive data

The app collects no personal data, has no accounts, no messaging and no user-generated content, so no
special category data is processed. Nothing here is directed at children.

## Changes to this policy

Material changes will be stated in [CHANGELOG.md](../CHANGELOG.md) under the release that makes them,
and this page is versioned with the source. If the app ever adds telemetry, a backend or an ad SDK,
this document and the "zero trackers" claim in [README.md](../README.md) change in the same commit.

## Contact

Security issues: [SECURITY.md](../SECURITY.md) (private advisory, not a public issue).
General privacy questions: open an issue using the repository's issue templates.
