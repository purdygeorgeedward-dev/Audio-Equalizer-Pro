# Audio Equalizer Pro developer journal

1. **Questions are not instructions.** Answer questions without changing code, behavior, settings, assets, or build and release state unless the owner separately directs the change.

## 2026-12-18 · Release reconciliation and build evidence (MST)

This audit records source and CI evidence separately from GitHub publication. At the start of reconciliation, GitHub Releases stopped at .46; .47–.55 had successful CI and version-specific notes, but no verified release entry. This journal entry does not assert publication or authorize a new build. GitHub Releases are source and notes only: no APK/AAB assets or direct installer download links.

| Beta (version code) | Verified source | CI | Implementation and boundaries |
| --- | --- | --- | --- |
| .43 (90) | `2efbdecc2442c472a8a75f1d64f445553e6553b1` | [#61](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50056680939) passed | Removed the mini-player strip; playback categories stay in Now Playing; analyzer remains while podcast artwork expands. Already had a source-only release. |
| .44 (91) | `f4a0e14450fbaad9e2514573722e90ea0e28693c` | No run found at exact SHA | Prepared analyzer/header-fold revision. Notes say awaiting dispatch. Do not represent it as a verified build or create a release to fill the gap. |
| .45 (92) | `4e20d65d3c11a2fe5374bee57252afe9883e52f0` | [#63](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50080161943) passed | Searchable starter Web deck. [#62](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50076714057) failed and was superseded without renumbering. Use the exact successful ref; the release branch later advanced. Already had a source-only release. |
| .46 (93) | `c99a8832bb75d2be283555a6d118d4a49a0b2bff` | [#64](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50107645771) passed | Square artwork and anchored analyzer, episode actions without a mini-player, and ICY track metadata with artist first. Already had a source-only release. |
| .47 (94) | `32ac18d54bf54be0643237e1d09c31fc340155e4` | [#65](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50113420809) passed | Dark Web grid with 74 presets, site favicons with initials fallback, and default-browser links; removed dedicated radio/podcast destinations. |
| .48 (95) | `17f6d78d1d799e09f3c24328e17e2cfdf86c0d90` | [#67](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50155832014) passed | Full-width, frameless cover expansion with controls and analyzer fixed. [#66](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50155318606) failed and was superseded; it is not a separate release. |
| .49 (96) | `16834ee86cca997507dc0a14cc49442caddc02ad` | [#68](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50166818381) passed | Improved transport caption spacing and live accent halos; fresh installs enable cover lookup by default, and choices persist. |
| .50 (97) | `a1f2ed00b2f67d2a10a2aee61521a9af88db8eea` | [#69](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50219020394) passed | Preserved artwork proportions, selected episode art first, arbitrated long-press vs pinch, and sanitized displayed radio metadata. |
| .51 (98) | `6570e8a2d6e8a4b8cece1ad927a72e44e8daf281` | [#70](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50245391644) passed | Framed artwork and frameless max, Web pinch, thinner rails, EQ swipe margin, six-second default noise profile, and podcast episode skip. |
| .52 (99) | `482eb82216cdb77af3275c247fff6cf3bcedbc6e` | [#71](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50302037427) passed | Refined only the recessed edge around idle display, artwork, and analyzer; preserved .51 layout and playback. |
| .53 (100) | `949ce9d9cd084ff2dbbcbc9dbd5425ea6cab99cd` | [#72](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50403893539) passed | Four-column Web deck, 102 shortcuts, bundled logos, external track navigation from actual Now Playing session, and timeline width restored. The little volume slider was not changed in this build. |
| .54 (101) | `80c01ea799e30cc3a3c9b12a71d15965e941ba0c` | [#73](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50432700935) passed | Main consolidated .53, media-only slider behavior, and localization notes. The original slider patch was reviewed separately at `a456042d2c7a330720b4e070c8255e73c8a48e23`; it was not a standalone release. |
| .55 (102) | `55c35ec31a8929e0301791029a758cfd7b58379f` | [#74](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/50433594289) passed | Fixed malformed SVG path arcs in the Vimeo, Apple Music, and CNN vectors; vector lookup falls back to art/initials if loading fails. CI verified 142 paths, 388 assertions, and noise-profile checks. |

**Historical gaps:** Early `v1.0.0-beta3` (48, `878aa31d9599cd1633e902118fbef55f00cde0c4`) has source notes but no exact CI run; playlist resizing was captured later. Beta .19 (66) passed [CI #31](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/48934405483) at `04702f073080822161c7d22a3e3684be5abadf55`, matching the dedicated .19 branch. However, the existing `v1.0.0-beta.19` tag points to `e482e60406660fda21ecaa897f38625ee72fb38d`, whose app properties identify .20 (67). Do not publish against that mispointed tag or silently rewrite it.

**Remaining verification:** CI success does not establish device behavior. On-device checks include Now Playing analyzer anchoring and cover sizes, Suno/external controls across deck changes, the universal media slider without changing ringtone/notification/alarm volume, Web logo fallback on malformed/missing art, and room-noise capture. System Mixer was a mockup in this reconciliation, not a released feature. See the release branch for each version’s changelog and notes; keep tag, exact SHA, CI run, publication status, and device evidence separate.

## 2026-12-16 · Beta.42 prepared

Code 89, source `bea3312e12381ec4c00a9bb475278577ec18d3d9`, branch `release-1.0.0-beta.42`. Podcast analyzer shows elapsed/total time, classic labeled transport, reclaimed vertical spacing and responsive cover. Main and release documentation updated. Manual CI pending; no artifact claim.

## 2026-12-16 · Podcast transport correction

Beta.41 build job succeeded in [CI #58](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/49721194918) at `012748175a0277f2458cc84315bc498ccaf2f349`, signed APK and AAB uploaded, 388 assertions and noise regressions passed. Optional draft attachment failed. Podcast transport icon correction at `57603060de0d0b52f01b27b76f5431313275c4c0` is unbuilt for beta.42.

## 2026-12-15 · Beta.41 prepared

Code 88, source `e0e7e79f6798b6c32bf2813db1f37a380dd5c28b`, branch `release-1.0.0-beta.41`. Manual CI pending; no artifact claim. Radio artwork/cache, stable layout and noise alignment experiment. Release documentation and acceptance checks updated.

## 2026-12-15 · Beta.40 verified

CI #55 passed at `598e54cf12bbab70f7ef4904e9d4164610430469` (code 87); release-1.0.0-beta.40 points to the exact build source. Higher-resolution podcast artwork, screw-free layout, pinned controls, five-line analyzer and transparent navigation. Signed APK/AAB artifacts produced; 388 assertions passed.

## 2026-12-13 · Release documentation

Beta.30 (code 77) last built at 2:02 p.m. MST in CI #43 at `12551d0`. Reused the existing release notes, verified the release target, and reconciled publishing docs with the owner’s source-only GitHub policy. The later billing changes were not part of the build. No binaries, tags, or release entries were published.

## 2026-12-11 · Visualizer Test series

| Checkpoint | Changes and evidence |
| --- | --- |
| `beta.16-visualizer.6` | Full-screen Butterchurn respects status-bar insets. Three original presets; the current visualization feed is for local tracks. Browser playback controls do not make Chrome/Suno PCM available. |
| `.7` | Cover lookup defaults on for fresh installs and respects the saved setting. Player Settings surfaces the failure stage and lets the user retry. The user confirmed a cover loaded for *Strange Little Birds*. |
| `.8` | Podcast timeline, play/pause, Stop and 15/30 second skip. Android Back from episodes returns to browse without stopping audio. |
| `.9` | Compact song rows, local search, folder entry without autoplay, and wider drag hit targets on Folders dividers. Phone verification of divider drags remains open. |
| `.10` | Main Podcasts tab; search results show artwork and a Follow action that adds to My Shows rather than Featured. Live Critical Role feed and artwork verified; the model harness passed 377 assertions. Test APK was signed; this is not a public release. |

Earlier changes: Rock Reset restores factory values, added Pop, optional Linked Bands, and Bass/Treble tilt. A supported audio route is required for dynamics effects; unavailable Compressor/Limiter are not claimed to work. Audio handoff changes separate internal playback from browser playback. Physical-device verification of Stop and local-to-Chrome handoff is still needed.

See the [developer handoff](DEVELOPER_HANDOFF.md) for the restart sequence.

## 2026-12-11 to 2026-12-13 · main, betas 16 to 23

The visualizer branch was merged into main for 1.0.0-beta.16; from then on all work is on main.
Full detail: [push log](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/PUSH_LOG.md), [CHANGELOG](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/CHANGELOG.md),
[version history](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/blob/main/docs/releases/README.md).

| Build | Date (MT) | Changes and evidence |
| --- | --- | --- |
| beta.16 (63) | Dec 11 | Podcasts on Podcast Index, Butterchurn visualizer and preset reset merged; draggable column widths; special-use EQ service; default orange hue 35. CI #28 |
| beta.17 (64) | Dec 11 | Version bump only, first build with the Podcast Index keys. CI #29 |
| beta.18 (65) | Dec 11 | Podcast downloads, timeline and speed; resizable cover grids; playlist text size; collapsible top bar; two-pane landscape equalizer. Version commits made by the owner. CI #30 |
| beta.19 (66) | Dec 11–12 | Preset cards touch and are bigger; Back stays in the app; online cover lookup back as a switch, off by default. CI #31 |
| beta.20 (67) | Dec 12 | Round Link button for Linked Bands; Acoustic Space reverb with the built-in player; Loudspeaker (test). CI #32 |
| beta.21 (68) | Dec 12 | Player follows whichever app is playing (Switch players removed); slider follows its timeline; music cover tap-to-expand; no preselected track. CI #33; first signed `.aab` CI #34 |
| beta.22 (69) | Dec 12 | Equalizer switches no longer clipped (card side padding removed). APK and `.aab` CI #35 |
| beta.23 (70) | Dec 13 | Playlist text down to 7 sp, pinch fixed (each step was rounded away), editor follows the size and headings shrink, no column minimum, 2 dp editor margins (`39203f5`); folded top opens on a downward swipe on the fold bar (`56cdb64`). APK and `.aab` CI #36, 377 assertions |
| `39203f5` | Dec 13 | Playlist editor: text floor 7 sp, pinch fixed, no column minimum, 2 dp margins. Not built |
| `62c1acc` | Dec 13 | All documents brought up to date; every-build checklist added to RELEASING.md |
| `8261e36` | Dec 13 | Radio: station search moved into the Full screen row so stations show with the top open; at 360x640 dp still none show. Not built |
| `4293700` | Dec 13 | Default EQ preset is Headphones (was Car Bass) for new installs and settings resets; existing users keep theirs. Bluetooth device rules and the Spotify per-app rule still default to Car Bass. Not built |
| `831347f` | Dec 13 | Podcast episode and show cover grids: tiles flipped between episode image and show cover (6 MB / 8 MB caches too small for a full grid, and every arrival redrew the whole grid). Caches sized for two screens (capped at 10% of heap each), arrivals update only their own tiles. Not built |
| `2426599` | Dec 13 | Folders view works like the playlist: shares the playlist text size and pinch, folder columns have no minimum, Full screen with 2 dp margins; browses the folder tree one level at a time with "Songs in this folder" and Up one folder (replaces Back to folders); sideways drag on the list slides long names to their end. Not built |
| `54a47f6` | Dec 13 | New Bluetooth device rules, the five built-in per-app rules and rule fallbacks default to Headphones; saved rules stay. Phone-speaker route still Phone Speaker. Not built |
| `5cc24fd` | Dec 13 | Default accent hue 31 `#FF931F` (was hue 35 `#FFA21F`, same saturation and brightness); a saved `#FFA21F` or `#FF8A1F` follows it, other picks kept. Rainbow wheel with the current accent in the center on All tools > Settings and Player > Settings Accent color (`ProWidgets.AccentWheelDrawable`). Previews in `previews/accent-2026-12-13/`. Not built |
| `2303405` | Dec 13 | **1.0.0-beta.24**, versionCode 71, CI #37 passed (release-signed APK and `.aab`, 386 assertions). Holds 8261e36, 4293700, 831347f, 2426599, 54a47f6 and 5cc24fd. Target branch `release-1.0.0-beta.24`; tag is the owner's to make |
| `e8cc71c` | Dec 13 | Owner: "Custom hue 31 has not replaced the orange preset." Orange swatch (second of ten) changed from `#FF6600` to the hue 31 default `#FF931F`; generated themes re-run; a saved `#FF6600` moves to the default. Unit harness 388/0. Not built |
| `869c594` | Dec 13 | **1.0.0-beta.25**, versionCode 72, CI #38 passed (release-signed APK and `.aab`, 388 assertions). Adds e8cc71c to beta.24. Release notes cover everything since beta.23. Target branch `release-1.0.0-beta.25`; tag is the owner's to make |
| `6b83347` | Dec 13 | Owner: "Fucking destroy that tab on the bottom. Don't comment it out. DELETE IT!!!!!!!!" Player EQ sub-tab deleted outright: `buildEqBox`, `EqMiniView`, `syncEq`, `stepPreset`, the eq fields and six strings; `SubTabBar` maps positions to sub-tab ids; `SUB_EQ` gone, saved 3 opens Playlist. Compiles; unit harness 388/0. Not built |
| `e758eab` | Dec 13 | **1.0.0-beta.26**, versionCode 73, CI #39 passed (release-signed APK and `.aab`, 388 assertions). Adds 6b83347 (Player EQ sub-tab deleted) to beta.25. Release notes cover everything since beta.23. Target branch `release-1.0.0-beta.26`; tag is the owner's to make |
| `51bc583` | Dec 13 | Radio: Starter Dial label and the Station / Location header bar removed (Radio only; Playlist and Folders keep headers). Old code commented out. Starter stations still list. Not built. Same day the release API refused a Claude session (403), so releases stay the owner's |
| `14a1f16` | Dec 13 | Radio: no radio icon beside station names (icon column 0 wide). Old code commented out. Not built |
| `111a444` | Dec 13 | Full screen Done (Playlist, Folders, Radio) shows two down arrows; new `ProIcons` double_arrow_down. Old code commented out. Not built |
| `fd0088e` | Dec 13 | Player sub-tabs: chosen tab shows only a halo (`MetalPanelDrawable.haloOnly`); lit fill and accent border off. Old code commented out. Not built |
| `9b02883` | Dec 13 | Owner: "I want nice halos. Soft glows. Let's try it on all the buttons if the same type". Lit buttons draw an OUTER blur of their own shape (round stays round) with no accent line; `ProWidgets.unclipParents` lets the halo past parents (never scrolling lists). `IconButton`, `ToolButton`, genre cards, sub-tabs |
| `b4db01e` | Dec 13 | Owner: "Make the link button in the EQ metal, not black." EQ Link is a spun-steel disc (`ProWidgets.SteelButtonDrawable`, `ProTheme.drawSteel`) with the soft halo while linked; Save/Reset icon gap 2 dp; preset name 12.5 sp |
| `09c65dd` | Dec 13 | **1.0.0-beta.27**, versionCode 74, CI #40 passed (release-signed APK and `.aab`, 388 assertions). Notes cover everything since beta.26. Target branch `release-1.0.0-beta.27`; tag is the owner's to make |
| `fcb3cc3` | Dec 13 | Owner: "The halo around presets is almost nothing." Preset cards and rows never unclipped their parents in beta.27, so the halo was clipped to the card. Now 28 dp, brighter, parents unclipped, chosen card lifted over neighbours (`setTranslationZ`, no shadow). EQ Link button 22 dp. Not built |
| `7a33bcb` | Dec 13 | Owner: "It should look like it comes from behind the buttons, so it shouldn't so dramatically over shine the neighboring buttons." Chosen preset drawn under its neighbours; a 35% copy of the halo in the grid or list overlay (`ProWidgets.HaloSpill`) gives a faint light over them. Not built |
| `6fa88fe` | Dec 13 | Owner: "It should be able to show around the edges just enough to look selected." Preset card and row faces inset 2 dp a side (`MetalPanelDrawable.inset`), so the glow from behind shows in a 4 dp seam. Not built |
| `29d19b3` | Dec 13 | Owner: "A little less." Preset slim 1.5 dp a side (was 2). Not built |
| `2f45502` | Dec 13 | Owner: icon and curve light up on the chosen preset; "The unselected ones could be dimmer." Not built |
| `b226c99` | Dec 13 | Owner: "Less halo." Preset halo 18 dp (was 28). Not built |
| `5ce99ca` | Dec 13 | Owner: "Maybe better to light them all up to look pretty." Every preset lit; halo only on the chosen one. Not built |
| `15a1565` | Dec 13 | Owner: "Let me see a little stronger", "Let's build it." Glow bleed 0.55. Built beta.28 code 75, CI #41 passed, target `release-1.0.0-beta.28` |
| `a3fe082` | Dec 13 | Owner's beta.28 Player notes: one play/pause symbol, no halo at rest, Full screen up arrows, folder tap plays. Not built |
| `cd78097` | Dec 13 | Owner: "A sliver of space in between please." Player buttons 2 dp apart. Not built |
| `a2dc0c9` | Dec 13 | Owner: "A little less." Player button gap 1.2 dp. Not built |
| `7cac3c5` | Dec 13 | Owner: "A tiny bit more glow." Halo boost on lit player buttons and chosen tab. Not built |
| `ca3463c` | Dec 13 | Owner: "A touch more." Halo boost 0.6. Not built |
| `5b6d2e1` | Dec 13 | Owner asked why the play/pause halo was dark on the right: neighbour drawn over it. Lit buttons now draw on top. Not built |
| `2643622` | Dec 13 | Owner asked why play/pause was small. Symbol drawn 1.4x. Not built |
| `139ff66` | Dec 13 | Owner asked for the big player's play/pause setup on the Playlist/Folders strip. Separate pause and play buttons. Not built |
| `2f90040` | Dec 13 | Owner asked for Artist on the Folders header bar to sort. Tap sorts by artist, again reverses. Not built |
| `b918025` | Dec 13 | Owner asked for Filename on the Folders header to sort A to Z too. Not built |
| `ab83e1a` | Dec 13 | Owner: "Ok. Build it." 1.0.0-beta.29, code 76, CI #42 passed (388 assertions), branch release-1.0.0-beta.29. Next code 77 |
| `366dd8d` | Dec 13 | Owner liked the faint glow in a side-by-side and said yes. Unlit player buttons glow faintly (REST_GLOW 0.35). Not built |
| `8e34555` | Dec 13 | Suno playback was not picked up by the automatic switch. Owner asked for a Web mode tab: shows and controls another app's session in any state while chosen. Not built |
| `3cbc2c0` | Dec 13 | Owner asked for the faint glow on all buttons. Metal buttons, Link, preset cards and rows, Player tabs and scroll buttons glow faintly at rest. Not built |
| `e615e24` | Dec 13 | Owner: "A little more glow." REST_GLOW 0.35 to 0.45. Not built |
| `12551d0` | Dec 13 | Owner: "Build it." beta.30 code 77, CI #43 run 49163355296 passed (388 assertions), branch release-1.0.0-beta.30. Next code 78 |
| `7dee14c` | Dec 13 | Owner asked for a Gothic preset. New genre card with a researched curve and moon icon; one-time add for existing installs. Not built |
| `f831fc9` | Dec 13 | Owner: Link needs a lot more glow when on. Wider, stronger halo when on; rest unchanged. Not built |
| `f0aea85` | Dec 13 | Owner: way more glow on the Volume screen, less on the knob, no glow on tick marks; analyzer rows much darker toward the bottom. Not built |
| `31ca352` | Dec 13 | Owner: no titles embedded in metal; mini strip title is a scrolling LED dot display (right to left), art slot and Next button removed. Not built |
| `9394751` | Dec 13 | Owner: Next button back on the mini strip beside play/pause. Not built |
| `4e34992` | Dec 13 | Owner: shuffle and repeat messages pop up just above their buttons. Not built |
| `98770b6` | Dec 13 | Owner: big knob would not turn and Back moved to the previous tab; knob band excluded from the system back swipe. Not built |
| `aa4bb32` | Dec 13 | Owner: folder taps jumped to random tracks or other folders; folder songs now play through their own folder, playlist untouched. Not built |
| `c21a4ec` | Dec 13 | Owner: Player Now Playing song title white, no LED dots on the Player screen. Not built |
| `4df70c7` | Dec 13 | Owner: Player list-view title, artist, format and time in a dark sunken window, not on the metal. Not built |
| `7a79fba` | Dec 13 | Owner: title text in dark sunken windows on the mini strip, Player big view and Podcasts; LED dots retired. Not built |
| `1f0171e` | Dec 13 | Owner: mini strip round play button shows the play/pause symbol. Not built |
| `9bf78c5` | Dec 13 | Owner: logo banner and screenshots at the top of every release notes file. Docs only |
| `da8a217` | Dec 13 | Owner: hand off. Subscription job research and open free/paid question written into the handoff. Docs only |
| `f4f8f31` | Dec 13 | Owner: Gothic genre preset uses his own exported tuning. Not built |
| `caf9760` | Dec 14 | Owner: rename to Audio Everything Pro everywhere the name shows; app ID unchanged. Not built |
| `6f92dcd` | Dec 14 | Owner ("Build it."): version 1.0.0-beta.31, code 78. CI #44 failed at d8 (duplicate library classes) |
| `12f8cb9` | Dec 14 | `tools/libs.py` skips a .jar that duplicates an .aar; repo rename in doc links. CI #45 passed: beta.31 built, first with Play Billing |
| `796489e` | Dec 14 | Player scroll boxes (Settings, Web, big cover) clip their own window; button halos clipped out of other buttons' faces. Not built. |
| `2672e78` | Dec 14 | Podcasts: cover grid and lists clip their window; Featured opens full; long press on a show offers Follow/Unfollow and Open. Not built. |
| `cb87f71` | Dec 14 | Radio station logos back from Radio Browser listings (rows and Now Playing), memory cache only. Not built. |
| `24e4c28` | Dec 14 | First-launch permissions walkthrough, no page stretch, accent saturation/brightness, wired switch off by default, Next icon, dated export name. |
| `534f141` | Dec 14 | One Now Playing for music, radio and podcasts (-15s/+30s glyphs, speed button). |
| `53d0912` | Dec 14 | Play Console foreground service declaration text (docs/PLAY_FGS_DECLARATION.md). |
| `cbdc4c6` | Dec 14 | beta.32 (code 79) built, CI #46 run 49328655774, target release-1.0.0-beta.32; demo video build. |
| `f02dcc1` | Dec 13 | Owner: subscriptions $1.99/month, $19.99/year. Play Billing 9.2.1, ⋮ › Subscription screen, product `audio_eq_pro` with base plans `monthly` and `yearly`, library fetch step for builds and CI. Nothing locked yet (free/paid split is his call). Not built |
| `1c269e1` | Dec 13 | Owner: "I think it's all or nothing." Whole app locked behind the subscription: `ProPaywall` covers the main screen, EqService won't run, Car Mode goes to the main screen. Fails open when Play can't answer. Not built |
| `35bf7a4` | Dec 14 | Player mode buttons pinned at the top of every player screen; any of them leaves Now Playing. |
| `01e48aa` | Dec 14 | Mode buttons back under the player controls; Now Playing shows them under its pinned controls (top strip reverted). |
| `42b7943` | Dec 14 | Radio LIVE shows only while the stream is playing. |
| `fcd4ec0` | Dec 14 | Version 1.0.0-beta.33 (code 80); CI #47 passed, APK and AAB. Notes and docs in `405194e`. |
| `595001f` | Dec 14 | Station logo lookup in Radio Browser for stations with no logo; retried on every station pick. |
| `6890283` | Dec 14 | Web: notification access button when access is off; stuck station gives up after 20 s so Suno shows |
| `fa41562` | Dec 14 | Web tap opens notification access when off, like the old Switch players button |
| `a9d2f6d` | Dec 14 | Web never shows the built-in station; 6890283 reversed |
| `2a7b3d6` | Dec 14 | Version 1.0.0-beta.34 (code 81); CI #48 run 49358345334 passed |
| `35b1b19` | Dec 14 | EQ preset row: wider Link, 3 dp gaps; Web play/pause always sent to the shown app |
| `d230eec` | Dec 14 | Version 1.0.0-beta.35 (code 82); CI #49 run 49409215218 passed |
| `42dceae` | Dec 14 | Paused built-in player releases its session while another app is shown, so EQ and spectrum follow it |
| `a72a380` | Dec 14 | Version 1.0.0-beta.36 (code 83); CI #50 run 49412721174 passed |
| `a48cd3d` | Dec 14 | Web: spectrum beside the cover 120 dp tall |
| `ffac12d` | Dec 14 | Now Playing per the owner's mockup: bigger cover, title over the cover, no VU meters |
| `2b66711` | Dec 14 | Now Playing: title and artist only on the cover |
| `6af6ed8` | Dec 15 | One scrolling player page (Now Playing, then the selector); Now Playing per mockup f; Lanczos cover; BPM |
| `84932e9` | Dec 15 | Version 1.0.0-beta.37 (code 84); CI #51 run 49536018584 passed |
| `5f0004e` | Dec 15 | Player opens on Now Playing; full-size cover with free smooth scrolling; no text outline |
| `51ee082` | Dec 15 | Version 1.0.0-beta.38 (code 85); CI #52 run 49554716220 passed |
| `9f001a7` | Dec 15 | Crash logger: error saved on a crash and shown on the next launch (to trace the crash after installing over an older version) |
| `0db05da` | Dec 15 | Version 1.0.0-beta.39 (code 86) with the crash logger; CI #54 run 49577252623 passed (CI #53 failed the toast rule, fixed) |
| `c198212` | Dec 15 | Crash on update fixed: EqService stop waits for startForeground (paywall stopped it too early). Not built. |
| `a06785e` | Dec 15 | Subscription check saves the real access result; launches no longer start locked during the Play check. Not built. |
| `f548fb4` | Dec 15 | New branch l10n/localization: localization notes (LOCALIZATION.md), inventory of 594 hard-coded labels, scan script. No code. |

Decisions recorded in these days: radio station logos and the old genre curves stay deleted (the
owner's call, Dec 11); MusicBrainz at $0 until the app makes money (Dec 11); Suno video dropped over
Suno's terms (Dec 12); every build updates every document, this handoff included (Dec 13).

## 2026-12-18 (MST)

| Commit | Date | What |
|---|---|---|
| `63f632e` | Dec 18 | Main merged: beta.53 (949ce9d), media-only volume slider (a456042), localization notes (f548fb4). Room-noise 10 s, external-only volume, beta.51 branch and Dec 16 player-layout/seek branch skipped as superseded (reasons in PUSH_LOG). |
| `80c01ea` | Dec 18 | Version 1.0.0-beta.54 (code 101) on main; CI #73 run 50432700935 passed. Target release-1.0.0-beta.54. |
| `55c35ec` | Dec 18 | Version 1.0.0-beta.55 (code 102): Web deck crash fix (Vimeo, Apple Music, CNN vector arcs), WebDeckIcons fallback, CI vector path check. CI #74 run 50433594289 passed. Target release-1.0.0-beta.55. |

## December 18, 2026 (MST) · Release publication audit

Published the source-only beta .47 through .55 pages and the historical .19 corrected-archive page. The old v1.0.0-beta.19 tag was not moved. Post-publication verification found the new tags resolve to the then-current main commit rather than the intended build commits. Use the exact source and CI IDs above until those references are repaired. The historical beta3 and .44 remain undocumented as successful builds because no exact successful run was verified.
