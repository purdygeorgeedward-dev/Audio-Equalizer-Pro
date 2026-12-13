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
            for (int i = 0; i < n; i++) cols[i] = colorForHue(i * 360f / (n - 1));
            barPaint.setShader(new LinearGradient(bar.left, 0, bar.right, 0, cols, null, Shader.TileMode.CLAMP));
            shaderW = getWidth();
        }
        c.drawRoundRect(bar, barH / 2f, barH / 2f, barPaint);
        float x = bar.left + bar.width() * (hue / 360f);
        float cy = h / 2f;
        thumbFill.setColor(colorForHue(hue));
        c.drawCircle(x, cy, r, thumbShadow);
        c.drawCircle(x, cy, r - thumbRing.getStrokeWidth() / 2f, thumbFill);
        c.drawCircle(x, cy, r - thumbRing.getStrokeWidth() / 2f, thumbRing);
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
                setHue(hueAt(e.getX()));
                if (listener != null) listener.onHueChanging(hue, colorForHue(hue));
                return true;
            case MotionEvent.ACTION_UP:
                setHue(hueAt(e.getX()));
                performClick();
                if (listener != null) listener.onHueChosen(hue, colorForHue(hue));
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
        setHue(hue + step);
        if (listener != null) listener.onHueChosen(hue, colorForHue(hue));
        return true;
    }

    private void updateDescription() {
        setContentDescription("Accent hue " + Math.round(hue) + " degrees");
    }
}
