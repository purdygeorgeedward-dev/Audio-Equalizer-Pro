package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * L-R balance slider with a steel thumb (bottom of the Volume tab). Values are the preset's
 * balance, -100 (left) .. +100 (right). Double-tap centres it; it also snaps to centre nearby.
 */
class BalanceSliderView extends View {
    interface Listener {
        void onBalanceChanging(float value);
        void onBalanceChanged(float value);
    }

    private float value;     // -100..100
    private int accent = EqStore.DEFAULT_UI_ACCENT;
    private Listener listener;
    private boolean dragging;
    private final float d;
    private final Paint slot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint side;
    private final Paint val;
    private final RectF r = new RectF();
    private final GestureDetector taps;

    BalanceSliderView(Context ctx) {
        super(ctx);
        d = ProTheme.dp(ctx, 1f);
        side = ProTheme.textPaint(ctx, 16f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0f);
        side.setTextAlign(Paint.Align.CENTER);
        val = ProTheme.textPaint(ctx, 15f, ProTheme.TEXT, ProTheme.FACE, 0f);
        val.setTextAlign(Paint.Align.CENTER);
        tick.setColor(0xFF6E6863);
        tick.setStrokeWidth(d);
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeCap(Paint.Cap.ROUND);
        setClickable(true);
        setFocusable(true);
        setContentDescription("Balance");
        taps = new GestureDetector(ctx, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDoubleTap(MotionEvent e) {
                value = 0f;
                invalidate();
                if (listener != null) listener.onBalanceChanged(0f);
                return true;
            }
        });
    }

    void setListener(Listener l) { listener = l; }

    void setAccent(int c) {
        if (accent != c) { accent = c; invalidate(); }
    }

    void setValue(float v) {
        if (dragging) return;
        v = Math.max(-100f, Math.min(100f, v));
        if (v != value) { value = v; invalidate(); }
    }

    static String label(float v) {
        int iv = Math.round(v);
        if (iv == 0) return "0";
        return (iv < 0 ? "L " : "R ") + Math.abs(iv);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(MeasureSpec.getSize(wSpec), resolveSize(Math.round(70 * d), hSpec));
    }

    private float trackLeft() { return 46 * d; }
    private float trackRight() { return getWidth() - 46 * d; }
    private float trackY() { return 22 * d; }

    @Override
    protected void onDraw(Canvas c) {
        float l = trackLeft(), rt = trackRight(), y = trackY();
        float th = 6 * d;
        c.drawText("L", 20 * d, y + side.getTextSize() * 0.35f, side);
        c.drawText("R", getWidth() - 20 * d, y + side.getTextSize() * 0.35f, side);

        r.set(l, y - th / 2, rt, y + th / 2);
        slot.setShader(new LinearGradient(0, r.top, 0, r.bottom, 0xFF020202, 0xFF24211F, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, th / 2, th / 2, slot);

        float frac = (value + 100f) / 200f;
        float tx = l + (rt - l) * frac;
        // fill from the left end to the thumb, as in the mockup
        if (tx > l + 1) {
            // glow.setColor(ProTheme.alpha(accent, 120));
            // glow.setStrokeWidth(6 * d);
            // glow.setMaskFilter(new BlurMaskFilter(5 * d, BlurMaskFilter.Blur.NORMAL));
            // c.drawLine(l + th / 2, y, tx, y, glow);
            // 2026-12-13: way more glow (owner): a wide soft pass, then a bright tight pass.
            glow.setColor(ProTheme.alpha(accent, 150));
            glow.setStrokeWidth(20 * d);
            glow.setMaskFilter(new BlurMaskFilter(14 * d, BlurMaskFilter.Blur.NORMAL));
            c.drawLine(l + th / 2, y, tx, y, glow);
            glow.setColor(ProTheme.alpha(accent, 235));
            glow.setStrokeWidth(10 * d);
            glow.setMaskFilter(new BlurMaskFilter(6 * d, BlurMaskFilter.Blur.NORMAL));
            c.drawLine(l + th / 2, y, tx, y, glow);
            r.set(l, y - th / 2, tx, y + th / 2);
            fill.setShader(new LinearGradient(0, r.top, 0, r.bottom, ProTheme.lighten(accent, 0.35f),
                    ProTheme.darken(accent, 0.2f), Shader.TileMode.CLAMP));
            c.drawRoundRect(r, th / 2, th / 2, fill);
        }

        // ticks under the track
        for (int i = 0; i <= 8; i++) {
            float x = l + (rt - l) * i / 8f;
            float len = i == 4 ? 7 * d : 5 * d;
            c.drawLine(x, y + 12 * d, x, y + 12 * d + len, tick);
        }

        ProTheme.drawSteel(c, getContext(), tx, y, 15 * d, true);
        // centre mark on the thumb
        tick.setColor(0xFF2A2725);
        tick.setStrokeWidth(1.6f * d);
        c.drawLine(tx, y - 7 * d, tx, y - 2 * d, tick);
        tick.setColor(0xFF6E6863);
        tick.setStrokeWidth(d);

        c.drawText(label(value), getWidth() / 2f, getHeight() - 8 * d, val);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled()) return false;
        taps.onTouchEvent(e);
        float l = trackLeft(), rt = trackRight();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (Math.abs(e.getY() - trackY()) > 34 * d) return false;
                dragging = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) return false;
                float f = Math.max(0f, Math.min(1f, (e.getX() - l) / (rt - l)));
                float v = f * 200f - 100f;
                if (Math.abs(v) < 4f) v = 0f; // detent at centre
                v = Math.round(v);
                if (v != value) {
                    if ((value != 0f) && v == 0f) UiStyle.hapticTick(this, getContext());
                    value = v;
                    invalidate();
                    if (listener != null) listener.onBalanceChanging(value);
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    dragging = false;
                    getParent().requestDisallowInterceptTouchEvent(false);
                    if (listener != null) listener.onBalanceChanged(value);
                }
                return true;
            default:
                return true;
        }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, -100f, 100f, value));
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle args) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            value = Math.max(-100f, Math.min(100f, value + (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 10f : -10f)));
            invalidate();
            if (listener != null) listener.onBalanceChanged(value);
            return true;
        }
        return super.performAccessibilityAction(action, args);
    }
}
