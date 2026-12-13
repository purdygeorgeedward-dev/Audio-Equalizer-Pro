# Audio Equalizer Pro developer handoff

The full handoff and the developer journal live on the docs branch
[`docs/developer-handoff-2026-12-11`](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/docs/developer-handoff-2026-12-11/docs/DEVELOPER_HANDOFF.md). Read that first.

Current build (2026-12-13): **1.0.0-beta.24**, versionCode **71**, source `2303405`, target branch
`release-1.0.0-beta.24`, [CI #37](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49130803574)
(APK and signed `.aab`, 386 assertions). Next build takes versionCode **72**. Build steps: [RELEASING.md § Every build](RELEASING.md#every-build).

Pushed to main since beta.24, not built yet (2026-12-13):
- `e8cc71c` Orange swatch is the hue 31 default `#FF931F` (was `#FF6600`); a saved old Orange moves to it (`tools/gen-accent-themes.py`, `AccentThemes`, `accent_themes.xml`, `EqStore.OLD_ORANGE_SWATCH`).

In beta.24 (everything pushed to main since beta.23). Not in it: the Player EQ sub-tab removal (written in another thread, not pushed).
- `8261e36` Radio: station search and Full screen share one row (`ProPlayerPage.buildTable`, `syncExpandedListBar`).
- `4293700` Default EQ preset is Headphones (was Car Bass) for new installs and settings resets (`EqStore.Settings`).
- `831347f` Podcasts: cover grid tiles no longer flicker (image caches sized for the screen, `artCacheBytes`; an arriving image updates only its tiles) (`PodcastsPage`).
- `2426599` Folders view works like the playlist: shared playlist text size and pinch, no column minimum, Full screen with 2 dp margins, folder tree one level at a time with Up one folder, sideways drag slides long names (`ProPlayerPage`, `PlaylistColumnLayout.folders()`, `TableRow.titleShift`).
- `54a47f6` New Bluetooth device rules, the five built-in per-app rules and the rule fallbacks default to Headphones too (`EqStore`).
- `5cc24fd` Default accent hue 31 `#FF931F` (was hue 35 `#FFA21F`; a saved old default follows it) and a rainbow wheel on both Accent color buttons (`EqStore`, `styles.xml`, `accent_themes.xml`, `ProWidgets.AccentWheelDrawable`, `RoutingAndSettingsPanels`, `ProPlayerPage`).
