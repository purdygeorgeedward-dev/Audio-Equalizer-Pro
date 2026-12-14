package com.buddyapps.kokerqualizer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Podcast search and the popular list, text metadata and public feed links only.
 *
 * 2026-12-11: the Apple directory (search, lookup and the U.S. chart) was replaced with Podcast Index
 * (https://podcastindex.org/, "The core, categorized index will always be available for free, for any
 * use", read Dec 11, 2026). Its API needs a key and secret; the build puts them in from the
 * PODCASTINDEX_API_KEY and PODCASTINDEX_API_SECRET secrets, never in the source. Without them,
 * search and the popular list report that they are not set up. No artwork comes from the directory.
 */
final class PodcastDirectory {
    private static final String API = "https://api.podcastindex.org/api/1.0/";
    static final int CHART_SIZE = 20;
    private static final int MAX_BYTES = 1024 * 1024;

    // 2026-12-14 renamed to Audio Everything Pro; old: private static volatile String apiKey = "", apiSecret = "", userAgent = "AudioEqualizerPro";
    private static volatile String apiKey = "", apiSecret = "", userAgent = "AudioEverythingPro";

    /** Sets the Podcast Index credentials and the User-Agent the API asks for. */
    static void configure(String key, String secret, String agent) {
        apiKey = key == null ? "" : key.trim();
        apiSecret = secret == null ? "" : secret.trim();
        if (agent != null && !agent.trim().isEmpty()) userAgent = agent.trim();
    }

    /** True when this build has Podcast Index credentials. */
    static boolean available() { return !apiKey.isEmpty() && !apiSecret.isEmpty(); }

    static final class Show {
        final long id;
        final String title, creator, feed;
        Show(long id, String title, String creator, String feed) {
            this.id = id;
            this.title = title;
            this.creator = creator;
            this.feed = feed;
        }
    }

    static List<Show> featuredShows() {
        return Arrays.asList(
                new Show(0, "The Joe Rogan Experience", "Joe Rogan", "https://feeds.megaphone.fm/GLT1412515089"),
                new Show(0, "The Daily", "The New York Times", "https://feeds.simplecast.com/Sl5CSM3S"),
                new Show(0, "Double Toasted Podcast", "Korey Coleman", "https://feeds.megaphone.fm/ROOSTER1625237948"),
                new Show(0, "Lore", "Aaron Mahnke", "https://rss.libsyn.com/shows/65267/destinations/259905.xml"),
                new Show(0, "The Moth", "The Moth", "https://f.prxu.org/themoth/feed-rss.xml"),
                new Show(0, "The Vergecast", "The Verge", "https://feeds.megaphone.fm/vergecast"),
                new Show(0, "Area 52", "Chris Ramsay", "https://feeds.megaphone.fm/CYSRR7375513505"),
                new Show(0, "American Alchemy with Jesse Michels", "Jesse Michels", "https://feeds.megaphone.fm/jessemichels"),
                new Show(0, "The Best of Coast to Coast AM", "iHeartPodcasts and Coast to Coast AM",
                        "https://www.omnycontent.com/d/playlist/e73c998e-6e60-432f-8610-ae210140c5b1/"
                                + "61c1535a-56bb-431a-ad6b-ae2b00350f5c/b95f0c24-c199-4939-b52c-ae2b00350f65/podcast.rss"),
                new Show(0, "Radiolab", "WNYC Studios", "https://feeds.simplecast.com/EmVW7VGp"),
                new Show(0, "A Way with Words", "A Way with Words", "https://feeds.megaphone.fm/awww"),
                new Show(0, "Wait Wait… Don’t Tell Me!", "NPR", "https://feeds.npr.org/344098539/podcast.xml"),
                new Show(0, "All Songs Considered", "NPR", "https://feeds.npr.org/g-s1-111189/podcast.xml"),
                new Show(0, "Coverville", "Brian Ibbott", "https://feeds.feedburner.com/coverville"),
                new Show(0, "World Cafe Words and Music", "NPR", "https://feeds.npr.org/510008/podcast.xml"),
                new Show(0, "Up First from NPR", "NPR", "https://feeds.npr.org/510318/podcast.xml"),
                new Show(0, "Think from KERA", "KERA", "https://feeds.feedburner.com/KERA-Think"),
                new Show(0, "This Week in Tech", "TWiT", "https://feeds.twit.tv/twit.xml"),
                new Show(0, "Planet Money", "NPR", "https://feeds.npr.org/510289/podcast.xml"),
                new Show(0, "Crime Junkie", "Audiochuck", "https://feeds.simplecast.com/qm_9xx0g"),
                new Show(0, "The Indicator from Planet Money", "NPR", "https://feeds.npr.org/510325/podcast.xml"));
    }

    static List<Show> search(String term) throws IOException, JSONException {
        return parseFeeds(fetch("search/byterm?max=40&clean&q=" + URLEncoder.encode(term, "UTF-8")), 40);
    }

    static List<Show> popular() throws IOException, JSONException {
        List<Show> shows = parseFeeds(fetch("podcasts/trending?max=40&lang=en"), CHART_SIZE);
        if (shows.isEmpty()) throw new IOException("No trending podcasts");
        return shows;
    }

    /** Reads a Podcast Index "feeds" array; keeps public http/https feed links, no duplicates. */
    static List<Show> parseFeeds(JSONObject payload, int limit) {
        List<Show> shows = new ArrayList<>();
        JSONArray rows = payload.optJSONArray("feeds");
        if (rows == null) return shows;
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < rows.length() && shows.size() < limit; i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null) continue;
            String title = row.optString("title").trim();
            if (title.isEmpty()) continue;
            String feed;
            try {
                feed = PodcastFeed.webUrl(row.optString("url")).toExternalForm();
            } catch (IOException e) {
                continue;
            }
            if (!seen.add(feed)) continue;
            String creator = row.optString("author").trim();
            if (creator.isEmpty()) creator = row.optString("ownerName").trim();
            shows.add(new Show(row.optLong("id", 0), title, creator, feed));
        }
        return shows;
    }

    /** sha1(key + secret + unix time) in lower-case hex, as the Podcast Index docs give it. */
    static String authHash(String key, String secret, String unixTime) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-1")
                    .digest((key + secret + unixTime).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) hex.append(String.format(Locale.ROOT, "%02x", b & 0xff));
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static JSONObject fetch(String path) throws IOException, JSONException {
        if (!available()) throw new IOException("Podcast Index is not set up in this build");
        HttpURLConnection connection = (HttpURLConnection) new URL(API + path).openConnection();
        connection.setConnectTimeout(6000);
        connection.setReadTimeout(6000);
        connection.setInstanceFollowRedirects(false);
        String now = Long.toString(System.currentTimeMillis() / 1000L);
        connection.setRequestProperty("User-Agent", userAgent);
        connection.setRequestProperty("X-Auth-Key", apiKey);
        connection.setRequestProperty("X-Auth-Date", now);
        connection.setRequestProperty("Authorization", authHash(apiKey, apiSecret, now));
        connection.setRequestProperty("Accept", "application/json");
        try {
            int status = connection.getResponseCode();
            if (status != 200) throw new IOException("Podcast directory returned HTTP " + status);
            try (InputStream body = connection.getInputStream()) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                for (int n; (n = body.read(buffer)) != -1;) {
                    if (bytes.size() + n > MAX_BYTES) throw new IOException("Podcast directory response too large");
                    bytes.write(buffer, 0, n);
                }
                return new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            }
        } finally {
            connection.disconnect();
        }
    }
}
