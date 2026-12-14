package com.buddyapps.kokerqualizer;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.SystemClock;
import android.util.LruCache;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.HttpsURLConnection;

// 2026-12-12: on again by owner decision (MetaBrainz $0 Stealth Start-Up tier until the app earns). Old:
// /** Personal-test provider. No disk writes, playlist upload, or arbitrary URL execution. */
/**
 * Album and single covers for local tracks with no embedded art: MusicBrainz search, then the
 * Cover Art Archive. Off unless the user turns it on. At most one MusicBrainz request about every
 * 1.1 s (MusicBrainz allows 1 per second per IP). No disk writes, playlist upload, or arbitrary URLs.
 */
final class OnlineCoverArt {
    private static final String META = "https://musicbrainz.org/ws/2/release-group/?query=";
    private static final String COVER = "https://coverartarchive.org/release-group/";
    // 2026-12-12: the app's real version goes in the User-Agent (MusicBrainz asks for name/version
    // and a contact URL; read Dec 12, 2026). Old:
    // private static final String AGENT = "AudioEverythingPro/1.0 (https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro)";
    // 2026-12-14 repo renamed; old: private static final String CONTACT = " ( https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro )";
    private static final String CONTACT = " ( https://github.com/purdygeorgeedward-dev/Audio-Everything-Pro )";
    // 2026-12-14 renamed to Audio Everything Pro; old: private static volatile String agent = "AudioEqualizerPro/1.0" + CONTACT;
    private static volatile String agent = "AudioEverythingPro/1.0" + CONTACT;

    /** 2026-12-12: sets the version shown in the User-Agent. */
    static void useVersion(String version) {
        // 2026-12-14 renamed to Audio Everything Pro; old: if (version != null && !version.trim().isEmpty()) agent = "AudioEqualizerPro/" + version.trim() + CONTACT;
        if (version != null && !version.trim().isEmpty()) agent = "AudioEverythingPro/" + version.trim() + CONTACT;
    }
    private final LruCache<String, Bitmap> covers = new LruCache<>(12);
    private final LruCache<String, Integer> misses = new LruCache<>(60);
    private long nextLookup;

    static final class Result {
        final Bitmap bitmap;
        final int status;
        Result(Bitmap bitmap, int status) { this.bitmap = bitmap; this.status = status; }
    }

    // Called only on the serial artwork executor.
    Result find(AlbumArtMatch request) throws Exception {
        String key = request.key();
        Bitmap cached = covers.get(key);
        if (cached != null) return new Result(cached, R.string.cover_found);
        Integer cachedMiss = misses.get(key);
        if (cachedMiss != null) return new Result(null, cachedMiss);

        long wait = nextLookup - SystemClock.elapsedRealtime();
        if (wait > 0) Thread.sleep(wait);
        nextLookup = SystemClock.elapsedRealtime() + 1100;
        byte[] data = read(META + request.query() + "&fmt=json&limit=12", 384 * 1024, false);
        if (data == null) throw new IOException("Catalog search endpoint not found");
        String id = request.find(new JSONObject(new String(data, StandardCharsets.UTF_8)));
        if (id == null) return miss(key, R.string.cover_no_match);
        byte[] image = read(COVER + id + "/front-250", 1024 * 1024, true);
        if (image == null) return miss(key, R.string.cover_no_image);
        BitmapFactory.Options opt = new BitmapFactory.Options();
        opt.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(image, 0, image.length, opt);
        int side = Math.max(opt.outWidth, opt.outHeight);
        if (opt.outWidth <= 0 || opt.outHeight <= 0 || side > 2500) throw new IOException("Invalid cover dimensions");
        opt.inSampleSize = 1;
        while (side / opt.inSampleSize > 500) opt.inSampleSize *= 2;
        opt.inJustDecodeBounds = false;
        Bitmap bitmap = BitmapFactory.decodeByteArray(image, 0, image.length, opt);
        if (bitmap == null) throw new IOException("Cannot decode cover");
        covers.put(key, bitmap);
        return new Result(bitmap, R.string.cover_found);
    }

    private Result miss(String key, int status) {
        misses.put(key, status);
        return new Result(null, status);
    }

    private static byte[] read(String address, int max, boolean cover) throws IOException {
        URL url = new URL(address);
        for (int redirects = 0; redirects <= 5; redirects++) {
            url = AlbumArtMatch.secureCatalogUrl(url, cover);
            HttpsURLConnection c = (HttpsURLConnection) url.openConnection();
            c.setConnectTimeout(4500);
            c.setReadTimeout(4500);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("User-Agent", agent);
            try {
                int status = c.getResponseCode();
                if (status >= 300 && status < 400) {
                    String next = c.getHeaderField("Location");
                    if (next == null) throw new IOException("Catalog redirect missing location");
                    url = new URL(url, next);
                    continue;
                }
                if (status == 404) return null;
                if (status != 200) throw new IOException("Album catalog HTTP " + status);
                String type = c.getContentType();
                if (cover && (type == null || !type.startsWith("image/"))) return null;
                try (InputStream in = c.getInputStream()) {
                    byte[] buffer = new byte[4096];
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    for (int n; (n = in.read(buffer)) != -1;) {
                        if (out.size() + n > max) throw new IOException("Catalog response too large");
                        out.write(buffer, 0, n);
                    }
                    return out.toByteArray();
                }
            } finally { c.disconnect(); }
        }
        throw new IOException("Too many catalog redirects");
    }
}
