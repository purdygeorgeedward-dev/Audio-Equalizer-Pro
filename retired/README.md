# Retired code

Code taken out of the app but kept for the record. Nothing here is compiled
(`build-apk.sh` and CI compile only `java/`), and the `.txt` extension keeps
IDEs and tools from treating these files as sources.

## youtube/ (retired 2026-12-07)

The in-app YouTube player, playlist sync and drawer panel. Removed at the
owner's request so the app is an equalizer only. The player played YouTube
audio without the video on screen, ran EQ on it, and read YouTube playlist
pages directly; YouTube's developer policies do not allow those uses.
Every call into these files is commented out in `java/`, and the
INTERNET permission is commented out of the manifest because nothing else
uses the network.

## launcher-icon/ (retired 2026-12-08)

The original green waveform launcher icon: the legacy vector, the adaptive
foreground and the themed-icon silhouette. Replaced by the owner's volume
knob art (`res/drawable-nodpi/ic_launcher_knob.png`) and a matching knob
silhouette (`res/drawable/ic_launcher_knob_monochrome.xml`). The old layer
lines are commented out in `res/mipmap-anydpi-v26/`. The `.txt` extension
keeps aapt2 from compiling them.
