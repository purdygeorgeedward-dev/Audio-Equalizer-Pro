package com.buddyapps.kokerqualizer;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * 2026-12-11: podcast covers kept on the phone, so each launch doesn't download them again.
 * Each cover is the publisher's feed art, already downsampled to 384 px by {@link PodcastArtwork},
 * saved as lossy WebP (quality 80) in the app's cache folder, named by a hash of the feed address.
 * A feed with no cover gets an empty ".none" marker, so it isn't fetched again for a while.
 * Covers refresh after 30 days; "no cover" is retried after 3 days. The folder is kept under 100 MB
 * (2026-12-11, owner: "100mb"; was 10 MB), oldest first. Android may also clear the cache folder itself when storage runs low.
 */
final class PodcastCoverStore {
    static final long REFRESH_MS = 30L * 24 * 60 * 60 * 1000;
    static final long MISSING_RETRY_MS = 3L * 24 * 60 * 60 * 1000;
    // 2026-12-11: episode images share this folder (owner: "100mb"). Old:
    // static final long MAX_BYTES = 10L * 1024 * 1024;
    static final long MAX_BYTES = 100L * 1024 * 1024;
    private static final int QUALITY = 80;
    private static final int FULL_QUALITY = 95;

    static String fullKey(String feed) { return "full-v2\n" + feed; }
    static String episodeKey(String address) { return "episode\n" + address; }
    static String fullEpisodeKey(String address) { return fullKey(episodeKey(address)); }


    /** What the phone has for one feed. */
    static final class Entry {
        final Bitmap cover;      // null when nothing saved or the cover is unreadable
        final boolean fresh;     // saved cover or marker is newer than its refresh age
        final boolean missing;   // a fresh "this feed has no cover" marker
        Entry(Bitmap cover, boolean fresh, boolean missing) {
            this.cover = cover;
            this.fresh = fresh;
            this.missing = missing;
        }
    }

    private final File dir;

    private static PodcastCoverStore shared;

    /** 2026-12-11: one store shared by the podcast page and the player. */
    static synchronized PodcastCoverStore shared(android.content.Context ctx) {
        if (shared == null) shared = new PodcastCoverStore(ctx.getApplicationContext().getCacheDir());
        return shared;
    }

    PodcastCoverStore(File cacheDir) {
        dir = new File(cacheDir, "podcast-covers");
    }

    synchronized Entry read(String feed) {
        long now = System.currentTimeMillis();
        String key = key(feed);
        File cover = new File(dir, key + ".webp");
        if (cover.isFile()) {
            Bitmap bitmap = BitmapFactory.decodeFile(cover.getPath());
            if (bitmap != null) return new Entry(bitmap, now - cover.lastModified() < REFRESH_MS, false);
            cover.delete();
        }
        File none = new File(dir, key + ".none");
        if (none.isFile() && now - none.lastModified() < MISSING_RETRY_MS) return new Entry(null, true, true);
        return new Entry(null, false, false);
    }

    synchronized void save(String feed, Bitmap bitmap) {
        if (!dir.isDirectory() && !dir.mkdirs()) return;
        String key = key(feed);
        File target = new File(dir, key + ".webp");
        File temp = new File(dir, key + ".tmp");
        @SuppressWarnings("deprecation")
        Bitmap.CompressFormat format = Build.VERSION.SDK_INT >= 30
                ? Bitmap.CompressFormat.WEBP_LOSSY : Bitmap.CompressFormat.WEBP;
        boolean written;
        try (FileOutputStream out = new FileOutputStream(temp)) {
            written = bitmap.compress(format, feed.startsWith("full-v2\n") ? FULL_QUALITY : QUALITY, out);
        } catch (Exception e) {
            written = false;
        }
        if (!written || !temp.renameTo(target)) { temp.delete(); return; }
        new File(dir, key + ".none").delete();
        trim();
    }

    synchronized void saveMissing(String feed) {
        if (!dir.isDirectory() && !dir.mkdirs()) return;
        String key = key(feed);
        new File(dir, key + ".webp").delete();
        File none = new File(dir, key + ".none");
        try {
            if (!none.createNewFile()) none.setLastModified(System.currentTimeMillis());
        } catch (Exception ignored) { /* Next launch just asks the feed again. */ }
    }

    private void trim() {
        File[] files = dir.listFiles();
        if (files == null) return;
        long total = 0;
        for (File f : files) total += f.length();
        if (total <= MAX_BYTES) return;
        Arrays.sort(files, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
        for (File f : files) {
            if (total <= MAX_BYTES) break;
            long size = f.length();
            if (f.delete()) total -= size;
        }
    }

    static String key(String feed) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(feed.getBytes("UTF-8"));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 16; i++) hex.append(String.format("%02x", hash[i] & 0xff));
            return hex.toString();
        } catch (Exception e) {
            return Integer.toHexString(feed.hashCode());
        }
    }
}
