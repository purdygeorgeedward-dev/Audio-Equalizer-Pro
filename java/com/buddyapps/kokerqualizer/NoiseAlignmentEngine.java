package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioRecordingConfiguration;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.util.Log;
import android.os.Looper;
import android.os.Process;

/** Foreground-only experiment. The microphone is never routed into the speaker. */
final class NoiseAlignmentEngine {
    static final int RATE = 48000;
    static final int DEFAULT_CAPTURE_SECONDS = 6;
    static final int MIN_CAPTURE_SECONDS = 3, MAX_CAPTURE_SECONDS = 20;
    static final int IDLE=0, RECORDING=1, PLAYING=2, STOPPING=3, ANALYZING=4;
    // Digital peak, not an acoustic SPL measurement. Always starts muted.
    private static final double MAX_PEAK=.10;
    private final Context app;
    private final AudioManager manager;
    private volatile boolean running;
    private volatile Thread worker;
    private volatile AudioRecord mic;
    private volatile AudioTrack track;
    volatile NoiseProfile profile;
    volatile int state=IDLE;
    volatile int error, capturedFrames;
    volatile int captureSeconds=DEFAULT_CAPTURE_SECONDS;
    volatile double offset, level, liveRms=-1;

    NoiseAlignmentEngine(Context ctx) {
        app=ctx.getApplicationContext();
        manager=(AudioManager)app.getSystemService(Context.AUDIO_SERVICE);
    }

    synchronized void record(int requestedSeconds) {
        if (worker != null) return;
        final int seconds=Math.max(MIN_CAPTURE_SECONDS,Math.min(MAX_CAPTURE_SECONDS,requestedSeconds));
        captureSeconds=seconds;
        profile=null; error=0; capturedFrames=0; offset=0; level=0; liveRms=-1;
        running=true; state=RECORDING;
        worker=new Thread(() -> capture(seconds),"NoiseProfile");
        worker.start();
    }

    synchronized void play() {
        if (worker!=null || profile==null) return;
        error=0; level=0; liveRms=-1; running=true; state=PLAYING;
        final NoiseProfile p=profile;
        worker=new Thread(() -> output(p),"NoiseAlignment");
        worker.start();
    }

    synchronized void stop() {
        running=false; level=0;
        if (worker==null) return;
        state=STOPPING;
        AudioTrack t=track;
        if (t!=null) {
            try { t.pause(); t.flush(); } catch (RuntimeException ignored) {}
        }
        AudioRecord r=mic;
        if (r!=null) try { r.stop(); } catch (RuntimeException ignored) {}
    }

    void nudge(double samples) {
        NoiseProfile p=profile;
        if (p!=null) offset=p.wrap(offset+samples);
    }

    void resetPhase() { offset=0; }

    void gain(float value) { level=Math.max(0,Math.min(1,value)); }

    private AudioRecord startMic() {
        int bytes=AudioRecord.getMinBufferSize(RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
        if (bytes<=0) throw new IllegalStateException("Microphone format unavailable");
        boolean raw=manager!=null && "true".equalsIgnoreCase(
                manager.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED));
        int preferred=raw ? MediaRecorder.AudioSource.UNPROCESSED : MediaRecorder.AudioSource.VOICE_RECOGNITION;
        for (int source : new int[]{preferred, MediaRecorder.AudioSource.MIC}) {
            AudioRecord r=null;
            boolean started=false;
            try {
                synchronized (this) {
                    if (!running) return null;
                    r=new AudioRecord(source,RATE,AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT,Math.max(bytes,3840));
                    mic=r;
                    if (r.getState()!=AudioRecord.STATE_INITIALIZED)
                        throw new IllegalStateException("Microphone unavailable");
                    r.startRecording();
                    if (r.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)
                        throw new IllegalStateException("Microphone did not start");
                    started=true;
                }
                return r;
            } catch (RuntimeException e) {
                if (source==MediaRecorder.AudioSource.MIC) throw e;
                Log.d("NoiseAlignment","Preferred microphone source failed; trying MIC",e);
            } finally {
                if (!started) closeMic(r);
            }
        }
        throw new IllegalStateException("Microphone unavailable");
    }

    private void capture(int seconds) {
        AudioRecord r=null;
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
            r=startMic();
            if (r==null) return;
            short[] sample=new short[RATE*seconds];
            int at=0;
            boolean nonzero=false;
            int nextMicCheck=0;
            while (running && at<sample.length) {
                if (at>=nextMicCheck && Build.VERSION.SDK_INT>=29) {
                    AudioRecordingConfiguration config=r.getActiveRecordingConfiguration();
                    if (config!=null && config.isClientSilenced()) {
                        error=R.string.noise_input_silenced;
                        return;
                    }
                    nextMicCheck=at+RATE/4;
                }
                int n=r.read(sample,at,Math.min(960,sample.length-at),AudioRecord.READ_BLOCKING);
                if (n<=0) {
                    if (running) throw new IllegalStateException("Microphone read failed: "+n);
                    return;
                }
                for (int i=at; !nonzero && i<at+n; i++) nonzero=sample[i]!=0;
                at+=n;
                capturedFrames=at;
            }
            closeMic(r); r=null;
            if (!running || at!=sample.length) return;
            if (!nonzero) {
                error=R.string.noise_no_input;
                return;
            }
            synchronized (this) {
                if (!running) return;
                state=ANALYZING;
            }
            NoiseProfile p=NoiseProfile.analyze(sample,RATE);
            synchronized (this) {
                if (!running) return;
                profile=p;
                if (p==null) error=R.string.noise_no_profile;
            }
        } catch (RuntimeException e) {
            if (running) {
                Log.w("NoiseAlignment","Could not capture microphone samples",e);
                error=R.string.noise_record_failed;
            }
        } finally {
            closeMic(r);
            finished();
        }
    }

    private void output(NoiseProfile p) {
        AudioTrack t=null; AudioRecord r=null; AudioFocusRequest focus=null;
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
            if (manager==null) throw new IllegalStateException("Audio manager unavailable");
            AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            final Thread owner=Thread.currentThread();
            focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs).setOnAudioFocusChangeListener(change -> {
                        if (change<0 && worker==owner) stop();
                    },new Handler(Looper.getMainLooper())).build();
            if (manager.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
                throw new IllegalStateException("Audio focus unavailable");
            int bytes=AudioTrack.getMinBufferSize(RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if (bytes<=0) throw new IllegalStateException("Audio output format unavailable");
            t=new AudioTrack.Builder().setAudioAttributes(attrs)
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(Math.max(bytes,1920)).setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY).build();
            track=t;
            if (t.getState()!=AudioTrack.STATE_INITIALIZED) throw new IllegalStateException("Audio output unavailable");
            r=startMic();
            if (r==null || !running) return;
            t.play();
            short[] out=new short[240], in=new short[960];
            double phase=0, delay=offset, gain=0, sum=0, sumSq=0;
            int seen=0;
            android.media.AudioDeviceInfo route=null;
            while (running) {
                // Slew the phase and gain, avoiding discontinuities when controls are nudged.
                for (int i=0; i<out.length; i++) {
                    double diff=p.wrap(offset-delay);
                    delay=p.wrap(delay+Math.max(-.15,Math.min(.15,diff)));
                    gain+=Math.max(-.00025,Math.min(.00025,level*MAX_PEAK-gain));
                    out[i]=(short)Math.round(-p.at(phase-delay)*gain*32767);
                    phase+=1;
                    if (phase>=p.period) phase-=p.period;
                }
                int written=0;
                while (running && written<out.length) {
                    int n=t.write(out,written,out.length-written,AudioTrack.WRITE_BLOCKING);
                    if (n<=0) { if (running) throw new IllegalStateException("Audio output stopped"); break; }
                    written+=n;
                }
                // Stop instead of unexpectedly moving the experiment to another output route.
                android.media.AudioDeviceInfo current=t.getRoutedDevice();
                if (current!=null) {
                    if (route!=null && route.getId()!=current.getId()) {
                        error=R.string.noise_route_changed;
                        break;
                    }
                    route=current;
                }
                int n=r.read(in,0,in.length,AudioRecord.READ_NON_BLOCKING);
                if (n<0 && running) throw new IllegalStateException("Microphone monitor stopped");
                for (int i=0;i<n;i++) { double v=in[i]/32768.0; sum+=v; sumSq+=v*v; seen++; }
                if (seen>=RATE/10) {
                    liveRms=Math.sqrt(Math.max(0,sumSq/seen-(sum/seen)*(sum/seen)));
                    sum=0; sumSq=0; seen=0;
                }
            }
        } catch (RuntimeException e) {
            if (running) error=R.string.noise_play_failed;
        } finally {
            track=null;
            if (t!=null) {
                try { t.pause(); t.flush(); } catch (RuntimeException ignored) {}
                try { t.release(); } catch (RuntimeException ignored) {}
            }
            closeMic(r);
            if (focus!=null && manager!=null) {
                try { manager.abandonAudioFocusRequest(focus); } catch (RuntimeException ignored) {}
            }
            finished();
        }
    }

    private void closeMic(AudioRecord r) {
        mic=null;
        if (r!=null) {
            try { r.stop(); } catch (RuntimeException ignored) {}
            try { r.release(); } catch (RuntimeException ignored) {}
        }
    }

    private synchronized void finished() {
        level=0; running=false; worker=null; state=IDLE; liveRms=-1;
    }
}
