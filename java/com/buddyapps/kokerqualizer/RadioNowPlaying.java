package com.buddyapps.kokerqualizer;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads only a small initial ICY sample; never supplies bytes to the audio decoder. */
final class RadioNowPlaying {
    private static final int MAX_AUDIO_BYTES = 128 * 1024;
    private static final int TIMEOUT_MS = 3500;
    private static final Pattern STREAM_TITLE = Pattern.compile(
            "(?is)(?:^|;)\\s*StreamTitle\\s*=\\s*(['\"])(.*?)\\1\\s*(?=;|$)");
    private static final Pattern FREQUENCY = Pattern.compile(
            "(?i)\\b((?:[6-9]\\d|10[0-8])\\.\\d)\\s*FM\\b|\\bFM\\s*((?:[6-9]\\d|10[0-8])\\.\\d)\\b");
    private static final Pattern CHANNEL = Pattern.compile("(?i)\\b(?:channel|ch\\.?)[ \\t#]+(\\d{1,4})\\b");

    private static final Pattern METADATA_LINK = Pattern.compile(
            "(?i)(?:[a-z][a-z0-9+.-]*://|www\\.)[^\\s]+");
    private static final Pattern COMMERCIAL_BREAK = Pattern.compile(
            "(?i)^commercial\\s+break(?:$|\\s*[-:|])");
    private static final Pattern INTERNAL_MARKER = Pattern.compile(
            "(?i)^(?:adlmain|adwizz(?:ad)?|ad_break|ad_start|ad_end)$");

    final String artist;
    final String title;

    private RadioNowPlaying(String artist, String title) {
        this.artist = artist;
        this.title = title;
    }

    static RadioNowPlaying parse(String block) {
        Matcher match = STREAM_TITLE.matcher(block);
        if (!match.find()) return null;
        String value = match.group(2).replaceAll("[\\p{Cc}]+", " ").trim();
        // Some stations append an ad asset or tracking URL in StreamTitle rather than StreamUrl.
        // A trailing link is never useful on the analyzer; strip it before looking for artist/title.
        Matcher link = METADATA_LINK.matcher(value);
        if (link.find()) {
            value = value.substring(0, link.start()).trim().replaceFirst("[\\s:|–—-]+$", "");
        }
        int separator = value.indexOf(" - ");
        String artist = separator < 0 ? "" : value.substring(0, separator).trim();
        String title = separator < 0 ? value : value.substring(separator + 3).trim();
        if (COMMERCIAL_BREAK.matcher(artist).find() || COMMERCIAL_BREAK.matcher(title).find()) {
            return new RadioNowPlaying("", "Commercial Break");
        }
        if (INTERNAL_MARKER.matcher(artist).matches() || INTERNAL_MARKER.matcher(title).matches()) {
            // Clear an earlier song rather than leaving its metadata onscreen over an ad.
            return new RadioNowPlaying("", "");
        }
        return new RadioNowPlaying(artist, title);
    }

    static String channel(String station) {
        Matcher frequency = FREQUENCY.matcher(station);
        if (frequency.find()) return frequency.group(1) != null ? frequency.group(1) : frequency.group(2);
        Matcher channel = CHANNEL.matcher(station);
        if (channel.find()) return channel.group(1);
        // These starter-dial entries explicitly identify their frequencies in their station names.
        switch (station) {
            case "KROQ 106.7": return "106.7";
            case "KEXP 90.3": return "90.3";
            case "KERA 90.1": return "90.1";
            case "KXT 91.7": return "91.7";
            default: return "";
        }
    }

    static final class Probe {
        final boolean supported;
        final RadioNowPlaying metadata;
        Probe(boolean supported, RadioNowPlaying metadata) {
            this.supported = supported;
            this.metadata = metadata;
        }
    }

    static Probe fetch(String address, String agent) throws IOException {
        URL url = new URL(address);
        long deadline = System.nanoTime() + 6_000_000_000L;
        for (int redirects = 0; redirects <= 3; redirects++) {
            if (!(url.getProtocol().equalsIgnoreCase("http") || url.getProtocol().equalsIgnoreCase("https"))) break;
            if (System.nanoTime() >= deadline) break;
            HttpURLConnection c = (HttpURLConnection) url.openConnection();
            try {
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(TIMEOUT_MS);
                c.setReadTimeout(TIMEOUT_MS);
                c.setRequestProperty("Icy-MetaData", "1");
                c.setRequestProperty("User-Agent", agent);
                c.setRequestProperty("Accept-Encoding", "identity");
                int code = c.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String location = c.getHeaderField("Location");
                    if (location == null) break;
                    url = new URL(url, location);
                    continue;
                }
                if (code < 200 || code >= 300) break;
                String interval = c.getHeaderField("icy-metaint");
                if (interval == null) break;
                int step;
                try { step = Integer.parseInt(interval.trim()); } catch (NumberFormatException e) { break; }
                if (step <= 0 || step > MAX_AUDIO_BYTES) break;
                try (InputStream in = c.getInputStream()) {
                    byte[] buffer = new byte[4096];
                    for (int available = MAX_AUDIO_BYTES, blocksRead = 0;
                         available >= step && blocksRead < 4; available -= step, blocksRead++) {
                        read(in, buffer, step, deadline);
                        if (System.nanoTime() >= deadline) break;
                        int blocks = in.read();
                        if (blocks < 0) break;
                        if (blocks == 0) continue;
                        byte[] raw = new byte[blocks * 16];
                        read(in, raw, raw.length, deadline);
                        int end = 0;
                        while (end < raw.length && raw[end] != 0) end++;
                        String data;
                        try { data = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(raw, 0, end)).toString(); }
                        catch (CharacterCodingException e) { data = new String(raw, 0, end, StandardCharsets.ISO_8859_1); }
                        RadioNowPlaying result = parse(data);
                        if (result != null) return new Probe(true, result);
                    }
                }
                return new Probe(true, null);
            } finally {
                c.disconnect();
            }
        }
        return new Probe(false, null);
    }

    private static void read(InputStream in, byte[] buffer, int count, long deadline) throws IOException {
        int offset = 0;
        while (count > 0) {
            if (System.nanoTime() >= deadline) throw new IOException("ICY sample timed out");
            int n = in.read(buffer, offset, Math.min(count, buffer.length - offset));
            if (n <= 0) throw new IOException("Incomplete ICY sample");
            count -= n;
            offset += n;
            if (offset == buffer.length) offset = 0;
        }
    }
}
