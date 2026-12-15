package com.buddyapps.kokerqualizer;

import android.graphics.Bitmap;

/**
 * 2026-12-15: Lanczos (a = 3) resampling for the full-size cover, so a small cover blown up to the panel
 * width stays clean instead of soft (owner: "I think it's cool to blow up to full width, but I think it
 * might need some kind of Lanczos resampling." ... "Image up front with option to resample and blow up
 * clean"). Written for this app; separable, horizontal pass then vertical, on 8-bit RGB.
 */
final class CoverResample {
    private static final int A = 3;

    private CoverResample() {}

    /** A new bitmap of {@code w} x {@code h}, or null if the source is unusable. Run off the main thread. */
    static Bitmap lanczos(Bitmap src, int w, int h) {
        if (src == null || src.isRecycled() || w <= 0 || h <= 0) return null;
        int sw = src.getWidth(), sh = src.getHeight();
        if (sw <= 0 || sh <= 0) return null;
        // Keep memory sane on huge targets.
        if ((long) w * h > 4_000_000L) return null;
        int[] in = new int[sw * sh];
        src.getPixels(in, 0, sw, 0, 0, sw, sh);
        float[] tmp = new float[w * sh * 4];
        pass(in, null, sw, sh, w, true, tmp);
        int[] out = new int[w * h];
        passV(tmp, w, sh, h, out);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.setPixels(out, 0, w, 0, 0, w, h);
        return b;
    }

    private static double kernel(double x) {
        if (x == 0) return 1;
        if (x <= -A || x >= A) return 0;
        double px = Math.PI * x;
        return A * Math.sin(px) * Math.sin(px / A) / (px * px);
    }

    /** Horizontal pass: int ARGB rows of width sw to float RGBA rows of width w. */
    private static void pass(int[] in, float[] unused, int sw, int sh, int w, boolean h, float[] out) {
        double scale = (double) sw / w;
        double support = A * Math.max(1.0, scale);
        double ks = Math.max(1.0, scale);
        for (int x = 0; x < w; x++) {
            double center = (x + 0.5) * scale - 0.5;
            int lo = (int) Math.floor(center - support), hi = (int) Math.ceil(center + support);
            int n = hi - lo + 1;
            double[] wt = new double[n];
            double sum = 0;
            for (int k = 0; k < n; k++) { wt[k] = kernel((lo + k - center) / ks); sum += wt[k]; }
            for (int k = 0; k < n; k++) wt[k] /= sum;
            for (int y = 0; y < sh; y++) {
                double a = 0, r = 0, g = 0, b = 0;
                int row = y * sw;
                for (int k = 0; k < n; k++) {
                    int sx = Math.min(sw - 1, Math.max(0, lo + k));
                    int c = in[row + sx];
                    double q = wt[k];
                    a += q * (c >>> 24); r += q * ((c >> 16) & 0xFF); g += q * ((c >> 8) & 0xFF); b += q * (c & 0xFF);
                }
                int o = (y * w + x) * 4;
                out[o] = (float) a; out[o + 1] = (float) r; out[o + 2] = (float) g; out[o + 3] = (float) b;
            }
        }
    }

    /** Vertical pass: float RGBA of w x sh to int ARGB of w x h. */
    private static void passV(float[] in, int w, int sh, int h, int[] out) {
        double scale = (double) sh / h;
        double support = A * Math.max(1.0, scale);
        double ks = Math.max(1.0, scale);
        for (int y = 0; y < h; y++) {
            double center = (y + 0.5) * scale - 0.5;
            int lo = (int) Math.floor(center - support), hi = (int) Math.ceil(center + support);
            int n = hi - lo + 1;
            double[] wt = new double[n];
            double sum = 0;
            for (int k = 0; k < n; k++) { wt[k] = kernel((lo + k - center) / ks); sum += wt[k]; }
            for (int k = 0; k < n; k++) wt[k] /= sum;
            for (int x = 0; x < w; x++) {
                double a = 0, r = 0, g = 0, b = 0;
                for (int k = 0; k < n; k++) {
                    int sy = Math.min(sh - 1, Math.max(0, lo + k));
                    int o = (sy * w + x) * 4;
                    double q = wt[k];
                    a += q * in[o]; r += q * in[o + 1]; g += q * in[o + 2]; b += q * in[o + 3];
                }
                out[y * w + x] = (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
            }
        }
    }

    private static int clamp(double v) {
        int i = (int) Math.round(v);
        return i < 0 ? 0 : i > 255 ? 255 : i;
    }
}
