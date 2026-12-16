package com.buddyapps.kokerqualizer;

import java.util.Arrays;
import java.util.List;

/** Editorial presets. Never written to a listener's Favorites unless they tap the star. */
final class RadioStarterDial {
    private RadioStarterDial() {}

    // Official KROQ station artwork from its Audacy page. Use the published raster
    // image rather than relying on directory entries with missing/broken favicons.
    private static final String KROQ_LOGO =
            "https://images.castfire.com/image/647/0/0/0/0-8014739.jpg?crop=1%3A1%2Coffset-y0&size=small&width=220";

    /** Also covers existing Favorites using the direct or manifest stream address. */
    static String publishedLogo(PlayerQueue.Track t) {
        if (t == null || !t.radio || t.uri == null) return "";
        try {
            java.net.URI uri = new java.net.URI(t.uri.trim());
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    || !"live.amperwave.net".equalsIgnoreCase(uri.getHost())) return "";
            String path = uri.getPath();
            if ("/direct/audacy-kroqfmaac-imc".equals(path)
                    || "/manifest/audacy-kroqfmaac-imc".equals(path)) return KROQ_LOGO;
        } catch (java.net.URISyntaxException ignored) {}
        return "";
    }

    static List<PlayerQueue.Track> stations() {
        return Arrays.asList(
                station("KROQ 106.7", "Los Angeles, US", "Alternative rock", "https://live.amperwave.net/direct/audacy-kroqfmaac-imc", "AAC", 0),
                station("SomaFM Indie Pop Rocks!", "San Francisco, US", "Indie pop", "https://ice1.somafm.com/indiepop-128-mp3", "MP3", 128),
                station("KEXP 90.3", "Seattle, US", "Eclectic music", "https://kexp.streamguys1.com/kexp160.aac", "AAC", 160),
                station("KERA 90.1", "Dallas, US", "Public news & talk", "https://kera-ice.streamguys1.com/keralive", "MP3", 64),
                station("KXT 91.7", "Dallas, US", "Music discovery", "https://kera-ice.streamguys1.com/kxtlive128", "MP3", 128),
                station("BBC World Service", "United Kingdom", "International news", "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service", "MP3", 0),
                station("FIP", "France", "Eclectic music", "https://icecast.radiofrance.fr/fip-midfi.mp3?id=radiofrance", "MP3", 128),
                station("Radio Paradise", "Internet radio", "Eclectic music", "https://stream.radioparadise.com/mp3-192", "MP3", 192),
                station("Jazz24", "Seattle, US", "Jazz", "https://knkx-live-a.edge.audiocdn.com/6285_256k", "AAC", 256));
    }

    private static PlayerQueue.Track station(String title, String location, String genre,
                                             String url, String codec, int bitrate) {
        PlayerQueue.Track t = new PlayerQueue.Track();
        t.radio = true;
        t.title = title;
        t.location = location;
        t.genre = genre;
        t.artist = genre;
        t.uri = url;
        t.codec = codec;
        t.bitrate = bitrate;
        t.favicon = publishedLogo(t);
        return t;
    }
}
