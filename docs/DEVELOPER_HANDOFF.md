# Audio Equalizer Pro developer handoff

**Parked while Krimble comes first.** Last source checkpoint for the Visualizer Test is [`feature/butterchurn-visualizer` at `2b75a54`](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/commit/2b75a54b27df170efd91adb9685b73d8079dc89f), version **1.0.0-beta.16-visualizer.10**, build code **71**. This is the existing private test app, not a Play or GitHub Release. See the [journal](DEVELOPER_JOURNAL.md), [build instructions](BUILDING.md), and [tests](TESTING.md).

## Next device checks

1. On Galaxy A26, search Critical Role, confirm publisher art, tap Follow, find it in My Shows, and start an episode. Verify timeline seeking, Back, and play/pause/Stop. Keep Featured, My Shows and live Top 20 separate. Do not add to Featured without explicit approval; search/follow is the user's choice.
2. Drag actual Folders column dividers left and right without triggering a row tap or breaking vertical scrolling. Number column stays compact and left of the song title. Opening a folder must not start playback.
3. Start a local MP3, then play in Chrome/Suno, then Stop. Audio should not overlap; show which player owns controls. Check notification access separately from ordinary audio-focus behavior. Do not promise automatic external video discovery from incomplete media metadata.
4. Check Rock after unsaved edits, Pop, optional Linked Bands, and Bass/Treble. State unavailable dynamics accurately. Full-screen visualizer should respond to local tracks and controls must sit below system bars. Check Bluetooth and long playback separately.

## Build and release guardrails

- Keep the existing Visualizer Test application ID and signing identity for in-place upgrades. Don't create a new signing key or put keys in the repository. Advance code and label on the next candidate. Never overwrite the ordinary app package with a test variant.
- Record target SHA, tag, title, version, release notes and pre-release status for any GitHub test release. Documentation records are not tags/release objects. Verify the APK before distribution. No Play rollout is implied.
- Keep original Butterchurn presets unless rights to third-party presets/textures are verified. Preserve the engine license notices. Check commercial metadata API and artwork usage separately before shipping online cover lookup. Keep an opt-out and clear, useful lookup status.
