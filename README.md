# Audio Equalizer Pro

**Your music. Your sound. Your control.**

Audio Equalizer Pro by Purdy Design is a native Android audio equalizer, music player and internet radio player with a dark brushed-metal interface, customizable accent colors and professional sound-shaping controls. Orange is the default accent for the current interface.

## Screenshots

<!-- Insert verified screenshots of the current app here: Volume, Equalizer, Presets, Player and Radio. -->

## Shape your sound

- Switch between 5-, 10- and 15-band graphic equalizers, with up to ±18 dB adjustment.
- Adjust sliders or draw an equalizer curve directly.
- Fine-tune bass, preamp, stereo balance, virtual surround and acoustic space.
- Control dynamics with three-band compression, automatic gain and anti-clipping limiting.
- Monitor audio with spectrum, waveform and stereo level displays.
- Save, organize, search and share presets.

## Play your music

Browse local music and folders, select audio files, or discover internet radio through the Radio Browser directory. Listen through the same equalizer and sound-processing controls.

## On the road

Car Mode provides large preset controls and playback information. Assign presets to Bluetooth devices and switch sound profiles when connecting headphones or USB audio devices.

## Calibration and customization

Use the built-in tone generator, speaker calibration and microphone measurement assistant to refine your sound. Customize the interface accent, save favorite presets and back up settings as JSON.

## Download and install

Download the latest available APK from [GitHub Actions](https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro/actions). Open a successful CI run, download the `audio-equalizer-pro-apk` artifact, extract it and install the APK. Test builds may use debug signing.

## Android compatibility

<!-- versions:start -->
| | |
|---|---|
| Version | 1.0.0-beta2 (`versionCode` 47) |
| Min SDK | 28 |
| Target SDK | 36 |
| Compile SDK | 36 |
<!-- versions:end -->

Android 9 or newer. Audio effect availability depends on the device and its audio implementation.

## Privacy

No ads, trackers or third-party SDKs. Internet access supports radio discovery, artwork and streaming. Optional microphone access supports visualization and calibration; local audio access supports the music library. See the [privacy documentation](docs/PRIVACY.md).

## Build from source

The app uses Java 8 and the native Android framework, with no Gradle dependency. Install OpenJDK 17+ and the Android SDK platform and build tools specified in `app.properties`.

```sh
export ANDROID_HOME=$HOME/android-sdk
./build-apk.sh
```

See [build instructions](docs/BUILDING.md), [architecture](docs/ARCHITECTURE.md), [testing](docs/TESTING.md) and the [documentation index](docs/README.md).

## License and credits

Audio Equalizer Pro is developed by Purdy Design and is based on [Kokerqualizer](https://github.com/StallionNz/kokerqualizer) by StallionNz. Distributed under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for attribution and licensing details.
