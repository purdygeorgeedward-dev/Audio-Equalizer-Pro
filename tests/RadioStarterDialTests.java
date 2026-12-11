package com.buddyapps.kokerqualizer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RadioStarterDialTests {
    public static void main(String[] args) {
        List<PlayerQueue.Track> rows = RadioStarterDial.stations();
        if (rows.size() != 9) throw new AssertionError("Expected nine curated stations");
        Set<String> titles = new HashSet<>(), urls = new HashSet<>();
        for (PlayerQueue.Track t : rows) {
            if (!t.radio || !t.uri.startsWith("https://") || !titles.add(t.title)
                    || !urls.add(t.uri) || t.genre.isEmpty() || t.location.isEmpty())
                throw new AssertionError("Invalid starter station " + t.title);
        }
        for (String name : new String[]{"BBC World Service", "FIP", "Radio Paradise",
                "SomaFM Indie Pop Rocks!", "KERA 90.1", "KXT 91.7"})
            if (!titles.contains(name)) throw new AssertionError("Missing " + name);
        rows.get(0).title = "Edited Favorite";
        if (RadioStarterDial.stations().get(0).title.equals("Edited Favorite"))
            throw new AssertionError("Preset state leaked into a fresh starter list");
        System.out.println("Radio starter dial tests passed");
    }
}
