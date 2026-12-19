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

    private static final int TRANSPORT_CONTENT_HEIGHT_DP = 56;
    static final int TRANSPORT_BUTTON_HEIGHT_DP = 56;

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
        private final Path haloClip = new Path();
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private float value;
        private boolean dragging;
        private TimelineDrag timelineDrag;
        private int timelinePointer = -1;
        private float dragOffset, dragStartValue;
        private boolean enabledLook = true;
        private Listener listener;
        private final String what;

        SteelSlider(Context ctx, String what) {
            super(ctx);
            this.what = what;
            d = ProTheme.dp(ctx, 1f);
            track.setColor(ProTheme.INSET);
            updateHalo();
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(d);
            rim.setColor(0x22FFFFFF);
            setFocusable(true);
            setClickable(true);
        }

        void setThumbDragOnly() {
            timelineDrag = new TimelineDrag(android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop());
        }

        void setListener(Listener l) { listener = l; }

        void setAccent(int c) {
            if (accent == c) return;
            accent = c;
            updateHalo();
            invalidate();
        }

        private void updateHalo() {
            // The mask-filter blur is skipped on hardware Canvas. Shape shadows
            // are accelerated from API 28, the app's minimum Android version.
            glow.setColor(accent);
            glow.setShadowLayer(5f * d, 0f, 0f, ProTheme.alpha(accent, 158));
        }

        void setValue(float v) {
            if (dragging) return;
            float nv = Math.max(0f, Math.min(1f, v));
            if (Math.abs(nv - value) > 0.0005f) { value = nv; invalidate(); }
        }

        /** A live stream has no position; the slider stays put and greys out. */
        void setLive(boolean live) {
            if (enabledLook == !live) return;
            if (live && timelineDrag != null) finishTimelineDrag(false, 0f);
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
            float th = 4f * d;
            r.set(tr, cy - th / 2f, getWidth() - tr, cy + th / 2f);
            c.drawRoundRect(r, th / 2f, th / 2f, track);
            c.drawRoundRect(r, th / 2f, th / 2f, rim);
            float x = r.left + r.width() * value;
            if (enabledLook && x > r.left + 1) {
                RectF f = new RectF(r.left, r.top, x, r.bottom);
                c.drawRoundRect(f, th / 2f, th / 2f, glow);
                fill.setShader(new LinearGradient(r.left, 0, x, 0, ProTheme.darken(accent, 0.25f),
                        ProTheme.lighten(accent, 0.2f), Shader.TileMode.CLAMP));
                c.drawRoundRect(f, th / 2f, th / 2f, fill);
            }
            if (enabledLook) ProTheme.drawSteel(c, getContext(), x, cy, tr, true);
        }

        // Button halos may light the surrounding metal, not the actual slider hardware.
        void clipOutHardware(Canvas canvas, float left, float top) {
            float tr = thumbR(), cy = top + getHeight() / 2f;
            float start = left + tr, end = left + getWidth() - tr;
            if (start >= end) return;
            haloClip.reset();
            float railR = 3f * d;
            haloClip.addRoundRect(start, cy - railR, end, cy + railR, railR, railR, Path.Direction.CW);
            if (enabledLook) {
                haloClip.addCircle(start + (end - start) * value, cy, tr, Path.Direction.CW);
            }
            canvas.clipOutPath(haloClip);
        }

        private float valueAt(float px) {
            float tr = thumbR();
            return Math.max(0f, Math.min(1f, (px - tr) / Math.max(1f, getWidth() - 2 * tr)));
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (!isEnabled()) return false;
            if (timelineDrag != null) return onTimelineTouch(e);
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

        private boolean onTimelineTouch(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    float radius = thumbR();
                    float center = radius + (getWidth() - 2f * radius) * value;
                    if (!timelineDrag.begin(e.getX(), e.getY(), center, getHeight() / 2f, radius)) return false;
                    timelinePointer = e.getPointerId(0);
                    dragOffset = e.getX() - center;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int index = e.findPointerIndex(timelinePointer);
                    if (index < 0) return true;
                    float x = e.getX(index);
                    if (!timelineDrag.move(x, e.getY(index))) return true;
                    if (!dragging) {
                        dragging = true;
                        dragStartValue = value;
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    value = valueAt(x - dragOffset);
                    invalidate();
                    if (listener != null) listener.onSliding(value);
                    return true;
                case MotionEvent.ACTION_UP:
                    finishTimelineDrag(timelinePointer == e.getPointerId(0), e.getX());
                    return true;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_POINTER_DOWN:
                    finishTimelineDrag(false, 0f);
                    return true;
                default:
                    return true;
            }
        }

        private void finishTimelineDrag(boolean commit, float x) {
            timelinePointer = -1;
            timelineDrag.reset();
            if (!dragging) return;
            dragging = false;
            value = commit ? valueAt(x - dragOffset) : dragStartValue;
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            invalidate();
            if (listener != null) {
                if (commit) listener.onSlid(value);
                else listener.onSliding(value);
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
    /** Narrow inset metal lip: each edge catches light according to the direction it faces. */
    static final class RecessedScreen extends android.graphics.drawable.Drawable {
        private static final int TOP_LEFT = 0xFF171719, TOP_RIGHT = 0xFF212123;
        private static final int RIGHT_TOP = 0xFF424143, RIGHT_BOTTOM = 0xFF5A595B;
        private static final int BOTTOM_RIGHT = 0xFF848486, BOTTOM_LEFT = 0xFF696A6C;
        private static final int LEFT_BOTTOM = 0xFF414143, LEFT_TOP = 0xFF242426;

        private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lip = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF outline = new RectF();
        private final RectF inside = new RectF();
        private final RectF arcBox = new RectF();
        private final Path[] edges = new Path[8];
        private final Shader[] finishes = new Shader[8];
        private final float radius, d;
        private final boolean drawFace;
        private float rimRadius, lipRadius;

        RecessedScreen(Context ctx, float radiusDp, boolean drawFace) {
            d = ProTheme.dp(ctx, 1f);
            radius = radiusDp * d;
            this.drawFace = drawFace;
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(.9f * d);
            lip.setStyle(Paint.Style.STROKE);
            lip.setStrokeWidth(.8f * d);
            for (int i = 0; i < edges.length; i++) edges[i] = new Path();
        }

        @Override protected void onBoundsChange(android.graphics.Rect bounds) {
            outline.set(bounds);
            outline.inset(.5f * d, .5f * d);
            inside.set(outline);
            inside.inset(.85f * d, .85f * d);
            if (outline.isEmpty()) return;
            final float l = outline.left, t = outline.top, r = outline.right, b = outline.bottom;
            final float k = Math.min(radius - .5f * d, Math.min(outline.width(), outline.height()) / 2f);
            rimRadius = k;
            lipRadius = Math.max(0f, k - .85f * d);

            side(0, l+k, t, r-k, t, TOP_LEFT, TOP_RIGHT);
            corner(1, r-2*k, t, r, t+2*k, -90, r-k, t, r, t+k, TOP_RIGHT, RIGHT_TOP);
            side(2, r, t+k, r, b-k, RIGHT_TOP, RIGHT_BOTTOM);
            corner(3, r-2*k, b-2*k, r, b, 0, r, b-k, r-k, b, RIGHT_BOTTOM, BOTTOM_RIGHT);
            side(4, r-k, b, l+k, b, BOTTOM_RIGHT, BOTTOM_LEFT);
            corner(5, l, b-2*k, l+2*k, b, 90, l+k, b, l, b-k, BOTTOM_LEFT, LEFT_BOTTOM);
            side(6, l, b-k, l, t+k, LEFT_BOTTOM, LEFT_TOP);
            corner(7, l, t, l+2*k, t+2*k, 180, l, t+k, l+k, t, LEFT_TOP, TOP_LEFT);

            // The upper inner wall casts a short shadow onto the glass or artwork.
            // Fade it out toward the lower edge so it never reads as a second black frame.
            lip.setShader(new LinearGradient(l, t, r, b,
                    new int[]{0xBB08080A, 0x6608080A, 0x0808080A},
                    new float[]{0f, .47f, 1f}, Shader.TileMode.CLAMP));
            if (drawFace) face.setShader(new LinearGradient(0, t, 0, b,
                    0xFF0B0B0C, 0xFF161718, Shader.TileMode.CLAMP));
        }

        private void side(int i, float ax, float ay, float bx, float by, int a, int b) {
            edges[i].reset();
            edges[i].moveTo(ax, ay);
            edges[i].lineTo(bx, by);
            finish(i, ax, ay, bx, by, a, b);
        }

        private void corner(int i, float l, float t, float r, float b, int start,
                            float ax, float ay, float bx, float by, int a, int z) {
            arcBox.set(l, t, r, b);
            edges[i].reset();
            edges[i].addArc(arcBox, start, 90);
            finish(i, ax, ay, bx, by, a, z);
        }

        private void finish(int i, float ax, float ay, float bx, float by, int a, int b) {
            finishes[i] = ax == bx && ay == by ? null
                    : new LinearGradient(ax, ay, bx, by, a, b, Shader.TileMode.CLAMP);
        }

        @Override public void draw(Canvas canvas) {
            if (outline.isEmpty()) return;
            if (drawFace) canvas.drawRoundRect(outline, rimRadius, rimRadius, face);
            if (!inside.isEmpty()) canvas.drawRoundRect(inside, lipRadius, lipRadius, lip);
            for (int i = 0; i < edges.length; i++) {
                if (finishes[i] == null) continue;
                edge.setShader(finishes[i]);
                canvas.drawPath(edges[i], edge);
            }
            edge.setShader(null);
        }

        @Override public void setAlpha(int alpha) {
            face.setAlpha(alpha);
            edge.setAlpha(alpha);
            lip.setAlpha(alpha);
            invalidateSelf();
        }

        @Override public void setColorFilter(android.graphics.ColorFilter filter) {
            face.setColorFilter(filter);
            edge.setColorFilter(filter);
            lip.setColorFilter(filter);
            invalidateSelf();
        }

        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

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
        private boolean recessedScreen;

        ArtView(Context ctx, float radiusDp) {
            super(ctx);
            this.radiusDp = radiusDp;
            d = ProTheme.dp(ctx, 1f);
            well = new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, radiusDp, accent);
            setBackground(well);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        /** 2026-12-12: the cover shown, for the full-panel cover view. */
        Bitmap bitmap() { return bmp; }

        void useRecessedScreen() {
            recessedScreen = true;
            setBackground(null);
            // Draw the lip over the art, without making the artwork smaller.
            setForeground(new RecessedScreen(getContext(), radiusDp, false));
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
            float inset = recessedScreen ? 0f : 5 * d;
            box.set(inset, inset, getWidth() - inset, getHeight() - inset);
            if (box.isEmpty()) return;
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
            // Keep a small dark display behind the idle note, instead of glowing on bare metal.
            if (recessedScreen) {
                halo.setShader(null);
                halo.setColor(0xFF101112);
                c.drawRoundRect(box, rad, rad, halo);
            }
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
    /** 2026-12-13: clear space on each side of a player button, so neighbours have a sliver between them. */
    // 2026-12-13: "A little less." Old: static final float BUTTON_GAP_DP = 1f;
    /** 2026-12-13: extra halo on lit player buttons and the chosen tab ("A tiny bit more glow."). */
    // 2026-12-13: "A touch more." Old: static final float HALO_BOOST = 0.35f;
    static final float HALO_BOOST = 0.6f;
    // 2026-12-13: unlit player buttons keep a faint halo (owner, after a side-by-side: "The faint glow is
    // nice." then "Yes."). 0 = no glow at rest, as in beta.29.
    // static final float REST_GLOW = 0.35f;
    static final float REST_GLOW = 0.45f;  // 2026-12-13: "A little more glow."

    static final float BUTTON_GAP_DP = 0.6f;

    /**
     * 2026-12-13: a lit or pressed button is drawn after its neighbours (higher Z, no shadow), so
     * its halo shows on every side instead of being covered by the button to its right.
     */
    static void raiseIfLit(View v, boolean lit) {
        v.setOutlineProvider(null);
        v.setTranslationZ(lit ? 1f : 0f);
    }

    private static final Paint GLOW_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static void drawIconHalo(Canvas c, float cx, float cy, float size, int color) {
        // Hardware display lists can hold on to bitmap draws after onDraw returns. A gradient
        // keeps each icon's halo independent of later draws for other buttons.
        float radius = size * 0.78f;
        GLOW_PAINT.setShader(new RadialGradient(cx, cy, radius,
                ProTheme.alpha(color, 94), ProTheme.alpha(color, 0), Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, radius, GLOW_PAINT);
        GLOW_PAINT.setShader(null);
    }

    static final class IconButton extends View {
        private final float d;
        // 2026-12-08: not final, so boxed() can swap in the square glowing face. Old:
        // private final MetalPanelDrawable bg;
        private MetalPanelDrawable bg;
        /** 2026-12-08: square glowing buttons from the owner's player mockups. */
        private boolean box;
        private int boxWdp, boxHdp;
        private boolean accentIcon;
        private float restGlow;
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
            // 2026-12-13: "A tiny bit more glow."
            bg.haloBoost(HALO_BOOST);
            // 2026-12-13: faint halo at rest.
            restGlow = REST_GLOW;
            bg.haloOnly(true).glow(restGlow);
            setBackground(bg);
            setContentDescription(description);
            setClickable(true);
            setFocusable(true);
        }

        /**
         * 2026-12-08: rounded-square face with an accent icon and a soft accent rim at rest, as in
         * the owner's player mockups. {@code wDp} is only the size it asks for; a weighted row may
         * stretch it.
         */
        IconButton boxed(int wDp, int hDp) {
            box = true;
            boxWdp = wDp;
            boxHdp = hDp;
            accentIcon = true;
            // 2026-12-13: no rim or halo unless lit ("When not selected don't put any halo around
            // buttons."). Old: restGlow = 0.4f;
            // restGlow = 0f;
            restGlow = REST_GLOW;  // 2026-12-13: faint halo at rest
            bg = new MetalPanelDrawable(getContext(), MetalPanelDrawable.RAISED, 9, accent, 3);
            // 2026-12-13: "A tiny bit more glow."
            bg.haloBoost(HALO_BOOST);
            bg.haloOnly(true);
            // 2026-12-13: a sliver of space between buttons ("A sliver of space in between please."). Old:
            // if (flush) bg.flush();
            if (flush) bg.inset(BUTTON_GAP_DP);
            bg.glow(restGlow);
            setBackground(bg);
            return this;
        }

        // 2026-12-11: no clear space around the face, so buttons in a row touch.
        private boolean flush;

        IconButton flush() {
            flush = true;
            // 2026-12-13: a sliver of space between buttons ("A sliver of space in between please."). Old:
            // bg.flush();
            bg.inset(BUTTON_GAP_DP);
            return this;
        }

        /** 2026-12-08: accent icon and a soft rim at rest on a round button (the speaker button). */
        IconButton accentRest() {
            accentIcon = true;
            // 2026-12-13: no rim at rest. Old: restGlow = 0.4f;
            // restGlow = 0f;
            restGlow = REST_GLOW;  // 2026-12-13: faint halo at rest
            bg.haloOnly(true).glow(restGlow);
            return this;
        }

        void setIcon(String name, String description) {
            if (!name.equals(icon)) { icon = name; invalidate(); }
            setContentDescription(description);
        }

        /** Lit = accent icon and a glowing rim (the active mode or the playing state). */
        void setLit(boolean on) {
            if (lit == on) return;
            lit = on;
            // 2026-12-08: boxed buttons keep a soft rim when off. Old: bg.glow(on ? 0.85f : 0f);
            // 2026-12-13: lit shows a soft halo with no accent line.
            // bg.haloOnly(on || isPressed());
            bg.haloOnly(true);  // 2026-12-13: halo lit or at rest, never the accent line
            bg.glow(on ? 0.95f : restGlow);
            // 2026-12-13: a lit button draws above its neighbours, so the next button does not
            // cover the right side of its halo ("Why is the right side of the play pause button dark?").
            raiseIfLit(this, on || isPressed());
            // invalidate();
            ProWidgets.invalidateHalo(this);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            ProWidgets.unclipParents(this);
        }

        void setAccent(int c) {
            if (accent == c) return;
            accent = c;
            bg.setAccent(c);
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            // 2026-12-08: boxed buttons are wider than tall. Old:
            // int px = Math.round(sizeDp * d);
            // setMeasuredDimension(resolveSize(px, wSpec), resolveSize(px, hSpec));
            if (box) {
                setMeasuredDimension(resolveSize(Math.round(boxWdp * d), wSpec), resolveSize(Math.round(boxHdp * d), hSpec));
                return;
            }
            int px = Math.round(sizeDp * d);
            setMeasuredDimension(resolveSize(px, wSpec), resolveSize(px, hSpec));
        }

        @Override
        protected void onDraw(Canvas c) {
            // 2026-12-08: accent icons on the mockup-style buttons, brighter when lit. Old:
            // int col = lit ? ProTheme.lighten(accent, 0.2f) : (isEnabled() ? color : ProTheme.TEXT_MUTED);
            int col;
            if (!isEnabled()) col = ProTheme.TEXT_MUTED;
            else if (lit) col = ProTheme.lighten(accent, accentIcon ? 0.4f : 0.2f);
            else col = accentIcon ? accent : color;
            // 2026-12-13: icon halo only while lit or pressed. Old:
            // if (accentIcon && isEnabled()) drawIconHalo(c, getWidth() / 2f, getHeight() / 2f, iconDp * d, col);
            // Stacked transport artwork and a compact label use the same metal face.
            float iconY = getHeight() / 2f;
            float iconSize = iconDp * d;
            if (label != null && !label.isEmpty()) {
                if (labelPaint == null) {
                    labelPaint = new TextPaint(ProTheme.textPaint(getContext(), 12f,
                            ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0f));
                    labelPaint.setTextAlign(Paint.Align.CENTER);
                }
                labelPaint.setTextSize(android.util.TypedValue.applyDimension(
                        android.util.TypedValue.COMPLEX_UNIT_SP, 12f, getResources().getDisplayMetrics()));
                labelPaint.setColor(isEnabled() ? ProTheme.TEXT : ProTheme.TEXT_MUTED);
                if (transportLabel) {
                    // Every transport button shares the same icon slot and caption baseline.
                    // Narrow buttons may condense the text horizontally without moving either.
                    labelPaint.setTextScaleX(1f);
                    Paint.FontMetrics fm = labelPaint.getFontMetrics();
                    float labelHeight = fm.descent - fm.ascent;
                    // Lay out the caption as before; the taller face adds room below it.
                    float contentHeight = Math.min(getHeight(), ProTheme.dpi(getContext(), TRANSPORT_CONTENT_HEIGHT_DP));
                    float labelScale = Math.min(1f, contentHeight * .30f / Math.max(1f, labelHeight));
                    labelPaint.setTextSize(labelPaint.getTextSize() * labelScale);
                    fm = labelPaint.getFontMetrics();
                    labelHeight = fm.descent - fm.ascent;
                    float gap = 2f * d;
                    float slot = Math.min(30f * d, Math.max(1f, contentHeight - labelHeight - gap - 6f * d));
                    float top = (contentHeight - slot - gap - labelHeight) / 2f;
                    // The visible glyph sits inside its slot. Bring it nearer the caption.
                    iconY = top + slot / 2f + 2f * d;
                    iconSize = Math.min(iconSize, slot);
                    float width = labelPaint.measureText(label);
                    labelPaint.setTextScaleX(Math.min(1f, Math.max(1f, getWidth() - 8f*d) / Math.max(1f, width)));
                    c.drawText(label, getWidth() / 2f, top + slot + gap - fm.ascent, labelPaint);
                    labelPaint.setTextScaleX(1f);
                } else {
                    float maxWidth = Math.max(1f, getWidth() - 8*d);
                    float width = labelPaint.measureText(label);
                    Paint.FontMetrics lm = labelPaint.getFontMetrics();
                    float labelHeight = lm.descent - lm.ascent;
                    float scale = Math.min(1f, Math.min(maxWidth / Math.max(1f, width),
                            (getHeight() * 0.38f) / Math.max(1f, labelHeight)));
                    labelPaint.setTextSize(labelPaint.getTextSize() * scale);
                    lm = labelPaint.getFontMetrics();
                    labelHeight = lm.descent - lm.ascent;
                    float gap = 1.5f * d;
                    iconSize = Math.min(iconSize, Math.max(1f, getHeight() - labelHeight - gap - 6*d));
                    float top = (getHeight() - iconSize - gap - labelHeight) / 2f;
                    iconY = top + iconSize / 2f;
                    c.drawText(label, getWidth()/2f, top + iconSize + gap - lm.ascent, labelPaint);
                }
            }
            // 2026-12-14: a short text in place of the icon (podcast -15s / +30s / speed on Now Playing).
            if (glyph != null) {
                if (glyphPaint == null) {
                    glyphPaint = new android.text.TextPaint(ProTheme.textPaint(getContext(), 15f, col, ProTheme.FACE_MEDIUM, 0f));
                    glyphPaint.setFakeBoldText(true);
                    glyphPaint.setTextAlign(Paint.Align.CENTER);
                }
                glyphPaint.setColor(col);
                float gs = label == null ? ProTheme.dp(getContext(), 15f)
                        : Math.min(ProTheme.dp(getContext(), 15f), iconSize);
                glyphPaint.setTextSize(gs);
                float maxW = getWidth() - 8 * d;
                float w = glyphPaint.measureText(glyph);
                if (w > maxW && w > 0) glyphPaint.setTextSize(gs * maxW / w);
                Paint.FontMetrics fm = glyphPaint.getFontMetrics();
                c.drawText(glyph, getWidth() / 2f, iconY - (fm.ascent + fm.descent) / 2f, glyphPaint);
                return;
            }
            if (accentIcon && isEnabled() && (lit || isPressed())) drawIconHalo(c, getWidth() / 2f, iconY, iconSize, col);
            ProIcons.draw(c, icon, getWidth() / 2f, iconY, iconSize, col);
        }

        private String label;
        private TextPaint labelPaint;
        private boolean transportLabel;

        void setTransportLabel(String text) {
            transportLabel = true;
            setLabel(text);
        }

        /** Optional caption beneath the icon or multiplier, without adding a second view. */
        void setLabel(String text) {
            if (text == null ? label == null : text.equals(label)) return;
            label = text;
            invalidate();
        }

        private String glyph;
        private android.text.TextPaint glyphPaint;

        /** 2026-12-14: show this text instead of the icon; null goes back to the icon. */
        void setGlyph(String text) {
            if (text == null ? glyph == null : text.equals(glyph)) return;
            glyph = text;
            invalidate();
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            // Old: bg.glow(isPressed() ? 0.6f : (lit ? 0.85f : 0f));
            // bg.haloOnly(isPressed() || lit);
            bg.haloOnly(true);  // 2026-12-13
            bg.glow(isPressed() ? 1f : (lit ? 0.95f : restGlow));
            raiseIfLit(this, isPressed() || lit);  // 2026-12-13
            ProWidgets.invalidateHalo(this);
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
        private boolean compact;
        private boolean lit;
        private int accent = EqStore.DEFAULT_UI_ACCENT;

        ToolButton(Context ctx, String icon, String label) {
            super(ctx);
            this.icon = icon;
            // 2026-12-08: plain-case labels as in the mockups ("Add", "Remove"). Old:
            // this.label = label.toUpperCase(Locale.getDefault());
            this.label = label;
            d = ProTheme.dp(ctx, 1f);
            // Old: bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 10, accent, 2);
            bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 9, accent, 3);
            // 2026-12-13: "A tiny bit more glow."
            bg.haloBoost(HALO_BOOST);
            bg.haloOnly(true);  // 2026-12-13: faint halo at rest
            bg.glow(REST);
            setBackground(bg);
            // 2026-12-08: owner's beta2 test: "The little scrolling menu displays at the bottom are too
            // small to read." Labels go from 10sp spaced caps to 14sp. Old:
            // txt = new TextPaint(ProTheme.textPaint(ctx, 10f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0.12f));
            txt = new TextPaint(ProTheme.textPaint(ctx, 14f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0.01f));
            txt.setFakeBoldText(true);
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

        // 2026-12-13: no rim at rest ("When not selected don't put any halo around buttons."). Old:
        // private static final float REST = 0.4f;
        // private static final float REST = 0f;
        private static final float REST = REST_GLOW;  // 2026-12-13: faint halo at rest

        /** 2026-12-11: no clear space around the face, so tool buttons in a row touch. */
        ToolButton flush() {
            // 2026-12-13: a sliver of space between buttons ("A sliver of space in between please."). Old:
            // bg.flush();
            bg.inset(BUTTON_GAP_DP);
            return this;
        }

        void setLit(boolean on) {
            if (lit == on) return;
            lit = on;
            // Old: bg.glow(on ? 0.8f : 0f);
            // 2026-12-13: lit shows a soft halo with no accent line.
            // bg.haloOnly(on || isPressed());
            bg.haloOnly(true);  // 2026-12-13
            bg.glow(on ? 0.95f : REST);
            raiseIfLit(this, on || isPressed());  // 2026-12-13, as IconButton
            // invalidate();
            ProWidgets.invalidateHalo(this);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            ProWidgets.unclipParents(this);
        }

        void setCompact(boolean compact) {
            if (this.compact == compact) return;
            this.compact = compact;
            requestLayout();
        }

        // 2026-12-11: buttons in one row share a label size.
        private java.util.List<ToolButton> row;

        void setRow(java.util.List<ToolButton> buttons) { row = buttons; }

        private float labelScale() {
            if (iconOnly) return 1f;
            float maxW = getWidth() - 6 * d;
            float w = txt.measureText(label);
            return w > maxW && w > 0 ? Math.max(0.8f, maxW / w) : 1f;
        }

        // 2026-12-11: icon-only variant (the playlist's Search button shows just the magnifier).
        // The label stays as the spoken description.
        private boolean iconOnly;

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            invalidate();
        }

        void setIconOnly(boolean on) {
            if (iconOnly == on) return;
            iconOnly = on;
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            // Old: resolveSize(Math.round(54 * d), hSpec)
            setMeasuredDimension(MeasureSpec.getSize(wSpec), resolveSize(Math.round((compact ? 44 : 56) * d), hSpec));
        }

        @Override
        protected void onDraw(Canvas c) {
            // 2026-12-08: big accent icon over a large white label, as in the mockups. Old:
            // int col = lit ? ProTheme.lighten(accent, 0.25f) : ProTheme.TEXT;
            // float cx = getWidth() / 2f;
            // ProIcons.draw(c, icon, cx, getHeight() * 0.38f, 20 * d, lit ? accent : ProTheme.TEXT_DIM);
            // txt.setColor(col);
            // float size = txt.getTextSize();
            // float maxW = getWidth() - 8 * d;
            // if (txt.measureText(label) > maxW) txt.setTextSize(size * maxW / txt.measureText(label));
            // c.drawText(label, cx, getHeight() * 0.80f, txt);
            // txt.setTextSize(size);
            int ic = lit ? ProTheme.lighten(accent, 0.35f) : accent;
            // 2026-12-12: a disabled button (playlist editor, nothing selected) shows a dim icon.
            if (!isEnabled()) ic = ProTheme.TEXT_DIM;
            float cx = getWidth() / 2f, cy = getHeight() * 0.35f, is = (compact ? 19 : 25) * d;
            if (iconOnly) {
                cy = getHeight() / 2f;
                is = (compact ? 24 : 30) * d;
                // 2026-12-13: icon halo only while lit or pressed. Old: drawIconHalo(c, cx, cy, is, ic);
                if (lit || isPressed()) drawIconHalo(c, cx, cy, is, ic);
                ProIcons.draw(c, icon, cx, cy, is, ic);
                return;
            }
            // 2026-12-13: icon halo only while lit or pressed. Old: drawIconHalo(c, cx, cy, is, ic);
            if (lit || isPressed()) drawIconHalo(c, cx, cy, is, ic);
            if ("add".equals(icon)) {
                // a plain plus: the minus bar drawn twice
                c.save();
                c.rotate(90, cx, cy);
                ProIcons.draw(c, "remove", cx, cy, is, ic);
                c.restore();
                ProIcons.draw(c, "remove", cx, cy, is, ic);
            } else {
                ProIcons.draw(c, icon, cx, cy, is, ic);
            }
            txt.setColor(lit ? ProTheme.lighten(accent, 0.45f) : ProTheme.TEXT);
            float size = txt.getTextSize();
            float maxW = getWidth() - 6 * d;
            // Shrink only as far as 80% on a very narrow button, so the label stays readable.
            // if (txt.measureText(label) > maxW) txt.setTextSize(Math.max(size * 0.8f, size * maxW / txt.measureText(label)));
            // 2026-12-11: every button in one row uses the same label size, the smallest any of them needs.
            float scale = labelScale();
            if (row != null) for (ToolButton b : row) if (b != this && b.getWidth() > 0) scale = Math.min(scale, b.labelScale());
            txt.setTextSize(size * scale);
            c.drawText(fit(label, txt, maxW), cx, getHeight() * 0.84f, txt);
            txt.setTextSize(size);
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            // Old: bg.glow(isPressed() ? 0.6f : (lit ? 0.8f : 0f));
            // bg.haloOnly(isPressed() || lit);
            bg.haloOnly(true);  // 2026-12-13
            bg.glow(isPressed() ? 1f : (lit ? 0.95f : REST));
            raiseIfLit(this, isPressed() || lit);  // 2026-12-13
            ProWidgets.invalidateHalo(this);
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
        /** 2026-12-13: the sub-tab id shown at each position. */
        private final int[] ids;
        private final MetalPanelDrawable[] boxes = new MetalPanelDrawable[8];
        // 2026-12-12: the chosen tab's halo is drawn over its neighbors with a little margin round the
        // row so it is not cut off ("The selection glow thing is hidden under the edge of the button.
        // Maybe they need a little margin.").
        private static final float GLOW_PAD_DP = 5f;
        private static final float BUTTON_FACE_HEIGHT_DP = 51f;
        private final float pad;
        private final MetalPanelDrawable selBox;

        SubTabBar(Context ctx, String[] labels, String[] icons, int[] ids) {
            super(ctx);
            this.ids = ids;
            this.labels = labels;
            this.icons = icons;
            d = ProTheme.dp(ctx, 1f);
            well = new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 12, accent);
            // 2026-12-08: separate boxed tabs as in the mockups, so no shared well behind them. Old:
            // setBackground(well);
            // txt = ProTheme.textPaint(ctx, 11f, ProTheme.TEXT_DIM, ProTheme.FACE_MEDIUM, 0.1f);
            txt = ProTheme.textPaint(ctx, 15f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0f);
            txt.setFakeBoldText(true);
            for (int i = 0; i < labels.length; i++) {
                // 2026-12-11: the tab boxes touch ("No space. Just stick rows of buttons together."). Old:
                // boxes[i] = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 8, accent, 3);
                boxes[i] = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 8, accent, 0);
                boxes[i].setCallback(this);
            }
            pad = GLOW_PAD_DP * d;
            selBox = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 8, accent, GLOW_PAD_DP);
            // 2026-12-13: "A tiny bit more glow."
            selBox.haloDp(4f).haloBoost(0.20f);
            // 2026-12-13: the chosen tab has only a halo, no lit fill and no line around it ("Instead of an
            // illuminated button with a line around it, could the active button just have a halo effect?").
            selBox.haloOnly(true);
            selBox.setCallback(this);
            txt.setTextAlign(Paint.Align.CENTER);
            line.setStrokeCap(Paint.Cap.ROUND);
            setClickable(true);
            setFocusable(true);
        }

        void setListener(Listener l) { listener = l; }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            // 2026-12-13: the chosen tab's soft halo may reach past the bar's edge.
            ProWidgets.unclipParents(this);
        }

        /** Takes a sub-tab id; an id not on the bar leaves the selection as it is. */
        void setSelected(int id) {
            for (int i = 0; i < ids.length; i++) {
                if (ids[i] == id) { if (selected != i) { selected = i; invalidate(); } return; }
            }
        }

        void setAccent(int c) {
            if (accent == c) return;
            accent = c;
            well.setAccent(c);
            for (MetalPanelDrawable b : boxes) if (b != null) b.setAccent(c);
            selBox.setAccent(c);
            invalidate();
        }

        @Override
        protected boolean verifyDrawable(android.graphics.drawable.Drawable who) {
            for (MetalPanelDrawable b : boxes) if (b == who) return true;
            if (who == selBox) return true;
            return super.verifyDrawable(who);
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            // Old: resolveSize(Math.round(54 * d), hSpec)
            // setMeasuredDimension(MeasureSpec.getSize(wSpec), resolveSize(Math.round(56 * d), hSpec));
            // Keep the full row, including padding, as the tap target.
            setMeasuredDimension(MeasureSpec.getSize(wSpec),
                    resolveSize(Math.round(BUTTON_FACE_HEIGHT_DP * d + 2 * pad), hSpec));
        }

        @Override
        protected void onDraw(Canvas c) {
            drawBoxed(c);
        }

        /**
         * 2026-12-08: one raised metal box per tab with the icon over a large label; the chosen tab
         * is filled with the accent and glows (owner's player mockups).
         */
        private void drawBoxed(Canvas c) {
            int n = labels.length;
            // float w = getWidth() / (float) n;
            // 2026-12-12: boxes still touch; the margin is only round the outside of the row.
            float w = (getWidth() - 2 * pad) / (float) n;
            float top = pad, bottom = getHeight() - pad, h = bottom - top;
            float base = txt.getTextSize();
            float fit = 1f;
            for (String s : labels) fit = Math.min(fit, (w - 8 * d) / Math.max(1f, txt.measureText(s)));
            float textHeight = txt.getFontMetrics().descent - txt.getFontMetrics().ascent;
            float heightFit = Math.max(1f, h - 26f * d) / Math.max(1f, textHeight);
            txt.setTextSize(base * Math.min(heightFit, Math.max(0.72f, Math.min(1f, fit))));
            Paint.FontMetrics fm = txt.getFontMetrics();
            // Hold the caption above the bottom edge and put the glyph just above it.
            float labelBaseline = bottom - 8f * d - fm.descent;
            float iconBottom = labelBaseline + fm.ascent - 1.5f * d;
            float iconSize = Math.min(20f * d, Math.max(1f, iconBottom - top - 2f * d));
            float iconCenter = iconBottom - iconSize / 2f;
            // 2026-12-12: the chosen tab is drawn last so its halo lies over its neighbors.
            // for (int i = 0; i < n; i++) {
            for (int k = 0; k <= n; k++) {
                int i = k < n ? k : selected;
                if (i < 0 || i >= n || (k < n && i == selected)) continue;
                boolean on = i == selected;
                // float left = w * i, right = w * (i + 1);
                float left = pad + w * i, right = pad + w * (i + 1);
                float cx = (left + right) / 2f;
                // MetalPanelDrawable b = boxes[i];
                // b.glow(on ? 1f : 0.18f);
                // b.setBounds(Math.round(left), 0, Math.round(right), getHeight());
                MetalPanelDrawable b = on ? selBox : boxes[i];
                // 2026-12-13: tabs that are not chosen have no glow. Old: b.glow(on ? 1f : 0.18f);
                // b.glow(on ? 1f : 0f);
                // 2026-12-13: tabs not chosen keep a faint halo ("All buttons?").
                if (!on) b.haloOnly(true);
                b.glow(on ? .65f : 0f);
                if (on) b.setBounds(Math.round(left - pad), 0, Math.round(right + pad), getHeight());
                else b.setBounds(Math.round(left), Math.round(top), Math.round(right), Math.round(bottom));
                int faceSave = c.save();
                c.clipRect(Math.round(left), 0, Math.round(right), getHeight());
                b.draw(c);
                c.restoreToCount(faceSave);
                // 2026-12-13: no lit accent fill on the chosen tab; the halo alone marks it. Old:
                // if (on) {
                //     // r.set(left + 4 * d, 4 * d, right - 4 * d, getHeight() - 4 * d);
                //     r.set(left + 4 * d, top + 4 * d, right - 4 * d, bottom - 4 * d);
                //     sel.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                //             new int[]{ProTheme.alpha(ProTheme.lighten(accent, 0.15f), 170), ProTheme.alpha(accent, 120),
                //                     ProTheme.alpha(ProTheme.darken(accent, 0.3f), 150)},
                //             new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                //     c.drawRoundRect(r, 7 * d, 7 * d, sel);
                //     sel.setShader(null);
                // }
                int ic = on ? ProTheme.lighten(accent, 0.55f) : ProTheme.TEXT;
                // if (on) drawIconHalo(c, cx, getHeight() * 0.35f, 21 * d, accent);
                // ProIcons.draw(c, icons[i], cx, getHeight() * 0.35f, 21 * d, ic);
                // c.drawText(labels[i], cx, getHeight() * 0.81f, txt);
                if (on) drawIconHalo(c, cx, iconCenter, iconSize, accent);
                ProIcons.draw(c, icons[i], cx, iconCenter, iconSize, ic);
                txt.setColor(on ? ProTheme.lighten(accent, 0.6f) : ProTheme.TEXT);
                c.drawText(labels[i], cx, labelBaseline, txt);
            }
            txt.setTextSize(base);
        }

        /** The earlier single-well tab strip, kept for reference (2026-12-08). */
        @SuppressWarnings("unused")
        private void drawWell(Canvas c) {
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
                // int i = Math.max(0, Math.min(labels.length - 1, (int) (e.getX() / (getWidth() / (float) labels.length))));
                int i = Math.max(0, Math.min(labels.length - 1,
                        (int) ((e.getX() - pad) / ((getWidth() - 2 * pad) / (float) labels.length))));
                // if (i != selected) {
                //     UiStyle.hapticTick(this, getContext());
                //     selected = i;
                //     invalidate();
                //     if (listener != null) listener.onSubTab(ids[i]);
                // }
                // 2026-12-14: a tap on the lit mode is passed on too, so it can leave Now Playing.
                UiStyle.hapticTick(this, getContext());
                if (i != selected) { selected = i; invalidate(); }
                if (listener != null) listener.onSubTab(ids[i]);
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

        /** 2026-12-08: columns whose left edge gets a grid line (mockup tables). */
        int[] grid = new int[0];
        PlaylistColumnLayout playlist;
        Columns resizable() { return resizable(new PlaylistColumnLayout()); }
        Columns resizable(PlaylistColumnLayout widths) { playlist = widths; return this; }
        float padding(float d) { return (playlist != null ? 4 : 10) * d; }

        void moveDivider(int divider, float position, float width, float d) {
            if (playlist == null) return;
            float pad = padding(d);
            playlist.moveDivider(divider, (position - pad) / d, Math.max(0, (width - 2f * pad) / d));
        }

        Columns(float[] fixedDp, float[] weight) {
            this.fixedDp = fixedDp;
            this.weight = weight;
        }

        Columns grid(int... at) { grid = at; return this; }

        /** Left edges and widths in px for a row {@code width} wide with {@code pad} each side. */
        float[][] layout(float width, float pad, float d) {
            if (playlist != null) {
                float[] w = playlist.widths(Math.max(0, (width - 2f * pad) / d));
                float[] x = new float[w.length];
                float at = pad;
                for (int i = 0; i < w.length; i++) { x[i] = at; w[i] *= d; at += w[i]; }
                return new float[][]{x, w};
            }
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

    private static final Paint GRID = new Paint();

    /** 2026-12-08: thin vertical grid lines between columns, as in the mockup tables. */
    static void drawGrid(Canvas c, Columns cols, float[][] l, float top, float bottom, float d) {
        GRID.setColor(0x2EFFFFFF);
        GRID.setStrokeWidth(Math.max(1f, d * 0.9f));
        for (int g : cols.grid) {
            if (g <= 0 || g >= l[0].length) continue;
            float x = l[0][g] - 3 * d;
            c.drawLine(x, top, x, bottom, GRID);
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
        private int dragColumn = -1;
        private float fingerOffset;
        private boolean dividerMoved;
        private final int touchSlop;
        private Runnable resizeListener;
        void setResizeListener(Runnable listener) { resizeListener = listener; }
        /** 2026-12-11: called when a moved divider is let go, so the page can save the widths. */
        private Runnable resizeDoneListener;
        void setResizeDoneListener(Runnable listener) { resizeDoneListener = listener; }

        TableHeader(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            touchSlop = android.view.ViewConfiguration.get(ctx).getScaledTouchSlop();
            // 2026-12-08: large white header words as in the mockups. Old:
            // txt = new TextPaint(ProTheme.textPaint(ctx, 10.5f, ProTheme.TEXT_DIM, ProTheme.FACE_MEDIUM, 0.14f));
            txt = new TextPaint(ProTheme.textPaint(ctx, 15f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0f));
            txt.setFakeBoldText(true);
            rule.setStrokeWidth(d);
            setClickable(true);
        }

        private final Paint hbg = new Paint();

        void set(Columns c, String[] titles, boolean[] sortable) {
            if (this.cols != c) finishResize();
            this.cols = c;
            this.titles = titles;
            this.sortable = sortable;
            requestLayout();
            invalidate();
        }

        void setSort(int col, boolean descending) { sortCol = col; desc = descending; invalidate(); }

        /** 2026-12-13: header words and height follow the playlist text size (1 = usual size). */
        private float scale = 1f;

        void setScale(float k) {
            if (!(k > 0f) || k == scale) return;
            scale = k;
            txt.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
                    15f * k, getResources().getDisplayMetrics()));
            requestLayout();
            invalidate();
        }

        void setAccent(int c) { accent = c; invalidate(); }

        void setListener(Listener l) { listener = l; }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            // Old: Math.round(30 * d)
            // setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round((cols != null && cols.playlist != null ? 40 : 31) * d));
            // 2026-12-13: the playlist header shrinks with the playlist text size.
            setMeasuredDimension(MeasureSpec.getSize(wSpec),
                    Math.round((cols != null && cols.playlist != null ? 40 * scale : 31) * d));
        }

        @Override
        protected void onDraw(Canvas c) {
            if (cols == null) return;
            float[][] l = cols.layout(getWidth(), cols.padding(d), d);
            // 2026-12-08: dark steel header strip with grid lines (mockups).
            hbg.setShader(new LinearGradient(0, 0, 0, getHeight(), 0xFF2C2A28, 0xFF121110, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, getWidth(), getHeight(), hbg);
            drawGrid(c, cols, l, 0, getHeight(), d);
            float base = getHeight() / 2f + txt.getTextSize() * 0.36f;
            for (int i = 0; i < titles.length; i++) {
                if (titles[i] == null || titles[i].isEmpty()) continue;
                boolean on = i == sortCol;
                // Old: txt.setColor(on ? ProTheme.lighten(accent, 0.2f) : ProTheme.TEXT_DIM);
                txt.setColor(on ? ProTheme.lighten(accent, 0.3f) : ProTheme.TEXT);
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
            if (cols.playlist != null) {
                rule.setShader(null);
                rule.setStrokeWidth(1.6f * d);
                for (int g : cols.grid) {
                    rule.setColor(ProTheme.alpha(accent, g == dragColumn ? 255 : 180));
                    float lx = l[0][g] - 3 * d;
                    for (int offset : new int[]{-2, 2})
                        c.drawLine(lx + offset * d, getHeight() / 2f - 9 * d,
                                lx + offset * d, getHeight() / 2f + 9 * d, rule);
                }
                rule.setStrokeWidth(d);
            }
            rule.setShader(new LinearGradient(0, 0, getWidth(), 0,
                    new int[]{0x00FFFFFF, ProTheme.alpha(accent, 120), 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            c.drawLine(0, getHeight() - d, getWidth(), getHeight() - d, rule);
        }

        boolean canResizeAt(float x) { return resizeDividerAt(x) >= 0; }

        private int resizeDividerAt(float x) {
            if (cols == null || cols.playlist == null || getWidth() <= 0) return -1;
            float[][] layout = cols.layout(getWidth(), cols.padding(d), d);
            float nearest = 22 * d;
            int match = -1;
            for (int g : cols.grid) {
                float distance = Math.abs(x - (layout[0][g] - 3 * d));
                if (distance < nearest) { nearest = distance; match = g; }
            }
            return match;
        }

        boolean beginResize(float x) {
            dragColumn = resizeDividerAt(x);
            dividerMoved = false;
            downX = x;
            if (dragColumn < 0) return false;
            float[][] layout = cols.layout(getWidth(), cols.padding(d), d);
            fingerOffset = x - layout[0][dragColumn];
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            invalidate();
            return true;
        }

        void resizeTo(float x) {
            if (dragColumn < 0 || getWidth() <= 0) return;
            dividerMoved |= Math.abs(x - downX) > touchSlop;
            if (!dividerMoved) return;
            cols.moveDivider(dragColumn, x - fingerOffset, getWidth(), d);
            invalidate();
            if (resizeListener != null) resizeListener.run();
        }

        void finishResize() {
            if (dragColumn < 0) return;
            dragColumn = -1;
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            invalidate();
            if (dividerMoved && resizeDoneListener != null) resizeDoneListener.run();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                beginResize(e.getX());
                return true;
            }
            if (dragColumn >= 0) {
                if (action == MotionEvent.ACTION_MOVE) {
                    resizeTo(e.getX());
                    return true;
                }
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    if (action == MotionEvent.ACTION_UP) resizeTo(e.getX());
                    finishResize();
                    if (dividerMoved || action == MotionEvent.ACTION_CANCEL) return true;
                }
            }
            if (e.getActionMasked() == MotionEvent.ACTION_UP && cols != null) {
                float[][] l = cols.layout(getWidth(), cols.padding(d), d);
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
        /** Column that shows an icon instead of text, or -1. */
        int markCol = -1;
        int mark;           // 0 none, 2 star off, 3 star on, 4 folder icon
        int logoCol = -1;
        Bitmap logo;  // 2026-12-14: station logo, or null (nothing drawn)
        boolean playing;
        boolean selected;
        int titleCol = 1;
        int[] align;        // 0 left, 1 right
        /**
         * 2026-12-13: how far (px) the title column's text is slid left, so a long name can be read
         * to its end (Folders view sideways drag). 0 shows the usual ellipsized text.
         */
        float titleShift;
        /** 2026-12-08: second line under a cell (radio: genre under location), or null. */
        final String[] sub = new String[6];
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private final TextPaint txt;
        private final TextPaint dim;
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rule = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        TableRow(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            // 2026-12-08: larger, bolder text as in the mockups. Old:
            // txt = new TextPaint(ProTheme.textPaint(ctx, 14f, ProTheme.TEXT, ProTheme.FACE, 0.01f));
            // dim = new TextPaint(ProTheme.textPaint(ctx, 13f, ProTheme.TEXT_DIM, ProTheme.FACE, 0.01f));
            // rule.setColor(0x14FFFFFF);
            txt = new TextPaint(ProTheme.textPaint(ctx, 16f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0f));
            txt.setFakeBoldText(true);
            dim = new TextPaint(ProTheme.textPaint(ctx, 15.5f, ProTheme.TEXT, ProTheme.FACE, 0f));
            small = new TextPaint(ProTheme.textPaint(ctx, 13f, ProTheme.TEXT, ProTheme.FACE, 0f));
            rule.setColor(0x2EFFFFFF);
            rule.setStrokeWidth(d);
        }

        // 2026-12-11: replaced by setTextSizes (playlist text size can be pinched or picked). Old:
        // void setCompactText(boolean compact) {
        //     android.util.DisplayMetrics metrics = getResources().getDisplayMetrics();
        //     txt.setTextSize(android.util.TypedValue.applyDimension(
        //             android.util.TypedValue.COMPLEX_UNIT_SP, compact ? 14f : 16f, metrics));
        //     dim.setTextSize(android.util.TypedValue.applyDimension(
        //             android.util.TypedValue.COMPLEX_UNIT_SP, compact ? 13f : 15.5f, metrics));
        // }

        /** Row height scale, 1 for the usual height. */
        private float heightScale = 1f;

        /**
         * 2026-12-11: title, other columns and small text in sp, and the row height scale.
         * The playlist scales all of them together; other lists use 16 / 15.5 / 13 and 1.
         */
        void setTextSizes(float titleSp, float otherSp, float smallSp, float rowScale) {
            android.util.DisplayMetrics metrics = getResources().getDisplayMetrics();
            txt.setTextSize(android.util.TypedValue.applyDimension(
                    android.util.TypedValue.COMPLEX_UNIT_SP, titleSp, metrics));
            dim.setTextSize(android.util.TypedValue.applyDimension(
                    android.util.TypedValue.COMPLEX_UNIT_SP, otherSp, metrics));
            small.setTextSize(android.util.TypedValue.applyDimension(
                    android.util.TypedValue.COMPLEX_UNIT_SP, smallSp, metrics));
            if (heightScale != rowScale) {
                heightScale = rowScale;
                requestLayout();
            }
        }

        private final TextPaint small;
        boolean twoLine;

        void setAccent(int c) { accent = c; }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            // 2026-12-08: shorter rows so many fit on a phone (owner: "There is no playlist view").
            // Old: Math.round(44 * d)
            // 2026-12-11: height follows the playlist text size. Old:
            // setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round((twoLine ? 44 : 33) * d));
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round((twoLine ? 44 : 33) * heightScale * d));
        }

        @Override
        protected void onDraw(Canvas c) {
            if (cols == null) return;
            drawMockupRow(c);
        }

        /**
         * 2026-12-08: grid-lined row; the playing row is filled with the accent and glows, with a
         * play mark beside its number (owner's player mockups).
         */
        private void drawMockupRow(Canvas c) {
            float h = getHeight();
            float[][] l = cols.layout(getWidth(), cols.padding(d), d);
            if (playing) {
                r.set(2 * d, 2 * d, getWidth() - 2 * d, h - 2 * d);
                bg.setStyle(Paint.Style.STROKE);
                bg.setStrokeWidth(4 * d);
                bg.setColor(ProTheme.alpha(accent, 140));
                bg.setMaskFilter(new BlurMaskFilter(4 * d, BlurMaskFilter.Blur.NORMAL));
                c.drawRoundRect(r, 4 * d, 4 * d, bg);
                bg.setMaskFilter(null);
                bg.setStyle(Paint.Style.FILL);
                bg.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                        new int[]{ProTheme.alpha(ProTheme.lighten(accent, 0.1f), 215), ProTheme.alpha(accent, 150),
                                ProTheme.alpha(ProTheme.darken(accent, 0.35f), 200)},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                c.drawRoundRect(r, 4 * d, 4 * d, bg);
                bg.setShader(null);
                bg.setStyle(Paint.Style.STROKE);
                bg.setStrokeWidth(1.4f * d);
                bg.setColor(ProTheme.lighten(accent, 0.35f));
                c.drawRoundRect(r, 4 * d, 4 * d, bg);
                bg.setStyle(Paint.Style.FILL);
            } else if (selected) {
                r.set(2 * d, 2 * d, getWidth() - 2 * d, h - 2 * d);
                bg.setStyle(Paint.Style.FILL);
                bg.setColor(ProTheme.alpha(accent, 40));
                c.drawRoundRect(r, 4 * d, 4 * d, bg);
                bg.setStyle(Paint.Style.STROKE);
                bg.setStrokeWidth(d);
                bg.setColor(ProTheme.alpha(accent, 150));
                c.drawRoundRect(r, 4 * d, 4 * d, bg);
                bg.setStyle(Paint.Style.FILL);
            }
            if (!playing) drawGrid(c, cols, l, 0, h, d);
            int onText = 0xFFFFFFFF;
            for (int i = 0; i < l[0].length; i++) {
                float x = l[0][i], w = l[1][i];
                float cx = x + w / 2f;
                if (i == markCol && mark != 0) {
                    if (mark == 2) ProIcons.draw(c, "star", cx, h / 2f, 22 * d, ProTheme.TEXT_DIM);
                    else if (mark == 3) {
                        drawIconHalo(c, cx, h / 2f, 22 * d, accent);
                        ProIcons.draw(c, "star_fill", cx, h / 2f, 22 * d, playing ? ProTheme.lighten(accent, 0.5f) : accent);
                    }
                    // else if (mark == 4) ProIcons.draw(c, "folder", cx, h / 2f, 22 * d, accent);
                    // 2026-12-13: the folder icon shrinks with the list text size.
                    else if (mark == 4) ProIcons.draw(c, "folder", cx, h / 2f, 22 * d * Math.min(1f, heightScale), accent);
                    continue;
                }
                if (i == logoCol) {
                    drawLogo(c, x, w, h, cx);
                    continue;
                }
                String s = cells[i];
                if (s == null || s.isEmpty()) continue;
                boolean right = align != null && i < align.length && align[i] == 1;
                if (sub[i] != null) {
                    small.setColor(playing ? onText : ProTheme.TEXT);
                    TextPaint top = i == titleCol ? txt : small;
                    top.setColor(playing ? onText : ProTheme.TEXT);
                    String a = fit(s, top, w - 6 * d), b = fit(sub[i], small, w - 6 * d);
                    float lh = small.getTextSize() * 1.12f;
                    c.drawText(a, x + 2 * d, h / 2f - lh * 0.15f, top);
                    c.drawText(b, x + 2 * d, h / 2f + lh * 0.85f, small);
                    continue;
                }
                TextPaint p = i == titleCol ? txt : dim;
                if (playing) p.setColor(onText);
                else p.setColor(i == titleCol || i == 0 ? ProTheme.TEXT : 0xFFD9D2CB);
                float avail = w - (i == 0 && cols.playlist != null ? 3 : 8) * d;
                // 2026-12-13: a slid title shows its whole text, clipped to its column.
                if (i == titleCol && !right && titleShift > 0f) {
                    String whole = s.replace('\n', ' ');
                    float over = p.measureText(whole) - avail;
                    if (over > 0f) {
                        c.save();
                        c.clipRect(x, 0, x + w - 4 * d, h);
                        c.drawText(whole, x + 2 * d - Math.min(titleShift, over), h / 2f + p.getTextSize() * 0.35f, p);
                        c.restore();
                        continue;
                    }
                }
                String f = fit(s, p, avail);
                float tx = right ? x + w - 4 * d - p.measureText(f) : x + 2 * d;
                c.drawText(f, tx, h / 2f + p.getTextSize() * 0.35f, p);
            }
            if (!playing) c.drawLine(0, h - d / 2f, getWidth(), h - d / 2f, rule);
        }

        private void drawLogo(Canvas c, float x, float w, float h, float cx) {
            float s = Math.min(w, h) - 8 * d;
            r.set(cx - s / 2f, h / 2f - s / 2f, cx + s / 2f, h / 2f + s / 2f);
            // ProIcons.draw(c, "radio", cx, h / 2f, s * 0.8f, playing ? 0xFFFFFFFF : ProTheme.TEXT_DIM);
            // 2026-12-14: the station's logo; no radio icon when there is none (Dec 13 owner order).
            if (logo == null || logo.isRecycled()) return;
            c.save();
            Path p = new Path();
            p.addRoundRect(r, 5 * d, 5 * d, Path.Direction.CW);
            c.clipPath(p);
            bg.setColor(0xFF1A1815);
            c.drawRect(r, bg);
            float sc = Math.min(r.width() / logo.getWidth(), r.height() / logo.getHeight());
            float lw = logo.getWidth() * sc, lh = logo.getHeight() * sc;
            c.drawBitmap(logo, null, new RectF(r.centerX() - lw / 2f, r.centerY() - lh / 2f,
                    r.centerX() + lw / 2f, r.centerY() + lh / 2f), bg);
            c.restore();
        }

        /** The earlier row look, kept for reference (2026-12-08). */
        @SuppressWarnings("unused")
        private void drawOldRow(Canvas c) {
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
            float[][] l = cols.layout(getWidth(), cols.padding(d), d);
            float base = h / 2f + txt.getTextSize() * 0.35f;
            for (int i = 0; i < l[0].length; i++) {
                float x = l[0][i], w = l[1][i];
                float cx = x + w / 2f;
                if (i == markCol && mark != 0) {
                    if (mark == 2) ProIcons.draw(c, "star", cx, h / 2f, 20 * d, ProTheme.TEXT_MUTED);
                    else if (mark == 3) ProIcons.draw(c, "star_fill", cx, h / 2f, 20 * d, accent);
                    else if (mark == 4) ProIcons.draw(c, "folder", cx, h / 2f, 20 * d, ProTheme.TEXT_DIM);
                    continue;
                }
                if (i == logoCol) {
                    float s = Math.min(w, h) - 12 * d;
                    r.set(cx - s / 2f, h / 2f - s / 2f, cx + s / 2f, h / 2f + s / 2f);
                    ProIcons.draw(c, "radio", cx, h / 2f, s * 0.8f, ProTheme.TEXT_MUTED);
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

    // =============================================================================================
    // 2026-12-08: steel scroll bar with up and down arrow buttons and an accent thumb, beside the
    // track and station tables (owner's player mockups).
    // =============================================================================================
    static final class SteelScrollBar extends View implements android.widget.AbsListView.OnScrollListener {
        private final float d;
        private android.widget.ListView list;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final MetalPanelDrawable upBox, downBox, well;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private float frac, size = 1f;
        private boolean dragThumb;
        private int pressed; // -1 up, 1 down

        SteelScrollBar(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            upBox = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 5, accent, 1);
            downBox = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 5, accent, 1);
            well = new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 8, accent);
            setContentDescription("Scroll");
        }

        void attach(android.widget.ListView l) {
            list = l;
            l.setOnScrollListener(this);
            l.setVerticalScrollBarEnabled(false);
        }

        void setAccent(int c) {
            accent = c;
            upBox.setAccent(c);
            downBox.setAccent(c);
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(Math.round(24 * d), MeasureSpec.getSize(hSpec));
        }

        @Override public void onScrollStateChanged(android.widget.AbsListView v, int state) {}

        @Override
        public void onScroll(android.widget.AbsListView v, int first, int visible, int total) {
            update();
        }

        /** Recompute the thumb from the list's own scroll position. */
        void update() {
            if (list == null) return;
            int total = list.getCount();
            View top = list.getChildCount() > 0 ? list.getChildAt(0) : null;
            int rowH = top != null ? Math.max(1, top.getHeight()) : 1;
            float visibleRows = list.getHeight() / (float) rowH;
            if (total <= 0 || visibleRows >= total) { frac = 0f; size = 1f; invalidate(); return; }
            float pos = list.getFirstVisiblePosition() + (top != null ? -top.getTop() / (float) rowH : 0f);
            size = Math.max(0.12f, visibleRows / total);
            frac = Math.max(0f, Math.min(1f, pos / Math.max(1f, total - visibleRows)));
            invalidate();
        }

        private float btn() { return getWidth(); }

        @Override
        protected void onDraw(Canvas c) {
            float b = btn(), w = getWidth(), h = getHeight();
            // 2026-12-13: no glow unless pressed. Old: 0.35f at rest.
            // upBox.glow(pressed == -1 ? 1f : 0f);
            // downBox.glow(pressed == 1 ? 1f : 0f);
            // 2026-12-13: faint halo at rest, halo only ("All buttons?").
            upBox.haloOnly(true);
            downBox.haloOnly(true);
            upBox.glow(pressed == -1 ? 1f : REST_GLOW);
            downBox.glow(pressed == 1 ? 1f : REST_GLOW);
            upBox.setBounds(0, 0, Math.round(w), Math.round(b));
            downBox.setBounds(0, Math.round(h - b), Math.round(w), Math.round(h));
            upBox.draw(c);
            downBox.draw(c);
            c.save();
            c.rotate(180, w / 2f, b / 2f);
            ProIcons.draw(c, "arrow_drop_down", w / 2f, b / 2f + 2 * d, 24 * d, accent);
            c.restore();
            ProIcons.draw(c, "arrow_drop_down", w / 2f, h - b / 2f + 2 * d, 24 * d, accent);
            float tTop = b + 4 * d, tBot = h - b - 4 * d;
            if (tBot <= tTop) return;
            well.setBounds(Math.round(w / 2f - 6 * d), Math.round(tTop), Math.round(w / 2f + 6 * d), Math.round(tBot));
            well.draw(c);
            float trackH = tBot - tTop - 4 * d;
            float th = trackH * size;
            float y = tTop + 2 * d + (trackH - th) * frac;
            r.set(w / 2f - 4 * d, y, w / 2f + 4 * d, y + th);
            p.setStyle(Paint.Style.FILL);
            p.setColor(ProTheme.alpha(accent, 120));
            p.setMaskFilter(new BlurMaskFilter(4 * d, BlurMaskFilter.Blur.NORMAL));
            c.drawRoundRect(r, 4 * d, 4 * d, p);
            p.setMaskFilter(null);
            p.setShader(new LinearGradient(r.left, 0, r.right, 0,
                    new int[]{ProTheme.darken(accent, 0.2f), ProTheme.lighten(accent, 0.35f), ProTheme.darken(accent, 0.2f)},
                    null, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, 4 * d, 4 * d, p);
            p.setShader(null);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (list == null) return false;
            float b = btn(), h = getHeight(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    if (y < b) pressed = -1;
                    else if (y > h - b) pressed = 1;
                    else { dragThumb = true; seekTo(y); }
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (dragThumb) seekTo(y);
                    return true;
                case MotionEvent.ACTION_UP:
                    if (pressed != 0) {
                        UiStyle.hapticTick(this, getContext());
                        list.smoothScrollBy(Math.round(pressed * list.getHeight() * 0.8f), 260);
                        performClick();
                    }
                    pressed = 0;
                    dragThumb = false;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    pressed = 0;
                    dragThumb = false;
                    invalidate();
                    return true;
                default:
                    return super.onTouchEvent(e);
            }
        }

        private void seekTo(float y) {
            float b = btn();
            float f = Math.max(0f, Math.min(1f, (y - b) / Math.max(1f, getHeight() - 2 * b)));
            int total = list.getCount();
            if (total <= 0) return;
            list.setSelection(Math.round(f * (total - 1)));
            update();
        }

        @Override
        public boolean performClick() { return super.performClick(); }
    }
}
