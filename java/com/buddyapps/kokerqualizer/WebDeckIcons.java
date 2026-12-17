package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.LruCache;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import javax.net.ssl.HttpsURLConnection;

/** First-party favicon cache; never loads webpages, follows redirects or sends app credentials. */
final class WebDeckIcons {
    interface Result { void ready(Bitmap bitmap); }
    private static final int MAX_BYTES = 128 * 1024;
    private static final int MAX_SIDE = 512;
    private static final int SIZE = 96;
    private static final long FAIL_TTL = 15 * 60_000L;
    private static final long ICON_TTL = 7 * 24 * 60 * 60_000L;
    private static final ExecutorService WORK = Executors.newFixedThreadPool(2);
    private final File cache;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> icons = new LruCache<>(40);
    private final Map<String, List<Result>> waiting = new HashMap<>();
    private final Map<String, Long> missed = new HashMap<>();

    WebDeckIcons(Context ctx) {
        cache = new File(ctx.getCacheDir(), "web-deck-icons");
    }

    // Called on the main thread only.
    void load(String url, Result result) {
        if (url == null) return;
        Bitmap found = icons.get(url);
        if (found != null) {
            result.ready(found);
            return;
        }
        Long retry = missed.get(url);
        if (retry != null && retry > SystemClock.elapsedRealtime()) return;
        List<Result> listeners = waiting.get(url);
        if (listeners != null) {
            if (listeners.size() < 20) listeners.add(result);
            return;
        }
        listeners = new ArrayList<>();
        listeners.add(result);
        waiting.put(url, listeners);
        WORK.execute(() -> {
            Bitmap bitmap = loadOrFetch(url);
            main.post(() -> {
                if (bitmap != null) {
                    icons.put(url, bitmap);
                    missed.remove(url);
                } else missed.put(url, SystemClock.elapsedRealtime() + FAIL_TTL);
                List<Result> done = waiting.remove(url);
                if (done != null) for (Result callback : done) callback.ready(bitmap);
            });
        });
    }

    private Bitmap loadOrFetch(String url) {
        try {
            URL origin = new URL(url);
            if (!"https".equals(origin.getProtocol())
                    || !"/favicon.ico".equals(origin.getPath())
                    || !origin.getHost().matches("[A-Za-z0-9.-]+")) return null;
            File file = new File(cache, origin.getHost() + ".png");
            Bitmap previous = file.isFile() ? BitmapFactory.decodeFile(file.getPath()) : null;
            if (previous != null && System.currentTimeMillis() - file.lastModified() < ICON_TTL) {
                return previous;
            }
            Bitmap bitmap = fetch(origin);
            if (bitmap == null) bitmap = fetch(new URL(origin, "/apple-touch-icon.png"));
            if (bitmap == null) return previous;
            if (Math.max(bitmap.getWidth(), bitmap.getHeight()) > SIZE) {
                float scale = SIZE / (float) Math.max(bitmap.getWidth(), bitmap.getHeight());
                bitmap = Bitmap.createScaledBitmap(bitmap, Math.max(1, Math.round(bitmap.getWidth() * scale)),
                        Math.max(1, Math.round(bitmap.getHeight() * scale)), true);
            }
            try {
                if (cache.isDirectory() || cache.mkdirs()) {
                    File tmp = File.createTempFile("icon-", ".tmp", cache);
                    try {
                        boolean written;
                        try (FileOutputStream out = new FileOutputStream(tmp)) {
                            written = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                        }
                        if (written) tmp.renameTo(file);
                    } finally {
                        tmp.delete();
                    }
                }
            } catch (Exception ignored) { /* the memory cache is still useful */ }
            return bitmap;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Bitmap fetch(URL url) {
        HttpsURLConnection connection = null;
        try {
            connection = (HttpsURLConnection) url.openConnection();
            connection.setConnectTimeout(2500);
            connection.setReadTimeout(2500);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setRequestProperty("Accept", "image/*");
            if (connection.getResponseCode() != 200 || connection.getContentLength() > MAX_BYTES) {
                return null;
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (InputStream in = connection.getInputStream()) {
                byte[] data = new byte[4096];
                long stop = SystemClock.elapsedRealtime() + 3500;
                int n;
                while ((n = in.read(data)) != -1) {
                    if (bytes.size() + n > MAX_BYTES || SystemClock.elapsedRealtime() > stop) return null;
                    bytes.write(data, 0, n);
                }
            }
            byte[] data = bytes.toByteArray();
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, options);
            if (options.outWidth <= 0 || options.outHeight <= 0
                    || options.outWidth > MAX_SIDE || options.outHeight > MAX_SIDE) return null;
            return BitmapFactory.decodeByteArray(data, 0, data.length);
        } catch (Exception ignored) {
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
