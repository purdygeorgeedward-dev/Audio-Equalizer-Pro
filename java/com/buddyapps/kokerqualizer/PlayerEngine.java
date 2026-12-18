package com.buddyapps.kokerqualizer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The music player's playback (2026-12-07), built only on Android's own MediaPlayer and
 * MediaSession. Its audio session is handed to {@link EqEngine}, so the equalizer shapes what
 * it plays. One instance for the app; every method runs on the main thread.
 */
final class PlayerEngine {

    static final int IDLE = 0;
    static final int PREPARING = 1;
    static final int PLAYING = 2;
    static final int PAUSED = 3;
    static final int ERROR = 4;

    interface Listener { void onPlayerChanged(); }

    private static PlayerEngine instance;

    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final PlayerStore store;
    private final PlayerQueue queue = new PlayerQueue();
    private final List<Listener> listeners = new ArrayList<>();
    private final AudioManager am;

    private MediaPlayer mp;
    /** The station playing, if radio is on; the music queue is left as it was. */
    private PlayerQueue.Track station;
    private PlayerQueue.Track episode;
    private List<PlayerQueue.Track> stationList;
    private List<PlayerQueue.Track> episodeQueue;
    private int episodeIndex = -1;
    private int stationIndex;
    /**
     * 2026-12-13: songs started from the Folders view play through that folder, in the order shown,
     * without touching the playlist (owner: "I ended up with a random track instead if the next one in
     * the list in folder view." / "It just jumped to another folder for no reason"). Null otherwise.
     * Shuffle and repeat follow the playlist's settings.
     */
    private PlayerQueue folderQueue;
    private int sessionId;
    private int reverbId;  // 2026-12-11: EqEngine's Acoustic Space reverb (aux effect on session 0)
    private int state = IDLE;
    private String error;
    private boolean prepared;
    private long pendingSeekMs = -1;
    private int loadGen;
    private Bitmap art;
    private static final int SHOW_THUMB = 1, SHOW_FULL = 2, EPISODE_THUMB = 3, EPISODE_FULL = 4;
    private int podcastArtPriority;
    private String artFor;
    private int coverStatus;
    private volatile int artworkGeneration;
    private final ExecutorService coverIo = Executors.newSingleThreadExecutor();
    private final OnlineCoverArt coverCatalog = new OnlineCoverArt();
    private String formatLine = "";
    private MediaSession session;
    private AudioFocusRequest focusRequest;
    private boolean resumeOnFocus;
    private boolean noisyRegistered;
    private boolean playWhenReady;
    private boolean takeOverWhenReady;
    private boolean externalHandoff;
    private final ExecutorService radioMetadataIo = Executors.newSingleThreadExecutor();
    private String radioMetadataUrl;
    private RadioNowPlaying radioMetadata;
    private boolean radioMetadataVisible, radioMetadataInFlight, radioMetadataUnsupported;
    private long nextRadioProbe;
    private static final long RADIO_PROBE_INTERVAL_MS = 45000L;
    private final Runnable radioMetadataTick = this::pollRadioMetadata;

    private final Runnable podcastCheckpoint = new Runnable() {
        @Override public void run() {
            if (episode == null || state != PLAYING) return;
            savePosition();
            main.postDelayed(this, 15000);
        }
    };

    private final BroadcastReceiver noisy = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(i.getAction()) && store.pauseOnUnplug) pause();
        }
    };

    private final AudioManager.OnAudioFocusChangeListener focusListener = change -> {
        if (change == AudioManager.AUDIOFOCUS_LOSS) {
            resumeOnFocus = false;
            pause();
        } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            boolean was = state == PLAYING;
            pause();
            resumeOnFocus = was;
        } else if (change == AudioManager.AUDIOFOCUS_GAIN) {
            if (resumeOnFocus) { resumeOnFocus = false; play(false); }
        }
    };

    static synchronized PlayerEngine get(Context ctx) {
        if (instance == null) instance = new PlayerEngine(ctx.getApplicationContext());
        return instance;
    }

    /** The instance if one exists, without creating it (for shutdown paths). */
    static synchronized PlayerEngine peek() { return instance; }

    private PlayerEngine(Context app) {
        this.app = app;
        this.store = PlayerStore.get(app);
        // 2026-12-12: real app version in the cover lookup's User-Agent.
        try { OnlineCoverArt.useVersion(app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionName); }
        catch (Throwable ignored) { /* keeps 1.0 */ }
        am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        queue.setAll(store.loadPlaylist(), store.lastIndex);
        queue.setShuffle(store.shuffle);
        queue.setRepeat(store.repeat);
        if (store.resume && queue.current() != null) pendingSeekMs = store.lastPositionMs;
        loadArtAndFormat();
    }

    // ---------------------------------------------------------------------------------------------
    // Listeners
    // ---------------------------------------------------------------------------------------------

    void addListener(Listener l) { if (!listeners.contains(l)) listeners.add(l); }

    void removeListener(Listener l) { listeners.remove(l); }

    private void changed() {
        scheduleRadioMetadata();
        updateSession();
        for (Listener l : new ArrayList<>(listeners)) {
            try { l.onPlayerChanged(); } catch (Throwable ignored) {}
        }
    }

    RadioNowPlaying radioMetadata() { return radioMetadata; }

    void setRadioMetadataVisible(boolean visible) {
        if (visible == radioMetadataVisible) return;
        radioMetadataVisible = visible;
        scheduleRadioMetadata();
    }

    private boolean wantsRadioMetadata() {
        return radioMetadataVisible && state == PLAYING && station != null && radioMetadataUrl != null
                && !radioMetadataUnsupported && !radioMetadataInFlight;
    }

    private void scheduleRadioMetadata() {
        main.removeCallbacks(radioMetadataTick);
        if (wantsRadioMetadata()) {
            main.postDelayed(radioMetadataTick, Math.max(0L, nextRadioProbe - android.os.SystemClock.uptimeMillis()));
        }
    }

    private void pollRadioMetadata() {
        if (!wantsRadioMetadata()) return;
        final String url = radioMetadataUrl;
        final String agent = RadioDirectory.userAgent(app);
        final int generation = loadGen;
        radioMetadataInFlight = true;
        nextRadioProbe = android.os.SystemClock.uptimeMillis() + RADIO_PROBE_INTERVAL_MS;
        radioMetadataIo.execute(() -> {
            RadioNowPlaying.Probe result;
            try { result = RadioNowPlaying.fetch(url, agent); }
            catch (java.io.IOException | RuntimeException e) { result = null; }
            final RadioNowPlaying.Probe probe = result;
            main.post(() -> {
                radioMetadataInFlight = false;
                if (generation == loadGen && state == PLAYING && probe != null) {
                    radioMetadataUnsupported = !probe.supported;
                    RadioNowPlaying old = radioMetadata;
                    if (probe.metadata != null) {
                        radioMetadata = probe.metadata;
                        if (old == null || !old.artist.equals(radioMetadata.artist)
                                || !old.title.equals(radioMetadata.title)) changed();
                    }
                }
                scheduleRadioMetadata();
            });
        });
    }

    // ---------------------------------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------------------------------

    PlayerQueue queue() { return queue; }

    PlayerStore store() { return store; }

    int state() { return state; }

    boolean isPlaying() { return state == PLAYING; }

    boolean hasTrack() { return current() != null; }

    // 2026-12-13: folder playback added. Old:
    // PlayerQueue.Track current() { return episode != null ? episode : station != null ? station : queue.current(); }
    PlayerQueue.Track current() {
        return episode != null ? episode : station != null ? station
                : folderQueue != null ? folderQueue.current() : queue.current();
    }

    /** True while songs from a folder are playing (not the playlist). */
    boolean onFolder() { return folderQueue != null && station == null && episode == null; }

    String error() { return error; }

    Bitmap art() { return art; }

    /** 2026-12-11: the podcast page saved a newer cover; show it if that show is playing. */
    void podcastCoverSaved(String feed) {
        PlayerQueue.Track t = current();
        if (t == null || t.podcastId.isEmpty() || !PodcastDownloads.feedOf(t.podcastId).equals(feed)) return;
        if (podcastArtPriority >= EPISODE_THUMB) return;
        artFor = null;
        loadArtAndFormat();
    }

    void podcastEpisodeArtSaved(String address, Bitmap image) {
        PlayerQueue.Track t = current();
        if (t != null && !t.podcastId.isEmpty() && address.equals(t.art)) {
            setPodcastArt(image, EPISODE_THUMB);
        }
    }

    String formatLine() { return formatLine; }

    int audioSessionId() { return sessionId; }

    long positionMs() {
        if (mp != null && prepared) {
            try { return mp.getCurrentPosition(); } catch (Throwable ignored) {}
        }
        return pendingSeekMs > 0 ? pendingSeekMs : 0;
    }

    /** Length of the current track, or -1 for live radio. */
    long durationMs() {
        PlayerQueue.Track t = current();
        if (t == null) return 0;
        if (t.radio) return -1;
        if (mp != null && prepared) {
            try {
                int d = mp.getDuration();
                if (d > 0) return d;
            } catch (Throwable ignored) {}
        }
        return t.durationMs;
    }

    // ---------------------------------------------------------------------------------------------
    // Playlist edits
    // ---------------------------------------------------------------------------------------------

    void setPlaylist(List<PlayerQueue.Track> list, int playIndex, boolean start) {
        boolean wasPlayingMusic = station == null && episode == null && folderQueue == null && state != IDLE;
        queue.setAll(list, playIndex);
        persistPlaylist();
        if (start && queue.current() != null) playIndex(queue.currentIndex());
        else {
            if (wasPlayingMusic) { release(); state = IDLE; onStopped(true); }
            loadArtAndFormat();
            changed();
        }
    }

    int addTracks(List<PlayerQueue.Track> list) {
        boolean empty = queue.size() == 0;
        int n = queue.addAll(list);
        persistPlaylist();
        if (empty && station == null && episode == null && folderQueue == null && queue.current() != null) loadArtAndFormat();
        changed();
        return n;
    }

    void removeAt(int i) {
        boolean wasCurrent = station == null && episode == null && folderQueue == null && i == queue.currentIndex();
        queue.remove(i);
        persistPlaylist();
        if (wasCurrent) {
            boolean go = state == PLAYING;
            release();
            state = IDLE;
            if (go && queue.current() != null) { playIndex(queue.currentIndex()); return; }
            loadArtAndFormat();
        }
        changed();
    }

    void clearPlaylist() {
        if (station == null && episode == null && folderQueue == null) stop();
        queue.clear();
        persistPlaylist();
        loadArtAndFormat();
        changed();
    }

    int playNext(int i) {
        int index = queue.moveToNext(i);
        persistPlaylist();
        changed();
        return index;
    }

    boolean moveTrack(int from, int to) {
        if (!queue.swapAdjacent(from, to)) return false;
        store.sortKey = PlayerQueue.SORT_NONE;
        store.sortDesc = false;
        persistPlaylist();
        changed();
        return true;
    }

    void sort(int key, boolean desc) {
        queue.sort(key, desc);
        store.sortKey = key;
        store.sortDesc = desc;
        persistPlaylist();
        changed();
    }

    void setShuffle(boolean on) {
        queue.setShuffle(on);
        if (folderQueue != null) folderQueue.setShuffle(on);
        store.shuffle = on;
        store.saveSettings();
        changed();
    }

    int cycleRepeat() {
        int r = queue.cycleRepeat();
        if (folderQueue != null) folderQueue.setRepeat(r);
        store.repeat = r;
        store.saveSettings();
        changed();
        return r;
    }

    void setVolume(float v) {
        store.volume = Math.max(0f, Math.min(1f, v));
        if (mp != null) {
            try { mp.setVolume(store.volume, store.volume); } catch (Throwable ignored) {}
        }
    }

    void saveVolume() { store.saveSettings(); }

    private void persistPlaylist() {
        store.savePlaylist(queue.items());
        store.lastIndex = queue.currentIndex();
        store.saveSettings();
    }

    // ---------------------------------------------------------------------------------------------
    // Transport
    // ---------------------------------------------------------------------------------------------

    void playIndex(int i) { playIndex(i, true); }

    private void playIndex(int i, boolean takeOver) {
        if (queue.get(i) == null) return;
        leavePodcast();
        station = null;
        stationList = null;
        folderQueue = null;
        queue.setCurrent(i);
        store.lastIndex = i;
        store.lastPositionMs = 0;
        store.saveSettings();
        pendingSeekMs = -1;
        start(true, takeOver);
    }

    /**
     * Plays one station from {@code stations} without touching the music playlist. Next and
     * Previous then move through that station list.
     */
    /**
     * 2026-12-13: plays {@code tracks[index]} from a folder; Next, Previous and the end of a song then
     * move through that folder only. The playlist is left as it was, with nothing marked as playing.
     */
    void playFolder(List<PlayerQueue.Track> tracks, int index) {
        if (tracks == null || index < 0 || index >= tracks.size()) return;
        leavePodcast();
        station = null;
        stationList = null;
        List<PlayerQueue.Track> copy = new ArrayList<>();
        for (PlayerQueue.Track t : tracks) copy.add(t.copy());
        PlayerQueue fq = new PlayerQueue();
        fq.setRepeat(queue.repeat());
        fq.setAll(copy, index);
        fq.setShuffle(queue.shuffle());
        folderQueue = fq;
        queue.setCurrent(-1);
        store.lastIndex = -1;
        store.lastPositionMs = 0;
        store.saveSettings();
        pendingSeekMs = -1;
        start(true);
    }

    private void playFolderIndex(int i, boolean takeOver) {
        if (folderQueue == null || folderQueue.get(i) == null) return;
        folderQueue.setCurrent(i);
        pendingSeekMs = -1;
        start(true, takeOver);
    }

    void playStation(List<PlayerQueue.Track> stations, int index) {
        if (stations == null || index < 0 || index >= stations.size()) return;
        leavePodcast();
        folderQueue = null;
        stationList = new ArrayList<>();
        for (PlayerQueue.Track t : stations) stationList.add(t.copy());
        stationIndex = index;
        station = stationList.get(index);
        pendingSeekMs = -1;
        start(true);
    }

    boolean onPodcast() { return episode != null; }

    // 2026-12-11: podcast playback speed, through the platform's own MediaPlayer.setPlaybackParams
    // (time-stretch with pitch kept). The EQ sits on the player's audio session, which speed doesn't change.
    static final float[] PODCAST_SPEEDS = {0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f};

    static float snapPodcastSpeed(float speed) {
        float best = 1f;
        for (float s : PODCAST_SPEEDS) if (Math.abs(s - speed) < Math.abs(best - speed)) best = s;
        return best;
    }

    float podcastSpeed() { return store.podcastSpeed; }

    void setPodcastSpeed(float speed) {
        store.podcastSpeed = snapPodcastSpeed(speed);
        store.saveSettings();
        applySpeed();
        changed();
    }

    private float playSpeed() { return episode != null ? store.podcastSpeed : 1f; }

    /** Only while playing: on a prepared player a non-zero speed also starts playback. */
    private void applySpeed() {
        if (mp == null || !prepared || state != PLAYING || episode == null) return;
        try { mp.setPlaybackParams(mp.getPlaybackParams().setSpeed(store.podcastSpeed)); }
        catch (Throwable ignored) { /* Speed not supported for this stream: keep normal speed. */ }
    }

    void playEpisode(PlayerQueue.Track track, List<PlayerQueue.Track> visibleEpisodes) {
        // Use the episode order from the list or grid that launched playback.
        List<PlayerQueue.Track> snapshot = new ArrayList<>(visibleEpisodes);
        int index = snapshot.indexOf(track);
        if (index < 0) {
            snapshot.clear();
            snapshot.add(track);
            index = 0;
        }
        playQueuedEpisode(snapshot, index);
    }

    private void playQueuedEpisode(List<PlayerQueue.Track> episodes, int index) {
        PlayerQueue.Track track = episodes.get(index);
        if (episode != null && episode.podcastId.equals(track.podcastId) && state != ERROR && state != IDLE) {
            episodeQueue = episodes;
            episodeIndex = index;
            play();
            return;
        }
        leavePodcast();
        episodeQueue = episodes;
        episodeIndex = index;
        station = null;
        stationList = null;
        episode = track.copy();
        pendingSeekMs = store.podcastPosition(episode.podcastId);
        start(true);
    }

    boolean canStepEpisode(int direction) {
        int target = episodeIndex + direction;
        return episode != null && episodeQueue != null && target >= 0 && target < episodeQueue.size();
    }

    private void stepEpisode(int direction) {
        if (canStepEpisode(direction)) playQueuedEpisode(episodeQueue, episodeIndex + direction);
    }

    private void leavePodcast() {
        if (episode == null) return;
        savePosition();
        episode = null;
        episodeQueue = null;
        episodeIndex = -1;
    }

    /** Leaves radio and goes back to the music playlist, without playing. */
    void leaveRadio() {
        if (station == null) return;
        release();
        state = IDLE;
        station = null;
        stationList = null;
        onStopped(true);
        loadArtAndFormat();
        changed();
    }

    boolean onRadio() { return station != null; }

        void togglePlay() {
        if (state == PLAYING) pause();
        else play();
    }

    void play() { play(true); }

    private void play(boolean takeOver) {
        if (current() == null) {
            if (queue.size() > 0) playIndex(0, takeOver);
            return;
        }
        if (mp != null && prepared && state != ERROR) {
            if (!requestFocus()) return;
            try { mp.start(); } catch (Throwable t) { fail(t); return; }
            state = PLAYING;
            applySpeed();  // 2026-12-11
            if (takeOver) KokerMediaListenerService.pausePlayingExternalMedia(app);
            onStarted();
            changed();
        } else if (state != PREPARING) {
            start(true, takeOver);
        } else {
            playWhenReady = true;
            takeOverWhenReady |= takeOver;
        }
    }

    /**
     * 2026-12-14: while another app is shown (Web), a paused or stopped built-in player lets go of its
     * audio session. Until then the equalizer and the spectrum stayed tied to that silent session, so
     * neither reached the other app ("Spectrum analyzer does nothing." "With web."). The track and its
     * place are kept; Play opens it again where it was.
     */
    void releaseForExternal() {
        if (mp == null || state == PLAYING || state == PREPARING) return;
        PlayerQueue.Track t = current();
        long pos = positionMs();
        if (episode != null) savePosition();
        release();
        state = IDLE;
        if (t != null && !t.radio && pos > 0) {
            pendingSeekMs = pos;
            store.lastPositionMs = pos;
        }
        changed();
    }

    void onExternalPlaybackStarted() {
        externalHandoff = true;
        boolean playing = state == PLAYING || (state == PREPARING && playWhenReady);
        if (playing || resumeOnFocus) {
            resumeOnFocus = false;
            abandonFocus();
        }
        if (playing) pause();
        else changed();
    }

    boolean consumeExternalHandoff() {
        boolean handoff = externalHandoff;
        externalHandoff = false;
        return handoff;
    }

    void pause() {
        resumeOnFocus = false;
        playWhenReady = false;
        if (state == PLAYING && mp != null) {
            try { mp.pause(); } catch (Throwable ignored) {}
            if (onRadio()) {
                // Live radio has nothing to resume into; release the stream.
                release();
                state = IDLE;
            } else {
                state = PAUSED;
            }
            savePosition();
            onStopped(false);
            changed();
        } else if (state == PREPARING) {
            release();
            state = IDLE;
            onStopped(false);
            changed();
        }
    }

    void stop() {
        resumeOnFocus = false;
        playWhenReady = false;
        if (mp == null && state == IDLE) return;
        if (episode != null) savePosition();
        release();
        state = IDLE;
        if (episode != null) {
            pendingSeekMs = store.podcastPosition(episode.podcastId);
            onStopped(true);
            changed();
            return;
        }
        store.lastPositionMs = 0;
        pendingSeekMs = -1;
        store.saveSettings();
        onStopped(true);
        changed();
    }

    void next() {
        if (episode != null) { stepEpisode(1); return; }
        if (station != null) { stepStation(1); return; }
        if (folderQueue != null) {
            int f = folderQueue.next();
            if (f < 0) { stop(); return; }
            playFolderIndex(f, true);
            return;
        }
        int n = queue.next();
        if (n < 0) { stop(); return; }
        playIndex(n);
    }

    void previous() {
        if (episode != null) { stepEpisode(-1); return; }
        // Past 3 seconds in, Previous restarts the track, like most players.
        if (station != null) { stepStation(-1); return; }
        if (positionMs() > 3000) { seekTo(0); return; }
        if (folderQueue != null) {
            int f = folderQueue.previous();
            if (f >= 0) playFolderIndex(f, true);
            return;
        }
        int p = queue.previous();
        if (p >= 0) playIndex(p);
    }

    private void stepStation(int dir) {
        if (stationList == null || stationList.isEmpty()) return;
        stationIndex = (stationIndex + dir + stationList.size()) % stationList.size();
        station = stationList.get(stationIndex);
        start(true);
    }

    void seekTo(long ms) {
        if (onRadio()) return;
        if (mp != null && prepared) {
            try { mp.seekTo((int) Math.max(0, ms)); } catch (Throwable ignored) {}
        } else {
            pendingSeekMs = Math.max(0, ms);
        }
        if (episode != null) store.savePodcastPosition(episode.podcastId, ms);
        else if (folderQueue == null) store.lastPositionMs = ms;
        changed();
    }

    void savePosition() {
        if (episode != null) {
            if (prepared) store.savePodcastPosition(episode.podcastId, positionMs());
            return;
        }
        if (onRadio()) return;
        if (folderQueue != null) return;  // 2026-12-13: folder songs are not resumed at launch
        store.lastPositionMs = positionMs();
        store.lastIndex = queue.currentIndex();
        store.saveSettings();
    }

    // ---------------------------------------------------------------------------------------------
    // MediaPlayer
    // ---------------------------------------------------------------------------------------------

    private void start(boolean play) { start(play, play); }

    private void start(boolean play, boolean takeOver) {
        final PlayerQueue.Track t = current();
        if (t == null) return;
        release();
        error = null;
        state = PREPARING;
        playWhenReady = play;
        takeOverWhenReady = takeOver;
        final int gen = ++loadGen;
        loadArtAndFormat();
        changed();
        if (t.radio) {
            // Ask the directory for the stream (its requested practice) off the main thread.
            io.execute(() -> {
                String fresh = RadioDirectory.click(app, t.stationUuid);
                final String url = fresh != null ? fresh : t.uri;
                main.post(() -> { if (gen == loadGen) open(t, url, gen); });
            });
        } else {
            // 2026-12-11: a podcast episode saved on the phone plays from its file; otherwise it streams.
            // open(t, t.uri, gen);
            java.io.File saved = t.podcastId.isEmpty() ? null : PodcastDownloads.get(app).file(t.podcastId);
            open(t, saved != null ? Uri.fromFile(saved).toString() : t.uri, gen);
        }
    }

    private void open(PlayerQueue.Track t, String url, int gen) {
        MediaPlayer p = new MediaPlayer();
        mp = p;
        prepared = false;
        try {
            p.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            p.setOnPreparedListener(x -> {
                if (gen != loadGen || mp != x) return;
                prepared = true;
                sessionId = x.getAudioSessionId();
                if (sessionId > 0) {
                    try { EqEngine.get(app).onExternalSessionOpened(sessionId); } catch (Throwable ignored) {}
                }
                try { reverbId = EqEngine.get(app).reverbEffectId(); } catch (Throwable ignored) {}  // 2026-12-11
                attachReverb(x);
                try { x.setVolume(store.volume, store.volume); } catch (Throwable ignored) {}
                if (pendingSeekMs > 0 && !t.radio) {
                    try { x.seekTo((int) pendingSeekMs); } catch (Throwable ignored) {}
                }
                pendingSeekMs = -1;
                if (playWhenReady) {
                    playWhenReady = false;
                    if (!requestFocus()) { state = PAUSED; changed(); return; }
                    try { x.start(); } catch (Throwable e) { fail(e); return; }
                    state = PLAYING;
                    applySpeed();  // 2026-12-11
                    if (takeOverWhenReady) KokerMediaListenerService.pausePlayingExternalMedia(app);
                    onStarted();
                } else {
                    state = PAUSED;
                }
                changed();
            });
            p.setOnCompletionListener(x -> {
                if (gen != loadGen) return;
                onCompleted();
            });
            p.setOnErrorListener((x, what, extra) -> {
                if (gen != loadGen) return true;
                fail(null);
                return true;
            });
            Uri uri = Uri.parse(url);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme();
            if (t.radio && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                radioMetadataUrl = url;
            }
            if (scheme.startsWith("http")) {
                Map<String, String> h = new HashMap<>();
                h.put("User-Agent", RadioDirectory.userAgent(app));
                p.setDataSource(app, uri, h);
            } else {
                p.setDataSource(app, uri);
            }
            p.prepareAsync();
            // 2026-12-14: a stream that never answers left the player stuck "starting", and a stuck
            // start hid another app's playback (Suno) behind a station that wasn't on (owner: "RIGHT NOW
            // IT THINKS IT HAS A RADIO STATION LOADED AND IM LISTENING TO SUNO"). Give up after 20 s.
            // 2026-12-14 reversed ("Reverse all that shit that doesn't work."):
            // main.postDelayed(() -> {
            //     if (gen == loadGen && mp == p && !prepared && state == PREPARING) fail(null);
            // }, PREPARE_TIMEOUT_MS);
        } catch (Throwable e) {
            fail(e);
        }
    }

    // private static final long PREPARE_TIMEOUT_MS = 20000L;  // 2026-12-14, reversed

    private void fail(Throwable t) {
        PlayerQueue.Track cur = current();
        release();
        state = ERROR;
        error = app.getString(cur != null && cur.radio ? R.string.player_error_station : R.string.player_error_track);
        onStopped(false);
        changed();
    }

    private void onCompleted() {
        if (station != null) {
            // A live stream that ends has dropped; show it as stopped.
            release();
            state = IDLE;
            onStopped(true);
            changed();
            return;
        }
        if (episode != null) store.savePodcastPosition(episode.podcastId, 0);
        else savePositionZero();
        // The sleep timer's "Stop After Current Track" ends everything here.
        try {
            if (SleepTimerManager.get(app).onTrackFinished()) {
                release();
                state = IDLE;
                onStopped(true);
                changed();
                return;
            }
        } catch (Throwable ignored) {}
        if (episode != null) {
            release();
            state = IDLE;
            pendingSeekMs = -1;
            onStopped(true);
            changed();
            return;
        }
        if (folderQueue != null) {
            int f = folderQueue.afterCompletion();
            if (f < 0) {
                release();
                state = IDLE;
                onStopped(true);
                changed();
                return;
            }
            playFolderIndex(f, false);
            return;
        }
        int n = queue.afterCompletion();
        if (n < 0) {
            release();
            state = IDLE;
            queue.setCurrent(queue.currentIndex());
            onStopped(true);
            changed();
            return;
        }
        playIndex(n, false);
    }

    private void savePositionZero() {
        store.lastPositionMs = 0;
        store.saveSettings();
    }

    private void release() {
        main.removeCallbacks(podcastCheckpoint);
        main.removeCallbacks(radioMetadataTick);
        radioMetadataUrl = null;
        radioMetadata = null;
        radioMetadataUnsupported = false;
        nextRadioProbe = 0L;
        loadGen++;
        if (mp != null) {
            final MediaPlayer old = mp;
            mp = null;
            prepared = false;
            try { old.setOnPreparedListener(null); old.setOnCompletionListener(null); old.setOnErrorListener(null); } catch (Throwable ignored) {}
            try { old.reset(); } catch (Throwable ignored) {}
            try { old.release(); } catch (Throwable ignored) {}
        }
        // 2026-12-11: clear sessionId first so EqEngine sees the player as closed and drops the reverb.
        // if (sessionId > 0) {
        //     try { EqEngine.get(app).onExternalSessionClosed(sessionId); } catch (Throwable ignored) {}
        //     sessionId = 0;
        // }
        if (sessionId > 0) {
            int closed = sessionId;
            sessionId = 0;
            try { EqEngine.get(app).onExternalSessionClosed(closed); } catch (Throwable ignored) {}
        }
    }

    /** 2026-12-11: EqEngine's reverb changed (0 = off). Re-attach on the main thread. */
    void syncReverb(int effectId) {
        main.post(() -> {
            reverbId = effectId;
            attachReverb(mp);
        });
    }

    /** 2026-12-11: feed the player into the reverb at full send, or mute the send when it is off. */
    private void attachReverb(MediaPlayer x) {
        if (x == null) return;
        try {
            if (reverbId != 0) {
                x.attachAuxEffect(reverbId);
                x.setAuxEffectSendLevel(1f);
            } else {
                x.setAuxEffectSendLevel(0f);
            }
        } catch (Throwable t) {
            KokerLog.w("PlayerEngine", "Reverb attach failed", t);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Focus, noisy, service
    // ---------------------------------------------------------------------------------------------

    private boolean requestFocus() {
        if (am == null) return true;
        if (focusRequest == null) {
            focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setWillPauseWhenDucked(true)
                    .setOnAudioFocusChangeListener(focusListener, main)
                    .build();
        }
        int r = am.requestAudioFocus(focusRequest);
        return r == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    private void onStarted() {
        main.removeCallbacks(podcastCheckpoint);
        if (episode != null) main.postDelayed(podcastCheckpoint, 15000);
        if (!noisyRegistered) {
            try {
                app.registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
                noisyRegistered = true;
            } catch (Throwable ignored) {}
        }
        // Make sure the equalizer is running for what we play.
        try { EqService.startOrRefresh(app); } catch (Throwable ignored) {}
        PlayerService.update(app, true);
    }

    private void onStopped(boolean dropFocus) {
        main.removeCallbacks(podcastCheckpoint);
        if (noisyRegistered) {
            try { app.unregisterReceiver(noisy); } catch (Throwable ignored) {}
            noisyRegistered = false;
        }
        if (dropFocus && !resumeOnFocus) abandonFocus();
        PlayerService.update(app, false);
    }

    private void abandonFocus() {
        if (am != null && focusRequest != null) {
            try { am.abandonAudioFocusRequest(focusRequest); } catch (Throwable ignored) {}
        }
    }

    /** Full stop for app shutdown: release everything and drop the notification. */
    void shutdown() {
        savePosition();
        stop();
        PlayerService.update(app, false);
        if (session != null) {
            try { session.setActive(false); session.release(); } catch (Throwable ignored) {}
            session = null;
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Art and format line (read from the file itself, off the main thread)
    // ---------------------------------------------------------------------------------------------

    int coverStatus() { return coverStatus; }

    void setOnlineCoverArt(boolean enabled) {
        // Honor the user's switch; the first-install default is defined in resources.
        if (store.onlineCoverArt == enabled) return;
        store.onlineCoverArt = enabled;
        store.saveSettings();
        refreshCover();
    }

    void refreshCover() {
        artFor = null;
        loadArtAndFormat();
        changed();
    }

    private void loadArtAndFormat() {
        final PlayerQueue.Track t = current();
        final String key = t == null ? null : t.podcastId.isEmpty() ? t.key()
                : "episode\n" + t.podcastId + "\n" + t.art;
        if (key != null && key.equals(artFor)) return;
        final int generation = ++artworkGeneration;
        artFor = key;
        art = null;
        podcastArtPriority = 0;
        formatLine = "";
        coverStatus = !store.onlineCoverArt ? R.string.cover_off
                : (t == null || t.radio || !t.podcastId.isEmpty()) ? R.string.cover_local_only
                : R.string.cover_checking;
        // if (t == null || !t.podcastId.isEmpty()) return;
        if (t == null) return;
        if (!t.podcastId.isEmpty()) {
            coverIo.execute(() -> loadPodcastArt(t, generation));
            return;
        }
        io.execute(() -> {
            // final Bitmap b = t.radio ? null
            // 2026-12-14: Now Playing shows the station's listed logo.
            // final Bitmap b = t.radio ? RadioDirectory.loadLogo(app, t.favicon, 512)
            // 2026-12-14: a station with no logo address is looked up once in Radio Browser.
            final Bitmap b = t.radio ? RadioDirectory.loadLogo(app, RadioDirectory.findLogoAddress(app, t, true), 512)
                    : PlayerLibrary.embeddedArt(app, t, 640);
            final String line = PlayerLibrary.readFormat(app, t).line();
            main.post(() -> {
                if (artworkGeneration != generation) return;
                art = b;
                formatLine = line;
                if (store.onlineCoverArt && !t.radio) {
                    AlbumArtMatch lookup = b == null ? AlbumArtMatch.forTrack(t) : null;
                    coverStatus = b != null ? R.string.cover_embedded
                            : lookup != null ? R.string.cover_searching : R.string.cover_missing_tags;
                    if (lookup != null) loadOnlineCover(lookup, generation);
                }
                changed();
            });
        });
    }

    private void loadPodcastArt(PlayerQueue.Track track, int generation) {
        if (artworkGeneration != generation) return;
        PodcastCoverStore disk = PodcastCoverStore.shared(app);
        String feed = PodcastDownloads.feedOf(track.podcastId);
        String showKey = PodcastCoverStore.fullKey(feed);
        PodcastCoverStore.Entry show = disk.read(showKey);

        if (!track.art.isEmpty()) {
            String fullEpisodeKey = PodcastCoverStore.fullEpisodeKey(track.art);
            PodcastCoverStore.Entry fullEpisode = disk.read(fullEpisodeKey);
            Bitmap episode = fullEpisode.cover != null ? fullEpisode.cover
                    : disk.read(PodcastCoverStore.episodeKey(track.art)).cover;
            if (episode != null) {
                postPodcastArt(generation, episode, fullEpisode.cover != null ? EPISODE_FULL : EPISODE_THUMB);
            } else {
                postPodcastArt(generation, show.cover != null ? show.cover : disk.read(feed).cover,
                        show.cover != null ? SHOW_FULL : SHOW_THUMB);
            }
            if (!fullEpisode.fresh && artworkGeneration == generation) {
                try {
                    Bitmap high = PodcastArtwork.loadFullEpisodeImage(track.art);
                    if (high != null) {
                        disk.save(fullEpisodeKey, high);
                        postPodcastArt(generation, high, EPISODE_FULL);
                        return;
                    }
                    if (fullEpisode.cover == null) disk.saveMissing(fullEpisodeKey);
                } catch (Exception ignored) { /* Offline: retain cached episode art, if available. */ }
            }
            if (episode != null) return;
        } else {
            postPodcastArt(generation, show.cover != null ? show.cover : disk.read(feed).cover,
                    show.cover != null ? SHOW_FULL : SHOW_THUMB);
        }
        if (show.fresh || artworkGeneration != generation) return;
        try {
            Bitmap high = PodcastArtwork.loadFull(feed);
            if (high != null) {
                disk.save(showKey, high);
                postPodcastArt(generation, high, SHOW_FULL);
            } else if (show.cover == null) {
                disk.saveMissing(showKey);
            }
        } catch (Exception ignored) { /* Offline: retain cached art. */ }
    }

    private void postPodcastArt(int generation, Bitmap image, int priority) {
        if (image == null) return;
        main.post(() -> {
            if (artworkGeneration == generation) setPodcastArt(image, priority);
        });
    }

    private void setPodcastArt(Bitmap image, int priority) {
        if (priority < podcastArtPriority) return;
        podcastArtPriority = priority;
        art = image;
        changed();
    }

    private void loadOnlineCover(AlbumArtMatch lookup, int generation) {
        coverIo.execute(() -> {
            if (artworkGeneration != generation) return;
            OnlineCoverArt.Result attempt;
            try { attempt = coverCatalog.find(lookup); }
            catch (Exception ignored) { attempt = new OnlineCoverArt.Result(null, R.string.cover_service_error); }
            final OnlineCoverArt.Result result = attempt;
            main.post(() -> {
                if (artworkGeneration != generation || !store.onlineCoverArt || art != null) return;
                art = result.bitmap;
                coverStatus = result.status;
                changed();
            });
        });
    }

    // ---------------------------------------------------------------------------------------------
    // MediaSession (lock screen, headset buttons, notification)
    // ---------------------------------------------------------------------------------------------

    MediaSession session() {
        if (session == null) {
            session = new MediaSession(app, "player");
            session.setCallback(new MediaSession.Callback() {
                @Override public void onPlay() { play(); }
                @Override public void onPause() { pause(); }
                @Override public void onStop() { stop(); }
                @Override public void onSkipToNext() { next(); }
                @Override public void onSkipToPrevious() { previous(); }
                @Override public void onSeekTo(long pos) { seekTo(pos); }
            }, main);
        }
        return session;
    }

    private void updateSession() {
        PlayerQueue.Track t = current();
        if (t == null || (state == IDLE && session == null)) {
            if (session != null && t == null) session.setActive(false);
            return;
        }
        MediaSession s = session();
        int ps;
        switch (state) {
            case PLAYING: ps = PlaybackState.STATE_PLAYING; break;
            case PREPARING: ps = PlaybackState.STATE_BUFFERING; break;
            case PAUSED: ps = PlaybackState.STATE_PAUSED; break;
            case ERROR: ps = PlaybackState.STATE_ERROR; break;
            default: ps = PlaybackState.STATE_STOPPED;
        }
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_STOP;
        if (episode == null || canStepEpisode(1)) actions |= PlaybackState.ACTION_SKIP_TO_NEXT;
        if (episode == null || canStepEpisode(-1)) actions |= PlaybackState.ACTION_SKIP_TO_PREVIOUS;
        if (!t.radio) actions |= PlaybackState.ACTION_SEEK_TO;
        s.setPlaybackState(new PlaybackState.Builder()
                .setActions(actions)
                // .setState(ps, positionMs(), state == PLAYING ? 1f : 0f)
                .setState(ps, positionMs(), state == PLAYING ? playSpeed() : 0f)
                .build());
        MediaMetadata.Builder m = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, t.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, t.radio ? t.genre : t.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, t.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, t.radio ? -1 : durationMs());
        if (art != null) m.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art);
        s.setMetadata(m.build());
        s.setActive(state != IDLE || hasTrack());
    }
}
