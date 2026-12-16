package com.buddyapps.kokerqualizer;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.AbsListView;
import android.content.Context;
import android.os.Handler;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.util.LruCache;
import android.view.ScaleGestureDetector;
import java.util.HashSet;
import java.util.Set;

final class PodcastsPage {
    private final Context ctx;
    private final PlayerEngine engine;
    private final PlayerStore store;
    private final Executor io;
    private final Handler main;
    private final Map<String, String> shows;
    private final List<String> rows = new ArrayList<>();
    private final List<String> addresses = new ArrayList<>();
    private List<PlayerQueue.Track> episodes = new ArrayList<>();
    private String selectedFeed;
    private String selectedTitle;
    private boolean discovery;
    private boolean shown;
    private boolean popularLoaded;
    private boolean showTopChart;
    // private boolean allFeatured;
    // 2026-12-14: Featured opens with the whole list (owner: "Recommended podcasts should not start with
    // just 6. Should be a full list right away."). The See All Featured button stays hidden.
    private boolean allFeatured = true;
    private int chartStatus = R.string.player_loading;
    private final List<PodcastDirectory.Show> featured = PodcastDirectory.featuredShows();
    private List<PodcastDirectory.Show> popular = new ArrayList<>();
    private List<PodcastDirectory.Show> searchResults = new ArrayList<>();
    private String searchTerm = "";
    private int searchStatus = R.string.podcasts_no_matches;
    private int request;
    private boolean destroyed;
    private int accent;
    private final LinearLayout root;
    private final ArrayAdapter<String> adapter;
    private final ListView list;
    private final GridView chartGrid;
    private final BaseAdapter chartAdapter;
    private final ExecutorService coverWorkers = Executors.newFixedThreadPool(3);
    // 2026-12-13: sized for the screen, not a flat 8 MB (a full grid of covers did not fit, so tiles flickered).
    // private final LruCache<String, Bitmap> coverCache = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
    private final LruCache<String, Bitmap> coverCache = new LruCache<String, Bitmap>(artCacheBytes(8 * 1024 * 1024)) {
        @Override protected int sizeOf(String url, Bitmap image) { return image.getAllocationByteCount(); }
    };
    private final LruCache<String, Boolean> coverMissing = new LruCache<>(64);
    private final PodcastCoverStore coverDisk;  // 2026-12-11: covers saved on the phone as WebP
    private final ImageView headingArtwork;
    private final Set<String> coverRequested = new HashSet<>();
    private final TextView heading, empty, position, discoverButton, showsButton, followButton, options, navBack, searchButton;
    private final ProPlayerViews.IconButton back, play, stop, forward, speed;
    private final LinearLayout playback;
    private final ProPlayerViews.DragSeekBar timeline;
    // 2026-12-11: show cover beside the playing episode, elapsed and remaining time under the timeline.
    private final ImageView playingCover;
    private final TextView elapsedLabel, remainingLabel;
    private final PodcastDownloads downloads;
    private final PodcastDownloads.Listener downloadsListener = this::onDownloadsChanged;
    private boolean offlineEpisodes;
    // 2026-12-11: an open show's episodes show as an image grid (each episode's own image, else the
    // show's cover), with its own remembered size; images are saved on the phone with the covers.
    private int episodeColumns;
    // 2026-12-13: 6 MB held about ten 384 px images while the grid shows 12 or more, so arrivals
    // evicted tiles on screen and the redraw asked for them again (episode art flickering with the cover).
    // private final LruCache<String, Bitmap> episodeArt = new LruCache<String, Bitmap>(6 * 1024 * 1024) {
    private final LruCache<String, Bitmap> episodeArt = new LruCache<String, Bitmap>(artCacheBytes(6 * 1024 * 1024)) {
        @Override protected int sizeOf(String url, Bitmap image) { return image.getAllocationByteCount(); }
    };
    private final LruCache<String, Boolean> episodeArtMissing = new LruCache<>(256);
    private final Set<String> episodeArtRequested = new HashSet<>();
    private PlayerQueue.Track scrubEpisode;
    private final TextView directorySource, featuredButton, topButton, moreFeatured;
    private final LinearLayout discoveryTabs;
    // 2026-12-11: cover grid size (columns), set by pinch or the - / + buttons on the heading row.
    private int gridColumns;
    private final LinearLayout gridSize;
    private final TextView gridSmaller, gridLarger;
    private final List<PodcastDirectory.Show> subscriptionShows = new ArrayList<>();
    private final LinearLayout searchRow;
    private final EditText searchField;

    PodcastsPage(Context ctx, PlayerEngine engine, Executor io, Handler main, int accent,
                 java.util.function.Consumer<PlayerQueue.Track> playEpisode) {
        this.ctx = ctx;
        this.engine = engine;
        store = engine.store();
        this.io = io;
        this.main = main;
        this.accent = accent;
        shows = store.loadPodcastSubscriptions();
        downloads = PodcastDownloads.get(ctx);
        downloads.addListener(downloadsListener);
        // coverDisk = new PodcastCoverStore(ctx.getCacheDir());
        coverDisk = PodcastCoverStore.shared(ctx);  // 2026-12-11: shared with the player
        // 2026-12-11: podcast search and the popular list come from Podcast Index (keys put in at build).
        PodcastDirectory.configure(ctx.getString(R.string.podcastindex_api_key),
                // 2026-12-14 renamed to Audio Everything Pro; old: ctx.getString(R.string.podcastindex_api_secret), "AudioEqualizerPro/" + appVersion(ctx));
                ctx.getString(R.string.podcastindex_api_secret), "AudioEverythingPro/" + appVersion(ctx));

        root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        heading = ProPages.label(ctx, "", 17f, ProTheme.TEXT, 0f);
        heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heading.setAccessibilityHeading(true);
        LinearLayout headingRow = new LinearLayout(ctx);
        headingRow.setGravity(Gravity.CENTER_VERTICAL);
        navBack = ProWidgets.metalButton(ctx, null, "‹", accent, 20f, 6);
        navBack.setContentDescription(ctx.getString(R.string.podcasts_browse_back));
        navBack.setMinHeight(ProTheme.dpi(ctx, 44));
        navBack.setOnClickListener(v -> navigateBack());
        headingRow.addView(navBack, new LinearLayout.LayoutParams(ProTheme.dpi(ctx, 48), -2));
        headingArtwork = artworkView();
        int headingEdge = ProTheme.dpi(ctx, 44);
        LinearLayout.LayoutParams hap = new LinearLayout.LayoutParams(headingEdge, headingEdge);
        hap.rightMargin = ProTheme.dpi(ctx, 8);
        headingRow.addView(headingArtwork, hap);
        headingArtwork.setVisibility(View.GONE);
        headingRow.addView(heading, new LinearLayout.LayoutParams(0, -2, 1f));
        gridColumns = store.podcastGridColumns();
        episodeColumns = store.podcastEpisodeGridColumns();
        gridSize = new LinearLayout(ctx);
        gridSize.setGravity(Gravity.CENTER_VERTICAL);
        gridLarger = gridButton("−", R.string.podcasts_grid_larger, -1);
        gridSmaller = gridButton("+", R.string.podcasts_grid_smaller, 1);
        gridSize.addView(gridLarger);
        gridSize.addView(gridSmaller);
        gridSize.setVisibility(View.GONE);
        headingRow.addView(gridSize, new LinearLayout.LayoutParams(-2, -2));
        root.addView(headingRow, ProPages.fullWidth(ctx, 2));

        LinearLayout toolbar = new LinearLayout(ctx);
        discoverButton = button(toolbar, "podcasts", R.string.podcasts_discover, v -> tapDiscover());
        showsButton = button(toolbar, "library_music", R.string.podcasts_shows, v -> showSubscriptions());
        followButton = button(toolbar, "add_circle", R.string.podcasts_subscribe, v -> followCurrent());
        options = button(toolbar, "more_vert", R.string.podcasts_options, this::feedOptions);
        // 2026-12-11: stacked button rows touch ("No space. Just stick rows of buttons together."). Old:
        // root.addView(toolbar, ProPages.fullWidth(ctx, 4));
        root.addView(toolbar, ProPages.fullWidth(ctx, 0));

        searchRow = new LinearLayout(ctx);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchField = new EditText(ctx);
        searchField.setSingleLine();
        searchField.setFilters(new InputFilter[]{new InputFilter.LengthFilter(120)});
        searchField.setTextColor(ProTheme.TEXT);
        searchField.setHintTextColor(ProTheme.TEXT_DIM);
        searchField.setHint(R.string.podcasts_search_hint);
        searchField.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchField.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            submitSearch();
            return true;
        });
        searchRow.addView(searchField, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 3f));
        searchButton = button(searchRow, "search", R.string.podcasts_search, v -> submitSearch());
        // root.addView(searchRow, ProPages.fullWidth(ctx, 4));
        root.addView(searchRow, ProPages.fullWidth(ctx, 0));
        discoveryTabs = new LinearLayout(ctx);
        featuredButton = button(discoveryTabs, "star", R.string.podcasts_featured_tab, v -> selectCollection(false));
        topButton = button(discoveryTabs, "arrow_upward", R.string.podcasts_popular, v -> selectCollection(true));
        // root.addView(discoveryTabs, ProPages.fullWidth(ctx, 3));
        root.addView(discoveryTabs, ProPages.fullWidth(ctx, 0));
        directorySource = ProPages.label(ctx, "", 12f, ProTheme.TEXT_DIM, 0f);
        root.addView(directorySource, ProPages.fullWidth(ctx, 3));
        LinearLayout featuredActions = new LinearLayout(ctx);
        moreFeatured = button(featuredActions, "expand_more", R.string.podcasts_more_featured, v -> {
            allFeatured = true;
            renderDiscovery();
        });
        root.addView(featuredActions, ProPages.fullWidth(ctx, 3));

        // list = new ListView(ctx);
        // 2026-12-14: the list clips its own window. Its parents are unclipped for button halos, and a
        // list with no padding then drew rows scrolled past its top over the buttons above it.
        list = new ListView(ctx) {
            @Override public void draw(android.graphics.Canvas c) {
                int save = c.save();
                ProWidgets.clipToOwnHeight(this, c);
                super.draw(c);
                c.restoreToCount(save);
            }
        };
        adapter = new ArrayAdapter<String>(ctx, android.R.layout.simple_list_item_1, rows) {
            // 2026-12-11: a third row type, the episode row with its download button. Old: return 2;
            @Override public int getViewTypeCount() { return 3; }
            @Override public int getItemViewType(int index) {
                // return isSearchPage() && index < searchResults.size() ? 1 : 0;
                // 2026-12-11: subscriptions use the same cover-art row as search results.
                if (selectedFeed != null && index < episodes.size()) return 2;
                if (isSearchPage() && index < searchResults.size()) return 1;
                return isSubscriptionPage() && index < addresses.size() ? 1 : 0;
            }
            @Override public View getView(int index, View convertView, ViewGroup parent) {
                if (getItemViewType(index) == 2) {
                    EpisodeRow row = convertView instanceof EpisodeRow ? (EpisodeRow) convertView : new EpisodeRow();
                    row.bind(episodes.get(index), rows.get(index));
                    return row;
                }
                if (getItemViewType(index) == 1) {
                    SearchRow row = convertView instanceof SearchRow ? (SearchRow) convertView : new SearchRow();
                    // row.bind(searchResults.get(index));
                    if (isSearchPage()) {
                        row.follow.setVisibility(View.VISIBLE);
                        row.bind(searchResults.get(index));
                    } else {
                        // Saved subscription: publisher feed art by its saved address, letter tile until it loads.
                        String feed = addresses.get(index);
                        String name = rows.get(index).split("\n", 2)[0].trim();
                        row.bind(new PodcastDirectory.Show(0, name.isEmpty() ? feed : name, "", feed));
                        row.follow.setVisibility(View.GONE);
                    }
                    return row;
                }
                TextView row = (TextView) super.getView(index, convertView instanceof TextView ? convertView : null, parent);
                row.setTextColor(ProTheme.TEXT);
                row.setTextSize(14f);
                row.setMaxLines(3);
                row.setEllipsize(android.text.TextUtils.TruncateAt.END);
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, row, index, id) -> {
            if (selectedFeed == null) {
                if (index < addresses.size()) openFeed(addresses.get(index), rows.get(index).split("\n", 2)[0], false);
            } else if (index < episodes.size()) {
                playEpisode.accept(episodes.get(index));
            }
        });
        // 2026-12-14: long press on a show row (search results, My Shows) offers the same menu as a cover.
        list.setOnItemLongClickListener((parent, row, index, id) -> {
            if (selectedFeed != null) return false;
            if (isSearchPage() && index < searchResults.size()) {
                PodcastDirectory.Show show = searchResults.get(index);
                showMenu(row, show.feed, show.title);
                return true;
            }
            if (isSubscriptionPage() && index < addresses.size()) {
                showMenu(row, addresses.get(index), rows.get(index).split("\n", 2)[0].trim());
                return true;
            }
            return false;
        });
        empty = ProPages.label(ctx, "", 14f, ProTheme.TEXT_DIM, 0f);
        empty.setSingleLine(false);
        empty.setGravity(Gravity.CENTER);
        root.addView(empty, ProPages.fullWidth(ctx, 10));
        list.setEmptyView(empty);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // chartGrid = new GridView(ctx);
        // 2026-12-14: the grid clips its own window (owner: "Recommended podcasts map over buttons on
        // scroll."). Same cause as the list above.
        chartGrid = new GridView(ctx) {
            @Override public void draw(android.graphics.Canvas c) {
                int save = c.save();
                ProWidgets.clipToOwnHeight(this, c);
                super.draw(c);
                c.restoreToCount(save);
            }
        };
        // chartGrid.setNumColumns(GridView.AUTO_FIT);
        // chartGrid.setColumnWidth(ProTheme.dpi(ctx, 96));
        chartGrid.setNumColumns(gridColumns);
        chartGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        // Two-finger pinch: spread for bigger covers (fewer columns), pinch in for more.
        final ScaleGestureDetector pinch = new ScaleGestureDetector(ctx, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            float total = 1f;
            @Override public boolean onScaleBegin(ScaleGestureDetector d) { total = 1f; return true; }
            @Override public boolean onScale(ScaleGestureDetector d) {
                total *= d.getScaleFactor();
                // if (total > 1.25f) { setGridColumns(gridColumns - 1); total = 1f; }
                // else if (total < 0.8f) { setGridColumns(gridColumns + 1); total = 1f; }
                if (total > 1.25f) { setGridColumns(columns() - 1); total = 1f; }
                else if (total < 0.8f) { setGridColumns(columns() + 1); total = 1f; }
                return true;
            }
        });
        chartGrid.setOnTouchListener((v, event) -> {
            pinch.onTouchEvent(event);
            return event.getPointerCount() > 1 || pinch.isInProgress();
        });
        chartGrid.setVerticalSpacing(ProTheme.dpi(ctx, 10));
        chartGrid.setHorizontalSpacing(ProTheme.dpi(ctx, 8));
        chartGrid.setVisibility(View.GONE);
        chartAdapter = new BaseAdapter() {
            // @Override public int getCount() { return gridShows().size(); }
            // 2026-12-11: with a show open, the grid holds its episodes.
            @Override public int getCount() { return selectedFeed != null ? episodes.size() : gridShows().size(); }
            @Override public int getViewTypeCount() { return 2; }
            @Override public int getItemViewType(int row) { return selectedFeed != null ? 1 : 0; }
            @Override public Object getItem(int row) { return selectedFeed != null ? episodes.get(row) : gridShows().get(row); }
            @Override public long getItemId(int row) { return row; }
            @Override public View getView(int row, View view, ViewGroup parent) {
                if (selectedFeed != null) {
                    EpisodeTile tile = view instanceof EpisodeTile ? (EpisodeTile) view : new EpisodeTile();
                    tile.bind(episodes.get(row), row < rows.size() ? rows.get(row) : episodes.get(row).title);
                    return tile;
                }
                CoverTile tile = view instanceof CoverTile ? (CoverTile) view : new CoverTile();
                PodcastDirectory.Show show = (PodcastDirectory.Show) getItem(row);
                tile.bind(show, row + 1);
                return tile;
            }
        };
        chartGrid.setAdapter(chartAdapter);
        chartGrid.setOnItemClickListener((parent, tile, index, id) -> {
            if (selectedFeed != null) {
                if (index < episodes.size()) playEpisode.accept(episodes.get(index));
                return;
            }
            List<PodcastDirectory.Show> choices = gridShows();
            if (index < choices.size()) {
                PodcastDirectory.Show show = choices.get(index);
                openFeed(show.feed, show.title, false);
            }
        });
        // 2026-12-14: long press on a show's cover offers Follow or Unfollow, and Open (owner: "Long press
        // on a podcast icon should offer subscription options.").
        chartGrid.setOnItemLongClickListener((parent, tile, index, id) -> {
            if (selectedFeed != null) return false;
            List<PodcastDirectory.Show> choices = gridShows();
            if (index >= choices.size()) return false;
            PodcastDirectory.Show show = choices.get(index);
            showMenu(tile, show.feed, show.title);
            return true;
        });
        root.addView(chartGrid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        playback = new LinearLayout(ctx);
        playback.setOrientation(LinearLayout.VERTICAL);
        position = ProPages.label(ctx, "", 13f, ProTheme.TEXT_DIM, 0f);
        position.setEllipsize(android.text.TextUtils.TruncateAt.END);
        // playback.addView(position, ProPages.fullWidth(ctx, 2));
        LinearLayout nowRow = new LinearLayout(ctx);
        nowRow.setGravity(Gravity.CENTER_VERTICAL);
        playingCover = artworkView();
        int coverEdge = ProTheme.dpi(ctx, 44);
        LinearLayout.LayoutParams pcp = new LinearLayout.LayoutParams(coverEdge, coverEdge);
        pcp.rightMargin = ProTheme.dpi(ctx, 8);
        nowRow.addView(playingCover, pcp);
        nowRowView = nowRow;  // 2026-12-14
        // 2026-12-13: the episode line sits in a dark sunken window, not on the metal (owner: "All the
        // title listings."). Old:
        // nowRow.addView(position, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        FrameLayout positionWindow = new FrameLayout(ctx);
        positionWindow.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 8, accent));
        positionWindow.setPadding(ProTheme.dpi(ctx, 10), 0, ProTheme.dpi(ctx, 10), 0);
        position.setTextColor(0xFFFFFFFF);
        positionWindow.addView(position, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        nowRow.addView(positionWindow, new LinearLayout.LayoutParams(0, coverEdge, 1f));
        playback.addView(nowRow, ProPages.fullWidth(ctx, 2));

        timeline = new ProPlayerViews.DragSeekBar(ctx);
        timeline.setContentDescription(ctx.getString(R.string.podcasts_timeline));
        timeline.setMinimumHeight(ProTheme.dpi(ctx, 40));
        UiStyle.tintSeekBar(timeline, accent);
        timeline.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar bar) {
                scrubEpisode = engine.onPodcast() ? engine.current() : null;
            }
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                if (scrubEpisode == null) seekEpisode(engine.current(), progress);
                else if (scrubEpisode == engine.current()) showPosition(progress, engine.durationMs());
            }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                PlayerQueue.Track expected = scrubEpisode;
                scrubEpisode = null;
                if (!timeline.wasCancelled()) seekEpisode(expected, bar.getProgress());
                syncPlayback();
            }
        });
        playback.addView(timeline, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ProTheme.dpi(ctx, 40)));
        LinearLayout times = new LinearLayout(ctx);
        elapsedLabel = ProPages.label(ctx, "0:00", 12f, ProTheme.TEXT, 0f);
        remainingLabel = ProPages.label(ctx, "", 12f, ProTheme.TEXT_DIM, 0f);
        remainingLabel.setGravity(Gravity.END);
        times.addView(elapsedLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        times.addView(remainingLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        playback.addView(times, ProPages.fullWidth(ctx, 0));
        LinearLayout transport = new LinearLayout(ctx);
        back = transportButton(transport, "fast_rewind", R.string.podcasts_back, v -> {
            if (engine.onPodcast()) engine.previous();
        });
        back.setContentDescription(ctx.getString(R.string.podcasts_back));
        back.setLabel(ctx.getString(R.string.podcasts_back_short));
        play = transportButton(transport, "play_arrow", R.string.player_play, v -> {
            if (engine.onPodcast()) engine.togglePlay();
        });
        stop = transportButton(transport, "stop", R.string.player_stop, v -> {
            if (engine.onPodcast()) engine.stop();
        });
        play.setLabel(ctx.getString(R.string.player_play));
        stop.setLabel(ctx.getString(R.string.player_stop));
        forward = transportButton(transport, "fast_forward", R.string.podcasts_forward, v -> {
            if (engine.onPodcast()) engine.next();
        });
        forward.setContentDescription(ctx.getString(R.string.podcasts_forward));
        forward.setLabel(ctx.getString(R.string.podcasts_forward_short));
        // 2026-12-11: tap steps through 0.75x to 2x; saved across launches.
        speed = transportButton(transport, "graphic_eq", R.string.podcasts_speed_default, v -> {
            float now = engine.podcastSpeed();
            float[] steps = PlayerEngine.PODCAST_SPEEDS;
            int i = 0;
            while (i < steps.length && steps[i] != now) i++;
            engine.setPodcastSpeed(steps[(i + 1) % steps.length]);
            syncSpeed();
        });
        syncSpeed();
        playback.addView(transport, ProPages.fullWidth(ctx, 0));
        root.addView(playback, ProPages.fullWidth(ctx, 0));

        showSubscriptions();
        syncPlayback();
    }

    View view() { return root; }

    private View nowRowView;

    /** 2026-12-14: tapping the playing episode's cover or line opens the shared Now Playing view. */
    void setOnOpenNowPlaying(Runnable open) {
        View.OnClickListener l = v -> { if (engine.onPodcast()) open.run(); };
        playingCover.setOnClickListener(l);
        if (nowRowView != null) {
            nowRowView.setOnClickListener(l);
            for (int i = 0; i < ((ViewGroup) nowRowView).getChildCount(); i++) {
                View child = ((ViewGroup) nowRowView).getChildAt(i);
                if (child != playingCover) child.setOnClickListener(l);
            }
        }
    }

    /**
     * 2026-12-13: image cache size: two screens of ARGB_8888 pixels, capped at half of 20% of the
     * app's heap (the show-cover and episode-image caches share that 20%), never below the old size.
     * Follows Android's bitmap caching guidance (developer.android.com, cache-bitmap, read Dec 13, 2026).
     */
    private static int artCacheBytes(int floor) {
        android.util.DisplayMetrics dm = android.content.res.Resources.getSystem().getDisplayMetrics();
        long window = (long) dm.widthPixels * dm.heightPixels * 4L;
        long heapShare = (long) (Runtime.getRuntime().maxMemory() * 0.20 / 2);
        long bytes = Math.min(2L * window, heapShare);
        return (int) Math.max(floor, Math.min(bytes, Integer.MAX_VALUE));
    }

    void onShown() {
        if (!shown) {
            shown = true;
            showDiscovery(true);
        }
        syncPlayback();
    }

    private final class CoverTile extends LinearLayout {
        private final ImageView cover;
        private final TextView fallback, label;
        private PodcastDirectory.Show show;  // 2026-12-13: so an arriving cover updates only its tile

        CoverTile() {
            super(ctx);
            setOrientation(VERTICAL);
            setLayoutParams(new AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            FrameLayout art = new FrameLayout(ctx) {
                @Override protected void onMeasure(int width, int height) {
                    int edge = MeasureSpec.getSize(width);
                    super.onMeasure(width, MeasureSpec.makeMeasureSpec(edge, MeasureSpec.EXACTLY));
                }
            };
            art.setBackgroundColor(0xff242424);
            cover = new ImageView(ctx);
            cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
            cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            art.addView(cover, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            fallback = ProPages.label(ctx, "", 22f, ProTheme.TEXT_DIM, 0.02f);
            fallback.setGravity(Gravity.CENTER);
            fallback.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            art.addView(fallback, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            addView(art, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            label = ProPages.label(ctx, "", 12f, ProTheme.TEXT, 0f);
            label.setSingleLine(false);
            label.setLines(2);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            addView(label, ProPages.fullWidth(ctx, 3));
        }

        void bind(PodcastDirectory.Show show, int rank) {
            this.show = show;
            // label.setText(showTopChart ? rank + ". " + show.title : show.title);
            label.setText(showTopChart && discovery ? rank + ". " + show.title : show.title);
            fallback.setText(new String(Character.toChars(Character.toUpperCase(show.title.codePointAt(0)))));
            Bitmap image = coverCache.get(show.feed);
            cover.setImageBitmap(image);
            fallback.setVisibility(image == null ? VISIBLE : GONE);
            requestArtwork(show.feed);
        }

        /** 2026-12-13: a cover that just arrived, put on this tile alone. */
        void showImage(Bitmap image) {
            cover.setImageBitmap(image);
            fallback.setVisibility(image == null ? VISIBLE : GONE);
        }
    }

    private ImageView artworkView() {
        ImageView view = new ImageView(ctx);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    private boolean isSearchPage() {
        return discovery && selectedFeed == null && !searchTerm.isEmpty();
    }

    // 2026-12-11: the saved-shows list (Shows button).
    private boolean isSubscriptionPage() {
        return !discovery && selectedFeed == null;
    }

    private final class SearchRow extends LinearLayout {
        private final ImageView cover;
        private final TextView placeholder, title, creator, follow;
        private PodcastDirectory.Show show;

        SearchRow() {
            super(ctx);
            setGravity(Gravity.CENTER_VERTICAL);
            setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            int side = ProTheme.dpi(ctx, 8);
            setPadding(side, side, side, side);
            final FrameLayout art = new FrameLayout(ctx);
            art.setBackgroundColor(0xff242424);
            cover = artworkView();
            placeholder = ProPages.label(ctx, "", 19f, ProTheme.TEXT_DIM, 0f);
            placeholder.setGravity(Gravity.CENTER);
            placeholder.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            art.addView(placeholder, new FrameLayout.LayoutParams(-1, -1));
            art.addView(cover, new FrameLayout.LayoutParams(-1, -1));
            int edge = ProTheme.dpi(ctx, 52);
            addView(art, new LinearLayout.LayoutParams(edge, edge));

            LinearLayout text = new LinearLayout(ctx);
            text.setOrientation(VERTICAL);
            text.setPadding(side, 0, side, 0);
            title = ProPages.label(ctx, "", 14f, ProTheme.TEXT, 0f);
            title.setSingleLine(false);
            title.setMaxLines(2);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            creator = ProPages.label(ctx, "", 12f, ProTheme.TEXT_DIM, 0f);
            creator.setEllipsize(android.text.TextUtils.TruncateAt.END);
            text.addView(title, ProPages.fullWidth(ctx, 0));
            text.addView(creator, ProPages.fullWidth(ctx, 0));
            addView(text, new LinearLayout.LayoutParams(0, -2, 1f));

            follow = ProWidgets.metalButton(ctx, null, "", accent, 11f, 6f);
            follow.setLetterSpacing(.015f);
            follow.setPadding(side, 0, side, 0);
            follow.setMinHeight(ProTheme.dpi(ctx, 48));
            // Keep the row tappable for episodes while the button handles its own touch.
            follow.setFocusable(false);
            follow.setOnClickListener(v -> {
                PodcastDirectory.Show chosen = show;
                if (chosen != null) {
                    followShow(chosen.feed, chosen.title);
                    syncFollow();
                }
            });
            addView(follow, new LinearLayout.LayoutParams(-2, -2));
        }

        void bind(PodcastDirectory.Show result) {
            show = result;
            title.setText(result.title);
            creator.setText(result.creator);
            creator.setVisibility(result.creator.isEmpty() ? View.GONE : View.VISIBLE);
            placeholder.setText(new String(Character.toChars(Character.toUpperCase(result.title.codePointAt(0)))));
            showArtwork(coverCache.get(result.feed));
            syncFollow();
            requestArtwork(result.feed);
        }

        void syncFollow() {
            boolean following = shows.containsKey(show.feed);
            follow.setText(following ? R.string.podcasts_following : R.string.podcasts_subscribe);
            follow.setContentDescription(ctx.getString(following ? R.string.podcasts_following_label
                    : R.string.podcasts_follow_label, show.title));
            follow.setEnabled(!following);
            ProWidgets.tintButton(follow, accent, following ? .10f : .40f);
        }

        void showArtwork(Bitmap bitmap) {
            cover.setImageBitmap(bitmap);
            placeholder.setVisibility(bitmap == null ? View.VISIBLE : View.GONE);
        }
    }

    // 2026-12-11: an episode row: its title (and resume point), and a button to save it on the phone.
    private final class EpisodeRow extends LinearLayout {
        private final TextView title, save;
        private PlayerQueue.Track episode;

        EpisodeRow() {
            super(ctx);
            setGravity(Gravity.CENTER_VERTICAL);
            setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            int side = ProTheme.dpi(ctx, 8);
            setPadding(side, side, side, side);
            title = ProPages.label(ctx, "", 14f, ProTheme.TEXT, 0f);
            title.setSingleLine(false);
            title.setMaxLines(3);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            save = ProWidgets.metalButton(ctx, null, "", accent, 11f, 6f);
            save.setLetterSpacing(.015f);
            save.setPadding(side, 0, side, 0);
            save.setMinHeight(ProTheme.dpi(ctx, 44));
            save.setMinWidth(ProTheme.dpi(ctx, 84));
            save.setFocusable(false);
            save.setOnClickListener(this::tapSave);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
            slp.leftMargin = side;
            addView(save, slp);
        }

        void bind(PlayerQueue.Track e, String text) {
            episode = e;
            title.setText(text);
            sync();
        }

        void sync() {
            if (episode != null) syncSaveButton(save, episode);
        }

        private void tapSave(View anchor) {
            if (episode != null) tapSaveButton(anchor, episode);
        }
    }

    /** 2026-12-11: Download, Waiting, NN% or Saved, on an episode row or tile. */
    private void syncSaveButton(TextView save, PlayerQueue.Track episode) {
        int state = downloads.state(episode.podcastId);
        int pct = downloads.percent(episode.podcastId);
        String label;
        String spoken;
        if (state == PodcastDownloads.DONE) {
            label = ctx.getString(R.string.podcasts_downloaded);
            spoken = ctx.getString(R.string.podcasts_downloaded_label, episode.title);
        } else if (state == PodcastDownloads.RUNNING || state == PodcastDownloads.QUEUED) {
            label = pct >= 0 ? ctx.getString(R.string.podcasts_download_progress, pct)
                    : ctx.getString(R.string.podcasts_download_queued);
            spoken = ctx.getString(R.string.podcasts_downloading_label, episode.title, label);
        } else {
            label = ctx.getString(R.string.podcasts_download);
            spoken = ctx.getString(R.string.podcasts_download_label, episode.title);
        }
        save.setText(label);
        save.setContentDescription(spoken);
        ProWidgets.tintButton(save, accent, state == PodcastDownloads.DONE ? .40f : .10f);
    }

    /** 2026-12-11: starts a download, or offers to stop it or delete the saved file. */
    private void tapSaveButton(View anchor, PlayerQueue.Track episode) {
        int state = downloads.state(episode.podcastId);
        if (state == PodcastDownloads.NONE) {
            downloads.download(episode);
            if (!episode.art.isEmpty()) requestEpisodeArt(episode.art);  // its image is kept with it
            return;
        }
        PopupMenu menu = new PopupMenu(ctx, anchor);
        menu.getMenu().add(0, 1, 0, state == PodcastDownloads.DONE
                ? R.string.podcasts_delete_download : R.string.podcasts_cancel_download);
        PlayerQueue.Track chosen = episode;
        menu.setOnMenuItemClickListener(item -> {
            downloads.remove(chosen.podcastId);
            if (offlineEpisodes && episodes.contains(chosen)) {
                int i = episodes.indexOf(chosen);
                episodes = new ArrayList<>(episodes);
                episodes.remove(i);
                rows.remove(i);
                adapter.notifyDataSetChanged();
                chartAdapter.notifyDataSetChanged();
            }
            return true;
        });
        menu.show();
    }

    // 2026-12-11: one episode in the image grid: its own image (else the show's cover), its title
    // and resume point, and the download button.
    private final class EpisodeTile extends LinearLayout {
        private final ImageView cover;
        private final TextView fallback, label, save;
        private PlayerQueue.Track episode;
        private boolean ownArt;  // 2026-12-13: showing the episode's own image, not the show's cover

        EpisodeTile() {
            super(ctx);
            setOrientation(VERTICAL);
            setLayoutParams(new AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            FrameLayout art = new FrameLayout(ctx) {
                @Override protected void onMeasure(int width, int height) {
                    int edge = MeasureSpec.getSize(width);
                    super.onMeasure(width, MeasureSpec.makeMeasureSpec(edge, MeasureSpec.EXACTLY));
                }
            };
            art.setBackgroundColor(0xff242424);
            cover = new ImageView(ctx);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            art.addView(cover, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            fallback = ProPages.label(ctx, "", 22f, ProTheme.TEXT_DIM, 0.02f);
            fallback.setGravity(Gravity.CENTER);
            fallback.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            art.addView(fallback, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            addView(art, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            label = ProPages.label(ctx, "", 12f, ProTheme.TEXT, 0f);
            label.setSingleLine(false);
            label.setLines(3);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            addView(label, ProPages.fullWidth(ctx, 3));
            save = ProWidgets.metalButton(ctx, null, "", accent, 11f, 6);
            save.setLetterSpacing(.015f);
            save.setPadding(ProTheme.dpi(ctx, 2), 0, ProTheme.dpi(ctx, 2), 0);
            save.setMinHeight(ProTheme.dpi(ctx, 36));
            save.setAutoSizeTextTypeUniformWithConfiguration(8, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            save.setFocusable(false);
            save.setOnClickListener(v -> { if (episode != null) tapSaveButton(v, episode); });
            addView(save, ProPages.fullWidth(ctx, 2));
            setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        }

        void bind(PlayerQueue.Track e, String text) {
            episode = e;
            label.setText(text);
            setContentDescription(e.title);
            Bitmap image = e.art.isEmpty() ? null : episodeArt.get(e.art);
            ownArt = image != null;
            if (image == null) {
                if (!e.art.isEmpty()) requestEpisodeArt(e.art);
                String feed = PodcastDownloads.feedOf(e.podcastId);
                image = coverCache.get(feed);
                if (image == null) requestArtwork(feed);
            }
            cover.setImageBitmap(image);
            String name = e.artist.isEmpty() ? e.title : e.artist;
            fallback.setText(name.isEmpty() ? "" : new String(Character.toChars(Character.toUpperCase(name.codePointAt(0)))));
            fallback.setVisibility(image == null ? VISIBLE : GONE);
            sync();
        }

        void sync() {
            if (episode != null) syncSaveButton(save, episode);
        }

        /** 2026-12-13: an image that just arrived, put on this tile alone. */
        void showImage(Bitmap image, boolean own) {
            ownArt = own;
            cover.setImageBitmap(image);
            fallback.setVisibility(image == null ? VISIBLE : GONE);
        }
    }

    /** 2026-12-11: an episode's own image, from the phone if saved, else from the publisher. */
    private void requestEpisodeArt(String url) {
        if (destroyed || url.isEmpty() || episodeArt.get(url) != null || episodeArtMissing.get(url) != null
                || !episodeArtRequested.add(url)) return;
        String key = "episode\n" + url;
        coverWorkers.execute(() -> {
            PodcastCoverStore.Entry saved = coverDisk.read(key);
            Bitmap result = saved.cover;
            if (!saved.fresh) {
                try {
                    Bitmap fetched = PodcastArtwork.loadImage(url);
                    if (fetched != null) { coverDisk.save(key, fetched); result = fetched; }
                    else { coverDisk.saveMissing(key); result = null; }
                } catch (Exception ignored) { /* Offline: keep any saved image, else the show's cover. */ }
            }
            Bitmap bitmap = result;
            main.post(() -> {
                if (destroyed) return;
                episodeArtRequested.remove(url);
                if (bitmap == null) { episodeArtMissing.put(url, true); return; }
                episodeArt.put(url, bitmap);
                // 2026-12-13: redraw only the tiles showing this image. Redrawing the whole grid rebound
                // every tile, and tiles whose image had been evicted asked for it again: a loop that
                // flipped tiles between episode art and the show's cover.
                // if (chartGrid.getVisibility() == View.VISIBLE && selectedFeed != null) chartAdapter.notifyDataSetChanged();
                if (chartGrid.getVisibility() == View.VISIBLE && selectedFeed != null) {
                    for (int i = 0; i < chartGrid.getChildCount(); i++) {
                        View child = chartGrid.getChildAt(i);
                        if (child instanceof EpisodeTile) {
                            EpisodeTile tile = (EpisodeTile) child;
                            if (tile.episode != null && url.equals(tile.episode.art)) tile.showImage(bitmap, true);
                        }
                    }
                }
            });
        });
    }

    private void onDownloadsChanged() {
        if (destroyed || selectedFeed == null) return;
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            if (child instanceof EpisodeRow) ((EpisodeRow) child).sync();
        }
        for (int i = 0; i < chartGrid.getChildCount(); i++) {
            View child = chartGrid.getChildAt(i);
            if (child instanceof EpisodeTile) ((EpisodeTile) child).sync();
        }
    }

    private void syncHeadingArtwork() {
        Bitmap bitmap = selectedFeed == null ? null : coverCache.get(selectedFeed);
        headingArtwork.setImageBitmap(bitmap);
        headingArtwork.setVisibility(bitmap == null ? View.GONE : View.VISIBLE);
    }

    private static String appVersion(Context ctx) {
        try { return ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName; }
        catch (Exception e) { return "1"; }
    }

    private void requestArtwork(String feed) {
        if (destroyed || coverCache.get(feed) != null || coverMissing.get(feed) != null
                || !coverRequested.add(feed)) return;
        coverWorkers.execute(() -> {
            // Bitmap result = null;
            // try { result = PodcastArtwork.load(feed); }
            // catch (Exception ignored) { /* Missing cover: keep the title and fallback tile. */ }
            // 2026-12-11: phone copy first; the feed is asked only when there is none or it is due a refresh.
            PodcastCoverStore.Entry saved = coverDisk.read(feed);
            Bitmap result = saved.cover;
            if (!saved.fresh) {
                try {
                    Bitmap fetched = PodcastArtwork.load(feed);
                    if (fetched != null) { coverDisk.save(feed, fetched); result = fetched; }
                    else { coverDisk.saveMissing(feed); result = null; }  // publisher has no cover now
                } catch (Exception ignored) { /* Offline or bad feed: keep any saved cover, else the letter tile. */ }
            }
            Bitmap bitmap = result;
            main.post(() -> {
                if (destroyed) return;
                coverRequested.remove(feed);
                if (bitmap == null) { coverMissing.put(feed, true); return; }
                coverCache.put(feed, bitmap);
                engine.podcastCoverSaved(feed);  // 2026-12-11: Now Playing shows the cover too
                if (engine.onPodcast() && scrubEpisode == null) showPosition(engine.positionMs(), engine.durationMs());
                if (feed.equals(selectedFeed)) syncHeadingArtwork();
                // 2026-12-13: only the tiles for this show (same loop as episode images when the cache was full).
                // if (chartGrid.getVisibility() == View.VISIBLE) chartAdapter.notifyDataSetChanged();
                if (chartGrid.getVisibility() == View.VISIBLE) {
                    for (int i = 0; i < chartGrid.getChildCount(); i++) {
                        View child = chartGrid.getChildAt(i);
                        if (child instanceof CoverTile) {
                            CoverTile tile = (CoverTile) child;
                            if (tile.show != null && feed.equals(tile.show.feed)) tile.showImage(bitmap);
                        } else if (child instanceof EpisodeTile) {
                            EpisodeTile tile = (EpisodeTile) child;
                            if (tile.episode != null && !tile.ownArt
                                    && feed.equals(PodcastDownloads.feedOf(tile.episode.podcastId))) tile.showImage(bitmap, false);
                        }
                    }
                }
                // if (isSearchPage()) {
                if (isSearchPage() || isSubscriptionPage()) {
                    for (int i = 0; i < list.getChildCount(); i++) {
                        View child = list.getChildAt(i);
                        if (child instanceof SearchRow) {
                            SearchRow row = (SearchRow) child;
                            if (row.show != null && feed.equals(row.show.feed)) row.showArtwork(bitmap);
                        }
                    }
                }
            });
        });
    }

    private void showChartGrid(boolean show) {
        // 2026-12-11: while the grid shows, the list has no empty view, so list data changes
        // (My Shows keeps its rows) can't make the list visible again under the grid.
        list.setEmptyView(show ? null : empty);
        chartGrid.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) chartGrid.setNumColumns(columns());  // 2026-12-11: episodes keep their own size
        gridSize.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) syncGridSize();
        list.setVisibility(show ? View.GONE : View.VISIBLE);
        if (show) empty.setVisibility(View.GONE);
        else empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private TextView gridButton(String symbol, int description, int step) {
        TextView b = ProWidgets.metalButton(ctx, null, symbol, accent, 16f, 6);
        int edge = ProTheme.dpi(ctx, 36);
        b.setPadding(0, 0, 0, 0);
        b.setMinHeight(edge);
        b.setMinWidth(edge);
        b.setContentDescription(ctx.getString(description));
        // b.setOnClickListener(v -> setGridColumns(gridColumns + step));
        b.setOnClickListener(v -> setGridColumns(columns() + step));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(edge + ProTheme.dpi(ctx, 6), edge);
        // 2026-12-11: the - and + buttons touch. Old: lp.leftMargin = ProTheme.dpi(ctx, 6);
        b.setLayoutParams(lp);
        return b;
    }

    /** 2026-12-11: the size of the grid now showing: shows, or an open show's episodes. */
    private int columns() { return selectedFeed != null ? episodeColumns : gridColumns; }

    private void setGridColumns(int columns) {
        int next = Math.max(PlayerStore.PODCAST_GRID_MIN, Math.min(PlayerStore.PODCAST_GRID_MAX, columns));
        // if (next == gridColumns) return;
        // gridColumns = next;
        // store.savePodcastGridColumns(next);
        if (next == columns()) return;
        if (selectedFeed != null) {
            episodeColumns = next;
            store.savePodcastEpisodeGridColumns(next);
        } else {
            gridColumns = next;
            store.savePodcastGridColumns(next);
        }
        chartGrid.setNumColumns(next);
        syncGridSize();
        chartAdapter.notifyDataSetChanged();
    }

    private void syncGridSize() {
        // gridLarger.setEnabled(gridColumns > PlayerStore.PODCAST_GRID_MIN);
        // gridSmaller.setEnabled(gridColumns < PlayerStore.PODCAST_GRID_MAX);
        gridLarger.setEnabled(columns() > PlayerStore.PODCAST_GRID_MIN);
        gridSmaller.setEnabled(columns() < PlayerStore.PODCAST_GRID_MAX);
        gridLarger.setAlpha(gridLarger.isEnabled() ? 1f : .4f);
        gridSmaller.setAlpha(gridSmaller.isEnabled() ? 1f : .4f);
    }

    private TextView button(LinearLayout row, String icon, int label, View.OnClickListener action) {
        TextView button = ProWidgets.metalButton(ctx, null, ctx.getString(label), accent, 12f, 8);
        // button.setMinHeight(ProTheme.dpi(ctx, 44));
        // 2026-12-11: text-only buttons sized to their one line of text (36dp, was 44dp plus 10dp padding).
        button.setMinHeight(ProTheme.dpi(ctx, 36));
        int side = ProTheme.dpi(ctx, 3);
        // button.setPadding(side, button.getPaddingTop(), side, button.getPaddingBottom());
        int tall = ProTheme.dpi(ctx, 6);
        button.setPadding(side, tall, side, tall);
        button.setLetterSpacing(0.02f);
        setToolbarIcon(button, icon);
        button.setAutoSizeTextTypeUniformWithConfiguration(9, 12, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        button.setOnClickListener(action);
        row.addView(button, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return button;
    }

    /** Small compound vector icon leaves room for a readable label in the existing compact row. */
    private void setToolbarIcon(TextView button, String icon) {
        int px = ProTheme.dpi(ctx, 16);
        android.graphics.drawable.Drawable d = ProIcons.drawable(icon, ProTheme.TEXT, px);
        d.setBounds(0, 0, px, px);
        button.setCompoundDrawablesRelative(d, null, null, null);
        button.setCompoundDrawablePadding(ProTheme.dpi(ctx, 3));
    }

    /** Match the full player; these five transport controls are not text-only toolbar buttons. */
    private ProPlayerViews.IconButton transportButton(LinearLayout row, String icon, int description,
                                                        View.OnClickListener action) {
        ProPlayerViews.IconButton b = new ProPlayerViews.IconButton(ctx, icon, 42, 28, ctx.getString(description))
                .flush().boxed(56, 46);
        b.setAccent(accent);
        b.setOnClickListener(action);
        row.addView(b, new LinearLayout.LayoutParams(0, ProTheme.dpi(ctx, 46), 1f));
        return b;
    }

    void syncAccent(int accent) {
        this.accent = accent;
        // for (TextView button : new TextView[]{discoverButton, showsButton, followButton, options,
        //         navBack, back, play, stop, forward, moreFeatured}) {
        for (TextView button : new TextView[]{discoverButton, showsButton, followButton, options,
                navBack, searchButton, moreFeatured, gridLarger, gridSmaller}) {
            ProWidgets.tintButton(button, accent, 0.25f);
        }
        for (ProPlayerViews.IconButton b : new ProPlayerViews.IconButton[]{back, play, stop, forward, speed}) {
            b.setAccent(accent);
        }
        UiStyle.tintSeekBar(timeline, accent);
        syncDiscoveryTabs();
    }

    void syncPlayback() {
        boolean hasEpisode = engine.onPodcast();
        playback.setVisibility(hasEpisode ? View.VISIBLE : View.GONE);
        if (!hasEpisode) return;
        int state = engine.state();
        boolean error = state == PlayerEngine.ERROR;
        long duration = engine.durationMs();
        boolean canSeek = !error && duration > 0;
        if (scrubEpisode != null && scrubEpisode != engine.current()) timeline.setEnabled(false);
        else timeline.setEnabled(canSeek);
        if (scrubEpisode == null) {
            int max = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, duration));
            if (timeline.getMax() != max) timeline.setMax(max);
            timeline.setProgress(canSeek ? (int) Math.max(0L, Math.min(max, engine.positionMs())) : 0);
            showPosition(engine.positionMs(), duration);
        }
        if (error) position.setText(engine.error());
        back.setEnabled(!error && state != PlayerEngine.PREPARING);
        forward.setEnabled(!error && state != PlayerEngine.PREPARING);
        stop.setEnabled(state == PlayerEngine.PLAYING || state == PlayerEngine.PAUSED
                || state == PlayerEngine.PREPARING);
        play.setEnabled(state != PlayerEngine.PREPARING);
        boolean playing = engine.isPlaying();
        play.setIcon(playing ? "pause" : "play_arrow", ctx.getString(playing ? R.string.player_pause : R.string.player_play));
        play.setLabel(ctx.getString(playing ? R.string.player_pause : R.string.player_play));
        play.setLit(playing);
        syncSpeed();
    }

    private void syncSpeed() {
        float s = engine.podcastSpeed();
        String label = (s == Math.round(s) ? String.valueOf(Math.round(s))
                : new java.math.BigDecimal(Float.toString(s)).stripTrailingZeros().toPlainString()) + "×";
        speed.setGlyph(label);
        speed.setLabel(ctx.getString(R.string.podcasts_speed_short));
        speed.setContentDescription(ctx.getString(R.string.podcasts_speed_label, label));
    }

    private void showPosition(long elapsed, long duration) {
        if (!engine.onPodcast()) return;
        // 2026-12-11: the episode title beside its cover; elapsed and remaining time under the timeline.
        // position.setText(ctx.getString(R.string.podcasts_position, engine.current().title,
        //         PlayerQueue.time(elapsed), duration > 0 ? PlayerQueue.time(duration) : "—"));
        PlayerQueue.Track now = engine.current();
        position.setText(now.title);
        elapsedLabel.setText(PlayerQueue.time(Math.max(0L, elapsed)));
        remainingLabel.setText(duration > 0
                ? ctx.getString(R.string.podcasts_remaining, PlayerQueue.time(Math.max(0L, duration - elapsed))) : "—");
        timeline.setStateDescription(ctx.getString(R.string.podcasts_timeline_state,
                PlayerQueue.time(Math.max(0L, elapsed)), duration > 0 ? PlayerQueue.time(duration) : "—"));
        String feed = PodcastDownloads.feedOf(now.podcastId);
        Bitmap cover = coverCache.get(feed);
        playingCover.setImageBitmap(cover);
        playingCover.setVisibility(cover == null ? View.GONE : View.VISIBLE);
        if (cover == null) requestArtwork(feed);
    }

    private void seekEpisode(PlayerQueue.Track expected, long positionMs) {
        if (expected == null || !engine.onPodcast() || engine.current() != expected
                || engine.state() == PlayerEngine.ERROR) return;
        long duration = engine.durationMs();
        if (duration > 0) engine.seekTo(Math.max(0L, Math.min(Math.min(duration, Integer.MAX_VALUE), positionMs)));
    }

    boolean navigateBack() {
        if (selectedFeed != null) {
            if (discovery) showDiscovery(true);
            else showSubscriptions();
            return true;
        }
        if (discovery && (!searchTerm.isEmpty() || showTopChart)) {
            selectCollection(false);
            return true;
        }
        if (!discovery) {
            showDiscovery(true);
            return true;
        }
        return false;
    }

    private void syncNavBack() {
        syncHeadingArtwork();
        navBack.setVisibility(selectedFeed != null || !discovery
                || !searchTerm.isEmpty() || showTopChart ? View.VISIBLE : View.GONE);
    }

    private void showSubscriptions() {
        request++;
        selectedFeed = null;
        selectedTitle = null;
        discovery = false;
        searchRow.setVisibility(View.GONE);
        directorySource.setVisibility(View.GONE);
        discoveryTabs.setVisibility(View.GONE);
        moreFeatured.setVisibility(View.GONE);
        addresses.clear();
        addresses.addAll(shows.keySet());
        rows.clear();
        rows.addAll(shows.values());
        heading.setText(R.string.podcasts_title);
        empty.setText(R.string.podcasts_empty);
        // showChartGrid(false);
        subscriptionShows.clear();
        for (Map.Entry<String, String> entry : shows.entrySet()) {
            String name = entry.getValue().split("\n", 2)[0].trim();
            subscriptionShows.add(new PodcastDirectory.Show(0, name.isEmpty() ? entry.getKey() : name, "", entry.getKey()));
        }
        showChartGrid(!subscriptionShows.isEmpty());
        chartAdapter.notifyDataSetChanged();
        followButton.setVisibility(View.GONE);
        options.setVisibility(View.VISIBLE);
        adapter.notifyDataSetChanged();
        syncNavBack();
    }

    private void tapDiscover() {
        selectCollection(false);
    }

    private void selectCollection(boolean top) {
        showTopChart = top;
        searchTerm = "";
        searchField.setText("");
        showDiscovery(!top || !popularLoaded);
    }

    private List<PodcastDirectory.Show> gridShows() {
        // 2026-12-11: My Shows uses the same cover grid.
        if (isSubscriptionPage()) return subscriptionShows;
        if (showTopChart) return popular;
        return featured.subList(0, allFeatured ? featured.size() : Math.min(6, featured.size()));
    }

    private void syncDiscoveryTabs() {
        boolean browsing = discovery && selectedFeed == null && searchTerm.isEmpty();
        featuredButton.setSelected(browsing && !showTopChart);
        topButton.setSelected(browsing && showTopChart);
        ProWidgets.tintButton(featuredButton, accent, featuredButton.isSelected() ? 0.85f : 0.25f);
        ProWidgets.tintButton(topButton, accent, topButton.isSelected() ? 0.85f : 0.25f);
    }

    private void showDiscovery(boolean refresh) {
        request++;
        selectedFeed = null;
        selectedTitle = null;
        discovery = true;
        followButton.setVisibility(View.GONE);
        options.setVisibility(View.VISIBLE);
        searchRow.setVisibility(View.VISIBLE);
        directorySource.setVisibility(View.VISIBLE);
        renderDiscovery();
        if (refresh && (searchTerm.isEmpty() ? showTopChart && !popularLoaded : searchStatus == R.string.player_loading)) {
            loadDirectory(searchTerm);
        }
    }

    private void submitSearch() {
        String term = searchField.getText().toString().trim();
        InputMethodManager keyboard = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(searchField.getWindowToken(), 0);
        searchField.clearFocus();
        if (term.isEmpty()) selectCollection(false);
        else loadDirectory(term);
    }

    private void renderDiscovery() {
        syncNavBack();
        boolean browsing = searchTerm.isEmpty();
        discoveryTabs.setVisibility(View.VISIBLE);
        moreFeatured.setVisibility(browsing && !showTopChart && !allFeatured ? View.VISIBLE : View.GONE);
        syncDiscoveryTabs();
        heading.setText(browsing ? (showTopChart ? R.string.podcasts_popular : R.string.podcasts_featured)
                : R.string.podcasts_results);
        directorySource.setText(browsing && !showTopChart ? R.string.podcasts_featured_hint
                : R.string.podcasts_directory_source);
        rows.clear();
        addresses.clear();
        if (!browsing) {
            for (PodcastDirectory.Show show : searchResults) {
                addresses.add(show.feed);
                rows.add(show.creator.isEmpty() ? show.title : show.title + "\n" + show.creator);
            }
        }
        empty.setText(browsing ? chartStatus : searchStatus);
        adapter.notifyDataSetChanged();
        showChartGrid(browsing && !gridShows().isEmpty());
        if (browsing) chartAdapter.notifyDataSetChanged();
    }

    private void loadDirectory(String term) {
        final boolean browsing = term.isEmpty();
        searchTerm = term;
        if (browsing) chartStatus = R.string.player_loading;
        if (!browsing) {
            searchResults = new ArrayList<>();
            searchStatus = R.string.player_loading;
        }
        renderDiscovery();
        final int load = ++request;
        io.execute(() -> {
            List<PodcastDirectory.Show> result = null;
            try {
                result = browsing ? PodcastDirectory.popular() : PodcastDirectory.search(term);
            } catch (Exception e) {
                KokerLog.w("Podcasts", "Podcast directory could not load", e);
            }
            List<PodcastDirectory.Show> found = result;
            main.post(() -> {
                if (destroyed || load != request || !discovery || selectedFeed != null) return;
                // 2026-12-11: say so plainly when this build has no Podcast Index key.
                int failed = PodcastDirectory.available() ? R.string.podcasts_directory_error
                        : R.string.podcasts_directory_not_set_up;
                if (browsing) {
                    // Old: chartStatus = R.string.podcasts_directory_error;
                    chartStatus = failed;
                    if (found != null) {
                        popular = found;
                        popularLoaded = true;
                    }
                } else {
                    searchResults = found == null ? new ArrayList<>() : found;
                    // Old: searchStatus = found == null ? R.string.podcasts_directory_error : R.string.podcasts_no_matches;
                    searchStatus = found == null ? failed : R.string.podcasts_no_matches;
                }
                renderDiscovery();
            });
        });
    }

    private void openFeed(String address, String title, boolean followAfterLoad) {
        selectedFeed = address;
        syncNavBack();
        requestArtwork(address);
        selectedTitle = null;
        followButton.setVisibility(View.GONE);
        options.setVisibility(View.VISIBLE);
        searchRow.setVisibility(View.GONE);
        directorySource.setVisibility(View.GONE);
        discoveryTabs.setVisibility(View.GONE);
        moreFeatured.setVisibility(View.GONE);
        heading.setText(shows.containsKey(address) ? shows.get(address)
                : (title == null ? ctx.getString(R.string.podcasts_title) : title));
        empty.setText(R.string.player_loading);
        rows.clear();
        episodes = new ArrayList<>();
        offlineEpisodes = false;
        showChartGrid(false);
        adapter.notifyDataSetChanged();
        int load = ++request;
        io.execute(() -> {
            PodcastFeed result = null;
            try {
                result = PodcastFeed.fetch(address);
            } catch (Exception e) {
                KokerLog.w("Podcasts", "RSS feed could not load", e);
            }
            PodcastFeed feed = result;
            main.post(() -> {
                if (destroyed || load != request) return;
                if (feed == null) {
                    empty.setText(R.string.podcasts_feed_error);
                    options.setVisibility(View.VISIBLE);
                    // 2026-12-11: offline or the feed is down: list this show's episodes saved on the phone.
                    List<PlayerQueue.Track> saved = downloads.savedFor(address);
                    if (!saved.isEmpty()) {
                        offlineEpisodes = true;
                        episodes = saved;
                        rows.clear();
                        for (PlayerQueue.Track episode : episodes) rows.add(episode.title);
                        adapter.notifyDataSetChanged();
                        showChartGrid(true);
                        chartAdapter.notifyDataSetChanged();
                        KokerStatus.show(ctx, R.string.podcasts_offline_saved);
                    }
                    return;
                }
                selectedTitle = feed.title;
                if (followAfterLoad) followCurrent();
                syncFollowButton();
                heading.setText(feed.title);
                episodes = feed.episodes;
                for (PlayerQueue.Track episode : episodes) {
                    long saved = store.podcastPosition(episode.podcastId);
                    rows.add(saved == 0 ? episode.title : ctx.getString(R.string.podcasts_resume_row,
                            episode.title, PlayerQueue.time(saved)));
                }
                adapter.notifyDataSetChanged();
                // 2026-12-11: episodes show as an image grid, like the show covers.
                showChartGrid(!episodes.isEmpty());
                chartAdapter.notifyDataSetChanged();
            });
        });
    }

    private void syncFollowButton() {
        boolean ready = selectedFeed != null && selectedTitle != null;
        boolean followed = ready && shows.containsKey(selectedFeed);
        followButton.setText(followed ? R.string.podcasts_following : R.string.podcasts_subscribe);
        setToolbarIcon(followButton, followed ? "check" : "add_circle");
        followButton.setEnabled(ready && !followed);
        followButton.setVisibility(ready ? View.VISIBLE : View.GONE);
    }

    private void followCurrent() {
        if (selectedFeed == null || selectedTitle == null) return;
        followShow(selectedFeed, selectedTitle);
        syncFollowButton();
    }

    private void followShow(String feed, String title) {
        if (shows.containsKey(feed)) return;
        shows.put(feed, title);
        store.savePodcastSubscriptions(shows);
    }

    private void addFeed() {
        EditText url = new EditText(ctx);
        url.setSingleLine();
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        url.setHint(R.string.podcasts_url);
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.podcasts_add)
                .setView(url)
                .setPositiveButton(R.string.podcasts_subscribe, (dialog, which) -> {
                    String address = url.getText().toString().trim();
                    if (!address.isEmpty()) openFeed(address, null, true);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** 2026-12-14: long-press menu for one show: Open, and Follow or Unfollow. */
    private void showMenu(View anchor, String feed, String title) {
        if (feed == null || feed.isEmpty()) return;
        boolean following = shows.containsKey(feed);
        PopupMenu menu = new PopupMenu(ctx, anchor);
        menu.getMenu().add(0, 1, 0, following ? R.string.podcasts_unsubscribe : R.string.podcasts_subscribe);
        menu.getMenu().add(0, 2, 1, R.string.podcasts_open_show);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 2) {
                openFeed(feed, title, false);
            } else if (following) {
                shows.remove(feed);
                store.savePodcastSubscriptions(shows);
                if (isSubscriptionPage()) showSubscriptions();
                else if (chartGrid.getVisibility() == View.VISIBLE) chartAdapter.notifyDataSetChanged();
                else adapter.notifyDataSetChanged();
            } else {
                followShow(feed, title == null || title.isEmpty() ? feed : title);
                if (chartGrid.getVisibility() == View.VISIBLE) chartAdapter.notifyDataSetChanged();
                else adapter.notifyDataSetChanged();
            }
            return true;
        });
        menu.show();
    }

    private void feedOptions(View anchor) {
        String address = selectedFeed;
        PopupMenu menu = new PopupMenu(ctx, anchor);
        menu.getMenu().add(0, 3, 0, R.string.podcasts_add);
        if (address != null) {
            menu.getMenu().add(0, 1, 1, R.string.player_refresh);
            if (shows.containsKey(address)) menu.getMenu().add(0, 2, 2, R.string.podcasts_unsubscribe);
        }
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 3) addFeed();
            else if (item.getItemId() == 1) openFeed(address, selectedTitle, false);
            else {
                shows.remove(address);
                store.savePodcastSubscriptions(shows);
                syncFollowButton();
            }
            return true;
        });
        menu.show();
    }

    void destroy() {
        destroyed = true;
        downloads.removeListener(downloadsListener);
        coverWorkers.shutdownNow();
        coverCache.evictAll();
        coverMissing.evictAll();
        request++;
    }
}
