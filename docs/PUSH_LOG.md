# Push log

Dated notes of every push to this fork. Times are Mountain Time (El Paso).

## 2026-12-06 10:35 PM MST — commit 32506dd (branch main)
Review fixes, no version bump. Old code commented out, not deleted.
1. Clip warning: `EqEngine.java` Visualizer now uses `SCALING_MODE_AS_PLAYED` (default normalized mode amplified quiet audio, so "CLIPS (Tap Trim)" fired falsely). Bars and meters now follow playback volume.
2. VU meters: `EqEngine.processWave` measures one mono level over every captured sample and feeds both meters (capture is mono; even/odd samples were shown as L/R).
3. Start on boot: `BluetoothAndBootReceiver.java` on Android 15+ posts a "Tap to turn the equalizer on" notification instead of a blocked mediaPlayback foreground-service start. Android 14 and older unchanged.
4. Reverb: `EqEngine.applyCurrent` runs PresetReverb only on a per-app audio session; skipped in global mode where it did nothing.
7. `VisualizerView.java`: capture-thread updates and `onDraw` share a lock.
Checked before push: compiles (Android 16 framework jar stand-in), unit harness 185/185 pass, README version check passes. Not tested on a device.
Note: the repo's CI workflow is set to run on every push, but GitHub showed 0 Actions runs for this fork after the push (Actions likely not enabled on the fork). No build started.

## 2026-12-06 10:37 PM MST — commit 39729c7 (branch main)
Added this push log. Commit marked [skip ci].

## 2026-12-06 11:16 PM MST — commit d528794 (branch main)
Pro UI built from the three mockups. Old code commented out, not deleted. No version bump.
1. New main screen: VOLUME (VU meters, steel volume knob on media volume, Volume Boost +10 dB, spectrum, balance), EQUALIZER (preset menu, Save, Reset, ±12 dB curve, ten sliders, Bass / Treble / Compressor / Limiter cards, spectrum), PRESETS (search, favourites filter, sort, ten genre cards, user presets, Add preset).
2. One accent colour (⋮ › Accent color) drives every glow. Default orange.
3. Original screen kept as ⋮ › Advanced controls; Back returns to the Pro screen. Settings on the gear, drawer on ⋮ › All tools.
4. Data: per-preset Bass/Treble/Compressor/Limiter toggles (default on), Pro settings, ten genre presets added once on upgrade (curve sources in NOTICE).
5. Fix: Restore factory presets put missing presets back in reverse order.
Checked before push: compiles (Android 16 framework jar stand-in), unit harness 203/203 pass, screens rendered in Robolectric at 411 dp and 360 dp. Not tested on a device. No build started.

## 2026-12-07 04:39 AM MST — commit 25f43f7 (branch main)
Accent picker hue slider. Old code commented out, not deleted. Commit marked [skip ci].
1. New `HueSliderView` under the ten swatches in ⋮ › Accent color: rainbow bar, thumb shows the colour, "Custom hue N°" label and preview dot follow the finger. Saturation 0.88 and brightness 1.0 are fixed (the mockup orange's), so every hue glows.
2. Lifting the finger saves `uiAccent` and refreshes the screen, so the knob, VU, sliders and every other glow follow it. The white ring leaves the old swatch.
3. Dialog button reads Done instead of Cancel (the old line is commented out).
Checked before push: compiles, unit harness 203/203 pass, dialog rendered in Robolectric, new Pro code compiles against the API 28 (minSdk) framework except one call already behind an API 30 check. Not tested on a device. No build started.

## 2026-12-07 05:44 AM MST — commit e549fdb (branch main)
No automatic build on push, at the owner's request. Commit marked [skip ci].
1. `.github/workflows/ci.yml`: the `push` trigger (all branches and `v*` tags) is commented out with a dated note, not deleted. Builds start only from the Actions tab with Run workflow (`workflow_dispatch`). The `pull_request` trigger is unchanged.
No build started.

## 2026-12-07 05:46 AM MST — commit 286dfe1 (branch main)
Play review item 5: battery-exemption permission removed, at the owner's request. Old code commented out, not deleted. Commit marked [skip ci].
1. `AndroidManifest.xml`: `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` commented out with a dated note.
2. `RoutingAndSettingsPanels.java` (Audio Health Check, "Unrestricted Background Battery" row): the direct exemption request is commented out; the button opens the system battery optimization list (`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`), which was already the fallback. The row's status check (`isIgnoringBatteryOptimizations`) is unchanged.
3. `docs/PRIVACY.md` permission table row commented out; CHANGELOG notes this and the push-trigger change.
Nothing else calls the removed request. Car Mode, orb and YouTube unchanged. Checked before push: compiles, unit harness 203/203 pass. Not tested on a device. No build started.

## 2026-12-07 05:52 AM MST — commit 868a972 (branch main)
In-app YouTube player removed and INTERNET permission dropped, at the owner's request ("We don't want to do anything but be a great equalizer"). Old code commented out or moved, not deleted. Commit marked [skip ci].
1. `MainYouTubeController`, `YouTubeDrawerPanel`, `YouTubePlayerView`, `YouTubePlaylistSync`, `YouTubeStore`, `YouTubeUrls` moved to `retired/youtube/*.java.txt` (not compiled; see `retired/README.md`).
2. Calls commented out in MainActivity (card, controller, cookie flushes, drawer host methods), MainNavigationController (drawer item and panel), DrawerPanels (host methods, panel builders), CarModeActivity and BubblePopupController (in-app media bridge; controls now always go to the music app's media session), AudioToolsPanels and MainActivity (pause before tone/measurement), EqService (shutdown).
3. Sleep timer: "Stop After Current Track" hidden (only the in-app player could signal a track end).
4. `AndroidManifest.xml`: `INTERNET` commented out; nothing else uses the network.
5. Strings used only by the player commented out; Car Mode media warning no longer says "or play YouTube in-app".
6. Tests: three YouTube cases and one Car Mode bridge check retired (32 assertions); 171 remain. CI test file list drops the three YouTube files.
7. README, docs/PRIVACY.md (no data leaves the device), docs/ARCHITECTURE.md, CHANGELOG updated.
Checked before push: whole app compiles, -Xlint compile clean of errors, unit harness 171/171 pass, README version check passes. Not tested on a device. No build started.

## 2026-12-07 06:53 AM MST — commit 8f1d0bc (branch main)
Music player as a fourth tab, PLAYER, at the owner's request ("4th tab makes sense. Make it work." / "The EQ is the king here. Make the player match the EQ."), plus the big now-playing view ("Add it."). Old code commented out, not deleted. Commit marked [skip ci].
1. New classes: `PlayerEngine` (MediaPlayer, audio focus, unplug pause, MediaSession, EQ on the player's session), `PlayerService` (media notification, foreground mediaPlayback), `PlayerQueue`, `PlayerStore`, `PlayerLibrary` (MediaStore scan, picked files, format line, embedded art), `RadioDirectory` (Radio Browser), `ProPlayerPage`, `ProPlayerViews`.
2. Tab bar has four tabs (stacks icon over label when narrow); `EqStore.PRO_TAB_PLAYER` = 3 and the saved-tab clamp allows it. Mini now-playing strip on the other tabs.
3. MainActivity: notification opens PLAYER (`EXTRA_OPEN_PLAYER`, `onNewIntent`), music-library permission request, audio file picker with persisted read access.
4. Manifest: `INTERNET` back (Radio tab only), `READ_MEDIA_AUDIO` and `READ_EXTERNAL_STORAGE` (max SDK 32), `PlayerService`, network security config allowing http radio streams.
5. Sleep timer "Stop After Current Track" restored; shutdown stops the player.
6. Online cover-art lookup not added: Cover Art Archive states no licence ("at your own risk"), Discogs bars commercial use of images, TheAudioDB gives no commercial licence, Last.fm's terms page could not be read. Tracks without embedded art show an accent placeholder.
7. 19 Material Symbols icons added to ProIcons. Player strings added. Tests: new queue case; the tab clamp check now allows 3. CI test list adds PlayerQueue.java.
8. README, CHANGELOG, NOTICE (Radio Browser), docs/PRIVACY.md (radio network use, music library), docs/ARCHITECTURE.md updated.
Checked before push: whole app compiles, new code compiles against API 28 apart from calls already behind version checks, unit harness 195/195 pass, player screens rendered in Robolectric. Not tested on a device; playback, radio streams, notification, permissions and the file picker are untested. No build started.

## 2026-12-07 05:36 PM MST — commit 6b47820 (branch main)
Build setup fix, at the owner's request ("Yes" to fixing it and rebuilding). Commit marked [skip ci].
1. `.github/workflows/ci.yml`, "Set up Android SDK": added `with: packages: platform-tools` with a dated comment. The action's default (`tools platform-tools`) made test build run #1 (commit 9865929) fail in setup with "Failed to find package 'tools'", before any app code was compiled.
No app code changed. A test build is started next from Run workflow, at the owner's request.

## 2026-12-07 08:44 PM MST — commit 892aba3 (branch main)
Ready-to-sell changes, at the owner's request ("fix everything"). Old code commented out, not deleted. Commit marked [skip ci]; no version bump.
1. Name: Audio Equalizer Pro in the launcher, notifications, Quick Settings tile, widgets, headers, drawer, share text, backups and log tag. Backups made under the old name still import.
2. Package ID: com.purdydesign.audioequalizerpro (`applicationId` in app.properties, passed to `aapt2 link --rename-manifest-package`; R and the Java code stay in com.buddyapps.kokerqualizer). It installs beside an old Kokerqualizer build instead of replacing it.
3. Licenses and credits screen (LicensesDialog): NOTICE and the Apache License 2.0, from ⋮ on the Pro screen and from the drawer. NOTICE names Purdy Design and keeps the original Kokerqualizer notice unchanged.
4. Genre presets: ten curves written for this app (recipes in EqStore.createGenrePresets()); the copied values are commented out and listed in NOTICE as history.
5. SYSTEM_ALERT_WINDOW and both location permissions commented out of the manifest; the floating orb and Car Mode GPS speed are switched off in Features.java and their buttons, menu item, settings and Health Check row are hidden. Manual HWY boost unchanged.
6. CI: test-only org.json copies in tests/org/json (the SDK jar only has stubs, which failed run #2); optional release signing from four RELEASE_* secrets, debug key when they are absent; check that res/raw licence copies match LICENSE and NOTICE; APK renamed audio-equalizer-pro-<version>.apk, artifact audio-equalizer-pro-apk.
7. Docs: README, PRIVACY, BUILDING (release-signing secrets), ARCHITECTURE, CHANGELOG, CONTRIBUTING, SECURITY, issue templates.
Checked before push: compiles (Android 16 framework jar stand-in), 195 unit checks pass, also with org.json removed from the class path.
Build: CI run #3 started by hand (Run workflow) at 08:45 PM MST on 892aba3 — passed every step. Package name in the APK: com.purdydesign.audioequalizerpro, version 2.0.14 (45), debug-signed (no release secrets set). Artifact audio-equalizer-pro-apk, kept until 2026-12-21. Not tested on a phone.

## 2026-12-08 07:04 AM MST — commit dbacd3d (branch main)
New launcher icon, from the owner's knob art (eq-icon-432.png and eq-icon-512.png; "It's okay if only the knob shows."). Old code kept, not deleted. Commit marked [skip ci].
1. `res/drawable-nodpi/ic_launcher_knob.png` (432x432, the owner's file) is the adaptive icon's foreground, full bleed, in `ic_launcher` and `ic_launcher_round`; the old foreground and monochrome lines are commented out there. Background layer unchanged (dark). Launchers crop to roughly the knob.
2. New themed-icon silhouette `res/drawable/ic_launcher_knob_monochrome.xml`: knob rim, pointer and volume arc at 72%, inside the safe zone.
3. Old green waveform icon files (`ic_launcher`, `ic_launcher_foreground`, `ic_launcher_monochrome`) moved to `retired/launcher-icon/` as .txt. Nothing referenced them apart from the commented lines; minSdk 28 means only the adaptive icon is used.
4. `store/play-store-icon-512.png` (512x512, the owner's file) for the Play listing, with `store/README.md`. Not packed into the app.
5. CHANGELOG, retired/README.md and a docs/BUILDING.md troubleshooting row updated.
Checked before push: the new XML files parse; no Java changes. aapt2 could not be run here, so the icon is unchecked until the next build. Not tested on a phone. No build started.

## 2026-12-08 07:08 AM MST — commit 51c28be (branch main)
Version set for the owner's test build ("I need an APK for my personal testing first, so initiate build v1.0.0-beta now."). Commit marked [skip ci].
1. app.properties: versionName 2.0.14 → 1.0.0-beta, versionCode 45 → 46 (old values commented). versionCode keeps rising so this installs over the 2.0.14 test build of the same package ID.
2. README version block regenerated by tools/readme-versions.sh (check passes). CHANGELOG entry added.
No app code changed. A test build is started next from Run workflow on main, at the owner's request.
Build: CI run #4 started by hand (Run workflow) at 07:04 AM MST on 12e983f — passed every step. APK audio-equalizer-pro-1.0.0-beta.apk, package com.purdydesign.audioequalizerpro, 1.0.0-beta (46). Release-signed: the log shows "Release key loaded" and signer CN=George Purdy, OU=Purdy Design. 195 unit checks pass. Artifact audio-equalizer-pro-apk, kept until 2026-12-22. Because the 2.0.14 build (run #3) was debug-signed, this one cannot install over it; uninstall that one first. Not tested on a phone.

## 2026-12-08 07:18 AM MST — commit ca9787f (branch main)
Fixes from the owner's phone test of 1.0.0-beta ("There are three APK files in the zip. I installed the equalizer. The gadgets move but control nothing. Also, where is the file list?"). Old code commented out, not deleted. Commit marked [skip ci].
1. Three APKs in the zip: ci.yml uploaded build/*.apk, which also took build-apk.sh's unsigned in-between files base.apk and aligned.apk. The upload path is now build/audio-equalizer-pro-*.apk plus SHA256SUMS.txt.
2. Controls not changing the sound: EqEngine created every effect (DynamicsProcessing, Equalizer, BassBoost, Virtualizer, PresetReverb) at priority 0, the lowest. AudioEffect gives control of an effect on a session to the highest priority, so when the phone's own sound effects or another app held it, this app's settings were ignored without an error. Priority is now Integer.MAX_VALUE (EqEngine.FX_PRIORITY), and the status line says "Blocked by another audio app" when control is still missing. Also: AudioPlaybackConfiguration.getAudioSessionId/getPlayerState are not in the public SDK, so on current phones session ids cannot be read; a player's session-open broadcast sent before playback started was then rejected and the EQ never attached to that player. Such opens (with a package name) are now checked again up to 4 times (350 ms to 2.8 s) and accepted once any playback is active (AudioSessionGate three-argument onOpen, EqService.retrySessionBroadcast). 3 new unit checks.
3. No file list: the PLAYER tab opened on an empty playlist; the list only filled after Add > Whole music library. Now, the first time the tab shows in an app run with an empty playlist, it switches to the list view and Playlist sub-tab, asks for music access if needed, and loads the whole library (ProPlayerPage.autoLoadLibraryOnce).
4. CHANGELOG updated.
Checked before push: whole app compiles, 198 unit checks pass. Not tested on a phone. No build started.

## 2026-12-08 07:58 AM MST — commit 016a369 (branch main)
Volume knob fix, from the owner's phone test of 1.0.0-beta ("The volume knob controls nothing."). Old code commented out, not deleted. Commit marked [skip ci].
1. Cause: the Volume tab's knob sets Android media volume (STREAM_MUSIC) and nothing else; it does not go through the EQ effects, so ca9787f's priority fix does not touch it. It called setStreamVolume with no flags, so the phone could refuse or clamp the change silently (the hearing-safety limit on headphones needs the system volume panel to confirm). The knob then showed the level it asked for, not the real one, so it looked like it worked while the volume stayed put.
2. Fix (ProPages.VolumePage.setSystemVolume): quiet steps while turning; on release the volume is set again with FLAG_SHOW_UI, so the phone's volume panel shows and a safety prompt can appear. The real volume is then read back, the knob and readout move to it, and a note (new string pro_volume_limited) says when the phone kept a different level.
3. The knob now follows the volume keys: a ContentObserver on system settings resyncs it (startVolumeWatch / stopVolumeWatch, stopped from ProUiController.destroy).
4. CHANGELOG updated.
Checked before push: whole app compiles, 198 unit checks pass. Not tested on a phone. No build started.

## 2026-12-08 08:06 AM MST — commit c0def05 (branch main)
Volume knob, second fix, from the owner: "I don't want to see the phones volume panel. I want the knob to work." Old code commented out, not deleted. Commit marked [skip ci].
1. Cause, after reading the whole path: the knob's touch reaches VolumePage.setSystemVolume, which calls AudioManager.setStreamVolume(STREAM_MUSIC, round(value x max), 0) while turning and on release; nothing in the app sets the volume back (the only other setStreamVolume call is the Bluetooth device rule). So the phone itself ignores the silent request. Android's AudioService holds back a change above the safe headphone or Bluetooth level until its warning is accepted, and returns without a change for fixed-volume outputs, a blocked media-volume app-op or Do Not Disturb (AudioService setStreamVolume flow, blog.csdn.net/liuning1985622/article/details/138527638). Which of these applies on the owner's phone cannot be seen without a log from it. Build #4 also showed the level it asked for, not the level kept, which hid the refusal.
2. Fix: FLAG_SHOW_UI from 016a369 commented out; the volume is set silently. The step the phone kept is read back (again 400 ms after release) and the difference becomes in-app gain on the DynamicsProcessing input (EqEngine.setVolumeTrimDb, EqStore.knobTrimDb, about 40 dB spread over the volume steps, +12 dB to mute, limiter held on above 0 dB). So what you hear follows the knob whichever block the phone applies.
3. Volume keys: the settings watch now keeps the knob where the user put it while the phone holds the same step, and follows the keys (and drops the extra gain) when the volume changes outside the knob.
4. Limit: the extra gain goes through the EQ effect, so it reaches the sound only where the EQ reaches the player. 5 new unit checks. CHANGELOG updated.
5. Correction: the 016a369 entry above says 07:58 AM; it was pushed about 07:55 AM MST.
Checked before push: whole app compiles, 203 unit checks pass. Not tested on a phone. No build started.

## 2026-12-08 08:22 AM MST — commit 1bc7fec (branch main)
Version set for the owner's second test build ("Build"). Commit marked [skip ci].
1. app.properties: versionName 1.0.0-beta → 1.0.0-beta2, versionCode 46 → 47 (old values commented), so it installs as an update over build #4.
2. README version block regenerated (check passes). CHANGELOG entry added.
No app code changed. Build started next by hand (Run workflow on main) at the owner's request; it holds ca9787f, 016a369 and c0def05.
Build: CI run #5 (Run workflow, on a5a7bb6) passed every step, 08:23 AM MST. APK audio-equalizer-pro-1.0.0-beta2.apk, package com.purdydesign.audioequalizerpro, 1.0.0-beta2 (47). Release-signed (CN=George Purdy, OU=Purdy Design), so it installs over 1.0.0-beta. 203 unit checks pass. Artifact audio-equalizer-pro-apk holds the one APK plus SHA256SUMS.txt, kept until 2026-12-22. Not tested on a phone.

## 2026-12-08 12:25 PM MST — commit cc2094e (branch main)
Fixes from the 1.0.0-beta2 phone test, and the PLAYER tab restyled from the owner's five player mockups. Old code commented out, not deleted. No version bump.
> "1. There is no playlist view. 2. The little scrolling menu displays at the bottom are too small to read. 3. Popups are green even when accent color is orange." / "Not equivalent."
1. No playlist view. Cause: on a phone the header, now-playing panel, transport, volume row, section tabs and bottom buttons left room for one 44dp row. Fix: one-line header on the PLAYER tab (`ProWidgets.Header.setCompact`), shorter panel (76dp cover, level meter beside it), 33dp rows. Renders show about 5 rows at 384x750dp and 10 at 411x891dp.
2. Bottom text too small. Cause: tool-button labels were 10sp spaced capitals shrunk to fit, tab labels 11sp. Fix: 14sp bold tool labels (shrink stops at 80%), 15sp bold tab labels, bigger icons.
3. Green popups. Cause: the app theme had no accent of its own, so dialogs, menus, fields and the status banner used the theme default and old code's fixed green or per-preset accent. Fix: `tools/gen-accent-themes.py` writes `res/values/accent_themes.xml` and `AccentThemes.java`; `ProTheme.applyAccentTheme` applies the matching style to the activity theme at start and on every refresh; `KokerStatus` banner and the old screens' panels use the chosen accent.
4. Mockup look: glowing square transport, shuffle and repeat buttons; round speaker button (tap mutes or restores the player volume); boxed section tabs with the chosen one lit; grid-lined table with the playing row lit and marked ▶; steel scroll bar with arrow buttons (`ProPlayerViews.SteelScrollBar`); radio rows with star, logo, station, location over genre and signal bars from the stream bit rate; large Add / Remove / Save / Load / Queue buttons. Accent color throughout; no player title, no window buttons.
Checked before push: compiles (Android 16 framework jar stand-in), unit harness 203/203 pass, PLAYER tab rendered with the real code in Robolectric (previews in project files, previews/). The accent theme styles could not be checked here (no aapt2 locally); CI compiles them. Not tested on a phone. No build started.

## 2026-12-11 06:16 AM MST — commit 55d5931 (branch feature/butterchurn-visualizer)
Butterchurn credit on the Licenses and credits screen.
> "5. Fix it."
Cause: the visualizer bundles Butterchurn 2.6.7 (MIT). Its licence file sat in assets/butterchurn/ but the Licenses and credits screen only showed NOTICE and the Apache licence. Fix: NOTICE gets a "Visualizer (Butterchurn)" section with the full MIT notice; res/raw/notice.txt copied from it (the CI check that the two match still holds). Nothing else changed. No build started.

## 2026-12-11 06:42 AM MST — release notes for 1.0.0-beta.14 (branch main)
Owner's ask: "Push and build a new version for testing. If possible try to write up the release notes like we do for Krimble." Commit marked [skip ci].
1. docs/releases/v1.0.0-beta.14.md: release text written in the layout of Krimble's GitHub release notes (title block, "NEW IN" heading, Version numbers, feature sections, Known issues). The earlier one-paragraph wording is kept in a comment.
2. No version bump: 1.0.0-beta.14 (versionCode 60) was never built, so it is built as is. No app code changed; source is the same as c5746c1.
3. Earlier commits a99308b..c5746c1 (README rewrite, screenshots, playlist column resizing a650302/6d1e4a0, beta3 records, merge 4d9e09b, release history c5746c1) were pushed outside this log.
Checked before push: whole app compiles, 207 unit checks pass. Not tested on a phone. Build started next by hand (Run workflow on main) at the owner's request.
Build: CI run #26 (Run workflow, on 6fbd23b) passed, 06:37 AM MST. 1.0.0-beta.14 (60), release-signed (CN=George Purdy, OU=Purdy Design). Artifact audio-equalizer-pro-apk kept until 2026-12-25. Superseded by 1.0.0-beta.15 below before it was handed over.

## 2026-12-11 06:40 AM MST — 1.0.0-beta.15: third-party items not cleared for a paid app deleted (branch main)
Owner's rules: "Anything not okayed for commercial use gets pulled." / "Deleted" / "Don't waste space on dead ends." Deleted outright, not commented out. Commit marked [skip ci].
1. Suno video preview: Suno's terms forbid scraping and getting content by means Suno doesn't provide. SunoVideo.java, its Player buttons, dialog and strings, and the PRIVACY.md section deleted.
2. Radio station logos: owned by each station, no license for use here. Logo download and cache, the "Clear station logos" setting, the saved favicon field and the PRIVACY.md item deleted; rows show the radio icon.
3. Old genre curves: the commented-out copy of the Dec 7 curves from unlicensed EQ guide sites deleted from EqStore.java, and its section deleted from NOTICE (licenses screen).
4. Kept: Kokerqualizer code and Material Symbols (Apache 2.0), Radio Browser (API page: "free and non free software"), owner's own knob art.
5. app.properties 1.0.0-beta.15, versionCode 61 (old values commented). README matrix regenerated. Release notes: docs/releases/v1.0.0-beta.15.md (Krimble layout). beta.14 record now names 6fbd23b and CI #26.
Checked before push: whole app compiles, 207 unit checks pass. Not tested on a phone. Build started next by hand at the owner's request.
Build: CI run #27 (Run workflow, on 902a47b) passed, 06:42 AM MST. APK audio-equalizer-pro-1.0.0-beta.15.apk, 1.0.0-beta.15 (61), release-signed (CN=George Purdy, OU=Purdy Design), installs over earlier betas. 207 unit checks pass. Artifact audio-equalizer-pro-apk kept until 2026-12-25. Not tested on a phone.

## 2026-12-11 06:45 AM MST — build record for 1.0.0-beta.15 (branch main)
docs/releases/v1.0.0-beta.15.md and docs/releases/README.md now name target 902a47b and CI #27. Docs only. Commit marked [skip ci].

## 2026-12-11 08:45 AM MST — approved flaw fixes 2-8 (branch main)
Owner approved each item in his answer to the flaw report. Old code commented out. No version bump. Commit marked [skip ci].
2. EQ service type: EqService now runs as a special-use foreground service, not media playback (it plays no audio). AndroidManifest.xml adds FOREGROUND_SERVICE_SPECIAL_USE and the service's PROPERTY_SPECIAL_USE_FGS_SUBTYPE text; EqService.ensureForeground passes FOREGROUND_SERVICE_TYPE_SPECIAL_USE on Android 14+. PlayerService keeps mediaPlayback.
3. Volume knob: VolumeKnobView.onDraw returns when the knob radius is zero or less, and ProTheme.drawSteel skips a zero radius.
4. ci.yml: pull_request trigger commented out; builds start only from Run workflow.
5. Playlist dividers: grab area 24 dp in the header (was 12); a sideways drag on a column line in the list rows moves it too (ProPlayerViews.DividerDragFrame); the stored offset is pulled back to the limit, so no dead zone.
6. Playlist column widths saved in PlayerStore ("playlistColumns") when a divider is let go, restored on start.
7. Podcasts: PodcastFeed accepts http and https feeds and episodes; error text and PRIVACY.md updated.
8. docs/RELEASING.md: version code rule; branch codes set on their branches in separate pushes.
Checked before push: whole app compiles, 207 unit checks pass. Not tested on a phone. No build started.

## 2026-12-11 08:52 AM MST — 1.0.0-beta.16: three branches merged, fix 9, default orange nudged (branch main)
Owner approved: "Push all pending items and build, document all, then write the release notes, push target and tag", "Yes." to merging the branches first, fix 9 ("Use other sources"), "give that first hue a nudge". Commit marked [skip ci].
1. Merged `feature/butterchurn-visualizer` (f1b4c72), which already holds `feature/podcast-discovery` and `fix/preset-reset` (4933401). Branches kept on GitHub.
2. Conflicts judged: playlist dividers take the branch's PlaylistColumnLayout resizing (header and rows, 22 dp reach, clamped, no dead zone) in place of the 08:45 DividerDragFrame, now with widths saved in PlayerStore "playlistColumns" for the playlist, folder and folder-track tables. Suno video and radio station logos stay deleted (beta.15); the branch's code for them dropped. NOTICE and notice.txt combine main's text with the branch's Butterchurn credit. Podcast strings take the branch's wording.
3. Fix 9: the Apple Podcasts directory (search, lookup, U.S. chart) deleted and replaced with Podcast Index (search/byterm, podcasts/trending). The key and secret come from repo secrets PODCASTINDEX_API_KEY and PODCASTINDEX_API_SECRET at build time (build-apk.sh overlay, ci.yml env), never the source; without them podcast search says it isn't set up. Show artwork from each publisher's own feed kept, per owner. Online album cover lookup (MusicBrainz / Cover Art Archive) left off and its switch hidden; no source found that clearly allows a paid app. Podcast Index credit added to NOTICE.
4. Default accent nudged from hue 29 (#FF8A1F) to hue 35 (#FFA21F), same saturation and brightness: EqStore.DEFAULT_UI_ACCENT, styles.xml, gen-accent-themes.py and accent_themes.xml. A saved #FF8A1F moves to the new default.
5. app.properties 1.0.0-beta.16, versionCode 63 (above 61 built and 62 in the unbuilt branch files). RELEASING.md code list updated. The 08:45 entry's "branch codes set on their branches in separate pushes" did not happen; the branches were merged instead. README matrix regenerated, CHANGELOG section, PRIVACY.md network section rewritten, PodcastDirectoryTests moved to Podcast Index parsing.
Checked before push: whole app compiles, 377 unit checks pass, PodcastDirectoryTests pass, XML parses, NOTICE copies match, README matrix check passes. Not tested on a phone.

## 2026-12-11 08:58 AM MST — release notes and build record for 1.0.0-beta.16 (branch main)
Build: CI run #28 (Run workflow, on 46fd405) passed, 08:52 AM MST. APK audio-equalizer-pro-1.0.0-beta.16.apk, 1.0.0-beta.16 (63), release-signed (CN=George Purdy, OU=Purdy Design). 377 unit checks pass. Podcast Index key not set (no repo secrets yet), so podcast search reports it isn't set up. Artifact audio-equalizer-pro-apk kept until 2026-12-25. Not tested on a phone.
1. docs/releases/v1.0.0-beta.16.md (Krimble layout) and docs/releases/README.md row.
2. Tag v1.0.0-beta.16 at 46fd405 was requested by the owner, but GitHub refused the tag push from this environment (HTTP 403, git push and API both). Not on GitHub; the owner creates it. No GitHub release created.
Docs only. Commit marked [skip ci].

## 2026-12-11 11:01 AM MST — 1.0.0-beta.17 version bump for the Podcast Index build (branch main)
Owner's ask: "Build" (the next build turns on Podcast Index now that the PODCASTINDEX_API_KEY and PODCASTINDEX_API_SECRET repo secrets are set). Commit marked [skip ci].
1. app.properties 1.0.0-beta.17, versionCode 64 (old values commented). README version row regenerated by tools/readme-versions.sh, which CI checks. No other source change.
2. Owner's own edits to the beta.14, beta.15 and beta.16 release notes (c7af417, a2fcfdd, f11a758) are already on main.
Build started next by hand (Run workflow on main) at the owner's request.

## 2026-12-11 12:03 PM MST — collapsible top bar (branch main)
Owner's ask: make the top section collapsible ("Can you add it?"). Old code commented out, not deleted. No version bump. Commit marked [skip ci].
1. New `ProWidgets.CollapseBar` under the tab row: thin metal groove with an accent chevron. Tap folds the header (logo, title, status line, gear, ⋮) and the tab row away; the bar stays at the top with a down chevron, and a tap brings them back.
2. State saved as `proTopCollapsed` in settings (EqStore copy/JSON), so it survives relaunch. Works in portrait and landscape; hidden in the preset editor as before.
3. Strings `pro_top_collapse` / `pro_top_expand` for TalkBack.
Checked before push: compiles, unit harness 377/377 pass, Robolectric previews at 6.7" portrait and landscape (before, shown, folded) in previews/collapsible-top-2026-12-11. Not tested on a device. No build started.

## 2026-12-11 12:10 PM MST — cover art for podcast subscriptions (branch main)
Owner's ask: subscriptions should show pictures like Featured ("Fix it."). Old code commented out, not deleted. No version bump. Commit marked [skip ci].
1. `PodcastsPage` My Shows list now uses the search-result row (52 dp cover, title) instead of a plain text line, without the Follow button. Cover is the publisher's own feed art, loaded by the saved feed address through the existing `PodcastArtwork` loader and cover cache; the letter tile shows until it loads or when the feed has none. Nothing comes from a directory.
2. The cover-loaded callback now refreshes subscription rows as well as search rows.
Checked before push: compiles, unit harness 377/377 pass, Robolectric before/after preview (6.7" portrait, stand-in covers since previews have no network) in previews/podcast-subscription-art-2026-12-11. Not tested on a device. No build started.

## 2026-12-11 12:14 PM MST — shorter text buttons on the podcast page (branch main)
Owner's ask: the podcast buttons "could be shorter. They're just words." ("Yes"). Old code commented out, not deleted. No version bump. Commit marked [skip ci].
1. `PodcastsPage.button()` now gives its text-only buttons a 36 dp minimum height with 6 dp top and bottom padding (was 44 dp with 10 dp). This covers Discover, My Shows, More/Follow, Search, Featured, Top 20 Podcasts, See All Featured and the episode transport buttons (Back, Play, Stop, Forward), which share the same helper. The player's icon buttons are unchanged.
Checked before push: compiles, unit harness 377/377 pass, Robolectric before/after (6.7" portrait) in previews/podcast-buttons-2026-12-11. Not tested on a device. No build started.

## 2026-12-11 12:20 PM MST — adjustable podcast cover grid (branch main)
Owner's ask: "the podcast logos should have an adjustable grid view." Old code commented out, not deleted. No version bump. Commit marked [skip ci].
1. `PodcastsPage` cover grid (Featured, Top 20 Podcasts, and now My Shows) uses a set column count, 2 to 6, instead of auto-fit 96 dp columns. Default 3.
2. Change it with a two-finger pinch on the grid (spread for bigger covers, pinch in for more), or the small − and + metal buttons at the right of the page heading, shown only while the grid is up. The ends grey out at 2 and 6. Saved as `podcastGridColumns` in the player prefs (`PlayerStore`), so it survives relaunch. Titles stay 12 sp, two lines, at every size.
3. My Shows now shows its subscriptions as cover tiles in this grid; tapping one opens the feed as before. (The cover-art list rows from f3fb661 stay in the code for the search results.) While the grid shows, the list's empty view is detached so the list can't reappear under it.
4. Strings `podcasts_grid_larger` / `podcasts_grid_smaller` for TalkBack.
Checked before push: compiles, unit harness 377/377 pass, Robolectric previews at 2 and 6 columns (6.7" portrait, plus 6-column landscape) in previews/podcast-grid-size-2026-12-11, stand-in covers since previews have no network. Not tested on a device. No build started.

## 2026-12-11 12:27 PM MST — podcast covers saved on the phone as WebP (branch main)
Owner's ask: save covers on the phone "with compression" (WebP). Old code commented out, not deleted. No version bump. Commit marked [skip ci].
1. New `PodcastCoverStore`: each publisher cover, already downsampled to 384 px by `PodcastArtwork`, is saved as lossy WebP quality 80 (`WEBP_LOSSY` on Android 11+, `WEBP` below 100 quality on Android 9 and 10) in the app's cache folder under podcast-covers/, named by a hash of the feed address.
2. `PodcastsPage.requestArtwork` reads the phone copy first and only asks the feed when there is none or it is older than 30 days. A feed with no cover gets an empty marker and is asked again after 3 days. If the feed can't be reached, a saved cover is still shown. If a refresh finds the publisher removed the cover, the saved one is dropped.
3. The folder is kept under 10 MB, oldest files removed first; Android can also clear it when storage is low.
Checked before push: compiles, unit harness 377/377 pass, Robolectric round-trip test of save/read/refresh/missing (a flat 384 px test cover came to 906 bytes; real covers will be larger). No screen change, so no preview. Not tested on a device. No build started.

## 2026-12-11 12:36 PM MST — podcast playback speed (branch main)
Owner's ask: podcast playback speed ("Definitely!"). Old code commented out, not deleted. No version bump. Commit marked [skip ci].
1. New speed button at the right end of the podcast transport row (after −15s, Play, Stop, +30s), same metal style. Each tap steps 0.75× → 1× → 1.25× → 1.5× → 1.75× → 2× → back to 0.75×. TalkBack reads "Playback speed 1.5×. Tap to change."
2. `PlayerEngine` applies it with the platform's own `MediaPlayer.setPlaybackParams` (pitch kept), only for podcast episodes and only while playing, because the Android reference says a non-zero speed on a prepared player is the same as start(). It is reapplied on every start and resume. Music and radio always play at 1×. The media session reports the real speed, so lock-screen progress keeps pace.
3. Saved as `podcastSpeed` in the player prefs (`PlayerStore`), so it survives relaunch.
4. EQ: the speed change happens inside the player and doesn't change its audio session, which is what the equalizer attaches to. Not checked on a device.
Checked before push: compiles, unit harness 377/377 pass, Robolectric preview with an episode loaded at 1.5× in previews/podcast-speed-2026-12-11. Not tested on a device. No build started.

## 2026-12-11 12:45 PM MST — "Unavailable" kept on one line (branch main)
Owner's ask: "Unavailable" on the Compressor and Limiter cards broke across two lines ("Yes."). Old code commented out, not deleted. No version bump. Commit marked [skip ci].
1. `ProWidgets.ToggleCard` value line is now always one line. It starts at 15 sp and shrinks only as far as needed, down to 10 sp, to fit the card; side padding 1 dp (was 4 dp). The word stays "Unavailable". On the 6.7" phone it fits at about 14 sp; on a 360 dp small phone at about 11 sp. Longer values such as "Protection on" get the same fit.
Checked before push: compiles, unit harness 377/377 pass, Robolectric before/after (6.7" portrait, after also 360 dp small phone) in previews/unavailable-one-line-2026-12-11. Not tested on a device. No build started.

## 2026-12-11 01:51 PM MST — analyzers in the accent hue (UI review item 7, branch main)
Owner's ask: "Make all the analyzer display match the accent color hue, but different brightness." Old code commented out, not deleted. No version bump. Commit marked [skip ci].
1. `SpectrumBarsView` (Now Playing big view): the red/amber/green level zones are now the accent at three brightnesses, bright at the top, accent in the middle, dark at the bottom. The other spectrum bars already used accent shades.
2. `AnalogVuView` (Volume page and player VU meters): the over-0 dB arc, ticks and +1..+3 labels are a dark accent shade instead of red.
3. `VisualizerView` (the Advanced controls screen): follows the app accent instead of each preset's own colour; the multi-colour gradient, amber hot zone, red clip zone and red CLIP light are now accent shades; idle and unlit parts are a dark accent shade instead of grey/navy.
4. All follow the accent when it changes. The Butterchurn full-screen visualizer presets are left as they are (artwork, not an analyzer).
Checked before push: compiles, unit harness 377/377 pass, Robolectric before/after (6.7" portrait: Volume, Equalizer, Now Playing) in previews/analyzer-accent-2026-12-11. Not tested on a device. No build started.

## 2026-12-11 01:51 PM MST — Podcasts off the top tab row (UI review item 6, branch main)
Owner's ask: "Do it all" (the eight UI review fixes). Old code commented out, not deleted. No version bump. Commit marked [skip ci].
1. `ProWidgets.TabBar` now has four tabs: VOLUME, EQUALIZER, PRESETS, PLAYER. Podcasts open from the Podcasts button inside the Player tab, as before. While the podcast view is open, PLAYER stays lit. A saved last tab of PODCASTS still opens the podcast view inside PLAYER.
Checked before push: compiles, unit harness 377/377 pass. Previews for UI review items 1-6 and 8 are rendered together after the last of them (previews/ui-review-fixes-2026-12-11); before pictures are the review's own in previews/ui-review-2026-12-11. Not tested on a device. No build started.

## 2026-12-11 01:56 PM MST — Small-phone fit: shorter tabs, shorter preset cards, Linked Bands on the preset row

UI review item 2, approved ("All your list make sense. Do it all.").
- Top tab row is 48dp instead of 58dp; stacked icon and label nudged to clear the underline (ProWidgets.TabBar).
- Preset cards are 60dp instead of 76dp; title row scales with the card (ProWidgets.GenreCard).
- Linked Bands is a small toggle at the end of the EQ preset row instead of its own full-width row; the row scrolls sideways when it doesn't fit (ProPages EQ page).
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 01:58 PM MST — One title size on every preset card

UI review item 4, approved ("All your list make sense. Do it all.").
- All cards in the preset grid share one title size: the largest that fits every name, down to 68% of the normal 13sp. A name still too long stays on one line and ends in "...". Letter spacing 0.14 to 0.06 (ProWidgets.GenreCard, ProPages.buildGenreGrid).
- Also fixed the two previous entries' times (they were pushed at 01:51 PM) and moved the item 2 entry to the end, where new entries go.
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 02:01 PM MST — Playlist Search button is a magnifier icon

UI review item 5, approved ("All your list make sense. Do it all.").
- The bottom-row Search button on the playlist shows only the magnifier, in a slightly narrower button, so it no longer cuts off as "Searc...". It still reads "Search music" to TalkBack (ProPlayerViews.ToolButton.setIconOnly, ProPlayerPage.rebuildButtons).
- Every button in that row now uses one label size, so "Remove" no longer comes out smaller than the rest (ToolButton.setRow).
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 02:01 PM MST — Long titles scroll in the player strip; hold a radio station for its full name

UI review item 8, approved ("All your list make sense. Do it all.").
- The song title in the small player strip above the playlist scrolls slowly across (Android's built-in marquee, repeating) instead of ending in "..." (ProPlayerPage.buildCompactPlaylistStrip).
- Holding a station in the Radio list still selects it, and now also shows its full name and location in the app's status message (ProPlayerPage list long-press).
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 02:05 PM MST — Now Playing controls pinned to the bottom; cover shrinks to fit

UI review item 3, approved ("All your list make sense. Do it all.").
- In full-screen Now Playing, the seek bar, transport buttons and volume row stay pinned at the bottom. Only the part above them (source button, cover panel, VU meters, spectrum, Full-screen Visualizer) scrolls (ProPlayerPage bigMode).
- The cover shrinks, down to 90dp, so the cover, title and artist panel fits above the pinned controls, and grows back to its old size when there's room (ProPlayerPage.fitBigArt).
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 02:07 PM MST — Landscape: two-pane Equalizer, top folded by default

UI review item 1, approved ("All your list make sense. Do it all.").
- In landscape the Equalizer page puts the EQ graph and the spectrum on the left and the sliders and the Bass, Treble, Compressor and Limiter cards on the right. Portrait keeps the single column. It switches on rotation without restarting (ProPages.EqPage.arrange).
- Landscape keeps its own folded/unfolded top, folded by default, so the logo, status and tab row are hidden there until the user taps the bar. Portrait keeps its own saved choice (EqStore.Settings.proTopCollapsedLand, ProUiController).
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 02:16 PM MST — Podcasts: show cover, download or stream episodes, timeline with time left

Approved ("Podcasts should show their icon when loaded. Should be able to download or stream episodes. Need a timeline for playback on podcasts.").
- When an episode is playing, its show's cover (from the show's own feed, through the saved WebP cover store) sits beside the episode title on the Podcasts page and is the cover in Now Playing (PodcastsPage, PlayerEngine.loadArtAndFormat, PodcastCoverStore.shared).
- Each episode row has a Download button. It shows Waiting, then the percent, then Saved. Tapping Saved offers Delete download; tapping a running one offers Stop download. Files go to the app's own Podcasts folder from the feed's own enclosure address, with no extra permission (new PodcastDownloads).
- A saved episode plays from the phone; the rest stream as before (PlayerEngine.start).
- If a show's feed can't be reached, its saved episodes are listed so they still play offline.
- The timeline shows elapsed time on the left and time left on the right, and both follow the thumb while dragging to seek.
- Built-in Android libraries only. Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 02:22 PM MST — Buttons in rows touch, stacked button rows touch

Approved ("The UI has a lot of unnecessary space between buttons." / "No space. Just stick rows of buttons together.").
- Metal button faces can drop the clear edge kept for their glow, so neighbours meet edge to edge; the glow then shows as the accent border (MetalPanelDrawable.flush, IconButton.flush, ToolButton.flush).
- Player: the list-view transport, the Now Playing transport, shuffle and repeat, the six section tabs, the bottom tool rows (playlist, folders, radio), the playlist editor buttons, the compact playlist strip and the mini player's play/next all touch. The volume row, section tabs and Browser Playback row sit directly under each other.
- Equalizer: Save and Reset touch the preset button. Presets: the filter and sort buttons touch the search box and each other.
- Podcasts: the -/+ grid buttons touch, and the Discover row, search row and Featured/Top row stack with no gap.
- Buttons keep their own sizes. Cards (preset cards, Bass/Treble/Compressor/Limiter) and list rows are not buttons in a row and keep their spacing.
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 03:05 PM MST — Podcast episode images in a pinch-zoom grid, saved for offline

Approved ("Some podcasts have images for each episode... Those should be available like the logos, grids with pinch zoom." / "And save the images of the episodes if they have them.").
- A show's episode list is now a cover grid like the show logos: pinch or -/+ for 2-6 columns, remembered separately from the show grid.
- Each tile shows the episode's own image from the feed (itunes:image inside the item) when it has one, else the show cover, else its letter. Under it: the title (3 lines) and the Download / Waiting / NN% / Saved button. Tap a tile to play.
- Episode images are saved in the existing WebP cover cache (q80, 384 px, 30-day refresh, 10 MB cap unchanged), and a downloaded episode keeps its image link so it shows offline.
- Built-in Android libraries only. Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 03:40 PM MST — Playlist text size (pinch and ⋮ menu), cover cache 100 MB

Approved (playlist pinch plus a Text size menu choice: "Yes"; cover cache cap: "Yes", then "100mb").
- Pinch on the playlist sets its text size from 12 to 18 sp in half steps; the artist and time columns and the row height follow it in the same ratio. The size is remembered.
- ⋮ > Playlist text size picks the same value from 12 to 18 (14 is the default, the size the playlist already used). The old fixed compact playlist text (14/13 sp) is folded into this setting.
- The podcast cover and episode image cache cap goes from 10 MB to 100 MB (WebP q80, oldest dropped first; Android can still clear the cache folder when storage runs low).
- Built-in Android libraries only. Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 08:10 PM MST — Playlist track-number column widens with the text size

Approved ("And fix #1.").
- The # column in the playlist now grows with the playlist text size (its width times text size / 14 sp), so two-digit numbers no longer crowd the title at 18 sp. The header's # column moves with it. At 14 sp nothing changes.
- Old line commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 9:15 to 9:29 PM MST — Owner's own commits: README logo and tagline, 1.0.0-beta.18 (branch main)
Added on 2026-12-13 from git history; these were pushed by the owner and had no entry.
- a768550, 82ca331 (9:15–9:16 PM): logo image uploaded and added to the top of README.md.
- 33643e6 (9:18 PM): README tagline reworded.
- c612829 (9:28 PM): app.properties set to 1.0.0-beta.18, versionCode 65 [skip ci].
- f190657, f199887 (9:29 PM): README version row and the CHANGELOG entry for Beta 18 [skip ci]. CI #30 built f199887 and passed (run 48931019012).

## 2026-12-11 09:50 PM MST — Preset cards and rows touch and are bigger

Approved ("The preset buttons don't need space between them." / "If they are bigger they will be prettier.").
- Presets tab: the genre cards (Rock, Pop, ...) and the User presets & favorites rows have no gaps, side to side or top to bottom.
- Each card and row face now fills its whole space instead of keeping a clear edge for its glow, so the faces are bigger; the selected preset shows its accent border.
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 10:05 PM MST — Back steps through the app and never leaves it

Approved ("The back button should not leave the app. It should change modes or screens.").
- Order: tools drawer, open panel, advanced view, then the screen's own steps, then the tab you came from (up to 8 back). With nowhere left, Back stays put instead of sending the app to the background.
- Player: a podcast's episodes go back to the show list, then Discover; Now Playing goes back to the list; an open folder closes; the full-screen list closes; Folders, Radio, EQ and Settings go back to Playlist; then the previous tab.
- Podcasts tab: podcast steps first, then the previous tab (Player if none).
- Volume, Equalizer, Presets: the previous tab.
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 10:20 PM MST — Online album and single covers back on (MusicBrainz + Cover Art Archive)

Approved ("I say we use MusicBrainz for $0 up until we actually make money, and then pay.").
- Player > Settings > "Look up missing covers online" is shown again and works. It is off by default (the existing default, cover_lookup_default = false). With it on, a local track with no embedded cover is looked up in MusicBrainz and its front cover comes from the Cover Art Archive.
- MusicBrainz rules followed (rate limiting page, read Dec 12, 2026): at most one request about every 1.1 s, and a User-Agent of AudioEqualizerPro/<app version> ( https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro ), now with the real version instead of 1.0. No personal email.
- NOTICE (and the in-app copy) and docs/PRIVACY.md describe the lookup again. The switch label drops "(test)".
- Old lines commented out. Compile and 377 unit checks pass. No build.

## 2026-12-11 10:10 PM MST — Version 1.0.0-beta.19 (66) for a test build

Asked for ("Build").
- app.properties: versionName 1.0.0-beta.19, versionCode 66 (old values commented). README version row regenerated with tools/readme-versions.sh. CHANGELOG section added.
- Covers everything since 1.0.0-beta.18 (build 65, CI #30): preset cards touch and are bigger, Back stays in the app, online cover lookup switch back (off by default).
- One Run workflow on main follows this push.

## 2026-12-11 10:25 PM MST — Release notes for 1.0.0-beta.19

Asked for ("Build").
- CI #31 passed on 04702f0 (377 checks, release-signed). Branch release-1.0.0-beta.19 points at 04702f0 as the release target.
- docs/releases/v1.0.0-beta.19.md added. Docs only; lands after the built commit, target stays 04702f0. No tag pushed.

## 2026-12-11 10:15 PM MST — Player button label "Switch players"

Asked for ("How about "switch players"?").
- res/values/strings.xml: player_control_external ("Control browser / other app") and its short form player_source_browser_short ("Browser Playback") now read "Switch players". Old lines commented. The button controls whatever other app is playing, not one app.
- Label text only. No build.

## 2026-12-11 10:35 PM MST — Acoustic Space reverb works on the built-in player

Asked for ("Yes", to hooking the reverb up properly for the built-in player).
- Android documents PresetReverb as an output-mix auxiliary effect: created on audio session 0 (MODIFY_AUDIO_SETTINGS, already in the manifest) and heard only by a MediaPlayer attached to it with a send level. The old code made it as an insert on the active session and never attached it, so Studio/Club/Hall/Car did nothing.
- EqEngine: new applyReverb() creates the reverb on session 0 while the built-in player has a session and a reverb mode is on, and releases it otherwise. Also re-checked when the built-in player opens or closes in global mode. Old block commented out.
- PlayerEngine: attaches its MediaPlayer to the reverb (attachAuxEffect, send level 1.0) when prepared and whenever the reverb changes; send level 0 when off. Covers local files, radio and podcasts. sessionId now clears before telling EqEngine the player closed.
- Other apps never attach to it, so their audio is unchanged.
- No build.

## 2026-12-11 10:55 PM MST — Push-to-talk loudspeaker (experiment)

Asked for ("Could the app be used like a loudspeaker?", "Try it and see.", "I didn't tell you not to do it.", "It should be a push button on thing where it's only on while you're pushing the button. If you let up it's off.").
- ⋮ menu > Loudspeaker (test): hold the big button to talk; let go and the mic stops. Also stops on Close, on dismiss and in MainActivity.onPause.
- New LoudspeakerEngine: Android's AudioRecord (VOICE_PERFORMANCE source on Android 10+, MIC on 9) into AudioTrack in low-latency mode at the phone's native rate and buffer size. No third-party code.
- Live audio goes through the app's EQ: the AudioTrack's session is handed to EqEngine like the built-in player's, and handed back to the player on release.
- Feedback reduction checkbox (on by default, saved): new FeedbackShifter, a 5 Hz single-sideband frequency shift (255-tap Hilbert FIR), per Scheuing and Yang 2006 ("a few Hz", under 15 Hz negligible for speech). Always-on output limiter at about -6 dBFS.
- Mic permission is asked on the first press; after a permanent no it points to Settings.
- No manifest change: RECORD_AUDIO was already declared, and it runs only while the button is held on screen, so no microphone foreground service type is needed.
- docs/PRIVACY.md: microphone section lists the loudspeaker as a third on-device use.
- No build.

## 2026-12-12 2:30 PM MST — Linked Bands back on its own row

Asked for ("I just installed 19 and now my equalizer rubber bands are gone!", "FIX IT NOW!!!!!").
- ProPages EQ page: Linked Bands is back on its own full-width row under the preset row, the way it was before 5d292f8 (Dec 11): original text size and padding, no sideways-scrolling preset row, no forced preset button width. The 5d292f8 preset-row lines are commented out.
- The landscape/portrait re-layout (arrange) cleared every row after the preset row, which would also have removed the restored Linked Bands row. It now keeps both rows. Old loop line commented out.
- Tab height and preset card size from 5d292f8 unchanged.
- Compile and 377 unit checks pass. No build.

## 2026-12-12 2:45 PM MST — "Link" button on the EQ preset row

Asked for ("Just remove the word preset from the left and add a button on the right marked "link" and then there's room without a slider.", "I just told you to make that change.").
- ProPages EQ page: "Preset" label removed from the left of the preset row (and the gap that cleared it). A "Link" button at the right end of the row, after Save and Reset, turns Linked Bands on and off. The separate Linked Bands row (and its switch) is removed. The row does not scroll sideways.
- Link is styled like Save and Reset; no separate on/off look yet.
- Old lines commented out. New string pro_link. Compile and 377 unit checks pass. No build.

## 2026-12-12 ~2:30 PM MST — Link button: word above, round metal button with halo when on
- Approved: "the word link can go above the button so it doesn't add to the width" and "Like a little round metal button. When you tap it and it's on, it's it lights up, and if you tap it again, it lights off."
- ProPages: "Link" label sits above the button; button is a 26 dp round metal disc (36 dp view, 5 dp clear for the halo). Linked on: accent-color halo; off: no halo. Old lines commented out with date.
- No build.

## 2026-12-12 2:50 PM MST — Version 1.0.0-beta.20 (67) for a test build

Asked for ("finish up with that and, and uh, do a build so I can try it").
- app.properties: versionName 1.0.0-beta.20, versionCode 67 (old values commented). README version row regenerated with tools/readme-versions.sh. CHANGELOG section added.
- Covers everything since 1.0.0-beta.19 (build 66, CI #31): Switch players label, reverb on the built-in player, push-to-talk Loudspeaker (test), Linked Bands back then moved to the round Link button with halo.
- No other code changes. One Run workflow on main follows this push.

## 2026-12-12 3:05 PM MST — Release notes for 1.0.0-beta.20

- docs/releases/v1.0.0-beta.20.md: title, tag v1.0.0-beta.20, target 9134b48 (branch release-1.0.0-beta.20, pushed), notes to paste.
- CI #32 (run 49030423753) passed on 9134b48: 377 checks, release-signed, versionCode 67.

## 2026-12-12 5:40 PM MST — Player picks no track until you choose one

Asked for ("The player should not pre-load the first song in the local files.").
- PlayerQueue: a new list, or tracks added to an empty list, no longer make the first track current. App start with no saved track and opening a saved playlist also pick nothing.
- Play with nothing picked still starts the first track. Old lines commented out with date.
- Compile and 377 unit checks pass. No build.

## 2026-12-12 6:10 PM MST — Two-line title on the Player tab too

Approved ("Yes. No inconsistency. We have a collapsible top now.").
- ProUiController.showTab: header stays the two-line AUDIO EQUALIZER / PRO title on Player (and Podcasts) instead of switching to the one-line compact title, so the tabs no longer jump up when you switch. Old line commented out with date.
- Compile and 377 unit checks pass. No build.

## 2026-12-12 10:20 PM MST — Player: no corner title, tab glow shows, editor title gone

Asked for ("It says Iceblink Luck, a song title in the corner. That sucks. Make it stop." / "The selection glow thing is hidden under the edge of the button. Maybe they need a little margin." / "In the next image it says playlist editor. That sucks. Remove it. Don't bunch up the buttons weird like that either.").
- Playlist view top strip: song title removed; the five transport buttons share the width evenly.
- Player section tabs (Playlist, Folders, Radio, EQ, Settings, Podcasts): 5 dp margin round the row; the chosen tab is drawn last with its full halo over its neighbors. Tabs still touch each other.
- Full-screen playlist: "Playlist editor" title removed; search, play, up and down spread evenly in equal cells, Done at the right.
- Old lines commented out with date. Compile and 377 unit checks pass. No build.

## 2026-12-12 10:35 PM MST — Full-screen playlist top row matches the bottom row

Asked for ("Yeah, the buttons at the top in full screen playlist editor are bad.").
- Search, Play, Up, Down and Done are now the same square metal buttons as Add/Remove/Save/Load/Queue, equal widths, touching, no overlap. Done (check icon + "Done") moved into that row; the separate Done text button is hidden while the editor is open (still used for the radio list).
- Disabled tool buttons (nothing selected) show a dim icon.
- Replaces the evenly spaced round buttons from 204b046. Old lines commented out with date. Compile and 377 unit checks pass. No build.

## 2026-12-12 10:45 PM MST — Player follows whichever app is playing; Switch players removed

Approved ("Absolutely. It should just switch automagically.").
- ProPlayerPage.syncNow: the built-in player is shown while it plays or loads. Otherwise, if another app's media session is playing (e.g. Suno in a browser), the player shows that app's track and its buttons control it; it stays on that app while it is only paused. Checked every 0.5 s while the built-in player is not playing.
- Switch players buttons removed from Playlist and Now Playing; Full screen now takes the whole row.
- Seeing other apps still needs the app's notification access turned on in Android settings.
- Old lines commented out with date. Compile and 377 unit checks pass. No build.

## 2026-12-12 10:55 PM MST — Seek slider follows the other app's timeline

Approved ("The line gadget doesn't connect to the timeline in Suno. Could it?" then "Yes").
- When the player is following another app, the Now Playing slider and times show that app's position and length (from its media session), updated every 0.5 s while it plays.
- Dragging the slider seeks that app when it allows seeking. If the app reports no position or length, the slider stays off as before.
- Old lines commented out with date. Compile and 377 unit checks pass. No build.

## 2026-12-12 11:10 PM MST — Tap the Now Playing cover to expand it (music)

Asked for ("How about when you tap the now playing image it expands to the full size of the panel?" / "No. The whole area. Over the rivets." / "Width is the important factor." / "Just do the cover expansion for music tracks.").
- Now Playing: a tap on the cover lays it over the outer frame from its top edge (rivets covered) down to the bottom of the Now Playing panel, fitted to the width, dark behind any leftover space. A tap closes it. It closes when the view or player tab changes and follows track changes.
- Music only; no podcast change. ArtView gets a bitmap() getter. Compile and 377 unit checks pass.

## 2026-12-12 11:12 PM MST — Version 1.0.0-beta.21 (68) for a test build

Asked for ("I need a build with the corrections from before." / "Just do the cover expansion for music tracks.").
- app.properties: versionName 1.0.0-beta.21, versionCode 68 (old values commented). README version row regenerated with tools/readme-versions.sh. CHANGELOG section added.
- Covers everything since 1.0.0-beta.20 (build 67, CI #32): no preselected track, two-line title everywhere, playlist strip/tab glow/editor fixes, player follows other apps, other app's timeline, music cover expand.
- One Run workflow on main follows this push.

## 2026-12-12 11:20 PM MST — App bundle (.aab) build added to CI

Asked for ("Then build the aab.").
- New tools/build-aab.sh: after ./build-apk.sh, links resources in proto format, lays out the base module (manifest/, dex/, res/, assets/, resources.pb), runs bundletool build-bundle, signs with the release key (jarsigner, SHA-256), validates, writes build/SHA256SUMS-aab.txt.
- ci.yml: "Build app bundle" step downloads bundletool 1.18.3 (Google, Apache 2.0; build-time only, not in the app) and runs the script before the release key is removed; new artifact audio-equalizer-pro-aab. APK artifact and its SHA256SUMS.txt unchanged.
- App code unchanged from 1.0.0-beta.21 (ecf2d4a). One Run workflow on main follows this push.

## 2026-12-12 11:25 PM MST — Release notes for 1.0.0-beta.21

- docs/releases/v1.0.0-beta.21.md: title, tag v1.0.0-beta.21, target ecf2d4a (branch release-1.0.0-beta.21), notes to paste. APK from CI #33, signed app bundle from CI #34 (both passed). No build.

## 2026-12-12 11:30 PM MST — EQ switches no longer cut off

Asked for ("The controls at the bottom chop off the sides of the curves" / "I don't know why it has to shrink. Why doesn't it fit?" / "Just kill the margins.").
- Cause: each Bass/Treble/Compressor/Limiter card had 8 dp padding on both sides. On a 360 dp wide screen that left about 58 dp inside, less than the 66 dp switch, so the card clipped the switch's round ends (knob on one side, track on the other).
- ProWidgets.ToggleCard: side padding removed; clip-to-padding and clip-children off. The switch keeps its size and now uses the card's full width. Title and value keep their old 8 dp inset as margins, so they look the same.
- Old lines commented out with date. Compile and 377 unit checks pass. Preview at 360 dp: switches whole. No build.

## 2026-12-12 11:33 PM MST — Version 1.0.0-beta.22 (69) for a test build

Asked for ("Great. Build it.").
- app.properties: versionName 1.0.0-beta.22, versionCode 69 (old values commented). README version row regenerated with tools/readme-versions.sh. CHANGELOG section added.
- Covers everything since 1.0.0-beta.21 (build 68, CI #33/#34): EQ switch cards no longer cut off (327c710).
- One Run workflow on main follows this push (APK and signed app bundle).

## 2026-12-12 11:32 PM MT: Release notes for 1.0.0-beta.22
<!-- 2026-12-13: heading time corrected from "(late)" to the commit time of d6024bd. -->

- docs/releases/v1.0.0-beta.22.md added: title, tag v1.0.0-beta.22 (his to make), target release-1.0.0-beta.22 at 9266ef4, build 69, CI #35 run 49077037219 (APK and signed app bundle, passed).

## 2026-12-13 3:59 AM MT: Playlist editor: smaller text, no column minimum, working pinch, thinner margins

<!-- 2026-12-13: heading time corrected from 4:20 AM to the commit time of 39203f5. -->
From his list ("Problems with the playlist editor", then "Ok").
- PlayerStore: playlist text size floor 12 sp -> 7 sp (menu now lists 7-18).
- ProPlayerPage: pinch kept the size unrounded through the gesture; rounding each tiny step to 0.5 sp had made pinching do nothing. The full-screen editor is the same list, so it follows the text size and pinch.
- ProPlayerViews/ProPlayerPage: playlist header words and height shrink with the text size.
- PlaylistColumnLayout: Title/Artist/Duration columns have no minimum width (2 dp only keeps the two dividers apart).
- Editor side and bottom margins 8 dp -> 2 dp.
- Not done yet: sideways scroll for long folder names, parent-folder button, bottom equalizer button (not found in the editor; asked him for a screenshot).
- Previews: previews/playlist-editor-2026-12-13/. No build.

## 2026-12-13 4:45 AM MT: Documentation brought up to date through 1.0.0-beta.22 and 39203f5

His words: "All documentation is supposed to get updated with every build, which means proper procedures aren't being followed." Docs only: no code change, no version change, no build. [skip ci].
- docs/RELEASING.md: new "Every build" checklist (version, CHANGELOG, Run workflow, release branch, release notes, version history, push log, every other doc, developer handoff, report with APK and .aab links); new App bundle (.aab) section; version code list through 69, next build 70.
- docs/BUILDING.md: beta.22 values, build-tools 36.0.0, build-aab.sh and .aab outputs, install by package com.purdydesign.audioequalizerpro, Podcast Index and signing secrets.
- docs/TESTING.md: 40 cases / 377 assertions, new covered areas, UI previews section, manual matrix rows for the Pro screen, player following other apps, podcasts, playlist editor, reverb, loudspeaker, cover lookup.
- docs/ARCHITECTURE.md: current size and package, Pro screen, music player, podcasts, visualizer/loudspeaker/reverb tables; retired YouTube files marked; station logos removed; Settings write side recorded as copy-on-write; player_store and loudspeaker_prefs added.
- docs/ROADMAP.md: current release beta.22; new Product track section (done and open items); the out-of-scope line against a media playback service removed (the built-in player has one).
- docs/README.md: push log, version history and developer handoff listed; rule 5, every build updates every document.
- README.md: player follows other apps, playlist text 7–18 sp, CI builds are release-signed and include the .aab.
- CHANGELOG.md: [Unreleased] lists 39203f5; beta.17 entry added; beta.18 marked CI #30 passed.
- docs/releases/README.md: rows for beta.17 to beta.22 (17 and 18 have no notes files).
- docs/PRIVACY.md: removed the line saying covers are never looked up online; podcast covers saved on disk and downloads recorded; notification access covers following other apps.
- This log: two heading times corrected; the owner's Dec 11 README and beta.18 commits recorded.
- The developer handoff stays on the docs/developer-handoff-2026-12-11 branch (updated in a separate push, recorded below).
- Commits: 62c1acc on main (all the above). Developer handoff and journal rewritten through beta.22 on the docs/developer-handoff-2026-12-11 branch: 57d2313. The handoff stays on that branch (the repo keeps it on a docs-only branch); docs/README.md on main links to it.

## 2026-12-13 6:55 AM MT: Folded top opens on a downward swipe

His ask ("could we have it respond to a downstroke as well as the button spot?", then "Yes").
- ProWidgets.CollapseBar: when the top is folded, a downward swipe starting anywhere on the bar opens it, the same as tapping the arrow. Swipes that start in the page still scroll the page. No look change. No build.

## 2026-12-13 8:22 AM MT: Set version to 1.0.0-beta.23 (70)

Asked for ("Build it.").
- app.properties: versionName 1.0.0-beta.23, versionCode 70 (old values commented). README version row regenerated with tools/readme-versions.sh. CHANGELOG [Unreleased] moved into a 1.0.0-beta.23 section.
- Covers everything since 1.0.0-beta.22 (build 69, CI #35): playlist editor text size, pinch, columns, margins (39203f5); folded top opens on a downward swipe (56cdb64).
- One Run workflow on main follows this push (APK and signed app bundle).

## 2026-12-13 8:42 AM MT: Release notes and docs for 1.0.0-beta.23

- docs/releases/v1.0.0-beta.23.md added: title, tag v1.0.0-beta.23 (his to make), target release-1.0.0-beta.23 at 0bb7eb1, build 70, CI #36 run 49126788617 (APK and signed app bundle, passed).
- docs/releases/README.md row, ROADMAP current release and done items, TESTING check count and two manual checks.
- docs/DEVELOPER_HANDOFF.md added on main (current state); the docs branch docs/developer-handoff-2026-12-11 gets the same section plus a journal entry.

## 2026-12-13 8:50 AM MT: Handoff brought up to date through 1.0.0-beta.23

- Docs branch docs/developer-handoff-2026-12-11 at d98992f: handoff "Where things stand" (last build beta.23, next code 71), recent builds table with the beta.23 APK and AAB links, tags line; journal row for beta.23.
- main docs/DEVELOPER_HANDOFF.md cut to a pointer to the branch with the current build, so the two don't drift.

## 2026-12-13 8:42 AM MT: Radio search and Full screen share one row

Asked for ("The full screen button and the search button could share a row.").
- Commit 8261e36 on main. ProPlayerPage.buildTable: the station search moves into the Full screen bar and takes the width the button leaves; old placement commented out. syncExpandedListBar: on Radio with the search showing, Full screen sits at its own width beside it; everywhere else it takes the whole row as before. In full screen the search sits beside Done.
- Previews (Robolectric, before and after at 411x891, 384x780 and 360x640 dp): /mnt/project-files/audio-equalizer-pro/previews/radio-row-2026-12-13/. At 384x780 dp about two and a half station rows show with the top open (about one before). At 360x640 dp still no station row shows with the top open; nothing else changed.
- CHANGELOG [Unreleased], TESTING manual row, DEVELOPER_HANDOFF (main and docs branch) updated in the docs commits after this one. No build.

- Docs commit 212dfd6 on main (CHANGELOG, TESTING, DEVELOPER_HANDOFF pointer, this log). Docs branch docs/developer-handoff-2026-12-11 at f9ee6f8: handoff "main now" row and a journal row for 8261e36.


## 2026-12-13 8:43 AM MT: Default EQ preset is Headphones

Asked for ("The default EQ profile should be Headphones." "I think it defaults to Car.").
- Commit 4293700 on main. EqStore.Settings: `activePresetId` starts as `headphones` (was `car_bass`), and a settings blob with no active preset falls back to `headphones`. Old lines commented out. Covers new installs and a settings reset (both use a fresh Settings). Existing users keep the preset they saved. Restore factory presets never changed the active preset and still doesn't.
- Left on Car Bass, not part of this ask: a new Bluetooth device rule's preset (`BtDeviceRule.presetId` and its fallback), the per-app rule fallback (`AppPresetRule.fromJson`), and the built-in Spotify per-app rule (off by default).
- Unit harness not run in this session (no Android SDK here); the change is two string defaults. CHANGELOG [Unreleased] updated. No build.
- Docs commit 76e37cc on main (DEVELOPER_HANDOFF pointer, this log). Docs branch docs/developer-handoff-2026-12-11 at e703449: handoff "main now" row and a journal row for 4293700.

## 2026-12-13 8:45 AM MT: Podcast grid tiles no longer flicker

Asked for (first two episode tiles in the Joe Rogan grid "flickering", "the cover flickered on and off really fast", then "Yes" to the fix).
- Commit 831347f on main. Cause, read in PodcastsPage.java (not reproduced on a phone): the episode image cache was 6 MB, about ten 384 px images (about 590 KB each), while the grid shows 12 or more tiles; the show cover cache (8 MB) had the same limit in the Discover grid. Each arriving image redrew the whole grid, tiles whose image had been evicted showed the show cover and asked for it again, and that load evicted another tile on screen: a loop.
- Fix: both caches sized by `artCacheBytes`: two screens of ARGB_8888 pixels, capped at half of 20% of the app heap each, never below the old 6 MB and 8 MB (Android's bitmap cache guidance, developer.android.com cache-bitmap, read Dec 13). An arriving episode image updates only the tiles showing it; an arriving show cover updates only that show's tiles and never replaces an episode's own image (`ownArt`). Old lines commented out.
- Checked: whole tree compiles (javac 21 against Robolectric android-all 14 as SDK stand-in, stub R). Unit harness not run. CHANGELOG [Unreleased], TESTING row, DEVELOPER_HANDOFF (main and docs branch) updated. No build.
- Docs commit fcc0335 on main (CHANGELOG, TESTING, DEVELOPER_HANDOFF pointer, this log). Docs branch docs/developer-handoff-2026-12-11 at a38845b (main now row, journal row).

## 2026-12-13 10:05 AM MT: Folders view works like the playlist; sideways slide and up one folder

Asked for ("The folders view doesn't pinch zoom or work like the playlist view.", then "Yes. Playlist works well now." to: match the playlist view (pinch, text size, columns, thin margins) and add sideways scroll and up-a-level, push with no build). Sideways scroll and up-a-level are items 3 and 4 of the Dec 13 playlist editor list.
- Commit 2426599 on main. Old code commented out with dated notes.
- Text size: the Folders view shares the playlist text size (one setting): rows, headings, row height, # column and folder icon follow it; pinch works in Folders (`dispatchTouchEvent`), and ⋮ Playlist text size changes it too. Menu label unchanged.
- Columns: folder list Folder/Tracks divider has no minimum (2 dp sliver, `PlaylistColumnLayout.folders()`); the song table already had none once a divider moved.
- Margins: Folders gets the Full screen button (same `expandedListToggle` as playlist and radio); full screen uses the 2 dp side and bottom margins; Done or Back closes it.
- Up a level: Folders lists one level of the tree (`folderPath`, `buildFolderRows`): subfolders with counts that include their subfolders, plus "Songs in this folder" when the folder has songs of its own. A folder with no subfolders opens its song table as before. "Up one folder" replaces "Back to folders"; Back does the same, then closes full screen. A rescan that removes the listed folder goes back to the top.
- Sideways scroll: a sideways drag on the Folders list (not on a divider) slides the Folder or Filename column's text left to show the end of long names (`folderShift`, `TableRow.titleShift`); columns and the Tracks/Artist/Dur values stay put. Vertical swipes and taps are unchanged.
- Bottom EQ button (item 6) left alone: another thread removes the Player EQ sub-tab.
- Checked: unit harness 384 passed, 0 failed (javac against Robolectric android-all 14 as SDK stand-in); new checks for the folder column minimum and icon width. Whole tree compiled and rendered in the Robolectric preview harness. Previews: /mnt/project-files/audio-equalizer-pro/previews/folders-view-2026-12-13/ (before/ and after/). No build.
- Docs commit 71bd59d on main (CHANGELOG, TESTING, ARCHITECTURE, DEVELOPER_HANDOFF pointer, this log). Docs branch docs/developer-handoff-2026-12-11 at de2066e: handoff "main now" row, open items row, journal row for 2426599.

## 2026-12-13 8:46 AM MT: Bluetooth and per-app rules default to Headphones

Asked for ("They should all default to headphones.").
- Commit 54a47f6 on main. EqStore: a new Bluetooth device rule starts on `headphones` (`BtDeviceRule.presetId`); a Bluetooth or per-app rule with no saved preset falls back to `headphones` (both `fromJson`); the five built-in per-app rules in `createDefaultAppRules` (Spotify was Car Bass, YouTube Music EDM / Club, YouTube and Audible Vocal / Podcast, SoundCloud Deep Sub) start on `headphones`. Old lines commented out.
- Built-in per-app rules are made only when an install has none saved, so existing users keep theirs. Saved Bluetooth rules keep their preset.
- Still not Headphones: the phone-speaker route preset (`phonePresetId`, Phone Speaker). Not part of this ask.
- Unit harness not run in this session (no Android SDK here). CHANGELOG [Unreleased] updated. No build.
- Docs commit 8ecc7b6 on main (DEVELOPER_HANDOFF pointer, this log). Docs branch docs/developer-handoff-2026-12-11 at e3d58f0: handoff "main now" row and a journal row for 54a47f6.

## 2026-12-13 8:53 AM MT: Default accent hue 31; color wheel on Accent color buttons

Asked for ("Can we change the orange default to hue 31? And we still don't have any kind of color wheel or rainbow on the button for Accent Color in Settings.").
- Commit 5cc24fd on main. Old lines commented out with dated notes.
- Default accent: hue 35 `#FFA21F` to hue 31 `#FF931F`, same saturation (0.88) and brightness (1.0), matching the Settings hue slider at 31: `EqStore.DEFAULT_UI_ACCENT`, `styles.xml` colorAccent, `tools/gen-accent-themes.py` (re-run; only `AccentAlert_default` and `AccentTheme_default` changed in `accent_themes.xml`). A saved `#FFA21F` or `#FF8A1F` moves to the new default (`OLD_DEFAULT_UI_ACCENT_2`); any other pick is kept. Amber `#FFB300` unchanged. Preset accent (`DEFAULT_ACCENT`) unchanged.
- Color wheel: new `ProWidgets.AccentWheelDrawable`, drawn in code (original): steel bezel, 12-hue rainbow ring from `HueSliderView.colorForHue`, sunken well and the current accent as a glowing center. Added to All tools > Settings Accent color (had none) and to Player > Settings Accent color (replaces the flat 8-slice `ic_accent_wheel.xml` from 4eab8f7, which stays in res, unused). The center follows a new pick.
- Checked: whole tree compiles (javac against android-all 16, stub R); unit harness 379 passed, 0 failed, with new checks for the default and the migration; Robolectric previews at 384x780 dp: /mnt/project-files/audio-equalizer-pro/previews/accent-2026-12-13/ (before/ and after/, plus a hue 35 vs 31 swatch). No build.
- Docs: CHANGELOG [Unreleased], ARCHITECTURE, TESTING row, DEVELOPER_HANDOFF pointer, this log. Handoff branch docs/developer-handoff-2026-12-11: "main now" row and a journal row.

## 2026-12-13 8:57 AM MT: Build 1.0.0-beta.24 (versionCode 71)

Asked for ("Yes. And build.", to attaching the repo and pushing the accent change).
- Pushed 5cc24fd (accent hue 31 and color wheel) and docs 1399239 to main; handoff branch 33dcf34.
- Version commit 2303405 on main: app.properties 1.0.0-beta.24, versionCode 71 (old values commented); README version table regenerated; CHANGELOG [Unreleased] moved to [1.0.0-beta.24]; RELEASING codes list (next build takes 72).
- CI #37 (run 49130803574) started with Run workflow on main at 2303405: passed, release-signed, 386 unit assertions, 0 failed. Artifacts: APK https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49130803574/artifacts/16683106599 and .aab https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49130803574/artifacts/16683375993 (expire 2026-12-27).
- Release target branch release-1.0.0-beta.24 pushed at 2303405. Tag v1.0.0-beta.24 and the GitHub release are the owner's to make.
- In the build: 8261e36, 4293700, 831347f, 2426599, 54a47f6, 5cc24fd. Not in it: the Player EQ sub-tab removal (not pushed).
- Docs: release notes docs/releases/v1.0.0-beta.24.md and index row, ROADMAP current release and done rows, TESTING check count, DEVELOPER_HANDOFF pointer, this log. Handoff branch docs/developer-handoff-2026-12-11: current build, main now and journal rows.

## 2026-12-13 9:04 AM MT: Orange swatch is the hue 31 default

Asked for ("Custom hue 31 has not replaced the orange preset.").
- Commit e8cc71c on main. The accent picker's Orange swatch (second of ten) was #FF6600, so the hue 31 default #FF931F matched no swatch and no ring showed. tools/gen-accent-themes.py SWATCHES: Orange is now 0xFF931F (old list commented); re-run, so AccentThemes.SWATCH_COLORS and the AccentTheme_s1 / AccentAlert_s1 overlays are #FF931F. One picker serves All tools > Settings and Player > Settings, so both change. Default and Orange are now one color: the ring lands on Orange on a fresh install, and hue 31 on the slider lands on it too.
- EqStore: a saved #FF6600 moves to the default (OLD_ORANGE_SWATCH), alongside the old #FFA21F and #FF8A1F defaults. Old line commented. Other picks kept.
- Checked: unit harness 388 passed, 0 failed (two new checks: Orange swatch equals the default; a saved #FF6600 moves to it). No build. Not in beta.24.
- Docs: CHANGELOG [Unreleased], TESTING, DEVELOPER_HANDOFF pointer, this log. Handoff branch docs/developer-handoff-2026-12-11: main now row and a journal row.

## 2026-12-13 9:08 AM MT: Build 1.0.0-beta.25 (versionCode 72)

Asked for ("Build it again with the fix.").
- Version commit 869c594 on main: app.properties 1.0.0-beta.25, versionCode 72 (old values commented); README version table regenerated; CHANGELOG [Unreleased] moved to [1.0.0-beta.25]; RELEASING codes list (next build takes 73).
- CI #38 (run 49131927745) started with Run workflow on main at 869c594: passed, release-signed, 388 unit assertions, 0 failed. Artifacts: APK https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49131927745/artifacts/16683108210 and .aab https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49131927745/artifacts/16682754250 (expire 2026-12-27).
- Release target branch release-1.0.0-beta.25 pushed at 869c594. Tag v1.0.0-beta.25 and the GitHub release are the owner's to make.
- In the build since beta.24: e8cc71c (Orange swatch is the hue 31 default). Release notes cover everything since beta.23, since the owner may skip a GitHub release for beta.24. Not in it: the Player EQ sub-tab removal (not pushed).
- Docs: release notes docs/releases/v1.0.0-beta.25.md and index row, ROADMAP, TESTING check count, DEVELOPER_HANDOFF pointer, this log. Handoff branch docs/developer-handoff-2026-12-11: current build, main now, artifacts and journal rows.

## 2026-12-13 9:17 AM MT: Player EQ sub-tab deleted

His answer to whether it could go without moving its preset arrows and EQ switch: screenshots with the EQ button and panel blanked out, then "Fucking destroy that tab on the bottom. Don't comment it out. DELETE IT!!!!!!!!"
- 6b83347: ProPlayerPage: EQ sub-tab deleted outright, not commented out (buildEqBox, EqMiniView, syncEq, stepPreset, the eq* fields, two unused imports). Player sub-tabs: Playlist, Folders, Radio, Settings, Podcasts.
- ProPlayerViews.SubTabBar takes the sub-tab id at each position (setSelected takes an id, the listener reports one), so a tab can be left out without renumbering.
- PlayerStore: SUB_EQ deleted; other numbers unchanged so saved settings still match. A Player last left on EQ (saved 3) opens on Playlist.
- strings.xml: player_sub_eq, player_eq_title, player_eq_on, player_eq_prev, player_eq_next, player_eq_open deleted.
- The preset arrows and EQ switch were not moved anywhere: the Equalizer tab keeps its preset dropdown; EQ on/off stays in the ⋮ menu.
- Checked: whole app compiles (javac against Robolectric android-all 14 with a generated R; again against android-all 16 after applying on main at 83454a8). Unit harness 388 passed, 0 failed. No previews rendered (preview harness not in this container); his screenshots are in previews/player-eq-removed-2026-12-13/before.
- Written in the Player EQ thread (patches in patches/player-eq-deleted-2026-12-13/), applied and pushed from the accent thread, which has push access.
- Docs: CHANGELOG [Unreleased], ARCHITECTURE, DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 9:31 AM MT: Build 1.0.0-beta.26 (versionCode 73)

Asked for ("Build 26").
- Version commit e758eab on main: app.properties 1.0.0-beta.26, versionCode 73 (old values commented); README version table regenerated; CHANGELOG [Unreleased] moved to [1.0.0-beta.26]; RELEASING codes list (next build takes 74).
- CI #39 (run 49134454982) started with Run workflow on main at e758eab: passed, release-signed, 388 unit assertions, 0 failed. Artifacts: APK https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49134454982/artifacts/16685086062 and .aab https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49134454982/artifacts/16684592520 (expire 2026-12-27).
- Release target branch release-1.0.0-beta.26 pushed at e758eab. Tag v1.0.0-beta.26 and the GitHub release are the owner's to make.
- In the build since beta.25: 6b83347 (Player EQ sub-tab deleted). Release notes cover everything since beta.23.
- Docs: release notes docs/releases/v1.0.0-beta.26.md and index row, ROADMAP, TESTING, DEVELOPER_HANDOFF pointer, this log. Handoff branch docs/developer-handoff-2026-12-11: current build, main now, artifacts and journal rows.

## 2026-12-13 9:45 AM MT: commit 51bc583 (branch main)

Asked for ("On the radio section remove "starter dial" and remove the bar that says station and location.").
- Radio: the Starter Dial label is gone and the Station / Location header bar is hidden on Radio only; Playlist and Folders keep their headers. Old code commented out (`ProPlayerPage`, `strings.xml`). The starter stations still list when the search is empty.
- Checked: whole app compiles (javac with a generated R), 0 errors.
- Also tried to post the beta.26 GitHub release through the API on his yes ("Yes, try posting releases."): refused, HTTP 403 "Creating, editing, or deleting releases is not permitted for this session type." Tags and releases stay his.
- Docs: CHANGELOG [Unreleased], ARCHITECTURE, DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 9:43 AM MT: commit 14a1f16 (branch main)

Asked for ("Don't draw a radio icon next to the station names.").
- Radio rows: the radio icon column is 0 wide and no icon is drawn (`ProPlayerPage.COLS_RADIO`, `logoCol = -1`). Rows are the star, the station name, then location over genre. The Now Playing fallback art is unchanged. Old code commented out.
- Checked: whole app compiles, 0 errors.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 9:50 AM MT: commit 111a444 (branch main)

Asked for ("When in full screen there is a done button at the top. It could also have two down arrows since that's what it does.").
- New icon "double_arrow_down" in `ProIcons` (two stacked expand_more chevrons, built in this file).
- Playlist editor Done uses it instead of the check mark; the Radio and Folders full-screen Done shows it before the word. Full screen (closed) has no icon, as before. Old code commented out.
- Checked: whole app compiles, 0 errors; icon shape drawn and looked at.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 9:55 AM MT: commit fd0088e (branch main)

Asked for ("Instead of an illuminated button with a line around it, could the active button just have a halo effect?").
- Player sub-tab bar: the chosen tab draws no lit accent fill and no accent border line; only the blurred halo behind it, plus the icon halo and accent-colored icon and label. New `MetalPanelDrawable.haloOnly(boolean)` skips the border. Old code commented out.
- Not changed: the main tabs (underline) and lit icon buttons such as shuffle and repeat (still have the border).
- Checked: whole app compiles, 0 errors; unit harness 388 passed, 0 failed.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 10:05 AM MT: commits 9b02883 and b4db01e (branch main)

Asked for ("The circles around the round buttons light up but get cut off into boxes. Not good. I want nice halos. Soft glows. Let's try it on all the buttons if the same type and see how it looks in a build." and "Make the link button in the EQ metal, not black. Scoot the icons in the other buttons closer to the labels so the listed preset at left has more room. Also make that font smaller.").
- 9b02883: lit buttons draw a soft blurred glow the shape of the button (round stays round) with no accent line. `IconButton`, `ToolButton`, genre cards and the Player sub-tabs. Parents up to three levels stop clipping the glow (`ProWidgets.unclipParents`, skips scrolling lists). Old code commented out.
- b4db01e: EQ Link button is a spun-steel disc (`ProWidgets.SteelButtonDrawable`) with the soft halo while linked; Save and Reset icon gap 6 to 2 dp, side padding 10 to 8 dp; preset name 14 to 12.5 sp. Old code commented out.
- Checked: whole app compiles, 0 errors; unit harness 388 passed, 0 failed; Robolectric renders of the lit buttons and the EQ row (previews in `previews/eq-row-2026-12-13/`).
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci]. Build beta.27 follows (asked for).

## 2026-12-13 10:10 AM MT: commit 09c65dd (branch main), build 1.0.0-beta.27

Asked for ("Let's try it on all the buttons if the same type and see how it looks in a build.").
- app.properties versionCode 74, versionName 1.0.0-beta.27 (old values commented out); README table regenerated and checked; CHANGELOG [1.0.0-beta.27]; RELEASING code list (next 75).
- Run workflow on main: [CI #40](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49138143903) passed, 388 assertions, release-signed APK (artifact 16686178091) and `.aab` (artifact 16686257159), expire 2026-12-27.
- Target branch `release-1.0.0-beta.27` pushed at 09c65dd. Tag `v1.0.0-beta.27` and the GitHub release are the owner's.
- Docs: releases/v1.0.0-beta.27.md (notes cover everything since beta.26), releases/README, ROADMAP, TESTING, ARCHITECTURE, DEVELOPER_HANDOFF (main and docs branch), DEVELOPER_JOURNAL, this log. [skip ci].

## 2026-12-13 10:25 AM MT: commit fcb3cc3 (branch main)

Asked for ("The presets don't show much light at all. These need to be much bigger halo effects and should not be cut off by box areas. Also please make the link button smaller." and "The halo around presets is almost nothing.").
- Cause: in beta.27 the preset cards and rows never unclipped their parents, so their halo was clipped to the card, and touching neighbours covered it.
- Preset cards and rows: halo reach 28 dp (`MetalPanelDrawable.haloDp`), brighter (wide pass twice plus a tight pass, full strength on rows too, was 0.9), parents unclipped on attach, chosen card and its grid row lifted over neighbours (`setTranslationZ`, no shadow). Old code commented out.
- EQ Link button 22 dp (was 30).
- Checked: whole app compiles, 0 errors; unit harness 388 passed, 0 failed; Robolectric renders in `previews/preset-halo-2026-12-13/`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 10:35 AM MT: commit 7a33bcb (branch main)

Asked for ("It should look like it comes from behind the buttons, so it shouldn't so dramatically over shine the neighboring buttons." then "Fix it.").
- Chosen preset card or row is drawn under its neighbours (`setTranslationZ` 0, others and other grid rows at `HALO_Z`), so the strong 28 dp halo shows only past the outer edges, at the rounded corners and between cards.
- Faint light over the neighbours: `ProWidgets.HaloSpill` in the grid's (cards) or list's (rows) overlay at 35% strength via `MetalPanelDrawable.drawHalo`; it follows layout and is removed on detach. Containers holding it draw their overlay (`setWillNotDraw(false)`). New id `halo_spill`.
- fcb3cc3's lift of the chosen card over its neighbours commented out.
- Checked: whole app compiles, 0 errors; unit harness 388 passed, 0 failed; Robolectric render `previews/preset-halo-2026-12-13/presets-behind.png` (beta.27 beside the new look).
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 10:45 AM MT: commit 6fa88fe (branch main)

Asked for ("We may need to slim them a few pixels." and "It should be able to show around the edges just enough to look selected.").
- Preset cards and preset rows: the metal face is inset 2 dp on every side (new `MetalPanelDrawable.inset(dp)`, `ProWidgets.PRESET_SLIM_DP`), leaving a 4 dp seam between neighbours where the chosen preset's glow from behind shows. Old `flush()` lines commented out.
- Checked: whole app compiles, 0 errors; unit harness 388 passed, 0 failed; Robolectric render `previews/preset-halo-2026-12-13/presets-slim-2dp.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 10:47 AM MT: commit 29d19b3 (branch main)

Asked for ("A little less.").
- `ProWidgets.PRESET_SLIM_DP` 2 to 1.5 dp, so the seam around preset cards and rows is 3 dp. Old value commented out.
- Checked: whole app compiles, 0 errors; Robolectric render `previews/preset-halo-2026-12-13/presets-slim-1.5dp.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 10:55 AM MT: commit 2f45502 (branch main)

Asked for ("Of course the icon and the settings envelope will light up a little too, right?" and "The unselected ones could be dimmer.").
- `GenreCard`: on the chosen card the medallion ring glows (blurred accent stroke plus a bright ring), a soft accent glow sits inside the medallion and the icon is brighter; on the others the ring (alpha 110, was 170), icon and art are dimmer (`SpectrumBarsView.DIM_ALPHA` 150).
- `SpectrumBarsView.drawMini(..., lit)`: lit draws brighter bars over a soft blur of themselves; not lit draws them at `DIM_ALPHA`. `GenreCard` and `PresetRow` pass `selected`. The old 5-argument `drawMini` is unchanged for other callers. Old lines commented out.
- Checked: whole app compiles, 0 errors; unit harness 388 passed, 0 failed; Robolectric render `previews/preset-halo-2026-12-13/presets-lit-dim.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 10:58 AM MT: commit b226c99 (branch main)

Asked for ("Less halo.").
- `ProWidgets.PRESET_HALO_DP` 28 to 18 dp, so the chosen preset card's or row's halo reaches less far. Old value commented out.
- Checked: whole app compiles, 0 errors; Robolectric render `previews/preset-halo-2026-12-13/presets-less-halo.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 10:58 AM MT: commit 5ce99ca (branch main)

Asked for ("Maybe better to light them all up to look pretty.").
- New `ProWidgets.LIGHT_ALL_PRESETS` (true): every `GenreCard` gets the lit medallion ring, inner glow and bright icon, and every card and `PresetRow` draws its mini curve lit. Only the chosen one keeps the halo. The dimmed look of 2f45502 stays in the code behind the flag. Old conditions commented out.
- Checked: whole app compiles, 0 errors; Robolectric render `previews/preset-halo-2026-12-13/presets-all-lit.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 11:10 AM MT: commits 15a1565 and c492318 (branch main), build 1.0.0-beta.28

Asked for ("Let me see a little stronger", then "I'm wasting time. Let's build it.").
- `15a1565`: `ProWidgets.HaloSpill.SPILL` 0.35 to 0.55 (stronger glow bleed over the neighbours; old value commented out); version 1.0.0-beta.28, versionCode 75 (app.properties, README, CHANGELOG, RELEASING).
- Build: [CI #41](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions/runs/49144390755) passed, 388 assertions; APK artifact 16688234306, AAB artifact 16689240390, both expire 2026-12-27. Target branch `release-1.0.0-beta.28` pushed at `15a1565`.
- Docs: release notes `docs/releases/v1.0.0-beta.28.md` and index row, ROADMAP, TESTING, ARCHITECTURE, DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci].

## 2026-12-13 12:00 PM MT: commit a3fe082 (branch main)

Asked for (owner's beta.28 Player notes: play/pause "Either make it a hybrid button symbol or make separate buttons", "When not selected don't put any halo around buttons.", "Full screen button should have up arrows since it goes up.", Folders pop-up "instead of just playing the song").
- `ProPlayerPage` compact play button (under Playlist and Folders): fixed new `ProIcons` "play_pause" (Material Symbols, Apache 2.0), lit while playing. Was "play_arrow"/"pause" swapping.
- `ProPlayerViews.IconButton` rest glow 0 (was 0.4) for `boxed()` and `accentRest()`; icon halo only while lit or pressed. `ToolButton` `REST` 0 (was 0.4), icon halo only while lit or pressed. `SubTabBar` tabs not chosen glow 0 (was 0.18). `SteelScrollBar` up/down 0 at rest (was 0.35).
- Full screen (`expandedListToggle`, closed): new hand-built `ProIcons` "double_arrow_up" before the word.
- Folders: `openFolderTrack` plays the song at once; the old pop-up stays as `openFolderTrackOld` (unused).
- Old lines commented out. Checked: whole app compiles, 0 errors; Robolectric render `previews/player-2026-12-13/buttons-no-rest-halo.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 11:52 AM MT: commit cd78097 (branch main)

Asked for ("A sliver of space in between please.").
- `ProPlayerViews.IconButton` and `ToolButton`: `flush()` and `boxed()` faces use `MetalPanelDrawable.inset(BUTTON_GAP_DP)` (new constant, 1 dp a side) instead of `flush()`, so touching buttons and stacked rows have a 2 dp gap. Old lines commented out.
- Checked: whole app compiles, 0 errors; Robolectric render `previews/player-2026-12-13/buttons-sliver.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 11:50 AM MT: commit a2dc0c9 (branch main)

Asked for ("A little less.").
- `ProPlayerViews.BUTTON_GAP_DP` 1 to 0.6 dp a side, so the gap between player buttons is 1.2 dp (about 3 pixels on a 1080-wide phone). Old value commented out.
- Checked: whole app compiles, 0 errors.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 11:55 AM MT: commit 7cac3c5 (branch main)

Asked for ("A tiny bit more glow.").
- New `MetalPanelDrawable.haloBoost(v)`: an extra tight halo pass (`HALO_DP` x 0.6) at `v` x the glow. `ProPlayerViews.HALO_BOOST` 0.35 on `IconButton`, `ToolButton` and the chosen `SubTabBar` box; shows only while lit.
- Checked: whole app compiles, 0 errors; Robolectric render `previews/player-2026-12-13/buttons-more-glow.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 11:54 AM MT: commit ca3463c (branch main)

Asked for ("A touch more.").
- `ProPlayerViews.HALO_BOOST` 0.35 to 0.6. Old value commented out.
- Checked: whole app compiles, 0 errors; Robolectric render `previews/player-2026-12-13/buttons-more-glow-2.png`.
- Docs: DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 11:57 AM MT: commit 5b6d2e1 (branch main)

Asked about ("Why is the right side of the play pause button dark?"). Cause: the button to its right is drawn after it and covered that side of the halo.
- New `ProPlayerViews.raiseIfLit(View, boolean)`: a lit or pressed `IconButton` or `ToolButton` gets `translationZ` 1 (outline provider null, no shadow), so it draws above its neighbours. Called from `setLit` and `drawableStateChanged`.
- Checked: whole app compiles, 0 errors; Robolectric render `previews/player-2026-12-13/buttons-lit-on-top.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 11:58 AM MT: commit 2643622 (branch main)

Asked about ("Why is that play/pause icon so small?"). Cause: Material's play_pause fits a triangle and two bars in the same 24-unit box as one triangle, so each shape is small.
- `ProIcons` "play_pause" path scaled 1.4x around the centre (old path commented out).
- Checked: whole app compiles, 0 errors; Robolectric render `previews/player-2026-12-13/play-pause-bigger.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 12:10 PM MT: commit 139ff66 (branch main)

Asked for ("Can the playlist buttons be the same play pause setup as the other parts?").
- `ProPlayerPage.buildCompactPlaylistStrip`: new `compactPause` ("pause") and `compactPlay` ("play_arrow", calls `playPressed`), order prev, pause, play, next, stop, Full screen, as in the big player. Old single "play_pause" button commented out.
- `syncCompactPlaylist(title, playing, paused)`: play lit while playing or loading, pause lit while paused. Old version commented out.
- Checked: whole app compiles, 0 errors; Robolectric render `previews/player-2026-12-13/strip-separate-play-pause.png` (playing, then paused).
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 12:12 PM MT: commit 2f90040 (branch main)

Asked for ("When I tap artist on the bar in the folders display it should sort by artist.").
- `ProPlayerPage`: folder song table header marks Artist sortable; `onHeader` col 2 in an opened folder calls new `sortFolder`, which sorts that folder's list with `PlayerQueue.comparator(SORT_ARTIST)` (blank artists last, title breaks ties), reversed on a second tap, and shows the arrow and "Sorted by Artist". `applyFolderSort` keeps the order when another folder opens or after a rescan. Old header line commented out.
- Checked: whole app compiles, 0 errors.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 12:14 PM MT: commit b918025 (branch main)

Asked for ("And tapping title or filename should alpha sort by that.").
- `ProPlayerPage`: Filename column in a folder's song table is sortable; `sortFolder(SORT_FILENAME)` sorts by the file label case-folded (`PlayerQueue.sortText`), second tap reverses; header arrow and "Sorted by Filename". The Playlist's Title header already sorted A to Z. Old lines commented out.
- Checked: whole app compiles, 0 errors.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 12:09 PM MT: commit ab83e1a (branch main), build 1.0.0-beta.29

Asked for ("Ok. Build it.").
- `app.properties` versionCode 76, versionName 1.0.0-beta.29 (old values commented); README version table regenerated (`tools/readme-versions.sh --check` passed); CHANGELOG `[1.0.0-beta.29]`; RELEASING codes list (next build takes 77).
- Branch `release-1.0.0-beta.29` pushed at `ab83e1a`. CI #42, run 49151253452, on main: success, 388 assertions passed. APK artifact 16690934131, AAB artifact 16691955876, both expire 2026-12-27.
- Docs (this commit, [skip ci]): `docs/releases/v1.0.0-beta.29.md`, releases README row, TESTING, ROADMAP, ARCHITECTURE, DEVELOPER_HANDOFF (main and docs branch), journal, this log.

## 2026-12-13 12:47 PM MT: commit 366dd8d (branch main)

Asked for (side-by-side `previews/player-2026-12-13/glow-compare.png`; owner: "The faint glow is nice." then "Yes.").
- `ProPlayerViews.REST_GLOW` 0.35: `IconButton` (round and boxed, `accentRest`) and `ToolButton` glow faintly at rest; `haloOnly(true)` in every state, so rest and lit both show a soft halo and no accent line. Old lines commented out.
- Rebased onto the owner's own commits `71051c6` (logo jpg upload) and `aa617ed` (README logo and layout); `tools/readme-versions.sh --check` still passes.
- Checked: whole app compiles, 0 errors; Robolectric render `faint-glow-at-rest.png` matches the approved comparison pixel for pixel.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 1:24 PM MT: commit 8e34555 (branch main)

Asked for ("Let's try a web button." then "I think it will work as another mode.").
- `PlayerStore.SUB_WEB` 6 (subTab clamp raised); `ProIcons` "language" (Material Symbols, Apache 2.0); strings `player_sub_web`, `player_web_playing`, `player_web_none`.
- `ProPlayerPage`: six sub-tabs (Playlist, Folders, Radio, Web, Settings, Podcasts); `buildWebBox` status panel; ticker syncs on Web; `syncNow` forces the external controller on Web, any state. Old lines commented out.
- `KokerMediaListenerService.getExternalController`: active external session first, else first session of any other package.
- Checked: whole app compiles, 0 errors; Robolectric render `web-mode-tab.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 1:45 PM MT: commit 3cbc2c0 (branch main)

Asked for ("Can we have the faint glow around the other buttons too? All buttons?").
- `ProWidgets.metalButton`: halo only at `ProPlayerViews.REST_GLOW`, parents unclipped on attach; `tintButton`: halo only, glow at least REST_GLOW (metal buttons and the steel Link button).
- `GenreCard`, `PresetRow`: not chosen = REST_GLOW with the short halo; chosen unchanged.
- `ProPlayerViews.SubTabBar` tabs not chosen and `SteelScrollBar` buttons: REST_GLOW, halo only. Old lines commented out.
- Checked: whole app compiles, 0 errors; Robolectric renders `all-glow-presets.png`, `all-glow-eq-row.png`, `all-glow-player.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 1:59 PM MT: commit e615e24 (branch main)

Asked for ("A little more glow.").
- `ProPlayerViews.REST_GLOW` 0.45 (was 0.35, old line commented out); applies to every button's rest glow.
- Checked: whole app compiles, 0 errors; renders `more-glow-presets.png`, `more-glow-player.png`, `more-glow-eq-row.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 2:02 PM MT: commit 12551d0 (branch main), build 1.0.0-beta.30

Asked for ("I think we're pretty good. Build it.").
- `app.properties` versionCode 77, versionName 1.0.0-beta.30 (old values commented); README version table regenerated (`tools/readme-versions.sh --check` passed); CHANGELOG `[1.0.0-beta.30]`; RELEASING codes list (next build takes 78).
- Branch `release-1.0.0-beta.30` pushed at `12551d0`. CI #43, run 49163355296, on main: success, 388 assertions passed. APK artifact 16697310124, AAB artifact 16696203434, both expire 2026-12-27.
- Docs (this commit, [skip ci]): `docs/releases/v1.0.0-beta.30.md`, releases README row, TESTING, ROADMAP, ARCHITECTURE, DEVELOPER_HANDOFF (main and docs branch), journal, this log.

## 2026-12-13 2:12 PM MT: commits 7dee14c and f831fc9 (branch main)

7dee14c asked for ("Can we have a preset for Gothic ? Nobody does that.").
- `EqStore`: Gothic genre (`genre_gothic`) after Pop; curve from a recipe (low shelf +2.5 @100 Hz, bell +2.5 @220 Hz 2 oct, bell +1 @900 Hz 1.5 oct, bell -1.5 @3 kHz 2 oct, high shelf +2.5 @10 kHz) built on gothic rock traits read 2026-12-13 (Wikipedia "Gothic rock", MasterClass gothic rock guide). One-time add for existing installs (`genre_gothic_v1`). `ProIcons` "dark_mode" (Material Symbols, Apache 2.0); `genreIcon` maps it. Old `GENRE_IDS` line commented out.
- Checked: whole app compiles; KokerUnitTests 388 passed locally; render `gothic-preset.png`.

f831fc9 asked for ("The link button needs more glow." / "Like when it's active it needs a lot more.").
- `ProWidgets.SteelButtonDrawable`: at rest one halo pass (alpha 255); on, a 1.6x wider halo three times plus two tight passes. Old line commented out. Render `link-more-glow.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), ARCHITECTURE n/a, this log. [skip ci], no build.

## 2026-12-13 2:24 PM MT: commit f0aea85 (branch main)

Asked for ("All the glowing lines on the volume screen need way more glow." then "I like it on the bottom parts. Make it less on the knob and line around the knob." and "I think we need to make sure the little white marks around the knob don't glow."; analyzer: "The range of intensity in the rows of the analyzer should get much darker as it goes to the bottom.").
- `VolumeKnobView`: arc glow wide + tight pass, pointer glow 13 dp; ticks no glow. `BalanceSliderView`: two-pass fill glow. Volume page Boost panel: soft halo. `SpectrumBarsView`: bottom row at 15% of the accent. Old lines commented out.
- Checked: whole app compiles; KokerUnitTests 388 passed locally; renders `volume-glow-knob-less.png`, `analyzer-darker-bottom.png`.
- Not included: knob back-swipe fix (asked first).
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 2:33 PM MT: commit 31ca352 (branch main)

Asked for ("I told you before: NO TITLES EMBEDDED IN METAL. It's not realistic.", "How about a scrolling LED dots display for titles. Going right to left?", "It's too small for art." then "Yes" to removing the art slot, "Can we have just a play/pause button there instead of both?").
- New `LedMarqueeView`: scrolling LED dot title, right to left, accent dots. `ProUiController` mini strip uses it; art slot and Next button left off. Old lines commented out.
- Checked: whole app compiles; KokerUnitTests 388 passed locally; render `mini-strip-led-playonly.png`.
- Not included: knob back-swipe fix (asked first).
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 2:37 PM MT: commit 9394751 (branch main)

Asked for ("Oh, wait. I see. It's a play/pause and a next track button. My bad. Those are good.").
- `ProUiController` mini strip: Next button added back beside play/pause. CHANGELOG line corrected.
- Checked: whole app compiles.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 2:58 PM MT: commit 4e34992 (branch main)

Asked for ("Can the shuffle and repeat messages appear a little above the buttons?").
- `KokerStatus.showAbove`: the status banner sits 8 dp above the tapped button; other messages keep the 96 dp spot. Player shuffle and repeat use it. Old lines commented out.
- Checked: whole app compiles; KokerUnitTests 388 passed locally. Not rendered (needs the running Player).
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 3:00 PM MT: commit 98770b6 (branch main)

Asked for ("The big knob won't move, then kicks me to another tab."; go-ahead "Let's get all of this done today.").
- `VolumeKnobView`: system gesture exclusion over the knob's band (Android 10+, at most 200 dp per edge), so a drag starting at the screen edge turns the knob instead of firing Back.
- Checked: whole app compiles; KokerUnitTests 388 passed locally.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 3:10 PM MT: commit aa4bb32 (branch main)

Asked for ("I ended up with a random track instead if the next one in the list in folder view.", "It just jumped to another folder for no reason"; go-ahead "Let's get all of this done today.").
- `PlayerEngine`: folder playback context (`playFolder`, `folderQueue`); Next, Previous and the end of a song stay in the folder, in the order shown. `ProPlayerPage.openFolderTrack` uses it; the playlist is untouched.
- Checked: whole app compiles; KokerUnitTests 388 passed locally; PlayerQueue stepping checked in a scratch run (next after index 2 is 3; end of folder stops with repeat off).
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 3:02 PM MT: commit c21a4ec (branch main)

Asked for ("No LED dots on the player screen with the picture box. Just make the song title white.").
- `ProPlayerPage.NowViews`: song title white in the big and list views (was the accent). Old lines commented out.
- Checked: whole app compiles.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 3:35 PM MT: commit 4df70c7 (branch main)

Asked for ("See, I really don't want text on metal panels."; mockup: "That looks great!").
- `ProPlayerPage.NowViews` (list view): title, artist, format and time sit in a dark sunken window; small gap above the level meter. Old lines commented out.
- Checked: whole app compiles; render `now-playing-text-window.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 3:42 PM MT: commit 7a79fba (branch main)

Asked for ("We should have done that instead of the LEDs." / "Yes. Plenary change." / "All the title listings.").
- Mini player strip: white title text in a dark sunken window instead of the LED dots.
- Player big view: title, artist and format in a dark sunken window.
- Podcasts: playing episode line in a dark sunken window.
- Old lines commented out. Checked: whole app compiles; renders `mini-strip-text-window.png`, `big-view-text-window.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 5:30 PM MT: commit 1f0171e (branch main)

Asked for ("Make that play button a play/pause." / "(symbol)" / "The little round one.").
- Mini player strip: round play button always shows the play/pause symbol. Old lines commented out.
- Checked: whole app compiles; render `mini-strip-play-pause.png`.
- Docs: CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 5:40 PM MT: commit 9bf78c5 (branch main)

Asked for ("is it possible to put the logo graphic jpg at the top of each release?" / "Can you paste those in with some image previews?").
- All 29 release notes files in docs/releases: logo banner plus Volume, Equalizer and Presets screenshots at the top of the text to paste.
- RELEASING.md step 5: new notes start with the same block.
- Docs only. [skip ci], no build.

## 2026-12-13 5:42 PM MT: docs handoff for the subscription job (branch main)

Asked for ("Okay. Hand off."). DEVELOPER_HANDOFF gains "Next job: subscriptions" with the billing research, sources, build blocker and the open free/paid question. Docs only. [skip ci], no build.

## 2026-12-13 5:55 PM MT: Gothic preset = owner's own tuning (branch main)

Asked for ("Yes", to making his exported Gothic the built-in one). EqStore.gothicPreset now builds his curve from the backup he sent: bands10 and bands15 exact, bass boost 28 (tight), punch 20, preamp +1 dB, limiter 65 but off, virtualizer 35, bass/treble tilt +3 dB, #Genre tag. Old curve commented out. Gothic isn't in any built install yet, so nobody has the old one saved. Compiles; 388 unit assertions pass. [skip ci], no build.
## 2026-12-13 5:52 PM MT: commit f02dcc1 (branch main)

Asked for ("$1.99 per month, $19.99 per year." / "Look into how to set up subscriptions. Set it up in the app." / "Very important.").
- Google Play Billing Library 9.2.1. New `ProSubscription` (product `audio_eq_pro`, base plans `monthly` and `yearly`; purchase, acknowledge, restore, manage link; access check fails open) and `SubscriptionDialog` (⋮ › Subscription). Nothing locked yet: what is free and what is paid is still the owner's call.
- Build: `tools/fetch-libs.sh` fetches the library and its dependencies (Gradle 9.6.0 sha256-pinned, AGP 9.5.3, `tools/billing-deps/`), `tools/libs.py` unpacks them and merges manifests; `build-apk.sh` and `tools/build-aab.sh` link, compile (`--release 11`) and dex them; CI runs the fetch before building. Old lines commented out.
- NOTICE and `res/raw/notice.txt`: Play Billing and its dependencies with their licenses.
- Checked: new classes compile against stubs; `libs.py` against sample AARs. The library can't be downloaded in this session, so the next CI build is the first full test of the fetch step.
- Docs: BUILDING, ARCHITECTURE, PRIVACY, README, CHANGELOG [Unreleased], DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 7:35 PM MST — b694333, 38b2f5c, 541280e (main)

Release documentation only: reuse the existing beta.30 notes, verify CI #43 and the exact target, put the newest release note first, and document source-only GitHub releases. No build, tag, or binaries published.

## 2026-12-13 10:34 PM MT: commit 1c269e1 (branch main)

Asked for ("I think it's all or nothing. $1.99 per month (which is cheap) or $19.99 per year. That includes a lot of stuff all in one app.").
- New `ProPaywall`: with no subscription, the main screen is covered by the subscription screen in a locked form (no Close; Close app or Back leaves), and the player and equalizer service stop. It goes away when Play reports a subscription.
- `EqService` won't run without the subscription (widget, tile, Bluetooth, boot). `CarModeActivity` sends to the main screen.
- Access still fails open when Google Play can't answer. Old lines commented out.
- Checked: new and changed subscription classes compile against stubs.
- Docs: CHANGELOG [Unreleased], ARCHITECTURE, PRIVACY, DEVELOPER_HANDOFF (main and docs branch), this log. [skip ci], no build.

## 2026-12-13 10:34 PM MT: commit e926573 (branch main)

Docs only: DEVELOPER_HANDOFF on main gets the "Release documentation checkpoint" section that was on the docs branch, so both copies match. [skip ci], no build.

## 2026-12-14 4:20 AM MT: rename to Audio Everything Pro (branch main)

Asked for ("Also, were changing the name to Audio Everything Pro." then "Everything needs to be updated."). Every "Audio Equalizer Pro", "AUDIO EQUALIZER PRO" and "AudioEqualizerPro" became Audio Everything Pro across 70 files: app strings (launcher, notification channel, quick tile, widgets, permission and settings messages, subscription and licenses screens), the header ("AUDIO EVERYTHING" over "PRO"), notifications, share and export text, backup JSON app name, the Downloads export folder, network user agents, log tag, NOTICE and notice.txt, README (now also says podcast player), all docs, issue templates and all release notes files. APK/AAB file names and CI artifact names are now audio-everything-pro-*. Java lines keep the old line as a dated comment. Left as is: app ID com.purdydesign.audioequalizerpro (installs update in place), Java package, repo URLs, the logo image file (its artwork still shows the old name), older rename history comments, and this log's past entries. Backups from the old name still import (import never checked the name). Compiles (billing stubs locally); 388 unit assertions pass. [skip ci], no build.


## 2026-12-14 4:30 AM MT: commit 6f92dcd (branches main and release-1.0.0-beta.31)

Asked for ("Build it."). Version 1.0.0-beta.31, versionCode 78 in app.properties (old line commented), README version table, CHANGELOG [1.0.0-beta.31] section. CI #44 started at 6f92dcd. [skip ci].

## 2026-12-14 4:40 AM MT: build fix and repo rename in docs (branches main and release-1.0.0-beta.31)

1. CI #44 (beta.31) failed at d8: "Type androidx.activity.Cancellable is defined multiple times". tools/fetch-libs.sh's Gradle step copies each AAR library twice (as .aar and as a .jar of the same classes). `tools/libs.py` now skips a .jar that has an .aar of the same name, so each library's classes reach javac and d8 once. Old code unchanged otherwise.
2. Repo renamed to purdygeorgeedward-dev/Audio-Everything-Pro: links in README, CHANGELOG, docs and release notes, and the MusicBrainz user-agent contact URL in `OnlineCoverArt.java` (old line commented). "podcast player" added to the one-line description.
3. Release notes docs/releases/v1.0.0-beta.31.md added (build record filled after CI).
Checked before push: libs.py tried on a sample .aar/.jar pair (the .aar's classes kept, the duplicate .jar skipped, a plain .jar kept); app compile and unit harness unchanged. Commit marked [skip ci].

## 2026-12-14 4:35 AM MT: beta.31 build record (branch main)

CI #45 (run 49275663524) passed at 12f8cb9 on release-1.0.0-beta.31: APK artifact 16743648972, AAB 16745490884, kept to Dec 28. Updated release notes build record, docs/releases/README.md, RELEASING.md (latest build, code 78 used, next 79), ROADMAP, DEVELOPER_HANDOFF (main and docs branch). Docs only. [skip ci].

## 2026-12-14 5:42 AM MT: Player scroll boxes clipped, glow kept off other buttons (branch main)

Owner reports: "Settings panel sticks in front of player." and "there is way too much overlap of button glow onto other buttons." Approved fixes:
1. `ProWidgets.ClipScrollView` (new): a ScrollView that clips top and bottom to its own window. `ProPlayerPage` uses it for the Settings box, the Web box and bigScroll (old `new ScrollView(ctx)` lines commented).
2. `MetalPanelDrawable.clipOutOtherButtons` (new): before a halo draws, every visible clickable view near the host is clipped out, so glow shows only in open space. Used in MetalPanelDrawable's halo-only path and SteelButtonDrawable's circle halo. Glow strength unchanged; preset spill (drawHalo) unchanged.
Checked before push: compiles, unit harness 388/388 pass, Robolectric render of Player > Settings scrolled 500 px shows the box clipped below the button row. [skip ci].

## 2026-12-14 6:08 AM MT: podcast grid clipped, full Featured list, long-press Follow menu (branch main)

Owner reports: "Recommended podcasts map over buttons on scroll.", "Long press on a podcast icon should offer subscription options.", "Recommended podcasts should not start with just 6. Should be a full list right away." Approved fixes in `PodcastsPage.java`:
1. Cover grid and show list clip their own top and bottom (`ProWidgets.clipToOwnHeight`, new). Old `new GridView(ctx)` / `new ListView(ctx)` lines commented.
2. `allFeatured` starts true, so Featured shows the whole list; See All Featured stays hidden. Old field line commented.
3. Long press on a show cover or row opens Follow/Unfollow and Open (`showMenu`, new; string `podcasts_open_show`). Unfollow on My Shows refreshes the list.
Checked before push: compiles, unit harness 388/388 pass. [skip ci].

## 2026-12-14 8:24 AM MT: radio station logos back (branch main)

Owner's order: "Use the radio station logos from that free source." / "Radio Browser's docs say the API is free for paid apps. Do that." Reverses the beta.15 (902a47b) logo removal, from that commit's deleted code:
1. `RadioDirectory`: `favicon` read from each station; `loadLogo`, `cachedLogo`, `logoFailed` (4 MB memory LRU, bad URLs remembered).
2. `PlayerQueue.Track.favicon`, saved as "fav" in `PlayerStore` (favorites keep their logo).
3. `ProPlayerPage`: COLS_RADIO logo column 44 dp again, `requestLogo` loads off the main thread and redraws the table in batches. Old lines commented.
4. `ProPlayerViews.TableRow.logo`: drawn in a rounded square; nothing when absent (no radio icon, per Dec 13).
5. `PlayerEngine`: Now Playing art for a station is its logo.
6. docs/PRIVACY.md station-logo item back; ARCHITECTURE note updated. No "Clear station logos" button (cache is memory only).
Checked before push: compiles, unit harness 388/388 pass. [skip ci].

## 2026-12-14 8:55 AM MT: First-launch permissions, no page stretch, accent sliders, wired default off, Next icon, export name (branch main)
Owner, Dec 14 8:24 AM MT: "Do everything except the echo."
1. `MainPermissionController.runFirstLaunchWalkthrough()`: one explanation dialog, then Android asks for each missing permission (notifications, mic, music files, Bluetooth). Runs once, after the paywall lets the app in. Old startup notification ask commented.
2. `ProUiController`: page ScrollViews `OVER_SCROLL_NEVER`.
3. Accent picker: saturation and brightness sliders (`HueSliderView` modes).
4. `EqStore.wiredAutoSwitch` default false; saved settings unchanged.
5. `ProIcons.skip_next`: two triangles and a bar.
6. Export default name "Audio Everything Pro presets YYYY-MM-DD.json" (`MainBackupController.exportFileName()`).
7. docs/releases/v1.0.0-beta.31.md logo link -> audio-everything-pro.jpg.
Checked before push: compiles, unit harness 388/388 pass. [skip ci].

## 2026-12-14 8:58 AM MT: One Now Playing for music, radio and podcasts (branch main)
Owner, Dec 14 8:24 AM MT: "Do everything except the echo." (pending item: one shared Now Playing).
1. `PodcastsPage.setOnOpenNowPlaying`: tap the playing cover or episode line to open the big Now Playing view.
2. `ProPlayerPage.applyPodcastControls`: on an episode, -15s/+30s on prev/next, speed button in place of shuffle/repeat; music and other apps unchanged.
3. `ProPlayerViews.IconButton.setGlyph`: text in place of the icon.
Checked before push: compiles, unit harness 388/388 pass, render previews/now-playing-podcast-2026-12-14.png. [skip ci].

## 2026-12-14 9:02 AM MT: Play Console foreground service declaration text (branch main)
Owner, Dec 14 8:24 AM MT: "Do everything except the echo." New docs/PLAY_FGS_DECLARATION.md: description, user impact, use case and video steps for each type, from Google's form as checked 2026-12-14. Docs only. [skip ci].

## 2026-12-14 9:06 AM MT: Version 1.0.0-beta.32, code 79 (branch main)
Owner, Dec 14 8:24 AM MT: "Do everything except the echo." then build; 8:25 AM: "When we do the demo video it needs to be the next build." app.properties 1.0.0-beta.32 (79), CHANGELOG [1.0.0-beta.32] section, README version row. Target branch release-1.0.0-beta.32 at this commit; CI run dispatched on it. [skip ci].

## 2026-12-14 9:12 AM MT: beta.32 built; release notes and docs (branch main)
CI #46 run 49328655774 passed at 9:00 AM MST on release-1.0.0-beta.32 (cbdc4c6): APK artifact 16774878355, AAB artifact 16774908159 (expire Dec 28). Notes docs/releases/v1.0.0-beta.32.md; releases README row, RELEASING version codes (next 80), ROADMAP current release, handoff current build. Tag v1.0.0-beta.32 is the owner's. [skip ci].

## 2026-12-14 9:14 AM MT: ARCHITECTURE notes for beta.32 (branch main)
docs/ARCHITECTURE.md Lifecycle: first-launch permissions walkthrough and shared Now Playing. Docs only. [skip ci].

## 2026-12-14 10:44 AM MT: mode buttons on every player screen (branch main)
Player mode buttons pinned at the top of every player screen (list, Now Playing, full-screen list, Podcasts); any of them leaves Now Playing. ProPlayerPage, ProPlayerViews.SubTabBar; CHANGELOG, handoff. Compile OK, 388/388 unit tests. Not built. [skip ci].

## 2026-12-14 10:47 AM MT: mode buttons back under the controls; Now Playing gets them too (branch main)
Reverted 35bf7a4's top strip. Mode buttons stay in their old place under the list view's controls; Now Playing shows them under its pinned controls (ProPlayerPage.placeModeButtons). CHANGELOG, handoff. Compile OK, 388/388 unit tests. Not built. [skip ci].

## 2026-12-14 10:50 AM MT: radio LIVE only while playing (branch main)
ProPlayerPage.setTimeText: LIVE only when engine.isPlaying(). CHANGELOG, handoff. Compile OK, 388/388 unit tests. Not built. [skip ci].

## 2026-12-14 10:49 AM MT: version 1.0.0-beta.33 (code 80) (branch main)
app.properties 80 / 1.0.0-beta.33 (old values commented); CHANGELOG [1.0.0-beta.33]; README versions. Owner: "Yes" to building beta.33. [skip ci].

## 2026-12-14 10:52 AM MT: beta.33 built; release notes and docs (branch main)
CI #47 run 49352036071 passed at 10:48 AM MST on release-1.0.0-beta.33 (fcd4ec0): APK artifact 16789792139, AAB artifact 16790651688 (expire Dec 28). Notes docs/releases/v1.0.0-beta.33.md; releases README row, RELEASING version codes (next 81), ROADMAP current release, handoff current build. Tag v1.0.0-beta.33 is the owner's. [skip ci].

## 2026-12-14 11:08 AM MT: station logo lookup for stations with no logo (branch main)
RadioDirectory.logoAddress/findLogoAddress; ProPlayerPage.requestLogoLookup; PlayerEngine retries on every station pick. CHANGELOG, handoff. Compile OK, 388/388 unit tests. Not built. [skip ci].

## 2026-12-14 11:10 AM MT: Web mode: notification access button; stuck stations give up after 20 s (branch main)
Owner: "PUT BACK WEB SUPPORT. MAKE SUNO WORK LIKE IT DID BEFORE." ProPlayerPage Web box: webAccess button opens ACTION_NOTIFICATION_LISTENER_SETTINGS, status reads player_web_no_access when KokerMediaListenerService.hasMediaAccess is false. PlayerEngine.open: PREPARE_TIMEOUT_MS 20000 fails a stream still PREPARING (a stuck station kept localActive true and hid external playback). CHANGELOG, handoff. Compile OK, 388/388 unit tests. Not built. [skip ci].

## 2026-12-14 11:13 AM MT: Web button opens notification access like the old Switch players button (branch main)
Owner: "The web button is supposed to be the switch player button. WHAT HAPPENED????????" Cause: f1ffef6 (Dec 12) removed Switch players, the only thing that opened notification access; 8e34555 (Dec 13) added the Web tab without it. ProPlayerPage.onModeButton: Web with no access calls openMediaAccessSettings(). CHANGELOG, handoff. Compile OK, 388/388 unit tests. Not built. [skip ci].

## 2026-12-14 11:16 AM MT: Web never shows the built-in station; 6890283 reversed (branch main)
Owner: "Reverse all that shit that doesn't work. The web button is the switch player button. YOU SHOULD NOT SEE A RADIO STATION WHEN YOU PUSH IT" ProPlayerPage.syncNow: showExternal = external != null || web, so Web always shows the other app's session (or "Start playback in another app"); selectSub calls syncNow so the switch is immediate. Reversed (commented) 6890283: Web box access button and message, strings, PlayerEngine 20 s prepare timeout. Kept fa41562 (tapping Web opens notification access when off). CHANGELOG, handoff. Compile OK, 388/388 unit tests. Not built. [skip ci].

## 2026-12-14 11:18 AM MT: version 1.0.0-beta.34 (code 81) (branch main)
app.properties 81 / 1.0.0-beta.34 (old values commented); CHANGELOG [1.0.0-beta.34]; README versions. Owner: "Yes" to building beta.34. [skip ci].

## 2026-12-14 11:22 AM MT: beta.34 built; release notes and docs (branch main)
CI #48 run 49358345334 passed at 11:19 AM MST on release-1.0.0-beta.34 (2a7b3d6): APK artifact 16793346797, AAB artifact 16793167341 (expire Dec 28). Notes docs/releases/v1.0.0-beta.34.md; releases README row, RELEASING version codes (next 82), ROADMAP current release, handoff current build. Tag v1.0.0-beta.34 is the owner's. [skip ci].

## 2026-12-14 1:58 PM MT: EQ preset row spacing; Web transport reaches Suno (branch main)
Owner: "The link button needs more horizontal room. The button on the left doesn't need as much width..They all need a tiny sliver of space between them." ProPages: 3 dp left margin on Save, Reset, Link; Link column 48 dp wide. Owner: "Web player does not appear to be able to control playback any more." ProPlayerPage.transport uses getExternalController in Web mode; play/pause sent even when only ACTION_PLAY_PAUSE or nothing is listed (Chrome always shows Play/Pause per developer.chrome.com/blog/media-session); syncExternalPlayback enables play/pause whenever a session is shown. CHANGELOG, handoff. Compile OK, 388/388 unit tests. Preview previews/eq-preset-row-link-2026-12-14.jpg. Not built. [skip ci].

## 2026-12-14 3:30 PM MT: version 1.0.0-beta.35 (code 82) (branch main)
app.properties 82 / 1.0.0-beta.35 (old values commented); CHANGELOG [1.0.0-beta.35]; README versions. Owner: "Yes" to building beta.35. [skip ci].

## 2026-12-14 3:33 PM MT: beta.35 built; release notes and docs (branch main)
CI #49 run 49409215218 passed at 3:31 PM MST on release-1.0.0-beta.35 (d230eec): APK artifact 16815934457, AAB artifact 16817875540 (expire Dec 28). Notes docs/releases/v1.0.0-beta.35.md; releases README row, RELEASING version codes (next 83), ROADMAP current release, handoff current build. Tag v1.0.0-beta.35 is the owner's. [skip ci].

## 2026-12-14 3:52 PM MT: EQ and spectrum follow the other app in Web (branch main)
Owner: "Spectrum analyzer does nothing." "With web." Cause: a paused/stopped built-in MediaPlayer kept its audio session open, so EqEngine (dual mode, lastOpenedMediaSession) and its Visualizer stayed on that silent session instead of session 0. PlayerEngine.releaseForExternal() releases it (keeps track and position via pendingSeekMs); ProPlayerPage.syncNow calls it when another app is shown. CHANGELOG, handoff. Compile OK, 388/388 unit tests. Not built. [skip ci].

## 2026-12-14 3:50 PM MT: version 1.0.0-beta.36 (code 83) (branch main)
app.properties 83 / 1.0.0-beta.36 (old values commented); CHANGELOG [1.0.0-beta.36]; README versions. Owner: "Yes" to building beta.36. [skip ci].

## 2026-12-14 3:53 PM MT: beta.36 built; release notes and docs (branch main)
CI #50 run 49412721174 passed at 3:50 PM MST on release-1.0.0-beta.36 (a72a380): APK artifact 16817369777, AAB artifact 16817679419 (expire Dec 28). Notes docs/releases/v1.0.0-beta.36.md; releases README row, RELEASING version codes (next 84), ROADMAP current release, handoff current build. Tag v1.0.0-beta.36 is the owner's. [skip ci].

## 2026-12-14 8:55 PM MT: taller spectrum in Web (branch main)
Owner: "In the web view the spectrum analyzer is way too small." "Just make the one at the top a lot bigger." ProPlayerPage.applySub sets the list-view spectrum (small.spectrum) to 120 dp in Web, 30 dp elsewhere. CHANGELOG, handoff. Compile OK; harness render previews/web-spectrum-120dp-2026-12-14.jpg. Not built. [skip ci].

## 2026-12-14 9:12 PM MT: Now Playing per the owner's mockup (branch main)
Owner approved the mockup ("Yes"): bigger cover (0.76 x width), title info overlaid on the cover, VU meters out, spectrum under the cover in the panel, shorter playback buttons (38 dp), empty area above the timeline cut. Visualizer button left out so the cover keeps its height; tapping the spectrum opens the visualizer. Cover tap kept pending his Lanczos question. CHANGELOG, handoff. Compile OK; harness render previews/now-playing-built-2026-12-14.jpg. Not built. [skip ci].

## 2026-12-14 9:20 PM MT: no third line on the Now Playing cover (branch main)
Owner: "That third line is info no one needs." "Yes". Big view no longer adds the format line to the overlay. CHANGELOG, handoff. Compile OK; harness render checked. Not built. [skip ci].

## 2026-12-15 5:12 AM MT: one scrolling player page, Now Playing per mockup f, Lanczos cover, BPM (branch main)
Owner: "Implement as needed." (BPM and mockup f), "Make it work." (one scrolling page: Now Playing screen, selector screen below the mode buttons), "Put it all together, then push it all and build it." New TwoScreenPager, TempoDetector, FileTempo, LiveTempo, CoverResample; ProPlayerPage, EqEngine (feeds LiveTempo), PlayerStore (bigView default true). Old code commented out with dates. CHANGELOG, handoff. Compile OK; harness renders of both screens checked; player crash walk (every mode, both screens, every tab) passed. [skip ci].

## 2026-12-15 5:12 AM MT: build 1.0.0-beta.37, code 84 (branch main)
Owner: "Put it all together, then push it all and build it." "And aab". Version commit 84932e9; target branch release-1.0.0-beta.37 at 84932e9; CI #51 (run 49536018584) passed, 388 assertions, APK artifact 16876899583 and AAB 16877119531 (expire Dec 29). Release notes docs/releases/v1.0.0-beta.37.md; releases README, RELEASING (next code 85), ROADMAP, ARCHITECTURE (TwoScreenPager, TempoDetector, FileTempo, LiveTempo, CoverResample), handoff. Tag v1.0.0-beta.37 is the owner's. [skip ci].

## 2026-12-15 6:05 AM MT: player opens on Now Playing, full-size cover, smooth scrolling, no text outline (branch main)
Owner after beta.37: "When player is selected it has to start with the player UI", "Keep the top until the user decides to fold it away, but the UI should scroll down smoothly as needed.", "Fix it and build it." TwoScreenPager free scrolling (snapping version commented out), fitBigArt off, showNowPlaying on entering Player, bigView starts true, no text shadow. Renders at his phone size checked; crash walk passed. [skip ci].

## 2026-12-15 6:50 AM MT: build 1.0.0-beta.38, code 85 (branch main)
Owner: "Fix it and build it." Version commit 51ee082; target branch release-1.0.0-beta.38 at 51ee082; CI #52 (run 49554716220) passed, 388 assertions, APK artifact 16887120601 and AAB 16886950717 (expire Dec 29). Release notes docs/releases/v1.0.0-beta.38.md; releases README, RELEASING (next code 86), ROADMAP, handoff. Tag v1.0.0-beta.38 is the owner's. [skip ci].

## 2026-12-15 8:28 AM MT: crash logger (branch main)
Owner reported a crash on load after installing over an older version ("clearing the cache is not a fix"); cause not found in code checks or test launches, so a crash logger was proposed. Owner: "Yes. Definitely a must." New AepApplication (manifest android:name) installs CrashLog first; a crash is saved to files/last-crash.txt (not the cache) and CrashReportActivity shows it on the next launch with Copy and Open app; MainActivity.onCreate opens the report first and its onDestroy skips teardown in that case. Strings crash_report_*. Compiles; report screen rendered at his phone size. Not built. [skip ci].

## 2026-12-15 8:36 AM MT: crash report Copy button shows "Copied" itself (branch main)
CI #53 for beta.39 failed one unit test: only KokerStatus may call Toast.makeText. The crash report's Copy button now changes its own text to "Copied" instead of a toast, so the screen still uses no app classes. Pushed to main and release-1.0.0-beta.39. [skip ci].

## 2026-12-15 8:38 AM MT: build 1.0.0-beta.39, code 86 (branch main)
Owner: "Yes" to building beta.39 with the crash logger. Version commit a110dde; CI #53 failed one unit test (toast rule), fixed in 0db05da; target branch release-1.0.0-beta.39 at 0db05da; CI #54 (run 49577252623) passed, 388 assertions, APK artifact 16898257928 and AAB 16898207646 (expire Dec 29). Release notes docs/releases/v1.0.0-beta.39.md; releases README, RELEASING (next code 87), ROADMAP, handoff. Tag v1.0.0-beta.39 is the owner's. [skip ci].

## 2026-12-15 11:31 AM MT: Fix crash on launch after update (branch main)
Commit c198212. Crash logger output from beta.39 (SM-S266V, Android 16): ForegroundServiceDidNotStartInTimeException on EqService. Cause: MainActivity starts EqService with startForegroundService(), then ProPaywall.attach() called stopService() when access read as locked (saved KEY_ACTIVE=false from an older install while the Play check runs), before onStartCommand() had called startForeground(). Android crashes the app when that happens.
1. `EqService.startForegroundCounted()` counts pending foreground starts; used by `startOrRefresh()` and `BluetoothAndBootReceiver`.
2. `EqService.stopSafely()`: if a start is pending, the stop waits; `onStartCommand()` calls startForeground() first, then stops itself once the last pending start is answered. Otherwise it stops at once.
3. `ProPaywall.stopEverything()` and `EqService.shutdownAppAndMusic()` use `stopSafely()`. Old stopService lines commented out.
Checked: compiles; Robolectric test (start, stop, onStartCommand) shows the stop waits until after startForeground and a plain start keeps running; KokerUnitTests 388/0.

## 2026-12-15 11:30 AM MT: Subscription check saves the real access result (branch main)
Commit a06785e. `ProSubscription` saved KEY_ACTIVE as "subscribed" only, so with no Play product set up (app open) every later launch read "locked" while Play was still answering. That briefly locked the app at launch and set off the crash fixed in c198212.
1. New `saveAccess()` stores `hasAccess()` after Play's purchase answer and after product details arrive.
2. Key renamed "active" to "access_ok" so the wrong value saved by older builds is ignored (old line commented out).
Checked: compiles; KokerUnitTests 388/0; service stop test passes.

## 2026-12-15 11:44 AM MT: Localization branch notes (branch l10n/localization)
New branch `l10n/localization` from main `a06785e`. Owner: "Make the language localizations a branch project. Write copious notes". Docs only, no code changes:
1. `docs/LOCALIZATION.md`: what already works (system fonts, emoji, any-language titles), what blocks translation (594 candidate hard-coded labels in 56 files, canvas text widths, no RTL support, format calls), Play Console's free Gemini string translation and free store-listing translation (read 2026-12-15), languages (owner: India, Japan), steps once approved.
2. `docs/l10n/HARDCODED_STRINGS_2026-12-15.md`: per-file inventory with line numbers.
3. `docs/l10n/scan-hardcoded-strings.py`: the scan script.

## 2026-12-15 11:46 AM MT: Handoff points to the localization branch (branch main)
`docs/DEVELOPER_HANDOFF.md` gets a "Branch projects" line for `l10n/localization` (commit f548fb4 on that branch: LOCALIZATION.md, hard-coded string inventory, scan script). No code changes.

## 2026-12-15 MST — commit 58d0520 (main and release-1.0.0-beta.40)
Prepared beta.40 (code 87), integrating the artwork/cache, screw-free frame layout, pinned controls, analyzer spacing and transparent navigation changes. CI has not started; no APK/AAB claim. Documentation checkpoint follows with [skip ci].

## 2026-12-15 5:59 PM MST — commit 598e54c (release-1.0.0-beta.40)
CI #55 passed on main at 598e54cf12bbab70f7ef4904e9d4164610430469; signed APK and AAB artifacts uploaded, 388 assertions passed. Fast-forwarded release target branch to that exact built commit; subsequent documentation is not part of the build.

## 2026-12-15 6:13 PM MST — commit d7491e4 (main)
KROQ 106.7 gets its publisher's raster logo directly for the curated Amperwave direct/manifest stream, overriding stale directory artwork and negative cache entries for existing Favorites. Other stations keep Radio Browser artwork. Privacy and unreleased changelog updated. RadioStarterDialTests passed locally with the Java source launcher; Android build and phone verification pending. No version bump; no CI run started.

## 2026-12-15 06:18 PM MST — commit 681e8db (main)
Stabilized Now Playing timeline/metadata row heights and cover dimensions from fixed layout parameters; removed 9 dp from seek/control spacing. Radio keeps cached gzip metadata for the top 100 working stations by votes, with curated stations first and daily refresh; independent background artwork prefetch. Adaptive PNG/WebP/JPEG encoding preserves alpha, caps artwork at 512 px and 128 KiB each and the disk cache at 16 MiB; separate list and cover memory keys. Changelog, privacy and testing docs updated. Java syntax checks and radio-cache logic tests with Android shims passed; Android build/device verification pending. No version bump, no CI started.

## 2026-12-15 06:20 PM MST — commit 03b7c99 (main)
Volume page: margins above Volume Boost and before its spectrum increased from 5 to 9 dp (+8 dp overall), shifting the VU panel and balance down without changing knob or spectrum sizes. Java syntax check passed; actual viewport coverage to verify on the A26 5G. Unreleased changelog updated; no version bump or CI run.

## 2026-12-15 08:43 PM MST — commit b24b2a2 (main)
Hidden overflow-menu experimental Noise alignment: two-second microphone sample, averaged stable periodic profile (40–500 Hz), inverse waveform preview, adjustable bounded playback, ±1 ms / ±1 sample phase nudges and live uncalibrated residual level. No audio files or network, no direct microphone monitoring output, stops on close/background/focus loss/route change. Changelog, privacy and testing docs updated. Synthetic noise-profile regressions, Java syntax and resource reference checks passed; Android build and acoustic device testing pending. No version bump, no CI started.

## 2026-12-15 08:46 PM MST — commit e0e7e79 (main and release-1.0.0-beta.41)
Prepared beta.41, version code 88; version and README matrix synchronized; unreleased changes moved into the changelog. Release target points to the version commit. Manual CI dispatch pending; no signed artifact availability claimed.

## 2026-12-15 9:50 PM MST — commit 0127481 (main, release-1.0.0-beta.41)
CI #58 build job succeeded with signed APK/AAB and checksums, 388 core assertions plus noise-profile tests. Optional attach-draft-assets job failed; do not upload public installer assets. Exact built commit now pinned on the release target branch.

## 2026-12-16 04:21 AM MST — commit 5760306 (main)
Replaced the compact podcast playback strip's text-only transport controls with metal vector icon buttons for play/pause, stop and numbered 15/30-second skip arrows. Speed remains a multiplier. Java syntax and icon/state checks passed; Android device rendering still pending. Changelog and beta.41 build documentation updated. No new build started.

## 2026-12-16 04:24 AM MST — commit 80208fd (main)
Owner prefers the classic tape-deck double-triangle rewind and fast-forward symbols. Replaced the numbered skip artwork in the compact podcast strip and text skip glyphs in full Now Playing with vector shuttle symbols. Existing 15-second rewind and 30-second forward actions and accessibility descriptions retained; music previous/next unchanged. Java syntax and icon-reference checks passed. No CI run started.

## 2026-12-16 04:26 AM MST — commit e2456bb (main)
Podcast browser: added vector icons beside existing labels on Discover, Shows, Follow, Options, Search, Featured, Popular and More Featured. Follow changes to a check icon when subscribed. Compact row heights retained. Java syntax and icon-reference checks passed; device layout and Android build pending. No version bump or CI run.

## 2026-12-16 04:28 AM MST — commit 846ecec (main)
Podcast Now Playing: elapsed / total duration moved into analyzer third line; timing row below seek slider hidden for podcasts. Loading/error messages temporarily retain that analyzer line. Music, radio and external media keep original timing row. Fixed analyzer line geometry preserved within font sizing; Java syntax check passed, on-device layout and Android build pending. No version bump or CI run.

## 2026-12-16 04:32 AM MST — commit a308431 (main)
Podcast transport only: added labels beneath the traditional rewind/fast-forward artwork (−15s/+30s), Play/Pause and Stop; Speed below the multiplier. Same button heights and navigation, music controls unchanged. Java syntax passed; device layout/Android build pending. No CI run or version bump.

## 2026-12-16 04:34 AM MST — commit bbc55b6 (main)
Reallocated podcast Now Playing's removed time row plus 8 dp (4 dp seek height, 2 dp cover gap, 2 dp analyzer gap) to taller transport buttons. Compact podcast seek 40 dp and zero transport margin recover 8 dp for 46 dp controls. Captions 12 sp, analyzer blank-line padding retained, music and navigation layout unchanged. Java syntax passed; Android build and A26 5G device verification pending. No CI run or version bump.

## 2026-12-16 04:35 AM MST — commit 1db14ff (main)
Podcast artwork remains square and preferred size when it fits; its responsive minimum side is now 60% rather than 80% for short viewports, preserving analyzer/control room. Other playback types retain the 80% floor. Java syntax passed; Android render pending. No build or version bump.

## 2026-12-16 04:37 AM MST — commit bea3312 (main and release-1.0.0-beta.42)
Prepared beta.42, code 89, with labeled podcast transport, analyzer timing, tighter control spacing and adaptive cover. README version matrix and CHANGELOG synchronized. Release target pinned to prepared version commit; manual CI pending.

## 2026-12-18 7:40 PM MST — merge of all current branch work into main (branch main)
Owner: "I want all the changes in." Main was beta.42 code plus handoff docs; it now holds:
1. `release-1.0.0-beta.53` (949ce9d) and `fix/aep53-universal-media-slider` (a456042, Now Playing slider controls Android media volume in every mode). Merged clean; main's docs lines kept.
2. `l10n/localization` (f548fb4, docs only). PUSH_LOG conflict resolved by keeping both entries.

Skipped, with reasons:
- `fix/aep-room-noise` (d37e60f, fixed 10-second capture): superseded by 688aa6e in beta.53 (mic grant fix plus selectable 3/6/10/15/20 seconds, default 6, per CLAUDE-HANDOFF).
- `fix/aep52-external-volume` (b4601ed, media volume only during external playback): superseded by a456042 (media volume in every mode; mute button unchanged).
- `release-1.0.0-beta.51` (6570e8a): version bump and notes already in beta.53 (docs/releases/v1.0.0-beta.51.md present).
- `fix/aep-player-layout-and-seek` (4 commits, Dec 16, on beta.42): analyzer pinning and source switching were redone in beta.43+ (f4a0e14, a9b9a46, a943fe6); the drag-to-seek delay (SeekDragGesture) conflicts with CLAUDE-HANDOFF "no unrelated seek/navigation redesign" and beta.53's "without changing seek gestures". Branch left in place.
- `docs/developer-handoff-2026-12-11`: docs-only handoff/journal branch, kept separate by design.
No build, tag or versionCode change in this push.

## 2026-12-18 7:45 PM MST — beta.54 version commit (main)
Owner: "After everything is pushed, please build." versionName 1.0.0-beta.54, versionCode 101 (old values commented out), README matrix regenerated, CHANGELOG [Unreleased] moved to [1.0.0-beta.54], docs/releases/v1.0.0-beta.54.md and README row added. CI started by Run workflow on main after this push.

## 2026-12-18 7:50 PM MST — beta.54 built (main, release-1.0.0-beta.54)
CI #73 (run 50432700935) passed on main at 80c01ea: release-signed APK (artifact 17287525131) and AAB (artifact 17287510085), 388 assertions plus noise-profile tests. Release target branch release-1.0.0-beta.54 pushed at 80c01ea. Release notes and version table updated; DEVELOPER_HANDOFF current build updated. Tag and GitHub release are the owner's.

## 2026-12-18 7:46 PM MST — beta.55 version commit (main)
Owner: "Yes" to fixing the beta.54 Web deck crash and building beta.55. Crash: `res/drawable/web_logo_vimeo.xml` pathData used packed SVG arc flags (`a315.06 315.06 0 003.501-3.1279`); Android's PathParser read `003.501` as one number ("a needs to be followed by a multiple of 7 floats"). Same fault in `web_logo_apple_music.xml` (both paths) and `web_logo_cnn.xml`; all 142 vector paths in res/ were scanned, no others.
1. Those four paths rewritten with seven separated numbers per arc (same shapes; old lines commented out above the new ones).
2. `WebDeckIcons.vector` catches a logo that fails to load, logs it, and returns null so the tile falls back to artwork or initials.
3. New `tools/check-vector-paths.py` (counts pathData numbers the way Android does) runs in CI before the build; it fails on the old Vimeo file.
4. versionName 1.0.0-beta.55, versionCode 102 (old values commented out), README matrix regenerated, CHANGELOG, docs/releases/v1.0.0-beta.55.md + README row, BUILDING, ROADMAP, web-deck-artwork updated. CI started by Run workflow on main after this push.

## 2026-12-18 7:50 PM MST — beta.55 built (main, release-1.0.0-beta.55)
CI #74 (run 50433594289) passed on main at 55c35ec: release-signed APK (artifact 17286543562) and AAB (artifact 17286663129), vector path check (142 paths, 0 problems), 388 assertions plus noise-profile tests. Release target branch release-1.0.0-beta.55 pushed at 55c35ec. Release notes, version table, ROADMAP and DEVELOPER_HANDOFF updated. Tag and GitHub release are the owner's.
