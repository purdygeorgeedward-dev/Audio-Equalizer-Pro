# Audio Equalizer Pro developer handoff

The full handoff and the developer journal live on the docs branch
[`docs/developer-handoff-2026-12-11`](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/docs/developer-handoff-2026-12-11/docs/DEVELOPER_HANDOFF.md). Read that first.

Current build (2026-12-13): **1.0.0-beta.23**, versionCode **70**, source `0bb7eb1`, target branch
`release-1.0.0-beta.23`, [CI #36](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49126788617)
(APK and signed `.aab`). Next build takes versionCode **71**. Build steps: [RELEASING.md § Every build](RELEASING.md#every-build).

Pushed to main since beta.23, not built yet (2026-12-13):
- `8261e36` Radio: station search and Full screen share one row (`ProPlayerPage.buildTable`, `syncExpandedListBar`).
- `4293700` Default EQ preset is Headphones (was Car Bass) for new installs and settings resets (`EqStore.Settings`).
- `831347f` Podcasts: cover grid tiles no longer flicker (image caches sized for the screen, `artCacheBytes`; an arriving image updates only its tiles) (`PodcastsPage`).
