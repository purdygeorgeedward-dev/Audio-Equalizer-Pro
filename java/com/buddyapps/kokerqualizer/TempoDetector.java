package com.buddyapps.kokerqualizer;

/**
 * 2026-12-15: tempo (BPM) estimate from an onset envelope, written for this app (owner: "Could we integrate
 * beat detection? Like it could list the bpm for any track?" ... "Implement as needed."). The free BPM
 * libraries checked (TarsosDSP, aubio) are GPL-3, so this is our own code.
 *
 * Method: autocorrelation of the onset envelope, scored as a comb over the first four beat multiples,
 * then a check of the half-beat pulse for 3:2 mix-ups and a mild preference around 120 BPM for half or
 * double speed.
 */
final class TempoDetector {
    static final float MIN_BPM = 60f, MAX_BPM = 200f;

    static final class Result {
        final float bpm;
        /** How much the best tempo stands out from the rest; above about 1.6 there is a steady beat. */
        final float confidence;
        Result(float bpm, float confidence) { this.bpm = bpm; this.confidence = confidence; }
    }

    private TempoDetector() {}

    /** @param env onset strength per frame, {@code n} frames at {@code fs} frames per second. */
    static Result estimate(float[] env, int n, float fs) {
        if (env == null || n < fs * 6 || fs <= 0) return null;
        // Remove the slow trend so only the pulses count.
        float[] x = new float[n];
        int w = Math.max(1, Math.round(fs * 0.5f));
        double run = 0;
        for (int i = 0; i < n; i++) {
            run += env[i];
            if (i >= w) run -= env[i - w];
            float mean = (float) (run / Math.min(i + 1, w));
            x[i] = Math.max(0f, env[i] - mean);
        }
        int maxLag = Math.min(n - 1, (int) Math.ceil(fs * 60f / MIN_BPM * 4f) + 2);
        float[] r = new float[maxLag + 1];
        double r0 = 0;
        for (int i = 0; i < n; i++) r0 += x[i] * x[i];
        if (r0 <= 1e-9) return null;
        for (int lag = 1; lag <= maxLag; lag++) {
            double s = 0;
            for (int i = lag; i < n; i++) s += x[i] * x[i - lag];
            r[lag] = (float) (s / r0 * n / (n - lag));
        }
        float best = -1f, bestBpm = 0f;
        double sum = 0;
        int count = 0;
        for (float bpm = MIN_BPM; bpm <= MAX_BPM; bpm += 0.1f) {
            float score = score(r, maxLag, fs * 60f / bpm);
            sum += score;
            count++;
            double oct = Math.log(bpm / 120f) / Math.log(2);
            float weighted = score * (float) Math.exp(-0.5 * oct * oct / (0.9 * 0.9));
            if (weighted > best) { best = weighted; bestBpm = bpm; }
        }
        if (bestBpm <= 0f || count == 0) return null;
        // Half or double speed often scores nearly as well; pick between them with a firmer
        // preference for the 80-160 range where most music is counted.
        // A 3:2 mix-up (100 vs 150) is settled by the beat itself, with no range preference.
        float base = bestBpm, baseS = -1f;
        for (float m : new float[]{2f / 3f, 1f, 1.5f}) {
            float c = bestBpm * m;
            if (c < MIN_BPM || c > MAX_BPM) continue;
            float cs = refine(r, maxLag, fs, c);
            float period = fs * 60f / cs;
            // Most music splits the beat in two, so the true beat also pulses at half its length.
            float sc = (score(r, maxLag, period) + 0.5f * Math.max(0f, at(r, period / 2f))) * (m == 1f ? 1f : 0.97f);
            if (sc > baseS) { baseS = sc; base = cs; }
        }
        bestBpm = base;
        float pick = bestBpm, pickW = -1f;
        for (float m : new float[]{0.5f, 1f, 2f}) {
            float c = bestBpm * m;
            if (c < MIN_BPM || c > MAX_BPM) continue;
            float cs = refine(r, maxLag, fs, c);
            double oct = Math.log(cs / 120f) / Math.log(2);
            float wv = score(r, maxLag, fs * 60f / cs) * (float) Math.exp(-0.5 * oct * oct / (OCTAVE_SIGMA * OCTAVE_SIGMA));
            if (wv > pickW) { pickW = wv; pick = cs; }
        }
        bestBpm = pick;
        float raw = score(r, maxLag, fs * 60f / bestBpm);
        float mean = (float) (sum / count);
        float conf = mean > 1e-6f ? raw / mean : 0f;
        return new Result(bestBpm, conf);
    }

    static float OCTAVE_SIGMA = 0.5f;

    /** Best tempo within 3% of {@code bpm}. */
    private static float refine(float[] r, int maxLag, float fs, float bpm) {
        float best = -1f, at = bpm;
        for (float b = bpm * 0.97f; b <= bpm * 1.03f; b += 0.05f) {
            float sc = score(r, maxLag, fs * 60f / b);
            if (sc > best) { best = sc; at = b; }
        }
        return at;
    }

    private static float score(float[] r, int maxLag, float period) {
        float s = 0f, wsum = 0f;
        for (int k = 1; k <= 4; k++) {
            float lag = period * k;
            if (lag >= maxLag) break;
            float wk = 1f / k + 0.5f;
            s += wk * at(r, lag);
            wsum += wk;
        }
        return wsum > 0 ? s / wsum : 0f;
    }

    private static float at(float[] r, float lag) {
        int a = (int) lag;
        if (a < 1 || a + 1 >= r.length) return 0f;
        float t = lag - a;
        return r[a] * (1f - t) + r[a + 1] * t;
    }

    /**
     * Onset envelope of mono PCM: log-magnitude spectral flux, 1024-sample frames every 512 samples.
     * Returns the number of frames written to {@code out}; the frame rate is sampleRate / 512.
     */
    static final int FRAME = 1024, HOP = 512;

    static final class Flux {
        private final float[] re = new float[FRAME], im = new float[FRAME], win = new float[FRAME];
        private final float[] prev = new float[FRAME / 2];
        private final int topBin;
        private boolean first = true;

        Flux(int sampleRate) {
            for (int i = 0; i < FRAME; i++) win[i] = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * i / (FRAME - 1)));
            topBin = Math.max(8, Math.min(FRAME / 2, Math.round(8000f * FRAME / Math.max(8000, sampleRate))));
        }

        /** One frame of FRAME samples starting at {@code off}; returns its onset strength. */
        float frame(float[] pcm, int off) {
            for (int i = 0; i < FRAME; i++) { re[i] = pcm[off + i] * win[i]; im[i] = 0f; }
            fft(re, im);
            float flux = 0f;
            for (int b = 1; b < topBin; b++) {
                float m = (float) Math.log1p(100.0 * Math.hypot(re[b], im[b]));
                if (!first) flux += Math.max(0f, m - prev[b]);
                prev[b] = m;
            }
            first = false;
            return flux;
        }
    }

    /** In-place radix-2 FFT; length must be a power of two. */
    static void fft(float[] re, float[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) { float t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2 * Math.PI / len;
            float wr = (float) Math.cos(ang), wi = (float) Math.sin(ang);
            for (int i = 0; i < n; i += len) {
                float cr = 1f, ci = 0f;
                for (int k = 0; k < len / 2; k++) {
                    int a = i + k, b = a + len / 2;
                    float tr = re[b] * cr - im[b] * ci, ti = re[b] * ci + im[b] * cr;
                    re[b] = re[a] - tr; im[b] = im[a] - ti;
                    re[a] += tr; im[a] += ti;
                    float nr = cr * wr - ci * wi;
                    ci = cr * wi + ci * wr;
                    cr = nr;
                }
            }
        }
    }

    /** "128 BPM" style text; rounds to a whole beat. */
    static String label(float bpm) {
        return Math.round(bpm) + " BPM";
    }
}
