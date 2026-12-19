# Changelog

All notable changes to **Audio Everything Pro** (formerly **Audio Equalizer Pro**, renamed 2026-12-14; before that **Kokerqualizer**, renamed 2026-12-08) are documented in this file.
<!-- 2026-12-08 old: All notable changes to **Kokerqualizer** are documented in this file. -->

[Beta version history and CI runs](docs/releases/README.md)

## [Unreleased]

## [1.0.0-beta.55] - 2026-12-18

- Fix the crash when the Web deck shows the Vimeo logo; the Apple Music and CNN logos had the same fault and are fixed too.
- A logo that can't be drawn now falls back to the tile's name letters instead of closing the app.
- CI checks every vector drawable path the way Android reads it and fails the build if one would crash.

## [1.0.0-beta.54] - 2026-12-18

- The little Now Playing slider controls Android media volume in every playback mode, including external apps. The existing mute button behavior is unchanged.

## [1.0.0-beta.53] - 2026-12-18

- Redesign the Web deck as one black panel with a four-column default, pinch zoom, category filters, and 102 browser shortcuts including the new News category.
- Bundle high-resolution logo artwork; refine contrast on nine marks and use the painted Pandora P and the Peacock app mark.
- Route RWD/FFW to previous/next on the external Now Playing session when supported, regardless of the selected deck category.
- Restore the timeline’s previous width without changing seek gestures or source-volume behavior.

## [1.0.0-beta.52] - 2026-12-18

- Refine the Now Playing recessed metallic edge without changing layout or playback behavior.

## [1.0.0-beta.51] - 2026-12-17

- Frameless full-width artwork with a pinned analyzer, plus Web and podcast track skips, Web tile pinch zoom, and selectable room-noise capture duration.

## [1.0.0-beta.46] - 2026-12-17

- Keep the Now Playing picture box square when the top header folds; do not move the analyzer away from the timeline.
- Remove the mini-player from the podcast episode grid and move download actions to episode long-press menus.
- Show live radio track and artist info on stations that send ICY metadata, using the existing analyzer.
- Keep RWD, PAUSE, PLAY, FFW, and STOP visible and aligned across playback modes. RWD/FFW jump 15 seconds back or 30 seconds forward on seekable media.

## [1.0.0-beta.45] - 2026-12-17

- Add 100 preloaded browser shortcuts in ten categories to the Web lower deck, searchable by name or domain.
- Web mode switches in the upper player; notification access is offered separately on the Web lower deck.

## [1.0.0-beta.44] - 2026-12-17

- Keep the Now Playing analyzer directly above the timeline when the top chevron folds or opens the header. Only the picture box changes height.

## [1.0.0-beta.43] - 2026-12-16

- Removed the scrolling mini-player from Volume, Equalizer, and Presets; the full player and Android playback notification remain available.
- Player-type shortcuts open Now Playing first; file and episode selection remain on the lower deck.
- Keep the podcast analyzer visible when the cover is expanded.

## [1.0.0-beta.42] - 2026-12-16

- On shorter podcast Now Playing viewports, the cover may shrink to 60% of its preferred side length instead of 80%, prioritizing analyzer and controls; it keeps its preferred square size whenever space allows. Music/radio/external media retain the existing sizing floor.

- Podcast Now Playing: reclaimed the removed timing row plus 4 dp of seek-slider height and 4 dp of cover/analyzer gaps for taller labeled playback controls. The compact strip reallocates 8 dp from the seek row and its margin, raising its buttons to 46 dp. Captions are 12 sp; music/navigation and the analyzer’s blank lines remain unchanged.

- Podcast transport: added text beneath the rewind/fast-forward, play/pause and stop icons, and beneath the speed multiplier, in both Now Playing and the compact podcast strip. Navigation buttons remain unchanged.

- Podcast Now Playing: elapsed and total duration appear on the analyzer’s third line instead of beneath the seek slider, reclaiming one row for controls. Music, radio and external playback keep their original layout; loading and error messages retain the analyzer line.

- Podcast browser: added compact vector icons to Discover, Shows, Follow, Options, Search, Featured, Popular and More Featured; kept the existing labels and row heights.

- Podcast playback (compact strip and Now Playing): restored themed vector play/pause, stop, and classic double-triangle rewind and fast-forward icons (15/30-second skips); speed remains a readable multiplier and all controls retain their accessible labels.

## [1.0.0-beta.41] - 2026-12-15

- Experimental overflow-menu Noise alignment: sample steady ambient hum, preview a periodic inverted waveform, manually nudge phase in 1 ms or single-sample steps, and compare the live microphone level. Muted by default; stops when leaving the dialog/app. Not general ANC or hearing protection.

- Volume: added 4 dp of margin above and below Volume Boost to lower the VU meters while retaining the knob and spectrum sizes.

- Now Playing: fixed-height timeline and metadata rows and deterministic artwork geometry to prevent playback-related vertical shifts; reduced timeline spacing by 9 dp.
- Radio: cache the 100 highest-voted working directory entries as a compressed offline snapshot, with a daily refresh and background logo fetching. Retain the curated dial first; artwork uses the smallest suitable PNG, WebP or JPEG encoding, with separate thumbnail and cover sizes and a bounded disk cache.

- Radio: KROQ 106.7 uses its published station artwork, including previously saved Favorites with a missing or stale directory logo.

## [1.0.0-beta.40] - 2026-12-15

- Now Playing fits the viewport, with timeline, transport, volume and source buttons visible even with the header expanded. Artwork scrolls if necessary; the selector remains below on the continuous page.
- Removed decorative screws and excess frame padding. Spectrum analyzer overlays three metadata lines with one blank line above and below.
- Podcast Now Playing artwork uses a separate cache for publisher images up to 1200 px, with better downsampling and cached fallback.
- Transparent Android navigation bar, including three-button mode, with contrast scrim disabled and light navigation icons.
- The subscription check saves whether the app was actually open, not only whether a subscription was found, so a launch no longer starts out locked while Google Play is still answering. A locked result saved by older builds is ignored.
- Fixed the crash on launch after updating over an older version (ForegroundServiceDidNotStartInTimeException). The paywall stopped the equalizer service before it had finished starting; a stop now waits until the service is running in the foreground.

## [1.0.0-beta.39] - 2026-12-15

- Crash logger: when the app crashes, the error is saved on the phone and shown on the next launch, with Copy and Open app buttons. Android's own crash dialog shows no error text, so this is how crashes after an update can be traced.

## [1.0.0-beta.38] - 2026-12-15

- Player: tapping Player always opens Now Playing, never the track or episode list (beta.37 could open on the list, with no playback or mode buttons in view).
- Player: Now Playing keeps a full-size cover; the cover is no longer shrunk to fit one screen (on a phone it came out about 40% of the width). The top stays until you fold it, and the player scrolls smoothly, with a fling and no snapping, from Now Playing through the controls and mode buttons down to the list.
- Now Playing: no black outline around the title, artist and format line over the analyzer.

## [1.0.0-beta.37] - 2026-12-15

- Player: one scrolling page of two full screens. The top screen is Now Playing with the seek bar, playback buttons, volume and mode buttons; the next screen down is the current mode's selector (playlist, folders, stations, settings or podcast episodes). Swipe up or tap a mode button to go down to it; swipe down or press Back to go up. A list scrolls inside its screen first. Web stays on Now Playing. The list-view button on the cover is gone.
- Now Playing (owner's mockup): one metal frame instead of two; no NOW PLAYING title row; the cover is clean, with the title, artist and format line in white centred over a taller spectrum analyzer (104 dp). Tapping the analyzer still opens the full-screen visualizer.
- Now Playing: tapping the cover blows it up to the panel width with Lanczos resampling, so a small cover stays clean instead of soft.
- BPM: the format line shows the tempo when a steady beat is found. Your own music files are measured once (90 seconds from the middle of the song, decoded on the phone) and remembered. Radio, podcasts and other apps (Web) get a live estimate from the analyzer, shown only while a steady beat is heard, so talk shows none. Written for this app; the free BPM libraries checked are GPL-3.
- Now Playing: the third line on the cover (format or "External playback controls") is gone; title and artist only.
- Now Playing (owner's mockup): cover about three quarters of the screen width; title, artist and status on a dark fade over the bottom of the cover; VU meters removed; spectrum right under the cover (tap it for the full-screen visualizer, whose button is gone); shorter playback buttons (38 dp); the empty strip above the timeline cut.
- Player, Web: the spectrum beside the cover is four times taller (30 to 120 dp). Other views keep the thin strip.

## [1.0.0-beta.36] - 2026-12-14

- Web: while another app is shown, a paused or stopped built-in song or station lets go of its audio, so the equalizer and the spectrum follow the other app (Suno in the browser). The song keeps its place; Play picks it up again.

## [1.0.0-beta.35] - 2026-12-14

- Equalizer: the Link button gets more room at the end of the preset row, the preset button is a little narrower, and there is a thin gap between every button in the row.
- Web: play and pause always reach the other app (Suno in Chrome); a browser may list them as one Play/Pause action. The buttons control the same app the player shows, also while it is paused or stopped. Skip buttons work when the site offers them.

## [1.0.0-beta.34] - 2026-12-14

- Radio: stations with no logo address (the built-in starter stations and Favorites saved before beta.32) are looked up in Radio Browser by name, and the logo of the listing that plays the same stream is used. Each time a station is picked to play without a logo, the app tries again.
- Web: tapping Web works like the old Switch players button. The player shows the other app (Suno in the browser) and never the built-in station or song; with nothing playing there it says to start playback in another app. When the app can't see other players yet, tapping Web opens Android's notification access screen.

## [1.0.0-beta.33] - 2026-12-14

- Radio: LIVE shows only while the station is actually playing. A loaded station that is stopped or paused no longer reads LIVE.
- Player: the mode buttons (Playlist, Folders, Radio, Web, Settings, Podcasts) stay in their place right under the player controls, and Now Playing now shows them under its controls too, so it can always be left. They also show in the full-screen list and Podcasts. Tapping the lit one goes back to its list.

## [1.0.0-beta.32] - 2026-12-14

- Podcasts: one Now Playing for music, radio and podcasts. Tapping the playing episode's cover or title opens the same Now Playing view as music; while an episode plays its buttons read -15s and +30s, and a speed button takes the place of shuffle and repeat. Back returns to Podcasts.
- First launch: one screen explains each permission, then Android asks for notifications, microphone, music files and nearby devices (Bluetooth) in turn. Each is optional and is asked again later when needed.
- Volume, Equalizer and Presets pages: no stretch at the top or bottom of the page, which made the preset list blink on a quick scroll.
- Accent color picker: saturation and brightness sliders under the hue slider.
- Wired headphones: plugging them in no longer switches presets unless that option is turned on (new installs; saved settings keep their value).
- Player: the Next button is two triangles and a bar.
- Export: the default file name is "Audio Everything Pro presets YYYY-MM-DD.json".
- Radio: station logos are back, from each station's logo as listed in Radio Browser, in the station rows and on Now Playing. Logos are kept in memory only. A station with no logo shows an empty square, not a radio icon.
- Player: the Settings and Web boxes (and the big-cover view) no longer draw over the play buttons, volume row and button row when scrolled. Each scroll box now clips its own window.
- Podcasts: the cover grid and show lists no longer draw over the buttons above them when scrolled.
- Podcasts: Featured opens with the whole list, not the first 6 (See All Featured button gone).
- Podcasts: long press on a show's cover or row (Featured, Popular, search results, My Shows) opens a menu with Follow or Unfollow, and Open.
- Button glow no longer spills onto other buttons. Halos still draw at full strength, but only in open space and around the edges of a row.
- Docs: beta.31 release notes logo link fixed; Play Console foreground service declaration text (docs/PLAY_FGS_DECLARATION.md).

## [1.0.0-beta.31] - 2026-12-14

- The app is renamed Audio Everything Pro everywhere its name shows: launcher, header, notifications, quick tile, widgets, permission and settings messages, subscription and licenses screens, backups, export folder and the APK file name. The app ID is unchanged, so installs update in place.
- Gothic genre preset now uses the owner's own tuning: bands +5.4 to +11.8 dB, bass boost 28, punch 20, preamp +1 dB, virtualizer 35, bass and treble tilt +3 dB, limiter off.
- Presets: new Gothic genre card (moon icon): fuller low end and low mids for toms, deep vocals and melodic bass, a slightly darker upper mid, and extra air for reverb.
- EQ: the Link button glows much more while it's on.
- Volume: much more glow on the Boost panel and the balance slider; a little more on the knob's arc and pointer. The knob's tick marks don't glow.
- Volume, EQ and Player: the spectrum analyzer's rows get much darker toward the bottom.
- Mini player strip (Volume, EQ, Presets): the title is a scrolling LED dot display (right to left, accent-colored dots) instead of text on the metal; the small art slot is gone. Play/pause and Next stay.
- Player: the shuffle and repeat messages pop up just above their buttons.
- Volume: dragging the big knob near the screen's side edges turns the knob instead of triggering Android's back swipe (which moved the app to the previous tab).
- Player Folders: tapping a song plays through that folder in the order shown (shuffle and repeat stay within the folder); the playlist is left alone.
- Player: the Now Playing song title is white instead of the accent color.
- Player (list view): the title, artist, format and time sit in a dark sunken window instead of on the metal, with a small gap above the level meter.
- Mini player strip (Volume, EQ, Presets): the title is white text in a dark sunken window (scrolls when long) instead of the LED dot display.
- Player (big view): the title, artist and format sit in a dark sunken window under the cover.
- Podcasts: the playing episode line sits in a dark sunken window beside its cover.
- Mini player strip: the round play button shows one play/pause symbol and stays that way while playing or paused.
- Subscriptions: ⋮ › Subscription shows the monthly ($1.99) and yearly ($19.99) Google Play plans with Play's own price, Subscribe, Restore purchases and Manage subscription. Builds now fetch the Google Play Billing Library first (`tools/fetch-libs.sh`).
- Subscription is all or nothing: without it, the app opens on the subscription screen (Close app or Back leaves), and the equalizer doesn't start from the widget, tile, Bluetooth or boot. If Google Play can't answer, nothing is locked.

## [1.0.0-beta.30] - 2026-12-13

- Build 77, following 1.0.0-beta.29 (build 76).

- Player: buttons that aren't lit keep a faint glow, so the whole row glows softly and the lit button glows brightest.
- Player: new Web tab beside Radio. While it's chosen the player shows and controls whatever another app is playing (any state), with a line naming that app.
- All buttons keep a faint glow when not lit: Save, Reset, the preset picker, Link, preset cards and rows, the Player tabs, list scroll buttons, podcast and settings buttons. Lit or chosen ones glow brighter, with no accent line.
- The faint glow on buttons that aren't lit is a little stronger.

## [1.0.0-beta.29] - 2026-12-13

- Build 76, following 1.0.0-beta.28 (build 75).

- Folders: tap Filename or Artist on the header bar of a folder's song list to sort it A to Z by that column; tap again to reverse.
- Player: the buttons under the playlist and folders match the big player: previous, pause, play, next, stop (then Full screen). Play lights while music plays, pause lights while paused.
- Player: buttons that are not on or chosen have no halo or accent rim at rest (transport buttons, tool buttons, the Player tabs and the list scroll buttons). Only lit buttons glow.
- Player: the Full screen button shows two up arrows.
- Folders: tapping a song plays it, with no pop-up asking first.
- Player: a sliver of space (1.2 dp) between neighbouring buttons and between stacked button rows, where they touched before.
- Player: lit buttons and the chosen Player tab glow a little more.
- Player: a lit button's glow shows on its right side too; the button next to it no longer covers it.
- Player: the play/pause symbol is bigger, as big as the other transport symbols.

## [1.0.0-beta.28] - 2026-12-13

- Build 75, following 1.0.0-beta.27 (build 74).

- Presets: the chosen preset card and preset row glow much more, with a wide halo that comes from behind the card. It shows past the card's edges and between the cards around it, with only a faint light over them, instead of being cut off. Preset cards and rows are 1.5 dp slimmer on every side, so the glow shows in a thin seam around the chosen one. The Link button on the Equalizer is smaller.
- Presets: the chosen preset's icon, its ring and its little curve light up, and the presets that are not chosen are dimmer.
- Presets: the chosen preset's halo is smaller.
- Presets: every preset's icon, ring and little curve are lit now, not only the chosen one's; the chosen one still has the halo.
- Presets: the glow from the chosen preset falls a little more strongly over the edges of the cards next to it.

## [1.0.0-beta.27] - 2026-12-13

- Build 74, following 1.0.0-beta.26 (build 73).

- Equalizer: the Link button is a round spun-steel button like the knobs (it read as black before), with a soft accent halo while linked. Save and Reset have their icons closer to the words, and the preset name is a little smaller, so longer preset names fit.

- Lit buttons (shuffle, repeat, the Player tools, genre cards and the like) show a soft round glow around the button instead of an accent line, and the glow is no longer cut off into a box.

- Player tabs (Playlist, Folders, Radio, Settings, Podcasts): the chosen tab is marked by a soft halo around it instead of a lit orange fill with a line around it. Its icon and label stay in the accent color.

- Full screen lists: the Done button at the top shows two down arrows beside the word Done (Playlist, Folders and Radio). The playlist editor's Done had a check mark before.

- Radio: no radio icon beside the station names. Each row is the star, then the station name, then location over genre.

- Radio: the "Starter Dial" label and the Station / Location header bar are gone. The starter stations still list when the search box is empty, and each row still shows the station with its location and genre.

## [1.0.0-beta.26] - 2026-12-13

- Build 73, following 1.0.0-beta.25 (build 72).
- Player: the EQ sub-tab is deleted (it repeated the Equalizer tab: preset name, mini curve, previous/next preset, EQ on/off, Open equalizer). The Player sub-tabs are Playlist, Folders, Radio, Settings, Podcasts. The equalizer is on the EQUALIZER tab; EQ on/off is in the ⋮ menu. A Player last left on EQ opens on Playlist.

## [1.0.0-beta.25] - 2026-12-13

- Build 72, following 1.0.0-beta.24 (build 71).
- The Orange swatch in the accent picker is now the hue 31 default (#FF931F), was #FF6600, so the default and Orange are the same color and the white ring lands on Orange. A saved old Orange (#FF6600) moves to it.

## [1.0.0-beta.24] - 2026-12-13

- Build 71, following 1.0.0-beta.23 (build 70).
- Radio: the station search and the Full screen button share one row, so stations show with the top open on more phones. Full screen keeps its full label; with Favorites only on, it takes the whole row as before.
- The equalizer starts on the Headphones preset (was Car Bass) on a new install or after a settings reset. Existing users keep the preset they picked.
- New Bluetooth device rules and the five built-in per-app rules (Spotify, YouTube Music, YouTube, Audible, SoundCloud) also start on Headphones. A rule with no saved preset falls back to Headphones. Saved choices stay.
- Podcasts: episode and show cover grids no longer flicker between an episode's image and the show's cover. The image caches are sized for the screen, and an image that arrives updates only its own tile.
- Player Folders view works like the playlist: it uses the playlist text size (7 to 18 sp, by pinch or the ⋮ Playlist text size menu) and the headings, row height and folder icon follow it; its columns have no minimum width; a Full screen button opens it with 2 dp side and bottom margins.
- Folders view browses the folder tree one level at a time: a folder with subfolders opens to its subfolders, with a "Songs in this folder" row when it has songs of its own; "Up one folder" (and Back) goes up a level and replaces "Back to folders". Track counts include subfolders.
- Folders view: drag sideways on the list to slide long folder names and file names, so the end of a name can be read.
- Default orange moved from hue 35 (#FFA21F) to hue 31 (#FF931F), same saturation and brightness. A saved old default (#FFA21F or #FF8A1F) follows it; any other picked color is kept.
- Accent color buttons in All tools > Settings and Player > Settings show a small rainbow wheel in a steel bezel with the current accent in the center (All tools > Settings had none; Player > Settings had a flat 8-slice wheel).

## [1.0.0-beta.23] - 2026-12-13

- Build 70, following 1.0.0-beta.22 (build 69).
- Playlist text size goes down to 7 sp (was 12), and the full-screen playlist editor follows the chosen size. The column headings shrink with it.
- Pinch to resize playlist text works again.
- Playlist columns have no minimum width.
- Playlist editor side and bottom margins are 2 dp.
- When the top is folded, a downward swipe on the fold bar opens it, the same as tapping the arrow.

## [1.0.0-beta.22] - 2026-12-12

- Build 69, following 1.0.0-beta.21 (build 68).
- Equalizer: the Bass, Treble, Compressor and Limiter switches show whole at full size; the cards' side padding no longer cuts off their round ends on narrower screens.

## [1.0.0-beta.21] - 2026-12-12

- Build 68, following 1.0.0-beta.20 (build 67).
- Player follows whichever app is playing (built-in player first, otherwise e.g. a browser); the Switch players button is gone. Needs the app's notification access.
- Now Playing slider and times follow the other app's timeline, and dragging seeks it when the app allows.
- Tap the Now Playing cover to show it over the whole top of the player, frame included, fitted to the width; tap again to close.
- Player picks no track until you choose one.
- Two-line title on every tab, Player and Podcasts included.
- Playlist view: no song title in the top strip; transport buttons share the width evenly.
- Player section tabs: margin round the row so the selected tab's glow shows in full.
- Full-screen playlist: "Playlist editor" title gone; top row (Search, Play, Up, Down, Done) uses the same square buttons as the bottom row.

## [1.0.0-beta.20] - 2026-12-12

- Build 67, following 1.0.0-beta.19 (build 66).
- Linked Bands is now a round Link button at the end of the preset row, with the word "Link" above it. An accent halo glows around it while bands are linked. The "Preset" label is gone.
- Acoustic Space reverb now works with the built-in player.
- Player button that controls other apps' playback is labelled "Switch players".
- Push-to-talk Loudspeaker (test) in the menu: hold to talk through the equalizer, with a feedback shift and limiter.

## [1.0.0-beta.19] - 2026-12-12

- Build 66, following 1.0.0-beta.18 (build 65).
- Preset cards and the User presets & favorites rows touch with no gaps and are bigger.
- Back steps through the app's screens and tabs and no longer leaves the app.
- Online album and single cover lookup (MusicBrainz and Cover Art Archive) is back as a switch in Player > Settings, off by default.

## [1.0.0-beta.18] - 2026-12-11

- Build 65. CI #30 passed ([run 48931019012](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/48931019012)).
<!-- 2026-12-13 old: - Build 65 (CI and device verification pending). -->
- Download or stream podcast episodes, manage saved downloads, and play saved episodes offline. Playback includes a seek timeline, elapsed and remaining time, cover art, and speed control.
- Podcast cover and episode-image grids support resizing; images are cached for offline access.
- Playlist text size can be adjusted by pinch or menu; the track-number column adapts to text size. Cover cache increased to 100 MB.
- Improved compact layouts, collapsible top bar, two-pane landscape equalizer, Now Playing controls, and accent-colored analyzers.

## [1.0.0-beta.17] - 2026-12-11

- Build 64, following 1.0.0-beta.16 (build 63). Version bump only: the first build with the Podcast Index keys set, so Podcasts search and the popular list work. CI #29 passed ([run 48842578987](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions/runs/48842578987)).

## [1.0.0-beta.16] - 2026-12-11

- Build 63. Merges the podcast discovery, visualizer and preset-reset work into main, with the owner-approved fixes from the Dec 11 flaw review.
- Podcasts has its own tab: Featured shows, a Popular list and search by show or creator from Podcast Index (replaces the Apple Podcasts directory; needs the build's Podcast Index key). Show artwork comes from each publisher's own feed. Browse episodes before following; scrubbing and transport controls; http and https feeds.
- Offline Butterchurn visualizer (MIT, credited in Licenses and credits).
- Live EQ edits stay separate from saved presets; Reset restores the factory or saved curve. Bass and Treble start at +3 dB when turned on with no amount set.
- Optional Linked Bands drag, a Pop factory preset, playlist search, a compact playback strip, a curated Radio Starter Dial, ten accent swatches with a rainbow-wheel icon, and browser and built-in playback no longer overlap.
- Default orange nudged from hue 29 (#FF8A1F) to hue 35 (#FFA21F), closer to the mockups' glow. A saved old default follows it.
- Playlist and folder column dividers drag from the header and the rows, with no dead zone, and their widths are saved.
- The equalizer service runs as a special-use foreground service instead of media playback (it plays no audio). The volume knob no longer fails at zero size. Pull requests no longer start a CI build.
- Left off: online album cover lookup (no source cleared for a paid app).
- [Release record](docs/releases/v1.0.0-beta.16.md).

## [1.0.0-beta.15] - 2026-12-11

- Build 61. Removed third-party items not cleared for a paid app: the Suno video preview (Suno's terms forbid scraping), radio station logos (owned by the stations, no license), and the leftover copy of the old genre curves from unlicensed EQ guide sites.
- [Release record](docs/releases/v1.0.0-beta.15.md).

## [1.0.0-beta.14] - 2026-12-10

- Build 60: draggable Title/Artist and Artist/Duration dividers in the separate-column playlist editor; rows redraw during resizing.
- Retains Beta 13 podcast support and Beta 12 improvements; restores the illustrated README and screenshots from main.
- [Release record](docs/releases/v1.0.0-beta.14.md). Built by CI #26; device verification pending.

## [1.0.0-beta.13]

- Build 59: adds a dedicated Podcasts screen with public RSS subscriptions, episode streaming through the EQ, saved listening positions, and 15-second back and 30-second forward controls.
- [Version notes](docs/releases/v1.0.0-beta.13.md). CI passed; device verification pending.

## [1.0.0-beta.12]

The first version prepared for GitHub Releases uses Android version code **58**. It packages the same app features as the earlier `1.0.0-beta12` test build (code 57) with a standardized version name.

- Full-screen playlist and radio browsing, with more room for titles and station names.
- Improved EQ profile application and Now Playing metadata for external playback.
- External media-session controls and optional, muted video previews for public Suno song links.

### Earlier test builds
- **1.0.0-beta12 (versionCode 57)** gives Player lists more room, stacks track titles over artists in the narrow full-screen playlist, and reduces the height of editor controls in landscape.
- **1.0.0-beta11 (versionCode 56)** keeps the audio effect attached when it falls back to global processing, applies tapped profiles without a temporary gain dip, and follows external Now Playing metadata when the built-in player is idle.
- **1.0.0-beta10 (versionCode 55)** adds a full-screen Radio station list with search and station controls, and frees up space for station details by removing the signal bars.
- **1.0.0-beta9 (versionCode 54)** uses smaller playlist row text and removes the play triangle to make room for longer track titles and artist names.
- **1.0.0-beta8 (versionCode 53)** clears the mini-player after the built-in player stops or finishes, and hides its title when external playback controls are selected.
- **1.0.0-beta7 (versionCode 52)** enlarges the metal knob face on the launcher and Play Store icons.
- **1.0.0-beta6 (versionCode 51)** can show a muted video preview in the cover window for a public Suno song link while the browser plays the audio.
- **1.0.0-beta5 (versionCode 50)** adds a visible playback source button in the Player for controlling external Android media sessions such as Suno in a browser.
- **1.0.0-beta4 (versionCode 49)** adds a color gradient to the large Now Playing spectrum, a full-screen playlist editor, and Accent color shortcuts in Settings. It also fixes flickering player icons and lets the equalizer fall back when it cannot take control of the primary effect.
- **1.0.0-beta3 (versionCode 48)** was a separate playlist-resizing revision. The work was merged into Beta 14; no build was found for the code 48 revision.
- **1.0.0-beta2 (versionCode 47)** is the second beta for the owner's phone test: the effects-priority, player list and silent Volume knob fixes below. It installs as an update over 1.0.0-beta (same release key).
- **1.0.0-beta (versionCode 46)** is the first beta as Audio Everything Pro (package com.purdydesign.audioequalizerpro), for the owner's phone testing. The version name restarts at 1.0.0 for the new app; versionCode keeps rising from 45 so it installs over the 2.0.14 test build.
- **2.0.14 (versionCode 45)** watches `android:play_audio` live while Kokerqualizer is open so an Android mute flip surfaces an immediate status banner and refreshes Audio Health Check automatically; stops/ducks Sound Test & Calibration tones on audio-focus loss while throttling route checks even without a frequency listener and routing errors through `KokerStatus`; makes YouTube track stepping/selection atomic under `YouTubeStore`'s lock; clears stale sleep-timer fade on expired restore; hardens widget `LAST_STATE` maps (`ConcurrentHashMap`), mini-widget Bluetooth refresh parity, Car Mode `RemoteBridge` single-read + backdrop unpause, and floating orb hide/touch ordering; and syncs the README version matrix for CI.
- **2.0.13 (versionCode 44)** caps the clip warning at 9 events, adds a "Re-check audio status" button so the health rows cannot go stale while open, shows indeterminate app-op modes as amber rather than green, abandons focus on permanent loss even after a transient pause, and drops a measurement result or error if the user cancelled before delivery.
- **2.0.12 (versionCode 43)** clears the red "CLIPS (Tap Trim)" warning after 10s of clean audio instead of leaving it up forever; a transient audio-focus loss now keeps the focus request and resumes playback on AUDIOFOCUS_GAIN instead of staying paused.
- **2.0.11 (versionCode 42)** reads the installed version from the package manager in the navigation drawer instead of showing a stale hard-coded "v2.0.3" label.
- **2.0.10 (versionCode 41)** rejects a microphone measurement when its pink-noise output write fails or stops early, instead of analyzing ambient audio and presenting a misleading correction curve.
- **2.0.9 (versionCode 40)** adds read-only Audio Health Check rows for Android's `PLAY_AUDIO` app-op and `STREAM_MUSIC` volume, so it can report system-level audio blocking or zero media volume without changing settings.
- **2.0.8 (versionCode 39)** starts the measurement assistant's `AudioTrack` before writing pink-noise samples; previously it could record while only queueing inaudible data.
- **2.0.7 (versionCode 38)** requests media audio focus for Sound Test and embedded YouTube playback, reports focus denial, and abandons focus when playback stops.
- **2.0.6 (versionCode 37)** shows the Sound Test Suite's actual `AudioTrack` routed device, so its route readout identifies the output Android selected for the tone.
- **2.0.5 (versionCode 36)** reports AudioTrack initialization and write failures in the Sound Test Suite instead of silently leaving its UI in a playing state.
- **2.0.4 (versionCode 35)** packages the audit fixes below for install. It is signed with the debug keystore when no release keystore is set, same as 2.0.3, so an update can replace that build.

### Fixes from the 1.0.0-beta2 phone test (2026-12-08)
- **Playlist shows on a phone.** Only one track row fit under the player controls. The PLAYER tab now uses a slim one-line header, a shorter now-playing panel and 33dp rows, so about 5 rows show on a small phone and about 10 on a 6.7" phone.
- **Bottom buttons and section tabs are readable.** Labels went from 10-11sp spaced capitals to 14-15sp bold, with larger icons.
- **Popups follow the accent color.** Dialogs, menus, text fields and the status banner took the green or orange set in the old theme; the chosen accent is now applied to the app theme (a generated set of accent styles) and to the status banner and old screens' panels.
- **Player tab restyled from the owner's player mockups.** Glowing square transport, shuffle and repeat buttons; round speaker button (tap mutes or restores the player volume); boxed Playlist / Folders / Radio / EQ / Settings tabs with the chosen one lit; grid-lined track table with the playing row lit and marked; steel scroll bar with up and down arrows; radio rows with star, logo, station, location over genre and signal bars (stream bit rate); large Add / Remove / Save / Load / Queue buttons. All in the chosen accent color.

### Fixes from the 1.0.0-beta phone test (2026-12-08)
- **Controls now reach the sound.** Every effect is created at the highest priority instead of the lowest, so the phone's own sound effects or another EQ app can no longer keep control while the knobs and sliders move. When another app still holds the effect, the status line says "Blocked by another audio app".
- **Music apps are picked up again.** A player that announces its audio session before it starts playing is now checked again for up to about 5 seconds instead of being ignored. Session ids come from methods outside the public SDK that current phones refuse.
<!-- 2026-12-08 old: - **Volume knob sets the real media volume.** On release it sets the volume with the phone's volume panel showing, so a hearing-safety prompt can appear, then reads the real volume back and moves the knob there, with a note when the phone held a different level. The knob now follows the phone's volume keys. -->
- **Volume knob changes what you hear, with no volume panel.** It sets media volume silently and reads back the level the phone kept. When the phone refuses or caps a silent change (hearing-safety limit, a maker's volume limiter, fixed-volume outputs), the app makes up the difference with its own gain, up to +12 dB with the limiter held on, down to mute. The knob still follows the phone's volume keys; using them drops the app's extra gain.
- **The PLAYER tab opens on the track list.** On first open with an empty playlist it asks for music access and fills the list with the whole library.
- **Build zip holds one APK.** CI uploads only audio-everything-pro-<version>.apk and its checksum, not the unsigned in-between files.

### New launcher icon (2026-12-08)
- **Launcher icon** is now the owner's brushed-steel volume knob art (`res/drawable-nodpi/ic_launcher_knob.png`), one full-bleed layer of the adaptive icon; launchers crop it to roughly the knob. The themed-icon (Android 13+) silhouette is a matching knob and arc. The old green waveform icon files moved to `retired/launcher-icon/`.
- **Play Store icon** (512x512) added at `store/play-store-icon-512.png`. It is not packed into the app.

### Ready to sell (2026-12-08)
- **New name and package ID.** The app is **Audio Everything Pro** (launcher, notifications, Quick Settings tile, widgets, menus, backups, share text, log tag). It installs as `com.purdydesign.audioequalizerpro` (`applicationId` in `app.properties`; the Java package stays `com.buddyapps.kokerqualizer`). Because the ID changed, it installs beside an old Kokerqualizer build instead of replacing it. Backups made under the old name still import. The APK is `audio-everything-pro-<version>.apk` and the CI artifact `audio-everything-pro-apk`.
- **Licenses and credits screen** (⋮ › Licenses and credits on the Pro screen, and in the drawer): the NOTICE credits and the full Apache License 2.0. NOTICE now names Purdy Design and says this is a modified Kokerqualizer, with the original notice kept word for word.
- **Genre presets rewritten.** The ten genre curves are now written for this app (recipes in `EqStore.createGenrePresets()`); the old values copied from EQ guide sites are commented out and listed in NOTICE as history.
- **Floating orb and Car Mode GPS speed switched off** (`Features.java`), and `SYSTEM_ALERT_WINDOW`, `ACCESS_COARSE_LOCATION` and `ACCESS_FINE_LOCATION` removed from the manifest. The orb's menu item, header pill, settings card and Health Check row are hidden; Car Mode's GPS button is hidden. The manual HWY boost stays.
- **CI:** the unit tests now pass on the build server (test-only `org.json` copies in `tests/org/json/`; the SDK jar only has stubs). The workflow signs with a release key when the four `RELEASE_*` secrets are set, and checks that the bundled licence texts match `LICENSE` and `NOTICE`.

### Pro UI from the mockups (2026-12-06, not yet in a build)
- **New main screen with three tabs.** VOLUME (stereo-labelled analog VU meters, a brushed-steel volume knob on the media volume, Volume Boost +10 dB, live spectrum, balance), EQUALIZER (preset menu, Save, Reset, ±12 dB curve with draggable nodes, ten sliders 31 Hz-16 kHz, Bass / Treble / Compressor / Limiter cards) and PRESETS (search, favourites filter, sort, ten genre cards, user presets and favourites, Add preset). Classes: `ProUiController`, `ProPages`, `ProWidgets` and the views beside them.
- **Nothing removed.** The original screen is still there as ⋮ › Advanced controls (Back returns). Settings (gear), the drawer (⋮ › All tools), Undo/Redo, A/B and the EQ power switch are in the ⋮ menu.
- **One accent colour for the whole Pro screen,** picked in ⋮ › Accent color; every glow follows it. Default is the mockups' orange.
- **Hue slider in the accent picker** (under the ten swatches): any hue, at the orange's saturation and brightness so it still glows. Saved when the finger lifts; the dialog button now reads Done.
- **Play: battery-exemption permission removed** (2026-12-07). The Health Check's battery button now opens the system battery optimization list; the app no longer asks for the exemption directly.
- **Builds no longer start on push** (2026-12-07); start one with Run workflow in the Actions tab.
- **In-app YouTube player removed** (2026-12-07): player, playlist sync, drawer panel, card, Car Mode/orb/notification hooks and the "Stop After Current Track" sleep option (it only worked with that player). Files kept in `retired/youtube/`, not compiled. The `INTERNET` permission is gone too, so the app makes no network requests. 32 YouTube test assertions retired with it (171 remain, all pass).
- **Data model:** presets gain `bassTiltOn`, `trebleTiltOn`, `compressorOn`, `limiterOn` (default on, so old presets sound the same) and a -0.5 dB limiter ceiling. Settings gain `uiAccent`, `volumeBoost`, `proTab`, `presetSort`, `presetFavOnly`. Ten genre presets are added once on upgrade (sources in NOTICE).
- **Fix:** "Restore factory presets" put missing presets back in reverse order.
- **Music player: fourth tab, PLAYER** (2026-12-07). Built on Android's own `MediaPlayer`, `MediaSession` and media notification; no new libraries. Styled like the EQ screens and follows the accent colour.
  - Now playing (art, title, artist, format line such as "FLAC 44.1 kHz 16-bit", time, spectrum, seek), transport (previous, pause, play, next, stop), player volume, shuffle and repeat (off / all / one).
  - A button switches between this list view and a big now-playing view (large art, VU meters, spectrum, transport).
  - Sub-tabs: **Playlist** (one line per track; separate #, Title, Artist and Dur columns; tap Title or Artist to sort, again to reverse; Add / Remove / Save / Load / Queue), **Folders**, **Radio**, **EQ** (preset name and curve, previous/next preset, EQ on/off, Open equalizer) and **Settings** (resume, pause on unplug, rescan, clear station logos).
  - **Radio:** stations from the Radio Browser directory (search by name or genre), favourite stars, your own stations (Add / Edit / Delete), Favorites filter, Refresh. Logos come only from each station's own listed logo. Play only; nothing is recorded or saved. `INTERNET` is back for this tab only.
  - The other tabs show a small now-playing strip while something is loaded; tapping it opens PLAYER. The notification has previous / play-pause / next / stop and opens PLAYER.
  - The EQ is applied to the player's own audio session. The sleep timer's "Stop After Current Track" option is back, because the player reports each track end.
  - Not added: an online cover-art lookup. None of the sources checked clearly allows use in a paid app, so tracks without embedded art show an accent-coloured placeholder.
  - Classes: `PlayerEngine`, `PlayerService`, `PlayerQueue`, `PlayerStore`, `PlayerLibrary`, `RadioDirectory`, `ProPlayerPage`, `ProPlayerViews`. New test case for the queue (order, shuffle, repeat, sort, time and format text).
- **Harness:** new case covers the toggles, JSON round-trips and clamps, ceilings and the one-time genre install (203 assertions).

### Review fixes (2026-12-06, not yet in a build)
- **Clip warning and meters read the real level.** The spectrum analyzer now uses `SCALING_MODE_AS_PLAYED` instead of the default normalized mode, which amplified quiet audio and tripped "CLIPS (Tap Trim)" falsely. Spectrum bars and meters now follow playback volume.
- **VU meters no longer fake stereo.** Android's waveform capture is mono; alternate samples were being shown as left and right. Both meters now show one mono level measured over every captured sample.
- **Start on boot on Android 15+.** Android 15 forbids a boot receiver from starting a media-playback foreground service, so the engine never started. On Android 15+ boot now posts a "Tap to turn the equalizer on" notification; older Android starts as before.
- **Reverb only where it can work.** PresetReverb is an auxiliary effect that other apps' players never feed in global mode, so it now runs only on a per-app audio session.
- **Spectrum view thread safety.** Analyzer updates and drawing now share a lock, so a frame can't be drawn half-updated.

### Orb toggle crash fix (2026-12-05)
- **Tapping the 🫧 pill no longer kills the app.** `KokerStatus` used `View.generateViewId()` values as keyed-tag keys. `View.setTag(int, …)` / `getTag(int)` require an application-specific resource id, so the status banner raised `IllegalArgumentException`, Android force-finished `MainActivity`, and the user saw the app minimize with no orb on screen. Two `type="id"` resources in `res/values/ids.xml` now supply valid keys; no other keyed-tag uses exist in the tree. The banner also cancels an in-flight fade before showing a new message and keeps its hide end action from hiding a newer one.
- **"Enable Live Viz" no longer overflows the stack.** The visualizer host override called itself (`requestAudioPermission()`) instead of `MainActivity.this.requestAudioPermission()`, so the mic-rationale path recursed until `StackOverflowError`. A scan of all sources found no other self-recursive overrides.
- **Harness:** 23 cases, 157 assertions; new source-contract cases reject a return to `View.generateViewId()` for the banner keys and catch one-line `@Override` methods that call themselves.

### Audit fixes (2026-12-05)
- **Forged audio-session broadcasts are ignored.** `EqService` still exports the open/close receiver, because music apps in other processes send those broadcasts, but a session id is applied only when `AudioPlaybackConfiguration` shows that playback (the getters are called by reflection; this SDK stub does not declare them). An open that is not visible yet is checked once more after 350 ms. A close that arrives while the session still looks like it is playing is checked again after 500 ms and dropped if the music is still there. Below API 31, where session ids cannot be read, an open is accepted only with a package name and some active playback. The manifest comment and `SECURITY.md` no longer claim other apps cannot reach this receiver.
- **YouTube intent launches are stripped, and the host allowlist is narrower.** Main-frame `intent:` URLs clear the component, selector and package, add `CATEGORY_BROWSABLE`, and drop URI grant flags before `startActivity`. Subframes never call `startActivity`. Navigation stays inside the WebView only for YouTube, youtu.be, googlevideo, ytimg, ggpht, gstatic, the player `googleapis` hosts, and `accounts.google.com` / `myaccount.google.com`. `sites.google.com`, `script.google.com` and `storage.googleapis.com` are not trusted. The `KokerYT` bridge does nothing unless the committed document host is a YouTube page.
- **Preset lock covers the orb, Car Mode, the ISO pill and auto-trim.** Locking snapshots the active preset. `addOrUpdatePreset` refuses a later write to that preset, puts the snapshot back and does not save it. A new measured preset still saves, because it has its own id. The Car Mode bass knob uses the real lock flag.
- **Microphone measurement keeps short reads.** Samples accumulate until they fill one 2048-sample FFT frame. The first ten full frames are still skipped, and the capture still stops at 120 frames. Clipping is counted on every sample.
- **GitHub Actions are pinned to commit SHAs** for checkout v4, setup-java v4, setup-android v3, cache v4 and upload-artifact v4. The majors are unchanged. Those v4 actions run on Node 20, which GitHub removed from hosted runners in September 2026, so a later CI run may need a newer major even though the pin itself is stable.
- **Backup import shows the failure reason** (`Import failed: …`), including the 2 MB cap. The cap stays.
- **`saveNow` encodes copies** of the presets and settings taken at the start of the write, and repairing a missing active-preset id now persists that repair.
- **Harness:** 21 cases, 154 assertions. New checks cover the YouTube host allowlist, short-read frame assembly, the session-broadcast decision, and restoring a locked preset from its snapshot.

### Added (post-audit feature)
- **Mic Measurement Assistant**: a new drawer panel plays six seconds of pink noise through the current output, records it with the microphone, and suggests a per-band correction curve. `MeasurementAnalyzer` is pure Java (Hann window, radix-2 FFT, one-third-octave band averaging, normalisation to the 80 Hz–8 kHz average, 1 dB deadband, 3-tap smoothing, 50 Hz–14 kHz trust window, ±6 dB per-band cap, cut-only default, 6 dB total boost budget, 0.5 dB rounding); `MicMeasurementSession` owns the real-time playback and capture threads and reports progress on the main thread. The result is saved as a new `Measured HH:mm` preset instead of overwriting the current one, the EQ state is restored on result/error/cancel/`onPause`, and three new harness cases cover the FFT, the curve and the limits. The UI states plainly that speaker, room and microphone are summed in the result.
- **Measurement documentation**: [Architecture](docs/ARCHITECTURE.md#measurement-assistant) describes the split and the limits, [Privacy](docs/PRIVACY.md#microphone--audio-capture) the raw-audio handling, [Testing](docs/TESTING.md) the new cases and manual check, and the permission copy now mentions the measurement use.

### Status presenter, strings and measurement history
- **One status presenter (P5-6)**: new `KokerStatus` renders a single banner inside the current activity's content view instead of a system Toast — one banner per activity (found by tag, so no static activity reference), polite accessibility live region, tap to dismiss, auto-hide, and a new message replaces the current one. All 47 `Toast.makeText(...).show()` call sites across nine files were converted; the Toast path remains only as the fallback when no Activity context exists (receivers, application context).
- **Dialog and Car Mode strings (P3-4)**: every `AlertDialog` — fine-tune, A/B slot, sleep timer, calibration, preset import/save/rename/colour, tags and notes, restore factory, orb monogram, YouTube playlist — plus all Car Mode labels, buttons, now-playing states and status messages now resolve through `strings.xml`, including content descriptions for the icon-only dim/GPS/visualiser/stop buttons. The measurement history UI is string-backed as well.
- **Measurement history with before/after A/B**: the measurement panel now lists the last five applied measurements (`kokerqualizer_measure_prefs` → `history_json`) with the time, cut/boost summary and cut-only state. **Load** re-activates the measured preset; **A/B** activates it and puts the preset that was active before measuring into the stored comparison slot, so the existing A/B/C control compares before and after. Rows follow the preset library: a rename updates the name shown, a deleted preset drops its row, and a "before" reference to a deleted preset clears so A/B falls back to flat. Deleting a row is confirmed and never deletes the preset. Only preset metadata is stored, never microphone audio.

### Installable default build
- **`./build-apk.sh` now produces an APK you can install**: with no `KEYSTORE` set it signs with `~/.android/debug.keystore` (created on first use, `androiddebugkey` / `android`, the same identity Gradle uses), instead of silently emitting an unsigned APK that Android refuses to install. The usage header said "debug-signed" but the code chose unsigned whenever `KEYSTORE` was empty, and the CI artifact inherited that, so `adb install` always failed with `INSTALL_PARSE_FAILED_NO_CERTIFICATES`. `--unsigned` still exists for inspection, and CI now caches the debug keystore so consecutive artifacts share one signature and `adb install -r` can replace the previous build. `docs/BUILDING.md` documents both paths and the uninstall caveat for a signature mismatch.

### Build and harness repairs (from the first real compile)
- **`build-apk.sh` no longer fails after a successful build**: the final `aapt2 dump badging | head -n 3` closed the pipe early, and with `pipefail` set the resulting SIGPIPE made a signed, verified build exit 141 before the checksum and summary were written. It now uses `sed -n '1,3p'`, which consumes the stream.
- **Harness and CI steps compile again (P4-2)**: the documented class list included `YouTubePlayerView`, which needs the generated `R`, and `YouTubePlaylistSync`, which needs `KokerWork`. URL building moved to the Android-free `YouTubeUrls` (the view's public `watchUrl` delegates, behaviour unchanged), `KokerWork` was added to the list in `TESTING.md`, `ci.yml` and the harness header, and the share-code case now declares `throws Exception`. The suite runs again: 19 cases, 123 assertions.
- **Two compile errors in the extracted controllers**: `MainEqDeckController` and `MainVisualizerController` were missing their `GradientDrawable` import, and `EqDeckView` used `AccessibilityEvent.TYPE_VIEW_CONTENT_CHANGED`, which does not exist; band changes now send `TYPE_WINDOW_CONTENT_CHANGED`.
- **The orb no longer fails silently (P2-1)**: `BubbleOverlayManager` hid every reason the floating orb could be missing behind `catch (Throwable ignored)` — `WindowManager.addView` rejecting the overlay and the "Appear on top" grant being absent both left the user with a 🫧 pill that did nothing. Both cases, and the popup card's own `addView`, now record through `KokerLog` under the `BubbleOverlay` tag, so the Audio Health Check's *Recoverable Engine Errors* row names the cause instead of showing "None this session".

### Settings, capture and release hygiene (P2-3, P2-5, P5-3, P1-1, P4-5)
- **Copy-on-write settings (P2-3)**: `EqStore` no longer hands out its live `Settings` object. `getSettings()`/`getSettingsSnapshot()` return snapshots, and writes go through `updateSettings(SettingsChange)`, which copies, mutates, swaps the volatile reference under the store lock and then persists. All 35 write sites across receivers, tile, widgets, orb, service, Car Mode, deck, panels and controllers were converted (45 call sites today; the extra ones arrived with the controllers extracted afterwards), so a UI toggle can no longer land mid-apply or be lost to a rebuild.
- **Snapshot writes repaired in the settings drawer and the orb (P2-3 follow-up)**: because `getSettings()` hands out a copy, every place that did `Settings s = store.getSettings(); s.field = x; store.save();` was writing to a throwaway object. That silently disabled 29 controls — hook mode, auto-gain, auto-loudness, mono, gain ramp, visualiser overlay/gradient/decay, reactive glow, bottom-bar pulse, haptics, boot start, the Car Mode switches, the wired/phone preset spinners, wired and per-app auto-switch, and the whole orb card (enable, auto-show on Bluetooth, beat-reactive aura, auto-fade, landscape tuck, size, double-tap shortcut, monogram) — and both branches of `MainActivity.toggleFloatingBubble()`, which is why the floating orb could not be switched on at all. All 31 sites now write through `store.updateSettings(st -> …)`, and the orb toggle's banner reports the value the store actually committed.
- **Visualiser capture only when visible (P2-5)**: `EqEngine.setVisualizerPaused()` releases the platform `Visualizer` when the spectrum is hidden and restarts it only if a listener is still attached. The deck pauses capture in Zen mode and while a sub-panel covers it, and `startVisualizerIfPermitted()` refuses to start when `PowerManager.isInteractive()` is false.
- **Rotation handling (P5-3)**: `MainActivity.onConfigurationChanged` now re-applies edge-to-edge insets, rebuilds an open sub-panel for the new width and redraws, and the manifest documents why `configChanges` is declared. `uiMode`, `fontScale` and `smallestScreenSize` remain undeclared, so those still recreate the activities.
- **Bluetooth/boot rate limiting (P1-1)**: `BluetoothAndBootReceiver` drops a repeated (action, address) inside a 4 s window, so the ACL + A2DP callbacks for one connection start the service once instead of twice.
- **Generated support matrix (P4-5)**: `tools/readme-versions.sh` renders the README version/SDK table from `app.properties`, and CI runs it with `--check`, so a bump that skips the README fails the build.

### Panel hints and status messages (P3-4, final slice)
- **Search hints in resources**: the preset-library, Auto-EQ and YouTube track search fields now use `R.string` hints, so the three `setHint` literals are gone.
- **Every status message in resources**: the 35 remaining literal `KokerStatus` messages moved to `strings.xml` with positional arguments — backup export/import results and paths, factory restore count, auto-trim, the two bubble overlay prompts and on/off confirmations, preset locked, YouTube sync-first/synced/track-unavailable/queued-next/playlist-id errors, preset copied/imported/invalid-code/share-target and Auto-EQ results, applied rule, and the overlay, media-control, notification-access and sound-settings hints. `strings.xml` is now 218 strings; only numeric pill labels, switch and field labels, data values and format fragments stay inline.
- **Panel body copy and sync messages**: the remaining status and empty-state sentences rendered directly in panels moved to `strings.xml` — the active-output banner, the Bluetooth permission and "no paired devices" copy, the notification-access warning, the hook-mode explanation, the calibration guide and question, both YouTube empty states and the recently-played header. `YouTubePlaylistSync` no longer composes user copy: its callback is `onError(boolean noTracks, String detail)` and the controller formats "No tracks found…", "Sync failed: …" or the network fallback, so the sync helper stays Context-free. The embed-blocked fallback message is a resource too.

### `MainActivity` controller extraction (P5-7, fixed)
- **Controllers out of the activity**: `MainBottomBarController` owns the sticky Power/A-B/Presets/Car thumbs and the bass-energy pulse strip, `MainUndoController` the undo/redo stacks and the per-gesture drag snapshot, `MainPermissionController` the just-in-time prompts and rationale dialogs, `MainBackupController` preset export/import and its SAF result plumbing, `MainPresetBarController` the active-preset banner and chip strip, and `MainTiltController` the quick Bass/Treble tilt card; header, visualiser, EQ deck and morph pad follow in the bullets below. `MainActivity` falls from 1,635 to 626 lines and is now a composition root: it builds the controller set, owns the layout and the service/receiver glue, and redraws. Only the drawer's `DrawerPanels.Host` callback surface stays in the activity, deliberately — a separate delegate would forward twenty calls back into it for no behavioural gain.
- **Moved, not rewritten**: the 30-entry undo cap, redo clearing on a new edit, the drag snapshot being dropped when the preset changes, the 4 s locked-preset message throttle, the permission preferences key and the request codes all behave as before.
- **Morph pad (P5-7, continued)**: `MainMorphPadController` owns the 2D pad card, the snapshot-based drag math (bass/mid/treble sub, vocal and tilt deltas applied to a copy of the preset, never accumulated), the preset-change reset, and the card's visibility and styling. A frame still updates the deck, the spectrum overlay, the rack knobs and the telemetry through the activity's host, so the draw path is unchanged.
- **EQ deck (P5-7, continued)**: `MainEqDeckController` owns the card, its thirteen toolbar pills (band mode, car sub/ISO, curve view, brush, smooth, tilt, morph, Zen, highway, preset lock, undo, redo, flat), the deck and its listener. Band edits, one undo entry per gesture, the locked-preset guards, the long-press 0.1 dB fine tune and its drag-snapshot restore all moved unchanged; the card's reactive-glow border is now driven through `tintGlow`/`resetGlow`, so the activity holds neither drawable.
- **Visualiser and glow (P5-7, continued)**: `MainVisualizerController` owns the spectrum card, its four mode pills, the mic hint, the telemetry strip and the frame listener that feeds them; `attach()`/`detach()` replace the listener block that used to live inline in `onResume`/`onPause`. Reactive glow is computed in one place and reaches the EQ card border and bottom-bar pulse through host callbacks, so the activity no longer holds the visualiser, its drawable or the glow throttle.
- **Header (P5-7, continued)**: `MainHeaderController` owns the drawer button, wordmark, orb pill, DSP status pill and shutdown pill; the status pill's text, active colour and tinted background are set through `setStatus(text, isActive, accent)` from every state broadcast, and the wordmark still follows the active preset's accent.
- **Banner and tilt (P5-7, continued)**: `MainPresetBarController` owns the colour dot, the swipe-to-cycle preset name, the favourite toggle, **Save As** and the chip strip with follow-scroll; switching a preset still clears undo, resets the morph pad base, stops A/B compare, ramps smoothly, refreshes the service and redraws. `MainTiltController` owns both tilt bars, keeps one undo entry per drag, restores the slider and shows the locked message when Preset Lock is on, and updates the telemetry strip live.

### Accessibility, permissions and measurement polish
- **Per-band TalkBack nodes (P3-1)**: `EqDeckView` now exposes every band as a virtual `SeekBar`-style node — frequency label, current gain, −18..+18 dB range and 0.5 dB scroll steps. The change runs through the same listener as a drag, so undo, dirty-preset handling and DSP apply stay identical. The deck's summary description remains for switch access.
- **Car Mode location rationale (P5-5)**: the GPS/highway button now explains why location is read, offers **Not now** with what stays disabled, remembers that it asked, and routes to the app's permission page after a permanent denial instead of firing the raw system dialog.
- **Measurement transparency**: result rows now show `measured → suggested` per band, with a header explaining the two columns, so the curve is inspectable rather than a black box.

### Fixed (repository audit response)
- **Target SDK (P0-1/P4-5)**: `app.properties` now declares `targetSdk=36` and `compileSdk=36`, and `build-apk.sh` passes both to `aapt2 link`, so the shipped manifest carries a real `targetSdkVersion` instead of inheriting `minSdk=28`.
- **Knob-drag jank (P0-4)**: `MainKnobRackController` coalesces `onValueChanging` to roughly one DSP apply per 32 ms, always applying the released value on `onValueFinished`, instead of re-entering the whole effect chain per touch event.
- **Store writes (P0-5)**: `EqStore.save()` now encodes and commits on a single background writer thread and collapses repeated calls into one flush; the UI thread no longer serialises the preset database.
- **Sleep timer (P0-3)**: the deadline and End-of-Track mode are persisted to `kokerqualizer_sleep_prefs`, restored by `EqService` after a process restart, and the fade only re-applies the chain when the attenuation moved by ≥1 dB.
- **Mono naming (P0-2)**: the control is now labelled **Center** (kill the stereo balance and widening) instead of claiming a downmix it never performed; the preference key is unchanged.
- **Exported receiver surface (P1-1)**: `BluetoothAndBootReceiver` retains only platform-protected boot/Bluetooth actions; the audio-effect session actions are handled exclusively by `EqService`'s runtime receiver.
- **No audio-focus griefing (P1-2)**: `pauseAllMedia` pauses media sessions and falls back to a media pause key; it no longer requests and abandons `AUDIOFOCUS_GAIN` to force other apps to stop.
- **WebView hardening (P1-3/P1-4/P1-6)**: scripted popups stay disabled, the host allowlist is re-asserted in `doUpdateVisitedHistory`, cookies are flushed on host lifecycle instead of on every `onPageFinished`, playlist sync sends only the cookies for the requested host, and the view no longer forces itself `VISIBLE` over the framework's window state.
- **Permission list (P1-5)**: removed the never-used `ACCESS_NETWORK_STATE` declaration.
- **Import integrity (P2-2)**: `importJson` validates the envelope and `formatVersion` before touching state, merges settings key-by-key instead of replacing them, and never overwrites a factory preset id.
- **App-watch polling (P2-6)**: the 3-second tick drops to a 15-second probe when notification access is missing instead of waking the CPU for work it cannot do.
- **Widgets (P3-2/P3-3/P3-6/P5-1/P5-8)**: 48 dp touch targets, mirrored padding, higher-contrast text, a 12 sp state label, per-widget state diffing so unchanged widgets are not re-inflated, and string resources for all widget copy.
- **Adaptive icon (P3-5/P5-8)**: added `mipmap-anydpi-v26` adaptive icons with background, foreground and monochrome layers plus `android:roundIcon`.
- **Cold-start flash (P5-2)**: `KokerTheme` sets the AMOLED window/status/navigation background instead of the platform's light one.
- **Strings (P3-4, first slice)**: added `res/values/strings.xml` for the app shell, notification channel and widget copy.
- **Build & CI (P4-1/P4-2/P4-7)**: committed `build-apk.sh` (aapt2 → javac → d8 → zipalign → apksigner with checksums) and a GitHub Actions workflow that compiles with `-Xlint:all`, runs the harness, and uploads a checksummed APK; `.gitignore` now covers keystores, IDE files and build output.
- **Observable failures (P2-1)**: new `KokerLog` funnels the recoverable failures the engine deliberately swallows into a 40-entry ring buffer, and the Audio Health Check gained a **Recoverable Engine Errors** row with the count and the last message. Effect binding, DSP apply, corrupt store blobs and sleep-timer persistence failures are now diagnosable instead of indistinguishable from success.
- **Testable gain math (P2-8)**: the curve arithmetic moved out of `EqEngine.applyCurrent()` into pure `EqStore.computeEffectiveGains()`, `peakGainDb()` and `autoGainCompDb()`. `applyCurrent()` is now effect plumbing; auto-gain, tilt, loudness, solo, bass character, highway boost, smoothing and clipping all run under the harness.
- **HAL fallback interpolation (P2-7)**: when the platform `Equalizer` exposes a band layout the preset was not authored for, `EqStore.resampleGains()` now interpolates the curve on a log2 frequency axis using the HAL's real centre frequencies, instead of snapping each device band to the nearest authored band.
- **Accessibility (P3-1)**: the EQ deck, rotary knobs, morph pad and floating orb publish state-aware content descriptions (“Bass, +6.0 dB”, “Equalizer deck, 10 bands, 1k boosted 6.0 decibels”), and the spectrum visualiser is marked decorative so TalkBack skips it. Per-band virtual nodes remain open.
- **Tests (P4-3)**: `tests/KokerUnitTests.java` was split into 16 named cases; the measurement entry above adds three more (19 total) run through a per-case runner that reports `ok`/`FAIL` and the elapsed time, so one throwing case cannot hide the rest. New cases cover the extracted gain curve, the ±18 dB clamp, non-finite bands, solo/loudness/tilt, auto-gain trim, log-axis interpolation and its edge cases.
- **Profile provenance (P4-6)**: `NOTICE` states that every catalog curve is hand-authored, that no measurement corpus is bundled, and that device names are trademarks used descriptively.
- **Consistent engine state (P2-3, read side)**: `Settings.copy()` and `EqStore.getSettingsSnapshot()` give `EqEngine` one immutable settings object per apply pass, so a toggle landing mid-apply can no longer produce a curve assembled from two different states. The UI still mutates the shared instance; making it fully immutable is the remaining step.
- **One dispatcher (P5-4)**: new `KokerWork` owns the single `koker-io` thread for playlist sync, SAF import/export and car-rule saves, replacing four ad-hoc executors/threads created at call sites. `EqService.onDestroy()` shuts it down and the next submit restarts it lazily, so an activity that outlives the service still works.
- **Permission rationale (P5-5)**: microphone, Bluetooth and notification requests now open a short explanation first, offer **Not now** (which states what stays disabled instead of blocking the app), and route to the app's permission page once Android will no longer show a prompt. The copy lives in `strings.xml`.
- **Adjustable knobs for TalkBack (P3-1)**: `RotaryKnobView` now reports itself as a `SeekBar` with a float range and handles `ACTION_SCROLL_FORWARD`/`BACKWARD` in 5 % steps, announcing the new value, so every rack knob can be changed with a screen reader instead of only heard.

### Documentation
- **Release notes**: [docs/RELEASE-2.0.3.md](docs/RELEASE-2.0.3.md) summarizes what this batch changes, the install/upgrade path, what maintainers should know about the remaining controller split, and the checks that must pass before release — linked from the README and the docs index.
- **Repository documentation set**: Added `docs/ARCHITECTURE.md` (module map, state ownership, intent contract, threading), `docs/BUILDING.md` (manual `aapt2` → `javac` → `d8` → `apksigner` pipeline and release steps), `docs/TESTING.md` (harness coverage and gaps), `docs/PRIVACY.md` (full data inventory), `docs/ROADMAP.md` (milestones derived from the audit), `docs/README.md` (index), and `.github/PULL_REQUEST_TEMPLATE.md`. All pages cross-reference each other.
- **Repository audit published**: `docs/AUDIT-2026-12-04.md` records 40 findings (5 P0, 6 P1, 8 P2, 6 P3, 7 P4, 8 P5) with stable IDs and suggested fixes. No code changed.
- **Security policy corrected**: `SECURITY.md` supported versions updated from `1.5.x` to the current `2.0.x` line, and known-but-documented behaviours (notification access, audio focus, exported receivers) are now stated explicitly. See audit finding P4-4.
- **README**: links into the documentation set, documents the location permissions, and now matches the permission list the manifest actually declares.

## [2.0.3] - 2026-11-23
### Refactored (Modular Architecture Split)
- **MainActivity Split (2,656 → 1,459 lines)**: Extracted `MainYouTubeController.java` (player card, playlist sync, RemoteBridge), `MainKnobRackController.java` (Mastering Rack knobs & DSP toggles), `MainNavigationController.java` (slide-out drawer & sub-panel overlay), and `MainDialogsHelper.java` (0.1 dB fine-tuner, A/B/C Slot B, Sleep Timer dialogs).
- **DrawerPanels Split (2,115 → 226 lines)**: Turned `DrawerPanels.java` into a slim facade & shared helper kit delegating to `PresetPanels.java`, `RoutingAndSettingsPanels.java`, `AudioToolsPanels.java`, and `YouTubeDrawerPanel.java`.
- **BubbleOverlayManager Split (1,230 → 450 lines)**: Extracted `BubbleOrbView.java` (3D crystal glass orb custom view) and `BubblePopupController.java` (floating mini-mixer popup card & media transport).

## [2.0.2] - 2026-11-23
### Fixed (Universal Audit Pass #1–#12 + #14)
- **WebView & URL Hardening**: Validated `loadDirectUrl()` against HTTPS + trusted YouTube/Google hosts, and sanitized `currentPlaylistId` in `setFullWebMode()`.
- **Backup & State Integrity**: Included Per-App `appRules` in JSON export/import (`formatVersion=4`), batched `btRules`/`appRules` import writes, excluded raw Bluetooth MACs from Downloads backups for privacy, and cleared `comparePresetId` when deleting the Slot B preset.
- **Concurrency, Performance & Battery**: Synchronized Bluetooth debounce state in `EqService`, disabled background `appWatchTick` completely when `perAppAutoSwitch` is off, added generation-counter cancellation to `YouTubePlaylistSync`, capped `playNextQueue` at 50 tracks, cached `AutoEqCatalog` profiles as an immutable static list, fixed shared `LayoutParams` in `DrawerPanels`, and restored window brightness cleanly in `CarModeActivity.onPause()`.
- **Automated Unit Tests**: Added `tests/KokerUnitTests.java` covering 10↔15-band resampling, curve smoothing, `NaN`/`Infinity` clamping, UTF-16 emoji monogram safety, `KOKER1:` share-code round-trips, Auto-EQ catalog caching, and YouTube playlist URL parsing.

## [2.0.1] - 2026-11-22
### Security & Audit Hardening
- **WebView Sandbox Hardening**: Restricted in-app `WebView` navigation to HTTPS YouTube/Google Auth hosts (routing external links safely to the system browser and blocking `file://`/`http://`/mixed content), disabled `allowFileAccess` & `allowContentAccess`, and sanitized `videoId`/`playlistId` on mobile URL construction.
- **Privacy & Thread Safety**: Set `android:allowBackup="false"` in `AndroidManifest.xml`, marked `YouTubePlayerView.activeRemoteBridge` and `SleepTimerManager.listener` `volatile`, and added `NETWORK_PROVIDER` fallback in `CarExtrasHelper` when only Approximate Location is granted.

## [2.0.0] - 2026-11-22
### Added — All 40 Pro Upgrades
- **DSP & Audio (#1–#10)**: Sub-Sonic Rumble Filter (`SubCut`), Analog Warmth exciter (`Warmth`), 1-Tap `∿ Smooth` curve, built-in searchable **Auto-EQ Headphone & Speaker Library** (15 models), Headphone Crossfeed (`XFeed`), Late-Night Whisper Boost (`🌙 Night`), Smooth 250ms Gain Ramp, Selectable Limiter Ceiling (`-0.1 Loud / -1.0 Safe / -3.0 Studio`), Quick Bass & Treble Tilt macro sliders (`⚖ Tilt`), and Live Peak dBFS + Clipping Counter with 1-tap `-2 dB` Auto-Trim.
- **Visuals & Deck UX (#11–#20)**: FabFilter-style live EQ Curve Overlay on Spectrum, 4th **Mirror** spectrum visualizer mode, Custom Peak-Decay Speed (`Slow/Med/Fast`), Multi-Color Neon Gradient bars, Compact `🧘 Zen` Deck mode, A/B/C Preset Comparison (`Slot B` via long-press), Preset Search/Tags/Notes, Swipe-to-Switch preset banner, Per-Band Solo Audition inside the `0.1 dB` fine tuner, and Bass-Reactive Bottom Bar Pulse.
- **Floating 3D Crystal Orb (#21–#26)**: Beat-Reactive Neon Green aura & stardust, Adjustable Orb Size (`Small/Med/Large`), Idle Auto-Fade (45% opacity), Double-Tap Shortcut (`Popup/Next/Toggle EQ/Car`), Custom Stardust Monogram Letter/Symbol, Auto-Tuck Edge Tab in landscape, and Mini Media Volume Slider inside the orb popup.
- **Car Mode Dash (#27–#31)**: Full-Screen Swipe Gestures (Left/Right skip, Up/Down volume), Voice-Announced Preset Changes (TTS), Live Clock + Battery % + GPS Speed pill, Night-Dim Low-Glare toggle, and GPS Speed-Linked Highway Boost (`>= 70 km/h`).
- **In-App YouTube Player (#32–#36)**: Sleep Timer (`15m/30m/60m/End of Track`) with smooth 5s fade-out + `⏻` shutdown, Track Repeat (`🔁`), Playback Speed (`0.75x–1.5x`), Auto-Skip unavailable tracks + Play History, and Long-Press Play Next Queue.
- **Automation, Sharing & Widgets (#37–#40)**: Per-App Auto-Preset Switching (Spotify, YT Music, YouTube, Audible, SoundCloud), 1-Tap Backup to `Downloads/Kokerqualizer/`, Compact 1-Line Copy/Paste Preset Share Codes (`KOKER1:...`), and 1x1 Compact Orb Home Widget.

## [1.6.7] - 2026-11-21
### Fixed
- **Universal Audio-Focus Stop on `⏻` Shutdown**: Briefly claims and releases exclusive `AudioFocusRequest` on shutdown so every playing audio app pauses immediately even without Notification Access, plus refreshes widget & Quick Settings tile.
- **Top Header Layout Polish**: Stopped sharing a single `LayoutParams` instance between `bubblePill` and `statusPill`, and added single-line ellipsizing so `KOKERQUALIZER` + pills + `⏻` stay crisply aligned on all screen widths.
- **YouTube Unmute Timer Deduplication**: Cleared prior `window.__kokerUnmuteInt` interval on rapid Next skips and cleared `initialIframeVideoId` cleanly on reset/mode switch.

## [1.6.6] - 2026-11-21
### Added
- **One-Tap Stop All Music & Shut Down Button (`⏻`)**: Added a quick red power-off button to the Main Deck top bar, Slide-out Drawer (`⏻ Stop All Music & Exit App`), Floating 3D Orb Popup, and Car Mode Dash (`⏻ STOP`). One tap pauses all active music (in-app YouTube + external Spotify/YT Music apps), preserves YouTube sign-in cookies, releases DSP, hides the floating bubble, clears the service notification, and exits the app cleanly.

## [1.6.5] - 2026-11-21
### Fixed
- **Fixed Songs Muting on Next/Skip**: Cleared YouTube mobile web's persisted muted `localStorage`/`sessionStorage` state, enforced unmute (`video.muted=false`, `volume=1.0`, `movie_player.unMute()`, and clicking YouTube's unmute overlay) on track transitions, `volumechange`, and `yt-navigate-finish`, and added `player.unMute()` + `setVolume(100)` across YouTube IFrame API playback hooks.

## [1.6.4] - 2026-11-21
### Fixed
- **YouTube Player Queue & Autoplay Respect**: Fixed queued track switching during IFrame boot (`pendingVideoId` vs `initialIframeVideoId`) without unnecessary HTML reloads, and respected `autoPlayOnStartup=false` in Full YouTube Web Mode.
- **Zero-Jitter Long-Press & No-Op Tap Guards**: Ignored sub-slop finger micro-jitter during 480ms EQ band long-press, skipped redundant saves on single knob taps without dragging, and prevented double `onMorphFinished` callbacks on Morph Pad double-tap reset.
- **State & Memory Guards**: Reset drag locks cleanly on Bubble collapse and Car Mode pause/rotation, sanitized blank imported preset IDs/names, and capped JSON import (2 MB) and HTTP sync reads (6 MB) against OOM.

## [1.6.3] - 2026-11-21
### Fixed
- **No More Sub-Panel Teardown Mid-Interaction**: Prevented background `ACTION_STATE_BROADCAST` updates (such as volume changes or test-tone sessions) from destroying active SeekBars, Sound Test Suite, Calibration Wizard, or YouTube search input.
- **Exact Long-Press Restore & No-Op Tap Guard**: Restored exact 10/15-band snapshots on long-press fine-tune cancel and skipped redundant saves when tapping a slider thumb without dragging.
- **Crash & Thread-Safety Hardening**: Eliminated TOCTOU null race on `SoundTestEngine.freqCallback`, guarded all `startActivity` chooser/overlay launches with `try/catch`, reused static `Handler` in `KokerMediaListenerService`, and restricted `CarModeActivity` to `android:exported="false"`.

## [1.6.2] - 2026-11-21
### Fixed
- **True Flat A/B Compare**: Disabled `DynamicsProcessing.Limiter` during A/B bypass and synced A/B, Loudness, Mono & Auto-Gain toggles across `EqService`, the floating 3D orb, notification, and widget.
- **Zero-Overhead Reverb**: Lazily instantiate `PresetReverb` only when acoustic space reverb is enabled and release it cleanly when turned `Off`.
- **2D Morph Pad & 15-Band Precision**: Fixed 2nd-drag Undo capture, sculpted 15-band curves directly without resampling blur, and auto-recentered morph base when sliders/knobs/presets change.
- **0.1 dB Fine Tuner & Sliders**: Prevented accidental audio jumps when long-pressing a slider thumb, synced manually typed text before nudge buttons, and fixed `-0` / `+0` display for small sub-1 dB offsets.
- **Lifecycle & Crash Hardening**: Cleared `EqEngine.statusListener` in `MainActivity.onPause()`, cleared `YouTubePlayerView` handler/listener on destroy, stopped `SoundTestEngine` when switching drawer panels, hid floating bubble dismiss zone on screen rotation, guarded async YouTube sync callbacks against destroyed Activities, and eliminated remote-bridge null races in Car Mode & Bubble popup.

## [1.6.1] - 2026-11-21
### Fixed
- Locked the floating 3D crystal orb and header bubble indicator to vivid **Neon Shocking Green (`#39FF14`)** (and dimmed emerald green when EQ is bypassed instead of turning grey), replacing the dark slate-blue sphere body with deep emerald-obsidian 3D glass shading and a stronger volumetric neon-green aura.

## [1.6.0] - 2026-11-21
### Added
- **Switchable 5 / 10 / 15-Band Pro EQ** (classic 2/3-octave studio ISO layout: `25 Hz – 16 kHz`) with **Long-Press `0.1 dB` Precision Fine Tuner** dialog.
- **Volume-Aware Auto-Loudness** (Fletcher-Munson contour that dynamically enriches bass & sparkle at low media volumes and tapers smoothly at high volume).
- **2D X/Y Sound Morph Pad** (collapsible zero-allocation glowing vector pad to drag-sculpt Deep Sub / Crystal Vocal / Warm / Punchy live).
- **Guided Speaker & Car Calibration Wizard** (7 stepped reference tones with safe level slider that auto-generates a compensated custom preset).
- **Acoustic Space Reverb** (`Off`, `Studio`, `Club`, `Hall`, `Cabin`) + **Mono Speaker** optimization toggle.
- **Restore Factory Presets** button inside Preset Library.

## [1.5.5] - 2026-11-21
### Fixed
- Prevented tapping the floating 3D orb to close its popup from immediately bouncing back open (`ACTION_OUTSIDE` + orb tap debounce).
- Added clean `YouTubePlayerView.stopAndReset()` when deleting the last saved playlist.
- Added defensive null-preset guards in `EqEngine`.

## [1.5.4] - 2026-11-21
### Performance & Fixes
- Eliminated per-frame `RadialGradient` / `LinearGradient` allocations inside `onDraw()` across the 3D orb, Visualizer, EQ Curve, and Rotary Knobs.
- Added screen-off battery saver to pause the 3D orb's 30fps loop when the screen is non-interactive.
- Cancelled snap/morph/knob `ValueAnimator`s cleanly on user touch and view detach.
- Added `NaN` / `Infinity` protection to `EqStore.clamp()`.
- Fixed YouTube mobile SPA `<video>` hook re-binding, auto-pausing YouTube during Sound Test tones, and live `FLAG_KEEP_SCREEN_ON` syncing in Car Mode.

## [1.5.3] - 2026-11-21
### Changed
- Updated main signature theme across the app, launcher icon, Home Screen widget, 3D orb, and default presets to electric **Neon Shocking Green (`#39FF14`)**.

## [1.5.2] - 2026-11-21
### Added
- Upgraded floating companion bubble into a 3D depth-of-field crystal glass orb with volumetric shading, subsurface rim bounce light, curved glass reflection, and orbiting bokeh stardust forming a pulsating glowing **K**.

## [1.5.1] - 2026-11-21
### Fixed
- Added Back key handling to collapse the floating bubble popup card.
- Fixed landscape/portrait orb edge snapping and made the floating popup scrollable and height-capped.
- Guarded all `WindowManager` overlay operations on the main thread.

## [1.5.0] - 2026-11-21
### Added
- Floating **Bubble Popup Companion** (`SYSTEM_ALERT_WINDOW`) with edge-snapping drag, drop-to-hide zone, quick preset switcher, Power/A-B/Highway Boost toggles, live Bass/MBC/Preamp sliders, and Now Playing media controls.

## [1.4.0 - 1.4.3] - 2026-11-20 / 2026-11-21
### Added & Fixed
- Multi-playlist **In-App YouTube Player** with automatic startup sync, 15-minute live refresh, YouTube `lockupViewModel` + RSS parsing, label-blocked embed fallback, Car Mode background playback continuity, persistent sign-in cookie flushing, and `moveTaskToBack` preservation on Back.

## [1.3.0 - 1.3.2] - 2026-11-20
### Added & Fixed
- Native `MediaSession` transport controls (`KokerMediaListenerService`) with live **Now Playing** display in Car Mode.
- Android 16 Predictive Back (`OnBackInvokedCallback`), landscape-to-portrait inset drift fix, two-tier MBC HAL fallback, zero-allocation reactive card glow, and scroll-through Preset Lock without toast spam.

## [1.2.0] - 2026-11-20
### Added
- True 3-band **Multiband Compressor (`Punch MBC`)**, **Wired/USB-C headphone auto-switching**, Car Mode **Highway Boost (+3 dB)** & live visualizer backdrop, animated preset morphing, bass-reactive neon glow, live Headroom/Auto-Gain telemetry, and **Audio Health Check**.

## [1.0.0 - 1.1.0] - 2026-11-20
### Added
- Initial release of Kokerqualizer: switchable 5/10-band ISO & Car-Sub EQ (±18 dB), vertical sliders/curve + Brush + Undo/Redo + Lock, live Bars/Wave/VU visualizer, retro rotary knobs, adaptive Car Mode, Bluetooth per-device automation, Sound Test suite, Quick Settings tile, interactive notification, Home Screen widget, and JSON backup/share.
