package com.buddyapps.kokerqualizer;

import org.json.JSONObject;
import java.util.Arrays;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/** Host checks for the discovery model; no UI, network, or account required. */
public final class PodcastDirectoryTests {
    private static void require(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    public static void main(String[] args) throws Exception {
        // 2026-12-11: the directory is now Podcast Index; the Apple search and chart checks were removed
        // with the Apple code.
        JSONObject search = new JSONObject("{\"status\":\"true\",\"feeds\":["
                + "{\"id\":11,\"title\":\"One\",\"author\":\"Creator\",\"url\":\"https://example.com/one\"},"
                + "{\"id\":12,\"title\":\"Duplicate\",\"url\":\"https://example.com/one\"},"
                + "{\"id\":13,\"title\":\"Plain http\",\"ownerName\":\"Owner\",\"url\":\"http://example.com/plain\"},"
                + "{\"id\":14,\"title\":\"Private\",\"url\":\"https://user:password@example.com/private\"},"
                + "{\"id\":15,\"title\":\"Missing feed\"},"
                + "{\"id\":16,\"url\":\"https://example.com/untitled\"},"
                + "{\"id\":17,\"title\":\"Not a web link\",\"url\":\"ftp://example.com/feed\"},"
                + "{\"id\":22,\"title\":\"Two\",\"author\":\"\",\"url\":\"https://example.com/two\"}]}");
        List<PodcastDirectory.Show> shows = PodcastDirectory.parseFeeds(search, 40);
        require(shows.size() == 3, "Keep titled http/https feeds, drop duplicates, credentials and missing feeds");
        require(shows.get(0).id == 11 && "Creator".equals(shows.get(0).creator), "Read search metadata");
        require(shows.get(1).id == 13 && "Owner".equals(shows.get(1).creator), "Creator falls back to owner name");
        require(shows.get(2).id == 22 && "Two".equals(shows.get(2).title), "Read later results");
        require(PodcastDirectory.parseFeeds(search, 2).size() == 2, "Respect the result limit");
        java.util.ArrayList<String> rows = new java.util.ArrayList<>();
        for (int k = 1; k <= 25; k++) rows.add("{\"id\":" + k + ",\"title\":\"Show " + k + "\",\"url\":\"https://example.com/" + k + "\"}");
        List<PodcastDirectory.Show> top = PodcastDirectory.parseFeeds(
                new JSONObject("{\"feeds\":[" + String.join(",", rows) + "]}"), PodcastDirectory.CHART_SIZE);
        require(top.size() == 20 && top.get(0).id == 1 && top.get(19).id == 20,
                "Popular keeps exactly the top 20 in order");
        require(PodcastDirectory.parseFeeds(new JSONObject("{}"), 40).isEmpty(), "Empty results are safe");
        require("abaf71c02050c31e4d4e6b08c1625173af0445ba".equals(
                PodcastDirectory.authHash("key", "secret", "1700000000")), "Authorization is sha1(key+secret+time) hex");
        PodcastDirectory.configure("", "", "test");
        require(!PodcastDirectory.available(), "No key means not set up");
        List<PodcastDirectory.Show> featured = PodcastDirectory.featuredShows();
        require(featured.size() == 21, "Curated shows are available without loading the chart");
        require(featured.get(2).title.equals("Double Toasted Podcast")
                && featured.get(3).title.equals("Lore") && featured.get(4).title.equals("The Moth"),
                "New Featured choices appear in the first six");
        require(featured.stream().anyMatch(show -> show.title.equals("A Way with Words")),
                "A Way with Words is in the full Featured list");
        require(featured.stream().anyMatch(show -> show.title.equals("Area 52"))
                && featured.stream().anyMatch(show -> show.title.startsWith("American Alchemy")),
                "Both new shows are in Featured");
        require(featured.stream().anyMatch(show -> show.title.equals("The Best of Coast to Coast AM")),
                "The official public Coast to Coast AM show is in Featured");
        require(featured.stream().allMatch(show -> show.feed.startsWith("https://")),
                "Only HTTPS publisher URLs in Featured");
        if (args.length == 2) {
            JSONObject realSearch = withFile(args[0]);
            JSONObject realChart = withFile(args[1]);
            require(!PodcastDirectory.parseFeeds(realSearch, 40).isEmpty(), "Parse recent real search results");
            require(!PodcastDirectory.parseFeeds(realChart, 40).isEmpty(), "Parse recent real trending results");
        }
        System.out.println("Podcast directory tests passed.");
    }

    private static JSONObject withFile(String filename) throws Exception {
        return new JSONObject(new String(Files.readAllBytes(Paths.get(filename)), StandardCharsets.UTF_8));
    }
}
