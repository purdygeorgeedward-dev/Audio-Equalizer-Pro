package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;

/**
 * 2026-12-11: push-to-talk loudspeaker (experiment). While the button is held, the microphone is
 * played out live through the app's EQ. Android's own AudioRecord and AudioTrack only; no
 * third-party code.
 *
 * <p>It runs only while a finger is on the button, so the app is on screen and no foreground
 * service or new manifest entry is needed. RECORD_AUDIO was already declared for the analyzers.
 */
final class LoudspeakerEngine {
    interface Listener { void onLoudspeakerState(boolean live, String error); }

    private static final String TAG = "Loudspeaker";
    private static final String PREFS = "loudspeaker_prefs";
    private static final String K_FEEDBACK = "feedback_shift";
    /** A few Hz, per the frequency-shift research cited in FeedbackShifter. */
    static final double SHIFT_HZ = 5.0;
    /** Output ceiling, about -6 dBFS, so a building howl is held down instead of clipping. */
    private static final float CEILING = 0.5f;

    private static LoudspeakerEngine instance;

    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean running;
    private Thread thread;
    private Listener listener;

    static synchronized LoudspeakerEngine get(Context ctx) {
        if (instance == null) instance = new LoudspeakerEngine(ctx.getApplicationContext());
        return instance;
    }

    private LoudspeakerEngine(Context app) { this.app = app; }

    void setListener(Listener l) { listener = l; }

    boolean feedbackReduction() {
        return prefs().getBoolean(K_FEEDBACK, true);
    }

    void setFeedbackReduction(boolean on) {
        prefs().edit().putBoolean(K_FEEDBACK, on).apply();
    }

    boolean isLive() { return running; }

    /** Button pressed. Caller has already checked RECORD_AUDIO. */
    synchronized void start() {
        if (running) return;
        running = true;
        final boolean shift = feedbackReduction();
        thread = new Thread(() -> loop(shift), "Loudspeaker");
        thread.start();
    }

    /** Button released, cancelled, or the screen went away. */
    synchronized void stop() {
        running = false;
        Thread t = thread;
        thread = null;
        if (t != null) {
            try { t.join(500); } catch (InterruptedException ignored) {}
        }
    }

    private SharedPreferences prefs() {
        return app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private void loop(boolean shift) {
        try { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO); } catch (Throwable ignored) {}
        AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        int sr = 48000;
        int burst = 256;
        try {
            String s = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE);
            if (s != null) sr = Integer.parseInt(s);
            String f = am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER);
            if (f != null) burst = Math.max(64, Integer.parseInt(f));
        } catch (Throwable ignored) {}

        AudioRecord rec = null;
        AudioTrack out = null;
        int session = 0;
        String error = null;
        try {
            int minIn = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            int minOut = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (minIn <= 0 || minOut <= 0) throw new IllegalStateException("audio format not supported");
            // VOICE_PERFORMANCE (Android 10+) is Android's source for live performance; MIC before that.
            int source = Build.VERSION.SDK_INT >= 29
                    ? MediaRecorder.AudioSource.VOICE_PERFORMANCE : MediaRecorder.AudioSource.MIC;
            rec = new AudioRecord(source, sr, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, Math.max(minIn, burst * 4));
            if (rec.getState() != AudioRecord.STATE_INITIALIZED) throw new IllegalStateException("microphone unavailable");
            out = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(sr)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(Math.max(minOut, burst * 4))
                    .build();
            if (out.getState() != AudioTrack.STATE_INITIALIZED) throw new IllegalStateException("speaker unavailable");

            // Route through the app's EQ the same way the built-in player does.
            session = out.getAudioSessionId();
            if (session > 0) {
                try { EqEngine.get(app).onExternalSessionOpened(session); } catch (Throwable ignored) {}
            }

            FeedbackShifter shifter = shift ? new FeedbackShifter(sr, SHIFT_HZ) : null;
            short[] buf = new short[burst];
            float env = 0f;
            float release = (float) Math.exp(-1.0 / (0.25 * sr)); // 250 ms release
            rec.startRecording();
            out.play();
            notifyState(true, null);
            while (running) {
                int n = rec.read(buf, 0, buf.length);
                if (n <= 0) { if (n < 0) throw new IllegalStateException("microphone read failed"); continue; }
                for (int i = 0; i < n; i++) {
                    float x = buf[i] / 32768f;
                    if (shifter != null) x = shifter.process(x);
                    float a = Math.abs(x);
                    env = a > env ? a : env * release;
                    if (env > CEILING) x *= CEILING / env;
                    int v = Math.round(x * 32767f);
                    buf[i] = (short) Math.max(-32768, Math.min(32767, v));
                }
                out.write(buf, 0, n);
            }
        } catch (Throwable t) {
            error = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
            KokerLog.w(TAG, "Loudspeaker failed", t);
        } finally {
            if (rec != null) { try { rec.stop(); } catch (Throwable ignored) {} try { rec.release(); } catch (Throwable ignored) {} }
            if (out != null) { try { out.pause(); out.flush(); } catch (Throwable ignored) {} try { out.release(); } catch (Throwable ignored) {} }
            if (session > 0) {
                try { EqEngine.get(app).onExternalSessionClosed(session); } catch (Throwable ignored) {}
                // Hand the EQ back to the built-in player if it is still open.
                PlayerEngine pe = PlayerEngine.peek();
                int ps = pe == null ? 0 : pe.audioSessionId();
                if (ps > 0) {
                    try { EqEngine.get(app).onExternalSessionOpened(ps); } catch (Throwable ignored) {}
                }
            }
            running = false;
            notifyState(false, error);
        }
    }

    private void notifyState(boolean live, String error) {
        main.post(() -> {
            Listener l = listener;
            if (l != null) l.onLoudspeakerState(live, error);
        });
    }
}
