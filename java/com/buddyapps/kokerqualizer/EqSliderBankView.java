package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.Locale;

/**
 * Ten vertical faders, +/-12 dB, with the gain above each and the frequency below (Equalizer
 * tab). Drag a fader to set it, double-tap to put it back to 0 dB. Gains outside +/-12 dB (some
 * older presets go to +/-18) show their real value and park the thumb at the end.
 */
class EqSliderBankView extends View {
    interface Listener {
        void onSliderChanging(int band, float db);
        void onSliderFinished(int band);
    }

    static final String[] HZ = new String[]{"31 Hz", "62 Hz", "125 Hz", "250 Hz", "500 Hz",
            "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz"};
    private static final float RANGE = 12f;

    private final float[] bands = new float[10];
    private int accent = EqStore.DEFAULT_UI_ACCENT;
    private boolean lit = true;
    private Listener listener;
    private int active = -1;

    private final float d;
    private final MetalPanelDrawable bg;
    private final Paint slot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guide = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scaleTxt;
    private final Paint valTxt;
    private final Paint hzTxt;
    private final RectF r = new RectF();
    private final GestureDetector taps;

    EqSliderBankView(Context ctx) {
        super(ctx);
        d = ProTheme.dp(ctx, 1f);
        bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 12, accent);
        setBackground(bg);
        scaleTxt = ProTheme.textPaint(ctx, 12.5f, ProTheme.TEXT_DIM, ProTheme.FACE, 0f);
        scaleTxt.setTextAlign(Paint.Align.RIGHT);
        valTxt = ProTheme.textPaint(ctx, 12f, ProTheme.TEXT, ProTheme.FACE, 0f);
        valTxt.setTextAlign(Paint.Align.CENTER);
        hzTxt = ProTheme.textPaint(ctx, 11.5f, ProTheme.TEXT_DIM, ProTheme.FACE, 0f);
        hzTxt.setTextAlign(Paint.Align.CENTER);
        guide.setStrokeWidth(d);
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeCap(Paint.Cap.ROUND);
        setClickable(true);
        setContentDescription("Ten band equalizer");
        taps = new GestureDetector(ctx, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDoubleTap(MotionEvent e) {
                int b = bandAt(e.getX());
                if (b < 0 || listener == null) return false;
                bands[b] = 0f;
                invalidate();
                listener.onSliderChanging(b, 0f);
                listener.onSliderFinished(b);
                return true;
            }
        });
    }

    void setListener(Listener l) { listener = l; }

    void setAccent(int c) {
        if (accent != c) { accent = c; bg.setAccent(c); invalidate(); }
    }

    void setLit(boolean on) {
        if (lit != on) { lit = on; invalidate(); }
    }

    void setBands(float[] b10) {
        if (b10 == null || active >= 0) return;
        for (int i = 0; i < 10 && i < b10.length; i++) bands[i] = b10[i];
        invalidate();
    }

    static String fmt(float db) {
        float r = Math.round(db * 10f) / 10f;
        if (r == 0f) return "0.0";
        return (r > 0 ? "+" : "−") + String.format(Locale.US, "%.1f", Math.abs(r));
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, resolveSize(Math.round(Math.min(w * 0.82f, 400 * d)), hSpec));
    }

    private float left() { return 52 * d; }
    private float right() { return getWidth() - 12 * d; }
    private float colW() { return (right() - left()) / 10f; }
    private float cx(int i) { return left() + colW() * (i + 0.5f); }
    private float top() { return 52 * d; }
    private float bottom() { return getHeight() - 44 * d; }

    private float yOf(float db) {
        float c = Math.max(-RANGE, Math.min(RANGE, db));
        return top() + (bottom() - top()) * (RANGE - c) / (2 * RANGE);
    }

    private int bandAt(float x) {
        if (x < left() - 10 * d || x > right() + 10 * d) return -1;
        return Math.max(0, Math.min(9, (int) ((x - left()) / colW())));
    }

    @Override
    protected void onDraw(Canvas c) {
        float T = top(), B = bottom();
        int col = lit ? accent : 0xFF8A837D;

        // scale and guides
        guide.setPathEffect(new DashPathEffect(new float[]{3 * d, 5 * d}, 0));
        for (int db = -12; db <= 12; db += 3) {
            float y = yOf(db);
            boolean major = db % 6 == 0;
            guide.setColor(major ? 0x40FFFFFF : 0x1CFFFFFF);
            c.drawLine(left() - 14 * d, y, right(), y, guide);
            if (major) {
                String t = (db > 0 ? "+" : db < 0 ? "−" : "") + Math.abs(db);
                c.drawText(t, left() - 18 * d, y + scaleTxt.getTextSize() * 0.35f, scaleTxt);
            }
        }
        guide.setPathEffect(null);
        c.drawText("dB", left() - 18 * d, 30 * d, scaleTxt);

        float tw = 7 * d;
        // Narrow phones: shrink labels and thumbs to the column so neighbours never overlap.
        float cw = colW();
        float valBase = 12f * getResources().getDisplayMetrics().scaledDensity;
        float hzBase = 11.5f * getResources().getDisplayMetrics().scaledDensity;
        valTxt.setTextSize(valBase);
        hzTxt.setTextSize(hzBase);
        float valFit = (cw - 3 * d) / Math.max(1f, valTxt.measureText("+10.0"));
        float hzFit = (cw - 3 * d) / Math.max(1f, hzTxt.measureText("125 Hz"));
        if (valFit < 1f) valTxt.setTextSize(valBase * Math.max(0.55f, valFit));
        if (hzFit < 1f) hzTxt.setTextSize(hzBase * Math.max(0.55f, hzFit));
        float thumbBase = Math.min(14f * d, cw * 0.34f);
        for (int i = 0; i < 10; i++) {
            float x = cx(i);
            // slot
            r.set(x - tw / 2, T - 6 * d, x + tw / 2, B + 6 * d);
            slot.setShader(new LinearGradient(r.left, 0, r.right, 0,
                    new int[]{0xFF000000, 0xFF1A1816, 0xFF000000}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, tw / 2, tw / 2, slot);

            float ty = yOf(bands[i]);
            // fill from the bottom to the thumb, as in the mockup
            glow.setColor(ProTheme.alpha(col, i == active ? 190 : 120));
            glow.setStrokeWidth(5 * d);
            glow.setMaskFilter(new BlurMaskFilter(6 * d, BlurMaskFilter.Blur.NORMAL));
            c.drawLine(x, B + 2 * d, x, ty, glow);
            r.set(x - tw / 2 + 1.2f * d, ty, x + tw / 2 - 1.2f * d, B + 5 * d);
            fill.setShader(new LinearGradient(0, ty, 0, B, ProTheme.lighten(col, 0.45f),
                    ProTheme.darken(col, 0.15f), Shader.TileMode.CLAMP));
            c.drawRoundRect(r, tw / 2, tw / 2, fill);

            // float thumbR = (i == active ? 15.5f : 14f) * d;
            float thumbR = i == active ? thumbBase * 1.1f : thumbBase;
            ProTheme.drawSteel(c, getContext(), x, ty, thumbR, true);

            // String v = fmt(bands[i]) + (i == 9 ? " dB" : "");
            String v = fmt(bands[i]);
            valTxt.setColor(i == active ? ProTheme.lighten(col, 0.4f) : ProTheme.TEXT);
            // c.drawText(v, i == 9 ? x - 4 * d : x, 30 * d, valTxt);
            c.drawText(v, x, 30 * d, valTxt);
            c.drawText(HZ[i], x, getHeight() - 16 * d, hzTxt);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled() || listener == null) return false;
        taps.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                int b = bandAt(e.getX());
                if (b < 0 || e.getY() < top() - 30 * d || e.getY() > bottom() + 30 * d) return false;
                active = b;
                getParent().requestDisallowInterceptTouchEvent(true);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (active < 0) return false;
                float frac = (e.getY() - top()) / (bottom() - top());
                float db = Math.round(Math.max(-RANGE, Math.min(RANGE, RANGE - frac * 2 * RANGE)) * 2f) / 2f;
                if (db != bands[active]) {
                    if (bands[active] != 0f && db == 0f) UiStyle.hapticTick(this, getContext());
                    bands[active] = db;
                    invalidate();
                    listener.onSliderChanging(active, db);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (active >= 0) {
                    int b = active;
                    active = -1;
                    getParent().requestDisallowInterceptTouchEvent(false);
                    invalidate();
                    listener.onSliderFinished(b);
                }
                return true;
            default:
                return true;
        }
    }

    // Accessibility: one slider node per band would need a virtual view tree; expose the bank as
    // a whole and let TalkBack users use the Advanced deck's per-band fine-tune dialog.
    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        StringBuilder sb = new StringBuilder("Equalizer: ");
        for (int i = 0; i < 10; i++) sb.append(HZ[i]).append(' ').append(fmt(bands[i])).append(i < 9 ? ", " : "");
        info.setText(sb.toString());
    }
}
