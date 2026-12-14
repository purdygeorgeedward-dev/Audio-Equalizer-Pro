package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * Brushed-metal panel with a bevel, optional corner screws and an optional accent glow. One class
 * draws every surface in the Pro UI (page frame, cards, buttons, sunken wells), so the accent and
 * the metal stay consistent and a color change is one {@link #setAccent(int)} call.
 */
class MetalPanelDrawable extends Drawable {
    /** Raised card or button: lit from above. */
    static final int RAISED = 0;
    /** Sunken well (search box, spectrum window, slider tracks): darker with an inner shadow. */
    static final int SUNKEN = 1;
    /** The big page frame behind each tab. */
    static final int FRAME = 2;

    private final int style;
    private final float radius;
    private final float dpUnit;
    // 2026-12-11: not final, so a button in a row can drop its outer pad and touch its neighbours.
    // private final float outerPad;
    private float outerPad;
    private int accent;
    private float glow;           // 0..1 accent border glow
    private float topGlow;        // 0..1 short light line on the top edge
    private float bottomGlow;     // 0..1 short light line on the bottom edge
    private boolean screws;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    // 2026-12-13: soft halo outside a lit panel ("I want nice halos. Soft glows.").
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** How far the soft halo of a halo-only panel reaches past its edge, in dp. */
    static final float HALO_DP = 9f;
    /** 2026-12-13: per-panel halo reach; preset cards use a much bigger one (owner: "These need to be much bigger halo effects"). */
    private float haloDp = HALO_DP;

    MetalPanelDrawable haloDp(float dp) { haloDp = dp; invalidateSelf(); return this; }

    /** 2026-12-13: an extra tight halo pass at this share of the glow, for a little more light. */
    private float haloBoost;

    MetalPanelDrawable haloBoost(float v) { haloBoost = clamp01(v); invalidateSelf(); return this; }
    private final RectF r = new RectF();
    private BitmapShader brushed;

    MetalPanelDrawable(Context ctx, int style, float radiusDp, int accent) {
        this(ctx, style, radiusDp, accent, 0f);
    }

    /**
     * @param outerPadDp space kept clear around the panel so a glow is not clipped by the view.
     */
    MetalPanelDrawable(Context ctx, int style, float radiusDp, int accent, float outerPadDp) {
        this.style = style;
        this.dpUnit = ProTheme.dp(ctx, 1f);
        this.radius = radiusDp * dpUnit;
        this.outerPad = outerPadDp * dpUnit;
        this.accent = accent;
        stroke.setStyle(Paint.Style.STROKE);
        glowPaint.setStyle(Paint.Style.STROKE);
    }

    /**
     * 2026-12-11: no clear space around the panel, so buttons in a row meet edge to edge
     * ("No space. Just stick rows of buttons together."). The glow then shows only as the accent border.
     */
    MetalPanelDrawable flush() { outerPad = 0f; invalidateSelf(); return this; }

    /** 2026-12-13: clear space around the panel, in dp, so a halo behind it shows between neighbours. */
    MetalPanelDrawable inset(float dp) { outerPad = dp * dpUnit; invalidateSelf(); return this; }

    MetalPanelDrawable glow(float v) { glow = clamp01(v); invalidateSelf(); return this; }

    /** 2026-12-13: glow shows only as the halo behind the panel, with no accent border line. */
    private boolean haloOnly;

    MetalPanelDrawable haloOnly(boolean v) { haloOnly = v; invalidateSelf(); return this; }
    MetalPanelDrawable topGlow(float v) { topGlow = clamp01(v); invalidateSelf(); return this; }
    MetalPanelDrawable bottomGlow(float v) { bottomGlow = clamp01(v); invalidateSelf(); return this; }
    MetalPanelDrawable screws(boolean on) { screws = on; invalidateSelf(); return this; }

    void setAccent(int color) {
        if (accent == color) return;
        accent = color;
        invalidateSelf();
    }

    float getGlow() { return glow; }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        r.set(b.left + outerPad, b.top + outerPad, b.right - outerPad, b.bottom - outerPad);
        if (r.width() <= 0 || r.height() <= 0) return;

        // 2026-12-13: a halo-only panel gets a soft glow all round its own shape, reaching past its
        // bounds (the button's parents are unclipped, see ProWidgets.unclipParents), so a round
        // button's halo stays round instead of being cut into a box.
        if (glow > 0f && haloOnly) {
            // 2026-12-14: the halo stays off every other button (owner: "there is way too much overlap
            // of button glow onto other buttons."); it shows in open space only. Restored below.
            int haloSave = c.save();
            clipOutOtherButtons(c, this);
            haloPaint.setStyle(Paint.Style.FILL);
            // 2026-12-13: wide soft glow plus a brighter tight glow at the edge, so a big halo still
            // reads as light. Old: one pass, alpha 235, HALO_DP for every panel.
            // haloPaint.setColor(ProTheme.alpha(accent, (int) (235 * glow)));
            // haloPaint.setMaskFilter(new BlurMaskFilter(dpUnit * HALO_DP, BlurMaskFilter.Blur.OUTER));
            haloPaint.setColor(ProTheme.alpha(accent, (int) (255 * glow)));
            haloPaint.setMaskFilter(new BlurMaskFilter(dpUnit * haloDp, BlurMaskFilter.Blur.OUTER));
            c.drawRoundRect(r, radius, radius, haloPaint);
            if (haloDp > HALO_DP) {
                // A big halo: the wide pass twice so the light carries further out, then the tight pass.
                c.drawRoundRect(r, radius, radius, haloPaint);
                haloPaint.setMaskFilter(new BlurMaskFilter(dpUnit * HALO_DP * 0.6f, BlurMaskFilter.Blur.OUTER));
                c.drawRoundRect(r, radius, radius, haloPaint);
            }
            if (haloBoost > 0f) {
                haloPaint.setColor(ProTheme.alpha(accent, (int) (255 * glow * haloBoost)));
                haloPaint.setMaskFilter(new BlurMaskFilter(dpUnit * HALO_DP * 0.6f, BlurMaskFilter.Blur.OUTER));
                c.drawRoundRect(r, radius, radius, haloPaint);
            }
            haloPaint.setMaskFilter(null);
            c.restoreToCount(haloSave);  // 2026-12-14
        } else
        // Accent halo behind the panel
        if (glow > 0f && outerPad > 0f) {
            glowPaint.setColor(ProTheme.alpha(accent, (int) (150 * glow)));
            glowPaint.setStrokeWidth(dpUnit * 3f);
            glowPaint.setMaskFilter(new BlurMaskFilter(Math.max(1f, outerPad * 0.9f), BlurMaskFilter.Blur.NORMAL));
            c.drawRoundRect(r, radius, radius, glowPaint);
            glowPaint.setMaskFilter(null);
        }

        // Base: brushed metal
        if (brushed == null) brushed = ProTheme.brushedShader();
        fill.setShader(brushed);
        fill.setAlpha(255);
        c.drawRoundRect(r, radius, radius, fill);

        // Lighting over the metal
        int top, mid, bot;
        if (style == SUNKEN) {
            top = 0xE0000000; mid = 0xB8000000; bot = 0x90000000;
        } else if (style == FRAME) {
            top = 0x30FFFFFF; mid = 0x40000000; bot = 0x88000000;
        } else {
            top = 0x26FFFFFF; mid = 0x10000000; bot = 0x70000000;
        }
        shade.setShader(new LinearGradient(0, r.top, 0, r.bottom, new int[]{top, mid, bot},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, radius, radius, shade);

        // Bevel: dark outline, then a light edge on top (raised) or bottom (sunken)
        stroke.setShader(null);
        stroke.setStrokeWidth(dpUnit * 1.2f);
        stroke.setColor(ProTheme.EDGE_DARK);
        c.drawRoundRect(r, radius, radius, stroke);
        float in = dpUnit * 1.1f;
        r.inset(in, in);
        float rr = Math.max(0f, radius - in);
        stroke.setStrokeWidth(dpUnit * 1f);
        if (style == SUNKEN) {
            stroke.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                    new int[]{0xC0000000, 0x00000000, 0x30FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        } else {
            stroke.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                    new int[]{0x66FFFFFF, 0x14FFFFFF, 0x0AFFFFFF}, new float[]{0f, 0.3f, 1f}, Shader.TileMode.CLAMP));
        }
        c.drawRoundRect(r, rr, rr, stroke);
        r.inset(-in, -in);

        // Accent border
        // if (glow > 0f) {
        if (glow > 0f && !haloOnly) {
            stroke.setShader(null);
            stroke.setColor(ProTheme.alpha(ProTheme.lighten(accent, 0.15f), (int) (255 * glow)));
            stroke.setStrokeWidth(dpUnit * 1.6f);
            c.drawRoundRect(r, radius, radius, stroke);
        }

        if (topGlow > 0f) ProTheme.edgeGlow(c, r.centerX(), r.top + dpUnit, r.width() * 0.3f, accent, topGlow, dpUnit);
        if (bottomGlow > 0f) ProTheme.edgeGlow(c, r.centerX(), r.bottom - dpUnit, r.width() * 0.3f, accent, bottomGlow, dpUnit);

        if (screws) {
            float sr = dpUnit * 5f;
            float off = dpUnit * 14f;
            ProTheme.screw(c, r.left + off, r.top + off, sr);
            ProTheme.screw(c, r.right - off, r.top + off, sr);
            ProTheme.screw(c, r.left + off, r.bottom - off, sr);
            ProTheme.screw(c, r.right - off, r.bottom - off, sr);
        }
    }

    /**
     * 2026-12-14: clips {@code c} so a halo drawn next does not paint over any other button. The
     * drawable's view is found through its callback; every visible clickable view near it (its
     * siblings and the siblings of up to three parents, and what those hold) is cut out of the
     * canvas. Scrolling lists and scroll views are left alone. Owner: "there is way too much overlap
     * of button glow onto other buttons." Set false to let halos cover neighbors again.
     */
    static final boolean HALO_OFF_OTHER_BUTTONS = true;

    static void clipOutOtherButtons(Canvas c, Drawable d) {
        if (!HALO_OFF_OTHER_BUTTONS) return;
        Object cb = d.getCallback();
        if (!(cb instanceof android.view.View)) return;
        android.view.View self = (android.view.View) cb;
        android.view.View child = self;
        // Where self's (0, 0) sits in the current parent's coordinates.
        float ox = self.getLeft() + self.getTranslationX();
        float oy = self.getTop() + self.getTranslationY();
        android.view.ViewParent p = self.getParent();
        for (int n = 0; n < 3 && p instanceof android.view.ViewGroup; n++) {
            android.view.ViewGroup g = (android.view.ViewGroup) p;
            if (isScroller(g)) break;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.view.View s = g.getChildAt(i);
                if (s == child) continue;
                clipOutButtons(c, s, s.getLeft() + s.getTranslationX() - ox, s.getTop() + s.getTranslationY() - oy, 0);
            }
            ox += g.getLeft() + g.getTranslationX() - g.getScrollX();
            oy += g.getTop() + g.getTranslationY() - g.getScrollY();
            child = g;
            p = g.getParent();
        }
    }

    private static boolean isScroller(android.view.View v) {
        return v instanceof android.widget.AbsListView || v instanceof android.widget.ScrollView
                || v instanceof android.widget.HorizontalScrollView || v.getClass().getName().contains("RecyclerView");
    }

    /** {@code x}, {@code y}: where {@code v}'s (0, 0) sits on the canvas. */
    private static void clipOutButtons(Canvas c, android.view.View v, float x, float y, int depth) {
        if (v.getVisibility() != android.view.View.VISIBLE || v.getWidth() <= 0 || v.getHeight() <= 0) return;
        if (v.isClickable()) {
            c.clipOutRect(x, y, x + v.getWidth(), y + v.getHeight());
            return;
        }
        if (depth >= 3 || !(v instanceof android.view.ViewGroup) || isScroller(v)) return;
        android.view.ViewGroup g = (android.view.ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) {
            android.view.View k = g.getChildAt(i);
            clipOutButtons(c, k, x + k.getLeft() + k.getTranslationX() - g.getScrollX(),
                    y + k.getTop() + k.getTranslationY() - g.getScrollY(), depth + 1);
        }
    }

    /**
     * 2026-12-13: draws only this panel's halo for {@code bounds}, at {@code strength} of its glow.
     * Used for the faint light a chosen preset spills over the cards around it.
     */
    void drawHalo(Canvas c, Rect bounds, float strength) {
        if (glow <= 0f || strength <= 0f) return;
        RectF h = new RectF(bounds.left + outerPad, bounds.top + outerPad, bounds.right - outerPad, bounds.bottom - outerPad);
        haloPaint.setStyle(Paint.Style.FILL);
        haloPaint.setColor(ProTheme.alpha(accent, (int) (255 * glow * Math.min(1f, strength))));
        haloPaint.setMaskFilter(new BlurMaskFilter(dpUnit * haloDp, BlurMaskFilter.Blur.OUTER));
        c.drawRoundRect(h, radius, radius, haloPaint);
        haloPaint.setMaskFilter(null);
    }

    @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
