package com.buddyapps.kokerqualizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Preloaded Web lower-deck shortcuts. Brand names and URLs are not localizable. */
final class WebDeckSites {
    static final class Site {
        final int group;
        final String name;
        final String url;

        Site(int group, String name, String url) {
            this.group = group;
            this.name = name;
            this.url = url;
        }
    }

    static final List<Site> ALL = Collections.unmodifiableList(Arrays.asList(
        // 1–10
        new Site(0, "YouTube", "https://www.youtube.com/"),
        new Site(0, "Spotify", "https://open.spotify.com/"),
        new Site(0, "Suno", "https://suno.com/explore"),
        new Site(0, "YouTube Music", "https://music.youtube.com/"),
        new Site(0, "SoundCloud", "https://soundcloud.com/"),
        new Site(0, "Apple Music", "https://music.apple.com/"),
        new Site(0, "Bandcamp", "https://bandcamp.com/"),
        new Site(0, "Twitch", "https://www.twitch.tv/"),
        new Site(0, "NPR", "https://www.npr.org/"),
        new Site(0, "iHeart", "https://www.iheart.com/"),
        // 11–20
        new Site(1, "Amazon Music", "https://music.amazon.com/"),
        new Site(1, "Pandora", "https://www.pandora.com/"),
        new Site(1, "Deezer", "https://www.deezer.com/"),
        new Site(1, "TIDAL", "https://listen.tidal.com/"),
        new Site(1, "Qobuz", "https://play.qobuz.com/"),
        new Site(1, "Mixcloud", "https://www.mixcloud.com/"),
        new Site(1, "Audiomack", "https://audiomack.com/"),
        new Site(1, "Beatport", "https://www.beatport.com/"),
        new Site(1, "Jamendo", "https://www.jamendo.com/"),
        new Site(1, "JioSaavn", "https://www.jiosaavn.com/"),
        // 21–30
        new Site(2, "TuneIn", "https://tunein.com/"),
        new Site(2, "Radio Garden", "https://radio.garden/"),
        new Site(2, "SomaFM", "https://somafm.com/"),
        new Site(2, "Radio Paradise", "https://radioparadise.com/"),
        new Site(2, "KEXP", "https://www.kexp.org/"),
        new Site(2, "KCRW", "https://www.kcrw.com/"),
        new Site(2, "KUT", "https://www.kut.org/"),
        new Site(2, "KERA", "https://www.keranews.org/"),
        new Site(2, "AccuRadio", "https://www.accuradio.com/"),
        new Site(2, "SiriusXM", "https://player.siriusxm.com/"),
        // 31–40
        new Site(3, "Apple Podcasts", "https://podcasts.apple.com/"),
        new Site(3, "Pocket Casts", "https://play.pocketcasts.com/"),
        new Site(3, "Podbean", "https://www.podbean.com/"),
        new Site(3, "Castbox", "https://castbox.fm/"),
        new Site(3, "Podcast Addict", "https://podcastaddict.com/"),
        new Site(3, "Player FM", "https://player.fm/"),
        new Site(3, "Listen Notes", "https://www.listennotes.com/"),
        new Site(3, "TED", "https://www.ted.com/talks"),
        new Site(3, "This American Life", "https://www.thisamericanlife.org/archive"),
        new Site(3, "Radiolab", "https://radiolab.org/"),
        // 41–50
        new Site(4, "Netflix", "https://www.netflix.com/"),
        new Site(4, "Prime Video", "https://www.primevideo.com/"),
        new Site(4, "Disney+", "https://www.disneyplus.com/"),
        new Site(4, "Hulu", "https://www.hulu.com/"),
        new Site(4, "HBO Max", "https://www.hbomax.com/"),
        new Site(4, "Peacock", "https://www.peacocktv.com/"),
        new Site(4, "Paramount+", "https://www.paramountplus.com/"),
        new Site(4, "Apple TV", "https://tv.apple.com/"),
        new Site(4, "Crunchyroll", "https://www.crunchyroll.com/"),
        new Site(4, "MUBI", "https://mubi.com/"),
        // 51–60
        new Site(5, "Tubi", "https://tubitv.com/"),
        new Site(5, "Pluto TV", "https://pluto.tv/"),
        new Site(5, "The Roku Channel", "https://therokuchannel.roku.com/"),
        new Site(5, "Plex", "https://watch.plex.tv/"),
        new Site(5, "Xumo Play", "https://play.xumo.com/"),
        new Site(5, "Sling Freestream", "https://www.sling.com/freestream"),
        new Site(5, "PBS", "https://www.pbs.org/video/"),
        new Site(5, "Kanopy", "https://www.kanopy.com/"),
        new Site(5, "Hoopla", "https://www.hoopladigital.com/"),
        new Site(5, "Internet Archive", "https://archive.org/details/movies"),
        // 61–70
        new Site(6, "Vimeo", "https://vimeo.com/watch"),
        new Site(6, "Dailymotion", "https://www.dailymotion.com/"),
        new Site(6, "TikTok", "https://www.tiktok.com/"),
        new Site(6, "Instagram", "https://www.instagram.com/"),
        new Site(6, "Facebook", "https://www.facebook.com/"),
        new Site(6, "Reddit", "https://www.reddit.com/"),
        new Site(6, "Rumble", "https://rumble.com/"),
        new Site(6, "Kick", "https://kick.com/"),
        new Site(6, "Bilibili", "https://www.bilibili.com/"),
        new Site(6, "Niconico", "https://www.nicovideo.jp/"),
        // 71–80
        new Site(7, "ESPN", "https://www.espn.com/watch/"),
        new Site(7, "DAZN", "https://www.dazn.com/"),
        new Site(7, "Fubo", "https://www.fubo.tv/"),
        new Site(7, "YouTube TV", "https://tv.youtube.com/"),
        new Site(7, "NBA League Pass", "https://www.nba.com/watch/league-pass"),
        new Site(7, "MLB.TV", "https://www.mlb.com/tv"),
        new Site(7, "NHL.com", "https://www.nhl.com/video/"),
        new Site(7, "NFL+", "https://www.nfl.com/plus/"),
        new Site(7, "UFC Fight Pass", "https://ufcfightpass.com/"),
        new Site(7, "FloSports", "https://www.flosports.tv/"),
        // 81–90
        new Site(8, "Rakuten Viki", "https://www.viki.com/"),
        new Site(8, "WeTV", "https://wetv.vip/"),
        new Site(8, "iQIYI", "https://www.iq.com/"),
        new Site(8, "Viu", "https://www.viu.com/"),
        new Site(8, "Rakuten TV", "https://www.rakuten.tv/"),
        new Site(8, "ITVX", "https://www.itv.com/watch"),
        new Site(8, "Channel 4", "https://www.channel4.com/"),
        new Site(8, "ARTE", "https://www.arte.tv/"),
        new Site(8, "France.tv", "https://www.france.tv/"),
        new Site(8, "ZDF", "https://www.zdf.de/"),
        // 91–100
        new Site(9, "Udio", "https://www.udio.com/"),
        new Site(9, "NTS Radio", "https://www.nts.live/"),
        new Site(9, "KXT", "https://kxt.org/"),
        new Site(9, "KROQ", "https://www.audacy.com/kroq"),
        new Site(9, "WFMU", "https://wfmu.org/"),
        new Site(9, "LibriVox", "https://librivox.org/"),
        new Site(9, "Audible", "https://www.audible.com/"),
        new Site(9, "Naxos Music Library", "https://www.naxosmusiclibrary.com/"),
        new Site(9, "nugs.net", "https://www.nugs.net/"),
        new Site(9, "The Criterion Channel", "https://www.criterionchannel.com/")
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

    private WebDeckSites() {}
}
