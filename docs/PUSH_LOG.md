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
