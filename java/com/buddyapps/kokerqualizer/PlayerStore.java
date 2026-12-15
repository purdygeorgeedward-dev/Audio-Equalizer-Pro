package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Saved state of the music player (2026-12-07): the current playlist, named playlists,
 * radio favorites and the player's own settings. Kept on the device only.
 */
final class PlayerStore {
    private static final String PREFS = "player_store";
    private static PlayerStore instance;

    static final int SUB_PLAYLIST = 0;
    static final int SUB_FOLDERS = 1;
    static final int SUB_RADIO = 2;
    static final int SUB_SETTINGS = 4;
    static final int SUB_PODCASTS = 5;
    // 2026-12-13: Web mode: show and control whatever another app (Suno, a browser) is playing.
    static final int SUB_WEB = 6;

    private final SharedPreferences prefs;

    // Settings (read once, written through)
    int subTab;
    boolean bigView;
    boolean shuffle;
    int repeat;
    float volume = 1f;
    int sortKey;
    boolean sortDesc;
    int lastIndex = -1;
    long lastPositionMs;
    boolean resume = true;
    boolean pauseOnUnplug = true;
    boolean onlineCoverArt = false;
    boolean radioFavoritesOnly;
    String radioQuery = "";
    /** 2026-12-11: podcast playback speed (one of PlayerEngine.PODCAST_SPEEDS); music always plays at 1x. */
    float podcastSpeed = 1f;

    static synchronized PlayerStore get(Context ctx) {
        if (instance == null) instance = new PlayerStore(ctx.getApplicationContext());
        return instance;
    }

    private PlayerStore(Context app) {
        prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        // subTab = clamp(prefs.getInt("subTab", SUB_PLAYLIST), SUB_PLAYLIST, SUB_PODCASTS);
        subTab = clamp(prefs.getInt("subTab", SUB_PLAYLIST), SUB_PLAYLIST, SUB_WEB);  // 2026-12-13
        // 2026-12-13: 3 was the deleted EQ sub-tab; a Player last left there opens on Playlist.
        if (subTab == 3) subTab = SUB_PLAYLIST;
        // bigView = prefs.getBoolean("bigView", false);
        // bigView = prefs.getBoolean("bigView", true);  // 2026-12-15: a new player opens on Now Playing
        bigView = true;  // 2026-12-15: the player always starts on Now Playing, whatever was saved
        shuffle = prefs.getBoolean("shuffle", false);
        repeat = clamp(prefs.getInt("repeat", PlayerQueue.REPEAT_OFF), PlayerQueue.REPEAT_OFF, PlayerQueue.REPEAT_ONE);
        volume = Math.max(0f, Math.min(1f, prefs.getFloat("volume", 1f)));
        sortKey = clamp(prefs.getInt("sortKey", PlayerQueue.SORT_NONE), PlayerQueue.SORT_NONE, PlayerQueue.SORT_ARTIST);
        sortDesc = prefs.getBoolean("sortDesc", false);
        lastIndex = prefs.getInt("lastIndex", -1);
        lastPositionMs = prefs.getLong("lastPositionMs", 0L);
        resume = prefs.getBoolean("resume", true);
        pauseOnUnplug = prefs.getBoolean("pauseOnUnplug", true);
        // 2026-12-11: online cover lookup left off (no source cleared for a paid app). Old:
        // onlineCoverArt = prefs.getBoolean("onlineCoverArt", app.getResources().getBoolean(R.bool.cover_lookup_default));
        // onlineCoverArt = false;
        // 2026-12-12: the user's switch counts again (owner: MusicBrainz at $0 until the app earns); default off.
        onlineCoverArt = prefs.getBoolean("onlineCoverArt", app.getResources().getBoolean(R.bool.cover_lookup_default));
        radioFavoritesOnly = prefs.getBoolean("radioFavoritesOnly", false);
        radioQuery = prefs.getString("radioQuery", "");
        podcastSpeed = PlayerEngine.snapPodcastSpeed(prefs.getFloat("podcastSpeed", 1f));
        // 2026-12-11: playlist and folder column divider positions, saved between runs.
        columnOffsets = prefs.getString("playlistColumns", "");
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    void saveSettings() {
        prefs.edit()
                .putInt("subTab", subTab)
                .putBoolean("bigView", bigView)
                .putBoolean("shuffle", shuffle)
                .putInt("repeat", repeat)
                .putFloat("volume", volume)
                .putInt("sortKey", sortKey)
                .putBoolean("sortDesc", sortDesc)
                .putInt("lastIndex", lastIndex)
                .putLong("lastPositionMs", lastPositionMs)
                .putBoolean("resume", resume)
                .putBoolean("pauseOnUnplug", pauseOnUnplug)
                .putBoolean("onlineCoverArt", onlineCoverArt)
                .putBoolean("radioFavoritesOnly", radioFavoritesOnly)
                .putString("radioQuery", radioQuery == null ? "" : radioQuery)
                .putFloat("podcastSpeed", podcastSpeed)
                .putString("playlistColumns", columnOffsets == null ? "" : columnOffsets)
                .apply();
    }

    /** 2026-12-11: saved column divider positions for the playlist and folder tables (see PlaylistColumnLayout). */
    String columnOffsets = "";

    // ---------------------------------------------------------------------------------------------
    // Current playlist
    // ---------------------------------------------------------------------------------------------

    /** 2026-12-11: columns in the podcast cover grid (Featured, Top 20, My Shows), 2 to 6. */
    static final int PODCAST_GRID_MIN = 2, PODCAST_GRID_MAX = 6;

    /** 2026-12-11: the episode image grid keeps its own size. */
    /** 2026-12-11: playlist text size in sp (title column); pinch or the menu sets it. */
    // static final float PLAYLIST_TEXT_MIN = 12f, PLAYLIST_TEXT_MAX = 18f, PLAYLIST_TEXT_DEFAULT = 14f;
    // 2026-12-13: floor lowered from 12 sp to 7 sp ("Still too big. Can't see anything.").
    static final float PLAYLIST_TEXT_MIN = 7f, PLAYLIST_TEXT_MAX = 18f, PLAYLIST_TEXT_DEFAULT = 14f;

    float playlistTextSize() {
        return clampText(prefs.getFloat("playlistTextSize", PLAYLIST_TEXT_DEFAULT));
    }

    void savePlaylistTextSize(float sp) {
        prefs.edit().putFloat("playlistTextSize", clampText(sp)).apply();
    }

    static float clampText(float sp) {
        if (Float.isNaN(sp)) return PLAYLIST_TEXT_DEFAULT;
        return Math.max(PLAYLIST_TEXT_MIN, Math.min(PLAYLIST_TEXT_MAX, sp));
    }

    int podcastEpisodeGridColumns() {
        return Math.max(PODCAST_GRID_MIN, Math.min(PODCAST_GRID_MAX, prefs.getInt("podcastEpisodeGridColumns", 3)));
    }

    void savePodcastEpisodeGridColumns(int columns) {
        prefs.edit().putInt("podcastEpisodeGridColumns",
                Math.max(PODCAST_GRID_MIN, Math.min(PODCAST_GRID_MAX, columns))).apply();
    }

    int podcastGridColumns() {
        return Math.max(PODCAST_GRID_MIN, Math.min(PODCAST_GRID_MAX, prefs.getInt("podcastGridColumns", 3)));
    }

    void savePodcastGridColumns(int columns) {
        prefs.edit().putInt("podcastGridColumns",
                Math.max(PODCAST_GRID_MIN, Math.min(PODCAST_GRID_MAX, columns))).apply();
    }

    Map<String, String> loadPodcastSubscriptions() {
        Map<String, String> subscriptions = new LinkedHashMap<>();
        try {
            JSONObject stored = new JSONObject(prefs.getString("podcasts", "{}"));
            java.util.Iterator<String> keys = stored.keys();
            while (keys.hasNext()) {
                String url = keys.next();
                subscriptions.put(url, stored.getString(url));
            }
        } catch (Exception ignored) {}
        return subscriptions;
    }

    void savePodcastSubscriptions(Map<String, String> subscriptions) {
        prefs.edit().putString("podcasts", new JSONObject(subscriptions).toString()).apply();
    }

    long podcastPosition(String id) { return prefs.getLong("podcast_position:" + id, 0L); }

    void savePodcastPosition(String id, long position) {
        prefs.edit().putLong("podcast_position:" + id, Math.max(0, position)).apply();
    }

    List<PlayerQueue.Track> loadPlaylist() { return readTracks(prefs.getString("playlist", "[]")); }

    void savePlaylist(List<PlayerQueue.Track> list) {
        prefs.edit().putString("playlist", writeTracks(list).toString()).apply();
    }

    // ---------------------------------------------------------------------------------------------
    // Named playlists (Save / Load)
    // ---------------------------------------------------------------------------------------------

    Map<String, List<PlayerQueue.Track>> loadSaved() {
        Map<String, List<PlayerQueue.Track>> out = new LinkedHashMap<>();
        try {
            JSONObject o = new JSONObject(prefs.getString("saved", "{}"));
            JSONArray names = o.names();
            if (names != null) {
                List<String> sorted = new ArrayList<>();
                for (int i = 0; i < names.length(); i++) sorted.add(names.getString(i));
                java.util.Collections.sort(sorted, String.CASE_INSENSITIVE_ORDER);
                for (String n : sorted) out.put(n, readTracks(o.getJSONArray(n).toString()));
            }
        } catch (Exception ignored) {}
        return out;
    }

    void saveNamed(String name, List<PlayerQueue.Track> list) {
        try {
            JSONObject o = new JSONObject(prefs.getString("saved", "{}"));
            o.put(name, writeTracks(list));
            prefs.edit().putString("saved", o.toString()).apply();
        } catch (Exception ignored) {}
    }

    void deleteNamed(String name) {
        try {
            JSONObject o = new JSONObject(prefs.getString("saved", "{}"));
            o.remove(name);
            prefs.edit().putString("saved", o.toString()).apply();
        } catch (Exception ignored) {}
    }

    // ---------------------------------------------------------------------------------------------
    // Radio: favorites and stations the user added by hand
    // ---------------------------------------------------------------------------------------------

    List<PlayerQueue.Track> loadStations() { return readTracks(prefs.getString("stations", "[]")); }

    void saveStations(List<PlayerQueue.Track> list) {
        prefs.edit().putString("stations", writeTracks(list).toString()).apply();
    }

    // ---------------------------------------------------------------------------------------------
    // JSON
    // ---------------------------------------------------------------------------------------------

    static JSONArray writeTracks(List<PlayerQueue.Track> list) {
        JSONArray a = new JSONArray();
        if (list == null) return a;
        for (PlayerQueue.Track t : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("u", t.uri);
                o.put("t", t.title);
                o.put("a", t.artist);
                o.put("al", t.album);
                o.put("d", t.durationMs);
                o.put("f", t.folder);
                o.put("filename", t.fileName);
                o.put("m", t.mime);
                o.put("ai", t.albumId);
                if (t.radio) {
                    o.put("r", true);
                    o.put("su", t.stationUuid);
                    o.put("fav", t.favicon);  // 2026-12-14: station logo address
                    o.put("g", t.genre);
                    o.put("loc", t.location);
                    o.put("br", t.bitrate);
                    o.put("c", t.codec);
                }
                a.put(o);
            } catch (Exception ignored) {}
        }
        return a;
    }

    static List<PlayerQueue.Track> readTracks(String json) {
        List<PlayerQueue.Track> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(json == null ? "[]" : json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                PlayerQueue.Track t = new PlayerQueue.Track();
                t.uri = o.optString("u", "");
                if (t.uri.isEmpty()) continue;
                t.title = o.optString("t", "");
                t.artist = o.optString("a", "");
                t.album = o.optString("al", "");
                t.durationMs = o.optLong("d", 0L);
                t.folder = o.optString("f", "");
                t.fileName = o.optString("filename", "");
                t.mime = o.optString("m", "");
                t.albumId = o.optLong("ai", 0L);
                t.radio = o.optBoolean("r", false);
                t.stationUuid = o.optString("su", "");
                t.favicon = o.optString("fav", "");  // 2026-12-14
                t.genre = o.optString("g", "");
                t.location = o.optString("loc", "");
                t.bitrate = o.optInt("br", 0);
                t.codec = o.optString("c", "");
                out.add(t);
            }
        } catch (Exception ignored) {}
        return out;
    }
}
