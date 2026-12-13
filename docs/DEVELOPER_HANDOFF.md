# Audio Equalizer Pro developer handoff

Updated 2026-12-13. Read this first if you are a new session, a new developer or another AI picking up
the work. It lives on the `docs/developer-handoff-2026-12-11` branch; every other document is read
from **main** (links below go to main). The previous version of this file (Visualizer Test era) is
commit `bcacbbc` on this branch.

## Purpose

Audio Equalizer Pro is a paid Android equalizer for Google Play, published under Purdy Design. It
started from Kokerqualizer ([StallionNz/kokerqualizer](https://github.com/StallionNz/kokerqualizer),
Apache 2.0, `DynamicsProcessing`). The owner's goal: a great equalizer with a polished screen that
matches the owner's mockups exactly (dark brushed metal, accent glow; default accent `#FF931F`, hue 31, since 2026-12-13).
A built-in music, radio and podcast player sits in the Player tab, but the equalizer comes first.

## Where things stand

| | |
|---|---|
| Last build | **1.0.0-beta.27**, versionCode **74**, built 2026-12-13 10:08 AM MT, [CI #40](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49138143903) (APK and signed `.aab`, 388 assertions), source `09c65dd`, target branch `release-1.0.0-beta.27`. Its release notes cover everything since beta.26. Next build takes versionCode 75 |
| main now | `fd0088e` (2026-12-13, not built): chosen Player sub-tab is halo only, no lit fill or border (docs `12b266a`). Before it, `111a444`: full screen Done shows two down arrows (docs `b70fd0c`). Before it, `14a1f16`: Radio rows have no radio icon (docs `d78fb69`). Before it, `51bc583`: Radio Starter Dial label and Station / Location header bar removed, old code commented out; starter stations still list. Docs `6cccc0e`. Claude sessions cannot create GitHub releases (API 403, tried for beta.26); tags and releases stay the owner's |
| Next build | versionCode **74**; version name is the owner's call (1.0.0-beta.27 follows the pattern) |
| Play Store | Not uploaded. Closed test needs 12 testers for 14 days. The owner holds the first `.aab` upload until the app is finished. Play Console declaration for the special-use `EqService` and a demo video are still owed |
| Phone | The owner tests on a Galaxy A26 |

## The owner's rules for working here

These are the owner's words or close to them. Only what the owner calls a rule is a rule; the rest is
how the owner wants the work done.

- **Rule:** "Don't make changes without approval." No code change, push or build unless the owner approved that specific change. When the owner says "make that change", do it; don't hold it back.
- **Rule:** "Anything not okayed for commercial use gets pulled." Check every third-party library, asset and service against its current license and terms before using it. Items not cleared for a paid app are deleted outright (no retired copies), with one short line in the notes.
- "Stop waiting on my answer." Make small calls yourself; ask only when a step truly can't go on without the owner. Discuss before starting unasked work; do only what was asked.
- Never rely on general knowledge; research fresh each time.
- Comment out old code with a dated note rather than deleting it (pulled third-party items are the exception). Push with `[skip ci]`; builds run only when the owner asks ("Don't auto build on push").
- Every push gets a dated entry in [docs/PUSH_LOG.md](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/PUSH_LOG.md).
- **Every build updates every document**, this handoff included ([checklist](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/RELEASING.md#every-build)). After every build, report the release notes, push the release target branch and give the APK link.
- Never write "not tested on a phone" in release notes.
- "We don't want to do anything but be a great equalizer." No piracy-like features, nothing that may violate someone's rights. Suno video was dropped over Suno's terms; don't raise it again.
- Player look must match the owner's five player mockups, not just resemble them; accent color instead of fixed orange; no window buttons; rows of buttons touch with no gaps.
- New job, new working thread or session, briefed from these docs, to limit drift.
- No emojis in anything written to the owner.

## How to work in the repository

1. Read, on main: [README](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/README.md), [Architecture](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/ARCHITECTURE.md), [Building](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/BUILDING.md), [Releasing](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/RELEASING.md), [Testing](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/TESTING.md), [Push log](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/PUSH_LOG.md) (newest at the bottom), [CHANGELOG](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/CHANGELOG.md), [Roadmap § Product track](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/ROADMAP.md#product-track).
2. Build has no Gradle: `build-apk.sh` (aapt2, javac, d8, zipalign, apksigner) and `tools/build-aab.sh` (bundletool 1.18.3) with values from `app.properties`. Java package stays `com.buddyapps.kokerqualizer`; installed package is `com.purdydesign.audioequalizerpro`.
3. CI (`.github/workflows/ci.yml`) runs only when started with **Run workflow** on main. It runs the unit harness (`tests/KokerUnitTests.java`, 40 cases, 377 assertions), builds the release-signed APK and `.aab`, and uploads `audio-equalizer-pro-apk` and `audio-equalizer-pro-aab` (kept 14 days).
4. Repository secrets (names only): `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` (`audioeq`), `RELEASE_KEY_PASSWORD`, `PODCASTINDEX_API_KEY`, `PODCASTINDEX_API_SECRET`. Never put key material in the repository or in notes.
5. UI previews: changes are shown to the owner as rendered pictures before or after a push. The Robolectric preview harness is not in the repository; previews are kept in the project files under `audio-equalizer-pro/previews/<change>-<date>/`.
6. AI sessions can push branches but get 403 on tags; tags and GitHub release entries are the owner's.

## Build and release procedure

Follow [Releasing § Every build](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/RELEASING.md#every-build). In short: version commit
(`app.properties`, unique higher versionCode, README version row via `tools/readme-versions.sh`) →
CHANGELOG → Run workflow → push `release-<versionName>` at the version commit → release notes in
`docs/releases/v<versionName>.md` and a row in [releases/README.md](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/releases/README.md) →
push log → every other document whose facts changed → this handoff → report tag, title, target,
notes and the APK and `.aab` links to the owner. Details of the bundle: [Releasing § App bundle](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/RELEASING.md#app-bundle).

### Recent builds and artifacts

| Version | Code | Source | CI | APK | AAB | Artifacts expire |
|---|---:|---|---|---|---|---|
| 1.0.0-beta.26 | 73 | `e758eab` | #39 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49134454982/artifacts/16685086062) | [AAB](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49134454982/artifacts/16684592520) | 2026-12-27 |
| 1.0.0-beta.25 | 72 | `869c594` | #38 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49131927745/artifacts/16683108210) | [AAB](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49131927745/artifacts/16682754250) | 2026-12-27 |
| 1.0.0-beta.24 | 71 | `2303405` | #37 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49130803574/artifacts/16683106599) | [AAB](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49130803574/artifacts/16683375993) | 2026-12-27 |
| 1.0.0-beta.23 | 70 | `0bb7eb1` | #36 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49126788617/artifacts/16681432414) | [AAB](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49126788617/artifacts/16681214102) | 2026-12-27 |
| 1.0.0-beta.22 | 69 | `9266ef4` | #35 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49077037219/artifacts/16660358561) | [AAB](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49077037219/artifacts/16660512971) | 2026-12-27 |
| 1.0.0-beta.21 | 68 | `ecf2d4a` | #33 / #34 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49074960939/artifacts/16659856644) | [AAB](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49075202461/artifacts/16659781528) | 2026-12-27 |
| 1.0.0-beta.20 | 67 | `9134b48` | #32 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49030423753/artifacts/16640004516) | — | 2026-12-26 |
| 1.0.0-beta.19 | 66 | `04702f0` | #31 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/48934405483/artifacts/16599378592) | — | 2026-12-26 |
| 1.0.0-beta.18 | 65 | `f199887` | #30 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/48931019012/artifacts/16597857224) | — | 2026-12-26 |
| 1.0.0-beta.17 | 64 | `b587786` | #29 | [APK](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/48842578987/artifacts/16554013147) | — | 2026-12-25 |

### Tags and GitHub releases (as of 2026-12-13, the owner's to fix)

- `v1.0.0-beta.18`: release is still a **draft**, target main; no `release-1.0.0-beta.18` branch exists.
- `v1.0.0-beta.19`: tag points at `e482e60` (a later notes commit), not the built commit `04702f0`.
- beta.20: tag is named `v.1.0.0-beta.20` (extra dot); it points at the right commit `9134b48`.
- beta.21 to beta.26: no tags or releases yet. Targets `release-1.0.0-beta.21` (`ecf2d4a`), `release-1.0.0-beta.22` (`9266ef4`), `release-1.0.0-beta.23` (`0bb7eb1`), `release-1.0.0-beta.24` (`2303405`), `release-1.0.0-beta.25` (`869c594`) and `release-1.0.0-beta.26` (`e758eab`). beta.26's notes cover everything since beta.23.
- The old handoff named a "Visualizer Test" build, 1.0.0-beta.16-visualizer.10 with code 71, on `feature/butterchurn-visualizer` at `2b75a54`. That branch's `app.properties` says code 62, and no CI run shows a code 71 build. If a code 71 build is installed on the phone, codes 70 and below won't install over it until it is uninstalled. Ask the owner if this matters before choosing the next code.

## Open items (the owner's; nobody starts them without the owner's go-ahead)

| Item | State |
|---|---|
| Playlist editor list, Dec 13: remove the bottom equalizer button | Done. Sideways scroll and up one folder in the Folders view (`2426599`, beta.24). The bottom equalizer button was the Player EQ sub-tab's OPEN EQUALIZER; the whole sub-tab was deleted in `6b83347` (not built). Previews in `previews/playlist-editor-2026-12-13/` and `previews/folders-view-2026-12-13/` |
| Permissions at first launch (notifications, microphone, music files, Bluetooth) | Proposed 2026-12-12, not approved |
| One shared Now Playing view for music, radio and podcasts | Proposed 2026-12-12, not approved |
| Cover tap-to-expand for podcasts | Music is done (beta.21); podcasts not approved |
| Switch back to the Timbre DSP base | The owner said on 2026-12-07 "We should have stuck with Timbre DSP"; undecided |
| Echo or delay effect | Needs its own audio engine; not started |
| Phone checks owed by the owner | EQ at every podcast speed; podcast downloads |
| beta.16: Settings page squashed, spectrum still while Suno plays in a browser | The owner chose to check newer betas first |
| MusicBrainz cover lookup | Off by default. MetaBrainz Stealth Start-Up plan applied for (pending); the $0 tier covers the closed test, a public release needs a paid plan |
| Google Play | Special-use service declaration and demo video; closed test (12 testers, 14 days); first `.aab` upload when the owner says the app is finished |
| Release notes for beta.17 and beta.18 | No notes files exist; offered earlier, no answer |

See the [journal](DEVELOPER_JOURNAL.md) for the day-by-day history.
