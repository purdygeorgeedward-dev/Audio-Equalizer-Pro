package com.buddyapps.kokerqualizer;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URL;
import java.net.URLEncoder;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Match a release group conservatively; remixes and unrelated same-name artists are not guesses. */
final class AlbumArtMatch {
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SPACE = Pattern.compile("\\s+");
    private static final Pattern MBID = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    final String title, artist;
    final boolean single;

    private AlbumArtMatch(String title, String artist, boolean single) {
        this.title = title;
        this.artist = artist;
        this.single = single;
    }

    static AlbumArtMatch forTrack(PlayerQueue.Track t) {
        if (t == null || t.radio || !t.podcastId.isEmpty()) return null;
        String artist = t.artist == null ? "" : t.artist.trim();
        String album = t.album == null ? "" : t.album.trim();
        String track = t.title == null ? "" : t.title.trim();
        boolean single = !known(album);
        String selected = single ? track : album;
        if (!known(artist) || !known(selected) || artist.length() > 220 || selected.length() > 220)
            return null;
        return new AlbumArtMatch(selected, artist, single);
    }

    private static boolean known(String s) {
        return !s.isEmpty() && !s.equalsIgnoreCase("unknown") && !s.equalsIgnoreCase("<unknown>");
    }

    String key() { return (single ? "S" : "R") + '\n' + clean(artist) + '\n' + clean(title); }

    String query() throws java.io.UnsupportedEncodingException {
        String q = "releasegroup:" + quote(title) + " AND artist:" + quote(artist);
        if (single) q += " AND primarytype:single";
        return URLEncoder.encode(q, "UTF-8");
    }

    // The archive sometimes supplies HTTP links. Upgrade only its known hosts;
    // never follow a cleartext request or send catalog queries to another host.
    static URL secureCatalogUrl(URL url, boolean cover) throws IOException {
        String host = url.getHost().toLowerCase(Locale.ROOT);
        boolean trustedHost = cover ? host.equals("coverartarchive.org") || host.equals("archive.org")
                || host.endsWith(".archive.org") : host.equals("musicbrainz.org");
        if (!trustedHost || url.getUserInfo() != null
                || (url.getPort() != -1 && url.getPort() != 443))
            throw new IOException("Unexpected catalog destination");
        if ("https".equals(url.getProtocol())) return url;
        if (cover && "http".equals(url.getProtocol()) && url.getPort() == -1)
            return new URL("https", host, url.getFile());
        throw new IOException("Unexpected catalog protocol");
    }

    private static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    String find(JSONObject data) {
        JSONArray groups = data.optJSONArray("release-groups");
        if (groups == null) return null;
        String matched = null;
        for (int i = 0; i < groups.length(); i++) {
            JSONObject g = groups.optJSONObject(i);
            if (g == null || !clean(g.optString("title")).equals(clean(title))) continue;
            if (single && !"single".equalsIgnoreCase(g.optString("primary-type"))) continue;
            JSONArray credited = g.optJSONArray("artist-credit");
            if (credited == null) continue;
            StringBuilder names = new StringBuilder();
            boolean sameArtist = false;
            for (int k = 0; k < credited.length(); k++) {
                JSONObject entry = credited.optJSONObject(k);
                if (entry == null) continue;
                names.append(entry.optString("name")).append(entry.optString("joinphrase"));
                JSONObject tag = entry.optJSONObject("artist");
                if (credited.length() == 1 && tag != null && clean(tag.optString("name")).equals(clean(artist)))
                    sameArtist = true;
            }
            if (!sameArtist && !clean(names.toString()).equals(clean(artist))) continue;
            String id = g.optString("id");
            if (!MBID.matcher(id).matches()) continue;
            if (matched != null && !matched.equals(id)) return null;
            matched = id;
        }
        return matched;
    }

    private static String clean(String text) {
        return SPACE.matcher(MARKS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD))
                .replaceAll("").trim().toLowerCase(Locale.ROOT)).replaceAll(" ");
    }
}
