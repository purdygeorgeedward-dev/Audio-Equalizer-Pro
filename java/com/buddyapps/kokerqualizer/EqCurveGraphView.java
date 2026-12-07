package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

/**
 * The +/-12 dB curve graph on the Equalizer tab. It draws a smooth curve through the ten band
 * gains with a node per band; nodes can be dragged up and down as a second way to edit.
 */
class EqCurveGraphView extends View {
    interface Listener {
        void onCurveBandChanging(int band, float db);
        void onCurveBandFinished(int band);
    }

    static final float RANGE = 12f;
    static final String[] FREQ = new String[]{"31", "62", "125", "250", "500", "1 k", "2 k", "4 k", "8 k", "16 kHz"};

    private final float[] bands = new float[10];
    private int accent = EqStore.DEFAULT_UI_ACCENT;
    private boolean lit = true;
    private Listener listener;
    private int dragBand = -1;

    private final float d;
    private final MetalPanelDrawable bg;
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridLabel;
    private final Paint freqLabel;
    private final Paint curve = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint curveGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint area = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path fillPath = new Path();

    EqCurveGraphView(Context ctx) {
        super(ctx);
        d = ProTheme.dp(ctx, 1f);
        bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 12, accent).bottomGlow(0.8f);
        setBackground(bg);
        grid.setStrokeWidth(d);
        gridLabel = ProTheme.textPaint(ctx, 11.5f, ProTheme.TEXT_DIM, ProTheme.FACE, 0f);
        gridLabel.setTextAlign(Paint.Align.RIGHT);
        freqLabel = ProTheme.textPaint(ctx, 11.5f, ProTheme.TEXT_DIM, ProTheme.FACE, 0f);
        freqLabel.setTextAlign(Paint.Align.CENTER);
        curve.setStyle(Paint.Style.STROKE);
        curve.setStrokeCap(Paint.Cap.ROUND);
        curve.setStrokeJoin(Paint.Join.ROUND);
        curveGlow.setStyle(Paint.Style.STROKE);
        curveGlow.setStrokeCap(Paint.Cap.ROUND);
        nodeRing.setStyle(Paint.Style.STROKE);
        setContentDescription("EQ curve");
    }

    void setListener(Listener l) { listener = l; }

    void setAccent(int c) {
        if (accent != c) { accent = c; bg.setAccent(c); invalidate(); }
    }

    void setLit(boolean on) {
        if (lit != on) { lit = on; invalidate(); }
    }

    void setBands(float[] b10) {
        if (b10 == null) return;
        for (int i = 0; i < 10 && i < b10.length; i++) bands[i] = b10[i];
        invalidate();
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, resolveSize(Math.round(Math.min(w * 0.52f, 250 * d)), hSpec));
    }

    private float left() { return 58 * d; }
    private float right() { return getWidth() - 26 * d; }
    private float top() { return 18 * d; }
    private float bottom() { return getHeight() - 32 * d; }

    private float xOf(int i) { return left() + (right() - left()) * i / 9f; }

    private float yOf(float db) {
        float c = Math.max(-RANGE, Math.min(RANGE, db));
        return top() + (bottom() - top()) * (RANGE - c) / (2 * RANGE);
    }

    @Override
    protected void onDraw(Canvas c) {
        float L = left(), R = right(), T = top(), B = bottom();
        int col = lit ? accent : 0xFF8A837D;

        // grid every 3 dB and at each band
        grid.setColor(ProTheme.alpha(col, 40));
        for (int db = -12; db <= 12; db += 3) {
            float y = yOf(db);
            c.drawLine(L, y, R, y, grid);
            String t = (db > 0 ? "+" : db < 0 ? "−" : "") + Math.abs(db) + " dB";
            c.drawText(t, L - 8 * d, y + gridLabel.getTextSize() * 0.35f, gridLabel);
        }
        for (int i = 0; i < 10; i++) {
            float x = xOf(i);
            c.drawLine(x, T, x, B, grid);
            // c.drawText(FREQ[i], i == 9 ? x - 10 * d : x, B + 22 * d, freqLabel);
            // The last label is wider than its column: right-align it to the plot edge.
            freqLabel.setTextAlign(i == 9 ? Paint.Align.RIGHT : Paint.Align.CENTER);
            c.drawText(FREQ[i], i == 9 ? getWidth() - 6 * d : x, B + 22 * d, freqLabel);
        }

        // smooth curve (Catmull-Rom as cubic Beziers), flat to the edges
        float[] xs = new float[10], ys = new float[10];
        for (int i = 0; i < 10; i++) { xs[i] = xOf(i); ys[i] = yOf(bands[i]); }
        path.reset();
        float edgeL = L - 10 * d, edgeR = R + 6 * d;
        path.moveTo(edgeL, ys[0]);
        path.lineTo(xs[0], ys[0]);
        for (int i = 0; i < 9; i++) {
            float x0 = xs[Math.max(0, i - 1)], y0 = ys[Math.max(0, i - 1)];
            float x1 = xs[i], y1 = ys[i];
            float x2 = xs[i + 1], y2 = ys[i + 1];
            float x3 = xs[Math.min(9, i + 2)], y3 = ys[Math.min(9, i + 2)];
            path.cubicTo(x1 + (x2 - x0) / 6f, y1 + (y2 - y0) / 6f,
                    x2 - (x3 - x1) / 6f, y2 - (y3 - y1) / 6f, x2, y2);
        }
        path.lineTo(edgeR, ys[9]);

        fillPath.set(path);
        fillPath.lineTo(edgeR, B);
        fillPath.lineTo(edgeL, B);
        fillPath.close();
        area.setShader(new LinearGradient(0, T, 0, B, ProTheme.alpha(col, 110), ProTheme.alpha(col, 8), Shader.TileMode.CLAMP));
        c.save();
        c.clipRect(L - 10 * d, T - 4 * d, R + 6 * d, B);
        c.drawPath(fillPath, area);
        curveGlow.setColor(ProTheme.alpha(col, 140));
        curveGlow.setStrokeWidth(7 * d);
        curveGlow.setMaskFilter(new BlurMaskFilter(7 * d, BlurMaskFilter.Blur.NORMAL));
        c.drawPath(path, curveGlow);
        curve.setColor(ProTheme.lighten(col, 0.3f));
        curve.setStrokeWidth(2.6f * d);
        c.drawPath(path, curve);
        c.restore();

        // nodes
        for (int i = 0; i < 10; i++) {
            float r = (i == dragBand ? 9f : 6.5f) * d;
            nodeRing.setColor(ProTheme.alpha(col, 160));
            nodeRing.setStrokeWidth(6 * d);
            nodeRing.setMaskFilter(new BlurMaskFilter(4 * d, BlurMaskFilter.Blur.NORMAL));
            c.drawCircle(xs[i], ys[i], r, nodeRing);
            nodeRing.setMaskFilter(null);
            ProTheme.drawSteel(c, getContext(), xs[i], ys[i], r, false);
            nodeRing.setColor(ProTheme.lighten(col, 0.25f));
            nodeRing.setStrokeWidth(1.6f * d);
            c.drawCircle(xs[i], ys[i], r, nodeRing);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled() || listener == null) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                int best = -1;
                float bestDx = 22 * d;
                for (int i = 0; i < 10; i++) {
                    float dx = Math.abs(e.getX() - xOf(i));
                    if (dx < bestDx) { bestDx = dx; best = i; }
                }
                if (best < 0 || Math.abs(e.getY() - yOf(bands[best])) > 40 * d) return false;
                dragBand = best;
                getParent().requestDisallowInterceptTouchEvent(true);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (dragBand < 0) return false;
                float frac = (e.getY() - top()) / (bottom() - top());
                float db = RANGE - frac * 2 * RANGE;
                db = Math.round(Math.max(-RANGE, Math.min(RANGE, db)) * 2f) / 2f;
                if (db != bands[dragBand]) {
                    if (bands[dragBand] != 0f && db == 0f) UiStyle.hapticTick(this, getContext());
                    bands[dragBand] = db;
                    invalidate();
                    listener.onCurveBandChanging(dragBand, db);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragBand >= 0) {
                    int b = dragBand;
                    dragBand = -1;
                    getParent().requestDisallowInterceptTouchEvent(false);
                    invalidate();
                    listener.onCurveBandFinished(b);
                }
                return true;
            default:
                return true;
        }
    }
}
