package com.buddyapps.kokerqualizer;

import java.net.URI;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class WebDeckSitesTests {
    public static void main(String[] args) {
        require(WebDeckSites.ALL.size() == 100, "all 100 approved shortcuts are included");
        int[] groups = new int[10];
        Set<String> names = new HashSet<>();
        Set<String> urls = new HashSet<>();
        for (WebDeckSites.Site site : WebDeckSites.ALL) {
            URI url = URI.create(site.url);
            require("https".equals(url.getScheme()) && url.getHost() != null
                    && url.getUserInfo() == null && url.getFragment() == null,
                    "valid HTTPS destination for " + site.name);
            require(names.add(site.name.toLowerCase(Locale.ROOT)), "unique label " + site.name);
            require(urls.add(site.url), "unique URL " + site.url);
            groups[site.group]++;
        }
        for (int group : groups) require(group == 10, "ten entries per category");
        require(WebDeckSites.search("  ").size() == 100, "clear search shows the entire catalog");
        require(WebDeckSites.search("yOuTuBe").size() == 3, "find YouTube variants");
        require(WebDeckSites.search("tubitv.com").get(0).name.equals("Tubi"), "search by host");
        require(WebDeckSites.search("Suno").get(0).url.equals("https://suno.com/explore"), "Suno Explore");
        require(WebDeckSites.search("not-a-media-site.example").isEmpty(), "no match does not show other links");
        System.out.println("Web Deck: 100 unique HTTPS destinations and search checks passed.");
    }

    private static void require(boolean pass, String check) {
        if (!pass) throw new AssertionError(check);
    }
}
