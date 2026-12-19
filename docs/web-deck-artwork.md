# Web deck artwork

The catalog includes 102 preset browser destinations (100 media shortcuts plus CNN and DW in News), curated for playback rather than ranked by traffic. The artwork is a separate asset set.

The largest icon target is 512 physical pixels. Compatible SVG originals are compiled into Android vector drawables without keeping redundant PNGs. Raster-only marks keep their original aspect ratio and never exceed 512 px on either axis. Smaller publisher marks are bundled at original resolution and enlarged with nearest-neighbor sampling when a tile exceeds that size. Downsampling uses Lanczos-3 with premultiplied alpha to keep transparent edges clean. Their proportions are preserved. Initials are used only where suitable artwork is still missing. No artwork is fetched at runtime.

Brand marks belong to their respective owners and identify the linked service. Source references are not a representation of clearance for redistribution; review the brand guidelines before distributing. See the [Simple Icons disclaimer](https://github.com/simple-icons/simple-icons/blob/develop/DISCLAIMER.md) for the vector collection.

Bundled artwork: **91** (46 native vectors and 45 bitmaps). Text fallback: **11**.

2026-12-18: the Vimeo, Apple Music and CNN vectors were rewritten with each arc as seven separated numbers; their compact SVG arc flags ("003.501") crashed Android's path reader in beta.54. Shapes are unchanged. CI's `tools/check-vector-paths.py` now rejects any vector that Android can't read (see [Building](BUILDING.md#vector-drawable-path-check-2026-12-18)).

| Preset | Source | Asset guidance |
|---|---|---|
| Apple Music | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/applemusic.svg) | See artwork source | **Vector.**
| Apple TV | [Artwork](https://tv.apple.com/assets/app-icons/pwa-manifest/tv-icon_1024.png) | See artwork source |
| Audible | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/audible.svg) | See artwork source | **Vector.**
| Audiomack | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/audiomack.svg) | See artwork source | **Vector.**
| Bandcamp | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/bandcamp.svg) | See artwork source | **Vector.**
| Beatport | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/beatport.svg) | [Brand guidelines](https://support.beatport.com/hc/en-us/articles/4412316336404-Beatport-Logos-and-Images) | **Vector.**
| Bilibili | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/bilibili.svg) | See artwork source | **Vector.**
| CHZZK | [Artwork](https://ssl.pstatic.net/static/nng/glive/icon/favicon.png) | See artwork source |
| Channel 4 | [Artwork](https://www.channel4.com/favicon.svg) | See artwork source | **Vector.**
| Crunchyroll | [Artwork](https://www.crunchyroll.com/build/assets/img/pwa/v2/512.png) | See artwork source |
| Curiosity Stream | [Artwork](https://curiositystream.com/android-chrome-512x512.png) | See artwork source |
| DAZN | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/dazn.svg) | See artwork source | **Vector.**
| Dailymotion | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/dailymotion.svg) | See artwork source | **Vector.**
| Deezer | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/deezer.svg) | [Brand guidelines](https://deezerbrand.com/document/37#/-/logo) | **Vector.**
| Disney+ | [Artwork](https://www.disneyplus.com/favicon-512x512.png) | See artwork source |
| Facebook | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/facebook.svg) | [Brand guidelines](https://about.meta.com/brand/resources/facebook/logo) | **Vector.**
| FloSports | [Artwork](https://www.flosports.tv/icon-512.png) | See artwork source |
| Fubo | [Artwork](https://www.fubo.tv/favicon.svg) | See artwork source | **Vector.**
| HBO Max | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/hbomax.svg) | See artwork source | **Vector.**
| Hoopla | [Artwork](https://www.hoopladigital.com/images/favicon.svg) | See artwork source |
| Hulu | [Artwork](https://www.thisishulu.com/app/uploads/2023/11/Hulu-Logos.zip) | See artwork source | **Vector.**
| ITVX | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/itvx.svg) | See artwork source | **Vector.**
| Instagram | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/instagram.svg) | [Brand guidelines](https://about.meta.com/brand/resources/instagram) | **Vector.**
| Internet Archive | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/internetarchive.svg) | See artwork source | **Vector.**
| Kick | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/kick.svg) | See artwork source | **Vector.**
| MUBI | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/mubi.svg) | See artwork source | **Vector.**
| NBA League Pass | [Artwork](https://www.nba.com/android-chrome-512x512.png) | See artwork source |
| NHL.com | [Artwork](https://www.nhl.com/assets/icons/fav/nhl/favicon-android-chrome-512x512.png) | See artwork source |
| Nebula | [Artwork](https://nebula.tv/android-chrome-512x512.png) | See artwork source |
| Netflix | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/netflix.svg) | [Brand guidelines](https://brand.netflix.com/en/assets/logos) | **Vector.**
| Niconico | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/niconico.svg) | See artwork source | **Vector.**
| PBS | [Artwork](https://www.pbs.org/favicons/favicon.svg) | See artwork source | **Vector.**
| Pandora | [App icon](https://play.google.com/store/apps/details?id=com.pandora.android) | Publisher listing | **Raster.** Preview treatment removes the app icon’s white backing. |
| Paramount+ | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/paramountplus.svg) | See artwork source | **Vector.**
| Plex | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/plex.svg) | [Brand guidelines](https://brand.plex.tv) | **Vector.**
| Pluto TV | [Artwork](https://pluto.tv/favicon/og_logo.png) | See artwork source |
| Qobuz | [Artwork](https://play.qobuz.com/favicon.svg?v=2.2) | See artwork source | **Vector.**
| Reddit | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/reddit.svg) | [Brand guidelines](https://www.redditinc.com/brand) | **Vector.**
| Rumble | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/rumble.svg) | See artwork source | **Vector.**
| SoundCloud | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/soundcloud.svg) | See artwork source | **Vector.**
| Spotify | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/spotify.svg) | [Brand guidelines](https://developer.spotify.com/documentation/general/design-and-branding/#using-our-logo) | **Vector.**
| Suno | [Artwork](https://cdn-o.suno.com/favicon-512x512.png) | See artwork source |
| TED | [Artwork](https://www.ted.com/icon.svg) | See artwork source | **Vector.**
| TIDAL | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/tidal.svg) | See artwork source | **Vector.**
| TVNZ+ | [Artwork](https://www.tvnz.co.nz/assets/images/pwa/icon-512x512.png) | See artwork source |
| TVer | [Artwork](https://tver.jp/android-chrome-512x512.png) | See artwork source |
| The Roku Channel | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/roku.svg) | [Brand guidelines](https://docs.roku.com/published/trademarkguidelines/en/ca) | **Vector.**
| TikTok | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/tiktok.svg) | See artwork source | **Vector.**
| Tubi | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/tubi.svg) | See artwork source | **Vector.**
| Twitch | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/twitch.svg) | [Brand guidelines](https://brand.twitch.tv) | **Vector.**
| Veeps | [Artwork](https://veeps.com/favicon/android-chrome-512x512.png) | See artwork source |
| Vimeo | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/vimeo.svg) | [Brand guidelines](https://press.vimeo.com/brand-guidelines) | **Vector.**
| WeTV | [Artwork](https://wetv.vip/icons/logo512.png) | See artwork source |
| YouTube | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/youtube.svg) | [Brand guidelines](https://www.youtube.com/howyoutubeworks/resources/brand-resources/#logos-icons-and-colors) | **Vector.**
| YouTube Music | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/youtubemusic.svg) | See artwork source | **Vector.**
| YouTube TV | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/youtubetv.svg) | See artwork source | **Vector.**
| ZDF | [Artwork](https://www.zdf.de/apple-icon?6e797adc473bc6b8) | See artwork source |
| Prime Video | [Artwork](https://github.com/homarr-labs/dashboard-icons/blob/a3b1928ca23eb004d33577c7473474aeb0d58bef/svg/prime-video-alt-dark.svg) | Dashboard Icons; Apache-2.0 collection; mark recognizability only | **Vector.**
| Peacock | [App icon](https://play.google.com/store/apps/details?id=com.peacocktv.peacockandroid) | Publisher listing | **Raster.** Uses the P and colored dots app mark. |
| Dropout | [Artwork](https://github.com/homarr-labs/dashboard-icons/blob/a3b1928ca23eb004d33577c7473474aeb0d58bef/svg/dropout.svg) | Dashboard Icons; Apache-2.0 collection; mark recognizability only | **Vector.**
| MLB.TV | [Artwork](https://github.com/homarr-labs/dashboard-icons/blob/a3b1928ca23eb004d33577c7473474aeb0d58bef/svg/mlb-tv.svg) | Dashboard Icons; Apache-2.0 collection; mark recognizability only | **Vector.**
| JioHotstar | [Artwork](https://github.com/homarr-labs/dashboard-icons/blob/a3b1928ca23eb004d33577c7473474aeb0d58bef/png/jiohotstar.png) | Dashboard Icons; Apache-2.0 collection; mark recognizability only |
| ABC iview | [Artwork](https://iview.abc.net.au/images/touchicon.png) | Publisher asset, original 400 × 400 px |
| ABEMA | [Artwork](https://image.p-c2-x.abema-tv.com/image/assets/img_icon.png?height=180&quality=75&version=20200413&width=180) | Publisher asset, original 180 × 180 px |
| Amazon Music | [Artwork](https://m.media-amazon.com/images/G/01/music/logo/1.0/smile_256x256.png) | Publisher asset, original 256 × 256 px |
| BritBox | [Artwork](https://www.britbox.com/Content/img/favicon/favicon-v2.ico) | Publisher asset, original 256 × 256 px |
| Fandango at Home | [Artwork](https://athome.fandango.com/images/favicons/android-chrome-256x256.png?v=3) | Publisher asset, original 256 × 256 px |
| France.tv | [Artwork](https://www.france.tv/favicons/favicon-192.png) | Publisher asset, original 192 × 192 px |
| Globoplay | [Artwork](https://globoplay.globo.com/favicon.ico) | Publisher asset, original 48 × 48 px |
| Jamendo | [Artwork](https://www.jamendo.com/Client/assets/toolkit/images/icon/android-chrome-192x192.994137531.png) | Publisher asset, original 192 × 192 px |
| LibriVox | [Artwork](https://librivox.org/wp-content/themes/librivox/favicon.ico) | Publisher asset, original 32 × 32 px |
| Movies Anywhere | [Artwork](https://moviesanywhere.com/apple-touch-icon.png) | Publisher asset, original 180 × 180 px |
| NASA+ | [Artwork](https://plus.nasa.gov/wp-content/uploads/2023/03/cropped-nasa-png-placeholder.png?w=192) | Publisher asset, original 192 × 192 px |
| National Film Board of Canada | [Artwork](https://assets.nfbcdn.ca/static/norman/favicon.ba446bfbed40.ico) | Publisher asset, original 256 × 256 px |
| Rakuten TV | [Artwork](https://prod-kuato.rakuten.tv/favicon.ico) | Publisher asset, original 64 × 64 px |
| Rakuten Viki | [Artwork](https://1.viki.io/a/vwk8s-svelte/_app/immutable/assets/apple-touch-icon-192x192.DaKB6Rfm.png) | Publisher asset, original 192 × 192 px |
| SBS On Demand | [Artwork](https://www.sbs.com.au/ondemand/favicons/favicon.svg) | Publisher asset, original 512 × 512 px | **Vector.**
| Shudder | [Artwork](https://images.amcsvod.io/sh/favicon.png?w=196&auto=format,compress) | Publisher asset, original 196 × 196 px |
| Sling Freestream | [Artwork](https://www.sling.com/content/dam/sling-tv/icons/favicon.ico) | Publisher asset, original 144 × 144 px |
| Sony LIV | [Artwork](https://www.sonyliv.com/favicon.ico) | Publisher asset, original 54 × 35 px |
| The Criterion Channel | [Artwork](https://www.criterionchannel.com/apple-icon.png) | Publisher asset, original 180 × 180 px |
| U-NEXT | [Artwork](https://video.unext.jp/android-icon.png) | Publisher asset, original 192 × 192 px |
| Udio | [Artwork](https://www.udio.com/favicon.ico?favicon.2fjj5kpqr5_sf.ico) | Publisher asset, original 256 × 256 px |
| ViX | [Artwork](https://vix.com/assets/externals/favicon.ico) | Publisher asset, original 96 × 96 px |
| Viu | [Artwork](https://www.viu.com/apple-touch-icon.png) | Publisher asset, original 180 × 180 px |
| Xumo Play | [Artwork](https://play.xumo.com/favicons/favicon-196x196.png) | Publisher asset, original 196 × 196 px |
| iQIYI | [Artwork](https://www.iq.com/favicon.ico) | Publisher asset, original 288 × 288 px |
| CNN | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/cnn.svg) | **Vector.** |
| DW | [Artwork](https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/deutschewelle.svg) | **Vector.** |
| BBC iPlayer | [BBC corporate mark](https://commons.wikimedia.org/wiki/File:BBC_Logo_2021.svg) | **Vector.** Parent-brand mark for the BBC iPlayer shortcut. |
| NFL+ | [Official NFL shield](https://designplaybook.nfl.com/about) | Parent-brand mark, 231 × 317 px original. |

## Text fallback

JioSaavn, Kanopy, ESPN, UFC Fight Pass, ARTE, Naxos Music Library, nugs.net, CBC Gem, ZEE5, Youku, Filmin.

ARTE publishes a logo pack but explicitly requires prior authorization. JioSaavn's brand guide requires written approval for the standalone icon. Those sites use text here; no authorization requests have been sent.

Hoopla uses an SVG filter that Android vector drawables cannot reproduce, so it keeps its 512 px rendition.

Dark-panel variants use white interior fills for YouTube, Apple Music, Twitch, YouTube Music, Amazon Music, Reddit, Facebook, Rumble, and DW. These are app presentation treatments, not claims of brand-owner approval.

### Bundled vector backups

**Rule #1: Questions are not instructions.** The Web deck prefers Android vector drawables. If Android cannot load a vector, it uses the matching 512×512 transparent PNG in `assets/web-deck-vector-fallbacks/`. Existing standalone raster logos, including Pandora, remain in `assets/web-deck-icons/`. Initials are the last resort. Regenerate backups after changing a vector with `python3 tools/render-web-logo-fallbacks.py` (requires Inkscape).
