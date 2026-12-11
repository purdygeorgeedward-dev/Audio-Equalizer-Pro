package com.buddyapps.kokerqualizer;

/** One gesture snapshot: recompute from the starting curve instead of adding on every frame. */
final class LinkedBandDrag {
    private Object owner;
    private float[] initial;
    private int lastBand = -1, group;

    void finish() {
        owner = null;
        initial = null;
        lastBand = -1;
    }

    float[] move(Object preset, float[] current, int band, int groupSize, float gain, float limit) {
        if (groupSize <= 0 || band < 0 || band >= current.length / groupSize || !Float.isFinite(gain)) {
            return current.clone();
        }
        if (owner != preset || initial == null || lastBand != band || group != groupSize
                || initial.length != current.length) {
            owner = preset;
            initial = current.clone();
            lastBand = band;
            group = groupSize;
        }
        float target = clamp(gain, limit);
        float start = 0f;
        for (int j = 0; j < groupSize; j++) start += initial[band * groupSize + j];
        float delta = target - start / groupSize;
        float[] result = initial.clone();
        if (delta == 0f) return result;
        // Sidebands follow with 50% / 20% of the movement. No wrap at the ends.
        for (int b = Math.max(0, band - 2); b <= Math.min(current.length / groupSize - 1, band + 2); b++) {
            int distance = Math.abs(b - band);
            float weight = distance == 1 ? 0.5f : 0.2f;
            for (int j = 0; j < groupSize; j++) {
                int index = b * groupSize + j;
                result[index] = distance == 0 ? target : clamp(initial[index] + delta * weight, limit);
            }
        }
        return result;
    }

    private static float clamp(float gain, float limit) {
        return Math.max(-limit, Math.min(limit, gain));
    }
}
