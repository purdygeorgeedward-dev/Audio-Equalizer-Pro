# Privacy

<!-- 2026-12-08 renamed; old: "Kokerqualizer is a local audio tool." -->
Audio Everything Pro is a local audio tool. It has no backend, no account, no analytics and no advertising
identifier. This page states exactly what is touched, so the claim is checkable against the source
rather than taken on trust.

Related: [Security policy](../SECURITY.md) · [Architecture](ARCHITECTURE.md) · [Audit](AUDIT-2026-12-04.md) · [README permissions](../README.md#permissions-explained)

## Summary

| | |
|---|---|
| Server operated by the project | **None** |
<!-- 2026-12-13 old: | Telemetry, analytics, crash reporting | **None** — no SDKs of any kind are linked | -->
| Telemetry, analytics, crash reporting | **None** from the project. The only SDK linked is Google Play Billing (subscriptions, 2026-12-13); see [Subscriptions](#subscriptions) |
| Data sold or shared | **Nothing.** Searches and media requests go directly to the services described below. |
| Data leaving the device | **None of yours.** The Player sends the search words you type to the radio and podcast directories, and fetches feeds, artwork and streams you choose (see [Network](#network)) |
| Data stored | Presets, settings, automation rules — in private app storage, excluded from backup |
| Account required | No (a subscription is bought with your Google Play account, through Google Play) |
| Ads | No |

<!-- 2026-12-07 (later), superseded by the row below: | Data leaving the device | **None** — the app has no network permission (2026-12-07: the in-app YouTube player and playlist sync were removed) | -->

The Now Playing podcast image cache can retain a higher-resolution publisher image (up to 1200 px) alongside the thumbnail, within the existing 100 MB artwork cache. No new destination or personal data is introduced.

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

<!-- 2026-12-11: was "`RECORD_AUDIO` has exactly two uses, both on-device:" -->
`RECORD_AUDIO` has four uses, all on-device:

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
3. **Loudspeaker (test)** (added Dec 11, 2026) — only while you hold the button, the microphone is
   read through `AudioRecord` and played straight back out through `AudioTrack` and the EQ, a few
   milliseconds of audio at a time. Nothing is kept, written to a file, or sent anywhere. It stops
   when you let go, close the panel, or leave the app (`onPause`).
4. **Noise alignment (experimental)** — only after selecting Record or Play inverse in the overflow-menu tool. A user-selected sample (six seconds by default) is analyzed locally for a stable periodic component; only its averaged waveform is retained in RAM while the dialog is open. During playback the microphone is used to measure residual level, not fed to output. No audio, profile or microphone data is saved or transmitted. Closing the dialog or leaving the app stops the experiment.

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

The music player uses `INTERNET` for **Radio** and public podcast feeds and episode streams. The app has no project server or telemetry.

<!-- 2026-12-11: merged with feature/butterchurn-visualizer. The branch's Apple Podcasts directory,
online album cover lookup (MusicBrainz / Cover Art Archive) and Suno paragraphs no longer apply:
the directory is now Podcast Index, cover lookup is left off, Suno video was deleted in beta.15. -->
Podcasts uses [Podcast Index](https://podcastindex.org/) for Discover search and the popular list.
The search words you submit (only when you tap Search or submit from the keyboard), the app's
user agent (`AudioEverythingPro/<version>`) and the app's own Podcast Index API key go to
Podcast Index. No account, subscriptions or listening history is sent. Builds made without a
Podcast Index key make no directory requests and say search isn't set up.

<!-- 2026-12-12: online cover lookup is available again (off by default). -->
Album and single cover lookup is on by default. Turn it off in Player > Settings > Look up missing
covers online. While enabled, a local track with no embedded cover sends its artist and album (or
single) title to
[MusicBrainz](https://musicbrainz.org/), with the app's user agent
(`AudioEverythingPro/<version>` and the project's GitHub address), and its cover image is loaded
from the [Cover Art Archive](https://coverartarchive.org/). No audio, file paths or account data
is sent. Covers are kept in memory only.

Show artwork comes from each publisher's own public feed and image host, over http or https. Show
covers and episode images are saved as small WebP files in the app's cache folder (refreshed after 30
days, 100 MB at most; Android may clear them). Episodes you download are saved in the app's own
storage for offline play until you delete them.
<!-- 2026-12-13 old: ... over http or https, and is cached in memory. --> Selecting a show opens its public feed (http or https) directly from its
publisher. Episodes play from the publisher, and subscriptions and listening positions are stored on
your device.

<!-- 2026-12-13: removed "The app does not look up album covers online. Local tracks show their
embedded art or the placeholder." It contradicted the optional cover lookup above (back since
1.0.0-beta.19, off by default). -->
With the lookup off, local tracks show their embedded art or the placeholder.

When you open Radio, search, or tap a station, the app makes these requests:

1. **Station directory:** [Radio Browser](https://www.radio-browser.info/), a free community
   directory, over HTTPS. The app looks up the directory's servers by DNS, then sends your search
   words (or nothing, for the popular list) and a plain user agent (`AudioEverythingPro/<version>
   (Android)`). When you play a station it calls the directory's `/json/url/<station>` endpoint,
   which the directory uses to count plays. No account, ID or device data is sent.
2. **Station logos** (added back 2026-12-14): each station's own logo address, as listed in the
   directory (KROQ 106.7 has an explicit publisher artwork URL on Audacy's Castfire image host).
   When browsing Radio, the app downloads the 100 highest-voted working directory entries and
   periodically refreshes this compressed local snapshot (once daily when opened). It fetches their
   available logos in the background, and keeps compressed raster logos in the private cache (up to
   16 MiB total, 128 KiB per image, 512 px maximum); PNG, WebP or JPEG is selected by encoded size,
   with JPEG excluded for alpha-bearing artwork. This does not cache audio or send personal data.
   Clearing the app's cache removes the snapshot and images.
3. **The stream itself:** from the station's own server. Many stations only stream over plain
   `http`, so the app allows cleartext connections (`res/xml/network_security_config.xml`).

Any of these servers sees your IP address, as with any web request. The player only plays: it never
records, downloads or saves a stream. Favorites and stations you add are stored in private app
storage.

## Subscriptions

<!-- 2026-12-13: added with the Google Play Billing Library. -->
The app is sold as a Google Play subscription (all or nothing, 2026-12-13) (product `audio_eq_pro`, monthly or yearly).
The purchase happens in Google Play's own screen; the app never sees your card, name or email.
The app links Google's [Play Billing Library](https://developer.android.com/google/play/billing),
which talks to the Play Store app on your device to list the plans, start a purchase, and check
whether you are subscribed. Google's privacy policy covers what Google Play records about the
purchase. The app stores only two values in private storage (`pro_subscription`): whether the last
check found an active subscription, and when that check ran, so the app still knows on a start with
no connection. The library adds the `com.android.vending.BILLING` permission. Cancel or change a
plan any time in Google Play (the app's ⋮ › Subscription › Manage subscription opens that page).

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
| Notification access | Read the current media session for Now Playing / skip controls; lets the Player follow, show and control another app's playback when the built-in player is idle | Yes — permission never granted |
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

- **JSON backup / share** writes presets to a file you pick (typically `Downloads/Audio Everything Pro/` (`Downloads/Kokerqualizer/` before 2026-12-08)) or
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
