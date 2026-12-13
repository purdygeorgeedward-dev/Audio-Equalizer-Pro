package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/**
 * Segmented spectrum in a glass window (bottom of the Volume and Equalizer tabs). It takes the same
 * 24 bars the engine already sends the classic visualizer and spreads them over more columns.
 * {@link #drawMini} draws the small preset-shape bars used on the preset cards and rows.
 */
class SpectrumBarsView extends View {
    private static final int COLS = 56;
    /** 2026-12-13: brightness of the bottom row, as a fraction of the accent (was 0.6 to 0.65). */
    static final float BOTTOM_LEVEL = 0.15f;
    private static final int[] LEVEL_HUES = {0xFFFF6253, 0xFFFFB52B, 0xFF72F52B};

    private final float[] target = new float[COLS];
    private final float[] level = new float[COLS];
    private final float[] peak = new float[COLS];
    private final Object lock = new Object();
    private long lastDataMs;
    private int accent = EqStore.DEFAULT_UI_ACCENT;
    private String hint;
    private boolean active = true;
    private final boolean levelHues;

    private final float d;
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glare = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint;
    private final MetalPanelDrawable well;
    private final Path glarePath = new Path();

    SpectrumBarsView(Context ctx) {
        this(ctx, false);
    }

    SpectrumBarsView(Context ctx, boolean levelHues) {
        super(ctx);
        this.levelHues = levelHues;
        d = ProTheme.dp(ctx, 1f);
        well = new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 12, accent);
        setBackground(well);
        hintPaint = ProTheme.textPaint(ctx, 12, ProTheme.TEXT_MUTED, ProTheme.FACE, 0.08f);
        hintPaint.setTextAlign(Paint.Align.CENTER);
    }

    void setAccent(int c) {
        if (accent == c) return;
        accent = c;
        well.setAccent(c);
        invalidate();
    }

    /** Text shown when there is no audio data, for example "Tap to allow the spectrum". */
    void setHint(String h) {
        hint = h;
        invalidate();
    }

    void setActive(boolean on) {
        active = on;
        invalidate();
    }

    /** Called from the visualizer thread with the engine's 24 log-spaced bars (0..1). */
    void setBars(float[] src) {
        if (src == null || src.length == 0) return;
        synchronized (lock) {
            int n = src.length;
            for (int i = 0; i < COLS; i++) {
                float x = i * (n - 1) / (float) (COLS - 1);
                int a = (int) Math.floor(x);
                int b = Math.min(n - 1, a + 1);
                float t = x - a;
                float v = src[a] * (1f - t) + src[b] * t;
                // a little per-column texture so the interpolated columns are not flat steps
                float jitter = 0.92f + 0.08f * (float) Math.sin(i * 2.3f + a);
                target[i] = Math.max(0f, Math.min(1f, v * jitter));
            }
            lastDataMs = SystemClock.uptimeMillis();
        }
        postInvalidateOnAnimation();
    }

    void clear() {
        synchronized (lock) {
            java.util.Arrays.fill(target, 0f);
        }
        postInvalidateOnAnimation();
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = resolveSize(Math.round(92 * d), hSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas c) {
        float padX = 14 * d, padTop = 12 * d, padBot = 10 * d;
        float w = getWidth() - padX * 2;
        float h = getHeight() - padTop - padBot;
        if (w <= 0 || h <= 0) return;

        boolean moving = false;
        long now = SystemClock.uptimeMillis();
        synchronized (lock) {
            boolean stale = now - lastDataMs > 600;
            for (int i = 0; i < COLS; i++) {
                float t = (stale || !active) ? 0f : target[i];
                float l = level[i];
                l = t > l ? l + (t - l) * 0.6f : l + (t - l) * 0.18f;
                if (Math.abs(l - level[i]) > 0.002f) moving = true;
                level[i] = l;
                if (l > peak[i]) peak[i] = l;
                else if (peak[i] > 0f) { peak[i] = Math.max(0f, peak[i] - 0.012f); moving = true; }
            }
        }

        float colW = w / COLS;
        float barW = colW * 0.62f;
        float seg = 3.2f * d, gap = 1.4f * d;
        int segs = Math.max(4, (int) ((h + gap) / (seg + gap)));
        float bottom = padTop + h;
        // bar.setShader(new LinearGradient(0, padTop, 0, bottom,
        //         // levelHues ? LEVEL_HUES : new int[]{ProTheme.barTop(accent), accent, ProTheme.barBottom(accent)},
        //         // 2026-12-11: no red/amber/green; the level zones are the accent hue at three brightnesses.
        //         levelHues ? new int[]{ProTheme.lighten(accent, 0.6f), accent, ProTheme.darken(accent, 0.4f)}
        //                 : new int[]{ProTheme.barTop(accent), accent, ProTheme.barBottom(accent)},
        //         new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        // 2026-12-13: the rows get much darker toward the bottom (owner: "should get much darker
        // as it goes to the bottom"). The bottom row is the accent at BOTTOM_LEVEL brightness.
        bar.setShader(new LinearGradient(0, padTop, 0, bottom,
                levelHues ? new int[]{ProTheme.lighten(accent, 0.6f), accent, ProTheme.darken(accent, 1f - BOTTOM_LEVEL)}
                        : new int[]{ProTheme.barTop(accent), accent, ProTheme.darken(accent, 1f - BOTTOM_LEVEL)},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        for (int i = 0; i < COLS; i++) {
            float x = padX + i * colW + (colW - barW) / 2f;
            int lit = Math.max(1, Math.round(level[i] * segs));
            for (int k = 0; k < lit; k++) {
                float y1 = bottom - k * (seg + gap);
                bar.setAlpha(k == 0 && level[i] < 0.01f ? 70 : 255);
                c.drawRect(x, y1 - seg, x + barW, y1, bar);
            }
            int pk = Math.round(peak[i] * segs);
            if (pk > lit) {
                float y1 = bottom - pk * (seg + gap);
                bar.setAlpha(150);
                c.drawRect(x, y1 - seg * 0.7f, x + barW, y1, bar);
            }
        }
        bar.setAlpha(255);

        // glass glare (a soft diagonal band, as in the mockups)
        glarePath.reset();
        float gx = getWidth() * 0.62f;
        glarePath.moveTo(gx, 4 * d);
        glarePath.lineTo(gx + getWidth() * 0.22f, 4 * d);
        glarePath.lineTo(gx + getWidth() * 0.06f, getHeight() - 4 * d);
        glarePath.lineTo(gx - getWidth() * 0.16f, getHeight() - 4 * d);
        glarePath.close();
        glare.setShader(new LinearGradient(gx, 0, gx + getWidth() * 0.1f, getHeight(),
                0x14FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(glarePath, glare);

        if (hint != null && now - lastDataMs > 600) {
            c.drawText(hint, getWidth() / 2f, getHeight() / 2f - 2 * d, hintPaint);
        }
        if (moving) postInvalidateOnAnimation();
    }

    // ---------------------------------------------------------------------------------------

    private static final Paint MINI = new Paint(Paint.ANTI_ALIAS_FLAG);

    /**
     * Small segmented bars whose heights follow a preset's 10-band curve, for preset cards.
     * Not a measurement: it is a picture of the preset's shape.
     */
    static synchronized void drawMini(Canvas c, RectF box, float[] bands10, int accent, float dpUnit) {
        if (bands10 == null || bands10.length < 2 || box.width() <= 0) return;
        drawMiniBars(c, box, bands10, accent, dpUnit);
    }

    /**
     * 2026-12-13: {@code lit} draws the bars brighter over a soft glow of themselves, for the chosen
     * preset (owner: "the icon and the settings envelope will light up a little too"); when false the
     * bars are dimmed for a preset that is not chosen.
     */
    static synchronized void drawMini(Canvas c, RectF box, float[] bands10, int accent, float dpUnit, boolean lit) {
        if (bands10 == null || bands10.length < 2 || box.width() <= 0) return;
        if (lit) {
            int bright = ProTheme.lighten(accent, 0.25f);
            MINI.setMaskFilter(new android.graphics.BlurMaskFilter(3.5f * dpUnit, android.graphics.BlurMaskFilter.Blur.NORMAL));
            drawMiniBars(c, box, bands10, bright, dpUnit);
            MINI.setMaskFilter(null);
            drawMiniBars(c, box, bands10, bright, dpUnit);
        } else {
            // 2026-12-13: the presets that are not chosen are dimmer (owner: "The unselected ones
            // could be dimmer").
            MINI.setAlpha(DIM_ALPHA);
            drawMiniBars(c, box, bands10, accent, dpUnit);
            MINI.setAlpha(255);
        }
    }

    /** Alpha of a not-chosen preset's mini curve and icon (2026-12-13). */
    static final int DIM_ALPHA = 150;

    private static void drawMiniBars(Canvas c, RectF box, float[] bands10, int accent, float dpUnit) {
        int cols = Math.max(12, (int) (box.width() / (3.4f * dpUnit)));
        float colW = box.width() / cols;
        float barW = Math.max(1f, colW * 0.62f);
        float seg = 2.2f * dpUnit, gap = 1.0f * dpUnit;
        int segs = Math.max(3, (int) ((box.height() + gap) / (seg + gap)));
        MINI.setShader(new LinearGradient(0, box.top, 0, box.bottom,
                ProTheme.barTop(accent), ProTheme.barBottom(accent), Shader.TileMode.CLAMP));
        int n = bands10.length;
        float lo = bands10[0], hi = bands10[0];
        for (float v : bands10) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        // Scale to the preset's own range (at least 6 dB) so the shape shows, like the mockups.
        float range = Math.max(6f, hi - lo);
        for (int i = 0; i < cols; i++) {
            float x = i * (n - 1) / (float) (cols - 1);
            int a = (int) Math.floor(x);
            int b = Math.min(n - 1, a + 1);
            float t = x - a;
            // smoothstep between bands so the bars read as a curve
            float tt = t * t * (3f - 2f * t);
            float g = bands10[a] * (1f - tt) + bands10[b] * tt;
            float rel = Math.max(0f, Math.min(1f, (g - lo) / range));
            float frac = 0.12f + (float) Math.pow(rel, 1.3) * 0.88f;
            int lit = Math.max(1, Math.round(frac * segs));
            float bx = box.left + i * colW + (colW - barW) / 2f;
            for (int k = 0; k < lit; k++) {
                float y1 = box.bottom - k * (seg + gap);
                c.drawRect(bx, y1 - seg, bx + barW, y1, MINI);
            }
        }
    }
}
