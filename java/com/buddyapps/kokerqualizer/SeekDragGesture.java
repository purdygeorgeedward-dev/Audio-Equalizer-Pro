package com.buddyapps.kokerqualizer;

/** Ignore brief brushes and vertical swipes without losing press-to-seek or scrubbing. */
final class SeekDragGesture {
    private static final long TOUCH_DELAY_MS = 120;
    private final float slop;
    private float downX, downY;
    private long downTime;
    private boolean started, rejected;

    SeekDragGesture(float slop) {
        this.slop = slop;
    }

    void down(float x, float y, long time) {
        downX = x;
        downY = y;
        downTime = time;
        started = rejected = false;
    }

    boolean move(float x, float y, long time) {
        if (!started && !rejected) {
            float dx = Math.abs(x - downX), dy = Math.abs(y - downY);
            if (dy >= slop && dy >= dx) rejected = true;
            else if (dx >= slop && dx > 1.5f * dy && time - downTime >= TOUCH_DELAY_MS) started = true;
        }
        return started;
    }

    boolean release(float x, float y, long time) {
        move(x, y, time);
        return started || (!rejected && time - downTime >= TOUCH_DELAY_MS);
    }
}
