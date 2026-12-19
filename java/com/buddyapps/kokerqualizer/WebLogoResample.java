package com.buddyapps.kokerqualizer;

/** Separable Lanczos-3 downsampling in premultiplied color for transparent Web logos. */
final class WebLogoResample {
    private static final int MAX_SIDE = 512;

    private WebLogoResample() {}

    static int[] downsample(int[] pixels, int sourceW, int sourceH, int width, int height) {
        if (sourceW < 1 || sourceH < 1 || sourceW > MAX_SIDE || sourceH > MAX_SIDE
                || width < 1 || height < 1 || width > sourceW || height > sourceH
                || pixels.length != sourceW * sourceH) throw new IllegalArgumentException("logo dimensions");
        if (sourceW == width && sourceH == height) return pixels.clone();
        Weights[] hWeights = weights(sourceW, width);
        Weights[] vWeights = weights(sourceH, height);
        float[] rows = new float[width * sourceH * 4];
        for (int y = 0; y < sourceH; y++) {
            for (int x = 0; x < width; x++) {
                Weights w = hWeights[x];
                int dest = (y * width + x) * 4;
                for (int k = 0; k < w.index.length; k++) {
                    int rgba = pixels[y * sourceW + w.index[k]];
                    float a = rgba >>> 24;
                    float p = w.weight[k];
                    rows[dest] += p * a;
                    rows[dest + 1] += p * a * ((rgba >>> 16) & 255);
                    rows[dest + 2] += p * a * ((rgba >>> 8) & 255);
                    rows[dest + 3] += p * a * (rgba & 255);
                }
            }
        }
        int[] out = new int[width * height];
        for (int y = 0; y < height; y++) {
            Weights w = vWeights[y];
            for (int x = 0; x < width; x++) {
                float a = 0, r = 0, g = 0, b = 0;
                for (int k = 0; k < w.index.length; k++) {
                    int i = (w.index[k] * width + x) * 4;
                    float p = w.weight[k];
                    a += p * rows[i]; r += p * rows[i + 1]; g += p * rows[i + 2]; b += p * rows[i + 3];
                }
                int alpha = clamp(a);
                if (alpha != 0) out[y * width + x] = alpha << 24
                        | clamp(r / a) << 16 | clamp(g / a) << 8 | clamp(b / a);
            }
        }
        return out;
    }

    private static Weights[] weights(int from, int to) {
        Weights[] table = new Weights[to];
        double ratio = from / (double) to;
        double radius = 3 * ratio;
        for (int i = 0; i < to; i++) {
            double center = (i + 0.5) * ratio - 0.5;
            int first = Math.max(0, (int) Math.ceil(center - radius));
            int last = Math.min(from - 1, (int) Math.floor(center + radius));
            Weights w = new Weights(last - first + 1);
            double sum = 0;
            for (int j = 0; j < w.index.length; j++) {
                w.index[j] = first + j;
                double x = (w.index[j] - center) / ratio;
                double value = x == 0.0 ? 1.0 : sinc(x) * sinc(x / 3);
                w.weight[j] = (float) value;
                sum += value;
            }
            for (int j = 0; j < w.weight.length; j++) w.weight[j] /= sum;
            table[i] = w;
        }
        return table;
    }

    private static double sinc(double x) {
        double rad = Math.PI * x;
        return Math.sin(rad) / rad;
    }

    private static int clamp(float x) { return Math.max(0, Math.min(255, Math.round(x))); }

    private static final class Weights {
        final int[] index;
        final float[] weight;
        Weights(int size) { index = new int[size]; weight = new float[size]; }
    }
}
