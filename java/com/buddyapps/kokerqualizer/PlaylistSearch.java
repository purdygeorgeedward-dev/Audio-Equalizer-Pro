package com.buddyapps.kokerqualizer;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** On-device matching; preserves playlist entries first and never changes queue state. */
final class PlaylistSearch {
    private PlaylistSearch() {}
    static final int LIMIT = 150;

    static List<PlayerQueue.Track> find(String query, List<PlayerQueue.Track> queue,
                                       List<PlayerQueue.Track> library) {
        List<PlayerQueue.Track> matches = new ArrayList<>();
        String needle = normalize(query).trim();
        if (needle.isEmpty()) return matches;
        String[] words = needle.split("\\s+");
        Set<String> seen = new HashSet<>();
        append(matches, seen, words, queue);
        append(matches, seen, words, library);
        return matches;
    }

    private static void append(List<PlayerQueue.Track> result, Set<String> seen, String[] words,
                               List<PlayerQueue.Track> pool) {
        if (pool == null) return;
        for (PlayerQueue.Track t : pool) {
            if (result.size() >= LIMIT) return;
            if (t == null || t.radio || !t.podcastId.isEmpty() || t.uri.isEmpty() || seen.contains(t.key())) continue;
            String haystack = normalize(t.title + " " + t.artist + " " + t.album + " " + t.fileName);
            boolean matched = true;
            for (String word : words) if (!haystack.contains(word)) { matched = false; break; }
            if (matched) { seen.add(t.key()); result.add(t); }
        }
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }
}
