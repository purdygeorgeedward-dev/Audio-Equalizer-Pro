package com.buddyapps.kokerqualizer;

/** Axis lock for timeline touches. A tap is never a seek. */
final class TimelineDrag {
    private final float slop;
    private float downX, downY;
    private boolean armed, horizontal;

    TimelineDrag(float slop) { this.slop = slop; }

    boolean begin(float x, float y, float centerX, float centerY, float radius) {
        reset();
        float dx = x - centerX, dy = y - centerY;
        armed = dx * dx + dy * dy <= radius * radius;
        downX = x;
        downY = y;
        return armed;
    }

    boolean move(float x, float y) {
        if (!armed || horizontal) return horizontal;
        float dx = Math.abs(x - downX), dy = Math.abs(y - downY);
        if (dy > slop && dy >= dx) armed = false;
        else if (dx > slop && dx > dy) horizontal = true;
        return horizontal;
    }

    void reset() { armed = horizontal = false; }
}
