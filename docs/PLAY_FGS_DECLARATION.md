# Play Console: foreground service declaration

Written 2026-12-14 for beta.32 and later. Paste these into Play Console > App content > Foreground service permissions. The declaration, the video and the submit are the owner's.

Google's form (checked 2026-12-14, [Understanding foreground service and full-screen intent requirements](https://support.google.com/googleplay/android-developer/answer/13392821)) asks, for each foreground service type:
- a description of the app feature that uses it,
- the user impact if the system defers it (does not start it right away),
- a link to a video showing the steps a user takes in the app to start the feature,
- a use case picked from Google's list, or typed in if it isn't listed.

The app declares two types (AndroidManifest.xml): `specialUse` for `EqService` and `mediaPlayback` for the built-in player (`PlayerService`).

## 1. specialUse: the equalizer (EqService)

**Use case:** not on Google's list; type it in:
System-wide equalizer that keeps the user's sound settings applied to other apps' audio while this app is in the background.

**App functionality:**
Audio Everything Pro is an equalizer. When the user turns the equalizer on, a foreground service keeps the user's EQ, bass and volume settings attached to the phone's audio output, so music, podcasts and videos playing in other apps (for example a streaming music app) are shaped by those settings. The service plays no audio itself. Its ongoing notification shows that the equalizer is active and has an on/off (bypass) control and previous/next preset controls, so the user can switch the equalizer off at any time.

**User impact:**
If the system defers or stops the service, the user's equalizer settings stop applying the moment they leave the app: audio from their music or video app suddenly changes back to the unequalized sound (bass boost, volume boost and their saved preset are lost) until they open the app again. A delayed start means the first part of whatever they are listening to plays with the wrong sound.

**Video (record on beta.32):**
1. Open Audio Everything Pro and turn the equalizer on.
2. Pick a preset (for example Bass boost).
3. Start music in another app, then go to the home screen.
4. Show the music still shaped by the preset, then pull down the notification shade and show the Audio Everything Pro notification and its on/off control.
5. Turn the equalizer off from the notification and show the sound change back.

## 2. mediaPlayback: the built-in player (PlayerService)

**Use case:** pick "Media playback" (continue audio or video playback from the background, including streaming).

**App functionality:**
The app has a built-in player for the user's own music files, internet radio stations and podcast episodes. Playback starts only when the user presses Play on a song, station or episode. The foreground service keeps that playback going when the user leaves the app or turns the screen off, with a media notification and lock-screen controls (play, pause, next, stop).

**User impact:**
If the system defers or stops the service, the song, radio station or podcast the user started stops playing as soon as they switch apps or lock the screen, and a delayed start means a gap of silence before playback resumes.

**Video (record on beta.32):**
1. Open the Player tab and press Play on a song (or a radio station or podcast episode).
2. Go to the home screen and lock the phone; show the audio still playing.
3. Show the lock-screen or notification controls pausing and resuming it.

Google's page asks for a video for each type; it doesn't say whether one recording may cover both. Two short clips, one per section above, is the safe route. The video has to be reachable by link (for example unlisted on YouTube).
