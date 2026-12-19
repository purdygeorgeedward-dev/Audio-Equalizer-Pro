package com.buddyapps.kokerqualizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Preloaded Web lower-deck shortcuts. Brand names and URLs are not localizable. */
final class WebDeckSites {
    enum Category { ALL, NEWS, MUSIC, FILM_TV, VIDEO, SPORTS, FREE_LIBRARY, INTERNATIONAL, AUDIOBOOKS }

    static final class Site {
        final Category category;
        final String name;
        final String url;

        Site(Category category, String name, String url) {
            this.category = category;
            this.name = name;
            this.url = url;
        }
    }

    static final List<Site> ALL = Collections.unmodifiableList(Arrays.asList(
        new Site(Category.VIDEO, "YouTube", "https://www.youtube.com/"),
        new Site(Category.MUSIC, "Suno", "https://suno.com/explore"),
        new Site(Category.VIDEO, "Vimeo", "https://vimeo.com/watch"),
        new Site(Category.VIDEO, "Twitch", "https://www.twitch.tv/"),
        new Site(Category.MUSIC, "SoundCloud", "https://soundcloud.com/"),
        new Site(Category.MUSIC, "Bandcamp", "https://bandcamp.com/"),
        new Site(Category.VIDEO, "Dailymotion", "https://www.dailymotion.com/"),
        new Site(Category.FILM_TV, "Netflix", "https://www.netflix.com/"),
        new Site(Category.FILM_TV, "Hulu", "https://www.hulu.com/"),
        new Site(Category.FILM_TV, "Disney+", "https://www.disneyplus.com/"),
        new Site(Category.MUSIC, "Apple Music", "https://music.apple.com/"),
        new Site(Category.MUSIC, "Spotify", "https://open.spotify.com/"),
        new Site(Category.MUSIC, "YouTube Music", "https://music.youtube.com/"),
        new Site(Category.MUSIC, "Amazon Music", "https://music.amazon.com/"),
        new Site(Category.MUSIC, "Pandora", "https://www.pandora.com/"),
        new Site(Category.MUSIC, "Deezer", "https://www.deezer.com/"),
        new Site(Category.MUSIC, "TIDAL", "https://listen.tidal.com/"),
        new Site(Category.MUSIC, "Qobuz", "https://play.qobuz.com/"),
        new Site(Category.MUSIC, "Audiomack", "https://audiomack.com/"),
        new Site(Category.MUSIC, "Beatport", "https://www.beatport.com/"),
        new Site(Category.MUSIC, "Jamendo", "https://www.jamendo.com/"),
        new Site(Category.MUSIC, "JioSaavn", "https://www.jiosaavn.com/"),
        new Site(Category.VIDEO, "TED", "https://www.ted.com/talks"),
        new Site(Category.FILM_TV, "Prime Video", "https://www.primevideo.com/"),
        new Site(Category.FILM_TV, "HBO Max", "https://www.hbomax.com/"),
        new Site(Category.FILM_TV, "Peacock", "https://www.peacocktv.com/"),
        new Site(Category.FILM_TV, "Paramount+", "https://www.paramountplus.com/"),
        new Site(Category.FILM_TV, "Apple TV", "https://tv.apple.com/"),
        new Site(Category.FILM_TV, "Crunchyroll", "https://www.crunchyroll.com/"),
        new Site(Category.FILM_TV, "MUBI", "https://mubi.com/"),
        new Site(Category.FREE_LIBRARY, "Tubi", "https://tubitv.com/"),
        new Site(Category.FREE_LIBRARY, "Pluto TV", "https://pluto.tv/"),
        new Site(Category.FREE_LIBRARY, "The Roku Channel", "https://therokuchannel.roku.com/"),
        new Site(Category.FREE_LIBRARY, "Plex", "https://watch.plex.tv/"),
        new Site(Category.FREE_LIBRARY, "Xumo Play", "https://play.xumo.com/"),
        new Site(Category.FREE_LIBRARY, "Sling Freestream", "https://www.sling.com/freestream"),
        new Site(Category.FREE_LIBRARY, "PBS", "https://www.pbs.org/video/"),
        new Site(Category.FREE_LIBRARY, "Kanopy", "https://www.kanopy.com/"),
        new Site(Category.FREE_LIBRARY, "Hoopla", "https://www.hoopladigital.com/"),
        new Site(Category.FREE_LIBRARY, "Internet Archive", "https://archive.org/details/movies"),
        new Site(Category.VIDEO, "TikTok", "https://www.tiktok.com/"),
        new Site(Category.VIDEO, "Instagram", "https://www.instagram.com/"),
        new Site(Category.VIDEO, "Facebook", "https://www.facebook.com/"),
        new Site(Category.VIDEO, "Reddit", "https://www.reddit.com/"),
        new Site(Category.VIDEO, "Rumble", "https://rumble.com/"),
        new Site(Category.VIDEO, "Kick", "https://kick.com/"),
        new Site(Category.VIDEO, "Bilibili", "https://www.bilibili.com/"),
        new Site(Category.VIDEO, "Niconico", "https://www.nicovideo.jp/"),
        new Site(Category.SPORTS, "ESPN", "https://www.espn.com/watch/"),
        new Site(Category.SPORTS, "DAZN", "https://www.dazn.com/"),
        new Site(Category.SPORTS, "Fubo", "https://www.fubo.tv/"),
        new Site(Category.SPORTS, "YouTube TV", "https://tv.youtube.com/"),
        new Site(Category.SPORTS, "NBA League Pass", "https://www.nba.com/watch/league-pass"),
        new Site(Category.SPORTS, "MLB.TV", "https://www.mlb.com/tv"),
        new Site(Category.SPORTS, "NHL.com", "https://www.nhl.com/video/"),
        new Site(Category.SPORTS, "NFL+", "https://www.nfl.com/plus/"),
        new Site(Category.SPORTS, "UFC Fight Pass", "https://ufcfightpass.com/"),
        new Site(Category.SPORTS, "FloSports", "https://www.flosports.tv/"),
        new Site(Category.INTERNATIONAL, "Rakuten Viki", "https://www.viki.com/"),
        new Site(Category.INTERNATIONAL, "WeTV", "https://wetv.vip/"),
        new Site(Category.INTERNATIONAL, "iQIYI", "https://www.iq.com/"),
        new Site(Category.INTERNATIONAL, "Viu", "https://www.viu.com/"),
        new Site(Category.INTERNATIONAL, "Rakuten TV", "https://www.rakuten.tv/"),
        new Site(Category.INTERNATIONAL, "ITVX", "https://www.itv.com/watch"),
        new Site(Category.INTERNATIONAL, "Channel 4", "https://www.channel4.com/"),
        new Site(Category.INTERNATIONAL, "ARTE", "https://www.arte.tv/"),
        new Site(Category.INTERNATIONAL, "France.tv", "https://www.france.tv/"),
        new Site(Category.INTERNATIONAL, "ZDF", "https://www.zdf.de/"),
        new Site(Category.MUSIC, "Udio", "https://www.udio.com/"),
        new Site(Category.AUDIOBOOKS, "LibriVox", "https://librivox.org/"),
        new Site(Category.AUDIOBOOKS, "Audible", "https://www.audible.com/"),
        new Site(Category.MUSIC, "Naxos Music Library", "https://www.naxosmusiclibrary.com/"),
        new Site(Category.MUSIC, "nugs.net", "https://www.nugs.net/"),
        new Site(Category.FILM_TV, "The Criterion Channel", "https://www.criterionchannel.com/"),
        new Site(Category.INTERNATIONAL, "BBC iPlayer", "https://www.bbc.co.uk/iplayer"),
        new Site(Category.INTERNATIONAL, "CBC Gem", "https://gem.cbc.ca/"),
        new Site(Category.INTERNATIONAL, "ABC iview", "https://iview.abc.net.au/"),
        new Site(Category.INTERNATIONAL, "SBS On Demand", "https://www.sbs.com.au/ondemand/"),
        new Site(Category.FILM_TV, "Fandango at Home", "https://athome.fandango.com/"),
        new Site(Category.INTERNATIONAL, "ViX", "https://vix.com/"),
        new Site(Category.INTERNATIONAL, "Globoplay", "https://globoplay.globo.com/"),
        new Site(Category.INTERNATIONAL, "JioHotstar", "https://www.hotstar.com/in"),
        new Site(Category.INTERNATIONAL, "Sony LIV", "https://www.sonyliv.com/"),
        new Site(Category.INTERNATIONAL, "ZEE5", "https://www.zee5.com/"),
        new Site(Category.INTERNATIONAL, "ABEMA", "https://abema.tv/"),
        new Site(Category.INTERNATIONAL, "TVer", "https://tver.jp/"),
        new Site(Category.INTERNATIONAL, "U-NEXT", "https://video.unext.jp/"),
        new Site(Category.VIDEO, "Youku", "https://www.youku.com/"),
        new Site(Category.FILM_TV, "Nebula", "https://nebula.tv/"),
        new Site(Category.FILM_TV, "Dropout", "https://watch.dropout.tv/"),
        new Site(Category.FILM_TV, "Curiosity Stream", "https://curiositystream.com/"),
        new Site(Category.FILM_TV, "Shudder", "https://www.shudder.com/"),
        new Site(Category.FILM_TV, "BritBox", "https://www.britbox.com/us/"),
        new Site(Category.FILM_TV, "Movies Anywhere", "https://moviesanywhere.com/welcome"),
        new Site(Category.MUSIC, "Veeps", "https://veeps.com/"),
        new Site(Category.VIDEO, "CHZZK", "https://chzzk.naver.com/"),
        new Site(Category.INTERNATIONAL, "TVNZ+", "https://www.tvnz.co.nz/"),
        new Site(Category.INTERNATIONAL, "Filmin", "https://www.filmin.es/"),
        new Site(Category.FREE_LIBRARY, "National Film Board of Canada", "https://www.nfb.ca/"),
        new Site(Category.VIDEO, "NASA+", "https://plus.nasa.gov/"),
        new Site(Category.NEWS, "CNN", "https://www.cnn.com/videos"),
        new Site(Category.NEWS, "DW", "https://www.dw.com/en/live-tv/s-100825")
    ));

    static List<Site> search(String query) {
        return search(query, Category.ALL);
    }

    static List<Site> search(String query, Category category) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty() && category == Category.ALL) return ALL;
        List<Site> matches = new ArrayList<>();
        for (Site site : ALL) {
            if (category != Category.ALL && category != site.category) continue;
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
