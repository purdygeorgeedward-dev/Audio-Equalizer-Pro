package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * The big steel volume knob: a 270 degree tick ring, an accent arc from 0 to the current value,
 * the steel face (the user's knob art) and an accent pointer. Dragging rotates it relative to
 * where the finger went down, so touching the knob never makes the volume jump.
 */
class VolumeKnobView extends View {
    interface Listener {
        void onKnobChanging(float value);
        void onKnobChanged(float value);
    }

    private static final float START = 135f;   // degrees, Android canvas (0 = 3 o'clock, clockwise)
    private static final float SWEEP = 270f;

    private float value;            // 0..1
    private int accent = EqStore.DEFAULT_UI_ACCENT;
    private Listener listener;
    private boolean dragging;
    private float lastAngle;
    private boolean enabledLook = true;

    private final float d;
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint well = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointer = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointerGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint endLabel;
    private final RectF oval = new RectF();

    VolumeKnobView(Context ctx) {
        super(ctx);
        d = ProTheme.dp(ctx, 1f);
        tick.setStrokeCap(Paint.Cap.ROUND);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeCap(Paint.Cap.ROUND);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arcGlow.setStyle(Paint.Style.STROKE);
        arcGlow.setStrokeCap(Paint.Cap.ROUND);
        pointer.setStrokeCap(Paint.Cap.ROUND);
        pointerGlow.setStrokeCap(Paint.Cap.ROUND);
        endLabel = ProTheme.textPaint(ctx, 13f, ProTheme.TEXT_DIM, ProTheme.FACE, 0.05f);
        endLabel.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
        setFocusable(true);
        setContentDescription("Volume");
    }

    void setListener(Listener l) { listener = l; }

    void setAccent(int c) {
        if (accent != c) { accent = c; invalidate(); }
    }

    /** Dim the arc when the EQ is off; the knob still sets the phone volume. */
    void setLit(boolean lit) {
        if (enabledLook != lit) { enabledLook = lit; invalidate(); }
    }

    boolean isDragging() { return dragging; }

    float getValue() { return value; }

    /** Set from outside (system volume changed). Ignored while the user is turning it. */
    void setValue(float v) {
        if (dragging) return;
        v = Math.max(0f, Math.min(1f, v));
        if (Math.abs(v - value) < 0.0005f) return;
        value = v;
        invalidate();
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int max = Math.round(290 * d);
        int size = Math.min(w, max);
        setMeasuredDimension(w, resolveSize(size, hSpec));
    }

    // 2026-12-13: the knob's ring reaches the screen's side edges, where Android's back swipe
    // starts. A drag that began there went to the system instead: the knob did not turn, and on
    // release Back moved the app to the previous tab. Tell the system to leave the knob's band to
    // the knob (Android 10+; the system honors at most 200 dp per edge).
    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (android.os.Build.VERSION.SDK_INT < 29) return;
        int h = getHeight();
        int band = Math.min(h, Math.round(200 * d));
        int t = Math.round(cy() - band / 2f);
        setSystemGestureExclusionRects(java.util.Collections.singletonList(
                new android.graphics.Rect(0, Math.max(0, t), getWidth(), Math.min(h, t + band))));
    }

    private float cx() { return getWidth() / 2f; }
    private float cy() { return getHeight() / 2f; }
    private float outerR() { return Math.min(getWidth(), getHeight()) / 2f - 6 * d; }

    @Override
    protected void onDraw(Canvas c) {
        float cx = cx(), cy = cy(), R = outerR();
        float tickOut = R, tickIn = R - 9 * d, tickInMajor = R - 14 * d;
        float arcR = R - 24 * d;
        float wellR = arcR - 10 * d;
        float knobR = wellR - 10 * d;
        // 2026-12-11: a view too small for the knob would give a zero or negative radius, and
        // RadialGradient throws on that. Draw nothing until the view has room.
        if (knobR <= 0f) return;

        // dark recessed disc behind everything
        well.setShader(new RadialGradient(cx, cy, R, new int[]{0xFF141210, 0xFF0B0A09, 0x00000000},
                new float[]{0f, 0.92f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, R, well);

        // ticks
        int n = 40;
        for (int i = 0; i <= n; i++) {
            float a = (float) Math.toRadians(START + SWEEP * i / n);
            boolean major = i % 5 == 0;
            boolean lit = enabledLook && i / (float) n <= value + 0.0001f;
            tick.setColor(lit ? ProTheme.lighten(accent, 0.55f) : (major ? 0xFFD8D2CC : 0xFF8A837D));
            tick.setStrokeWidth((major ? 2.2f : 1.4f) * d);
            float ri = major ? tickInMajor : tickIn;
            c.drawLine(cx + (float) Math.cos(a) * ri, cy + (float) Math.sin(a) * ri,
                    cx + (float) Math.cos(a) * tickOut, cy + (float) Math.sin(a) * tickOut, tick);
        }

        // arc track and value
        oval.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR);
        track.setStrokeWidth(9 * d);
        track.setColor(0xFF2A2725);
        c.drawArc(oval, START, SWEEP, false, track);
        track.setStrokeWidth(1 * d);
        track.setColor(0xFF000000);
        float sweep = SWEEP * value;
        if (sweep > 0.5f) {
            int col = enabledLook ? accent : 0xFF6E6863;
            // if (enabledLook) {
            //     arcGlow.setColor(ProTheme.alpha(col, 150));
            //     arcGlow.setStrokeWidth(14 * d);
            //     arcGlow.setMaskFilter(new BlurMaskFilter(10 * d, BlurMaskFilter.Blur.NORMAL));
            //     c.drawArc(oval, START, sweep, false, arcGlow);
            // }
            // 2026-12-13: way more glow (owner): a wide soft pass, then a bright tight pass.
            if (enabledLook) {
                // 2026-12-13: toned down a step ("Make it less on the knob and line around the knob").
                arcGlow.setColor(ProTheme.alpha(col, 95));
                arcGlow.setStrokeWidth(22 * d);
                arcGlow.setMaskFilter(new BlurMaskFilter(16 * d, BlurMaskFilter.Blur.NORMAL));
                c.drawArc(oval, START, sweep, false, arcGlow);
                arcGlow.setColor(ProTheme.alpha(col, 180));
                arcGlow.setStrokeWidth(14 * d);
                arcGlow.setMaskFilter(new BlurMaskFilter(9 * d, BlurMaskFilter.Blur.NORMAL));
                c.drawArc(oval, START, sweep, false, arcGlow);
            }
            arc.setStrokeWidth(8 * d);
            arc.setColor(col);
            c.drawArc(oval, START, sweep, false, arc);
            arc.setStrokeWidth(3 * d);
            arc.setColor(ProTheme.lighten(col, 0.45f));
            c.drawArc(oval, START, sweep, false, arc);
        }

        // well ring between arc and knob
        well.setShader(new RadialGradient(cx, cy, wellR, new int[]{0xFF000000, 0xFF1D1B19, 0xFF050404},
                new float[]{0.86f, 0.96f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, wellR, well);

        ProTheme.drawSteel(c, getContext(), cx, cy, knobR, true);

        // pointer
        double pa = Math.toRadians(START + SWEEP * value);
        float p0 = knobR * 0.55f, p1 = knobR * 0.84f;
        float x0 = cx + (float) Math.cos(pa) * p0, y0 = cy + (float) Math.sin(pa) * p0;
        float x1 = cx + (float) Math.cos(pa) * p1, y1 = cy + (float) Math.sin(pa) * p1;
        int pc = enabledLook ? accent : 0xFF9A938D;
        // pointerGlow.setColor(ProTheme.alpha(pc, 170));
        // pointerGlow.setStrokeWidth(10 * d);
        // pointerGlow.setMaskFilter(new BlurMaskFilter(6 * d, BlurMaskFilter.Blur.NORMAL));
        // c.drawLine(x0, y0, x1, y1, pointerGlow);
        // 2026-12-13: way more glow on the pointer too.
        // 2026-12-13: toned down a step; one pass.
        pointerGlow.setColor(ProTheme.alpha(pc, 220));
        pointerGlow.setStrokeWidth(13 * d);
        pointerGlow.setMaskFilter(new BlurMaskFilter(9 * d, BlurMaskFilter.Blur.NORMAL));
        c.drawLine(x0, y0, x1, y1, pointerGlow);
        pointer.setColor(ProTheme.lighten(pc, 0.4f));
        pointer.setStrokeWidth(5 * d);
        c.drawLine(x0, y0, x1, y1, pointer);

        // end labels
        double a0 = Math.toRadians(START), a1 = Math.toRadians(START + SWEEP);
        float lr = arcR + 2 * d;
        c.drawText("0%", cx + (float) Math.cos(a0) * lr + 10 * d, cy + (float) Math.sin(a0) * lr + 26 * d, endLabel);
        c.drawText("100%", cx + (float) Math.cos(a1) * lr - 14 * d, cy + (float) Math.sin(a1) * lr + 26 * d, endLabel);
    }

    private float angleOf(float x, float y) {
        return (float) Math.toDegrees(Math.atan2(y - cy(), x - cx()));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled()) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                float dx = e.getX() - cx(), dy = e.getY() - cy();
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                if (dist > outerR() + 12 * d) return false;
                dragging = true;
                lastAngle = angleOf(e.getX(), e.getY());
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (!dragging) return false;
                float a = angleOf(e.getX(), e.getY());
                float delta = a - lastAngle;
                if (delta > 180f) delta -= 360f;
                if (delta < -180f) delta += 360f;
                lastAngle = a;
                float nv = Math.max(0f, Math.min(1f, value + delta / SWEEP));
                if (nv != value) {
                    value = nv;
                    invalidate();
                    if (listener != null) listener.onKnobChanging(value);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    dragging = false;
                    getParent().requestDisallowInterceptTouchEvent(false);
                    if (listener != null) listener.onKnobChanged(value);
                    if (e.getActionMasked() == MotionEvent.ACTION_UP) performClick();
                }
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    // Accessibility: expose as a slider with scroll actions
    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_PERCENT, 0f, 100f, value * 100f));
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle args) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            float step = action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 0.0667f : -0.0667f;
            value = Math.max(0f, Math.min(1f, value + step));
            invalidate();
            if (listener != null) listener.onKnobChanged(value);
            return true;
        }
        return super.performAccessibilityAction(action, args);
    }
}
