package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.OverScroller;

/**
 * 2026-12-15: the player as one scrolling page of two full screens (owner: "How about scroll down for
 * selection?" ... "All one scrolling screen." ... "Like up top you get one whole screen of stuff and then
 * below it you get another whole screen of stuff." ... "Make it work."). Screen 0 is Now Playing with the
 * controls and mode buttons; screen 1 is the current mode's selector. Each child is exactly one screen
 * tall. A vertical drag moves between them and settles on one; a list inside a screen scrolls first, and
 * only a drag past its end moves the page.
 *
 * 2026-12-15 (later, after beta.37 on the owner's phone): no snapping and no forced screen height for Now
 * Playing (owner: "Keep the top until the user decides to fold it away, but the UI should scroll down
 * smoothly as needed."). The outer page still scrolls freely to the selector, but Now Playing
 * occupies one viewport so the playback and source controls are always visible. Oversized artwork
 * can scroll inside the upper area. The snapping version is kept below in comments.
 */
final class TwoScreenPager extends ViewGroup {
    interface Listener { void onScreenChanged(int screen); }

    private final OverScroller scroller;
    private final int touchSlop, minFling, maxFling;
    private VelocityTracker velocity;
    private float downX, downY, lastY;
    private boolean dragging;
    private int screen;
    private boolean selectorAvailable = true;
    private boolean pinSelector;  // keep the selector in view across layouts after setScreen(1)
    private Listener listener;

    TwoScreenPager(Context ctx) {
        super(ctx);
        scroller = new OverScroller(ctx);
        ViewConfiguration vc = ViewConfiguration.get(ctx);
        touchSlop = vc.getScaledTouchSlop();
        minFling = vc.getScaledMinimumFlingVelocity();
        maxFling = vc.getScaledMaximumFlingVelocity();
        setClipChildren(true);
    }

    void setListener(Listener l) { listener = l; }

    int screen() { return screen; }

    void setSelectorAvailable(boolean available) {
        if (selectorAvailable == available) return;
        selectorAvailable = available;
        if (!available) setScreen(0, false);
    }

    /** Top of the selector screen, which is also the furthest the page scrolls. */
    private int selectorTop() { return selectorAvailable && getChildCount() > 0 ? getChildAt(0).getMeasuredHeight() : 0; }

    /** Scrolls to the top of Now Playing (0) or to the selector (1), sliding there when {@code animate}. */
    void setScreen(int which, boolean animate) {
        which = !selectorAvailable || which <= 0 ? 0 : 1;
        pinSelector = which == 1;
        int target = which == 1 ? selectorTop() : 0;
        boolean changed = which != screen;
        screen = which;
        if (!animate || getHeight() <= 0) {
            scroller.forceFinished(true);
            scrollTo(0, target);
        } else {
            scroller.startScroll(0, getScrollY(), 0, target - getScrollY(), 360);
            postInvalidateOnAnimation();
        }
        if (changed && listener != null) listener.onScreenChanged(screen);
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
        int cw = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), ch = MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY);
        // Now Playing fits the viewport; its artwork gets the space left by the fixed controls.
        // The outer pager still scrolls freely to the selector (no snapping).
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(cw, ch);
        setMeasuredDimension(w, h);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l, y = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            c.layout(0, y, w, y + c.getMeasuredHeight());
            y += c.getMeasuredHeight();
        }
        if (scroller.isFinished() && !dragging) {
            int max = selectorTop();
            scrollTo(0, pinSelector ? max : Math.max(0, Math.min(max, getScrollY())));
        }
    }

    @Override public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            scrollTo(0, scroller.getCurrY());
            postInvalidateOnAnimation();
            if (scroller.isFinished()) settle();
        }
    }

    /** Works out which screen most of the view shows, once the page has stopped. */
    private void settle() {
        int max = selectorTop();
        int now = max > 0 && getScrollY() > max - getHeight() / 2 ? 1 : 0;
        pinSelector = getScrollY() >= max - 1;
        if (now != screen) {
            screen = now;
            if (listener != null) listener.onScreenChanged(screen);
        }
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (!selectorAvailable) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = lastY = e.getY();
                dragging = !scroller.isFinished();
                if (dragging) scroller.forceFinished(true);
                trackStart(e);
                return dragging;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getX() - downX, dy = e.getY() - downY;
                if (Math.abs(dy) < touchSlop || Math.abs(dy) < Math.abs(dx) * 1.5f) return false;
                int dir = dy < 0 ? 1 : -1;  // the scroll direction the drag asks for
                if (dir < 0 && getScrollY() <= 0) return false;
                if (dir > 0 && getScrollY() >= selectorTop()) return false;
                // A list under the finger that can still scroll that way scrolls first.
                if (innerCanScroll(this, (int) downX, (int) downY + getScrollY(), dir)) return false;
                dragging = true;
                lastY = e.getY();
                getParent().requestDisallowInterceptTouchEvent(true);
                if (velocity != null) velocity.addMovement(e);
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                recycle();
                return false;
        }
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!selectorAvailable) return false;
        if (velocity == null) trackStart(e);
        velocity.addMovement(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (!dragging) {
                    float dy = e.getY() - downY;
                    if (Math.abs(dy) < touchSlop) return true;
                    dragging = true;
                    lastY = e.getY();
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                int y = Math.round(getScrollY() - (e.getY() - lastY));
                y = Math.max(0, Math.min(selectorTop(), y));
                scrollTo(0, y);
                lastY = e.getY();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (dragging) {
                    velocity.computeCurrentVelocity(1000, maxFling);
                    float vy = velocity.getYVelocity();
                    dragging = false;
                    if (Math.abs(vy) > minFling) {
                        scroller.fling(0, getScrollY(), 0, Math.round(-vy), 0, 0, 0, selectorTop());
                        postInvalidateOnAnimation();
                    } else {
                        settle();
                    }
                }
                recycle();
                return true;
            }
        }
        return true;
    }

    private void trackStart(MotionEvent e) {
        if (velocity == null) velocity = VelocityTracker.obtain();
        else velocity.clear();
        velocity.addMovement(e);
    }

    private void recycle() {
        if (velocity != null) { velocity.recycle(); velocity = null; }
    }

    /** True when a visible view under (x, y) in {@code group}'s content coordinates can still scroll {@code dir}. */
    private static boolean innerCanScroll(ViewGroup group, int x, int y, int dir) {
        Rect r = new Rect();
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            View c = group.getChildAt(i);
            if (c.getVisibility() != VISIBLE) continue;
            r.set(c.getLeft(), c.getTop(), c.getRight(), c.getBottom());
            if (!r.contains(x, y)) continue;
            if (c.canScrollVertically(dir)) return true;
            if (c instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) c;
                int cx = x - c.getLeft() + g.getScrollX(), cy = y - c.getTop() + g.getScrollY();
                if (innerCanScroll(g, cx, cy, dir)) return true;
            }
        }
        return false;
    }
}

// 2026-12-15: the snapping version, one screen per child (beta.37). Old:
// final class TwoScreenPager extends ViewGroup {
//     interface Listener { void onScreenChanged(int screen); }
//
//     private final OverScroller scroller;
//     private final int touchSlop, minFling;
//     private VelocityTracker velocity;
//     private float downX, downY, lastY;
//     private boolean dragging;
//     private int screen;
//     private Listener listener;
//
//     TwoScreenPager(Context ctx) {
//         super(ctx);
//         scroller = new OverScroller(ctx);
//         ViewConfiguration vc = ViewConfiguration.get(ctx);
//         touchSlop = vc.getScaledTouchSlop();
//         minFling = vc.getScaledMinimumFlingVelocity() * 4;
//         setClipChildren(true);
//     }
//
//     void setListener(Listener l) { listener = l; }
//
//     int screen() { return screen; }
//
//     /** Shows screen 0 (Now Playing) or 1 (the selector), sliding there when {@code animate}. */
//     void setScreen(int which, boolean animate) {
//         which = which <= 0 ? 0 : 1;
//         int target = which * getHeight();
//         boolean changed = which != screen;
//         screen = which;
//         if (!animate || getHeight() <= 0) {
//             scroller.forceFinished(true);
//             scrollTo(0, target);
//         } else {
//             scroller.startScroll(0, getScrollY(), 0, target - getScrollY(), 320);
//             postInvalidateOnAnimation();
//         }
//         if (changed && listener != null) listener.onScreenChanged(screen);
//     }
//
//     @Override protected void onMeasure(int wSpec, int hSpec) {
//         int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
//         int cw = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), ch = MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY);
//         for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(cw, ch);
//         setMeasuredDimension(w, h);
//     }
//
//     @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
//         int h = b - t, w = r - l;
//         for (int i = 0; i < getChildCount(); i++) getChildAt(i).layout(0, i * h, w, (i + 1) * h);
//         if (scroller.isFinished() && !dragging) scrollTo(0, screen * h);
//     }
//
//     @Override public void computeScroll() {
//         if (scroller.computeScrollOffset()) {
//             scrollTo(0, scroller.getCurrY());
//             postInvalidateOnAnimation();
//         }
//     }
//
//     @Override public boolean onInterceptTouchEvent(MotionEvent e) {
//         switch (e.getActionMasked()) {
//             case MotionEvent.ACTION_DOWN:
//                 downX = e.getX();
//                 downY = lastY = e.getY();
//                 dragging = !scroller.isFinished();
//                 if (dragging) scroller.forceFinished(true);
//                 trackStart(e);
//                 return dragging;
//             case MotionEvent.ACTION_MOVE: {
//                 float dx = e.getX() - downX, dy = e.getY() - downY;
//                 if (Math.abs(dy) < touchSlop || Math.abs(dy) < Math.abs(dx) * 1.5f) return false;
//                 // Screen 0 only moves down to the selector (finger up); screen 1 only moves up (finger down).
//                 if (screen == 0 && dy > 0) return false;
//                 if (screen == 1 && dy < 0) return false;
//                 int dir = dy < 0 ? 1 : -1;  // the scroll direction an inner list would take
//                 if (innerCanScroll(this, (int) downX, (int) downY + getScrollY(), dir)) return false;
//                 dragging = true;
//                 lastY = e.getY();
//                 getParent().requestDisallowInterceptTouchEvent(true);
//                 velocity.addMovement(e);
//                 return true;
//             }
//             case MotionEvent.ACTION_UP:
//             case MotionEvent.ACTION_CANCEL:
//                 dragging = false;
//                 recycle();
//                 return false;
//         }
//         return false;
//     }
//
//     @Override public boolean onTouchEvent(MotionEvent e) {
//         if (velocity == null) trackStart(e);
//         velocity.addMovement(e);
//         switch (e.getActionMasked()) {
//             case MotionEvent.ACTION_DOWN:
//                 return true;
//             case MotionEvent.ACTION_MOVE: {
//                 if (!dragging) return true;
//                 int y = Math.round(getScrollY() - (e.getY() - lastY));
//                 y = Math.max(0, Math.min(getHeight(), y));
//                 scrollTo(0, y);
//                 lastY = e.getY();
//                 return true;
//             }
//             case MotionEvent.ACTION_UP:
//             case MotionEvent.ACTION_CANCEL: {
//                 if (dragging) {
//                     velocity.computeCurrentVelocity(1000);
//                     float vy = velocity.getYVelocity();
//                     int target;
//                     if (vy < -minFling) target = 1;
//                     else if (vy > minFling) target = 0;
//                     else target = getScrollY() > getHeight() / 2 ? 1 : 0;
//                     dragging = false;
//                     setScreenFrom(screen, target);
//                 }
//                 recycle();
//                 return true;
//             }
//         }
//         return true;
//     }
//
//     private void setScreenFrom(int was, int target) {
//         screen = target;
//         scroller.startScroll(0, getScrollY(), 0, target * getHeight() - getScrollY(), 260);
//         postInvalidateOnAnimation();
//         if (was != target && listener != null) listener.onScreenChanged(target);
//     }
//
//     private void trackStart(MotionEvent e) {
//         if (velocity == null) velocity = VelocityTracker.obtain();
//         else velocity.clear();
//         velocity.addMovement(e);
//     }
//
//     private void recycle() {
//         if (velocity != null) { velocity.recycle(); velocity = null; }
//     }
//
//     /** True when a visible view under (x, y) in {@code group}'s content coordinates can still scroll {@code dir}. */
//     private static boolean innerCanScroll(ViewGroup group, int x, int y, int dir) {
//         Rect r = new Rect();
//         for (int i = group.getChildCount() - 1; i >= 0; i--) {
//             View c = group.getChildAt(i);
//             if (c.getVisibility() != VISIBLE) continue;
//             r.set(c.getLeft(), c.getTop(), c.getRight(), c.getBottom());
//             if (!r.contains(x, y)) continue;
//             if (c.canScrollVertically(dir)) return true;
//             if (c instanceof ViewGroup) {
//                 ViewGroup g = (ViewGroup) c;
//                 int cx = x - c.getLeft() + g.getScrollX(), cy = y - c.getTop() + g.getScrollY();
//                 if (innerCanScroll(g, cx, cy, dir)) return true;
//             }
//         }
//         return false;
//     }
// }
