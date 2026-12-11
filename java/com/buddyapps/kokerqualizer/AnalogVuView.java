package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/**
 * Backlit analog VU meter (top of the Volume tab). The scale is the classic VU layout, linear in
 * voltage from -20 to +3 VU, so the marks bunch up on the left like a real meter. The backlight
 * is tinted from the accent color.
 *
 * <p>Android's Visualizer gives this app one mixed (mono) signal, so the L and R meters show the
 * same level apart from the balance setting. That is a platform limit, not a drawing choice.
 */
class AnalogVuView extends View {
    private static final float V_MIN = (float) Math.pow(10, -20 / 20.0);
    private static final float V_MAX = (float) Math.pow(10, 3 / 20.0);
    /** Engine VU value treated as 0 VU (the engine's value is a scaled RMS+peak blend, 0..1). */
    private static final float REF = 0.7f;
    private static final int[] MARKS = new int[]{-20, -10, -7, -5, -3, 0, 3};

    private final String channel;
    private final float d;
    private int accent = EqStore.DEFAULT_UI_ACCENT;
    private volatile float targetLevel; // engine units
    private float needle;               // 0..1 along the scale
    private long lastFrameMs;

    private final MetalPanelDrawable bezel;
    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint red = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label;
    private final Paint vuLabel;
    private final Paint chLabel;
    private final Paint needlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glare = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF faceRect = new RectF();
    private final RectF arcRect = new RectF();
    private final Path clip = new Path();

    AnalogVuView(Context ctx, String channel) {
        super(ctx);
        this.channel = channel;
        d = ProTheme.dp(ctx, 1f);
        bezel = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 10, accent);
        setBackground(bezel);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeCap(Paint.Cap.BUTT);
        ink.setColor(0xFF24170C);
        red.setStyle(Paint.Style.STROKE);
        red.setColor(0xFFC62828);
        label = ProTheme.textPaint(ctx, 10.5f, 0xFF24170C, ProTheme.FACE_MEDIUM, 0f);
        label.setTextAlign(Paint.Align.CENTER);
        vuLabel = ProTheme.textPaint(ctx, 13f, 0xFF24170C, ProTheme.FACE_MEDIUM, 0.1f);
        vuLabel.setTextAlign(Paint.Align.CENTER);
        chLabel = ProTheme.textPaint(ctx, 13f, 0xFF24170C, ProTheme.FACE_MEDIUM, 0f);
        needlePaint.setStrokeCap(Paint.Cap.ROUND);
        setContentDescription(channel.equals("L") ? "Left level meter" : "Right level meter");
    }

    void setAccent(int c) {
        if (accent == c) return;
        accent = c;
        bezel.setAccent(c);
        invalidate();
    }

    /** Engine VU value (0..1). Safe from any thread. */
    void setLevel(float v) {
        targetLevel = v;
        postInvalidateOnAnimation();
    }

    static float levelToScale(float v) {
        float rel = Math.max(0f, v) / REF;
        return Math.max(0f, Math.min(1.04f, (rel - V_MIN) / (V_MAX - V_MIN)));
    }

    private static float dbToScale(float db) {
        float v = (float) Math.pow(10, db / 20.0);
        return (v - V_MIN) / (V_MAX - V_MIN);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = resolveSize(Math.round(Math.min(w * 0.44f, 92 * d)), hSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas c) {
        float pad = 8 * d;
        faceRect.set(pad, pad, getWidth() - pad, getHeight() - pad);
        float fr = 6 * d;

        // backlit face: warm white centre, accent-tinted edges
        int center = ProTheme.lighten(accent, 0.86f);
        int edge = ProTheme.lighten(accent, 0.38f);
        face.setShader(new RadialGradient(faceRect.centerX(), faceRect.top + faceRect.height() * 0.62f,
                faceRect.width() * 0.62f, new int[]{center, ProTheme.lighten(accent, 0.62f), edge},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(faceRect, fr, fr, face);

        c.save();
        clip.reset();
        clip.addRoundRect(faceRect, fr, fr, Path.Direction.CW);
        c.clipPath(clip);

        // scale geometry: pivot below the face
        float fw = faceRect.width(), fh = faceRect.height();
        float px = faceRect.centerX();
        float py = faceRect.bottom + fh * 0.62f;
        float radius = (py - faceRect.top) - fh * 0.36f;
        float half = 47f;
        arcRect.set(px - radius, py - radius, px + radius, py + radius);

        ink.setStrokeWidth(1.6f * d);
        float zeroPos = dbToScale(0f);
        c.drawArc(arcRect, -90 - half, 2 * half * zeroPos, false, ink);
        red.setColor(ProTheme.darken(accent, 0.45f));  // 2026-12-11: over-0 dB zone in the accent hue (was red 0xFFC62828)
        red.setStrokeWidth(3.2f * d);
        c.drawArc(arcRect, -90 - half + 2 * half * zeroPos, 2 * half * (1f - zeroPos), false, red);

        // ticks
        for (int db = -20; db <= 3; db++) {
            boolean major = false;
            for (int m : MARKS) if (m == db) major = true;
            if (!major && db < -10 && db % 2 != 0) continue;
            float pos = dbToScale(db);
            double ang = Math.toRadians(-90 - half + 2 * half * pos);
            float r0 = radius + (major ? 0 : 0);
            float r1 = radius - (major ? 7 : 4) * d;
            Paint tp = db > 0 ? red : ink;
            float sw = tp.getStrokeWidth();
            tp.setStrokeWidth((major ? 1.6f : 1.1f) * d);
            c.drawLine(px + (float) Math.cos(ang) * r0, py + (float) Math.sin(ang) * r0,
                    px + (float) Math.cos(ang) * r1, py + (float) Math.sin(ang) * r1, tp);
            tp.setStrokeWidth(sw);
            if (major) {
                float rl = radius + 9 * d;
                String t = db > 0 ? "+" + db : String.valueOf(db);
                // label.setColor(db > 0 ? 0xFF8E1B1B : 0xFF24170C);
                label.setColor(db > 0 ? ProTheme.darken(accent, 0.6f) : 0xFF24170C);  // 2026-12-11
                c.drawText(t, px + (float) Math.cos(ang) * rl,
                        py + (float) Math.sin(ang) * rl + label.getTextSize() * 0.35f, label);
            }
        }
        c.drawText("VU", px, faceRect.bottom - fh * 0.14f, vuLabel);
        c.drawText(channel, faceRect.left + 8 * d, faceRect.top + chLabel.getTextSize() + 3 * d, chLabel);

        // needle ballistics: ~300 ms VU integration
        long now = SystemClock.uptimeMillis();
        float dt = lastFrameMs == 0 ? 0.016f : Math.min(0.1f, (now - lastFrameMs) / 1000f);
        lastFrameMs = now;
        float tgt = levelToScale(targetLevel);
        float k = 1f - (float) Math.exp(-dt / 0.065f);
        needle += (tgt - needle) * k;
        boolean moving = Math.abs(tgt - needle) > 0.002f;

        double na = Math.toRadians(-90 - half + 2 * half * Math.max(-0.03f, needle));
        float tip = radius + 4 * d;
        float nx = px + (float) Math.cos(na) * tip, ny = py + (float) Math.sin(na) * tip;
        needlePaint.setColor(0x40000000);
        needlePaint.setStrokeWidth(2.4f * d);
        c.drawLine(px + 2 * d, py + 2 * d, nx + 2 * d, ny + 2 * d, needlePaint);
        needlePaint.setColor(0xFF2A1A0E);
        needlePaint.setStrokeWidth(1.6f * d);
        c.drawLine(px, py, nx, ny, needlePaint);

        // glass
        glare.setShader(new LinearGradient(faceRect.left, faceRect.top, faceRect.left + fw * 0.6f, faceRect.bottom,
                0x50FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(faceRect.left, faceRect.top, faceRect.right, faceRect.top + fh * 0.42f, glare);
        c.restore();

        // inner shadow around the face
        ink.setStrokeWidth(2.2f * d);
        ink.setColor(0x99000000);
        c.drawRoundRect(faceRect, fr, fr, ink);
        ink.setColor(0xFF24170C);

        if (moving) postInvalidateOnAnimation();
    }
}
