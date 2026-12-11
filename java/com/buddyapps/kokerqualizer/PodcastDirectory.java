package com.buddyapps.kokerqualizer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.net.ssl.HttpsURLConnection;

/** Text metadata and public feed links only. No artwork, audio or previews from the directory. */
final class PodcastDirectory {
    private static final String INDEX = "https://itunes.apple.com/";
    private static final String CHART = "https://rss.marketingtools.apple.com/api/v2/us/podcasts/top/25/podcasts.json";
    static final int CHART_SIZE = 20;
    private static final int MAX_BYTES = 1024 * 1024;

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
        return parseResults(fetch(INDEX + "search?media=podcast&entity=podcast&country=US&limit=40&term="
                + URLEncoder.encode(term, "UTF-8")));
    }

    static List<Show> popular() throws IOException, JSONException {
        List<Long> ids = parseChartIds(fetch(CHART));
        if (ids.isEmpty()) throw new IOException("No podcast chart entries");
        StringBuilder joined = new StringBuilder();
        for (long id : ids) {
            if (joined.length() > 0) joined.append(',');
            joined.append(id);
        }
        List<Show> shows = parseResults(fetch(INDEX + "lookup?country=US&entity=podcast&id=" + joined));
        List<Show> ordered = restoreChartOrder(ids, shows);
        if (ordered.isEmpty()) throw new IOException("No public feeds for the chart");
        return ordered;
    }

    static List<Long> parseChartIds(JSONObject payload) {
        List<Long> ids = new ArrayList<>();
        JSONObject feed = payload.optJSONObject("feed");
        if (feed == null) return ids;
        JSONArray rows = feed.optJSONArray("results");
        if (rows == null) return ids;
        for (int i = 0; i < rows.length() && ids.size() < 25; i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null) continue;
            long id = row.optLong("id", 0);
            if (id > 0 && !ids.contains(id)) ids.add(id);
        }
        return ids;
    }

    static List<Show> restoreChartOrder(List<Long> ids, List<Show> shows) {
        Map<Long, Show> byId = new HashMap<>();
        for (Show show : shows) byId.put(show.id, show);
        List<Show> ordered = new ArrayList<>();
        for (long id : ids) {
            Show show = byId.get(id);
            if (show != null) {
                ordered.add(show);
                if (ordered.size() == CHART_SIZE) break;
            }
        }
        return ordered;
    }

    static List<Show> parseResults(JSONObject payload) {
        List<Show> shows = new ArrayList<>();
        JSONArray rows = payload.optJSONArray("results");
        if (rows == null) return shows;
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < rows.length() && shows.size() < 40; i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null || !"podcast".equals(row.optString("kind"))) continue;
            String title = row.optString("collectionName").trim();
            if (title.isEmpty()) title = row.optString("trackName").trim();
            if (title.isEmpty()) continue;
            String feed;
            try {
                URL url = new URL(row.optString("feedUrl").trim());
                if (!"https".equalsIgnoreCase(url.getProtocol()) || url.getHost().isEmpty()
                        || url.getUserInfo() != null) continue;
                feed = url.toExternalForm();
            } catch (IOException e) {
                continue;
            }
            if (!seen.add(feed)) continue;
            shows.add(new Show(row.optLong("collectionId", row.optLong("trackId", 0)),
                    title, row.optString("artistName").trim(), feed));
        }
        return shows;
    }

    private static JSONObject fetch(String address) throws IOException, JSONException {
        HttpsURLConnection connection = (HttpsURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(6000);
        connection.setReadTimeout(6000);
        connection.setInstanceFollowRedirects(false);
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
