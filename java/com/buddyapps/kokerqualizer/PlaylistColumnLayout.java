package com.buddyapps.kokerqualizer;

/** Shared header/row layout, with two independently draggable separators. All values are in dp. */
final class PlaylistColumnLayout {
    private float titleFraction = .55f, artistEndFraction = .80f;
    private int trackCount = 1;

    void setTrackCount(int count) { trackCount = Math.max(1, count); }

    private float numberWidth(float width) {
        return Math.min(width / 4f, Math.max(18f, 6f + 8f * Integer.toString(trackCount).length()));
    }

    float[] widths(float width) {
        float number = numberWidth(width);
        float room = width - number;
        float scale = Math.min(1f, room / 185f);
        float titleMin = 66f * scale, artistMin = 51f * scale, timeMin = 37f * scale;
        float first = clamp(titleFraction * room, titleMin, room - artistMin - timeMin);
        float second = clamp(artistEndFraction * room, first + artistMin, room - timeMin);
        return new float[]{number, first, second - first, room - second};
    }

    void moveDivider(int divider, float x, float width) {
        float[] w = widths(width);
        float room = width - w[0];
        if (room <= 0f || !Float.isFinite(x)) return;
        float scale = Math.min(1f, room / 185f);
        float second = w[1] + w[2];
        if (divider == 2) {
            titleFraction = clamp(x - w[0], 66f * scale, second - 51f * scale) / room;
            artistEndFraction = second / room;
        } else if (divider == 3) {
            titleFraction = w[1] / room;
            artistEndFraction = clamp(x - w[0], w[1] + 51f * scale, room - 37f * scale) / room;
        }
    }

    private static float clamp(float x, float lo, float hi) { return Math.max(lo, Math.min(hi, x)); }
}
