package com.buddyapps.kokerqualizer;

/**
 * 2026-12-11: frequency shifter for the push-to-talk loudspeaker (experiment).
 *
 * <p>Shifting every frequency up by a few Hz breaks the loop that builds a howl between the
 * phone's microphone and speaker. Research on frequency shifting for feedback reduction
 * (Scheuing and Yang, University of Stuttgart, 2006) uses shifts of a few Hz and calls shifts
 * under 15 Hz negligible for speech. Single-sideband shift: an FIR Hilbert transformer gives the
 * 90-degree path, the input is delayed to match, and the pair is rotated by a phase ramp:
 * y = x·cos(phi) − H{x}·sin(phi).
 *
 * <p>Plain Java, no Android classes. Mono float samples in -1..1.
 */
final class FeedbackShifter {
    static final int TAPS = 255;           // odd: linear phase, delay (TAPS-1)/2 samples
    private static final int HALF = (TAPS - 1) / 2;

    private final float[] h = new float[TAPS];
    private final float[] ring = new float[TAPS];
    private int pos;
    private double phase;
    private final double step;

    FeedbackShifter(int sampleRate, double shiftHz) {
        // Ideal Hilbert impulse response 2/(pi*n) for odd n, 0 for even n, with a Blackman window.
        for (int i = 0; i < TAPS; i++) {
            int n = i - HALF;
            double ideal = (n % 2 == 0) ? 0.0 : 2.0 / (Math.PI * n);
            double w = 0.42 - 0.5 * Math.cos(2 * Math.PI * i / (TAPS - 1))
                    + 0.08 * Math.cos(4 * Math.PI * i / (TAPS - 1));
            h[i] = (float) (ideal * w);
        }
        step = 2 * Math.PI * shiftHz / Math.max(8000, sampleRate);
    }

    float process(float x) {
        ring[pos] = x;
        // Convolution: newest sample at pos, oldest at pos+1.
        float hil = 0f;
        int idx = pos;
        for (int k = 0; k < TAPS; k++) {
            hil += h[k] * ring[idx];
            idx = (idx == 0) ? TAPS - 1 : idx - 1;
        }
        int d = pos - HALF;
        if (d < 0) d += TAPS;
        float delayed = ring[d];
        pos = (pos + 1) % TAPS;
        float y = (float) (delayed * Math.cos(phase) - hil * Math.sin(phase));
        phase += step;
        if (phase > 2 * Math.PI) phase -= 2 * Math.PI;
        return y;
    }

    void reset() {
        java.util.Arrays.fill(ring, 0f);
        pos = 0;
        phase = 0;
    }
}
