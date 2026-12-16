package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import android.util.AtomicFile;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Internet radio station list from Radio Browser (2026-12-07).
 *
 * <p>Read Dec 7 2026 on api.radio-browser.info: the API is free and "You may use it in free and
 * non free software". It asks clients to find servers with a DNS lookup of
 * all.api.radio-browser.info, to send a descriptive User-Agent, and to call /json/url/{uuid} for
 * every station the user plays. Search parameters and field names are from the API's published
 * spec (apis.io copy, read the same day).
 *
 * <p>Stations only play; nothing is recorded or saved. Call the network methods off the
 * main thread.
 */
final class RadioDirectory {
    private RadioDirectory() {}

    private static final String DNS_NAME = "all.api.radio-browser.info";
    private static final int TIMEOUT_MS = 12000;
    // 2026-12-14: radio station logos back, from each station's listing in Radio Browser (owner: "Use the radio station logos from that free source.")
    private static final int MAX_LOGO_BYTES = 512 * 1024;
    private static final int POPULAR_LIMIT = 100;
    private static final long POPULAR_TTL_MS = 24L * 3600_000L;
    private static final int MAX_DISK_LOGO_BYTES = 128 * 1024;
    private static final long MAX_LOGO_CACHE_BYTES = 16L * 1024 * 1024;
    private static final int MAX_LOGO_SIDE = 512;
    private static final ExecutorService PREFETCH = Executors.newSingleThreadExecutor();
    private static long prefetchedAt;
    private static final LruCache<String, Bitmap> LOGOS = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    /** Logo URLs that failed, so a dead logo is not fetched again on every scroll. */
    private static final Set<String> BAD_LOGOS = Collections.synchronizedSet(new LinkedHashSet<String>());

    private static List<String> servers;
    private static long serversAt;

    static String userAgent(Context ctx) {
        String v = "1";
        try {
            v = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName;
        } catch (Throwable ignored) {}
        // 2026-12-14 renamed to Audio Everything Pro; old: return "AudioEqualizerPro/" + v + " (Android)";
        return "AudioEverythingPro/" + v + " (Android)";
    }

    /** Server host names from the DNS lookup, in random order. Cached for an hour. */
    static synchronized List<String> servers() throws Exception {
        if (servers != null && !servers.isEmpty() && System.currentTimeMillis() - serversAt < 3600_000L) {
            return servers;
        }
        List<String> out = new ArrayList<>();
        InetAddress[] all = InetAddress.getAllByName(DNS_NAME);
        Set<String> seen = new LinkedHashSet<>();
        for (InetAddress a : all) {
            String host = a.getCanonicalHostName();
            // A failed reverse lookup gives back the bare address, which has no valid certificate.
            if (host == null || host.equals(a.getHostAddress())) continue;
            if (seen.add(host.toLowerCase(Locale.ROOT))) out.add(host);
        }
        if (out.isEmpty()) throw new java.io.IOException("No radio directory server found");
        Collections.shuffle(out);
        servers = out;
        serversAt = System.currentTimeMillis();
        return out;
    }

    /** GET a path on the first server that answers. */
    private static String get(Context ctx, String pathAndQuery) throws Exception {
        Exception last = null;
        for (String host : servers()) {
            try {
                return fetchText(ctx, "https://" + host + pathAndQuery);
            } catch (Exception e) {
                last = e;
            }
        }
        synchronized (RadioDirectory.class) { servers = null; }
        throw last != null ? last : new java.io.IOException("Radio directory unreachable");
    }

    private static String fetchText(Context ctx, String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(TIMEOUT_MS);
            c.setReadTimeout(TIMEOUT_MS);
            c.setRequestProperty("User-Agent", userAgent(ctx));
            c.setRequestProperty("Accept", "application/json");
            int code = c.getResponseCode();
            if (code / 100 != 2) throw new java.io.IOException("HTTP " + code);
            try (InputStream in = c.getInputStream()) {
                return new String(readAll(in, 8 * 1024 * 1024), "UTF-8");
            }
        } finally {
            c.disconnect();
        }
    }

    private static byte[] readAll(InputStream in, int max) throws java.io.IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[16 * 1024];
        int n;
        while ((n = in.read(buf)) > 0) {
            bo.write(buf, 0, n);
            if (bo.size() > max) throw new java.io.IOException("Response too large");
        }
        return bo.toByteArray();
    }

    /**
     * Stations whose name matches {@code query}, or whose genre tag matches when the name finds
     * few. An empty query lists the most-voted stations. Broken stations are left out.
     */
    static List<PlayerQueue.Track> search(Context ctx, String query, int limit) throws Exception {
        String q = query == null ? "" : query.trim();
        String common = "&hidebroken=true&order=votes&reverse=true&limit=" + limit;
        List<PlayerQueue.Track> out = new ArrayList<>();
        if (q.isEmpty()) {
            out.addAll(parse(get(ctx, "/json/stations/search?offset=0" + common)));
            return out;
        }
        String enc = URLEncoder.encode(q, "UTF-8");
        out.addAll(parse(get(ctx, "/json/stations/search?name=" + enc + common)));
        if (out.size() < limit / 2) {
            for (PlayerQueue.Track t : parse(get(ctx, "/json/stations/search?tag=" + enc.toLowerCase(Locale.ROOT) + common))) {
                boolean dup = false;
                for (PlayerQueue.Track o : out) if (o.stationUuid.equals(t.stationUuid)) { dup = true; break; }
                if (!dup) out.add(t);
            }
        }
        return out;
    }

    private static AtomicFile popularFile(Context ctx) {
        return new AtomicFile(new File(ctx.getCacheDir(), "radio-popular.json.gz"));
    }

    /** Offline snapshot, never includes audio or the listener's Favorites. */
    static List<PlayerQueue.Track> cachedPopular(Context ctx) {
        try (FileInputStream file = popularFile(ctx).openRead();
             GZIPInputStream zip = new GZIPInputStream(file)) {
            return limitPopular(parse(new String(readAll(zip, 2 * 1024 * 1024), "UTF-8")));
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private static List<PlayerQueue.Track> limitPopular(List<PlayerQueue.Track> rows) {
        return new ArrayList<>(rows.subList(0, Math.min(rows.size(), POPULAR_LIMIT)));
    }

    /** Refresh on Radio browse at most once daily; stale results remain usable offline. */
    static List<PlayerQueue.Track> refreshPopular(Context ctx, List<PlayerQueue.Track> cached) {
        AtomicFile file = popularFile(ctx);
        if (!cached.isEmpty() && System.currentTimeMillis() - file.getBaseFile().lastModified() < POPULAR_TTL_MS)
            return cached;
        try {
            String json = get(ctx, "/json/stations/search?hidebroken=true&order=votes&reverse=true&limit=" + POPULAR_LIMIT);
            List<PlayerQueue.Track> rows = limitPopular(parse(json));
            if (rows.isEmpty()) return cached;
            byte[] raw = json.getBytes("UTF-8");
            if (raw.length > 2 * 1024 * 1024) return rows;
            // Compress the small directory response, using an atomic replacement for crash safety.
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (GZIPOutputStream zip = new GZIPOutputStream(bytes)) {
                zip.write(raw);
            }
            FileOutputStream out = null;
            try {
                out = file.startWrite();
                out.write(bytes.toByteArray());
                file.finishWrite(out);
            } catch (Exception e) {
                if (out != null) file.failWrite(out);
            }
            return rows;
        } catch (Exception ignored) {
            return cached;
        }
    }

    /** Disk-only prefetch on a separate worker: searches and playback are never queued behind it. */
    static synchronized void prefetchPopular(Context ctx, List<PlayerQueue.Track> rows) {
        if (rows.isEmpty() || System.currentTimeMillis() - prefetchedAt < POPULAR_TTL_MS) return;
        prefetchedAt = System.currentTimeMillis();
        Context app = ctx.getApplicationContext();
        List<PlayerQueue.Track> copy = new ArrayList<>(RadioStarterDial.stations());
        copy.addAll(rows);
        PREFETCH.execute(() -> {
            for (PlayerQueue.Track t : copy) {
                String url = logoAddress(app, t);
                if (url == null || url.isEmpty()) continue;
                File existing = logoFile(app, url);
                if (existing != null && existing.isFile()) continue;
                if (logoFailed(url)) continue;
                Bitmap b = downloadLogo(app, url);
                if (b != null) {
                    try { saveDiskLogo(app, url, b); }
                    catch (RuntimeException ignored) {}
                    finally { b.recycle(); }
                }
            }
        });
    }

    static List<PlayerQueue.Track> parse(String json) {
        List<PlayerQueue.Track> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                PlayerQueue.Track t = new PlayerQueue.Track();
                t.radio = true;
                t.stationUuid = o.optString("stationuuid", "");
                t.title = o.optString("name", "").trim();
                String u = o.optString("url_resolved", "");
                if (u.isEmpty()) u = o.optString("url", "");
                t.uri = u.trim();
                if (t.uri.isEmpty() || t.title.isEmpty()) continue;
                t.favicon = o.optString("favicon", "").trim();  // 2026-12-14: station logo address
                t.genre = firstTags(o.optString("tags", ""));
                t.location = location(o.optString("state", ""), o.optString("countrycode", ""), o.optString("country", ""));
                t.codec = o.optString("codec", "");
                t.bitrate = o.optInt("bitrate", 0);
                t.artist = t.genre;
                out.add(t);
            }
        } catch (Exception ignored) {}
        return out;
    }

    /** "jazz,smooth jazz,lounge" → "Jazz, Smooth Jazz". */
    static String firstTags(String tags) {
        if (tags == null || tags.trim().isEmpty()) return "";
        String[] parts = tags.split(",");
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (String p : parts) {
            String t = p.trim();
            if (t.isEmpty()) continue;
            if (b.length() > 0) b.append(", ");
            b.append(titleCase(t));
            if (++n == 2) break;
        }
        return b.toString();
    }

    private static String titleCase(String s) {
        StringBuilder b = new StringBuilder(s.length());
        boolean up = true;
        for (char ch : s.toCharArray()) {
            b.append(up ? Character.toUpperCase(ch) : ch);
            up = ch == ' ' || ch == '-' || ch == '/';
        }
        return b.toString();
    }

    static String location(String state, String countryCode, String country) {
        String st = state == null ? "" : state.trim();
        String cc = countryCode == null ? "" : countryCode.trim().toUpperCase(Locale.ROOT);
        if (cc.isEmpty() && country != null) cc = country.trim();
        if (!st.isEmpty() && !cc.isEmpty()) return st + ", " + cc;
        return st.isEmpty() ? cc : st;
    }

    /**
     * Tells the directory a station was played (its requested practice) and returns the stream
     * address it gives back, or null to use the one we already have.
     */
    static String click(Context ctx, String stationUuid) {
        if (stationUuid == null || stationUuid.isEmpty()) return null;
        try {
            JSONObject o = new JSONObject(get(ctx, "/json/url/" + URLEncoder.encode(stationUuid, "UTF-8")));
            if (o.optBoolean("ok", false)) {
                String u = o.optString("url", "");
                return u.isEmpty() ? null : u;
            }
        } catch (Exception ignored) {}
        return null;
    }

    // ---------------------------------------------------------------------------------------------
    // Logo lookup (2026-12-14): stations with no logo address (the built-in starter list, Favorites
    // saved before beta.32) are looked up once in Radio Browser by name, and the logo of the listing
    // that streams the same address is kept (owner: "I'm not getting station logos." / "Yes").
    // ---------------------------------------------------------------------------------------------

    private static final String LOOKUP_PREFS = "radio_logo_lookup";
    private static final long LOOKUP_RETRY_MS = 7L * 24 * 3600_000L;
    private static final java.util.Map<String, String> LOOKED =
            Collections.synchronizedMap(new java.util.HashMap<String, String>());

    /**
     * The station's logo address: its own, or one found earlier by {@link #findLogoAddress}.
     * "" when it has none; null when it hasn't been looked up yet.
     */
    static String logoAddress(Context ctx, PlayerQueue.Track t) {
        if (t == null) return "";
        // Prefer the known station artwork before reading a saved (possibly dead)
        // favicon or the negative directory cache, including on upgrades.
        String published = RadioStarterDial.publishedLogo(t);
        if (!published.isEmpty()) return published;
        if (t.favicon != null && !t.favicon.isEmpty()) return t.favicon;
        if (t.uri == null || t.uri.isEmpty()) return "";
        String hit = LOOKED.get(t.uri);
        if (hit != null) return hit;
        android.content.SharedPreferences p = ctx.getSharedPreferences(LOOKUP_PREFS, Context.MODE_PRIVATE);
        if (p.contains(t.uri)) {
            String v = p.getString(t.uri, "");
            long at = p.getLong("at|" + t.uri, 0L);
            if (!v.isEmpty() || System.currentTimeMillis() - at < LOOKUP_RETRY_MS) {
                LOOKED.put(t.uri, v);
                return v;
            }
        }
        return null;
    }

    /**
     * Looks the station up in Radio Browser when it has no logo address. Returns the address, or ""
     * when none matches. A network failure isn't remembered, so it is tried again later. Call off
     * the main thread.
     */
    static String findLogoAddress(Context ctx, PlayerQueue.Track t) {
        return findLogoAddress(ctx, t, false);
    }

    /**
     * 2026-12-14: with {@code onSelect}, a station picked to play that has no logo is looked up again
     * even when an earlier lookup found none, and a logo that failed to load is fetched again
     * (owner: "Every time the user selects a station and it doesn't have a logo, GET THE LOGO!!!!!!!!!!!").
     */
    static String findLogoAddress(Context ctx, PlayerQueue.Track t, boolean onSelect) {
        String known = logoAddress(ctx, t);
        if (onSelect && known != null && !known.isEmpty()) BAD_LOGOS.remove(known);
        if (onSelect && known != null && known.isEmpty() && t != null && t.uri != null && !t.uri.isEmpty()
                && (t.favicon == null || t.favicon.isEmpty())) known = null;
        if (known != null) return known;
        String found;
        try {
            found = lookupLogo(ctx, t);
        } catch (Throwable e) {
            return "";
        }
        LOOKED.put(t.uri, found);
        ctx.getSharedPreferences(LOOKUP_PREFS, Context.MODE_PRIVATE).edit()
                .putString(t.uri, found).putLong("at|" + t.uri, System.currentTimeMillis()).apply();
        return found;
    }

    /** Same stream address first; otherwise a listing with the same name word on the same stream host. */
    private static String lookupLogo(Context ctx, PlayerQueue.Track t) throws Exception {
        String want = normalizeStream(t.uri);
        String wantHost = streamHost(t.uri);
        String title = t.title == null ? "" : t.title.trim();
        String word = title.split("\\s+")[0];
        List<String> queries = new ArrayList<>();
        if (!title.isEmpty()) queries.add(title);
        if (!word.isEmpty() && !word.equalsIgnoreCase(title)) queries.add(word);
        String sameHost = "";
        for (String q : queries) {
            String json = get(ctx, "/json/stations/search?name=" + URLEncoder.encode(q, "UTF-8")
                    + "&order=votes&reverse=true&limit=50");
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                String fav = o.optString("favicon", "").trim();
                if (fav.isEmpty()) continue;
                String u1 = o.optString("url", ""), u2 = o.optString("url_resolved", "");
                if (want.equals(normalizeStream(u1)) || want.equals(normalizeStream(u2))) return fav;
                String name = o.optString("name", "").toLowerCase(Locale.ROOT);
                if (sameHost.isEmpty() && !wantHost.isEmpty() && name.contains(word.toLowerCase(Locale.ROOT))
                        && (wantHost.equals(streamHost(u1)) || wantHost.equals(streamHost(u2)))) sameHost = fav;
            }
        }
        return sameHost;
    }

    private static String normalizeStream(String u) {
        if (u == null) return "";
        String s = u.trim().toLowerCase(Locale.ROOT);
        int q = s.indexOf('?');
        if (q >= 0) s = s.substring(0, q);
        if (s.startsWith("https://")) s = s.substring(8);
        else if (s.startsWith("http://")) s = s.substring(7);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private static String streamHost(String u) {
        String s = normalizeStream(u);
        int slash = s.indexOf('/');
        if (slash >= 0) s = s.substring(0, slash);
        int colon = s.indexOf(':');
        if (colon >= 0) s = s.substring(0, colon);
        return s;
    }

    // ---------------------------------------------------------------------------------------------
    // Station logos (2026-12-14): directory/publisher artwork, compressed on disk and sized in memory.
    // ---------------------------------------------------------------------------------------------

    // Small list thumbnails and the larger Now Playing image have separate memory keys.
    private static String logoKey(String url, int px) { return (px <= 256 ? "thumb|" : "cover|") + url; }

    static Bitmap cachedLogo(String url) {
        return url == null || url.isEmpty() ? null : LOGOS.get(logoKey(url, 256));
    }

    static boolean logoFailed(String url) { return url == null || url.isEmpty() || BAD_LOGOS.contains(url); }

    private static File logoFolder(Context ctx) { return new File(ctx.getCacheDir(), "radio-logos"); }

    private static File logoFile(Context ctx, String url) {
        try {
            byte[] hash = java.security.MessageDigest.getInstance("SHA-256").digest(url.getBytes("UTF-8"));
            StringBuilder name = new StringBuilder();
            for (byte b : hash) name.append(String.format(Locale.ROOT, "%02x", b & 255));
            return new File(logoFolder(ctx), name + ".img");
        } catch (Exception e) { return null; }
    }

    private static synchronized Bitmap diskLogo(Context ctx, String url) {
        File f = logoFile(ctx, url);
        if (f == null || !f.isFile()) return null;
        Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
        if (b == null) { f.delete(); return null; }
        f.setLastModified(System.currentTimeMillis());
        return b;
    }

    private static Bitmap limitSide(Bitmap b, int side) {
        int max = Math.max(b.getWidth(), b.getHeight());
        if (max <= side) return b;
        Bitmap scaled = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * side / (float) max)),
                Math.max(1, Math.round(b.getHeight() * side / (float) max)), true);
        return scaled;
    }

    /** Only compressed raster artwork, hard-capped per entry and for the whole disk directory. */
    private static synchronized void saveDiskLogo(Context ctx, String url, Bitmap b) {
        File f = logoFile(ctx, url);
        if (f == null || (!f.getParentFile().isDirectory() && !f.getParentFile().mkdirs())) return;
        // Numeric quality values are not equivalent across codecs. Compare real byte counts
        // at each reasonable quality setting; never use JPEG for an alpha-bearing logo.
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] best = null;
        if (b.compress(Bitmap.CompressFormat.PNG, 100, bytes) && bytes.size() <= MAX_DISK_LOGO_BYTES)
            best = bytes.toByteArray();
        Bitmap.CompressFormat[] formats = b.hasAlpha()
                ? new Bitmap.CompressFormat[]{Bitmap.CompressFormat.WEBP}
                : new Bitmap.CompressFormat[]{Bitmap.CompressFormat.WEBP, Bitmap.CompressFormat.JPEG};
        for (int quality : new int[]{86, 72, 56}) {
            for (Bitmap.CompressFormat format : formats) {
                bytes.reset();
                if (b.compress(format, quality, bytes) && bytes.size() <= MAX_DISK_LOGO_BYTES
                        && (best == null || bytes.size() < best.length))
                    best = bytes.toByteArray();
            }
            if (best != null) break;
        }
        if (best == null) return;
        AtomicFile atomic = new AtomicFile(f);
        FileOutputStream out = null;
        try {
            out = atomic.startWrite();
            out.write(best);
            atomic.finishWrite(out);
        } catch (Exception e) {
            if (out != null) atomic.failWrite(out);
            return;
        }
        BAD_LOGOS.remove(url);
        File[] files = logoFolder(ctx).listFiles((dir, name) -> name.endsWith(".img"));
        if (files == null) return;
        Arrays.sort(files, (a, z) -> Long.compare(a.lastModified(), z.lastModified()));
        long total = 0;
        for (File entry : files) total += entry.length();
        for (File entry : files) {
            if (total <= MAX_LOGO_CACHE_BYTES) break;
            long size = entry.length();
            if (entry.delete()) total -= size;
        }
    }

    /** Downloads one raster (not audio), preserving up to 512 px for Now Playing. */
    private static Bitmap downloadLogo(Context ctx, String url) {
        if (url == null || url.isEmpty()) return null;
        String lower = url.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) { BAD_LOGOS.add(url); return null; }
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", userAgent(ctx));
            if (c.getResponseCode() / 100 != 2) throw new java.io.IOException();
            byte[] data;
            try (InputStream in = c.getInputStream()) { data = readAll(in, MAX_LOGO_BYTES); }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            if (o.outWidth <= 0 || o.outHeight <= 0) throw new java.io.IOException();
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2L) >= MAX_LOGO_SIDE) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            Bitmap decoded = BitmapFactory.decodeByteArray(data, 0, data.length, o2);
            if (decoded == null) throw new java.io.IOException();
            Bitmap b = limitSide(decoded, MAX_LOGO_SIDE);
            if (b != decoded) decoded.recycle();
            return b;
        } catch (Throwable e) {
            BAD_LOGOS.add(url);
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /** Read compressed disk artwork before contacting its host. Call off the main thread. */
    static Bitmap loadLogo(Context ctx, String url, int px) {
        if (url == null || url.isEmpty()) return null;
        String key = logoKey(url, px);
        Bitmap hit = LOGOS.get(key);
        if (hit != null) return hit;
        Bitmap b = diskLogo(ctx, url);
        if (b == null) {
            if (logoFailed(url)) return null;
            b = downloadLogo(ctx, url);
            if (b == null) return null;
            try { saveDiskLogo(ctx, url, b); } catch (RuntimeException ignored) {}
        }
        Bitmap scaled = limitSide(b, px <= 256 ? 256 : MAX_LOGO_SIDE);
        if (scaled != b) b.recycle();
        LOGOS.put(key, scaled);
        return scaled;
    }
}
