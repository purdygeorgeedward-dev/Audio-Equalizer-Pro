package com.buddyapps.kokerqualizer;

import java.net.URI;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class WebDeckSitesTests {
    public static void main(String[] args) {
        require(WebDeckSites.ALL.size() == 100, "eligible shortcuts are retained");
        Set<String> names = new HashSet<>();
        Set<String> urls = new HashSet<>();
        Set<String> iconKeys = new HashSet<>();
        for (WebDeckSites.Site site : WebDeckSites.ALL) {
            URI url = URI.create(site.url);
            require("https".equals(url.getScheme()) && url.getHost() != null
                    && url.getUserInfo() == null && url.getFragment() == null,
                    "valid HTTPS destination for " + site.name);
            require(names.add(site.name.toLowerCase(Locale.ROOT)), "unique label " + site.name);
            require(urls.add(site.url), "unique URL " + site.url);
            require(iconKeys.add(WebDeckSites.iconKey(site.name)), "unique bundled icon key for " + site.name);
        }
        for (String name : new String[]{"NPR", "iHeart", "TuneIn", "Radio Garden", "SomaFM", "KROQ",
                "WFMU", "Pocket Casts", "Apple Podcasts", "Radiolab", "This American Life", "Podbean"}) {
            require(WebDeckSites.search(name).isEmpty(), "excluded from Web: " + name);
        }
        require(WebDeckSites.ALL.get(0).name.equals("YouTube") && WebDeckSites.ALL.get(1).name.equals("Suno"),
                "keep the approved first tiles");
        require(WebDeckSites.search("  ").size() == 100, "clear search shows the entire catalog");
        require(WebDeckSites.search("yOuTuBe").size() == 3, "find YouTube variants");
        require(WebDeckSites.search("tubitv.com").get(0).name.equals("Tubi"), "search by host");
        require(WebDeckSites.search("Suno").get(0).url.equals("https://suno.com/explore"), "Suno Explore");
        require(WebDeckSites.search("not-a-media-site.example").isEmpty(), "no match does not show other links");
        System.out.println("Web Deck: 100 HTTPS destinations, unique icon keys, exclusions and search checks passed.");
    }

    private static void require(boolean pass, String check) {
        if (!pass) throw new AssertionError(check);
    }
}
