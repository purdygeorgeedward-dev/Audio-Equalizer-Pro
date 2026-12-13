package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/**
 * 2026-12-13: a small LED dot-matrix display that scrolls its text right to left, used for the
 * now-playing title (owner: "How about a scrolling LED dots display for titles. Going right to
 * left?" / "Then it's a little display instead of a metal stereo face.").
 *
 * The dots come from the device's own system typeface, drawn small and sampled cell by cell, so no
 * dot font is bundled and every character the phone can show works.
 */
final class LedMarqueeView extends View {
    static final int ROWS = 11;            // dot rows in the window
    static final int SAMPLE = 4;          // supersampling per dot when the text is rasterized
    static final int COLS_PER_SEC = 16;   // scroll speed
    static final int GAP_COLS = 12;       // blank columns between the end of the text and its next pass

    private final float d;
    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint off = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint on = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String text = "";
    private boolean[][] cells = new boolean[0][ROWS];  // [column][row]
    private int accent = 0xFFFF931F;
    private int step;                                    // columns scrolled so far
    private boolean running;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            step++;
            invalidate();
            postDelayed(this, 1000 / COLS_PER_SEC);
        }
    };

    LedMarqueeView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        bg.setColor(0xFF050505);
        setAccent(accent);
    }

    void setAccent(int a) {
        accent = a;
        off.setColor(Color.argb(34, Color.red(a), Color.green(a), Color.blue(a)));
        on.setColor(a);
        halo.setColor(Color.argb(70, Color.red(a), Color.green(a), Color.blue(a)));
        invalidate();
    }

    void setText(CharSequence t) {
        String s = t == null ? "" : t.toString();
        if (s.equals(text)) return;
        text = s;
        setContentDescription(s);
        cells = rasterize(s);
        step = 0;
        invalidate();
    }

    /** Test hook: show the frame after this many scroll steps. */
    void setStep(int s) { step = s; invalidate(); }

    private static boolean[][] rasterize(String s) {
        if (s.isEmpty()) return new boolean[0][ROWS];
        int h = ROWS * SAMPLE;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        p.setTextSize(h * 0.98f);
        float baseline = h * 0.80f;
        int w = Math.max(SAMPLE, (int) Math.ceil(p.measureText(s)));
        int cols = (w + SAMPLE - 1) / SAMPLE + 1;
        Bitmap b = Bitmap.createBitmap(cols * SAMPLE, h, Bitmap.Config.ARGB_8888);
        new Canvas(b).drawText(s, SAMPLE / 2f, baseline, p);
        int[] px = new int[cols * SAMPLE * h];
        b.getPixels(px, 0, cols * SAMPLE, 0, 0, cols * SAMPLE, h);
        b.recycle();
        boolean[][] out = new boolean[cols][ROWS];
        int need = SAMPLE * SAMPLE * 255 * 52 / 100;   // lit when about 52% of the dot is covered
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < ROWS; r++) {
                int sum = 0;
                for (int y = 0; y < SAMPLE; y++) {
                    int row = (r * SAMPLE + y) * cols * SAMPLE + c * SAMPLE;
                    for (int x = 0; x < SAMPLE; x++) sum += px[row + x] >>> 24;
                }
                out[c][r] = sum >= need;
            }
        }
        return out;
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); updateRunning(); }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); stop(); }
    @Override public void onVisibilityAggregated(boolean v) { super.onVisibilityAggregated(v); updateRunning(); }

    private void updateRunning() {
        boolean want = isAttachedToWindow() && isShown();
        if (want && !running) { running = true; postDelayed(tick, 1000 / COLS_PER_SEC); }
        else if (!want) stop();
    }

    private void stop() { running = false; removeCallbacks(tick); }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        float r = 6 * d;
        c.drawRoundRect(0, 0, w, h, r, r, bg);
        float pad = 4 * d;
        float pitch = (h - 2 * pad) / ROWS;
        int vis = Math.max(1, (int) ((w - 2 * pad) / pitch));
        float left = (w - vis * pitch) / 2f;
        float top = (h - ROWS * pitch) / 2f;
        float dot = pitch * 0.36f;
        int len = cells.length;
        int period = len + vis + GAP_COLS;
        int s = len == 0 ? 0 : step % period;
        for (int col = 0; col < vis; col++) {
            int tc = col - vis + s;                  // text enters at the right edge and moves left
            boolean[] lit = (tc >= 0 && tc < len) ? cells[tc] : null;
            float cx = left + (col + 0.5f) * pitch;
            for (int row = 0; row < ROWS; row++) {
                float cy = top + (row + 0.5f) * pitch;
                if (lit != null && lit[row]) {
                    c.drawCircle(cx, cy, dot * 1.75f, halo);
                    c.drawCircle(cx, cy, dot, on);
                } else {
                    c.drawCircle(cx, cy, dot, off);
                }
            }
        }
    }
}
