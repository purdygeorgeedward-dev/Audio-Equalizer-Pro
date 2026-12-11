package com.buddyapps.kokerqualizer;

import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

// 2026-12-11: feeds may be plain http, like radio streams. Old: import javax.net.ssl.HttpsURLConnection;
import java.net.HttpURLConnection;

/** Public RSS 2.0 audio enclosure reader. */
final class PodcastFeed {
    final String title;
    final List<PlayerQueue.Track> episodes;

    private PodcastFeed(String title, List<PlayerQueue.Track> episodes) {
        this.title = title;
        this.episodes = episodes;
    }

    // 2026-12-11: podcasts accept http as well as https, as radio streams do. Old:
    // static URL httpsUrl(String text) throws IOException {
    //     URL url = new URL(text.trim());
    //     if (!"https".equalsIgnoreCase(url.getProtocol()) || url.getHost().isEmpty()
    //             || url.getUserInfo() != null) throw new IOException("Expected a public HTTPS URL");
    //     return url;
    // }
    static URL webUrl(String text) throws IOException {
        URL url = new URL(text.trim());
        String protocol = url.getProtocol();
        if (!("https".equalsIgnoreCase(protocol) || "http".equalsIgnoreCase(protocol)) || url.getHost().isEmpty()
                || url.getUserInfo() != null) throw new IOException("Expected a public http or https URL");
        return url;
    }

    static PodcastFeed fetch(String address) throws IOException, XmlPullParserException {
        URL url = webUrl(address);
        for (int redirects = 0; redirects <= 5; redirects++) {
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(false);
            try {
                int status = connection.getResponseCode();
                if (status >= 300 && status < 400) {
                    String location = connection.getHeaderField("Location");
                    if (location == null) break;
                    url = webUrl(new URL(url, location).toExternalForm());
                    continue;
                }
                // Stream only the front of the feed. Long-running shows can exceed the total
                // byte budget even though their latest 150 episodes fit comfortably inside it.
                try (InputStream in = new LimitedInput(connection.getInputStream(), 4 * 1024 * 1024)) {
                    return parse(in, url, address);
                }
            } finally {
                connection.disconnect();
            }
        }
        throw new IOException("RSS redirect limit reached");
    }

    private static PodcastFeed parse(InputStream input, URL source, String subscription)
            throws IOException, XmlPullParserException {
        XmlPullParser xml = Xml.newPullParser();
        xml.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false);
        xml.setInput(input, null);
        List<PlayerQueue.Track> episodes = new ArrayList<>();
        String show = source.getHost();
        PlayerQueue.Track item = null;
        String guid = "";
        int itemDepth = 0;
        for (int event = xml.getEventType(); event != XmlPullParser.END_DOCUMENT; event = xml.next()) {
            if (event == XmlPullParser.START_TAG) {
                String tag = xml.getName();
                if ("item".equals(tag) && item == null) {
                    item = new PlayerQueue.Track();
                    itemDepth = xml.getDepth();
                    guid = "";
                } else if (item == null && "title".equals(tag) && xml.getDepth() == 3) {
                    String title = xml.nextText().trim();
                    if (!title.isEmpty()) show = title;
                } else if (item != null && xml.getDepth() == itemDepth + 1) {
                    if ("title".equals(tag)) item.title = xml.nextText().trim();
                    else if ("guid".equals(tag)) guid = xml.nextText().trim();
                    // 2026-12-11: an episode's own image (itunes:image href), shown in the episode grid.
                    else if ("image".equals(tag) && item.art.isEmpty()) {
                        String href = xml.getAttributeValue(null, "href");
                        if (href != null && !href.trim().isEmpty()) {
                            try {
                                item.art = webUrl(new URL(source, href.trim()).toExternalForm()).toExternalForm();
                            } catch (IOException ignored) {
                                // No usable image: the tile shows the show's cover.
                            }
                        }
                    }
                    else if ("enclosure".equals(tag) && item.uri.isEmpty()) {
                        String media = xml.getAttributeValue(null, "url");
                        String type = xml.getAttributeValue(null, "type");
                        if (media != null && (type == null || type.isEmpty() || type.startsWith("audio/")
                                || "application/octet-stream".equals(type))) {
                            try {
                                item.uri = webUrl(new URL(source, media).toExternalForm()).toExternalForm();
                                item.mime = type == null ? "" : type;
                            } catch (IOException ignored) {
                                // A feed may provide another playable enclosure.
                            }
                        }
                    }
                }
            } else if (event == XmlPullParser.END_TAG && item != null && xml.getDepth() == itemDepth) {
                if (!item.uri.isEmpty() && !item.title.isEmpty()) {
                    item.artist = show;
                    item.podcastId = subscription + "\n" + (guid.isEmpty() ? item.uri : guid);
                    episodes.add(item);
                    if (episodes.size() == 150) break;
                }
                item = null;
            }
        }
        if (episodes.isEmpty()) throw new IOException("No audio episodes found");
        return new PodcastFeed(show, episodes);
    }

    static final class LimitedInput extends FilterInputStream {
        private int left;
        LimitedInput(InputStream in, int limit) { super(in); left = limit; }
        private int account(int count) throws IOException {
            if (count > 0 && (left -= count) < 0) throw new IOException("Podcast response too large");
            return count;
        }
        @Override public int read() throws IOException {
            int next = in.read();
            if (next >= 0) account(1);
            return next;
        }
        @Override public int read(byte[] bytes, int offset, int length) throws IOException {
            return account(in.read(bytes, offset, Math.min(length, left + 1)));
        }
    }
}
