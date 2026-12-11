package com.buddyapps.kokerqualizer;

import org.json.JSONObject;
import java.io.IOException;
import java.net.URL;

public final class AlbumArtMatchTests {
    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
    }

    private static void rejected(String address, boolean cover) throws Exception {
        try {
            AlbumArtMatch.secureCatalogUrl(new URL(address), cover);
            throw new AssertionError("Accepted disallowed cover catalog URL " + address);
        } catch (IOException expected) {}
    }

    public static void main(String[] args) throws Exception {
        final String id = "19a8b6e5-f753-36c6-a3c6-189390d09935";
        final String other = "0ea1cbac-44c3-490c-b193-2bb86a53d9bf";
        PlayerQueue.Track t = new PlayerQueue.Track();
        t.title = "Never Gonna Give You Up"; t.artist = "Rick Astley";
        AlbumArtMatch match = AlbumArtMatch.forTrack(t);
        String row = "{\"id\":\"" + id + "\",\"title\":\"" + t.title + "\",\"primary-type\":\"Single\","
                + "\"artist-credit\":[{\"name\":\"Rick Astley\",\"artist\":{\"name\":\"Rick Astley\"}}]}";
        String fmt = "{\"release-groups\":[%s]}";
        check(match.single && match.query().contains("primarytype%3Asingle"), "No album means single-only");
        check(id.equals(match.find(new JSONObject(String.format(fmt, row)))), "Exact single");
        check(match.find(new JSONObject(String.format(fmt, row.replace("Single", "Album")))) == null, "Don't guess albums");
        check(match.find(new JSONObject(String.format(fmt, row.replace("Rick Astley", "Someone Else")))) == null, "Reject wrong artist");
        check(match.find(new JSONObject(String.format(fmt, row + "," + row.replace(id, other)))) == null, "Reject ambiguity");
        check(id.equals(match.find(new JSONObject(String.format(fmt, row + "," + row)))), "Ignore repeated release group");
        t.title = "Song"; t.album = "Décember"; t.artist = "The Artist";
        match = AlbumArtMatch.forTrack(t);
        check(!match.single && !match.query().contains("Song"), "Send album, not track or file path when the tag exists");
        row = row.replace("Never Gonna Give You Up", "December").replace("Rick Astley", "The Artist")
                .replace("Single", "Album");
        check(id.equals(match.find(new JSONObject(String.format(fmt, row)))), "Album accent tolerance");
        t.radio = true;
        check(AlbumArtMatch.forTrack(t) == null, "Never lookup streaming radio");
        t.radio = false; t.podcastId = "episode";
        check(AlbumArtMatch.forTrack(t) == null, "Never lookup podcasts");
        check(AlbumArtMatch.secureCatalogUrl(new URL("http://archive.org/download/a?a=1"), true)
                .toString().equals("https://archive.org/download/a?a=1"), "Upgrade documented archive redirect to TLS");
        check(AlbumArtMatch.secureCatalogUrl(new URL("https://ia123.us.archive.org/a"), true)
                .getHost().equals("ia123.us.archive.org"), "Allow HTTPS archive CDN");
        rejected("https://archive.org.other.test/a", true);
        rejected("https://archive.org@other.test/a", true);
        rejected("http://musicbrainz.org/ws/2/", false);
        rejected("https://archive.org:8080/a", true);
        rejected("http://archive.org:443/a", true);
        rejected("https://archive.org/a", false);
        System.out.println("18 cover matching and routing checks passed.");
    }
}
