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
        JSONObject search = new JSONObject("{\"results\":["
                + "{\"kind\":\"podcast\",\"collectionName\":\"One\",\"collectionId\":11,\"artistName\":\"Creator\",\"feedUrl\":\"https://example.com/one\"},"
                + "{\"kind\":\"podcast\",\"collectionName\":\"Duplicate\",\"collectionId\":12,\"feedUrl\":\"https://example.com/one\"},"
                + "{\"kind\":\"podcast\",\"collectionName\":\"HTTP only\",\"feedUrl\":\"http://example.com/insecure\"},"
                + "{\"kind\":\"podcast\",\"collectionName\":\"Private\",\"feedUrl\":\"https://user:password@example.com/private\"},"
                + "{\"kind\":\"podcast\",\"collectionName\":\"Missing feed\"},"
                + "{\"kind\":\"podcast\",\"trackName\":\"Two\",\"trackId\":22,\"feedUrl\":\"https://example.com/two\"},"
                + "{\"kind\":\"song\",\"trackName\":\"Song\",\"feedUrl\":\"https://example.com/song\"}]}");
        List<PodcastDirectory.Show> shows = PodcastDirectory.parseResults(search);
        require(shows.size() == 2, "Filter missing, unsafe, duplicate and non-podcast results");
        require(shows.get(0).id == 11 && "Creator".equals(shows.get(0).creator), "Read search metadata");
        require(shows.get(1).id == 22 && "Two".equals(shows.get(1).title), "Fallback to track metadata");

        List<Long> ids = PodcastDirectory.parseChartIds(new JSONObject(
                "{\"feed\":{\"results\":[{\"id\":\"22\"},{\"id\":11},{\"id\":\"22\"},{\"id\":\"invalid\"},{\"id\":77}]}}"));
        require(ids.equals(Arrays.asList(22L, 11L, 77L)), "Keep only unique valid chart IDs");
        List<PodcastDirectory.Show> ordered = PodcastDirectory.restoreChartOrder(ids, shows);
        require(ordered.size() == 2 && ordered.get(0).id == 22, "Respect chart order and skip unavailable shows");
        java.util.ArrayList<Long> bigChart = new java.util.ArrayList<>();
        java.util.ArrayList<PodcastDirectory.Show> bigLookup = new java.util.ArrayList<>();
        for (long k = 1; k <= 25; k++) {
            bigChart.add(k);
            bigLookup.add(0, new PodcastDirectory.Show(k, "Show " + k, "", "https://example.com/" + k));
        }
        List<PodcastDirectory.Show> top = PodcastDirectory.restoreChartOrder(bigChart, bigLookup);
        require(top.size() == 20 && top.get(0).id == 1 && top.get(19).id == 20,
                "Discover keeps exactly the top 20 in chart order");
        require(PodcastDirectory.parseResults(new JSONObject("{}")).isEmpty(), "Empty results are safe");
        require(PodcastDirectory.starterShows().size() >= 4, "Instant offline starter list");
        if (args.length == 2) {
            JSONObject realSearch = withFile(args[0]);
            JSONObject realChart = withFile(args[1]);
            require(!PodcastDirectory.parseResults(realSearch).isEmpty(), "Parse recent real search results");
            require(!PodcastDirectory.parseChartIds(realChart).isEmpty(), "Parse recent real chart results");
        }
        System.out.println("Podcast directory tests passed.");
    }

    private static JSONObject withFile(String filename) throws Exception {
        return new JSONObject(new String(Files.readAllBytes(Paths.get(filename)), StandardCharsets.UTF_8));
    }
}
