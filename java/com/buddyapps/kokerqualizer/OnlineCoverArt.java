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
import java.util.Locale;

import javax.net.ssl.HttpsURLConnection;

/** Personal-test provider. No disk writes, playlist upload, or arbitrary URL execution. */
final class OnlineCoverArt {
    private static final String META = "https://musicbrainz.org/ws/2/release-group/?query=";
    private static final String COVER = "https://coverartarchive.org/release-group/";
    private static final String AGENT = "AudioEqualizerPro/1.0 (https://github.com/purdygeorgeedward-dev/Audio-Equalizer-Pro)";
    private final LruCache<String, Bitmap> covers = new LruCache<>(12);
    private final LruCache<String, Boolean> misses = new LruCache<>(60);
    private long nextLookup;

    // Called only on the serial artwork executor.
    Bitmap find(AlbumArtMatch request) throws Exception {
        String key = request.key();
        Bitmap cached = covers.get(key);
        if (cached != null) return cached;
        if (misses.get(key) != null) return null;

        long wait = nextLookup - SystemClock.elapsedRealtime();
        if (wait > 0) Thread.sleep(wait);
        nextLookup = SystemClock.elapsedRealtime() + 1100;
        byte[] data = read(META + request.query() + "&fmt=json&limit=12", 384 * 1024, false);
        if (data == null) return null;
        String id = request.find(new JSONObject(new String(data, StandardCharsets.UTF_8)));
        if (id == null) { misses.put(key, true); return null; }
        byte[] image = read(COVER + id + "/front-250", 1024 * 1024, true);
        if (image == null) { misses.put(key, true); return null; }
        BitmapFactory.Options opt = new BitmapFactory.Options();
        opt.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(image, 0, image.length, opt);
        int side = Math.max(opt.outWidth, opt.outHeight);
        if (opt.outWidth <= 0 || opt.outHeight <= 0 || side > 2500) return null;
        opt.inSampleSize = 1;
        while (side / opt.inSampleSize > 500) opt.inSampleSize *= 2;
        opt.inJustDecodeBounds = false;
        Bitmap bitmap = BitmapFactory.decodeByteArray(image, 0, image.length, opt);
        if (bitmap != null) covers.put(key, bitmap);
        return bitmap;
    }

    private static byte[] read(String address, int max, boolean cover) throws IOException {
        URL url = new URL(address);
        for (int redirects = 0; redirects <= 5; redirects++) {
            String host = url.getHost().toLowerCase(Locale.ROOT);
            boolean trustedHost = cover ? host.equals("coverartarchive.org") || host.equals("archive.org")
                    || host.endsWith(".archive.org") : host.equals("musicbrainz.org");
            if (!"https".equals(url.getProtocol()) || !trustedHost || url.getUserInfo() != null
                    || (url.getPort() != -1 && url.getPort() != 443))
                throw new IOException("Unexpected catalog destination");
            HttpsURLConnection c = (HttpsURLConnection) url.openConnection();
            c.setConnectTimeout(4500);
            c.setReadTimeout(4500);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("User-Agent", AGENT);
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
