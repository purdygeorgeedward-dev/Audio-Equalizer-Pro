<p align="center">
  <img src="audio-everything-pro.jpg" width="100%" alt="Audio Everything Pro logo">
</p>

**Your music. Your sound. You're in control.**

A native Android equalizer, music player, internet radio and podcast player by **Purdy Design**, inspired by classic hi-fi components. Brushed-metal panels, illuminated controls, analog-style VU meters and a customizable accent color bring the stereo experience to your phone.

<p align="center">
<img src="screenshots/volume.jpg" width="31%" alt="Volume dial and stereo VU meters">
<img src="screenshots/equalizer.jpg" width="31%" alt="Ten-band graphic equalizer">
<img src="screenshots/presets.jpg" width="31%" alt="Genre preset library">
</p>

## Sound control

Switch between 5-, 10- and 15-band equalizers, adjust bass and preamp, stereo balance, virtualizer and reverb, and shape dynamics with compression, automatic gain and anti-clipping limiting. Live spectrum and stereo meters provide visual feedback. Save custom presets and favorite built-in profiles.

## Music and internet radio

Play local music, browse folders, organize playlists and listen to internet radio. Discover stations through Radio Browser or enter a direct stream URL. The curated dial and cached popular station entries remain available offline; streaming itself requires a network. The player includes album artwork, transport controls and visualizers.

When the built-in player is idle, the Player follows whichever app is playing (with notification access), shows its title and timeline, and controls it where that app allows.
<!-- 2026-12-13 old: Control compatible external media sessions, such as Spotify. --> Discover podcasts, search by show or creator, and follow favorites. The Podcasts screen streams public episodes over http or https and remembers where you stopped. You can still add a show by feed URL.

<p align="center">
<img src="screenshots/now-playing.jpg" width="31%" alt="Now playing with album artwork">
<img src="screenshots/playback-controls.jpg" width="31%" alt="Playback controls and spectrum display">
<img src="screenshots/radio.jpg" width="31%" alt="Internet radio player and station list">
</p>

### Playlist editor

Drag the column dividers in the header to adjust widths; columns have no minimum width. Pinch or use the menu to set the text size from 7 to 18 sp, and the full-screen editor follows it.
<!-- 2026-12-13 old: Drag the column dividers in the header to adjust widths (Beta 14, in the separate-column layout). -->

<img src="screenshots/playlist.jpg" width="100%" alt="Landscape playlist editor with title, artist and duration columns">

## Make it yours

Orange is the default accent. Choose from ten color swatches or select a custom hue. Configure audio engine hook modes, automatic loudness, gain transitions, visualizer behavior and haptic feedback.

<p align="center">
<img src="screenshots/accent-color.jpg" width="31%" alt="Accent color palette and custom hue slider">
<img src="screenshots/audio-settings.jpg" width="31%" alt="Audio engine and gain settings">
<img src="screenshots/visualizer-settings.jpg" width="31%" alt="Visualizer and Car Mode settings">
</p>

## More interface views

<p align="center">
<img src="screenshots/volume-balance.jpg" width="23%" alt="Volume boost and stereo balance">
<img src="screenshots/favorites.jpg" width="23%" alt="Favorite and user presets">
<img src="screenshots/external-player.jpg" width="23%" alt="External playback interface">
</p>

## Car Mode and calibration

Use large preset controls in Car Mode, assign profiles to Bluetooth devices, and switch profiles when connecting headphones or USB audio devices. Built-in test tones, speaker calibration and microphone measurement tools help refine your sound. Presets can be backed up as JSON.

## Download

[GitHub Releases](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/releases) provides published versions and source archives. See [release records](docs/releases/) and the [changelog](CHANGELOG.md).

Get the latest successful APK build from [GitHub Actions](https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro/actions). Download the `audio-everything-pro-apk` artifact, extract it and install the APK. CI builds are signed with the project's release key; the `audio-everything-pro-aab` artifact is the signed bundle for Google Play. Artifacts are kept for 14 days.
<!-- 2026-12-13 old: Test builds may be debug-signed. -->

<!-- versions:start -->
| | |
|---|---|
| Version | 1.0.0-beta.55 (`versionCode` 102) |
| Min SDK | 28 |
| Target SDK | 36 |
| Compile SDK | 36 |
<!-- versions:end -->

Android 9 or newer. Audio effects depend on device support.

## Privacy and source code

<!-- 2026-12-13 old: No ads, trackers or third-party SDKs. ... Built with Java and native Android APIs without Gradle. -->
No ads or trackers. The one SDK is Google Play Billing, for the subscription. See [privacy documentation](docs/PRIVACY.md). Built with Java and native Android APIs without Gradle (a small Gradle step only fetches the billing library). See [build instructions](docs/BUILDING.md) and the [documentation index](docs/README.md).

## License and credits

Audio Everything Pro is developed by Purdy Design, based on [Kokerqualizer](https://github.com/StallionNz/kokerqualizer) by StallionNz. Licensed under [Apache 2.0](LICENSE). See [NOTICE](NOTICE) for attribution.
