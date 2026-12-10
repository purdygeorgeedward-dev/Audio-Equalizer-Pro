package com.buddyapps.kokerqualizer;

import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.HttpsURLConnection;

/** Resolves the video advertised on a public Suno song page. */
final class SunoVideo {
    private static final Pattern SONG_PATH = Pattern.compile(
            "/song/[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}/?");
    private static final Pattern VIDEO_META = Pattern.compile(
            "<meta\\s+property=\"og:video(?::secure_url)?\"\\s+content=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private SunoVideo() {}

    static Uri resolve(String link) throws IOException {
        Uri song = Uri.parse(link.trim());
        String path = song.getEncodedPath();
        if (!"https".equalsIgnoreCase(song.getScheme()) || !"suno.com".equalsIgnoreCase(song.getHost())
                || path == null || !SONG_PATH.matcher(path).matches()) return null;

        HttpsURLConnection request = (HttpsURLConnection) new URL("https://suno.com" + path).openConnection();
        request.setConnectTimeout(8000);
        request.setReadTimeout(8000);
        request.setInstanceFollowRedirects(false);
        try (InputStream input = request.getInputStream()) {
            ByteArrayOutputStream page = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (page.size() + count > 1024 * 1024) return null;
                page.write(buffer, 0, count);
            }
            Matcher video = VIDEO_META.matcher(new String(page.toByteArray(), StandardCharsets.UTF_8));
            while (video.find()) {
                Uri uri = Uri.parse(video.group(1).replace("&amp;", "&"));
                String host = uri.getHost();
                String mediaPath = uri.getPath();
                if ("https".equalsIgnoreCase(uri.getScheme())
                        && ("cdn1.suno.ai".equalsIgnoreCase(host) || "cdn2.suno.ai".equalsIgnoreCase(host)
                        || "cdn-o.suno.com".equalsIgnoreCase(host))
                        && mediaPath != null && mediaPath.endsWith(".mp4")) return uri;
            }
            return null;
        } finally {
            request.disconnect();
        }
    }
}
