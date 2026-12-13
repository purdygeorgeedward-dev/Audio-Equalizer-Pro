# Audio Equalizer Pro developer handoff

The full handoff and the developer journal live on the docs branch
[`docs/developer-handoff-2026-12-11`](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/docs/developer-handoff-2026-12-11/docs/DEVELOPER_HANDOFF.md). Read that first.

Current build (2026-12-13): **1.0.0-beta.30**, versionCode **77**, source `12551d0`, target branch
`release-1.0.0-beta.30`, [CI #43](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49163355296)
(APK and signed `.aab`, 388 assertions). Next build takes versionCode **78**. Build steps: [RELEASING.md § Every build](RELEASING.md#every-build).
Release notes for beta.30 cover everything since beta.29.

Pushed since beta.30 (not built):
- `7dee14c` Gothic genre preset (owner: "Can we have a preset for Gothic ? Nobody does that."): `EqStore.GOTHIC_ID` `genre_gothic` in `GENRE_IDS` after Pop, `gothicPreset()` {2.5, 2, 2.5, 3, 1.5, 1, -1, -1, 0.5, 2}, recipe in the `createGenrePresets` javadoc (traits from Wikipedia "Gothic rock" and MasterClass, read 2026-12-13); existing installs get it once via `KEY_GOTHIC_MIGRATED` (`genre_gothic_v1`, same pattern as Pop); icon `dark_mode` (Material Symbols, Apache 2.0) in `ProIcons`, mapped in `PresetsPage.genreIcon`. Local KokerUnitTests: 388 passed. Preview `gothic-preset.png`.
- `f831fc9` `SteelButtonDrawable` (EQ Link): rest = one halo pass like other buttons; on = halo `LINK_ON_HALO` 1.6x wider drawn three times plus two tight passes (owner: "The link button needs more glow." / "Like when it's active it needs a lot more."). Preview `link-more-glow.png`.
- `f0aea85` Volume screen glow (owner: "All the glowing lines on the volume screen need way more glow." / "I like it on the bottom parts. Make it less on the knob and line around the knob." / "make sure the little white marks around the knob don't glow"): `VolumeKnobView` arc glow two passes, pointer glow wider, no tick glow; `BalanceSliderView` fill glow two passes; Volume Boost panel `haloOnly` halo (haloDp 16, haloBoost 1) with `unclipParents`. Analyzer (owner: "should get much darker as it goes to the bottom"): `SpectrumBarsView.BOTTOM_LEVEL` 0.15, mid stop 0.35. Previews `volume-glow-knob-less.png`, `analyzer-darker-bottom.png`.
- `31ca352` Mini now-playing strip (Volume, EQ, Presets) (owner: "NO TITLES EMBEDDED IN METAL. It's not realistic." / "How about a scrolling LED dots display for titles. Going right to left?" / "It's too small for art." / "Can we have just a play/pause button there instead of both?"): new `LedMarqueeView` (11 dot rows, text rasterized from the system bold typeface at 4x and sampled per dot, lit at 52% coverage; scrolls one column every 1/16 s right to left, 12-column gap; unlit dots accent at alpha 34; stops when detached or hidden; `setStep` test hook). `ProUiController.buildMiniStrip`: title is the LED view (38 dp tall), `miniArt` and `miniNext` left off the strip (old lines commented out). Previews `mini-strip-led.png`, `mini-strip-led-playonly.png`.
- `9394751` Mini strip Next button back (owner: "It's a play/pause and a next track button. My bad. Those are good."): `miniNext` added to the strip again after 31ca352 left it off.
- `4e34992` Shuffle and repeat messages just above their buttons (owner: "Can the shuffle and repeat messages appear a little above the buttons?"): new `KokerStatus.showAbove(View, CharSequence)`; `placeBanner` sets the banner's bottom margin to 8 dp above the anchor, or back to 96 dp for every other `show`. Used by the Player's shuffle and repeat buttons.
- `98770b6` Volume knob back-swipe fix (owner: "The big knob won't move, then kicks me to another tab."; go-ahead "Let's get all of this done today."): `VolumeKnobView.onLayout` calls `setSystemGestureExclusionRects` (API 29+) for a band up to 200 dp tall centred on the knob, full width, so edge drags reach the knob instead of the system back gesture (which steps to the previous tab since Dec 12). Sources: developer.android.com/guide/navigation/gesturenav; Android Developers blog "Gesture Navigation: handling gesture conflicts".
- `aa4bb32` Folder playback (owner: "I ended up with a random track instead if the next one in the list in folder view." / "It just jumped to another folder for no reason"; go-ahead "Let's get all of this done today."): `PlayerEngine.playFolder(tracks, index)` keeps a separate `folderQueue` (copy of the open folder in its shown order, shuffle/repeat copied from the playlist and kept in step by `setShuffle`/`cycleRepeat`); `current()`, `next()`, `previous()` and end-of-song use it; `playIndex`, `playStation` clear it; the playlist's current is set to -1 and folder songs are not saved for resume. `ProPlayerPage.openFolderTrack` calls it instead of adding the song to the playlist (old `useFolderTrack` path kept for the Add action).

In beta.30 (since beta.29):
- `12551d0` Version 1.0.0-beta.30 (code 77) (owner: "I think we're pretty good. Build it.").
- `e615e24` `ProPlayerViews.REST_GLOW` 0.45 (was 0.35; owner: "A little more glow."). One constant drives the rest glow on every button. Previews `more-glow-*.png`.
- `3cbc2c0` `REST_GLOW` on every button (owner: "Can we have the faint glow around the other buttons too? All buttons?"): `ProWidgets.metalButton` starts halo-only at REST_GLOW and unclips its parents on attach; `tintButton` sets halo-only and never goes below REST_GLOW (MetalPanelDrawable and SteelButtonDrawable/Link); `GenreCard`/`PresetRow` not chosen: REST_GLOW with the short `HALO_DP` halo (chosen keeps `PRESET_HALO_DP` at 1); `SubTabBar` tabs not chosen and `SteelScrollBar` up/down at REST_GLOW, halo only. Main top TabBar has no boxes, so unchanged. Previews `all-glow-presets.png`, `all-glow-eq-row.png`, `all-glow-player.png`.
- `8e34555` Player sub-tab Web (`PlayerStore.SUB_WEB` 6, `ProIcons` "language" from Material Symbols, Apache 2.0) between Radio and Settings. While chosen, `syncNow` uses new `KokerMediaListenerService.getExternalController` (playing or paused session first, else any other package's session in any state) even if the built-in player is active, and shows "Showing <app>" or a none message in `webBox`. Other tabs keep the automatic choice. Owner: "Let's try a web button." / "I think it will work as another mode." (Suno wasn't picked up by the automatic switch.) Preview `web-mode-tab.png`.
- `366dd8d` `ProPlayerViews.REST_GLOW` 0.35: unlit `IconButton`s and `ToolButton`s keep a faint halo (`haloOnly` always true, so never the accent line); lit stays 0.95 (owner, after a side-by-side: "The faint glow is nice." then "Yes."). 0 brings back beta.29's look. Preview `faint-glow-at-rest.png`, comparison `glow-compare.png`.
- `71051c6`, `aa617ed` (owner's own commits): `audio-equalizer-pro-logo.jpg` added, README logo and layout changed.

In beta.29 (since beta.28):
- `ab83e1a` Version 1.0.0-beta.29 (code 76) (owner: "Ok. Build it.").
- `b918025` Folders song table: Filename header sorts A to Z by file name too (`SORT_FILENAME`, `PlayerQueue.sortText` of the file label), second tap reverses (owner: "And tapping title or filename should alpha sort by that."). Playlist Title already sorted.
- `2f90040` Folders song table: Artist header is tappable and sorts the folder's songs by artist (`PlayerQueue.comparator(SORT_ARTIST)`), second tap reverses; `folderSortKey`/`folderSortDesc` carry to other folders this session (owner: "When I tap artist on the bar in the folders display it should sort by artist.").
- `139ff66` Playlist/Folders strip: separate pause and play buttons in the big player's order (prev, pause, play, next, stop, Full screen); play lit while playing, pause lit while paused; old single play/pause commented out (owner: "Can the playlist buttons be the same play pause setup as the other parts?"). Preview `strip-separate-play-pause.png`.
- `2643622` `ProIcons` "play_pause" drawn 1.4x around the centre, as big as the other transport icons. Preview `play-pause-bigger.png`.
- `5b6d2e1` `ProPlayerViews.raiseIfLit`: lit or pressed player buttons at `translationZ` 1, so the right-hand neighbour no longer covers their halo. Preview `buttons-lit-on-top.png`.
- `ca3463c` `HALO_BOOST` 0.6 (was 0.35; owner: "A touch more.").
- `7cac3c5` `MetalPanelDrawable.haloBoost`; `ProPlayerViews.HALO_BOOST` 0.35 on lit player buttons and the chosen Player tab (owner: "A tiny bit more glow."). Preview `buttons-more-glow.png`.
- `a2dc0c9` `BUTTON_GAP_DP` 0.6 (was 1; owner: "A little less."), a 1.2 dp gap.
- `cd78097` Player buttons: `ProPlayerViews.BUTTON_GAP_DP` 1 dp inset a side on `IconButton`/`ToolButton` faces (was `flush()`), a 2 dp sliver between neighbours. Preview `previews/player-2026-12-13/buttons-sliver.png`.
- `a3fe082` Player: compact play button uses fixed `ProIcons` "play_pause", lit while playing; no rest glow or icon halo on `IconButton`/`ToolButton` (rest 0, was 0.4), `SubTabBar` (0, was 0.18) and `SteelScrollBar` (0, was 0.35); Full screen shows `ProIcons` "double_arrow_up"; Folders tap plays at once (`openFolderTrackOld` keeps the pop-up). Preview `previews/player-2026-12-13/buttons-no-rest-halo.png`.

In beta.28 (since beta.27):
- `15a1565` Version 1.0.0-beta.28 (code 75); `ProWidgets.HaloSpill.SPILL` 0.55 (was 0.35; owner: "Let me see a little stronger", then "Let's build it."). Preview `presets-spill-55.png`.
- `5ce99ca` `ProWidgets.LIGHT_ALL_PRESETS` true: every preset card's icon, ring and curve and every row's curve are lit (owner: "light them all up"); only the chosen one has the halo. False brings back 2f45502's dimmed look. Preview `presets-all-lit.png`.
- `b226c99` `PRESET_HALO_DP` 18 (was 28; owner: "Less halo."). Preview `presets-less-halo.png`.
- `2f45502` Chosen preset lights up, others dimmer: `GenreCard` medallion ring glow, inner glow and brighter icon when selected, dimmer ring/icon/art otherwise; `SpectrumBarsView.drawMini(..., lit)` brighter with a soft blur when lit, `DIM_ALPHA` 150 when not; `PresetRow` passes `selected` too. Preview `presets-lit-dim.png`.
- `29d19b3` `PRESET_SLIM_DP` 1.5 (was 2; owner: "A little less."), a 3 dp seam. Preview `presets-slim-1.5dp.png`.
- `6fa88fe` Preset cards and rows: face inset 2 dp on every side (`MetalPanelDrawable.inset`, `ProWidgets.PRESET_SLIM_DP`; was `flush()`), a 4 dp seam where the glow from behind shows. Preview `previews/preset-halo-2026-12-13/presets-slim-2dp.png`.
- `7a33bcb` Preset halos come from behind: the chosen card or row is drawn first (`translationZ` 0, every other card and grid row at `HALO_Z`), so neighbours cover its halo; a faint copy (`ProWidgets.HaloSpill`, `SPILL` 0.35, drawn by `MetalPanelDrawable.drawHalo`) sits in an ancestor's overlay over the neighbours, follows layout, and goes on detach. New id `halo_spill` in `res/values/ids.xml`. Replaces fcb3cc3's lift over neighbours (commented out).
- `fcb3cc3` Preset halos: `MetalPanelDrawable.haloDp()` (preset cards and rows use `ProWidgets.PRESET_HALO_DP` 28 dp; wide pass drawn twice plus a tight pass); `GenreCard` and `PresetRow` unclip their parents on attach and lift over neighbours with `setTranslationZ` (`HALO_Z`, outline provider null so no shadow; the grid row is lifted too via `ProWidgets.liftParent`). In beta.27 their halos were clipped to the card. EQ Link button 22 dp (was 30). Previews `previews/preset-halo-2026-12-13/`.

In beta.27 (since beta.26):
- `b4db01e` EQ row: Link button is a spun-steel disc (`ProWidgets.SteelButtonDrawable`, uses `ProTheme.drawSteel`, soft halo while linked, 30 dp); Save/Reset icon gap 2 dp and side padding 8 dp (`EqPage.compact`); preset name 12.5 sp (was 14). Previews `previews/eq-row-2026-12-13/`.
- `9b02883` Soft halos on lit buttons: `MetalPanelDrawable.haloOnly` draws an OUTER blur of the panel shape (`HALO_DP` 9); `IconButton`, `ToolButton`, genre cards and `SubTabBar` use it; `ProWidgets.unclipParents` stops parents clipping the halo into a box (never a scrolling list).
- `fd0088e` Player sub-tabs: chosen tab is halo only (`MetalPanelDrawable.haloOnly`, no accent border; `SubTabBar.drawBoxed` accent fill commented out). Other lit buttons followed in 9b02883.
- `111a444` Full screen Done shows two down arrows: new hand-built `ProIcons` "double_arrow_down" (two stacked expand_more chevrons) on `playlistDone` (was "check") and on `expandedListToggle` while open (`syncExpandedListBar`). Old code commented out.
- `14a1f16` Radio: no radio icon beside station names (`COLS_RADIO` icon column 0 wide, `logoCol = -1`), old code commented out.
- `51bc583` Radio: Starter Dial label and the Station / Location header bar removed, old code commented out (`ProPlayerPage.buildTable`, `applySub`, `strings.xml player_radio_starter`). Starter stations still list.
- GitHub releases: a Claude session cannot create them (API answers 403 "not permitted for this session type", tried 2026-12-13 for beta.26). Tags and releases stay the owner's.

In beta.26 (since beta.25):
- `6b83347` Player EQ sub-tab deleted outright (owner: "DELETE IT"); sub-tabs Playlist, Folders, Radio, Settings, Podcasts; a saved EQ sub-tab opens Playlist (`ProPlayerPage`, `ProPlayerViews.SubTabBar` ids, `PlayerStore`).

In beta.25 (since beta.24):
- `e8cc71c` Orange swatch is the hue 31 default `#FF931F` (was `#FF6600`); a saved old Orange moves to it (`tools/gen-accent-themes.py`, `AccentThemes`, `accent_themes.xml`, `EqStore.OLD_ORANGE_SWATCH`).

In beta.24 (everything pushed to main since beta.23).
- `8261e36` Radio: station search and Full screen share one row (`ProPlayerPage.buildTable`, `syncExpandedListBar`).
- `4293700` Default EQ preset is Headphones (was Car Bass) for new installs and settings resets (`EqStore.Settings`).
- `831347f` Podcasts: cover grid tiles no longer flicker (image caches sized for the screen, `artCacheBytes`; an arriving image updates only its tiles) (`PodcastsPage`).
- `2426599` Folders view works like the playlist: shared playlist text size and pinch, no column minimum, Full screen with 2 dp margins, folder tree one level at a time with Up one folder, sideways drag slides long names (`ProPlayerPage`, `PlaylistColumnLayout.folders()`, `TableRow.titleShift`).
- `54a47f6` New Bluetooth device rules, the five built-in per-app rules and the rule fallbacks default to Headphones too (`EqStore`).
- `5cc24fd` Default accent hue 31 `#FF931F` (was hue 35 `#FFA21F`; a saved old default follows it) and a rainbow wheel on both Accent color buttons (`EqStore`, `styles.xml`, `accent_themes.xml`, `ProWidgets.AccentWheelDrawable`, `RoutingAndSettingsPanels`, `ProPlayerPage`).
