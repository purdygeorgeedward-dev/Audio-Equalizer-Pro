# Audio Equalizer Pro developer journal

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
