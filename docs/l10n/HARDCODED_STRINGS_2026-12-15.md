# Hard-coded UI text inventory (2026-12-15)

Made by a heuristic scan of `java/` at main `a06785e` (script notes in [LOCALIZATION.md](../LOCALIZATION.md#how-the-inventory-was-made)).
It lists string literals in code that look like words a person might see. It over-counts: some entries are preference keys, log text, product names or
units that stay as they are. Each entry still needs a human look before it moves to `res/values/strings.xml`.

Total candidates: 594 in 56 files.

## RoutingAndSettingsPanels.java (107)

- line 66: `🎧 Auto-Switch on Wired / USB-C Headphones`
- line 79: `Preset when Wired / USB-C DAC plugs in:`
- line 94: `On Disconnect → Switch To Phone Preset`
- line 109: `📱 Per-App Auto-Preset Switching`
- line 164: `Grant Bluetooth Permission`
- line 221: `Auto-Start `
- line 234: `Assigned Preset:`
- line 274: `Auto-Launch Car Mode Dash`
- line 284: `▶ Test This Rule Now`
- line 323: `↻  Re-check audio status`
- line 334: `15-Band Pro`
- line 334: `10-Band`
- line 334: `5-Band`
- line 336: ` DSP + 3-Band MBC + Limiter`
- line 337: `Active (`
- line 337: `) • Output: `
- line 338: `Engine is currently off or waiting for audio.`
- line 339: `Re-Init Engine`
- line 350: `Recoverable Engine Errors`
- line 352: `None this session — effects bound and stored data loaded cleanly.`
- line 354: `Clear Log`
- line 360: `Android Audio Output (PLAY_AUDIO)`
- line 363: `Read-only status`
- line 366: `Phone Media Volume (STREAM_MUSIC)`
- line 369: `Read-only status`
- line 373: `Floating Bubble Overlay (Appear on Top)`
- line 376: `Granted — Audio Everything Pro bubble can float over YouTube, Spotify & Waze.`
- line 379: `Allow 'Appear on top' so the floating Audio Everything Pro bubble works over any app.`
- line 380: `Allow Overlay`
- line 391: `Song Skip & Live Now Playing Control`
- line 392: `Enabled — Car Mode Prev/Play/Next directly controls Spotify, YouTube & music apps.`
- line 395: `Enable Notification Access for Audio Everything Pro so Next/Prev skips songs reliably in all music apps.`
- line 396: `Enable Media Access`
- line 406: `Live Spectrum, Wave & Bass-Reactive Glow`
- line 407: `Granted — live FFT visualizer & reactive glow active.`
- line 408: `Needs audio capture permission for real-time bars, wave & VU meter.`
- line 409: `Grant Mic Viz`
- line 412: `Bluetooth Car & Speaker Auto-Start`
- line 413: `Granted — can detect paired car stereo & portable speakers.`
- line 414: `Needs Bluetooth Connect permission to detect your car stereo.`
- line 415: `Grant Bluetooth`
- line 418: `Background Controls Notification`
- line 419: `Granted — interactive Bypass & Prev/Next controls active.`
- line 420: `Needs notification permission for lock-screen/shade preset controls.`
- line 421: `Allow Notifications`
- line 424: `Unrestricted Background Battery`
- line 427: `Unrestricted — Android will keep Audio Everything Pro running smoothly.`
- line 428: `Battery optimization may sleep the EQ after a few minutes.`
- line 429: `Allow Unrestricted`
- line 443: `Samsung Dolby Atmos / Built-In EQ Check`
- line 444: `If audio sounds unchanged or fights your curves, turn off Samsung's built-in Dolby Atmos / Equalizer.`
- line 445: `Open Sound Settings`
- line 463: `Unavailable before Android 9 (API 28); Audio Everything Pro cannot check this app-op on this version.`
- line 469: `Status unavailable: Android did not provide AppOpsManager.`
- line 478: `BLOCKED — Android is ignoring Audio Everything Pro's audio output (android:play_audio=ignore). Audio writes ma`
- line 483: `BLOCKED — Android denies Audio Everything Pro's audio output (android:play_audio). Audio Everything Pro only r`
- line 488: `Foreground-only — Android may block Audio Everything Pro's audio when the app is in the background. If sound i`
- line 491: `Allowed by Android (android:play_audio). If sound is still silent, check the playback route or another audio p`
- line 494: `No explicit block reported; Android is applying its default audio-output policy, so this is not a confirmed al`
- line 497: `Status unavailable: Android returned an unrecognized PLAY_AUDIO mode (`
- line 503: `Status unavailable: Audio Everything Pro could not read Android's PLAY_AUDIO app-op.`
- line 513: `Status unavailable: Android did not provide AudioManager.`
- line 519: `Status unavailable: Android returned an invalid media-volume range.`
- line 526: `Current phone media volume: 0/`
- line 526: ` (0%). Android's STREAM_MUSIC volume is zero, so media output is silent. Audio Everything Pro only reports thi`
- line 531: `Current phone media volume: `
- line 531: `%). Zero STREAM_MUSIC volume would make media output silent. Audio Everything Pro does not change the volume.`
- line 536: `Status unavailable: Audio Everything Pro could not read the phone's STREAM_MUSIC volume.`
- line 634: `Audio Engine Hook Mode`
- line 649: `Dual (Auto)`
- line 649: `Global Mix`
- line 649: `Session Only`
- line 670: `Smart Auto-Gain (prevents volume jumps)`
- line 675: `Volume-Aware Auto-Loudness (richer low-vol sound)`
- line 680: `Center Stereo Image (single speaker / earbud)`
- line 685: `Smooth 250ms Gain Ramp (clickless preset switch)`
- line 688: `FabFilter-Style EQ Curve Overlay on Spectrum`
- line 692: `Multi-Color Neon Gradient Spectrum Bars`
- line 696: `Bass-Reactive Neon Glow on Deck Cards`
- line 700: `Bass-Reactive Pulse on Sticky Bottom Bar`
- line 704: `Subtle Haptic Feedback on Knobs & Sliders`
- line 707: `Start Engine Automatically on Phone Boot`
- line 710: `Keep Screen Awake in Car Mode`
- line 713: `Live Visualizer Backdrop in Car Mode`
- line 716: `Voice-Announce Preset Changes in Car Mode (TTS)`
- line 719: `Night-Dim Low-Glare Car Dash`
- line 727: `Visualizer Peak-Decay Speed`
- line 735: `Slow`
- line 735: `Medium`
- line 735: `Fast`
- line 754: `🫧 Floating 3D Crystal Orb Settings`
- line 761: `Floating Bubble Companion (over all apps)`
- line 775: `Auto-Show Floating Bubble on Bluetooth Connect`
- line 778: `Beat-Reactive Aura & Stardust Pulse`
- line 782: `Auto-Fade Orb to 45% Opacity When Idle`
- line 786: `Auto-Tuck Slim Edge Tab in Landscape Fullscreen`
- line 793: `Orb Size:`
- line 800: `Small`
- line 800: `Medium`
- line 800: `Large`
- line 818: `Double-Tap Orb Shortcut:`
- line 825: `Popup`
- line 825: `Next ⏭`
- line 825: `Toggle EQ`
- line 825: `🚗 Car`
- line 850: `Stardust Monogram inside Orb:  `
- line 854: `Change Letter`

## AudioToolsPanels.java (55)

- line 29: `35 Hz • Deep Sub-Bass`
- line 30: `70 Hz • Kick & Bass Punch`
- line 31: `160 Hz • Upper Bass / Warmth`
- line 32: `500 Hz • Lower Mid / Body`
- line 33: `2.0 kHz • Vocal Presence`
- line 34: `6.0 kHz • Treble Clarity`
- line 35: `14 kHz • Air & Sparkle`
- line 53: `Pink Noise`
- line 57: `  •  PLAYING`
- line 57: `  •  Ready`
- line 65: `Actual output: waiting for playback`
- line 71: `Actual output: `
- line 75: `Pink Noise  •  PLAYING`
- line 75: `Pink Noise  •  Stopped`
- line 81: `  •  PLAYING`
- line 81: `  •  Stopped`
- line 90: `Sine`
- line 90: `Sub Sweep`
- line 90: `Full Sweep`
- line 90: `Pink Noise`
- line 100: `Pink Noise  •  PLAYING`
- line 100: `Pink Noise`
- line 110: `Manual Frequency (20 Hz – 20 kHz):`
- line 128: `  •  PLAYING`
- line 142: `1 kHz`
- line 142: ` Hz`
- line 151: `  •  PLAYING`
- line 188: `Speaker Channel Check:`
- line 196: `LEFT ONLY`
- line 196: `BOTH (STEREO)`
- line 196: `RIGHT ONLY`
- line 219: `Pink Noise  •  Stopped`
- line 225: `  •  Stopped`
- line 230: `Audio output failed`
- line 478: `HH:mm`
- line 552: `MMM d • HH:mm`
- line 719: `■  STOP `
- line 719: ` Hz TONE`
- line 719: `▶  PLAY `
- line 719: ` Hz TONE`
- line 722: `▶  PLAY `
- line 722: ` Hz TONE`
- line 726: `▶  PLAY `
- line 726: ` Hz TONE`
- line 734: `▶  PLAY `
- line 734: ` Hz TONE`
- line 744: `■  STOP `
- line 744: ` Hz TONE`
- line 785: `Way Too Quiet  →  Boost +6 dB`
- line 786: `Slightly Quiet  →  Boost +3 dB`
- line 787: `Balanced / Clear  →  0 dB`
- line 788: `Slightly Loud  →  Cut -3 dB`
- line 789: `Too Harsh / Boomy  →  Cut -6 dB`
- line 823: `◀ Previous Band`
- line 833: `↺ Restart`

## AutoEqCatalog.java (49)

- line 67: ` #AutoEQ`
- line 81: `Samsung Galaxy Buds3 Pro`
- line 81: `Earbuds`
- line 81: `Harman target clarity + crisp air`
- line 84: `Samsung Galaxy Buds2 Pro`
- line 84: `Earbuds`
- line 84: `Tames 8k sibilance, tightens sub-bass`
- line 87: `Apple AirPods Pro 2`
- line 87: `Earbuds`
- line 87: `Adds deep sub extension & vocal sparkle`
- line 90: `Sony WH-1000XM5`
- line 90: `Headphones`
- line 90: `De-muds upper bass, opens treble stage`
- line 93: `Sony WH-1000XM4`
- line 93: `Headphones`
- line 93: `Cleans 125-250 Hz boom, lifts vocals`
- line 96: `Bose QuietComfort Ultra`
- line 96: `Headphones`
- line 96: `Balances warm mids & sparkling highs`
- line 99: `Sennheiser HD 650 / 6XX`
- line 99: `Headphones`
- line 99: `Sub-bass lift + upper-treble air`
- line 102: `Beats Studio Pro`
- line 102: `Headphones`
- line 102: `Neutralizes upper-bass bump, boosts air`
- line 105: `JBL Flip 6 / Charge 5`
- line 105: `Speakers`
- line 105: `Protects passive radiators, boosts punch`
- line 108: `JBL PartyBox / Boombox`
- line 108: `Speakers`
- line 108: `Clean chest-thump + stadium clarity`
- line 111: `Car Factory Door Speakers`
- line 111: `Car`
- line 111: `Cuts door rattle, boosts kick & road clarity`
- line 114: `Car Trunk 12\" Subwoofer`
- line 114: `Car`
- line 114: `Deep 30-55 Hz seismic slam + crisp highs`
- line 117: `Car Highway Cruiser`
- line 117: `Car`
- line 117: `Cuts through tire/wind roar with clean vocals`
- line 120: `Studio Reference Monitors`
- line 120: `Studio`
- line 120: `Ultra-flat mastering baseline with gentle limiter`
- line 123: `Phone Built-In Speakers`
- line 123: `Speakers`
- line 123: `High-pass protects tiny driver, boosts presence`
- line 157: `KOKER1:`
- line 166: `KOKER1:`
- line 177: `Shared Preset`

## EqStore.java (43)

- line 22: `Audio Everything Pro`
- line 24: `Kokerqualizer`
- line 308: `Custom`
- line 945: `Spotify`
- line 946: `YouTube Music`
- line 947: `YouTube`
- line 948: `Audible / Podcasts`
- line 949: `SoundCloud`
- line 1027: `-0.1dB Loud`
- line 1028: `-0.5dB Pro`
- line 1029: `-3.0dB Studio`
- line 1030: `-1.0dB Safe`
- line 1753: `Deep`
- line 1754: `Boomy`
- line 1755: `Tight`
- line 1761: `Studio`
- line 1762: `Club`
- line 1763: `Hall`
- line 1764: `Cabin`
- line 1765: `Off`
- line 1772: `Flat`
- line 1776: `Phone Speaker`
- line 1780: `Car Bass`
- line 1784: `Portable Speaker`
- line 1788: `Headphones`
- line 1792: `Deep Sub`
- line 1796: `EDM / Club`
- line 1800: `Hip-Hop`
- line 1804: `Rock / Metal`
- line 1808: `Vocal / Podcast`
- line 1812: `Late Night`
- line 1849: `Rock`
- line 1851: `Jazz`
- line 1852: `Classical`
- line 1853: `Electronic`
- line 1854: `Hip-Hop`
- line 1856: `Acoustic`
- line 1857: `Vocal`
- line 1858: `Podcast`
- line 1859: `Cinema`
- line 1860: `Bass Boost`
- line 1867: `Gothic`
- line 1880: `Pop`

## MainKnobRackController.java (33)

- line 95: `MASTERING RACK`
- line 101: `Loudness`
- line 116: `Center`
- line 127: `Auto-Gain`
- line 147: `SubCut`
- line 162: `Warmth`
- line 177: `XFeed`
- line 192: `🌙 Night`
- line 222: `Ceiling:`
- line 233: `-0.1 Loud`
- line 233: `-0.5 Pro`
- line 233: `-1.0 Safe`
- line 233: `-3.0 Studio`
- line 266: `Bass Style:`
- line 274: `Tight`
- line 274: `Deep`
- line 274: `Boomy`
- line 305: `Space:`
- line 313: `Off`
- line 313: `Studio`
- line 313: `Club`
- line 313: `Hall`
- line 313: `Cabin`
- line 341: `BASS BOOST`
- line 343: `PUNCH (3-BAND MBC)`
- line 343: `OFF`
- line 347: `LIMITER`
- line 347: `OFF`
- line 347: `HARD `
- line 347: `SOFT `
- line 349: `3D VIRTUALIZER`
- line 351: `L / R BALANCE`
- line 353: `CENTER`

## PresetPanels.java (32)

- line 39: `★ Favorites`
- line 39: `☆ All`
- line 49: `+ Save As`
- line 53: `↺ Factory`
- line 74: `Find`
- line 93: `Export JSON`
- line 95: `Import JSON`
- line 97: `⬇ Backup`
- line 113: `📋 Copy Code`
- line 122: `Audio Everything Pro Preset`
- line 127: `📥 Paste Code`
- line 172: `SUB`
- line 172: `ISO`
- line 172: ` • MBC `
- line 207: `★ Fav`
- line 207: `☆ Fav`
- line 212: `⚖ Slot B`
- line 212: `⚖ Set B`
- line 219: `🚗 Pinned`
- line 219: `🚗 Pin Car`
- line 224: `🏷 Tag/Note`
- line 225: `🎨 Color`
- line 226: `Duplicate`
- line 227: ` Copy`
- line 234: `Rename`
- line 235: `Share`
- line 241: `Audio Everything Pro: `
- line 244: `Audio Everything Pro Preset (`
- line 245: `Share Preset`
- line 251: `Delete`
- line 363: `Search`
- line 405: `+ Apply`

## MainEqDeckController.java (31)

- line 75: `10-Band`
- line 82: `ISO`
- line 93: `Sliders`
- line 98: `Brush`
- line 115: `∿ Smooth`
- line 126: `⚖ Tilt`
- line 131: `✨ Morph`
- line 137: `🧘 Zen`
- line 142: `🛣 HWY`
- line 148: `Free`
- line 154: `Flat`
- line 254: `±18 dB  •  Double-tap to zero  •  Long-press any band for 0.1 dB fine tune`
- line 274: `15B Pro`
- line 275: `10-Band`
- line 275: `5-Band`
- line 280: `Car Sub`
- line 280: `ISO`
- line 283: `Curve`
- line 283: `Sliders`
- line 286: `Brush ON`
- line 286: `Brush`
- line 294: `⚖ Tilt ON`
- line 294: `⚖ Tilt`
- line 297: `✨ Morph ON`
- line 297: `✨ Morph`
- line 300: `🧘 Zen ON`
- line 300: `🧘 Zen`
- line 303: `🛣 HWY ON`
- line 303: `🛣 HWY`
- line 306: `🔒 Locked`
- line 306: `🔓 Free`

## MainNavigationController.java (26)

- line 127: `Preset Library`
- line 130: `Auto-EQ Profiles`
- line 133: `Device Automation`
- line 136: `Sound Test Suite`
- line 139: `Audio Health Check`
- line 146: `Speaker Calibration`
- line 149: `Mic Measurement`
- line 152: `Settings`
- line 176: `◀ Back to Deck`
- line 222: `AUDIO EVERYTHING PRO`
- line 232: ` • 15B Pro DSP + Auto-EQ + Morph`
- line 238: `🎛  Main Equalizer Deck`
- line 242: `🫧  Toggle Floating 3D Orb`
- line 244: `✨  Toggle 2D Sound Morph Pad`
- line 249: `🎧  Auto-EQ Headphone & Speaker Library`
- line 250: `🎯  Speaker Calibration Wizard`
- line 251: `🎚  Mic Measurement Assistant`
- line 254: `⏰  Sleep Timer (Fade & Exit)`
- line 255: `⭐  Preset Library, Tags & Share Codes`
- line 256: `📡  Bluetooth, Wired & Per-App Profiles`
- line 257: `🔊  Sound & Sub Test Suite`
- line 258: `🚗  Launch Car Mode Dash`
- line 262: `🩺  Audio Health Check`
- line 263: `⚙  Settings`
- line 265: `📄  Licenses and credits`
- line 268: `⏻  Stop All Music & Exit App`

## EqEngine.java (23)

- line 69: `Initializing...`
- line 276: `Speaker`
- line 282: `BT: `
- line 282: `Bluetooth`
- line 287: `USB-C Audio`
- line 288: `Wired Headphones`
- line 291: `Phone Speaker`
- line 349: `EQ Off`
- line 355: `Waiting for Audio Session`
- line 473: ` with status `
- line 585: `EQ Off`
- line 593: `Waiting for Audio Session`
- line 595: `Audio Engine Unavailable`
- line 605: `A/B Flat Compare`
- line 725: `Audio profile could not be applied`
- line 750: `Audio profile could not be applied`
- line 818: `Global`
- line 820: `+MBC`
- line 820: `EQ`
- line 821: ` • SLOT B`
- line 821: ` • HWY`
- line 821: ` • CENTER`
- line 829: ` • Blocked by another audio app`

## BubblePopupController.java (19)

- line 118: `Deck`
- line 132: `🚗 Car`
- line 217: `● ON`
- line 233: `🛣 HWY`
- line 250: `Bass Boost`
- line 266: `Punch (3-Band MBC)`
- line 282: `Preamp`
- line 299: `Media Volume`
- line 334: `⏮ Prev`
- line 340: `⏯ Play`
- line 346: `Next ⏭`
- line 419: `● EQ ON`
- line 419: `○ EQ OFF`
- line 422: `A/B FLAT`
- line 425: `🛣 HWY ON`
- line 425: `🛣 HWY`
- line 516: `♪  Ready — Media Controls`
- line 518: `⏸ Pause`
- line 518: `▶ Play`

## ProWidgets.java (16)

- line 95: `AUDIO EVERYTHING`
- line 99: `AUDIO EVERYTHING`
- line 104: `AUDIO EVERYTHING`
- line 105: `PRO`
- line 107: `PRO`
- line 129: `AUDIO EVERYTHING PRO`
- line 168: `Audio Everything Pro`
- line 283: `VOLUME`
- line 283: `EQUALIZER`
- line 283: `PRESETS`
- line 283: `PLAYER`
- line 401: `Tabs, `
- line 401: ` selected`
- line 596: `, favorite`
- line 596: `, active`
- line 818: `, active`

## EqSliderBankView.java (13)

- line 30: `31 Hz`
- line 30: `62 Hz`
- line 30: `125 Hz`
- line 30: `250 Hz`
- line 30: `500 Hz`
- line 31: `1 kHz`
- line 31: `2 kHz`
- line 31: `4 kHz`
- line 31: `8 kHz`
- line 31: `16 kHz`
- line 67: `Ten band equalizer`
- line 153: `125 Hz`
- line 234: `Equalizer: `

## SoundTestEngine.java (10)

- line 93: `KokerSoundTest`
- line 247: `Audio output failed: `
- line 283: `No routed device reported`
- line 287: `Phone speaker`
- line 288: `Phone earpiece`
- line 292: `Bluetooth device`
- line 292: `Bluetooth: `
- line 294: `Wired headphones`
- line 296: `USB audio`
- line 297: `Audio device type `

## ProTheme.java (10)

- line 44: `Red`
- line 44: `Orange`
- line 44: `Yellow`
- line 44: `Green`
- line 44: `Cyan`
- line 45: `Sky Blue`
- line 45: `Blue`
- line 45: `Violet`
- line 45: `Magenta`
- line 45: `Ice Blue`

## EqService.java (9)

- line 510: `Bluetooth Device`
- line 512: `Bluetooth Device`
- line 662: `Flat`
- line 678: `Audio Everything Pro • `
- line 679: `Bypassed — Tap to resume`
- line 683: `◀ Preset`
- line 684: `Bypass`
- line 684: `Enable`
- line 685: `Preset ▶`

## RadioDirectory.java (9)

- line 58: `AudioEverythingPro/`
- line 58: ` (Android)`
- line 106: `UTF-8`
- line 130: `&hidebroken=true&order=votes&reverse=true&limit=`
- line 136: `UTF-8`
- line 216: `UTF-8`
- line 301: `/json/stations/search?name=`
- line 301: `UTF-8`
- line 302: `&order=votes&reverse=true&limit=50`

## EqDeckView.java (8)

- line 215: `Equalizer deck`
- line 215: `Equalizer deck, engine off`
- line 228: `Equalizer deck, `
- line 228: ` bands, `
- line 230: `Equalizer deck, `
- line 230: ` bands, engine off`
- line 376: `Band`
- line 386: `, adjustable`

## MainBottomBarController.java (7)

- line 54: `● ON`
- line 77: `PRESETS`
- line 83: `🚗 CAR`
- line 110: `● POWER ON`
- line 110: `○ POWER OFF`
- line 120: `FLAT`
- line 123: `SLOT B`

## CrashLog.java (7)

- line 70: `Audio Everything Pro `
- line 70: ` (code `
- line 71: `Time: `
- line 72: `Phone: `
- line 72: `, Android `
- line 73: ` (SDK `
- line 74: `Thread: `

## SoundMorphPadView.java (6)

- line 68: `Sound morph pad: `
- line 68: `, locked`
- line 117: `CRYSTAL VOCAL`
- line 119: `DEEP SUB`
- line 123: `WARM`
- line 127: `PUNCHY`

## MainVisualizerController.java (6)

- line 40: `Bars`
- line 40: `Wave`
- line 40: `VU`
- line 40: `Mirror`
- line 82: `SPECTRUM`
- line 89: `Enable Live Viz`

## HueSliderView.java (6)

- line 214: `Accent saturation `
- line 214: ` percent`
- line 215: `Accent brightness `
- line 215: ` percent`
- line 216: `Accent hue `
- line 216: ` degrees`

## BubbleOrbView.java (5)

- line 114: `Audio Everything Pro floating control. `
- line 115: `Equalizer on. `
- line 115: `Equalizer off. `
- line 116: `Panel open. `
- line 117: `Double-tap to open the equalizer.`

## AlbumArtMatch.java (4)

- line 40: `<unknown>`
- line 46: ` AND artist:`
- line 47: ` AND primarytype:single`
- line 48: `UTF-8`

## PlayerLibrary.java (4)

- line 63: ` COLLATE NOCASE ASC`
- line 88: `<unknown>`
- line 105: `Music`
- line 140: `Picked files`

## PodcastDirectory.java (4)

- line 37: `AudioEverythingPro`
- line 70: `The Best of Coast to Coast AM`
- line 70: `iHeartPodcasts and Coast to Coast AM`
- line 125: `SHA-1`

## SleepTimerManager.java (3)

- line 38: `⏰ Sleep`
- line 207: `⏰ Track End`
- line 211: `⏰ Sleep`

## MainHeaderController.java (3)

- line 69: `AUDIO EVERYTHING PRO`
- line 95: `● DSP+MBC`
- line 135: `🫧 ON`

## EqTileService.java (3)

- line 41: `Audio Everything Pro`
- line 43: `Active`
- line 43: `Off`

## ButterchurnDialog.java (3)

- line 82: `window.setRunning && window.setRunning(`
- line 136: `window.setPreset && window.setPreset(`
- line 146: `window.audioFrame && window.audioFrame('`

## ProPlayerViews.java (3)

- line 880: `Player sections, `
- line 880: ` selected`
- line 1435: `Scroll`

## EqCurveGraphView.java (3)

- line 24: `16 kHz`
- line 60: `EQ curve`
- line 107: ` dB`

## OnlineCoverArt.java (3)

- line 33: `AudioEverythingPro/1.0`
- line 38: `AudioEverythingPro/`
- line 98: `Location`

## PodcastCoverStore.java (2)

- line 113: `SHA-256`
- line 113: `UTF-8`

## PodcastDownloads.java (2)

- line 145: `Location`
- line 245: `SHA-256`

## RotaryKnobView.java (2)

- line 29: `KNOB`
- line 104: `, locked`

## MainBackupController.java (2)

- line 45: `Audio Everything Pro presets `
- line 64: `Export Audio Everything Pro Backup`

## CarModeActivity.java (2)

- line 325: `HH:mm`
- line 334: ` km/h`

## PlayerQueue.java (2)

- line 314: ` kHz`
- line 321: ` kbps`

## MicMeasurementSession.java (2)

- line 276: `pink-noise AudioTrack.write returned `
- line 276: ` of `

## DrawerPanels.java (2)

- line 221: `■  STOP TEST TONE`
- line 221: `▶  START TEST TONE`

## CrashReportActivity.java (1)

- line 77: `Audio Everything Pro crash`

## KokerLog.java (1)

- line 70: `unknown failure`

## PodcastArtwork.java (1)

- line 100: `Location`

## MainMorphPadController.java (1)

- line 59: `✨ 2D X/Y SOUND MORPH PAD  (double-tap to center)`

## BluetoothAndBootReceiver.java (1)

- line 116: `Tap to turn the equalizer on`

## BalanceSliderView.java (1)

- line 53: `Balance`

## PodcastFeed.java (1)

- line 53: `Location`

## PodcastsPage.java (1)

- line 805: `episode\n`

## BubbleOverlayManager.java (1)

- line 378: `✕  Drop to Hide Bubble`

## TempoDetector.java (1)

- line 181: ` BPM`

## VisualizerView.java (1)

- line 397: `CLIP`

## VolumeKnobView.java (1)

- line 63: `Volume`

## LoudspeakerEngine.java (1)

- line 67: `Loudspeaker`

## MainPresetBarController.java (1)

- line 120: `+ Save As`

## AnalogVuView.java (1)

- line 157: `VU`
