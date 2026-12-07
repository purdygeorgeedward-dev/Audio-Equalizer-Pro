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
