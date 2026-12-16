package com.buddyapps.kokerqualizer;

/** A brush or a vertical swipe must not seek. Once a horizontal scrub starts, keep tracking it. */
final class SeekDragGesture {
    private final float slop;
    private float downX, downY;
    private boolean started, rejected;

    SeekDragGesture(float slop) {
        this.slop = slop;
    }

    void down(float x, float y) {
        downX = x;
        downY = y;
        started = rejected = false;
    }

    boolean move(float x, float y) {
        if (!started && !rejected) {
            float dx = Math.abs(x - downX), dy = Math.abs(y - downY);
            if (dx >= slop && dx > 1.5f * dy) started = true;
            else if (dy >= slop && dy >= dx) rejected = true;
        }
        return started;
    }
}
