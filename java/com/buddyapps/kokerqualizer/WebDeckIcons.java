package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Offline artwork for the preset sites. Never contacts a website or reads the old favicon cache. */
final class WebDeckIcons {
    interface Result { void ready(Bitmap bitmap); }
    static final int ARTWORK_PX = 512;
    private static final ExecutorService WORK = Executors.newFixedThreadPool(2);

    private final AssetManager assets;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> icons = new LruCache<String, Bitmap>(12 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getByteCount(); }
    };
    private final Map<String, List<Result>> waiting = new HashMap<>();
    private final Set<String> missing = new HashSet<>();

    WebDeckIcons(Context ctx) { assets = ctx.getAssets(); }

    /** On the main thread; a missing image keeps the grid's crisp text fallback. */
    void load(String key, Result result) {
        Bitmap found = icons.get(key);
        if (found != null) {
            result.ready(found);
            return;
        }
        if (missing.contains(key)) return;
        List<Result> listeners = waiting.get(key);
        if (listeners != null) {
            if (listeners.size() < 20) listeners.add(result);
            return;
        }
        listeners = new ArrayList<>();
        listeners.add(result);
        waiting.put(key, listeners);
        WORK.execute(() -> {
            Bitmap bitmap = read(key);
            main.post(() -> {
                if (bitmap != null) icons.put(key, bitmap);
                else missing.add(key);
                List<Result> done = waiting.remove(key);
                if (done != null) for (Result callback : done) callback.ready(bitmap);
            });
        });
    }

    private Bitmap read(String key) {
        if (!key.matches("[a-z0-9_]+")) return null;
        try (InputStream input = assets.open("web-deck-icons/" + key + ".png")) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inScaled = false;
            Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
            if (bitmap == null || bitmap.getWidth() > ARTWORK_PX || bitmap.getHeight() > ARTWORK_PX
                    || Math.min(bitmap.getWidth(), bitmap.getHeight()) < 24) return null;
            bitmap.setDensity(Bitmap.DENSITY_NONE);
            return bitmap;
        } catch (IOException ignored) {
            return null;
        }
    }
}
