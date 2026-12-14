package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

/**
 * Hue-only colour slider for the Pro accent picker (2026-12-06).
 * A rainbow bar with a round thumb filled with the picked colour. Saturation and
 * brightness are fixed at the mockup orange's values (0xFFFF931F, hue 31, since 2026-12-13; 0xFFFFA21F from 2026-12-11; 0xFFFF8A1F before: S 0.88, V 1.0), so
 * every hue glows as strongly as the mockups. Left/right keys move it 5 degrees.
 */
class HueSliderView extends View {

    static final float SAT = 0.88f;
    static final float VAL = 1.0f;

    interface Listener {
        /** Called while dragging. */
        void onHueChanging(float hue, int color);
        /** Called once when the finger lifts or a key step lands. */
        void onHueChosen(float hue, int color);
    }

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();
    private float hue;
    private Listener listener;
    // 2026-12-14: the same slider can also set saturation or brightness (owner said yes to "saturation
    // and brightness sliders"). MODE_HUE keeps the old behavior; the others move 0..1 within a floor.
    static final int MODE_HUE = 0, MODE_SAT = 1, MODE_VAL = 2;
    static final float MIN_SAT = 0.15f, MIN_VAL = 0.35f;
    private int mode = MODE_HUE;
    private float baseHue, sat = SAT, val = VAL;  // the color the other two sliders are showing
    private float amount = 1f;                     // MODE_SAT / MODE_VAL position, 0..1
    private int shaderW = -1;

    HueSliderView(Context ctx) {
        super(ctx);
        thumbRing.setStyle(Paint.Style.STROKE);
        thumbRing.setColor(0xFFFFFFFF);
        thumbRing.setStrokeWidth(ProTheme.dp(ctx, 3));
        thumbShadow.setStyle(Paint.Style.STROKE);
        thumbShadow.setColor(0x88000000);
        thumbShadow.setStrokeWidth(ProTheme.dp(ctx, 5));
        setFocusable(true);
        setClickable(true);
        updateDescription();
    }

    static int colorForHue(float hue) {
        return Color.HSVToColor(new float[]{wrap(hue), SAT, VAL});
    }

    static float hueOf(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        return hsv[0];
    }

    private static float wrap(float h) {
        h %= 360f;
        return h < 0 ? h + 360f : h;
    }

    void setListener(Listener l) { listener = l; }

    /** 2026-12-14: makes this a saturation or brightness slider. */
    HueSliderView mode(int m) { mode = m; shaderW = -1; updateDescription(); return this; }

    /** 2026-12-14: the color all three sliders share; redraws this slider's bar to match. */
    void setColorParts(float h, float s, float v) {
        baseHue = wrap(h); sat = s; val = v;
        if (mode == MODE_SAT) amount = s; else if (mode == MODE_VAL) amount = v; else hue = Math.max(0f, Math.min(359.9f, h));
        shaderW = -1;
        updateDescription();
        invalidate();
    }

    /** 2026-12-14: hue for MODE_HUE, otherwise the 0..1 saturation or brightness. */
    float value() { return mode == MODE_HUE ? hue : amount; }

    private int colorNow() {
        if (mode == MODE_SAT) return Color.HSVToColor(new float[]{baseHue, amount, val});
        if (mode == MODE_VAL) return Color.HSVToColor(new float[]{baseHue, sat, amount});
        return Color.HSVToColor(new float[]{wrap(hue), sat, val});
    }

    private float floor() { return mode == MODE_SAT ? MIN_SAT : mode == MODE_VAL ? MIN_VAL : 0f; }

    void setHue(float h) {
        hue = Math.max(0f, Math.min(359.9f, h));
        updateDescription();
        invalidate();
    }

    float getHue() { return hue; }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int h = ProTheme.dpi(getContext(), 48); // 48 dp touch target
        setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), wSpec), resolveSize(h, hSpec));
    }

    private float thumbR() { return ProTheme.dp(getContext(), 13); }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float r = thumbR();
        float barH = ProTheme.dp(getContext(), 12);
        bar.set(r, h / 2f - barH / 2f, w - r, h / 2f + barH / 2f);
        if (shaderW != getWidth()) {
            int n = 13;
            int[] cols = new int[n];
            // for (int i = 0; i < n; i++) cols[i] = colorForHue(i * 360f / (n - 1));
            // 2026-12-14: the bar shows the shared color's saturation and brightness.
            for (int i = 0; i < n; i++) {
                float t = i / (float) (n - 1);
                if (mode == MODE_SAT) cols[i] = Color.HSVToColor(new float[]{baseHue, MIN_SAT + t * (1f - MIN_SAT), val});
                else if (mode == MODE_VAL) cols[i] = Color.HSVToColor(new float[]{baseHue, sat, MIN_VAL + t * (1f - MIN_VAL)});
                else cols[i] = Color.HSVToColor(new float[]{t * 360f, sat, val});
            }
            barPaint.setShader(new LinearGradient(bar.left, 0, bar.right, 0, cols, null, Shader.TileMode.CLAMP));
            shaderW = getWidth();
        }
        c.drawRoundRect(bar, barH / 2f, barH / 2f, barPaint);
        // float x = bar.left + bar.width() * (hue / 360f);
        float x = bar.left + bar.width() * position();  // 2026-12-14
        float cy = h / 2f;
        // thumbFill.setColor(colorForHue(hue));
        thumbFill.setColor(colorNow());
        c.drawCircle(x, cy, r, thumbShadow);
        c.drawCircle(x, cy, r - thumbRing.getStrokeWidth() / 2f, thumbFill);
        c.drawCircle(x, cy, r - thumbRing.getStrokeWidth() / 2f, thumbRing);
    }

    /** 2026-12-14: thumb position 0..1 along the bar. */
    private float position() {
        if (mode == MODE_HUE) return hue / 360f;
        float f = floor();
        return Math.max(0f, Math.min(1f, (amount - f) / (1f - f)));
    }

    /** 2026-12-14: moves this slider to a 0..1 bar position. */
    private void moveTo(float t) {
        t = Math.max(0f, Math.min(1f, t));
        if (mode == MODE_HUE) setHue(t * 359.9f);
        else { float f = floor(); amount = f + t * (1f - f); updateDescription(); invalidate(); }
    }

    private float hueAt(float x) {
        float r = thumbR();
        float span = Math.max(1f, getWidth() - 2 * r);
        return Math.max(0f, Math.min(359.9f, (x - r) / span * 360f));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                // fall through
            case MotionEvent.ACTION_MOVE:
                // setHue(hueAt(e.getX()));
                // if (listener != null) listener.onHueChanging(hue, colorForHue(hue));
                moveTo(hueAt(e.getX()) / 359.9f);  // 2026-12-14: any mode
                if (listener != null) listener.onHueChanging(value(), colorNow());
                return true;
            case MotionEvent.ACTION_UP:
                // setHue(hueAt(e.getX()));
                moveTo(hueAt(e.getX()) / 359.9f);
                performClick();
                // if (listener != null) listener.onHueChosen(hue, colorForHue(hue));
                if (listener != null) listener.onHueChosen(value(), colorNow());
                return true;
            case MotionEvent.ACTION_CANCEL:
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        float step = 0f;
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) step = -5f;
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) step = 5f;
        if (step == 0f) return super.onKeyDown(keyCode, event);
        // setHue(hue + step);
        // if (listener != null) listener.onHueChosen(hue, colorForHue(hue));
        moveTo(position() + step / 100f);  // 2026-12-14: 5% of the bar per key
        if (listener != null) listener.onHueChosen(value(), colorNow());
        return true;
    }

    private void updateDescription() {
        // setContentDescription("Accent hue " + Math.round(hue) + " degrees");
        if (mode == MODE_SAT) setContentDescription("Accent saturation " + Math.round(amount * 100) + " percent");
        else if (mode == MODE_VAL) setContentDescription("Accent brightness " + Math.round(amount * 100) + " percent");
        else setContentDescription("Accent hue " + Math.round(hue) + " degrees");
    }
}
