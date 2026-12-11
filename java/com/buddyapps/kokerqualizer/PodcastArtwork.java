package com.buddyapps.kokerqualizer;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URL;

import javax.net.ssl.HttpsURLConnection;

// 2026-12-11: episode images too. Old: /** Reads publisher-supplied channel artwork, never episode media or directory artwork. */
/** Reads publisher-supplied show and episode artwork from the feed, never episode media or directory artwork. */
final class PodcastArtwork {
    private static final int MAX_HEADER = 256 * 1024;
    private static final int MAX_IMAGE = 2 * 1024 * 1024;

    private interface Reader<T> { T read(InputStream input, URL resolved) throws Exception; }

    static Bitmap load(String feed) throws Exception {
        URL cover = read(feed, MAX_HEADER, PodcastArtwork::findCover);
        if (cover == null) return null;
        return loadImage(cover.toExternalForm());
    }

    /**
     * 2026-12-11: one image from the publisher's own address, downsampled to 384 px. Used for the
     * show cover and for an episode's own image (itunes:image on the item).
     */
    static Bitmap loadImage(String address) throws Exception {
        return read(address, MAX_IMAGE, (in, ignored) -> {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) != -1;) out.write(buffer, 0, n);
            byte[] image = out.toByteArray();
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(image, 0, image.length, opts);
            int side = Math.max(opts.outWidth, opts.outHeight);
            if (opts.outWidth < 1 || opts.outHeight < 1 || side > 8192) return null;
            opts.inJustDecodeBounds = false;
            opts.inSampleSize = 1;
            while (side / opts.inSampleSize > 384) opts.inSampleSize *= 2;
            return BitmapFactory.decodeByteArray(image, 0, image.length, opts);
        });
    }

    static URL findCover(InputStream input, URL source) throws Exception {
        XmlPullParser xml = Xml.newPullParser();
        xml.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false);
        xml.setInput(input, null);
        URL fallback = null;
        boolean regularImage = false;
        for (int e = xml.getEventType(); e != XmlPullParser.END_DOCUMENT; e = xml.next()) {
            if (e == XmlPullParser.END_TAG && xml.getDepth() == 3) {
                regularImage = false;
            } else if (e == XmlPullParser.START_TAG && xml.getDepth() == 3) {
                if ("item".equals(xml.getName())) break;
                if ("image".equals(xml.getName())) {
                    URL cover = resolve(source, xml.getAttributeValue(null, "href"));
                    if (cover != null) return cover;
                    regularImage = "".equals(xml.getNamespace());
                }
            } else if (e == XmlPullParser.START_TAG && xml.getDepth() == 4 && regularImage
                    && "url".equals(xml.getName())) {
                fallback = resolve(source, xml.nextText().trim());
            }
        }
        return fallback;
    }

    private static URL resolve(URL base, String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try { return PodcastFeed.webUrl(new URL(base, value.trim()).toExternalForm()); }
        catch (IOException ignored) { return null; }
    }

    private static <T> T read(String address, int limit, Reader<T> reader) throws Exception {
        URL url = PodcastFeed.webUrl(address);
        for (int hop = 0; hop <= 3; hop++) {
            for (InetAddress ip : InetAddress.getAllByName(url.getHost())) {
                byte[] raw = ip.getAddress();
                if (ip.isAnyLocalAddress() || ip.isLoopbackAddress() || ip.isLinkLocalAddress()
                        || ip.isSiteLocalAddress() || ip.isMulticastAddress()
                        || (raw.length == 16 && (raw[0] & 0xfe) == 0xfc))
                    throw new IOException("Local artwork destination");
            }
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(4500);
            conn.setReadTimeout(4500);
            conn.setInstanceFollowRedirects(false);
            try {
                int code = conn.getResponseCode();
                if (code >= 300 && code < 400) {
                    URL next = resolve(url, conn.getHeaderField("Location"));
                    if (next == null) throw new IOException("No HTTPS artwork redirect");
                    url = next;
                    continue;
                }
                if (code != 200) throw new IOException("Artwork HTTP " + code);
                try (InputStream body = conn.getInputStream()) {
                    return reader.read(new PodcastFeed.LimitedInput(body, limit), url);
                }
            } finally { conn.disconnect(); }
        }
        throw new IOException("Artwork redirect limit");
    }

}
