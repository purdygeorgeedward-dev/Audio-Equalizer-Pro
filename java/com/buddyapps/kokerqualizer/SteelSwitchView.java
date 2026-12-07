package com.buddyapps.kokerqualizer;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/** Pill switch with an accent-lit track and a steel thumb (Volume Boost and the EQ cards). */
class SteelSwitchView extends View {
    interface Listener { void onToggle(SteelSwitchView v, boolean on); }

    private boolean checked;
    private float pos;              // 0 = off .. 1 = on (animated)
    private int accent = EqStore.DEFAULT_UI_ACCENT;
    private Listener listener;
    private ValueAnimator anim;

    private final float d;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rr = new RectF();

    SteelSwitchView(Context ctx) {
        super(ctx);
        d = ProTheme.dp(ctx, 1f);
        edge.setStyle(Paint.Style.STROKE);
        glow.setStyle(Paint.Style.STROKE);
        setClickable(true);
        setFocusable(true);
    }

    void setListener(Listener l) { listener = l; }

    void setAccent(int c) {
        if (accent != c) { accent = c; invalidate(); }
    }

    boolean isChecked() { return checked; }

    void setChecked(boolean on, boolean animate) {
        if (checked == on && (anim == null || !anim.isRunning())) {
            pos = on ? 1f : 0f;
            invalidate();
            return;
        }
        checked = on;
        if (anim != null) anim.cancel();
        if (!animate || !isAttachedToWindow()) {
            pos = on ? 1f : 0f;
            invalidate();
            return;
        }
        anim = ValueAnimator.ofFloat(pos, on ? 1f : 0f);
        anim.setDuration(160);
        anim.addUpdateListener(a -> { pos = (float) a.getAnimatedValue(); invalidate(); });
        anim.start();
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = resolveSize(Math.round(64 * d), wSpec);
        int h = resolveSize(Math.round(32 * d), hSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        setChecked(!checked, true);
        UiStyle.hapticTick(this, getContext());
        if (listener != null) listener.onToggle(this, checked);
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float pad = 3 * d;
        float h = getHeight() - pad * 2;
        float w = Math.min(getWidth() - pad * 2, h * 2.1f);
        float left = (getWidth() - w) / 2f;
        rr.set(left, pad, left + w, pad + h);
        float rad = h / 2f;

        // sunken slot
        track.setShader(new LinearGradient(0, rr.top, 0, rr.bottom, 0xFF050404, 0xFF1C1A18, Shader.TileMode.CLAMP));
        c.drawRoundRect(rr, rad, rad, track);

        // accent fill, fading in with the thumb position
        if (pos > 0.01f) {
            int a = (int) (255 * pos);
            if (isEnabled()) {
                glow.setColor(ProTheme.alpha(accent, (int) (110 * pos)));
                glow.setStrokeWidth(3 * d);
                glow.setMaskFilter(new BlurMaskFilter(4 * d, BlurMaskFilter.Blur.NORMAL));
                c.drawRoundRect(rr, rad, rad, glow);
            }
            int top = ProTheme.alpha(ProTheme.lighten(accent, 0.35f), a);
            int bot = ProTheme.alpha(ProTheme.darken(accent, 0.25f), a);
            track.setShader(new LinearGradient(0, rr.top, 0, rr.bottom, top, bot, Shader.TileMode.CLAMP));
            c.drawRoundRect(rr, rad, rad, track);
        }
        edge.setStrokeWidth(1.2f * d);
        edge.setColor(0xFF000000);
        c.drawRoundRect(rr, rad, rad, edge);
        edge.setStrokeWidth(d);
        edge.setColor(0x22FFFFFF);
        rr.inset(-d, -d);
        c.drawRoundRect(rr, rad + d, rad + d, edge);
        rr.inset(d, d);

        float tr = rad + 1.5f * d;
        float cx = rr.left + rad + (w - 2 * rad) * pos;
        ProTheme.drawSteel(c, getContext(), cx, rr.centerY(), tr, true);
        if (!isEnabled()) {
            track.setShader(null);
            track.setColor(0x88000000);
            c.drawRoundRect(rr, rad, rad, track);
        }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(checked);
    }
}
