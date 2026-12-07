package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.Locale;

/**
 * Views for the PLAYER tab (2026-12-07), drawn in the same brushed-metal style as the
 * equalizer screens: sunken wells, raised metal buttons, steel thumbs and the accent glow.
 */
final class ProPlayerViews {
    private ProPlayerViews() {}

    // =============================================================================================
    // Horizontal slider with an accent-lit track and a steel thumb (seek bar, player volume)
    // =============================================================================================
    static final class SteelSlider extends View {
        interface Listener {
            void onSliding(float v);
            void onSlid(float v);
        }

        private final float d;
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private float value;
        private boolean dragging;
        private boolean enabledLook = true;
        private Listener listener;
        private final String what;

        SteelSlider(Context ctx, String what) {
            super(ctx);
            this.what = what;
            d = ProTheme.dp(ctx, 1f);
            track.setColor(ProTheme.INSET);
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(d);
            rim.setColor(0x22FFFFFF);
            setFocusable(true);
            setClickable(true);
        }

        void setListener(Listener l) { listener = l; }

        void setAccent(int c) { if (accent != c) { accent = c; invalidate(); } }

        void setValue(float v) {
            if (dragging) return;
            float nv = Math.max(0f, Math.min(1f, v));
            if (Math.abs(nv - value) > 0.0005f) { value = nv; invalidate(); }
        }

        /** A live stream has no position; the slider stays put and greys out. */
        void setLive(boolean live) {
            if (enabledLook == !live) return;
            enabledLook = !live;
            setEnabled(!live);
            invalidate();
        }

        boolean isDragging() { return dragging; }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), resolveSize(Math.round(36 * d), hSpec));
        }

        private float thumbR() { return 10 * d; }

        @Override
        protected void onDraw(Canvas c) {
            float tr = thumbR();
            float cy = getHeight() / 2f;
            float th = 6 * d;
            r.set(tr, cy - th / 2f, getWidth() - tr, cy + th / 2f);
            c.drawRoundRect(r, th / 2f, th / 2f, track);
            c.drawRoundRect(r, th / 2f, th / 2f, rim);
            float x = r.left + r.width() * value;
            if (enabledLook && x > r.left + 1) {
                RectF f = new RectF(r.left, r.top, x, r.bottom);
                glow.setColor(ProTheme.alpha(accent, 150));
                glow.setMaskFilter(new BlurMaskFilter(5 * d, BlurMaskFilter.Blur.NORMAL));
                c.drawRoundRect(f, th / 2f, th / 2f, glow);
                glow.setMaskFilter(null);
                fill.setShader(new LinearGradient(r.left, 0, x, 0, ProTheme.darken(accent, 0.25f),
                        ProTheme.lighten(accent, 0.2f), Shader.TileMode.CLAMP));
                c.drawRoundRect(f, th / 2f, th / 2f, fill);
            }
            if (enabledLook) ProTheme.drawSteel(c, getContext(), x, cy, tr, true);
        }

        private float valueAt(float px) {
            float tr = thumbR();
            return Math.max(0f, Math.min(1f, (px - tr) / Math.max(1f, getWidth() - 2 * tr)));
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (!isEnabled()) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    dragging = true;
                    // fall through
                case MotionEvent.ACTION_MOVE:
                    value = valueAt(e.getX());
                    invalidate();
                    if (listener != null) listener.onSliding(value);
                    return true;
                case MotionEvent.ACTION_UP:
                    value = valueAt(e.getX());
                    dragging = false;
                    invalidate();
                    performClick();
                    if (listener != null) listener.onSlid(value);
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    return true;
                default:
                    return super.onTouchEvent(e);
            }
        }

        @Override
        public boolean performClick() { return super.performClick(); }

        @Override
        public boolean onKeyDown(int keyCode, KeyEvent event) {
            float step = 0f;
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) step = -0.05f;
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) step = 0.05f;
            if (step == 0f || !isEnabled()) return super.onKeyDown(keyCode, event);
            value = Math.max(0f, Math.min(1f, value + step));
            invalidate();
            if (listener != null) listener.onSlid(value);
            return true;
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setText(what + " " + Math.round(value * 100) + "%");
        }
    }

    // =============================================================================================
    // Cover art (or station logo) in a sunken, glowing frame; placeholder when there is none
    // =============================================================================================
    static final class ArtView extends View {
        private final float d;
        private final MetalPanelDrawable well;
        private final Paint img = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final Path clip = new Path();
        private final Matrix m = new Matrix();
        private Bitmap bmp;
        private boolean radio;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private final float radiusDp;

        ArtView(Context ctx, float radiusDp) {
            super(ctx);
            this.radiusDp = radiusDp;
            d = ProTheme.dp(ctx, 1f);
            well = new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, radiusDp, accent);
            setBackground(well);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void setArt(Bitmap b, boolean isRadio) {
            if (bmp == b && radio == isRadio) return;
            bmp = b;
            radio = isRadio;
            invalidate();
        }

        void setAccent(int c) {
            if (accent == c) return;
            accent = c;
            well.setAccent(c);
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            int mode = MeasureSpec.getMode(hSpec);
            int h = mode == MeasureSpec.EXACTLY ? MeasureSpec.getSize(hSpec) : w;
            setMeasuredDimension(w, h);
        }

        @Override
        protected void onDraw(Canvas c) {
            float inset = 5 * d;
            box.set(inset, inset, getWidth() - inset, getHeight() - inset);
            float rad = Math.max(2f, radiusDp * d - inset);
            if (bmp != null && !bmp.isRecycled()) {
                // centre-crop for covers, fit inside for station logos (often not square)
                float bw = bmp.getWidth(), bh = bmp.getHeight();
                float s = radio ? Math.min(box.width() / bw, box.height() / bh) * 0.82f
                        : Math.max(box.width() / bw, box.height() / bh);
                m.reset();
                m.postScale(s, s);
                m.postTranslate(box.centerX() - bw * s / 2f, box.centerY() - bh * s / 2f);
                BitmapShader sh = new BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                sh.setLocalMatrix(m);
                img.setShader(sh);
                if (radio) {
                    halo.setShader(null);
                    halo.setColor(0xFF15130F);
                    c.drawRoundRect(box, rad, rad, halo);
                    c.save();
                    clip.reset();
                    clip.addRoundRect(box, rad, rad, Path.Direction.CW);
                    c.clipPath(clip);
                    c.drawRect(box.centerX() - bw * s / 2f, box.centerY() - bh * s / 2f,
                            box.centerX() + bw * s / 2f, box.centerY() + bh * s / 2f, img);
                    c.restore();
                } else {
                    c.drawRoundRect(box, rad, rad, img);
                }
                return;
            }
            // Placeholder: a dark disc with an accent glow and a note (or radio) in the middle.
            float cx = box.centerX(), cy = box.centerY(), rr = Math.min(box.width(), box.height()) / 2f;
            halo.setShader(new RadialGradient(cx, cy, rr, new int[]{ProTheme.alpha(accent, 70), 0x00000000},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, rr, halo);
            halo.setShader(null);
            float icon = rr * 0.9f;
            ProIcons.draw(c, radio ? "radio" : "music_note", cx, cy, icon, ProTheme.lighten(accent, 0.15f));
        }
    }

    // =============================================================================================
    // Round or rounded metal button with one icon (transport, shuffle, repeat, view switch)
    // =============================================================================================
    static final class IconButton extends View {
        private final float d;
        private final MetalPanelDrawable bg;
        private String icon;
        private final float iconDp;
        private int color = ProTheme.TEXT;
        private boolean lit;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private final int sizeDp;

        IconButton(Context ctx, String icon, int sizeDp, float iconDp, String description) {
            super(ctx);
            this.icon = icon;
            this.iconDp = iconDp;
            this.sizeDp = sizeDp;
            d = ProTheme.dp(ctx, 1f);
            bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, sizeDp / 2f, accent, 2);
            setBackground(bg);
            setContentDescription(description);
            setClickable(true);
            setFocusable(true);
        }

        void setIcon(String name, String description) {
            if (!name.equals(icon)) { icon = name; invalidate(); }
            setContentDescription(description);
        }

        /** Lit = accent icon and a glowing rim (the active mode or the playing state). */
        void setLit(boolean on) {
            if (lit == on) return;
            lit = on;
            bg.glow(on ? 0.85f : 0f);
            invalidate();
        }

        void setAccent(int c) {
            if (accent == c) return;
            accent = c;
            bg.setAccent(c);
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int px = Math.round(sizeDp * d);
            setMeasuredDimension(resolveSize(px, wSpec), resolveSize(px, hSpec));
        }

        @Override
        protected void onDraw(Canvas c) {
            int col = lit ? ProTheme.lighten(accent, 0.2f) : (isEnabled() ? color : ProTheme.TEXT_MUTED);
            ProIcons.draw(c, icon, getWidth() / 2f, getHeight() / 2f, iconDp * d, col);
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            bg.glow(isPressed() ? 0.6f : (lit ? 0.85f : 0f));
        }
    }

    // =============================================================================================
    // Small labeled tool button: icon over a spaced caps label (ADD, REMOVE, SAVE, LOAD, QUEUE…)
    // =============================================================================================
    static final class ToolButton extends View {
        private final float d;
        private final MetalPanelDrawable bg;
        private final String icon;
        private final String label;
        private final TextPaint txt;
        private boolean lit;
        private int accent = EqStore.DEFAULT_UI_ACCENT;

        ToolButton(Context ctx, String icon, String label) {
            super(ctx);
            this.icon = icon;
            this.label = label.toUpperCase(Locale.getDefault());
            d = ProTheme.dp(ctx, 1f);
            bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 10, accent, 2);
            setBackground(bg);
            txt = new TextPaint(ProTheme.textPaint(ctx, 10f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0.12f));
            txt.setTextAlign(Paint.Align.CENTER);
            setContentDescription(label);
            setClickable(true);
            setFocusable(true);
        }

        void setAccent(int c) {
            if (accent == c) return;
            accent = c;
            bg.setAccent(c);
            invalidate();
        }

        void setLit(boolean on) {
            if (lit == on) return;
            lit = on;
            bg.glow(on ? 0.8f : 0f);
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), resolveSize(Math.round(54 * d), hSpec));
        }

        @Override
        protected void onDraw(Canvas c) {
            int col = lit ? ProTheme.lighten(accent, 0.25f) : ProTheme.TEXT;
            float cx = getWidth() / 2f;
            ProIcons.draw(c, icon, cx, getHeight() * 0.38f, 20 * d, lit ? accent : ProTheme.TEXT_DIM);
            txt.setColor(col);
            float size = txt.getTextSize();
            float maxW = getWidth() - 8 * d;
            if (txt.measureText(label) > maxW) txt.setTextSize(size * maxW / txt.measureText(label));
            c.drawText(label, cx, getHeight() * 0.80f, txt);
            txt.setTextSize(size);
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            bg.glow(isPressed() ? 0.6f : (lit ? 0.8f : 0f));
        }
    }

    // =============================================================================================
    // Sub-tabs under the transport: PLAYLIST / FOLDERS / RADIO / EQ / SETTINGS
    // =============================================================================================
    static final class SubTabBar extends View {
        interface Listener { void onSubTab(int i); }

        private final float d;
        private final String[] labels;
        private final String[] icons;
        private final MetalPanelDrawable well;
        private final Paint txt;
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sel = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private int selected;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private Listener listener;

        SubTabBar(Context ctx, String[] labels, String[] icons) {
            super(ctx);
            this.labels = labels;
            this.icons = icons;
            d = ProTheme.dp(ctx, 1f);
            well = new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 12, accent);
            setBackground(well);
            txt = ProTheme.textPaint(ctx, 11f, ProTheme.TEXT_DIM, ProTheme.FACE_MEDIUM, 0.1f);
            txt.setTextAlign(Paint.Align.CENTER);
            line.setStrokeCap(Paint.Cap.ROUND);
            setClickable(true);
            setFocusable(true);
        }

        void setListener(Listener l) { listener = l; }

        void setSelected(int i) { if (selected != i) { selected = i; invalidate(); } }

        void setAccent(int c) {
            if (accent == c) return;
            accent = c;
            well.setAccent(c);
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), resolveSize(Math.round(54 * d), hSpec));
        }

        @Override
        protected void onDraw(Canvas c) {
            int n = labels.length;
            float w = getWidth() / (float) n;
            float base = txt.getTextSize();
            float fit = 1f;
            for (String s : labels) fit = Math.min(fit, (w - 6 * d) / Math.max(1f, txt.measureText(s)));
            txt.setTextSize(base * Math.max(0.6f, Math.min(1f, fit)));
            for (int i = 0; i < n; i++) {
                boolean on = i == selected;
                float cx = w * i + w / 2f;
                if (on) {
                    r.set(w * i + 3 * d, 4 * d, w * (i + 1) - 3 * d, getHeight() - 4 * d);
                    sel.setShader(new LinearGradient(0, r.top, 0, r.bottom, ProTheme.METAL_LIGHT, ProTheme.METAL_DARK,
                            Shader.TileMode.CLAMP));
                    c.drawRoundRect(r, 9 * d, 9 * d, sel);
                    line.setColor(ProTheme.alpha(accent, 160));
                    line.setStrokeWidth(5 * d);
                    line.setMaskFilter(new BlurMaskFilter(4 * d, BlurMaskFilter.Blur.NORMAL));
                    c.drawLine(r.left + 10 * d, r.bottom - 3 * d, r.right - 10 * d, r.bottom - 3 * d, line);
                    line.setMaskFilter(null);
                    line.setColor(ProTheme.lighten(accent, 0.3f));
                    line.setStrokeWidth(2 * d);
                    c.drawLine(r.left + 10 * d, r.bottom - 3 * d, r.right - 10 * d, r.bottom - 3 * d, line);
                }
                ProIcons.draw(c, icons[i], cx, getHeight() * 0.36f, 17 * d, on ? accent : ProTheme.TEXT_MUTED);
                txt.setColor(on ? ProTheme.lighten(accent, 0.2f) : ProTheme.TEXT_DIM);
                c.drawText(labels[i], cx, getHeight() * 0.76f, txt);
            }
            txt.setTextSize(base);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) return true;
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                int i = Math.max(0, Math.min(labels.length - 1, (int) (e.getX() / (getWidth() / (float) labels.length))));
                if (i != selected) {
                    UiStyle.hapticTick(this, getContext());
                    selected = i;
                    invalidate();
                    if (listener != null) listener.onSubTab(i);
                }
                performClick();
            }
            return true;
        }

        @Override
        public boolean performClick() { return super.performClick(); }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setText("Player sections, " + labels[selected].toLowerCase(Locale.getDefault()) + " selected");
        }
    }

    // =============================================================================================
    // Table rows: one line each, separate columns, ellipsized (never two-line titles)
    // =============================================================================================

    /** Column layout shared by a header and its rows. Widths in dp; 0 = share of the rest. */
    static final class Columns {
        final float[] fixedDp;
        final float[] weight;

        Columns(float[] fixedDp, float[] weight) {
            this.fixedDp = fixedDp;
            this.weight = weight;
        }

        /** Left edges and widths in px for a row {@code width} wide with {@code pad} each side. */
        float[][] layout(float width, float pad, float d) {
            int n = fixedDp.length;
            float fixed = 0f, wsum = 0f;
            for (int i = 0; i < n; i++) { fixed += fixedDp[i] * d; wsum += weight[i]; }
            float rest = Math.max(0f, width - 2 * pad - fixed);
            float[] x = new float[n], w = new float[n];
            float at = pad;
            for (int i = 0; i < n; i++) {
                w[i] = fixedDp[i] * d + (wsum > 0 ? rest * weight[i] / wsum : 0f);
                x[i] = at;
                at += w[i];
            }
            return new float[][]{x, w};
        }
    }

    static String fit(String s, TextPaint p, float w) {
        if (s == null || s.isEmpty()) return "";
        if (w <= 4) return "";
        return TextUtils.ellipsize(s.replace('\n', ' '), p, w, TextUtils.TruncateAt.END).toString();
    }

    /** Header row: taps on a sortable column call back with its index. */
    static final class TableHeader extends View {
        interface Listener { void onHeader(int column); }

        private final float d;
        private Columns cols;
        private String[] titles;
        private boolean[] sortable;
        private final TextPaint txt;
        private final Paint rule = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int sortCol = -1;
        private boolean desc;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private Listener listener;
        private float downX;

        TableHeader(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            txt = new TextPaint(ProTheme.textPaint(ctx, 10.5f, ProTheme.TEXT_DIM, ProTheme.FACE_MEDIUM, 0.14f));
            rule.setStrokeWidth(d);
            setClickable(true);
        }

        void set(Columns c, String[] titles, boolean[] sortable) {
            this.cols = c;
            this.titles = titles;
            this.sortable = sortable;
            invalidate();
        }

        void setSort(int col, boolean descending) { sortCol = col; desc = descending; invalidate(); }

        void setAccent(int c) { accent = c; invalidate(); }

        void setListener(Listener l) { listener = l; }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(30 * d));
        }

        @Override
        protected void onDraw(Canvas c) {
            if (cols == null) return;
            float[][] l = cols.layout(getWidth(), 10 * d, d);
            float base = getHeight() / 2f + txt.getTextSize() * 0.36f;
            for (int i = 0; i < titles.length; i++) {
                if (titles[i] == null || titles[i].isEmpty()) continue;
                boolean on = i == sortCol;
                txt.setColor(on ? ProTheme.lighten(accent, 0.2f) : ProTheme.TEXT_DIM);
                String t = titles[i];
                float avail = l[1][i] - 4 * d - (sortable[i] ? 12 * d : 0);
                String s = fit(t, txt, avail);
                c.drawText(s, l[0][i] + 2 * d, base, txt);
                if (sortable[i]) {
                    float ax = l[0][i] + 2 * d + txt.measureText(s) + 7 * d;
                    if (on && desc) ProIcons.draw(c, "arrow_drop_down", ax, getHeight() / 2f, 16 * d, ProTheme.lighten(accent, 0.2f));
                    else if (on) {
                        c.save();
                        c.rotate(180, ax, getHeight() / 2f);
                        ProIcons.draw(c, "arrow_drop_down", ax, getHeight() / 2f, 16 * d, ProTheme.lighten(accent, 0.2f));
                        c.restore();
                    } else ProIcons.draw(c, "arrow_drop_down", ax, getHeight() / 2f, 14 * d, ProTheme.TEXT_MUTED);
                }
            }
            rule.setShader(new LinearGradient(0, 0, getWidth(), 0,
                    new int[]{0x00FFFFFF, ProTheme.alpha(accent, 120), 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            c.drawLine(0, getHeight() - d, getWidth(), getHeight() - d, rule);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { downX = e.getX(); return true; }
            if (e.getActionMasked() == MotionEvent.ACTION_UP && cols != null) {
                float[][] l = cols.layout(getWidth(), 10 * d, d);
                for (int i = 0; i < titles.length; i++) {
                    if (downX >= l[0][i] && downX < l[0][i] + l[1][i]) {
                        if (sortable[i] && listener != null) {
                            UiStyle.hapticTick(this, getContext());
                            performClick();
                            listener.onHeader(i);
                        }
                        break;
                    }
                }
            }
            return true;
        }

        @Override
        public boolean performClick() { return super.performClick(); }
    }

    /** One table row. The page fills {@link #cells} and flags, then invalidates. */
    static final class TableRow extends View {
        private final float d;
        Columns cols;
        final String[] cells = new String[6];
        /** Column that shows the play mark / star / logo instead of text, or -1. */
        int markCol = -1;
        int mark;           // 0 none, 1 play mark, 2 star off, 3 star on, 4 folder icon
        int logoCol = -1;
        Bitmap logo;
        boolean playing;
        boolean selected;
        int titleCol = 1;
        int[] align;        // 0 left, 1 right
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private final TextPaint txt;
        private final TextPaint dim;
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rule = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        TableRow(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            txt = new TextPaint(ProTheme.textPaint(ctx, 14f, ProTheme.TEXT, ProTheme.FACE, 0.01f));
            dim = new TextPaint(ProTheme.textPaint(ctx, 13f, ProTheme.TEXT_DIM, ProTheme.FACE, 0.01f));
            rule.setColor(0x14FFFFFF);
            rule.setStrokeWidth(d);
        }

        void setAccent(int c) { accent = c; }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(44 * d));
        }

        @Override
        protected void onDraw(Canvas c) {
            if (cols == null) return;
            float h = getHeight();
            if (playing || selected) {
                r.set(3 * d, 2 * d, getWidth() - 3 * d, h - 2 * d);
                if (playing) {
                    bg.setStyle(Paint.Style.FILL);
                    bg.setShader(new LinearGradient(r.left, 0, r.right, 0,
                            ProTheme.alpha(accent, 70), ProTheme.alpha(accent, 18), Shader.TileMode.CLAMP));
                    c.drawRoundRect(r, 8 * d, 8 * d, bg);
                    bg.setShader(null);
                }
                bg.setStyle(Paint.Style.STROKE);
                bg.setStrokeWidth(d * (playing ? 1.4f : 1f));
                bg.setColor(ProTheme.alpha(accent, playing ? 200 : 110));
                c.drawRoundRect(r, 8 * d, 8 * d, bg);
                bg.setStyle(Paint.Style.FILL);
            }
            float[][] l = cols.layout(getWidth(), 10 * d, d);
            float base = h / 2f + txt.getTextSize() * 0.35f;
            for (int i = 0; i < l[0].length; i++) {
                float x = l[0][i], w = l[1][i];
                float cx = x + w / 2f;
                if (i == markCol && mark != 0) {
                    if (mark == 1) ProIcons.draw(c, "play_arrow", cx - 2 * d, h / 2f, 20 * d, ProTheme.lighten(accent, 0.2f));
                    else if (mark == 2) ProIcons.draw(c, "star", cx, h / 2f, 20 * d, ProTheme.TEXT_MUTED);
                    else if (mark == 3) ProIcons.draw(c, "star_fill", cx, h / 2f, 20 * d, accent);
                    else if (mark == 4) ProIcons.draw(c, "folder", cx, h / 2f, 20 * d, ProTheme.TEXT_DIM);
                    continue;
                }
                if (i == logoCol) {
                    float s = Math.min(w, h) - 12 * d;
                    r.set(cx - s / 2f, h / 2f - s / 2f, cx + s / 2f, h / 2f + s / 2f);
                    if (logo != null && !logo.isRecycled()) {
                        c.save();
                        Path p = new Path();
                        p.addRoundRect(r, 5 * d, 5 * d, Path.Direction.CW);
                        c.clipPath(p);
                        bg.setColor(0xFF1A1815);
                        c.drawRect(r, bg);
                        float sc = Math.min(r.width() / logo.getWidth(), r.height() / logo.getHeight());
                        float lw = logo.getWidth() * sc, lh = logo.getHeight() * sc;
                        RectF dst = new RectF(r.centerX() - lw / 2f, r.centerY() - lh / 2f, r.centerX() + lw / 2f, r.centerY() + lh / 2f);
                        c.drawBitmap(logo, null, dst, bg);
                        c.restore();
                    } else {
                        ProIcons.draw(c, "radio", cx, h / 2f, s * 0.8f, ProTheme.TEXT_MUTED);
                    }
                    continue;
                }
                String s = cells[i];
                if (s == null || s.isEmpty()) continue;
                TextPaint p = i == titleCol ? txt : dim;
                if (i == titleCol) p.setColor(playing ? ProTheme.lighten(accent, 0.25f) : ProTheme.TEXT);
                else p.setColor(playing ? ProTheme.lighten(accent, 0.45f) : ProTheme.TEXT_DIM);
                String f = fit(s, p, w - 8 * d);
                boolean right = align != null && i < align.length && align[i] == 1;
                float tx = right ? x + w - 4 * d - p.measureText(f) : x + 2 * d;
                c.drawText(f, tx, base, p);
            }
            if (!playing && !selected) c.drawLine(10 * d, h - d / 2f, getWidth() - 10 * d, h - d / 2f, rule);
        }
    }
}
