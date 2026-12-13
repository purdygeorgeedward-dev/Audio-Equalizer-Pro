# Audio Equalizer Pro developer handoff

New sessions start here. The journal and older handoff live on the docs branch [`docs/developer-handoff-2026-12-11`](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/tree/docs/developer-handoff-2026-12-11/docs).

## Current state (2026-12-13, 8:40 AM MT)

- **Latest build:** 1.0.0-beta.23, version code **70**, from main at [`0bb7eb1`](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/commit/0bb7eb1ce4f09be396eacee899e6a6c74da67343). Release target branch `release-1.0.0-beta.23`. [CI #36](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49126788617) passed: release-signed APK and signed app bundle (.aab), 377 unit assertions. Notes: [docs/releases/v1.0.0-beta.23.md](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/releases/v1.0.0-beta.23.md). Tag `v1.0.0-beta.23` and the GitHub release are the owner's to make.
- **Next version code:** 71 (see the version code rule in [docs/RELEASING.md](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/RELEASING.md)). The Visualizer Test build below also claimed 71 on Dec 11; no CI run in the repo shows it, so the owner decides.
- **How a build is done:** the "Every build" checklist at the top of docs/RELEASING.md. Builds run only when the owner asks (CI has only Run workflow). Every push gets `[skip ci]` and a dated docs/PUSH_LOG.md entry.
- **In beta.23:** playlist text down to 7 sp, pinch fixed (rounding had cancelled it), the full-screen editor follows the size and its headings shrink, no minimum column width, 2 dp editor margins; folded top opens on a downward swipe on the fold bar.
- **Open, waiting on the owner:**
  - Playlist editor: sideways scroll for long folder names, a way up one folder, remove a bottom equalizer button. Not found in the editor as built; waiting on his screenshot.
  - App launch asking for all permissions (notifications, microphone, music files, Bluetooth): proposed Dec 12, no yes yet.
  - One shared Now Playing display for music, radio and podcasts: proposed, he paused it ("I can't do this now").
  - Phone checks he owes: EQ at every podcast speed; downloads.
  - Google Play: closed test (12 testers, 14 days) waits until the app is finished; the special-use EQ service declaration and demo video are owed.
- **Owner's working rules:** nothing changes in the repo without his approval of that change, but an ordered change is sent, not held. Anything not cleared for commercial use is pulled. Comment out old code with a date (license pulls are deleted). Never write "not tested on a phone" in release notes. No emojis; don't address him by name.

