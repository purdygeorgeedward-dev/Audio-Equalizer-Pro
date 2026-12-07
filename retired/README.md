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
