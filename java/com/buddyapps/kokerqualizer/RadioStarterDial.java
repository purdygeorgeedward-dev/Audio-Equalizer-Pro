package com.buddyapps.kokerqualizer;

import java.util.Arrays;
import java.util.List;

/** Editorial presets. Never written to a listener's Favorites unless they tap the star. */
final class RadioStarterDial {
    private RadioStarterDial() {}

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
        return t;
    }
}
