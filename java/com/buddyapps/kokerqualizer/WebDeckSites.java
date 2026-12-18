package com.buddyapps.kokerqualizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Preloaded Web lower-deck shortcuts. Brand names and URLs are not localizable. */
final class WebDeckSites {
    static final class Site {
        final String name;
        final String url;

        Site(String name, String url) {
            this.name = name;
            this.url = url;
        }
    }

    static final List<Site> ALL = Collections.unmodifiableList(Arrays.asList(
        new Site("YouTube", "https://www.youtube.com/"),
        new Site("Suno", "https://suno.com/explore"),
        new Site("Vimeo", "https://vimeo.com/watch"),
        new Site("Twitch", "https://www.twitch.tv/"),
        new Site("SoundCloud", "https://soundcloud.com/"),
        new Site("Bandcamp", "https://bandcamp.com/"),
        new Site("Dailymotion", "https://www.dailymotion.com/"),
        new Site("Netflix", "https://www.netflix.com/"),
        new Site("Hulu", "https://www.hulu.com/"),
        new Site("Disney+", "https://www.disneyplus.com/"),
        new Site("Apple Music", "https://music.apple.com/"),
        new Site("Spotify", "https://open.spotify.com/"),
        new Site("YouTube Music", "https://music.youtube.com/"),
        new Site("Amazon Music", "https://music.amazon.com/"),
        new Site("Pandora", "https://www.pandora.com/"),
        new Site("Deezer", "https://www.deezer.com/"),
        new Site("TIDAL", "https://listen.tidal.com/"),
        new Site("Qobuz", "https://play.qobuz.com/"),
        new Site("Audiomack", "https://audiomack.com/"),
        new Site("Beatport", "https://www.beatport.com/"),
        new Site("Jamendo", "https://www.jamendo.com/"),
        new Site("JioSaavn", "https://www.jiosaavn.com/"),
        new Site("TED", "https://www.ted.com/talks"),
        new Site("Prime Video", "https://www.primevideo.com/"),
        new Site("HBO Max", "https://www.hbomax.com/"),
        new Site("Peacock", "https://www.peacocktv.com/"),
        new Site("Paramount+", "https://www.paramountplus.com/"),
        new Site("Apple TV", "https://tv.apple.com/"),
        new Site("Crunchyroll", "https://www.crunchyroll.com/"),
        new Site("MUBI", "https://mubi.com/"),
        new Site("Tubi", "https://tubitv.com/"),
        new Site("Pluto TV", "https://pluto.tv/"),
        new Site("The Roku Channel", "https://therokuchannel.roku.com/"),
        new Site("Plex", "https://watch.plex.tv/"),
        new Site("Xumo Play", "https://play.xumo.com/"),
        new Site("Sling Freestream", "https://www.sling.com/freestream"),
        new Site("PBS", "https://www.pbs.org/video/"),
        new Site("Kanopy", "https://www.kanopy.com/"),
        new Site("Hoopla", "https://www.hoopladigital.com/"),
        new Site("Internet Archive", "https://archive.org/details/movies"),
        new Site("TikTok", "https://www.tiktok.com/"),
        new Site("Instagram", "https://www.instagram.com/"),
        new Site("Facebook", "https://www.facebook.com/"),
        new Site("Reddit", "https://www.reddit.com/"),
        new Site("Rumble", "https://rumble.com/"),
        new Site("Kick", "https://kick.com/"),
        new Site("Bilibili", "https://www.bilibili.com/"),
        new Site("Niconico", "https://www.nicovideo.jp/"),
        new Site("ESPN", "https://www.espn.com/watch/"),
        new Site("DAZN", "https://www.dazn.com/"),
        new Site("Fubo", "https://www.fubo.tv/"),
        new Site("YouTube TV", "https://tv.youtube.com/"),
        new Site("NBA League Pass", "https://www.nba.com/watch/league-pass"),
        new Site("MLB.TV", "https://www.mlb.com/tv"),
        new Site("NHL.com", "https://www.nhl.com/video/"),
        new Site("NFL+", "https://www.nfl.com/plus/"),
        new Site("UFC Fight Pass", "https://ufcfightpass.com/"),
        new Site("FloSports", "https://www.flosports.tv/"),
        new Site("Rakuten Viki", "https://www.viki.com/"),
        new Site("WeTV", "https://wetv.vip/"),
        new Site("iQIYI", "https://www.iq.com/"),
        new Site("Viu", "https://www.viu.com/"),
        new Site("Rakuten TV", "https://www.rakuten.tv/"),
        new Site("ITVX", "https://www.itv.com/watch"),
        new Site("Channel 4", "https://www.channel4.com/"),
        new Site("ARTE", "https://www.arte.tv/"),
        new Site("France.tv", "https://www.france.tv/"),
        new Site("ZDF", "https://www.zdf.de/"),
        new Site("Udio", "https://www.udio.com/"),
        new Site("LibriVox", "https://librivox.org/"),
        new Site("Audible", "https://www.audible.com/"),
        new Site("Naxos Music Library", "https://www.naxosmusiclibrary.com/"),
        new Site("nugs.net", "https://www.nugs.net/"),
        new Site("The Criterion Channel", "https://www.criterionchannel.com/"),
        new Site("BBC iPlayer", "https://www.bbc.co.uk/iplayer"),
        new Site("CBC Gem", "https://gem.cbc.ca/"),
        new Site("ABC iview", "https://iview.abc.net.au/"),
        new Site("SBS On Demand", "https://www.sbs.com.au/ondemand/"),
        new Site("Fandango at Home", "https://athome.fandango.com/"),
        new Site("ViX", "https://vix.com/"),
        new Site("Globoplay", "https://globoplay.globo.com/"),
        new Site("JioHotstar", "https://www.hotstar.com/in"),
        new Site("Sony LIV", "https://www.sonyliv.com/"),
        new Site("ZEE5", "https://www.zee5.com/"),
        new Site("ABEMA", "https://abema.tv/"),
        new Site("TVer", "https://tver.jp/"),
        new Site("U-NEXT", "https://video.unext.jp/"),
        new Site("Youku", "https://www.youku.com/"),
        new Site("Nebula", "https://nebula.tv/"),
        new Site("Dropout", "https://watch.dropout.tv/"),
        new Site("Curiosity Stream", "https://curiositystream.com/"),
        new Site("Shudder", "https://www.shudder.com/"),
        new Site("BritBox", "https://www.britbox.com/us/"),
        new Site("Movies Anywhere", "https://moviesanywhere.com/welcome"),
        new Site("Veeps", "https://veeps.com/"),
        new Site("CHZZK", "https://chzzk.naver.com/"),
        new Site("TVNZ+", "https://www.tvnz.co.nz/"),
        new Site("Filmin", "https://www.filmin.es/"),
        new Site("National Film Board of Canada", "https://www.nfb.ca/"),
        new Site("NASA+", "https://plus.nasa.gov/")
    ));

    static List<Site> search(String query) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) return ALL;
        List<Site> matches = new ArrayList<>();
        for (Site site : ALL) {
            if (site.name.toLowerCase(Locale.ROOT).contains(needle)
                    || site.url.substring(8).toLowerCase(Locale.ROOT).contains(needle)) matches.add(site);
        }
        return matches;
    }

    static String iconKey(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    }

    private WebDeckSites() {}
}
