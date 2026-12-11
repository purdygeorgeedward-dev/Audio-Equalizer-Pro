package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 2026-12-11: podcast episodes saved on the phone for offline play.
 * Each episode is downloaded from the feed's own enclosure address into the app's own podcasts
 * folder (no storage permission needed; removed with the app), named by a hash of its episode id.
 * A small index (downloads.json) keeps the title, show and feed of each saved episode, so the
 * show's saved episodes can still be listed and played when the feed can't be reached.
 * Downloads run one at a time; a partial file is kept as ".part" and only renamed when complete.
 */
final class PodcastDownloads {
    interface Listener { void onDownloadsChanged(); }

    static final int NONE = 0, QUEUED = 1, RUNNING = 2, DONE = 3;

    private static PodcastDownloads instance;

    static synchronized PodcastDownloads get(Context ctx) {
        if (instance == null) instance = new PodcastDownloads(ctx.getApplicationContext());
        return instance;
    }

    private final Context app;
    private final File dir;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, PlayerQueue.Track> saved = new HashMap<>();   // podcastId -> episode
    private final Map<String, Integer> active = new HashMap<>();             // podcastId -> state
    private final Map<String, Integer> percent = new HashMap<>();
    private final List<String> cancelled = new ArrayList<>();
    private final List<Listener> listeners = new ArrayList<>();

    private PodcastDownloads(Context app) {
        this.app = app;
        File base = app.getExternalFilesDir(Environment.DIRECTORY_PODCASTS);
        if (base == null) base = new File(app.getFilesDir(), "podcasts");
        dir = base;
        loadIndex();
    }

    void addListener(Listener l) { if (!listeners.contains(l)) listeners.add(l); }
    void removeListener(Listener l) { listeners.remove(l); }

    private void changed() {
        main.post(() -> { for (Listener l : new ArrayList<>(listeners)) l.onDownloadsChanged(); });
    }

    synchronized int state(String podcastId) {
        Integer a = active.get(podcastId);
        if (a != null) return a;
        return file(podcastId) != null ? DONE : NONE;
    }

    synchronized int percent(String podcastId) {
        Integer p = percent.get(podcastId);
        return p == null ? -1 : p;
    }

    /** The saved file, or null when this episode isn't fully downloaded. */
    synchronized File file(String podcastId) {
        if (podcastId == null || podcastId.isEmpty() || !saved.containsKey(podcastId)) return null;
        File f = new File(dir, key(podcastId) + ".audio");
        return f.isFile() && f.length() > 0 ? f : null;
    }

    /** Saved episodes of one feed. */
    synchronized List<PlayerQueue.Track> savedFor(String feed) {
        List<PlayerQueue.Track> out = new ArrayList<>();
        for (PlayerQueue.Track t : saved.values()) {
            if (feedOf(t.podcastId).equals(feed) && file(t.podcastId) != null) out.add(t.copy());
        }
        return out;
    }

    static String feedOf(String podcastId) {
        int nl = podcastId == null ? -1 : podcastId.indexOf('\n');
        return nl < 0 ? (podcastId == null ? "" : podcastId) : podcastId.substring(0, nl);
    }

    synchronized void download(PlayerQueue.Track episode) {
        final PlayerQueue.Track t = episode.copy();
        if (t.podcastId.isEmpty() || state(t.podcastId) != NONE) return;
        active.put(t.podcastId, QUEUED);
        cancelled.remove(t.podcastId);
        changed();
        worker.execute(() -> run(t));
    }

    /** Stops a queued or running download, or deletes a finished one. */
    synchronized void remove(String podcastId) {
        if (active.containsKey(podcastId)) cancelled.add(podcastId);
        active.remove(podcastId);
        percent.remove(podcastId);
        saved.remove(podcastId);
        new File(dir, key(podcastId) + ".audio").delete();
        new File(dir, key(podcastId) + ".part").delete();
        saveIndex();
        changed();
    }

    private void run(PlayerQueue.Track t) {
        synchronized (this) {
            if (cancelled.remove(t.podcastId) || !active.containsKey(t.podcastId)) return;
            active.put(t.podcastId, RUNNING);
        }
        changed();
        File part = new File(dir, key(t.podcastId) + ".part");
        File done = new File(dir, key(t.podcastId) + ".audio");
        boolean ok = false;
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("No podcasts folder");
            URL url = PodcastFeed.webUrl(t.uri);
            for (int redirects = 0; redirects <= 5 && !ok; redirects++) {
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(20000);
                c.setInstanceFollowRedirects(false);
                c.setRequestProperty("User-Agent", RadioDirectory.userAgent(app));
                try {
                    int status = c.getResponseCode();
                    if (status >= 300 && status < 400) {
                        String location = c.getHeaderField("Location");
                        if (location == null) throw new IOException("Redirect without a location");
                        url = PodcastFeed.webUrl(new URL(url, location).toExternalForm());
                        continue;
                    }
                    if (status != 200) throw new IOException("HTTP " + status);
                    long total = c.getContentLengthLong();
                    long got = 0;
                    int lastPct = -1;
                    byte[] buf = new byte[64 * 1024];
                    try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
                        for (int n; (n = in.read(buf)) > 0; ) {
                            synchronized (this) { if (cancelled.contains(t.podcastId)) throw new IOException("Cancelled"); }
                            out.write(buf, 0, n);
                            got += n;
                            int pct = total > 0 ? (int) (got * 100 / total) : -1;
                            if (pct != lastPct) {
                                lastPct = pct;
                                synchronized (this) { percent.put(t.podcastId, pct); }
                                changed();
                            }
                        }
                    }
                    if (got <= 0 || (total > 0 && got < total)) throw new IOException("Incomplete download");
                    if (!part.renameTo(done)) throw new IOException("Could not save the episode");
                    ok = true;
                } finally {
                    c.disconnect();
                }
            }
        } catch (Exception e) {
            KokerLog.w("Podcasts", "Episode download stopped", e);
        }
        boolean stop;
        synchronized (this) {
            stop = cancelled.remove(t.podcastId);
            active.remove(t.podcastId);
            percent.remove(t.podcastId);
            if (ok && !stop) {
                saved.put(t.podcastId, t);
                saveIndex();
            } else {
                part.delete();
                if (!saved.containsKey(t.podcastId)) done.delete();
            }
        }
        changed();
        if (!ok && !stop) main.post(() -> KokerStatus.show(app, R.string.podcasts_download_failed));
    }

    private File indexFile() { return new File(dir, "downloads.json"); }

    private synchronized void loadIndex() {
        File f = indexFile();
        if (!f.isFile()) return;
        try {
            byte[] bytes = java.nio.file.Files.readAllBytes(f.toPath());
            JSONArray a = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                PlayerQueue.Track t = new PlayerQueue.Track();
                t.podcastId = o.optString("id");
                t.title = o.optString("title");
                t.artist = o.optString("show");
                t.uri = o.optString("uri");
                t.mime = o.optString("mime");
                t.art = o.optString("art");
                if (!t.podcastId.isEmpty()) saved.put(t.podcastId, t);
            }
        } catch (Exception e) {
            KokerLog.w("Podcasts", "Download list unreadable", e);
        }
    }

    private synchronized void saveIndex() {
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) return;
            JSONArray a = new JSONArray();
            for (PlayerQueue.Track t : saved.values()) {
                JSONObject o = new JSONObject();
                o.put("id", t.podcastId);
                o.put("title", t.title);
                o.put("show", t.artist);
                o.put("uri", t.uri);
                o.put("mime", t.mime);
                o.put("art", t.art);
                a.put(o);
            }
            File tmp = new File(dir, "downloads.json.tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(a.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (!tmp.renameTo(indexFile())) tmp.delete();
        } catch (Exception e) {
            KokerLog.w("Podcasts", "Download list not saved", e);
        }
    }

    static String key(String podcastId) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(podcastId.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 16; i++) sb.append(String.format(java.util.Locale.US, "%02x", h[i] & 0xff));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(podcastId.hashCode());
        }
    }
}
