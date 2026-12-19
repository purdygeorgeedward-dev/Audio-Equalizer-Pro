package com.buddyapps.kokerqualizer;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;

/** The Web selector, not a player or an embedded browser. */
final class ProWebDeck {
    private final Activity activity;
    private final LinearLayout view;
    private final TextView back;
    private final TextView status;
    private final TextView access;
    private final SiteGrid grid;
    private final LinearLayout panel;
    private final Tiles tiles = new Tiles();
    private final WebDeckIcons icons;
    private int accent;
    private final EnumMap<WebDeckSites.Category, TextView> categoryButtons =
            new EnumMap<>(WebDeckSites.Category.class);
    private WebDeckSites.Category category = WebDeckSites.Category.ALL;
    private String query = "";

    ProWebDeck(Activity activity, int accent, Runnable showPlayer, Runnable openMediaAccess) {
        this.activity = activity;
        this.accent = accent;
        icons = new WebDeckIcons(activity);
        view = ProPages.column(activity);
        ProPages.tintFrame(view, accent);
        back = ProWidgets.metalButton(activity, null, activity.getString(R.string.web_deck_back),
                accent, 13f, 9);
        back.setAllCaps(false);
        back.setLetterSpacing(0);
        back.setMinHeight(dp(48));
        back.setOnClickListener(v -> showPlayer.run());
        view.addView(back, ProPages.fullWidth(activity, 0));

        EditText search = new EditText(activity);
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setTextColor(ProTheme.TEXT);
        search.setHintTextColor(ProTheme.TEXT_DIM);
        search.setHint(activity.getString(R.string.web_deck_search_hint));
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setMinHeight(dp(44));
        search.setPadding(dp(12), dp(5), dp(12), dp(5));
        search.setBackground(surface(0xff181717, 0xff60534a, 9));
        view.addView(search, ProPages.fullWidth(activity, 4));

        status = ProPages.label(activity, "", 13f, ProTheme.TEXT_DIM, 0);
        status.setSingleLine(false);
        status.setVisibility(View.GONE);
        view.addView(status, ProPages.fullWidth(activity, 2));

        access = ProWidgets.metalButton(activity, null, activity.getString(R.string.web_deck_access),
                accent, 13f, 9);
        access.setAllCaps(false);
        access.setLetterSpacing(0);
        access.setSingleLine(false);
        access.setMinHeight(dp(48));
        access.setVisibility(View.GONE);
        access.setOnClickListener(v -> openMediaAccess.run());
        view.addView(access, ProPages.fullWidth(activity, 4));
        view.addView(categoryView(), ProPages.fullWidth(activity, 4));

        panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClipChildren(true);
        panel.setClipToPadding(true);
        panel.setPadding(dp(8), dp(6), dp(8), dp(8));
        GradientDrawable blackPanel = new GradientDrawable();
        blackPanel.setColor(Color.BLACK);
        blackPanel.setCornerRadius(dp(14));
        panel.setBackground(blackPanel);
        panel.setClipToOutline(true);
        LinearLayout.LayoutParams panelSize =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        panelSize.topMargin = dp(8);
        view.addView(panel, panelSize);

        TextView heading = ProPages.label(activity, activity.getString(R.string.web_deck_browser),
                12f, ProTheme.TEXT_DIM, 0);
        heading.setPadding(dp(4), dp(3), dp(4), dp(6));
        panel.addView(heading, ProPages.fullWidth(activity, 0));
        FrameLayout gridBox = new FrameLayout(activity);
        gridBox.setClipChildren(true);
        panel.addView(gridBox, new LinearLayout.LayoutParams(-1, 0, 1f));
        grid = new SiteGrid();
        grid.setNumColumns(4);
        grid.setColumnWidth(dp(90));
        grid.setHorizontalSpacing(dp(6));
        grid.setVerticalSpacing(dp(6));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setClipToPadding(true);
        grid.setAdapter(tiles);
        gridBox.addView(grid, new FrameLayout.LayoutParams(-1, -1));
        TextView empty = ProPages.label(activity, activity.getString(R.string.web_deck_no_matches),
                14f, ProTheme.TEXT_DIM, 0);
        empty.setGravity(Gravity.CENTER);
        gridBox.addView(empty, new FrameLayout.LayoutParams(-1, -1));
        grid.setEmptyView(empty);
        grid.setOnItemClickListener((parent, tile, position, id) -> open(tiles.getItem(position).url));
        // Do not focus the search box or open its keyboard just by entering this lower deck.
        view.setFocusableInTouchMode(true);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                refreshTiles();
            }
            @Override public void afterTextChanged(Editable e) {}
        });
        refreshTiles();
    }

    View view() { return view; }

    void setAccent(int color) {
        if (accent == color) return;
        accent = color;
        ProPages.tintFrame(view, color);
        ProWidgets.tintButton(back, color, 0);
        ProWidgets.tintButton(access, color, 0);
        tintCategories();
        tiles.notifyDataSetChanged();
    }

    private View categoryView() {
        HorizontalScrollView row = new HorizontalScrollView(activity);
        row.setHorizontalScrollBarEnabled(false);
        LinearLayout choices = new LinearLayout(activity);
        choices.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(choices, new FrameLayout.LayoutParams(-2, -2));
        for (WebDeckSites.Category value : WebDeckSites.Category.values()) {
            TextView button = ProPages.label(activity, activity.getString(categoryLabel(value)),
                    13f, ProTheme.TEXT, 0);
            button.setSingleLine(true);
            button.setGravity(Gravity.CENTER);
            button.setMinHeight(dp(44));
            button.setPadding(dp(10), 0, dp(10), 0);
            button.setFocusable(true);
            button.setOnClickListener(v -> {
                if (category == value) return;
                category = value;
                tintCategories();
                refreshTiles();
            });
            choices.addView(button, new LinearLayout.LayoutParams(-2, -2));
            categoryButtons.put(value, button);
        }
        tintCategories();
        return row;
    }

    private int categoryLabel(WebDeckSites.Category value) {
        switch (value) {
            case NEWS: return R.string.web_deck_category_news;
            case MUSIC: return R.string.web_deck_category_music;
            case FILM_TV: return R.string.web_deck_category_film_tv;
            case VIDEO: return R.string.web_deck_category_video;
            case SPORTS: return R.string.web_deck_category_sports;
            case FREE_LIBRARY: return R.string.web_deck_category_free;
            case INTERNATIONAL: return R.string.web_deck_category_world;
            case AUDIOBOOKS: return R.string.web_deck_category_books;
            default: return R.string.web_deck_category_all;
        }
    }

    private void tintCategories() {
        for (WebDeckSites.Category value : categoryButtons.keySet()) {
            TextView button = categoryButtons.get(value);
            boolean active = value == category;
            button.setSelected(active);
            button.setTextColor(active ? ProTheme.lighten(accent, 0.18f) : ProTheme.TEXT_DIM);
            button.setTypeface(null, active ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
    }

    private void refreshTiles() {
        tiles.setSites(WebDeckSites.search(query, category));
        grid.setSelection(0);
    }

    void setPlaybackSource(CharSequence name, boolean hasMediaAccess) {
        int visibility = hasMediaAccess ? View.GONE : View.VISIBLE;
        if (access.getVisibility() != visibility) access.setVisibility(visibility);
        if (name == null) {
            if (status.getVisibility() != View.GONE) status.setVisibility(View.GONE);
            return;
        }
        String text = activity.getString(R.string.player_web_playing, name);
        if (!text.contentEquals(status.getText())) status.setText(text);
        if (status.getVisibility() != View.VISIBLE) status.setVisibility(View.VISIBLE);
    }

    private int dp(int size) { return ProTheme.dpi(activity, size); }

    private void open(String url) {
        Intent link = new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE);
        try {
            // Resolve a reserved test hostname locally (no network request) so YouTube and other
            // verified app links cannot win over the user's browser for these shortcuts.
            Intent generic = new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.invalid/"))
                    .addCategory(Intent.CATEGORY_BROWSABLE);
            ResolveInfo browser = activity.getPackageManager().resolveActivity(generic, PackageManager.MATCH_DEFAULT_ONLY);
            if (browser != null && browser.activityInfo != null && !"android".equals(browser.activityInfo.packageName)) {
                link.setPackage(browser.activityInfo.packageName);
                try {
                    activity.startActivity(link);
                    return;
                } catch (ActivityNotFoundException ignored) {
                    link.setPackage(null);
                }
            }
            // No resolvable browser default: ask Android to resolve only browser activities.
            link.setSelector(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER));
            activity.startActivity(link);
        } catch (ActivityNotFoundException | SecurityException e) {
            KokerStatus.show(activity, R.string.web_deck_no_browser);
        }
    }

    private GradientDrawable surface(int color, int edge, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), edge);
        return d;
    }

    /** Same spread/pinch direction and step as Podcasts, without opening a link on release. */
    private final class SiteGrid extends GridView {
        private final ScaleGestureDetector pinch;
        private boolean multiTouch;
        private int columnChoice;
        private int maxColumns = 6;

        SiteGrid() {
            super(activity);
            pinch = new ScaleGestureDetector(activity, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                private float total;
                @Override public boolean onScaleBegin(ScaleGestureDetector d) { total = 1f; return true; }
                @Override public boolean onScale(ScaleGestureDetector d) {
                    total *= d.getScaleFactor();
                    if (total > 1.25f || total < 0.8f) {
                        int actual = columnChoice > 0 ? columnChoice : getNumColumns();
                        if (actual > 0) {
                            maxColumns = Math.max(maxColumns, actual);
                            int next = Math.max(2, Math.min(maxColumns, actual + (total > 1.25f ? -1 : 1)));
                            if (actual != next && (actual >= 2 || total < 0.8f)) {
                                int first = getFirstVisiblePosition();
                                columnChoice = next;
                                setNumColumns(next);
                                setSelection(first);
                            }
                        }
                        total = 1f;
                    }
                    return true;
                }
            });
            pinch.setQuickScaleEnabled(false);
            pinch.setStylusScaleEnabled(false);
        }

        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                multiTouch = false;
            } else if (!multiTouch && event.getPointerCount() > 1) {
                MotionEvent cancel = MotionEvent.obtain(event);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                try { super.dispatchTouchEvent(cancel); }
                finally { cancel.recycle(); }
                multiTouch = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            }
            pinch.onTouchEvent(event);
            boolean handled = multiTouch || super.dispatchTouchEvent(event);
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (multiTouch && getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                multiTouch = false;
            }
            return handled;
        }
    }

    private final class Tiles extends BaseAdapter {
        private List<WebDeckSites.Site> sites = Collections.emptyList();
        void setSites(List<WebDeckSites.Site> values) {
            sites = values;
            notifyDataSetChanged();
        }

        @Override public int getCount() { return sites.size(); }
        @Override public WebDeckSites.Site getItem(int position) { return sites.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View recycled, ViewGroup parent) {
            SiteTile tile = recycled instanceof SiteTile ? (SiteTile) recycled : new SiteTile();
            tile.bind(getItem(position));
            return tile;
        }
    }

    private final class SiteIcon extends View {
        private final Paint paint = new Paint(0);
        private final RectF target = new RectF();
        private Bitmap source, displayed;
        private Drawable vector;
        private int targetWidth, targetHeight;
        private int requestId;

        SiteIcon(Context context) { super(context); }

        void setVector(Drawable value) {
            ++requestId;
            vector = value;
            source = displayed = null;
            invalidate();
        }

        void setBitmap(Bitmap value) {
            vector = null;
            source = value;
            displayed = null;
            refresh();
        }

        @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            super.onSizeChanged(w, h, oldW, oldH);
            refresh();
        }

        private void refresh() {
            int id = ++requestId;
            if (source == null || getWidth() == 0 || getHeight() == 0) {
                invalidate();
                return;
            }
            int w = source.getWidth(), h = source.getHeight();
            float scale = Math.min(getWidth() / (float) w, getHeight() / (float) h);
            int width = Math.min(getWidth(), Math.max(1, Math.round(w * scale)));
            int height = Math.min(getHeight(), Math.max(1, Math.round(h * scale)));
            if (scale >= 1f) {
                // Canvas leaves filtering off: exactly copy pixels at 1:1, nearest-neighbor larger.
                display(source, width, height);
            } else {
                // Until the new size is ready, any previous thumbnail is drawn at 1:1, not re-scaled.
                if (displayed != null && displayed.getWidth() <= getWidth()
                        && displayed.getHeight() <= getHeight()) {
                    display(displayed, displayed.getWidth(), displayed.getHeight());
                } else {
                    displayed = null;
                    invalidate();
                }
                icons.downsample((String) getTag(), source, width, height, result -> {
                    if (id == requestId) display(result, width, height);
                });
            }
        }

        private void display(Bitmap image, int width, int height) {
            displayed = image;
            targetWidth = width;
            targetHeight = height;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (vector != null) {
                vector.setBounds(0, 0, getWidth(), getHeight());
                vector.draw(canvas);
                return;
            }
            if (displayed == null) return;
            int x = (getWidth() - targetWidth) / 2;
            int y = (getHeight() - targetHeight) / 2;
            target.set(x, y, x + targetWidth, y + targetHeight);
            // Be explicit: API 29+ may default new Paint objects to filtering on.
            paint.setFilterBitmap(false);
            canvas.drawBitmap(displayed, null, target, paint);
        }
    }

    private final class SiteTile extends LinearLayout {
        final FrameLayout badge;
        final SiteIcon icon;
        final TextView initials, name;

        SiteTile() {
            super(activity);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setPadding(dp(3), dp(6), dp(3), dp(6));
            setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            badge = new FrameLayout(activity);
            badge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            addView(badge, new LinearLayout.LayoutParams(dp(38), dp(38)));
            initials = ProPages.label(activity, "", 14f, Color.WHITE, 0);
            initials.setGravity(Gravity.CENTER);
            badge.addView(initials, new FrameLayout.LayoutParams(-1, -1));
            icon = new SiteIcon(activity);

            badge.addView(icon, new FrameLayout.LayoutParams(-1, -1));
            name = ProPages.label(activity, "", 13f, ProTheme.TEXT, 0);
            name.setGravity(Gravity.CENTER);
            name.setSingleLine(false);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            addView(name, ProPages.fullWidth(activity, 4));
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            int inner = Math.max(1, width - getPaddingLeft() - getPaddingRight());
            int square = Math.min(Math.max(1, Math.round(inner * 0.9f)), WebDeckIcons.ARTWORK_PX);
            ViewGroup.LayoutParams badgeSize = badge.getLayoutParams();
            badgeSize.width = square;
            badgeSize.height = square;
            float initialsSize = square * 0.34f;
            if (Math.abs(initials.getTextSize() - initialsSize) > 1f) {
                initials.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, initialsSize);
            }
            int height = square + name.getLineHeight() * 2 + dp(22);
            super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
        }

        void bind(WebDeckSites.Site site) {
            // A tap can flash, but the resting tile has no card, border, or badge background.
            GradientDrawable rippleMask = new GradientDrawable();
            rippleMask.setColor(Color.WHITE);
            setBackground(new RippleDrawable(ColorStateList.valueOf((accent & 0x00ffffff) | 0x40000000),
                    null, rippleMask));
            name.setText(site.name);
            String[] words = site.name.trim().split("\\s+");
            String letters = words.length > 1 ? words[0].substring(0, 1) + words[1].substring(0, 1)
                    : words[0].substring(0, Math.min(2, words[0].length()));
            initials.setText(letters.toUpperCase(java.util.Locale.ROOT));
            initials.setVisibility(View.VISIBLE);
            icon.setVisibility(View.INVISIBLE);
            icon.setBitmap(null);
            String key = WebDeckSites.iconKey(site.name);
            icon.setTag(key);
            Drawable vector = icons.vector(key);
            if (vector != null) {
                icon.setVector(vector);
                icon.setVisibility(View.VISIBLE);
                initials.setVisibility(View.INVISIBLE);
                return;
            }
            icons.load(key, bitmap -> {
                if (bitmap == null || !key.equals(icon.getTag())) return;
                icon.setBitmap(bitmap);
                icon.setVisibility(View.VISIBLE);
                initials.setVisibility(View.INVISIBLE);
            });
        }
    }
}
