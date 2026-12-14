package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

/** Small drawn widgets for the Pro UI: header, tab bar, toggle cards, preset cards and rows. */
final class ProWidgets {
    private ProWidgets() {}

    // =====================================================================================
    // Header: logo, AUDIO EVERYTHING / PRO, gear and overflow (2026-12-14 rename; was AUDIO EQUALIZER)
    // =====================================================================================
    static class Header extends View {
        interface Listener {
            void onGear(View anchor);
            void onMore(View anchor);
        }

        private final float d;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private Listener listener;
        private String status;      // shown under the title only when the engine needs attention
        private final Paint title;
        private final Paint sub;
        private final Paint statusPaint;
        private final Paint logoGlow = new Paint(Paint.ANTI_ALIAS_FLAG);

        Header(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            title = ProTheme.textPaint(ctx, 15f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0.26f);
            title.setTextAlign(Paint.Align.CENTER);
            sub = ProTheme.textPaint(ctx, 10.5f, ProTheme.TEXT_DIM, ProTheme.FACE, 0.9f);
            sub.setTextAlign(Paint.Align.CENTER);
            statusPaint = ProTheme.textPaint(ctx, 11f, 0xFFFFB74D, ProTheme.FACE_MEDIUM, 0.06f);
            statusPaint.setTextAlign(Paint.Align.CENTER);
            setClickable(true);
        }

        void setListener(Listener l) { listener = l; }

        void setAccent(int c) {
            if (accent != c) { accent = c; invalidate(); }
        }

        /**
         * 2026-12-08: one slim bar on the PLAYER tab, so the track list gets the height (owner's
         * beta2 test: "There is no playlist view").
         */
        private boolean compact;

        void setCompact(boolean on) {
            if (compact != on) { compact = on; requestLayout(); invalidate(); }
        }

        /** Null hides the line. */
        void setStatus(String s) {
            if (!TextUtils.equals(status, s)) { status = s; requestLayout(); invalidate(); }
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            // Old: int h = Math.round((status != null ? 84 : 70) * d) + getPaddingTop() + getPaddingBottom();
            int h = Math.round((compact ? (status != null ? 56 : 42) : (status != null ? 84 : 70)) * d)
                    + getPaddingTop() + getPaddingBottom();
            setMeasuredDimension(MeasureSpec.getSize(wSpec), h);
        }

        // Old: private float rowY() { return getPaddingTop() + 34 * d; }
        private float rowY() { return getPaddingTop() + (compact ? 21 : 34) * d; }
        private float gearX() { return getWidth() - 66 * d; }
        private float moreX() { return getWidth() - 24 * d; }

        @Override
        protected void onDraw(Canvas c) {
            if (compact) { drawCompact(c); return; }
            float y = rowY();
            float cx = getWidth() / 2f;
            // Logo + title block, centred in the space left of the gear (narrow phones shrink it).
            float logo = 40 * d, gap = 12 * d;
            float baseSize = title.getTextSize();
            // 2026-12-14 renamed to Audio Everything Pro; old: float titleW = title.measureText("AUDIO EQUALIZER");
            float titleW = title.measureText("AUDIO EVERYTHING");
            float avail = gearX() - 26 * d - 12 * d;
            float scale = Math.min(1f, (avail - logo - gap) / Math.max(1f, titleW));
            // 2026-12-14 renamed to Audio Everything Pro; old: if (scale < 1f) { title.setTextSize(baseSize * scale); titleW = title.measureText("AUDIO EQUALIZER"); }
            if (scale < 1f) { title.setTextSize(baseSize * scale); titleW = title.measureText("AUDIO EVERYTHING"); }
            float block = logo + gap + titleW;
            float x0 = Math.max(12 * d, Math.min(cx - block / 2f, gearX() - 26 * d - block));
            float tx = x0 + logo + gap + titleW / 2f;
            // 2026-12-14 renamed to Audio Everything Pro; old: c.drawText("AUDIO EQUALIZER", tx, y - 1 * d, title);
            c.drawText("AUDIO EVERYTHING", tx, y - 1 * d, title);
            c.drawText("PRO", tx, y + 18 * d, sub);
            float half = titleW / 2f;
            float subHalf = sub.measureText("PRO") / 2f + 12 * d;
            ProTheme.fadeLine(c, tx - half, tx - subHalf, y + 14 * d, 0x88FFFFFF, d);
            ProTheme.fadeLine(c, tx + subHalf, tx + half, y + 14 * d, 0x88FFFFFF, d);
            title.setTextSize(baseSize);
            // logo with a soft glow
            float lx = x0 + logo / 2f;
            logoGlow.setShader(new RadialGradient(lx, y + 4 * d, 28 * d,
                    ProTheme.alpha(accent, 80), ProTheme.alpha(accent, 0), Shader.TileMode.CLAMP));
            c.drawCircle(lx, y + 4 * d, 28 * d, logoGlow);
            ProIcons.draw(c, "logo", lx, y + 2 * d, logo, accent);
            // actions
            ProIcons.draw(c, "settings", gearX(), y, 26 * d, ProTheme.TEXT);
            ProIcons.draw(c, "more_vert", moreX(), y, 26 * d, ProTheme.TEXT);
            if (status != null) c.drawText(status, cx, y + 40 * d, statusPaint);
        }

        /** 2026-12-08: logo and "AUDIO EVERYTHING PRO" on one line, gear and menu at the right. */
        private void drawCompact(Canvas c) {
            float y = rowY();
            float logo = 30 * d;
            float baseSize = title.getTextSize();
            // 2026-12-14 renamed to Audio Everything Pro; old: String t = "AUDIO EQUALIZER PRO";
            String t = "AUDIO EVERYTHING PRO";
            title.setTextSize(baseSize * 0.92f);
            float avail = gearX() - 26 * d - 16 * d - logo - 10 * d;
            float tw = title.measureText(t);
            if (tw > avail) { title.setTextSize(title.getTextSize() * avail / tw); tw = title.measureText(t); }
            float x0 = 16 * d;
            float lx = x0 + logo / 2f;
            logoGlow.setShader(new RadialGradient(lx, y, 22 * d,
                    ProTheme.alpha(accent, 80), ProTheme.alpha(accent, 0), Shader.TileMode.CLAMP));
            c.drawCircle(lx, y, 22 * d, logoGlow);
            ProIcons.draw(c, "logo", lx, y, logo, accent);
            c.drawText(t, x0 + logo + 10 * d + tw / 2f, y + title.getTextSize() * 0.36f, title);
            title.setTextSize(baseSize);
            ProIcons.draw(c, "settings", gearX(), y, 24 * d, ProTheme.TEXT);
            ProIcons.draw(c, "more_vert", moreX(), y, 24 * d, ProTheme.TEXT);
            if (status != null) c.drawText(status, getWidth() / 2f, y + 29 * d, statusPaint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) return true;
            if (e.getActionMasked() != MotionEvent.ACTION_UP || listener == null) return true;
            float y = rowY();
            // Old: if (Math.abs(e.getY() - y) > 30 * d) return true;
            if (Math.abs(e.getY() - y) > (compact ? 22 : 30) * d) return true;
            if (Math.abs(e.getX() - gearX()) < 24 * d) {
                UiStyle.hapticTick(this, getContext());
                listener.onGear(this);
            } else if (Math.abs(e.getX() - moreX()) < 22 * d) {
                UiStyle.hapticTick(this, getContext());
                listener.onMore(this);
            }
            return true;
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            // 2026-12-14 renamed to Audio Everything Pro; old: info.setText("Audio Equalizer Pro" + (status != null ? ". " + status : ""));
            info.setText("Audio Everything Pro" + (status != null ? ". " + status : ""));
        }
    }

    // =====================================================================================
    // 2026-12-11: thin bar under the tab row that folds the header and tabs away and back.
    // A steel groove with an accent chevron: up while the top is shown, down while it is folded.
    // =====================================================================================
    static class CollapseBar extends View {
        private final float d;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private boolean collapsed;
        private final Paint groove = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);

        CollapseBar(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            groove.setStrokeCap(Paint.Cap.ROUND);
            glow.setStrokeCap(Paint.Cap.ROUND);
            setClickable(true);
            setFocusable(true);
            updateDescription();
        }

        void setAccent(int c) {
            if (accent != c) { accent = c; invalidate(); }
        }

        void setCollapsed(boolean c) {
            if (collapsed != c) { collapsed = c; updateDescription(); invalidate(); }
        }

        private void updateDescription() {
            setContentDescription(getContext().getString(collapsed ? R.string.pro_top_expand : R.string.pro_top_collapse));
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(22 * d));
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float half = Math.min(getWidth() * 0.5f - 16 * d, 150 * d);
            // groove on each side of the chevron
            groove.setStrokeWidth(3 * d);
            groove.setColor(ProTheme.METAL_DARK);
            c.drawLine(cx - half, cy, cx - 22 * d, cy, groove);
            c.drawLine(cx + 22 * d, cy, cx + half, cy, groove);
            glow.setStrokeWidth(1.2f * d);
            glow.setColor((accent & 0x00FFFFFF) | 0x66000000);
            c.drawLine(cx - half, cy - 0.5f * d, cx - 22 * d, cy - 0.5f * d, glow);
            c.drawLine(cx + 22 * d, cy - 0.5f * d, cx + half, cy - 0.5f * d, glow);
            int col = isPressed() ? ProTheme.lighten(accent, 0.35f) : accent;
            c.save();
            if (!collapsed) c.rotate(180, cx, cy);
            ProIcons.draw(c, "expand_more", cx, cy, 22 * d, col);
            c.restore();
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        // 2026-12-13: when folded, a downward swipe that starts anywhere on the bar opens the top, the same
        // as tapping the arrow ("could we have it respond to a downstroke as well as the button spot?").
        private float downX, downY;
        private boolean swiped;

        @Override
        public boolean onTouchEvent(android.view.MotionEvent e) {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    downX = e.getX();
                    downY = e.getY();
                    swiped = false;
                    break;
                case android.view.MotionEvent.ACTION_MOVE: {
                    if (!collapsed || swiped) break;
                    float dy = e.getY() - downY, dx = Math.abs(e.getX() - downX);
                    int slop = android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop();
                    if (dy > slop && dy > dx * 1.5f) {
                        swiped = true;
                        android.view.MotionEvent cancel = android.view.MotionEvent.obtain(e);
                        cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
                        try { super.onTouchEvent(cancel); } finally { cancel.recycle(); }
                        performClick();
                        return true;
                    }
                    break;
                }
                default:
            }
            if (swiped) return true;
            return super.onTouchEvent(e);
        }
    }

    // =====================================================================================
    // Tabs: VOLUME | EQUALIZER | PRESETS with a glowing underline
    // =====================================================================================
    static class TabBar extends View {
        interface Listener { void onTab(int index); }

        // 2026-12-07: fourth tab, PLAYER.
        // static final String[] LABELS = new String[]{"VOLUME", "EQUALIZER", "PRESETS"};
        // static final String[] ICONS = new String[]{"volume_up", "eq_sliders", "layers"};
        // static final String[] LABELS = new String[]{"VOLUME", "EQUALIZER", "PRESETS", "PLAYER", "PODCASTS"};
        // static final String[] ICONS = new String[]{"volume_up", "eq_sliders", "layers", "library_music", "headphones"};
        // 2026-12-11: PODCASTS left the top row; podcasts open from the Player tab's own Podcasts button.
        // The podcast view still uses tab index EqStore.PRO_TAB_PODCASTS internally and lights PLAYER here.
        static final String[] LABELS = new String[]{"VOLUME", "EQUALIZER", "PRESETS", "PLAYER"};
        static final String[] ICONS = new String[]{"volume_up", "eq_sliders", "layers", "library_music"};
        static final int COUNT = LABELS.length;

        private final float d;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private int selected;
        private Listener listener;
        private final Paint txt;
        private final Paint sep = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);

        TabBar(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            txt = ProTheme.textPaint(ctx, 15f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0.14f);
            sep.setColor(0x33FFFFFF);
            sep.setStrokeWidth(d);
            line.setStrokeCap(Paint.Cap.ROUND);
            setClickable(true);
        }

        void setListener(Listener l) { listener = l; }

        void setAccent(int c) {
            if (accent != c) { accent = c; invalidate(); }
        }

        void setSelected(int i) {
            if (selected != i) { selected = i; invalidate(); }
        }

        int getSelectedTab() { return selected; }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            // 2026-12-11: 48dp instead of 58dp so more of each page fits.
            // setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(58 * d));
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(48 * d));
        }

        @Override
        protected void onDraw(Canvas c) {
            // 2026-12-07: four tabs; when icon + label no longer fit side by side, stack them.
            // float w = getWidth() / 3f;
            float w = getWidth() / (float) COUNT;
            float y = getHeight() / 2f - 2 * d;
            // scale the label down on narrow screens so icon + label always fit a third
            float base = txt.getTextSize();
            float fit = 1f;
            for (String s : LABELS) {
                float need = 30 * d + txt.measureText(s);
                fit = Math.min(fit, (w - 14 * d) / need);
            }
            boolean stacked = fit < 0.8f;
            float sfit = 1f;
            if (stacked) {
                for (String s : LABELS) sfit = Math.min(sfit, (w - 10 * d) / (txt.measureText(s) * 0.8f));
                txt.setTextSize(base * 0.8f * Math.min(1f, sfit));
            } else {
                txt.setTextSize(base * Math.max(0.6f, fit));
            }
            float icon = stacked ? 21 * d : 24 * d * Math.max(0.7f, fit);
            // for (int i = 0; i < 3; i++) {
            for (int i = 0; i < COUNT; i++) {
                // boolean on = i == selected;
                boolean on = i == Math.min(selected, COUNT - 1);
                int col = on ? ProTheme.lighten(accent, 0.2f) : ProTheme.TEXT_DIM;
                float tw = txt.measureText(LABELS[i]);
                txt.setColor(col);
                if (stacked) {
                    float cx = w * i + w / 2f;
                    // 2026-12-11: nudged for the 48dp row so the label clears the underline.
                    // ProIcons.draw(c, ICONS[i], cx, y - 8 * d, icon, on ? accent : ProTheme.TEXT_DIM);
                    // c.drawText(LABELS[i], cx - tw / 2f, y + 12 * d + txt.getTextSize() * 0.36f, txt);
                    ProIcons.draw(c, ICONS[i], cx, y - 9 * d, icon, on ? accent : ProTheme.TEXT_DIM);
                    c.drawText(LABELS[i], cx - tw / 2f, y + 10 * d + txt.getTextSize() * 0.36f, txt);
                } else {
                    float total = icon + 10 * d + tw;
                    float x0 = w * i + (w - total) / 2f;
                    ProIcons.draw(c, ICONS[i], x0 + icon / 2f, y, icon, on ? accent : ProTheme.TEXT_DIM);
                    c.drawText(LABELS[i], x0 + icon + 10 * d, y + txt.getTextSize() * 0.36f, txt);
                }
                if (i > 0) c.drawLine(w * i, y - 14 * d, w * i, y + 14 * d, sep);
                if (on) {
                    float lx0 = w * i + w * 0.12f, lx1 = w * (i + 1) - w * 0.12f, ly = getHeight() - 5 * d;
                    line.setColor(ProTheme.alpha(accent, 170));
                    line.setStrokeWidth(6 * d);
                    line.setMaskFilter(new BlurMaskFilter(6 * d, BlurMaskFilter.Blur.NORMAL));
                    c.drawLine(lx0, ly, lx1, ly, line);
                    line.setMaskFilter(null);
                    line.setColor(ProTheme.lighten(accent, 0.3f));
                    line.setStrokeWidth(3 * d);
                    c.drawLine(lx0, ly, lx1, ly, line);
                }
            }
            txt.setTextSize(base);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) return true;
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                // int i = Math.max(0, Math.min(2, (int) (e.getX() / (getWidth() / 3f))));
                int i = Math.max(0, Math.min(COUNT - 1, (int) (e.getX() / (getWidth() / (float) COUNT))));
                if (i != selected) {
                    UiStyle.hapticTick(this, getContext());
                    selected = i;
                    invalidate();
                    if (listener != null) listener.onTab(i);
                }
            }
            return true;
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setText("Tabs, " + LABELS[selected].toLowerCase(java.util.Locale.US) + " selected");
        }
    }

    // =====================================================================================
    // Toggle card: icon + title, steel switch, value line (Bass / Treble / Compressor / Limiter)
    // =====================================================================================
    static class ToggleCard extends android.widget.LinearLayout {
        final SteelSwitchView toggle;
        private final TextView value;
        private final TitleRow titleRow;
        private final MetalPanelDrawable bg;

        ToggleCard(Context ctx, String icon, String title) {
            super(ctx);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_HORIZONTAL);
            float d = ProTheme.dp(ctx, 1f);
            bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 12, EqStore.DEFAULT_UI_ACCENT);
            setBackground(bg);
            int p = Math.round(8 * d);
            // setPadding(p, Math.round(10 * d), p, Math.round(10 * d));
            // 2026-12-12: no side padding ("Just kill the margins."). On a 360 dp wide screen the card's
            // inside was about 58 dp, narrower than the 66 dp switch, so its round ends were cut off.
            // The switch now gets the card's full width; the title and value keep their old 8 dp inset.
            setPadding(0, Math.round(10 * d), 0, Math.round(10 * d));
            setClipToPadding(false);
            setClipChildren(false);
            int inset = p;
            titleRow = new TitleRow(ctx, icon, title);
            // addView(titleRow, new LayoutParams(LayoutParams.MATCH_PARENT, Math.round(26 * d)));
            LayoutParams trp = new LayoutParams(LayoutParams.MATCH_PARENT, Math.round(26 * d));
            trp.leftMargin = trp.rightMargin = inset;
            addView(titleRow, trp);
            toggle = new SteelSwitchView(ctx);
            LayoutParams tlp = new LayoutParams(Math.round(66 * d), Math.round(34 * d));
            tlp.topMargin = Math.round(6 * d);
            addView(toggle, tlp);
            // value = new TextView(ctx);
            // 2026-12-11: one line always; text shrinks from 15sp down to 10sp to fit the card
            // ("Unavailable" broke across two lines on Compressor and Limiter).
            value = new TextView(ctx) {
                @Override protected void onMeasure(int widthSpec, int heightSpec) {
                    int avail = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
                    if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED && avail > 0) {
                        float sp = getResources().getDisplayMetrics().scaledDensity;
                        float px = 15f * sp, min = 10f * sp;
                        android.text.TextPaint fit = new android.text.TextPaint(getPaint());
                        fit.setTextSize(px);
                        String text = getText().toString();
                        while (px > min && fit.measureText(text) > avail) {
                            px = Math.max(min, px - 0.5f * sp);
                            fit.setTextSize(px);
                        }
                        if (Math.abs(getTextSize() - px) > 0.1f)
                            setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px);
                    }
                    super.onMeasure(widthSpec, heightSpec);
                }
            };
            value.setMaxLines(1);
            value.setEllipsize(android.text.TextUtils.TruncateAt.END);
            value.setTextColor(ProTheme.lighten(EqStore.DEFAULT_UI_ACCENT, 0.3f));
            value.setTextSize(15f);
            value.setGravity(Gravity.CENTER);
            value.setTypeface(ProTheme.FACE);
            int vp = Math.round(4 * d);
            // value.setPadding(vp, vp, vp, 0);
            value.setPadding(Math.round(d), vp, Math.round(d), 0);  // 2026-12-11: room for one-line values
            // addView(value, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            LayoutParams vlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            vlp.leftMargin = vlp.rightMargin = inset;
            addView(value, vlp);
            setContentDescription(title);
        }

        void setAccent(int accent, boolean on) {
            bg.setAccent(accent);
            toggle.setAccent(accent);
            titleRow.setAccent(accent);
            value.setTextColor(on ? ProTheme.lighten(accent, 0.3f) : ProTheme.TEXT_DIM);
        }

        void setValueText(String s) { value.setText(s); }

        TextView getValueView() { return value; }

        private static class TitleRow extends View {
            private final String icon;
            private final String title;
            private final Paint p;
            private int accent = EqStore.DEFAULT_UI_ACCENT;
            private final float d;

            TitleRow(Context ctx, String icon, String title) {
                super(ctx);
                this.icon = icon;
                this.title = title;
                d = ProTheme.dp(ctx, 1f);
                p = ProTheme.textPaint(ctx, 12f, ProTheme.TEXT, ProTheme.FACE, 0.04f);
            }

            void setAccent(int c) { accent = c; invalidate(); }

            @Override
            protected void onDraw(Canvas c) {
                float ic = 18 * d;
                float size = p.getTextSize();
                // shrink to fit narrow cards ("COMPRESSOR"); past 20 % the icon gives up its room
                float tw = p.measureText(title);
                float avail = getWidth() - ic - 6 * d;
                boolean showIcon = tw * 0.8f <= avail;
                if (!showIcon) { ic = 0f; avail = getWidth(); }
                if (tw > avail) p.setTextSize(size * avail / tw);
                tw = p.measureText(title);
                float gap = showIcon ? 6 * d : 0f;
                float total = ic + gap + tw;
                float x0 = (getWidth() - total) / 2f;
                float cy = getHeight() / 2f;
                if (showIcon) ProIcons.draw(c, icon, x0 + ic / 2f, cy, ic, ProTheme.lighten(accent, 0.25f));
                c.drawText(title, x0 + ic + gap, cy + p.getTextSize() * 0.36f, p);
                p.setTextSize(size);
            }
        }
    }

    // =====================================================================================
    // Genre card (Presets tab): medallion icon, title, favorite star, mini preset curve
    // =====================================================================================
    static class GenreCard extends View {
        interface Listener {
            void onPick(EqStore.EqPreset p);
            void onStar(EqStore.EqPreset p);
            void onLong(EqStore.EqPreset p, View anchor);
        }

        private EqStore.EqPreset preset;
        private String icon;
        private Bitmap art;
        private boolean selected;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private Listener listener;
        private final float d;
        private final MetalPanelDrawable bg;
        private final Paint title;
        private final Paint medal = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint sep = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private boolean longFired;
        private final Runnable longPress = () -> {
            longFired = true;
            if (listener != null && preset != null) listener.onLong(preset, this);
        };

        GenreCard(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            // 2026-12-12: the card face fills the whole card, so neighbours touch and the face is bigger
            // (owner: "If they are bigger they will be prettier."). Old:
            // bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 12, accent, 4);
            // 2026-12-13: face slimmed 2 dp on every side, so the chosen card's glow shows between the
            // cards ("We may need to slim them a few pixels."). Old:
            // bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 12, accent, 4).flush();
            bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 12, accent, 4).inset(PRESET_SLIM_DP);
            // 2026-12-13: big halo on the chosen card; no elevation shadow when it is lifted over its neighbours.
            bg.haloDp(PRESET_HALO_DP);
            setOutlineProvider(null);
            setBackground(bg);
            // 2026-12-11: a little less letter spacing so more names fit at the shared size.
            // title = ProTheme.textPaint(ctx, 13f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0.14f);
            title = ProTheme.textPaint(ctx, 13f, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0.06f);
            sep.setColor(0x30FFFFFF);
            sep.setStrokeWidth(d);
            setClickable(true);
        }

        void bind(EqStore.EqPreset p, String iconName, Bitmap painted, boolean isSelected, int accentColor) {
            preset = p;
            icon = iconName;
            art = painted;
            selected = isSelected;
            accent = accentColor;
            bg.setAccent(accentColor);
            // 2026-12-13: the chosen card has a soft halo and no accent line.
            // bg.haloOnly(isSelected);
            // bg.glow(isSelected ? 1f : 0f);
            // 2026-12-13: cards not chosen keep a faint halo ("All buttons?").
            bg.haloOnly(true);
            bg.haloDp(isSelected ? PRESET_HALO_DP : MetalPanelDrawable.HALO_DP);  // faint and short when not chosen
            bg.glow(isSelected ? 1f : ProPlayerViews.REST_GLOW);
            // 2026-12-13: the chosen card draws over the cards around it, so its halo is not hidden.
            // 2026-12-13: the glow comes from behind: the chosen card is drawn first and the cards
            // around it sit on top of its halo ("It should look like it comes from behind the buttons").
            // Old: setTranslationZ(isSelected ? HALO_Z : 0f);
            setTranslationZ(isSelected ? 0f : HALO_Z);
            setContentDescription(p.name + (p.favorite ? ", favorite" : "") + (isSelected ? ", active" : ""));
            // invalidate();
            invalidateHalo(this);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            // 2026-12-13: the halo reaches past the card ("should not be cut off by box areas").
            unclipParents(this);
            // Old: if (selected) liftParent(this);
            // 2026-12-13: rows without the chosen card sit above the row that has it.
            if (getParent() instanceof android.view.ViewGroup) {
                android.view.ViewGroup row = (android.view.ViewGroup) getParent();
                boolean rowHasChosen = false;
                for (int i = 0; i < row.getChildCount(); i++) {
                    View k = row.getChildAt(i);
                    if (k instanceof GenreCard && ((GenreCard) k).selected) rowHasChosen = true;
                }
                if (rowHasChosen) sinkParent(this); else liftParent(this);
            }
            if (selected) HaloSpill.attach(this, bg, 2);
        }

        @Override
        protected void onDetachedFromWindow() {
            HaloSpill.detach(this);
            super.onDetachedFromWindow();
        }

        void setListener(Listener l) { listener = l; }

        // 2026-12-11: every card in one grid shares one title size, the smallest that fits all of
        // their names (down to 68% of the normal size); a name still too long ends in "...".
        private java.util.List<String> group;

        void setTitleGroup(java.util.List<String> names) { group = names; invalidate(); }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            // 2026-12-11: preset cards 60dp instead of 76dp.
            // setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(76 * d));
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(60 * d));
        }

        private float starX() { return getWidth() - 20 * d; }
        // private float starY() { return 24 * d; }
        private float starY() { return Math.min(24 * d, getHeight() * 0.32f); }

        @Override
        protected void onDraw(Canvas c) {
            if (preset == null) return;
            float pad = 4 * d;
            float h = getHeight() - pad * 2;
            float mr = Math.min(h * 0.34f, 24 * d);
            float mx = pad + 10 * d + mr, my = getHeight() / 2f;
            // medallion: dark steel disc with a bronze-lit rim in the accent color
            medal.setShader(new RadialGradient(mx - mr * 0.3f, my - mr * 0.35f, mr * 1.3f,
                    new int[]{0xFF4A4540, 0xFF1E1C1A, 0xFF0E0D0C}, null, Shader.TileMode.CLAMP));
            c.drawCircle(mx, my, mr, medal);
            medal.setShader(null);
            medal.setStyle(Paint.Style.STROKE);
            medal.setStrokeWidth(1.6f * d);
            // 2026-12-13: on the chosen card the rim, the icon and the mini curve light up too
            // (owner: "the icon and the settings envelope will light up a little too").
            // 2026-12-13: every preset lights up ("Maybe better to light them all up to look pretty."). Old:
            // if (selected) {
            if (selected || LIGHT_ALL_PRESETS) {
                medal.setColor(ProTheme.alpha(accent, 200));
                medal.setStrokeWidth(3f * d);
                medal.setMaskFilter(new android.graphics.BlurMaskFilter(4f * d, android.graphics.BlurMaskFilter.Blur.NORMAL));
                c.drawCircle(mx, my, mr - d, medal);
                medal.setMaskFilter(null);
                medal.setStrokeWidth(1.6f * d);
                medal.setColor(ProTheme.lighten(accent, 0.3f));
                c.drawCircle(mx, my, mr - d, medal);
                medal.setStyle(Paint.Style.FILL);
                medal.setShader(new RadialGradient(mx, my, mr * 0.9f,
                        new int[]{ProTheme.alpha(accent, 90), ProTheme.alpha(accent, 0)}, null, Shader.TileMode.CLAMP));
                c.drawCircle(mx, my, mr * 0.9f, medal);
                medal.setShader(null);
            } else {
            // 2026-12-13: dimmer when not chosen. Old:
            // medal.setColor(ProTheme.alpha(ProTheme.lighten(accent, 0.2f), 170));
            medal.setColor(ProTheme.alpha(ProTheme.lighten(accent, 0.2f), 110));
            c.drawCircle(mx, my, mr - d, medal);
            }
            medal.setStyle(Paint.Style.FILL);
            if (art != null) {
                box.set(mx - mr * 0.86f, my - mr * 0.86f, mx + mr * 0.86f, my + mr * 0.86f);
                medal.setAlpha(selected || LIGHT_ALL_PRESETS ? 255 : SpectrumBarsView.DIM_ALPHA);
                c.drawBitmap(art, null, box, medal);
                medal.setAlpha(255);
            } else if (icon != null) {
                // Old: ProIcons.draw(c, icon, mx, my, mr * 1.25f, ProTheme.lighten(accent, 0.35f));
                // 2026-12-13: dimmer when not chosen.
                ProIcons.draw(c, icon, mx, my, mr * 1.25f, selected || LIGHT_ALL_PRESETS ? ProTheme.lighten(accent, 0.6f)
                        : ProTheme.alpha(ProTheme.lighten(accent, 0.2f), SpectrumBarsView.DIM_ALPHA));
            }
            float sx = mx + mr + 9 * d;
            c.drawLine(sx, my - h * 0.32f, sx, my + h * 0.32f, sep);
            // title and star
            float tx = sx + 10 * d;
            float avail = starX() - 14 * d - tx;
            float size = title.getTextSize();
            String name = preset.name.toUpperCase(java.util.Locale.US);
            // float tw = title.measureText(preset.name.toUpperCase(java.util.Locale.US));
            // if (tw > avail && avail > 0) title.setTextSize(size * avail / tw);
            // c.drawText(preset.name.toUpperCase(java.util.Locale.US), tx, starY() + title.getTextSize() * 0.36f, title);
            if (avail > 0) {
                float scale = 1f;
                java.util.List<String> names = group != null ? group : java.util.Collections.singletonList(preset.name);
                for (String n : names) {
                    float w = title.measureText(n.toUpperCase(java.util.Locale.US));
                    if (w > avail) scale = Math.min(scale, avail / w);
                }
                title.setTextSize(size * Math.max(0.68f, scale));
                name = android.text.TextUtils.ellipsize(name, new android.text.TextPaint(title), avail,
                        android.text.TextUtils.TruncateAt.END).toString();
            }
            c.drawText(name, tx, starY() + title.getTextSize() * 0.36f, title);
            title.setTextSize(size);
            ProIcons.draw(c, preset.favorite ? "star_fill" : "star", starX(), starY(), 19 * d,
                    preset.favorite ? accent : ProTheme.TEXT_DIM);
            box.set(tx, my - 2 * d, getWidth() - pad - 10 * d, getHeight() - pad - 10 * d);
            // Old: SpectrumBarsView.drawMini(c, box, preset.bands10, accent, d);
            // 2026-12-13: lit on every preset. Old: ... drawMini(..., selected);
            SpectrumBarsView.drawMini(c, box, preset.bands10, accent, d, selected || LIGHT_ALL_PRESETS);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    longFired = false;
                    setPressed(true);
                    postDelayed(longPress, 500);
                    return true;
                case MotionEvent.ACTION_UP:
                    removeCallbacks(longPress);
                    setPressed(false);
                    if (longFired || listener == null || preset == null) return true;
                    UiStyle.hapticTick(this, getContext());
                    if (Math.abs(e.getX() - starX()) < 24 * d && e.getY() < starY() + 22 * d) {
                        listener.onStar(preset);
                    } else {
                        listener.onPick(preset);
                    }
                    performClick();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    removeCallbacks(longPress);
                    setPressed(false);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (e.getX() < 0 || e.getY() < 0 || e.getX() > getWidth() || e.getY() > getHeight()) {
                        removeCallbacks(longPress);
                    }
                    return true;
                default:
                    return true;
            }
        }

        @Override
        public boolean performClick() { return super.performClick(); }
    }

    // =====================================================================================
    // Preset row (USER PRESETS & FAVORITES): star, name, subtitle, mini curve, overflow
    // =====================================================================================
    static class PresetRow extends View {
        interface Listener {
            void onPick(EqStore.EqPreset p);
            void onStar(EqStore.EqPreset p);
            void onMore(EqStore.EqPreset p, View anchor);
        }

        private EqStore.EqPreset preset;
        private String subtitle = "";
        private boolean selected;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private Listener listener;
        private final float d;
        private final MetalPanelDrawable bg;
        private final Paint name;
        private final Paint sub;
        private final RectF box = new RectF();

        PresetRow(Context ctx) {
            super(ctx);
            d = ProTheme.dp(ctx, 1f);
            // 2026-12-12: the row face fills the whole row, so rows touch and the face is bigger. Old:
            // bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 12, accent, 3);
            // 2026-12-13: face slimmed 2 dp on every side, as the preset cards. Old:
            // bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 12, accent, 3).flush();
            bg = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 12, accent, 3).inset(PRESET_SLIM_DP);
            // 2026-12-13: big halo on the chosen row, drawn over the rows around it.
            bg.haloDp(PRESET_HALO_DP);
            setOutlineProvider(null);
            setBackground(bg);
            name = ProTheme.textPaint(ctx, 15.5f, ProTheme.TEXT, ProTheme.FACE_ITALIC, 0f);
            sub = ProTheme.textPaint(ctx, 11.5f, ProTheme.TEXT_DIM, ProTheme.FACE_ITALIC, 0f);
            setClickable(true);
        }

        void bind(EqStore.EqPreset p, String subtitleText, boolean isSelected, int accentColor) {
            preset = p;
            subtitle = subtitleText != null ? subtitleText : "";
            selected = isSelected;
            accent = accentColor;
            bg.setAccent(accentColor);
            // 2026-12-13: the chosen card has a soft halo and no accent line.
            // bg.haloOnly(isSelected);
            bg.haloOnly(true);  // 2026-12-13: faint halo on rows not chosen ("All buttons?")
            // 2026-12-13: full strength (owner: "The presets don't show much light at all."). Old: 0.9f.
            // bg.glow(isSelected ? 0.9f : 0f);
            // bg.glow(isSelected ? 1f : 0f);
            bg.haloDp(isSelected ? PRESET_HALO_DP : MetalPanelDrawable.HALO_DP);  // faint and short when not chosen
            bg.glow(isSelected ? 1f : ProPlayerViews.REST_GLOW);
            // 2026-12-13: glow from behind, rows around it on top. Old: setTranslationZ(isSelected ? HALO_Z : 0f);
            setTranslationZ(isSelected ? 0f : HALO_Z);
            setContentDescription(p.name + ", " + subtitle + (isSelected ? ", active" : ""));
            // invalidate();
            invalidateHalo(this);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            unclipParents(this);
            if (selected) HaloSpill.attach(this, bg, 1);
        }

        @Override
        protected void onDetachedFromWindow() {
            HaloSpill.detach(this);
            super.onDetachedFromWindow();
        }

        void setListener(Listener l) { listener = l; }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(62 * d));
        }

        private float moreX() { return getWidth() - 26 * d; }

        @Override
        protected void onDraw(Canvas c) {
            if (preset == null) return;
            float cy = getHeight() / 2f;
            ProIcons.draw(c, preset.favorite ? "star_fill" : "star", 32 * d, cy, 24 * d,
                    preset.favorite ? accent : ProTheme.TEXT_DIM);
            float tx = 60 * d;
            float curveL = getWidth() * 0.56f;
            String n = TextUtils.ellipsize(preset.name, new android.text.TextPaint(name),
                    curveL - tx - 8 * d, TextUtils.TruncateAt.END).toString();
            c.drawText(n, tx, cy - 1 * d, name);
            String s = TextUtils.ellipsize(subtitle, new android.text.TextPaint(sub),
                    curveL - tx - 8 * d, TextUtils.TruncateAt.END).toString();
            c.drawText(s, tx, cy + sub.getTextSize() + 2 * d, sub);
            box.set(curveL, cy - 9 * d, moreX() - 22 * d, cy + 11 * d);
            // 2026-12-13: the chosen row's mini curve lights up too. Old:
            // SpectrumBarsView.drawMini(c, box, preset.bands10, accent, d);
            // 2026-12-13: lit on every preset. Old: ... drawMini(..., selected);
            SpectrumBarsView.drawMini(c, box, preset.bands10, accent, d, selected || LIGHT_ALL_PRESETS);
            ProIcons.draw(c, "more_vert", moreX(), cy, 24 * d, ProTheme.TEXT);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { setPressed(true); return true; }
            if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) { setPressed(false); return true; }
            if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
            setPressed(false);
            if (listener == null || preset == null) return true;
            UiStyle.hapticTick(this, getContext());
            if (e.getX() < 54 * d) listener.onStar(preset);
            else if (e.getX() > moreX() - 26 * d) listener.onMore(preset, this);
            else listener.onPick(preset);
            performClick();
            return true;
        }

        @Override
        public boolean performClick() { return super.performClick(); }
    }

    // =====================================================================================
    // Metal button with an icon and a spaced label (SAVE, RESET, ADD PRESET, A-Z, filter)
    // =====================================================================================
    static TextView metalButton(Context ctx, String icon, String label, int accent, float textSp, float radiusDp) {
        TextView b = new TextView(ctx);
        float d = ProTheme.dp(ctx, 1f);
        b.setText(label);
        b.setAllCaps(true);
        b.setTextSize(textSp);
        b.setLetterSpacing(0.16f);
        b.setTypeface(ProTheme.FACE_MEDIUM);
        b.setTextColor(ProTheme.TEXT);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        // b.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, radiusDp, accent));
        // 2026-12-13: every button has the faint halo at rest, no accent line (owner: "Can we have the
        // faint glow around the other buttons too? All buttons?").
        b.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, radiusDp, accent)
                .haloOnly(true).glow(ProPlayerViews.REST_GLOW));
        b.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { unclipParents(v); }
            @Override public void onViewDetachedFromWindow(View v) { }
        });
        int px = Math.round(14 * d), py = Math.round(10 * d);
        b.setPadding(px, py, px, py);
        if (icon != null) {
            android.graphics.drawable.Drawable ic = ProIcons.drawable(icon, ProTheme.TEXT, Math.round(22 * d));
            ic.setBounds(0, 0, Math.round(22 * d), Math.round(22 * d));
            b.setCompoundDrawables(ic, null, null, null);
            b.setCompoundDrawablePadding(Math.round((label == null || label.isEmpty()) ? 0 : 10 * d));
        }
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    /**
     * 2026-12-14: a ScrollView that never draws outside its own window. Its parents are unclipped so
     * button halos can spread, and a plain ScrollView then drew the part scrolled off its top over
     * the controls above it (owner: "Settings panel sticks in front of player."). Clipped top and
     * bottom only, so halos at the sides still show.
     */
    /**
     * 2026-12-14: clips {@code c} to {@code v}'s own top and bottom (sides left open for halos). For
     * scrolling views whose parents are unclipped, so content scrolled past an edge stays inside.
     */
    static void clipToOwnHeight(View v, Canvas c) {
        int w = v.getWidth();
        c.clipRect(v.getScrollX() - w, v.getScrollY(), v.getScrollX() + 2 * w, v.getScrollY() + v.getHeight());
    }

    static class ClipScrollView extends android.widget.ScrollView {
        ClipScrollView(android.content.Context ctx) { super(ctx); }

        @Override public void draw(Canvas c) {
            int save = c.save();
            int w = getWidth();
            c.clipRect(getScrollX() - w, getScrollY(), getScrollX() + 2 * w, getScrollY() + getHeight());
            super.draw(c);
            c.restoreToCount(save);
        }
    }

    /**
     * 2026-12-13: lets a button's soft halo draw past its edges. Up to three parents stop clipping
     * their children; a scrolling list or scroll view is never changed, so it still clips its own area.
     */
    static void unclipParents(View v) {
        android.view.ViewParent p = v.getParent();
        for (int n = 0; n < 3 && p instanceof android.view.ViewGroup; n++) {
            android.view.ViewGroup g = (android.view.ViewGroup) p;
            if (g instanceof android.widget.AbsListView || g instanceof android.widget.ScrollView
                    || g instanceof android.widget.HorizontalScrollView
                    || g.getClass().getName().contains("RecyclerView")) break;
            g.setClipChildren(false);
            g.setClipToPadding(false);
            p = g.getParent();
        }
    }

    /**
     * 2026-12-13: every preset card and row has the lit icon, ring and curve; only the chosen one
     * has the halo. Owner: "Maybe better to light them all up to look pretty." (was: only the chosen
     * one lit, the others dimmed). Set false to go back to that.
     */
    static final boolean LIGHT_ALL_PRESETS = true;

    /** 2026-12-13: how far a chosen preset card's or row's halo reaches, in dp. */
    // 2026-12-13: smaller ("Less halo."). Old:
    // static final float PRESET_HALO_DP = 28f;
    static final float PRESET_HALO_DP = 18f;
    /** 2026-12-13: clear space on every side of a preset card's or row's face, in dp. */
    // 2026-12-13: "A little less." Old: 2f.
    // static final float PRESET_SLIM_DP = 2f;
    static final float PRESET_SLIM_DP = 1.5f;
    /** 2026-12-13: lift (no shadow) that puts a lit view above its touching neighbours. */
    static final float HALO_Z = 2f;

    /** 2026-12-13: lifts a lit view's row over the rows around it, so the halo shows on every side. */
    static void liftParent(View v) {
        if (!(v.getParent() instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup g = (android.view.ViewGroup) v.getParent();
        if (g instanceof android.widget.AbsListView || g instanceof android.widget.ScrollView
                || g instanceof android.widget.HorizontalScrollView) return;
        g.setOutlineProvider(null);
        g.setTranslationZ(HALO_Z);
    }

    /** 2026-12-13: puts a view's row back at the bottom, so the rows around it cover its halo. */
    static void sinkParent(View v) {
        if (!(v.getParent() instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup g = (android.view.ViewGroup) v.getParent();
        if (g instanceof android.widget.AbsListView || g instanceof android.widget.ScrollView
                || g instanceof android.widget.HorizontalScrollView) return;
        g.setOutlineProvider(null);
        g.setTranslationZ(0f);
    }

    /**
     * 2026-12-13: the faint part of a chosen preset's halo that shows over the cards around it, as light
     * spilling from behind them ("it shouldn't so dramatically over shine the neighboring buttons").
     * The strong halo is drawn behind the neighbours by the card itself; this drawable sits in an
     * ancestor's overlay, over the neighbours, at {@link #SPILL} strength.
     */
    static final class HaloSpill extends android.graphics.drawable.Drawable {
        /** Strength of the light over the neighbouring cards, 0..1. */
        // 2026-12-13: a little stronger bleed over the neighbours ("Let me see a little stronger"). Old:
        // static final float SPILL = 0.35f;
        static final float SPILL = 0.55f;
        private final View card;
        private final MetalPanelDrawable panel;
        private final android.view.ViewGroup host;
        private final View.OnLayoutChangeListener follow;

        private HaloSpill(View card, MetalPanelDrawable panel, android.view.ViewGroup host) {
            this.card = card;
            this.panel = panel;
            this.host = host;
            this.follow = (v, l, t, r, b, ol, ot, or, ob) -> place();
        }

        static void attach(View card, MetalPanelDrawable panel, int levelsUp) {
            detach(card);
            android.view.ViewParent p = card.getParent();
            for (int i = 1; i < levelsUp && p != null; i++) p = p.getParent();
            if (!(p instanceof android.view.ViewGroup)) return;
            HaloSpill s = new HaloSpill(card, panel, (android.view.ViewGroup) p);
            card.setTag(R.id.halo_spill, s);
            // A container with no background may skip its own draw pass, and its overlay with it.
            s.host.setWillNotDraw(false);
            s.host.getOverlay().add(s);
            card.addOnLayoutChangeListener(s.follow);
            s.host.addOnLayoutChangeListener(s.follow);
            s.place();
        }

        static void detach(View card) {
            Object o = card.getTag(R.id.halo_spill);
            if (!(o instanceof HaloSpill)) return;
            HaloSpill s = (HaloSpill) o;
            s.host.getOverlay().remove(s);
            card.removeOnLayoutChangeListener(s.follow);
            s.host.removeOnLayoutChangeListener(s.follow);
            card.setTag(R.id.halo_spill, null);
        }

        private void place() {
            android.graphics.Rect r = new android.graphics.Rect(0, 0, card.getWidth(), card.getHeight());
            try {
                host.offsetDescendantRectToMyCoords(card, r);
            } catch (IllegalArgumentException notInside) {
                return;
            }
            setBounds(r);
            invalidateSelf();
            host.invalidate();
        }

        @Override public void draw(Canvas c) {
            if (getBounds().isEmpty()) return;
            panel.drawHalo(c, getBounds(), SPILL);
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** 2026-12-13: a halo past a view's edge is repainted with its parent, so none is left behind. */
    static void invalidateHalo(View v) {
        v.invalidate();
        if (v.getParent() instanceof View) ((View) v.getParent()).invalidate();
    }

    /** Re-tint a metal button made by {@link #metalButton}. */
    static void tintButton(TextView b, int accent, float glow) {
        if (b.getBackground() instanceof MetalPanelDrawable) {
            MetalPanelDrawable m = (MetalPanelDrawable) b.getBackground();
            m.setAccent(accent);
            // m.glow(glow);
            // 2026-12-13: halo only, never below the faint rest glow ("All buttons?").
            m.haloOnly(true);
            m.glow(Math.max(glow, ProPlayerViews.REST_GLOW));
            invalidateHalo(b);
        } else if (b.getBackground() instanceof SteelButtonDrawable) {
            // 2026-12-13: round steel button (EQ Link).
            // ((SteelButtonDrawable) b.getBackground()).set(accent, glow);
            ((SteelButtonDrawable) b.getBackground()).set(accent, Math.max(glow, ProPlayerViews.REST_GLOW));
            invalidateHalo(b);
        }
    }

    /**
     * 2026-12-13: small round button in the spun-steel finish of the knobs, with a soft accent halo
     * while on (owner: "Make the link button in the EQ metal, not black."). The halo reaches past the
     * view, so the button's parents are unclipped when it is attached.
     */
    static final class SteelButtonDrawable extends android.graphics.drawable.Drawable {
        private final Context ctx;
        private final float dpUnit;
        private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int accent;
        private float glow;

        /** 2026-12-13: how much wider the Link halo reaches while on. */
        static final float LINK_ON_HALO = 1.6f;

        SteelButtonDrawable(Context ctx, int accent) {
            this.ctx = ctx;
            this.dpUnit = ProTheme.dp(ctx, 1f);
            this.accent = accent;
            rim.setStyle(Paint.Style.STROKE);
        }

        void set(int accent, float glow) {
            this.accent = accent;
            this.glow = Math.max(0f, Math.min(1f, glow));
            invalidateSelf();
        }

        @Override public void draw(Canvas c) {
            android.graphics.Rect b = getBounds();
            if (b.isEmpty()) return;
            float cx = b.exactCenterX(), cy = b.exactCenterY();
            float r = Math.min(b.width(), b.height()) / 2f - dpUnit;
            if (r <= 0f) return;
            if (glow > 0f) {
                int haloSave = c.save();  // 2026-12-14: halo kept off other buttons
                MetalPanelDrawable.clipOutOtherButtons(c, this);
                halo.setStyle(Paint.Style.FILL);
                // halo.setColor(ProTheme.alpha(accent, (int) (235 * glow)));
                // 2026-12-13: more glow on Link (owner: "The link button needs more glow."): full alpha,
                // the wide pass twice, then a tight pass at the edge, like the chosen preset card.
                // ("Like when it's active it needs a lot more."): at rest one pass like every other button;
                // when on, a halo twice as wide drawn twice, then a tight bright pass at the rim.
                boolean on = glow > ProPlayerViews.REST_GLOW + 0.05f;
                halo.setColor(ProTheme.alpha(accent, (int) (255 * glow)));
                halo.setMaskFilter(new android.graphics.BlurMaskFilter(
                        dpUnit * MetalPanelDrawable.HALO_DP * (on ? LINK_ON_HALO : 1f),
                        android.graphics.BlurMaskFilter.Blur.OUTER));
                c.drawCircle(cx, cy, r, halo);
                if (on) {
                    c.drawCircle(cx, cy, r, halo);
                    c.drawCircle(cx, cy, r, halo);
                    halo.setMaskFilter(new android.graphics.BlurMaskFilter(dpUnit * MetalPanelDrawable.HALO_DP * 0.6f,
                            android.graphics.BlurMaskFilter.Blur.OUTER));
                    c.drawCircle(cx, cy, r, halo);
                    c.drawCircle(cx, cy, r, halo);
                }
                halo.setMaskFilter(null);
                c.restoreToCount(haloSave);  // 2026-12-14
            }
            ProTheme.drawSteel(c, ctx, cx, cy, r, false);
            rim.setStrokeWidth(dpUnit * 1.2f);
            rim.setColor(ProTheme.EDGE_DARK);
            c.drawCircle(cx, cy, r, rim);
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    // =====================================================================================
    // 2026-12-13: color wheel for the Accent Color buttons (owner: "we still don't have any kind
    // of color wheel or rainbow on the button for Accent Color in Settings"). Drawn in code in the
    // brushed-metal style: dark steel bezel, a full-hue rainbow ring at the hue slider's saturation
    // and brightness, a sunken steel well and a center jewel in the current accent.
    // =====================================================================================
    static final class AccentWheelDrawable extends android.graphics.drawable.Drawable {
        private final int size;
        private final Paint bezel = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint well = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint jewel = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint jewelGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int accent;
        private android.graphics.Rect shaded;

        AccentWheelDrawable(Context ctx, int accent, float sizeDp) {
            size = Math.round(ProTheme.dp(ctx, sizeDp));
            this.accent = 0xFF000000 | accent;
            line.setStyle(Paint.Style.STROKE);
            jewelGlow.setMaskFilter(new BlurMaskFilter(Math.max(1f, size * 0.09f), BlurMaskFilter.Blur.NORMAL));
            setBounds(0, 0, size, size);
        }

        void setAccent(int c) {
            c |= 0xFF000000;
            if (c != accent) { accent = c; invalidateSelf(); }
        }

        private void shade(android.graphics.Rect b) {
            if (b.equals(shaded)) return;
            shaded = new android.graphics.Rect(b);
            float cx = b.exactCenterX(), cy = b.exactCenterY(), r = Math.min(b.width(), b.height()) / 2f;
            bezel.setShader(new android.graphics.LinearGradient(cx, cy - r, cx, cy + r,
                    new int[]{ProTheme.METAL_LIGHT, ProTheme.METAL, ProTheme.EDGE_DARK}, null, Shader.TileMode.CLAMP));
            int[] hues = new int[13];
            for (int i = 0; i < hues.length; i++) hues[i] = HueSliderView.colorForHue(i * 30f);
            android.graphics.SweepGradient sg = new android.graphics.SweepGradient(cx, cy, hues, null);
            // Red at the top, hues going clockwise.
            android.graphics.Matrix m = new android.graphics.Matrix();
            m.setRotate(-90f, cx, cy);
            sg.setLocalMatrix(m);
            ring.setShader(sg);
            well.setShader(new RadialGradient(cx, cy - r * 0.15f, r * 0.5f,
                    new int[]{ProTheme.METAL, ProTheme.INSET}, null, Shader.TileMode.CLAMP));
        }

        @Override public void draw(Canvas c) {
            android.graphics.Rect b = getBounds();
            if (b.isEmpty()) return;
            shade(b);
            float cx = b.exactCenterX(), cy = b.exactCenterY(), r = Math.min(b.width(), b.height()) / 2f;
            c.drawCircle(cx, cy, r, bezel);                          // steel bezel
            c.drawCircle(cx, cy, r * 0.86f, ring);                   // rainbow ring
            line.setStrokeWidth(Math.max(1f, r * 0.05f));
            line.setColor(0x66000000);
            c.drawCircle(cx, cy, r * 0.86f, line);                   // ring's outer edge
            c.drawCircle(cx, cy, r * 0.47f, well);                   // sunken well
            line.setColor(0x99000000);
            c.drawCircle(cx, cy, r * 0.47f, line);
            jewelGlow.setColor(ProTheme.alpha(accent, 150));
            c.drawCircle(cx, cy, r * 0.30f, jewelGlow);              // accent glow
            jewel.setColor(accent);
            c.drawCircle(cx, cy, r * 0.25f, jewel);                  // current accent
            line.setColor(0x55FFFFFF);
            line.setStrokeWidth(Math.max(1f, r * 0.04f));
            c.drawCircle(cx, cy, r * 0.25f, line);
        }

        @Override public int getIntrinsicWidth() { return size; }
        @Override public int getIntrinsicHeight() { return size; }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(android.graphics.ColorFilter f) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** 2026-12-13: puts the color wheel on an Accent Color metal button, left of its label. */
    static AccentWheelDrawable addAccentWheel(TextView b, int accent) {
        Context ctx = b.getContext();
        AccentWheelDrawable w = new AccentWheelDrawable(ctx, accent, 26f);
        b.setCompoundDrawablesRelative(w, null, null, null);
        b.setCompoundDrawablePadding(ProTheme.dpi(ctx, 10));
        return w;
    }

    /** 2026-12-13: re-tints the wheel's center to the accent, if the button has one. */
    static void tintAccentWheel(TextView b, int accent) {
        android.graphics.drawable.Drawable[] ds = b.getCompoundDrawablesRelative();
        if (ds[0] instanceof AccentWheelDrawable) ((AccentWheelDrawable) ds[0]).setAccent(accent);
    }

    // =====================================================================================
    // Section title with fading flourish lines: "PRESET LIBRARY", "USER PRESETS & FAVORITES"
    // =====================================================================================
    static class SectionTitle extends View {
        private final String title;
        private final String subtitle;
        private final Paint t;
        private final Paint s;
        private final float d;
        private int accent = EqStore.DEFAULT_UI_ACCENT;
        private final boolean accentLines;

        SectionTitle(Context ctx, String title, String subtitle, float sizeSp, boolean accentLines) {
            super(ctx);
            this.title = title;
            this.subtitle = subtitle;
            this.accentLines = accentLines;
            d = ProTheme.dp(ctx, 1f);
            t = ProTheme.textPaint(ctx, sizeSp, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0.38f);
            t.setTextAlign(Paint.Align.CENTER);
            s = ProTheme.textPaint(ctx, 10.5f, ProTheme.TEXT_DIM, ProTheme.FACE, 0.5f);
            s.setTextAlign(Paint.Align.CENTER);
            setContentDescription(title);
        }

        void setAccent(int c) { accent = c; invalidate(); }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            float h = t.getTextSize() + 18 * d + (subtitle != null ? s.getTextSize() + 8 * d : 0);
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(h));
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f;
            float size = t.getTextSize();
            float tw = t.measureText(title);
            float maxW = getWidth() - 80 * d;
            if (tw > maxW) { t.setTextSize(size * maxW / tw); tw = t.measureText(title); }
            float y = 8 * d + t.getTextSize();
            c.drawText(title, cx, y, t);
            float ly = y - t.getTextSize() * 0.35f;
            int lc = accentLines ? ProTheme.lighten(accent, 0.2f) : 0x66FFFFFF;
            float gap = 18 * d, len = Math.min(110 * d, (getWidth() - tw) / 2f - gap - 6 * d);
            if (len > 8 * d) {
                if (accentLines) {
                    ProTheme.edgeGlow(c, cx - tw / 2f - gap - len / 2f, ly, len / 2f, accent, 0.9f, d);
                    ProTheme.edgeGlow(c, cx + tw / 2f + gap + len / 2f, ly, len / 2f, accent, 0.9f, d);
                } else {
                    ProTheme.fadeLine(c, cx - tw / 2f - gap - len, cx - tw / 2f - gap, ly, lc, d);
                    ProTheme.fadeLine(c, cx + tw / 2f + gap, cx + tw / 2f + gap + len, ly, lc, d);
                }
            }
            t.setTextSize(size);
            if (subtitle != null) c.drawText(subtitle, cx, y + s.getTextSize() + 10 * d, s);
        }
    }
}
