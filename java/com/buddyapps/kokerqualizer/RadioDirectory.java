package com.buddyapps.kokerqualizer;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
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
}
