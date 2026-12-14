package com.buddyapps.kokerqualizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * The music player's playlist logic (2026-12-07): order, shuffle, repeat, sorting and the
 * text for times and formats. Plain Java with no Android calls, so the unit tests can run it.
 */
final class PlayerQueue {

    static final int REPEAT_OFF = 0;
    static final int REPEAT_ALL = 1;
    static final int REPEAT_ONE = 2;

    static final int SORT_NONE = 0;
    static final int SORT_TITLE = 1;
    static final int SORT_ARTIST = 2;

    /** One playable item: a local track or a radio station. */
    static final class Track {
        String uri = "";
        String title = "";
        String artist = "";
        String album = "";
        long durationMs;
        String folder = "";
        String fileName = "";
        String mime = "";
        long albumId;
        /** Radio only. */
        boolean radio;
        String podcastId = "";
        String stationUuid = "";
        String favicon = "";  // 2026-12-14: radio station logos back, from each station's listing in Radio Browser (owner: "Use the radio station logos from that free source.")
        String genre = "";
        String location = "";
        int bitrate;
        String codec = "";
        /** 2026-12-11: podcast only, the episode's own image address from its feed (itunes:image), or "". */
        String art = "";

        Track copy() {
            Track t = new Track();
            t.uri = uri; t.title = title; t.artist = artist; t.album = album;
            t.durationMs = durationMs; t.folder = folder; t.fileName = fileName; t.mime = mime; t.albumId = albumId;
            t.podcastId = podcastId;
            // t.radio = radio; t.stationUuid = stationUuid; t.genre = genre;
            t.radio = radio; t.stationUuid = stationUuid; t.favicon = favicon; t.genre = genre;  // 2026-12-14
            t.location = location; t.bitrate = bitrate; t.codec = codec;
            t.art = art;
            return t;
        }

        String key() { return radio && !stationUuid.isEmpty() ? "st:" + stationUuid : uri; }
    }

    private final List<Track> items = new ArrayList<>();
    private int current = -1;
    private int repeat = REPEAT_OFF;
    private boolean shuffle;
    /** Play order when shuffle is on: indexes into items. */
    private final List<Integer> order = new ArrayList<>();
    private final Random rnd;

    PlayerQueue() { this(new Random()); }

    PlayerQueue(Random rnd) { this.rnd = rnd; }

    // ---------------------------------------------------------------------------------------------
    // Contents
    // ---------------------------------------------------------------------------------------------

    List<Track> items() { return Collections.unmodifiableList(items); }

    int size() { return items.size(); }

    Track get(int i) { return i >= 0 && i < items.size() ? items.get(i) : null; }

    int currentIndex() { return current; }

    Track current() { return get(current); }

    void setCurrent(int i) {
        current = (i >= 0 && i < items.size()) ? i : -1;
    }

    void setAll(List<Track> list, int playIndex) {
        items.clear();
        if (list != null) items.addAll(list);
        // current = (playIndex >= 0 && playIndex < items.size()) ? playIndex : (items.isEmpty() ? -1 : 0);
        // 2026-12-12: no track is picked unless asked ("The player should not pre-load the first song").
        current = (playIndex >= 0 && playIndex < items.size()) ? playIndex : -1;
        rebuildOrder();
    }

    /** Adds tracks at the end, skipping any already in the list. Returns how many were added. */
    int addAll(List<Track> list) {
        int n = 0;
        for (Track t : list) {
            if (indexOfKey(t.key()) < 0) { items.add(t); n++; }
        }
        // if (current < 0 && !items.isEmpty()) current = 0;
        // 2026-12-12: adding tracks no longer picks the first one ("should not pre-load the first song").
        rebuildOrder();
        return n;
    }

    int indexOfKey(String key) {
        for (int i = 0; i < items.size(); i++) if (items.get(i).key().equals(key)) return i;
        return -1;
    }

    void remove(int i) {
        if (i < 0 || i >= items.size()) return;
        items.remove(i);
        if (items.isEmpty()) current = -1;
        else if (i < current) current--;
        else if (i == current) current = Math.min(current, items.size() - 1);
        rebuildOrder();
    }

    void clear() {
        items.clear();
        current = -1;
        order.clear();
    }

    /** Swaps neighboring tracks while keeping the current track and shuffled play order. */
    boolean swapAdjacent(int from, int to) {
        if (get(from) == null || get(to) == null || Math.abs(from - to) != 1) return false;
        Collections.swap(items, from, to);
        if (current == from) current = to;
        else if (current == to) current = from;
        if (shuffle) Collections.swap(order, order.indexOf(from), order.indexOf(to));
        return true;
    }

    /** Moves track {@code i} so it plays right after the current one. Returns its new index. */
    int moveToNext(int i) {
        if (i < 0 || i >= items.size() || i == current || current < 0) return i;
        Track t = items.remove(i);
        if (i < current) current--;
        int at = current + 1;
        items.add(at, t);
        rebuildOrder();
        // In shuffle, also make it the next one in play order.
        if (shuffle) {
            order.remove(Integer.valueOf(at));
            int pos = order.indexOf(current);
            order.add(pos + 1, at);
        }
        return at;
    }

    // ---------------------------------------------------------------------------------------------
    // Shuffle / repeat
    // ---------------------------------------------------------------------------------------------

    int repeat() { return repeat; }

    void setRepeat(int r) { repeat = (r < REPEAT_OFF || r > REPEAT_ONE) ? REPEAT_OFF : r; }

    /** OFF → ALL → ONE → OFF. */
    int cycleRepeat() {
        repeat = (repeat + 1) % 3;
        return repeat;
    }

    boolean shuffle() { return shuffle; }

    void setShuffle(boolean on) {
        if (shuffle == on) return;
        shuffle = on;
        rebuildOrder();
    }

    private void rebuildOrder() {
        order.clear();
        for (int i = 0; i < items.size(); i++) order.add(i);
        if (!shuffle) return;
        Collections.shuffle(order, rnd);
        // The current track leads, so turning shuffle on never jumps.
        if (current >= 0) {
            order.remove(Integer.valueOf(current));
            order.add(0, current);
        }
    }

    /** Play order as indexes (a copy). */
    List<Integer> order() { return new ArrayList<>(order); }

    /**
     * Index to play after the current track ends on its own, or -1 to stop.
     * Repeat One replays the same track only here (a Next tap still moves on).
     */
    int afterCompletion() {
        if (current < 0) return -1;
        if (repeat == REPEAT_ONE) return current;
        return step(1, repeat == REPEAT_ALL);
    }

    /** Index for the Next button: wraps when repeat is on, else -1 at the end. */
    int next() {
        if (current < 0) return items.isEmpty() ? -1 : 0;
        return step(1, repeat != REPEAT_OFF);
    }

    /** Index for the Previous button: wraps when repeat is on, else stays on the first. */
    int previous() {
        if (current < 0) return items.isEmpty() ? -1 : 0;
        int p = step(-1, repeat != REPEAT_OFF);
        return p < 0 ? current : p;
    }

    private int step(int dir, boolean wrap) {
        if (items.isEmpty()) return -1;
        int pos = order.indexOf(current);
        if (pos < 0) return 0;
        int np = pos + dir;
        if (np >= order.size() || np < 0) {
            if (!wrap) return -1;
            np = (np + order.size()) % order.size();
        }
        return order.get(np);
    }

    // ---------------------------------------------------------------------------------------------
    // Sorting (header taps)
    // ---------------------------------------------------------------------------------------------

    /** Sorts by title or artist; the playing track keeps playing and stays current. */
    void sort(int key, boolean descending) {
        if (key == SORT_NONE || items.size() < 2) return;
        Track playing = current();
        Comparator<Track> cmp = comparator(key);
        if (descending) cmp = Collections.reverseOrder(cmp);
        Collections.sort(items, cmp);
        current = playing == null ? -1 : items.indexOf(playing);
        rebuildOrder();
    }

    static Comparator<Track> comparator(int key) {
        return (a, b) -> {
            String x = sortText(key == SORT_ARTIST ? a.artist : a.title);
            String y = sortText(key == SORT_ARTIST ? b.artist : b.title);
            int c = x.compareTo(y);
            if (c != 0) return c;
            // ties: by the other column, so "Artist" groups keep their titles in order
            String x2 = sortText(key == SORT_ARTIST ? a.title : a.artist);
            String y2 = sortText(key == SORT_ARTIST ? b.title : b.artist);
            return x2.compareTo(y2);
        };
    }

    /** Case-folded, with a leading "The " ignored, and blanks last. */
    static String sortText(String s) {
        if (s == null) return "￿";
        String t = s.trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty()) return "￿";
        if (t.startsWith("the ") && t.length() > 4) t = t.substring(4);
        return t;
    }

    // ---------------------------------------------------------------------------------------------
    // Text
    // ---------------------------------------------------------------------------------------------

    /** 0:00, 4:36, 1:02:03. Negative or unknown is "--:--". */
    static String time(long ms) {
        if (ms < 0) return "--:--";
        long s = ms / 1000;
        long h = s / 3600, m = (s / 60) % 60, sec = s % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, sec);
        return String.format(Locale.US, "%d:%02d", m, sec);
    }

    /** Short codec name from a MIME type: audio/flac → FLAC, audio/mpeg → MP3. */
    static String codecName(String mime) {
        if (mime == null) return "";
        String m = mime.toLowerCase(Locale.ROOT);
        if (m.contains("flac")) return "FLAC";
        if (m.contains("mpeg") || m.contains("mp3")) return "MP3";
        if (m.contains("mp4") || m.contains("m4a") || m.contains("aac")) return "AAC";
        if (m.contains("ogg") || m.contains("vorbis")) return "OGG";
        if (m.contains("opus")) return "OPUS";
        if (m.contains("wav") || m.contains("x-wav") || m.contains("pcm")) return "WAV";
        if (m.contains("aiff")) return "AIFF";
        if (m.contains("alac")) return "ALAC";
        if (m.contains("amr")) return "AMR";
        if (m.contains("x-ms-wma")) return "WMA";
        int slash = m.indexOf('/');
        String tail = slash >= 0 ? m.substring(slash + 1) : m;
        if (tail.startsWith("x-")) tail = tail.substring(2);
        return tail.toUpperCase(Locale.ROOT);
    }

    /**
     * The format line under the artist: "FLAC 44.1 kHz 16-bit", "MP3 44.1 kHz 320 kbps".
     * Any part that is unknown (0 or empty) is left out.
     */
    static String formatLine(String codec, int sampleRateHz, int bits, int bitrateBps) {
        StringBuilder b = new StringBuilder();
        if (codec != null && !codec.isEmpty()) b.append(codec);
        if (sampleRateHz > 0) {
            if (b.length() > 0) b.append(' ');
            float k = sampleRateHz / 1000f;
            if (Math.abs(k - Math.round(k)) < 0.05f) b.append(Math.round(k));
            else b.append(String.format(Locale.US, "%.1f", k));
            b.append(" kHz");
        }
        if (bits > 0) {
            if (b.length() > 0) b.append(' ');
            b.append(bits).append("-bit");
        } else if (bitrateBps > 0) {
            if (b.length() > 0) b.append(' ');
            b.append(Math.round(bitrateBps / 1000f)).append(" kbps");
        }
        return b.toString();
    }
}
