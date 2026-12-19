package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.drawable.Drawable;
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

    private final Context context;
    private final AssetManager assets;
    private final Map<String, Integer> vectorIds = new HashMap<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> icons = new LruCache<String, Bitmap>(12 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getByteCount(); }
    };
    private final LruCache<String, Bitmap> scaled = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getByteCount(); }
    };
    private final Map<String, List<Result>> resizing = new HashMap<>();
    private final Map<String, List<Result>> waiting = new HashMap<>();
    private final Set<String> missing = new HashSet<>();

    WebDeckIcons(Context ctx) {
        context = ctx;
        assets = ctx.getAssets();
    }

    Drawable vector(String key) {
        Integer id = vectorIds.get(key);
        if (id == null) {
            id = context.getResources().getIdentifier("web_logo_" + key, "drawable", context.getResources().getResourcePackageName(R.string.app_name));
            vectorIds.put(key, id);
        }
        // 2026-12-18: a logo Android can't read no longer crashes the app (beta.54 crashed on the
        // Vimeo logo). The tile keeps its artwork or initials fallback and the logo isn't retried.
        // old: return id == 0 ? null : context.getDrawable(id);
        if (id == 0) return null;
        try {
            return context.getDrawable(id);
        } catch (RuntimeException e) {
            KokerLog.w("WebDeckIcons", "logo web_logo_" + key + " could not be loaded", e);
            vectorIds.put(key, 0);
            return null;
        }
    }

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

    /** Results are delivered on the UI thread; Lanczos work is shared and cached off-thread. */
    void downsample(String key, Bitmap original, int width, int height, Result result) {
        String sizeKey = key + ":" + width + "x" + height;
        Bitmap hit = scaled.get(sizeKey);
        if (hit != null) {
            result.ready(hit);
            return;
        }
        List<Result> listeners = resizing.get(sizeKey);
        if (listeners != null) {
            listeners.add(result);
            return;
        }
        listeners = new ArrayList<>();
        listeners.add(result);
        resizing.put(sizeKey, listeners);
        WORK.execute(() -> {
            int w = original.getWidth(), h = original.getHeight();
            int[] input = new int[w * h];
            original.getPixels(input, 0, w, 0, 0, w, h);
            int[] output = WebLogoResample.downsample(input, w, h, width, height);
            Bitmap bitmap = Bitmap.createBitmap(output, width, height, Bitmap.Config.ARGB_8888);
            bitmap.setDensity(Bitmap.DENSITY_NONE);
            main.post(() -> {
                scaled.put(sizeKey, bitmap);
                List<Result> done = resizing.remove(sizeKey);
                if (done != null) for (Result callback : done) callback.ready(bitmap);
            });
        });
    }

    private Bitmap read(String key) {
        if (!key.matches("[a-z0-9_]+")) return null;
        Bitmap fallback = readAsset("web-deck-vector-fallbacks/" + key + ".png");
        return fallback != null ? fallback : readAsset("web-deck-icons/" + key + ".png");
    }

    private Bitmap readAsset(String path) {
        try (InputStream input = assets.open(path)) {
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
