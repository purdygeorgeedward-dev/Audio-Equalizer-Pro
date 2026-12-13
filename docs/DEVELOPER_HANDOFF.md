# Audio Equalizer Pro developer handoff

The full handoff and the developer journal live on the docs branch
[`docs/developer-handoff-2026-12-11`](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/docs/developer-handoff-2026-12-11/docs/DEVELOPER_HANDOFF.md). Read that first.

Current build (2026-12-13): **1.0.0-beta.25**, versionCode **72**, source `869c594`, target branch
`release-1.0.0-beta.25`, [CI #38](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49131927745)
(APK and signed `.aab`, 388 assertions). Next build takes versionCode **73**. Build steps: [RELEASING.md § Every build](RELEASING.md#every-build).
Release notes for beta.25 cover everything since beta.23, in case beta.24 gets no GitHub release.

In beta.25 (since beta.24):
- `e8cc71c` Orange swatch is the hue 31 default `#FF931F` (was `#FF6600`); a saved old Orange moves to it (`tools/gen-accent-themes.py`, `AccentThemes`, `accent_themes.xml`, `EqStore.OLD_ORANGE_SWATCH`).

Pushed since beta.25 (no build yet):
- `6b83347` Player EQ sub-tab deleted outright (owner: "DELETE IT"), not commented out: `buildEqBox`, `EqMiniView`, `syncEq`, `stepPreset`, its fields and six strings gone; sub-tabs are Playlist, Folders, Radio, Settings, Podcasts (`ProPlayerPage`, `ProPlayerViews.SubTabBar` ids, `PlayerStore`: `SUB_EQ` gone, saved value 3 opens Playlist).

In beta.24 (everything pushed to main since beta.23).
- `8261e36` Radio: station search and Full screen share one row (`ProPlayerPage.buildTable`, `syncExpandedListBar`).
- `4293700` Default EQ preset is Headphones (was Car Bass) for new installs and settings resets (`EqStore.Settings`).
- `831347f` Podcasts: cover grid tiles no longer flicker (image caches sized for the screen, `artCacheBytes`; an arriving image updates only its tiles) (`PodcastsPage`).
- `2426599` Folders view works like the playlist: shared playlist text size and pinch, no column minimum, Full screen with 2 dp margins, folder tree one level at a time with Up one folder, sideways drag slides long names (`ProPlayerPage`, `PlaylistColumnLayout.folders()`, `TableRow.titleShift`).
- `54a47f6` New Bluetooth device rules, the five built-in per-app rules and the rule fallbacks default to Headphones too (`EqStore`).
- `5cc24fd` Default accent hue 31 `#FF931F` (was hue 35 `#FFA21F`; a saved old default follows it) and a rainbow wheel on both Accent color buttons (`EqStore`, `styles.xml`, `accent_themes.xml`, `ProWidgets.AccentWheelDrawable`, `RoutingAndSettingsPanels`, `ProPlayerPage`).
