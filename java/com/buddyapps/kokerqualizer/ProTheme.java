package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;

import java.util.Random;

/**
 * Look of the Pro UI (the three mockup screens): dark brushed metal, bevels, steel thumbs and an
 * accent glow. Everything that glows takes {@link #accent(Context)}, the one color the user picks,
 * so a new accent recolors the whole screen on the next refresh.
 */
final class ProTheme {
    private ProTheme() {}

    // Surfaces (warm near-blacks, sampled from the mockups)
    static final int BG = 0xFF0E0D0C;
    static final int METAL_DARK = 0xFF181716;
    static final int METAL = 0xFF242220;
    static final int METAL_LIGHT = 0xFF34312E;
    static final int INSET = 0xFF0A0908;
    static final int EDGE_DARK = 0xFF040403;

    // Text
    static final int TEXT = 0xFFEEE8E2;
    static final int TEXT_DIM = 0xFFB9B0A8;
    static final int TEXT_MUTED = 0xFF7D756E;

    /** Accent choices for the picker. The first is the mockup orange and the default. */
    static final int[] ACCENTS = new int[] {
            EqStore.DEFAULT_UI_ACCENT, // Mockup orange
            0xFFFFB300, // Amber
            0xFFFF3D3D, // Signal red
            0xFFFF4FA3, // Hot pink
            0xFFB388FF, // Violet
            0xFF448AFF, // Electric blue
            0xFF00E5FF, // Cyan
            0xFF1DE9B6, // Teal
            0xFF39FF14, // Neon green (the old app default)
            0xFFE6E6E6, // Silver
    };
    static final String[] ACCENT_NAMES = new String[] {
            "Mockup Orange", "Amber", "Signal Red", "Hot Pink", "Violet",
            "Electric Blue", "Cyan", "Teal", "Neon Green", "Silver"
    };

    static int accent(Context ctx) {
        try {
            return 0xFF000000 | EqStore.get(ctx).getSettings().uiAccent;
        } catch (Throwable t) {
            return EqStore.DEFAULT_UI_ACCENT;
        }
    }

    /**
     * 2026-12-08: points the activity theme's android:colorAccent (dialogs, popup menus, text
     * cursors, radio buttons) at the closest generated overlay to the user's accent. Dialogs and
     * menus opened after this call follow it. See tools/gen-accent-themes.py.
     */
    static void applyAccentTheme(android.app.Activity act) {
        if (act == null) return;
        try {
            int style = accentThemeFor(accent(act));
            Object done = act.getWindow() != null ? act.getWindow().getDecorView().getTag(R.id.accent_theme_applied) : null;
            if (done instanceof Integer && (Integer) done == style) return;
            act.getTheme().applyStyle(style, true);
            if (act.getWindow() != null) act.getWindow().getDecorView().setTag(R.id.accent_theme_applied, style);
        } catch (Throwable t) {
            KokerLog.w("ProTheme", "accent theme not applied", t);
        }
    }

    static int accentThemeFor(int color) {
        color |= 0xFF000000;
        for (int i = 0; i < AccentThemes.SWATCH_COLORS.length; i++) {
            if (AccentThemes.SWATCH_COLORS[i] == color) return AccentThemes.SWATCH_THEMES[i];
        }
        float[] hsv = new float[3];
        android.graphics.Color.colorToHSV(color, hsv);
        if (hsv[1] < 0.25f) return AccentThemes.SWATCH_THEMES[AccentThemes.SWATCH_THEMES.length - 1]; // silver
        int i = Math.round(hsv[0] / AccentThemes.HUE_STEP) % AccentThemes.HUE_THEMES.length;
        return AccentThemes.HUE_THEMES[i];
    }

    static float dp(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    static int dpi(Context c, float v) {
        return Math.round(dp(c, v));
    }

    static int alpha(int color, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (color & 0x00FFFFFF);
    }

    /** Mix {@code c} toward white by {@code f} (0..1). */
    static int lighten(int c, float f) {
        int r = Color.red(c), g = Color.green(c), b = Color.blue(c);
        return Color.argb(Color.alpha(c), (int) (r + (255 - r) * f), (int) (g + (255 - g) * f), (int) (b + (255 - b) * f));
    }

    /** Mix {@code c} toward black by {@code f} (0..1). */
    static int darken(int c, float f) {
        float k = 1f - f;
        return Color.argb(Color.alpha(c), (int) (Color.red(c) * k), (int) (Color.green(c) * k), (int) (Color.blue(c) * k));
    }

    // --------------------------------------------------------------------------------------
    // Type
    // --------------------------------------------------------------------------------------

    static final Typeface FACE = Typeface.create("sans-serif", Typeface.NORMAL);
    static final Typeface FACE_MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    static final Typeface FACE_LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
    static final Typeface FACE_ITALIC = Typeface.create("sans-serif", Typeface.ITALIC);

    static Paint textPaint(Context c, float sp, int color, Typeface face, float letterSpacing) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTextSize(sp * c.getResources().getDisplayMetrics().scaledDensity);
        p.setColor(color);
        p.setTypeface(face);
        p.setLetterSpacing(letterSpacing);
        return p;
    }

    // --------------------------------------------------------------------------------------
    // Brushed metal
    // --------------------------------------------------------------------------------------

    private static Bitmap brushedTile;

    /**
     * A 512x96 horizontally brushed tile made from seeded noise, so it looks the same on every
     * launch and needs no art file. Used as a REPEAT shader under the panel gradients.
     */
    static synchronized Bitmap brushedTile() {
        if (brushedTile != null) return brushedTile;
        int w = 512, h = 96;
        int[] px = new int[w * h];
        Random rnd = new Random(7L);
        float[] rowBase = new float[h];
        for (int y = 0; y < h; y++) rowBase[y] = (rnd.nextFloat() - 0.5f) * 10f;
        // a few long bright and dark streaks
        for (int y = 0; y < h; y++) {
            float streak = 0f;
            float drift = 0f;
            for (int x = 0; x < w; x++) {
                if (rnd.nextFloat() < 0.012f) streak = (rnd.nextFloat() - 0.5f) * 14f;
                streak *= 0.985f;
                drift += (rnd.nextFloat() - 0.5f) * 0.6f;
                drift *= 0.96f;
                float v = 36f + rowBase[y] + streak + drift + (rnd.nextFloat() - 0.5f) * 5f;
                int g = Math.max(0, Math.min(255, Math.round(v)));
                int r = Math.min(255, g + 2);
                px[y * w + x] = 0xFF000000 | (r << 16) | (g << 8) | Math.max(0, g - 2);
            }
        }
        // make the tile wrap horizontally without a seam
        int blend = 48;
        for (int y = 0; y < h; y++) {
            for (int k = 0; k < blend; k++) {
                float t = k / (float) blend;
                int a = px[y * w + k];
                int b = px[y * w + (w - blend + k)];
                px[y * w + k] = mix(b, a, t);
            }
        }
        brushedTile = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
        return brushedTile;
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    static BitmapShader brushedShader() {
        return new BitmapShader(brushedTile(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
    }

    // --------------------------------------------------------------------------------------
    // Steel (the user's knob art, image 4, with the glow removed and the color neutralised)
    // --------------------------------------------------------------------------------------

    private static Bitmap steelDisc;
    private static boolean steelTried;
    /** Previews and tests can supply the art here because they run without the app resources. */
    static Bitmap steelOverride;

    static synchronized Bitmap steelDisc(Context ctx) {
        if (steelOverride != null) return steelOverride;
        if (steelDisc != null || steelTried) return steelDisc;
        steelTried = true;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            steelDisc = BitmapFactory.decodeResource(ctx.getResources(), R.drawable.steel_disc, o);
        } catch (Throwable t) {
            steelDisc = null;
        }
        return steelDisc;
    }

    private static final Paint STEEL_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint SHADOW_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF TMP = new RectF();

    /**
     * Steel disc of radius {@code r} at (cx, cy) with a soft drop shadow. Uses the bundled art
     * and falls back to a conic gradient that reads as the same spun-metal finish.
     */
    static synchronized void drawSteel(Canvas c, Context ctx, float cx, float cy, float r, boolean shadow) {
        // 2026-12-11: RadialGradient throws on a zero or negative radius.
        if (r <= 0f) return;
        if (shadow) {
            SHADOW_PAINT.setShader(new RadialGradient(cx, cy + r * 0.18f, r * 1.25f,
                    new int[]{0xB0000000, 0x60000000, 0x00000000}, new float[]{0.55f, 0.8f, 1f},
                    Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy + r * 0.18f, r * 1.25f, SHADOW_PAINT);
        }
        Bitmap art = steelDisc(ctx);
        TMP.set(cx - r, cy - r, cx + r, cy + r);
        if (art != null) {
            c.drawBitmap(art, null, TMP, STEEL_PAINT);
        } else {
            STEEL_PAINT.setShader(new SweepGradient(cx, cy,
                    new int[]{0xFF8E8E90, 0xFFD9D9DB, 0xFF77777A, 0xFFC8C8CA, 0xFF6E6E71,
                            0xFFE2E2E4, 0xFF7C7C7F, 0xFFBDBDC0, 0xFF8E8E90}, null));
            c.drawCircle(cx, cy, r, STEEL_PAINT);
            STEEL_PAINT.setShader(null);
            Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(Math.max(1f, r * 0.08f));
            rim.setShader(new LinearGradient(cx, cy - r, cx, cy + r, 0xFFEDEDED, 0xFF3A3A3C, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, r - rim.getStrokeWidth() / 2f, rim);
        }
    }

    // --------------------------------------------------------------------------------------
    // Glow, screws, separators
    // --------------------------------------------------------------------------------------

    /** Stroke paint with a blur, for neon lines. BlurMaskFilter is hardware-accelerated on API 28+. */
    static Paint glowPaint(float strokePx, float blurPx, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(strokePx);
        p.setColor(color);
        if (blurPx > 0f) p.setMaskFilter(new BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL));
        return p;
    }

    /** Short horizontal light line fading out at both ends (panel edge glows in the mockups). */
    static void edgeGlow(Canvas c, float cx, float y, float halfLen, int accent, float strength, float dpUnit) {
        if (strength <= 0f) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        int core = alpha(lighten(accent, 0.25f), (int) (230 * strength));
        int clear = alpha(accent, 0);
        p.setShader(new LinearGradient(cx - halfLen, y, cx + halfLen, y,
                new int[]{clear, core, core, clear}, new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        p.setStrokeWidth(dpUnit * 1.6f);
        c.drawLine(cx - halfLen, y, cx + halfLen, y, p);
        p.setMaskFilter(new BlurMaskFilter(dpUnit * 5f, BlurMaskFilter.Blur.NORMAL));
        p.setStrokeWidth(dpUnit * 4f);
        c.drawLine(cx - halfLen, y, cx + halfLen, y, p);
    }

    static void screw(Canvas c, float cx, float cy, float r) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.4f,
                new int[]{0xFF6A6764, 0xFF2A2826, 0xFF121110}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, r * 0.18f));
        p.setColor(0xFF050505);
        c.drawCircle(cx, cy, r, p);
        p.setColor(0xFF0B0A09);
        p.setStrokeWidth(Math.max(1f, r * 0.28f));
        c.drawLine(cx - r * 0.55f, cy + r * 0.55f, cx + r * 0.55f, cy - r * 0.55f, p);
    }

    /** Thin line that fades at both ends (title flourishes and dividers). */
    static void fadeLine(Canvas c, float x0, float x1, float y, int color, float widthPx) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeWidth(widthPx);
        p.setShader(new LinearGradient(x0, y, x1, y, new int[]{alpha(color, 0), color, alpha(color, 0)},
                null, Shader.TileMode.CLAMP));
        c.drawLine(x0, y, x1, y, p);
    }

    /** Segmented bar column color: lighter at the top like the mockup spectrum. */
    static int barTop(int accent) {
        return lighten(accent, 0.45f);
    }

    static int barBottom(int accent) {
        return darken(accent, 0.35f);
    }
}
