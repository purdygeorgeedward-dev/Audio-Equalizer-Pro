package com.buddyapps.kokerqualizer;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.provider.OpenableColumns;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reads the phone's own music (2026-12-07): the system music library (MediaStore) and single
 * files the user picks. Cover art comes only from the files themselves (embedded pictures).
 * Call the reading methods off the main thread.
 */
final class PlayerLibrary {
    private PlayerLibrary() {}

    /** The permission that lets us read the music library on this Android version. */
    static String audioPermission() {
        return Build.VERSION.SDK_INT >= 33
                ? "android.permission.READ_MEDIA_AUDIO"
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    static boolean hasPermission(Context ctx) {
        return ctx.checkSelfPermission(audioPermission()) == PackageManager.PERMISSION_GRANTED;
    }

    /** Every track in the music library, sorted by title. */
    static List<PlayerQueue.Track> scan(Context ctx) {
        List<PlayerQueue.Track> out = new ArrayList<>();
        if (!hasPermission(ctx)) return out;
        ContentResolver cr = ctx.getContentResolver();
        Uri base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String folderCol = Build.VERSION.SDK_INT >= 29 ? "relative_path" : MediaStore.Audio.Media.DATA;
        String[] cols = new String[]{
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.MIME_TYPE,
                folderCol, MediaStore.MediaColumns.DISPLAY_NAME
        };
        try (Cursor c = cr.query(base, cols, MediaStore.Audio.Media.IS_MUSIC + " != 0", null,
                MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")) {
            if (c == null) return out;
            while (c.moveToNext()) {
                PlayerQueue.Track t = new PlayerQueue.Track();
                long id = c.getLong(0);
                t.uri = ContentUris.withAppendedId(base, id).toString();
                t.title = clean(c.getString(1));
                t.artist = clean(c.getString(2));
                t.album = clean(c.getString(3));
                t.durationMs = c.getLong(4);
                t.albumId = c.getLong(5);
                t.mime = c.getString(6) == null ? "" : c.getString(6);
                t.folder = folderOf(c.getString(7), Build.VERSION.SDK_INT >= 29);
                t.fileName = clean(c.getString(8));
                if (t.title.isEmpty()) t.title = t.fileName;
                out.add(t);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    /** "<unknown>" and blanks become empty so the list shows a dash, not a placeholder word. */
    private static String clean(String s) {
        if (s == null) return "";
        String t = s.trim();
        return "<unknown>".equalsIgnoreCase(t) ? "" : t;
    }

    private static String folderOf(String v, boolean relative) {
        if (v == null || v.isEmpty()) return "";
        if (relative) {
            String t = v.endsWith("/") ? v.substring(0, v.length() - 1) : v;
            return t;
        }
        File f = new File(v).getParentFile();
        return f == null ? "" : f.getName();
    }

    /** Library grouped by folder name, folders A–Z. */
    static Map<String, List<PlayerQueue.Track>> byFolder(List<PlayerQueue.Track> all) {
        Map<String, List<PlayerQueue.Track>> m = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (PlayerQueue.Track t : all) {
            String k = t.folder == null || t.folder.isEmpty() ? "Music" : t.folder;
            List<PlayerQueue.Track> l = m.get(k);
            if (l == null) { l = new ArrayList<>(); m.put(k, l); }
            l.add(t);
        }
        return new LinkedHashMap<>(m);
    }

    /** A file the user picked with the system file picker. */
    static PlayerQueue.Track fromDocument(Context ctx, Uri uri) {
        PlayerQueue.Track t = new PlayerQueue.Track();
        t.uri = uri.toString();
        String name = "";
        try (Cursor c = ctx.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) name = c.getString(0);
        } catch (Throwable ignored) {}
        t.mime = ctx.getContentResolver().getType(uri) == null ? "" : ctx.getContentResolver().getType(uri);
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(ctx, uri);
            t.title = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE));
            t.artist = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST));
            t.album = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM));
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (d != null) t.durationMs = Long.parseLong(d);
        } catch (Throwable ignored) {
        } finally {
            try { r.release(); } catch (Throwable ignored) {}
        }
        if (t.title.isEmpty()) {
            int dot = name == null ? -1 : name.lastIndexOf('.');
            t.title = name == null ? "" : (dot > 0 ? name.substring(0, dot) : name);
        }
        t.fileName = clean(name);
        t.folder = "Picked files";
        return t;
    }

    /** What the file itself says about its format, for the line under the artist. */
    static final class Format {
        String codec = "";
        int sampleRate;
        int bits;
        int bitrate;

        String line() { return PlayerQueue.formatLine(codec, sampleRate, bits, bitrate); }
    }

    static Format readFormat(Context ctx, PlayerQueue.Track t) {
        Format f = new Format();
        f.codec = PlayerQueue.codecName(t.mime);
        if (t.radio) {
            if (t.codec != null && !t.codec.isEmpty()) f.codec = t.codec.toUpperCase(java.util.Locale.ROOT);
            f.bitrate = t.bitrate * 1000;
            return f;
        }
        Uri uri = Uri.parse(t.uri);
        MediaExtractor ex = new MediaExtractor();
        try {
            ex.setDataSource(ctx, uri, null);
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat mf = ex.getTrackFormat(i);
                String mime = mf.getString(MediaFormat.KEY_MIME);
                if (mime == null || !mime.startsWith("audio/")) continue;
                if (f.codec.isEmpty()) f.codec = PlayerQueue.codecName(mime);
                if (mf.containsKey(MediaFormat.KEY_SAMPLE_RATE)) f.sampleRate = mf.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                if (mf.containsKey(MediaFormat.KEY_BIT_RATE)) f.bitrate = mf.getInteger(MediaFormat.KEY_BIT_RATE);
                if (Build.VERSION.SDK_INT >= 24 && mf.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                    f.bits = bitsOf(mf.getInteger(MediaFormat.KEY_PCM_ENCODING));
                }
                break;
            }
        } catch (Throwable ignored) {
        } finally {
            try { ex.release(); } catch (Throwable ignored) {}
        }
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(ctx, uri);
            if (f.bitrate <= 0) {
                String b = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
                if (b != null) f.bitrate = Integer.parseInt(b);
            }
            if (Build.VERSION.SDK_INT >= 31) {
                String bps = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE);
                if (bps != null && f.bits <= 0) f.bits = Integer.parseInt(bps);
                String sr = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE);
                if (sr != null && f.sampleRate <= 0) f.sampleRate = Integer.parseInt(sr);
            }
        } catch (Throwable ignored) {
        } finally {
            try { r.release(); } catch (Throwable ignored) {}
        }
        // Bit depth means little for lossy formats; show the bit rate there instead.
        if (isLossy(f.codec)) f.bits = 0;
        return f;
    }

    private static boolean isLossy(String codec) {
        return "MP3".equals(codec) || "AAC".equals(codec) || "OGG".equals(codec)
                || "OPUS".equals(codec) || "WMA".equals(codec) || "AMR".equals(codec);
    }

    private static int bitsOf(int pcmEncoding) {
        switch (pcmEncoding) {
            case 3: return 8;   // ENCODING_PCM_8BIT
            case 2: return 16;  // ENCODING_PCM_16BIT
            case 21: return 24; // ENCODING_PCM_24BIT_PACKED
            case 22: return 32; // ENCODING_PCM_32BIT
            case 4: return 32;  // ENCODING_PCM_FLOAT
            default: return 0;
        }
    }

    /** The picture embedded in the file, scaled to about {@code maxPx}, or null. */
    static Bitmap embeddedArt(Context ctx, PlayerQueue.Track t, int maxPx) {
        if (t == null || t.radio) return null;
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(ctx, Uri.parse(t.uri));
            byte[] pic = r.getEmbeddedPicture();
            if (pic == null) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(pic, 0, pic.length, o);
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= maxPx) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(pic, 0, pic.length, o2);
        } catch (Throwable e) {
            return null;
        } finally {
            try { r.release(); } catch (Throwable ignored) {}
        }
    }
}
