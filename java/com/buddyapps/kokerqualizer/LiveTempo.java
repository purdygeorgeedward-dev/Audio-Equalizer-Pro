package com.buddyapps.kokerqualizer;

/**
 * 2026-12-15: live BPM estimate from the visualizer's level snapshots, for radio, podcasts and other apps,
 * where the app can't read the whole file (owner: "Could it detect music in podcasts like All Songs
 * Considered, World Cafe, or Coverville?"). Android gives at most 20 snapshots a second, so this is an
 * estimate; it reports a tempo only while a steady beat is heard, so talk shows none.
 */
final class LiveTempo {
    private static final LiveTempo INSTANCE = new LiveTempo();
    static LiveTempo get() { return INSTANCE; }

    static final float GRID_HZ = 100f;
    private static final int WINDOW_S = 16;
    private static final int SIZE = (int) (GRID_HZ * WINDOW_S);
    private static final long MIN_LISTEN_MS = 8000;
    static final float MIN_CONFIDENCE = 1.6f;

    private final float[] grid = new float[SIZE];
    private long startMs = -1, lastMs = -1, lastEstimateMs = 0;
    private float lastLevel;
    private int filled;
    private volatile float bpm;  // 0 = none
    private float shown;

    private LiveTempo() {}

    synchronized void reset() {
        startMs = -1;
        lastMs = -1;
        filled = 0;
        lastCell = Integer.MIN_VALUE;
        lastEstimateMs = 0;
        bpm = 0f;
        shown = 0f;
        java.util.Arrays.fill(grid, 0f);
    }

    /** Current estimate, or 0 when no steady beat is heard. */
    float bpm() { return bpm; }

    /** One level snapshot (RMS 0..1) taken at {@code nowMs}. */
    synchronized void feed(long nowMs, float level) {
        float lv = (float) Math.log(level + 0.003f);
        if (lastMs < 0 || nowMs - lastMs > 1000 || nowMs <= lastMs) {
            if (lastMs >= 0 && nowMs - lastMs > 1000) { filled = 0; startMs = -1; }  // gap: start over
            if (startMs < 0) startMs = nowMs;
            lastMs = nowMs;
            lastLevel = lv;
            return;
        }
        // Spread the rise in level since the last snapshot over the grid cells in between.
        long a = lastMs, b = nowMs;
        float rise = Math.max(0f, lv - lastLevel);
        int cells = Math.max(1, Math.round((b - a) * GRID_HZ / 1000f));
        int start = Math.round(a * GRID_HZ / 1000f);
        float tri = rise / cells;
        for (int k = 1; k <= cells; k++) {
            // most of the rise lands at the newer snapshot
            float wgt = 2f * k / (cells + 1);
            put(start + k, tri * wgt);
        }
        lastMs = nowMs;
        lastLevel = lv;
        if (nowMs - startMs >= MIN_LISTEN_MS && nowMs - lastEstimateMs >= 1500) {
            lastEstimateMs = nowMs;
            estimate();
        }
    }

    private int lastCell = Integer.MIN_VALUE;

    private void put(int cell, float v) {
        if (lastCell != Integer.MIN_VALUE) {
            for (int c = lastCell + 1; c < cell; c++) { grid[Math.floorMod(c, SIZE)] = 0f; filled++; }
        }
        if (cell > lastCell) { grid[Math.floorMod(cell, SIZE)] = 0f; filled++; lastCell = cell; }
        grid[Math.floorMod(cell, SIZE)] += v;
    }

    private void estimate() {
        int n = Math.min(filled, SIZE);
        if (n < GRID_HZ * 6) return;
        float[] env = new float[n];
        int end = lastCell;
        for (int i = 0; i < n; i++) env[i] = grid[Math.floorMod(end - n + 1 + i, SIZE)];
        // Smooth a little: the snapshots are coarse.
        float[] sm = new float[n];
        int r = 4;
        for (int i = 0; i < n; i++) {
            float s = 0f, ws = 0f;
            for (int d = -r; d <= r; d++) {
                int j = i + d;
                if (j < 0 || j >= n) continue;
                float w = (float) Math.exp(-0.5 * d * d / 4.0);
                s += env[j] * w;
                ws += w;
            }
            sm[i] = s / ws;
        }
        TempoDetector.Result res = TempoDetector.estimate(sm, n, GRID_HZ);
        if (res == null || res.confidence < MIN_CONFIDENCE) { bpm = 0f; shown = 0f; return; }
        // Hold a shown value unless the new one is clearly different, so the number doesn't flicker.
        if (shown > 0f && Math.abs(res.bpm - shown) < 2.5f) shown = shown * 0.7f + res.bpm * 0.3f;
        else shown = res.bpm;
        bpm = shown;
    }
}
