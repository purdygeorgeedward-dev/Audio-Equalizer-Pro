package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 2026-12-15: BPM of the owner's own music files, worked out once per file and kept (owner: "Could we
 * integrate beat detection? Like it could list the bpm for any track?" ... "Implement as needed.").
 * Decodes up to 90 seconds from the middle of the song with the phone's own decoder and runs
 * {@link TempoDetector} on it. Nothing leaves the phone.
 */
final class FileTempo {
    interface Callback { void onTempo(String uri, float bpm); }

    private static final String PREFS = "file_tempo";
    private static final int VERSION = 1;
    private static final long LISTEN_US = 90_000_000L;
    private static final float MIN_CONFIDENCE = 1.6f;
    private static final ExecutorService worker = Executors.newSingleThreadExecutor();

    private FileTempo() {}

    /** Kept BPM for this file: above 0 is the tempo, 0 means no steady beat, -1 means not worked out yet. */
    static float cached(Context ctx, String uri) {
        if (uri == null || uri.isEmpty()) return -1f;
        return prefs(ctx).getFloat(key(uri), -1f);
    }

    /** Works out the BPM in the background if it isn't kept yet; the callback runs on the worker thread. */
    static void request(Context ctx, String uri, Callback cb) {
        if (uri == null || uri.isEmpty() || cached(ctx, uri) >= 0f) return;
        final Context app = ctx.getApplicationContext();
        worker.execute(() -> {
            if (cached(app, uri) >= 0f) return;
            float bpm = 0f;
            try {
                bpm = analyze(app, Uri.parse(uri));
            } catch (Throwable ignored) {
                bpm = 0f;
            }
            prefs(app).edit().putFloat(key(uri), bpm).apply();
            if (cb != null) cb.onTempo(uri, bpm);
        });
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(String uri) { return "v" + VERSION + ":" + uri; }

    private static float analyze(Context ctx, Uri uri) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec codec = null;
        try {
            ex.setDataSource(ctx, uri, null);
            int track = -1;
            MediaFormat fmt = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) { track = i; fmt = f; break; }
            }
            if (track < 0) return 0f;
            ex.selectTrack(track);
            long dur = fmt.containsKey(MediaFormat.KEY_DURATION) ? fmt.getLong(MediaFormat.KEY_DURATION) : 0L;
            // Skip the intro on longer songs; the beat is usually settled by then.
            long start = dur > LISTEN_US + 40_000_000L ? (dur - LISTEN_US) / 2 : 0L;
            if (start > 0) ex.seekTo(start, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
            codec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
            codec.configure(fmt, null, null, 0);
            codec.start();

            int rate = fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE) ? fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
            int channels = fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT) ? fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 2;
            int maxSamples = (int) Math.min(Integer.MAX_VALUE - 8, (long) rate * (LISTEN_US / 1_000_000L));
            float[] pcm = new float[maxSamples];
            int filled = 0;
            boolean inputDone = false;
            long firstUs = -1;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int idle = 0;
            while (filled < maxSamples && idle < 200) {
                if (!inputDone) {
                    int in = codec.dequeueInputBuffer(10_000);
                    if (in >= 0) {
                        ByteBuffer buf = codec.getInputBuffer(in);
                        int size = buf == null ? -1 : ex.readSampleData(buf, 0);
                        if (size < 0) {
                            codec.queueInputBuffer(in, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inputDone = true;
                        } else {
                            codec.queueInputBuffer(in, 0, size, ex.getSampleTime(), 0);
                            ex.advance();
                        }
                    }
                }
                int out = codec.dequeueOutputBuffer(info, 10_000);
                if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat of = codec.getOutputFormat();
                    if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) rate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    continue;
                }
                if (out < 0) { idle++; continue; }
                idle = 0;
                ByteBuffer ob = codec.getOutputBuffer(out);
                if (ob != null && info.size > 0) {
                    if (firstUs < 0) firstUs = info.presentationTimeUs;
                    ob.position(info.offset);
                    ob.limit(info.offset + info.size);
                    ShortBuffer sb = ob.order(ByteOrder.nativeOrder()).asShortBuffer();
                    int ch = Math.max(1, channels);
                    int frames = sb.remaining() / ch;
                    for (int i = 0; i < frames && filled < maxSamples; i++) {
                        int sum = 0;
                        for (int c = 0; c < ch; c++) sum += sb.get(i * ch + c);
                        pcm[filled++] = sum / (32768f * ch);
                    }
                }
                codec.releaseOutputBuffer(out, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
            }
            int frames = filled >= TempoDetector.FRAME ? (filled - TempoDetector.FRAME) / TempoDetector.HOP + 1 : 0;
            if (frames <= 0) return 0f;
            TempoDetector.Flux flux = new TempoDetector.Flux(rate);
            float[] env = new float[frames];
            for (int f = 0; f < frames; f++) env[f] = flux.frame(pcm, f * TempoDetector.HOP);
            TempoDetector.Result r = TempoDetector.estimate(env, frames, rate / (float) TempoDetector.HOP);
            return r != null && r.confidence >= MIN_CONFIDENCE ? r.bpm : 0f;
        } finally {
            if (codec != null) {
                try { codec.stop(); } catch (Throwable ignored) {}
                try { codec.release(); } catch (Throwable ignored) {}
            }
            try { ex.release(); } catch (Throwable ignored) {}
        }
    }
}
