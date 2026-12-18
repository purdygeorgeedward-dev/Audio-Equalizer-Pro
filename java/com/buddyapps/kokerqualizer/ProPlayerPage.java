package com.buddyapps.kokerqualizer;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.provider.Settings;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The PLAYER tab (2026-12-07). Layout follows the "Audio Player Pro" phone mockup (now playing,
 * transport, Playlist / Folders / Radio / EQ / Settings, a one-line-per-track table with separate
 * Title / Artist / Dur columns and labeled buttons). A button switches to a big now-playing view
 * (large art, VU meters, spectrum) after the "Music Player" mockup. Styling is the EQ screens'.
 */
final class ProPlayerPage implements PlayerEngine.Listener {

    private static final int MEDIA_STREAM = AudioManager.STREAM_MUSIC;

    private static final int ASK_NONE = 0;
    private static final int ASK_ADD_LIBRARY = 1;
    private static final int ASK_FOLDERS = 2;
    private static final int ASK_PLAYLIST_SEARCH = 3;

    private final ProUiController c;
    private final Context ctx;
    private final PlayerEngine engine;
    private final PlayerStore ps;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final float d;

    private FrameLayout root;
    private LinearLayout listMode;
    /** 2026-12-15: Now Playing (screen 0) above the selector (screen 1), one scrolling page. */
    private TwoScreenPager pager;
    private volatile boolean nowPlayingShown = true;
    /** 2026-12-11: Now Playing = scrolling top part plus the pinned seek bar, transport and volume. */
    private LinearLayout bigMode;
    private LinearLayout bigCol;
    private NowViews small;
    private NowViews big;

    private ProPlayerViews.SubTabBar subTabs;
    // /** 2026-12-14: holds the list view and Now Playing under the pinned mode buttons. */
    // private FrameLayout modes;
    /** 2026-12-14: Now Playing's pinned controls, and where the mode buttons sit in the list view. */
    private LinearLayout bigBottom;
    private int subTabsListIndex;
    private LinearLayout expandedListBar;
    private LinearLayout playlistEditorActions;
    private TextView expandedListToggle;
    // private ProPlayerViews.IconButton playlistPlay, playlistMoveUp, playlistMoveDown;
    // 2026-12-12: the full-screen playlist's top row uses the same square metal buttons as the bottom row.
    private ProPlayerViews.ToolButton playlistPlay, playlistMoveUp, playlistMoveDown, playlistDone;
    private boolean expandedListOpen;
    private LinearLayout compactPlaylistStrip;
    private TextView compactPlaylistTitle;
    // private ProPlayerViews.IconButton compactPrev, compactPlay, compactStop, compactNext, compactNow;
    private ProPlayerViews.IconButton compactPrev, compactPause, compactPlay, compactStop, compactNext, compactNow;
    // private ProPlayerViews.IconButton playlistSearchButton;
    private ProPlayerViews.ToolButton playlistSearchButton;
    private PlaylistSearchDialog playlistSearchDialog;
    private String openedFolder;
    private TextView folderHeading;
    /**
     * 2026-12-13: Folders view browses the folder tree one level at a time ("No way to go up the directory
     * structure."). {@code folderPath} is the folder being listed ("" = top level); {@code folderRows} are
     * its subfolders, plus one "Songs in this folder" row when it holds songs of its own.
     */
    private String folderPath = "";
    private final List<FolderRow> folderRows = new ArrayList<>();
    /** 2026-12-13: sideways slide (px) of the name column in the Folders view, so long names can be read. */
    private float folderShift;

    private static final class FolderRow {
        final String name, key;
        final int count;
        final boolean here;
        FolderRow(String name, String key, int count, boolean here) {
            this.name = name; this.key = key; this.count = count; this.here = here;
        }
    }
    private FrameLayout content;
    private LinearLayout tableBox;
    private EditText radioSearch;
    // 2026-12-13: the Starter Dial label is gone from Radio ("remove starter dial"). Old:
    // private TextView radioStarterLabel;
    private final List<PlayerQueue.Track> starterStations = RadioStarterDial.stations();
    private List<PlayerQueue.Track> popularBrowse = starterStations;
    private boolean popularLoading;
    private long popularAttemptAt;
    private int radioRequest;
    private String radioPendingQuery = "";
    private ProPlayerViews.TableHeader header;
    private ListView list;
    /** 2026-12-11: playlist title text size in sp; the other columns and the row height follow it. */
    private float playlistTextSp = PlayerStore.PLAYLIST_TEXT_DEFAULT;
    private TextView empty;
    private LinearLayout buttons;
    private final List<ProPlayerViews.ToolButton> toolButtons = new ArrayList<>();
    private View settingsBox;
    private PodcastsPage podcasts;
    private ButterchurnDialog butterchurn;
    private SteelSwitchView setResume;
    private SteelSwitchView setUnplug;
    private SteelSwitchView setOnlineCover;
    private TextView coverStatusView;
    private TextView coverRetry;
    private TextView setAccent;
    private TextView setRescan;
    private MetalPanelDrawable setPanel;
    // 2026-12-13: Web mode panel.
    private View webBox;
    private ProWebDeck webDeck;

    private final Adapter adapter = new Adapter();
    private int selected = -1;
    private int accent = EqStore.DEFAULT_UI_ACCENT;
    private boolean visible;
    private boolean externalPlayback;
    private boolean preferLocalPlayback;
    private boolean showingExternalPlayback;
    // 2026-12-12: the other app's track length (ms, 0 when it reports none) and whether it can seek.
    private long externalDurMs;
    private boolean externalCanSeek;
    private TextView smallPlaybackSource, bigPlaybackSource;
    private int askAfterPermission = ASK_NONE;
    // 2026-12-08: the PLAYER tab fills an empty playlist from the music library once per app start.
    private boolean autoLoadTried;

    // Library / folders
    private List<PlayerQueue.Track> library;
    private List<Map.Entry<String, List<PlayerQueue.Track>>> folders = new ArrayList<>();
    // 2026-12-13: Folders song table sort (owner: "When I tap artist on the bar in the folders display it
    // should sort by artist."). SORT_NONE keeps the scan order.
    private int folderSortKey = PlayerQueue.SORT_NONE;
    // 2026-12-13: Filename sort for the Folders song table ("tapping title or filename should alpha sort by that").
    private static final int SORT_FILENAME = 100;
    private boolean folderSortDesc;
    private final List<Runnable> libraryScanCallbacks = new ArrayList<>();
    private boolean scanning;

    // Radio
    private List<PlayerQueue.Track> directory = new ArrayList<>();
    private List<PlayerQueue.Track> saved = new ArrayList<>();
    private boolean radioLoading;
    private boolean radioLoadedOnce;
    private String radioError;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!visible) return;
            // if (root.hasWindowFocus() && (externalPlayback || showingExternalPlayback
            //         || (!preferLocalPlayback && !engine.isPlaying()))) syncNow();
            // 2026-12-12: while the built-in player is not playing, keep checking for another app
            // that is, so the player switches to it by itself.
            // if (root.hasWindowFocus() && (showingExternalPlayback || !engine.isPlaying())) syncNow();
            // 2026-12-13: Web mode keeps checking even while the built-in player plays.
            if (root.hasWindowFocus() && (showingExternalPlayback || !engine.isPlaying()
                    || ps.subTab == PlayerStore.SUB_WEB)) syncNow();
            else updateTime();
            updateTempoLine();  // 2026-12-15: live BPM shows up as soon as a steady beat is heard
            main.postDelayed(this, 500);
        }
    };

    ProPlayerPage(ProUiController c) {
        this.c = c;
        this.ctx = c.act;
        this.engine = PlayerEngine.get(ctx);
        this.ps = engine.store();
        d = ProTheme.dp(ctx, 1f);
        saved = ps.loadStations();
    }

    // =============================================================================================
    // Build
    // =============================================================================================

    View build() {
        root = new FrameLayout(ctx);

        // ---- List (detailed) mode -------------------------------------------------------------
        listMode = ProPages.column(ctx);
        small = new NowViews(false);
        buildCompactPlaylistStrip();
        // 2026-12-08: tighter gaps, mockup layout. Old margins: 4, 10, 6.
        listMode.addView(small.panel, ProPages.fullWidth(ctx, 2));
        listMode.addView(small.transport, ProPages.fullWidth(ctx, 8));
        // 2026-12-11: buttons and stacked button rows touch ("No space. Just stick rows of buttons together."). Old: listMode.addView(small.volumeRow, ProPages.fullWidth(ctx, 6));
        listMode.addView(small.volumeRow, ProPages.fullWidth(ctx, 0));

        // subTabs = new ProPlayerViews.SubTabBar(ctx,
        //         new String[]{s(R.string.player_sub_playlist), s(R.string.player_sub_folders), s(R.string.player_sub_radio),
        //                 s(R.string.player_sub_settings), s(R.string.podcasts_title)},
        //         new String[]{"queue_music", "folder", "radio", "settings", "headphones"},
        //         new int[]{PlayerStore.SUB_PLAYLIST, PlayerStore.SUB_FOLDERS, PlayerStore.SUB_RADIO,
        //                 PlayerStore.SUB_SETTINGS, PlayerStore.SUB_PODCASTS});
        // 2026-12-13: Web mode beside Radio (owner: "Let's try a web button." / "I think it will work as another mode.").
        subTabs = new ProPlayerViews.SubTabBar(ctx,
                new String[]{s(R.string.player_sub_playlist), s(R.string.player_sub_folders), s(R.string.player_sub_radio),
                        s(R.string.player_sub_web), s(R.string.player_sub_settings), s(R.string.podcasts_title)},
                new String[]{"queue_music", "folder", "radio", "language", "settings", "headphones"},
                new int[]{PlayerStore.SUB_PLAYLIST, PlayerStore.SUB_FOLDERS, PlayerStore.SUB_RADIO,
                        PlayerStore.SUB_WEB, PlayerStore.SUB_SETTINGS, PlayerStore.SUB_PODCASTS});
        // subTabs.setListener(i -> {
        //     if (i == PlayerStore.SUB_PODCASTS) c.openTab(EqStore.PRO_TAB_PODCASTS);
        //     else selectSub(i);
        // });
        // 2026-12-14: the mode buttons are on every player screen, always in the same place, and any of
        // them leaves Now Playing, the full-screen list and Podcasts ("Those goddamned mode buttons should
        // be on EVERY SCREEN IN THE PLAYER AND ALWAYS IN THE SAME PLACE.").
        subTabs.setListener(this::onModeButton);
        // Old: listMode.addView(subTabs, ProPages.fullWidth(ctx, 10));
        // listMode.addView(subTabs, ProPages.fullWidth(ctx, 8));
        // listMode.addView(subTabs, ProPages.fullWidth(ctx, 0));
        // 2026-12-14: pinned above both views (see the end of build()).
        // 2026-12-14 10:45 AM: back in their old place under the controls ("They should go in the same
        // place as before."); Now Playing shows them under its controls too (see placeModeButtons()).
        listMode.addView(subTabs, ProPages.fullWidth(ctx, 0));
        subTabsListIndex = listMode.indexOfChild(subTabs);
        buildExpandedListBar();

        content = new FrameLayout(ctx);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        // Old: clp.topMargin = ProTheme.dpi(ctx, 8);
        clp.topMargin = ProTheme.dpi(ctx, 6);
        content.setMinimumHeight(ProTheme.dpi(ctx, 150));
        listMode.addView(content, clp);
        buildTable();
        settingsBox = buildSettingsBox();
        podcasts = new PodcastsPage(ctx, engine, io, main, accent, (episode, episodeQueue) -> {
            externalPlayback = false;
            preferLocalPlayback = true;
            engine.playEpisode(episode, episodeQueue);
        });
        content.addView(podcasts.view(), match());
        content.addView(tableBox, match());
        content.addView(settingsBox, match());
        webDeck = new ProWebDeck(c.act, accent, this::showNowPlaying, this::openMediaAccessSettings);
        webBox = webDeck.view();
        content.addView(webBox, match());

        buttons = new LinearLayout(ctx);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        // Old: listMode.addView(buttons, ProPages.fullWidth(ctx, 8));
        listMode.addView(buttons, ProPages.fullWidth(ctx, 6));
        // root.addView(listMode, match());
        // 2026-12-15: one scrolling page; Now Playing is screen 0 and this selector screen 1 (added below).
        pager = new TwoScreenPager(ctx);
        root.addView(pager, match());
        // 2026-12-14: the mode buttons sit in a strip above both views; the views share the space below.
        // 2026-12-14 10:45 AM: reverted ("Why I did NOT SAY AT THE TOP!!!!"). Old:
        // LinearLayout shell = new LinearLayout(ctx);
        // shell.setOrientation(LinearLayout.VERTICAL);
        // LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
        //         ViewGroup.LayoutParams.WRAP_CONTENT);
        // tlp.bottomMargin = ProTheme.dpi(ctx, 4);
        // shell.addView(subTabs, tlp);
        // modes = new FrameLayout(ctx);
        // shell.addView(modes, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        // root.addView(shell, match());
        // modes.addView(listMode, match());

        // ---- Big now-playing mode ---------------------------------------------------------------
        bigCol = ProPages.column(ctx);
        big = new NowViews(true);
        bigPlaybackSource = playbackSourceButton();
        bigCol.addView(big.panel, match());
        // Keep the original frame behind the analyzer, but not around expanded artwork.
        final int frameSide = bigCol.getPaddingLeft();
        final int frameTop = bigCol.getPaddingTop();
        final int frameBottom = bigCol.getPaddingBottom();
        bigCol.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.FRAME, 16,
                EqStore.DEFAULT_UI_ACCENT, 2) {
            @Override public void draw(android.graphics.Canvas canvas) {
                if (coverShown == COVER_NONE) {
                    super.draw(canvas);
                    return;
                }
                int save = canvas.save();
                try {
                    int analyzerTop = big.panel.getTop() + big.specBox.getTop();
                    canvas.clipRect(0, analyzerTop, getBounds().right, getBounds().bottom);
                    super.draw(canvas);
                } finally {
                    canvas.restoreToCount(save);
                }
            }
        });
        bigCol.setPadding(frameSide, frameTop, frameSide, frameBottom);
        // 2026-12-14 (mockup): no visualizer button under the panel, so the cover keeps its height; a tap on
        // the spectrum opens the visualizer instead. Old: bigCol.addView(viz, ProPages.fullWidth(ctx, 6));
        big.spectrum.setOnClickListener(v -> {
            if (!c.hasAudioPermission()) c.host.requestAudioPermission();
            else openButterchurn();
        });
        // Pin the analyzer just above the controls. Only the artwork absorbs height changes.
        bigMode = new LinearLayout(ctx);
        bigMode.setOrientation(LinearLayout.VERTICAL);
        bigMode.addView(bigCol, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        bigBottom = ProPages.column(ctx);  // 2026-12-14: a field, so the mode buttons can move here
        // 2026-12-14 (mockup): the empty strip above the timeline is cut; the seek bar sits level with
        // the top rivets ("cut off the area above the timeline"). Old:
        // bigBottom.addView(big.seekBlock, ProPages.fullWidth(ctx, 6));
        bigBottom.setPadding(bigBottom.getPaddingLeft(), ProTheme.dpi(ctx, 1), bigBottom.getPaddingRight(),
                bigBottom.getPaddingBottom());
        bigBottom.addView(big.seekBlock, ProPages.fullWidth(ctx, 0));
        bigBottom.addView(big.transport, ProPages.fullWidth(ctx, 0));
        // bigBottom.addView(big.volumeRow, ProPages.fullWidth(ctx, 6));
        bigBottom.addView(big.volumeRow, ProPages.fullWidth(ctx, 0));
        bigMode.addView(bigBottom, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        // 2026-12-15: Now Playing on top, the selector one screen down.
        pager.addView(bigMode);
        pager.addView(listMode);
        pager.setListener(screen -> {
            boolean nowPlaying = screen == 0;
            if (nowPlayingShown != nowPlaying) {
                nowPlayingShown = nowPlaying;
                engine.setRadioMetadataVisible(visible && nowPlaying && !showingExternalPlayback);
                // Now Playing can also be reached without switching away from the Podcasts tab.
                if (dedicatedPodcasts && root.isShown()) root.post(() -> c.host.refreshAllUi(false));
            }
            if (!nowPlaying && visible && ps.subTab == PlayerStore.SUB_PLAYLIST) autoLoadLibraryOnce();
            if (ps.bigView == nowPlaying) return;
            ps.bigView = nowPlaying;
            ps.saveSettings();
            hideCoverView();
            if (nowPlaying) hideKeyboard();
            if (nowPlaying && expandedListOpen) setExpandedListOpen(false);
        });
        // modes.addView(bigMode, match());  // 2026-12-14, reverted 10:45 AM
        buildCoverView();
        coverView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int width = r - l;
            int height = b - t;
            if (coverShown == COVER_NONE) return;
            if (width <= 0 || height <= 0) { hideCoverView(); return; }
            if (width == or - ol && height == ob - ot) return;
            if (width != or - ol) resampleCover(coverShown, width);
        });

        subTabs.setSelected(ps.subTab);
        applySub();
        applyMode();
        engine.addListener(this);
        return root;
    }

    private TextView playbackSourceButton() {
        TextView button = ProWidgets.metalButton(ctx, null,
                s(R.string.player_control_external), accent, 13f, 9);
        button.setMinHeight(ProTheme.dpi(ctx, 44));
        button.setOnClickListener(v -> {
            externalPlayback = !showingExternalPlayback;
            preferLocalPlayback = !externalPlayback;
            if (externalPlayback && !KokerMediaListenerService.hasMediaAccess(ctx)) {
                c.act.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            }
            onPlayerChanged();
        });
        return button;
    }

    private void buildExpandedListBar() {
        expandedListBar = new LinearLayout(ctx);
        expandedListBar.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        smallPlaybackSource = playbackSourceButton();
        smallPlaybackSource.setText(R.string.player_source_browser_short);
        // 2026-12-12: no Switch players button ("It should just switch automagically.").
        // expandedListBar.addView(smallPlaybackSource,
        //         new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        playlistEditorActions = new LinearLayout(ctx);
        playlistEditorActions.setGravity(Gravity.CENTER_VERTICAL);
        playlistEditorActions.setVisibility(View.GONE);
        // 2026-12-12: no "Playlist editor" title; the buttons spread evenly ("Remove it. Don't bunch up
        // the buttons weird like that either.").
        // TextView title = ProPages.label(ctx, s(R.string.player_playlist_editor), 14f, ProTheme.TEXT, 0f);
        // title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        // title.setAccessibilityHeading(true);
        // playlistEditorActions.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        playlistSearchButton = playlistAction("search", R.string.player_search_music, v -> openPlaylistSearch());
        playlistPlay = playlistAction("play_arrow", R.string.player_playlist_play_selected,
                v -> engine.playIndex(selected));
        playlistMoveUp = playlistAction("arrow_upward", R.string.player_playlist_move_up, v -> moveSelected(-1));
        playlistMoveDown = playlistAction("arrow_downward", R.string.player_playlist_move_down, v -> moveSelected(1));
        // 2026-12-12: Done sits in the same row as a matching button ("the buttons at the top in full
        // screen playlist editor are bad").
        // playlistDone = playlistAction("check", R.string.player_playlist_done, v -> setExpandedListOpen(false));
        // 2026-12-13: Done shows two down arrows, since it closes full screen ("It could also have two down
        // arrows since that's what it does.").
        playlistDone = playlistAction("double_arrow_down", R.string.player_playlist_done, v -> setExpandedListOpen(false));
        playlistDone.setIconOnly(false);
        expandedListBar.addView(playlistEditorActions, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        expandedListToggle = ProWidgets.metalButton(ctx, null, s(R.string.player_open_playlist_editor), accent, 13f, 9);
        expandedListToggle.setMinHeight(ProTheme.dpi(ctx, 44));
        expandedListToggle.setOnClickListener(v -> setExpandedListOpen(!expandedListOpen));
        // expandedListBar.addView(expandedListToggle);
        // 2026-12-12: with Switch players gone, Full screen takes the whole row.
        expandedListBar.addView(expandedListToggle,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        // listMode.addView(expandedListBar, ProPages.fullWidth(ctx, 4));
        listMode.addView(expandedListBar, ProPages.fullWidth(ctx, 0));
    }

    // private ProPlayerViews.IconButton playlistAction(String icon, int description, View.OnClickListener action) {
    //     ProPlayerViews.IconButton button = new ProPlayerViews.IconButton(ctx, icon, 44, 21, s(description)).flush();
    //     button.setOnClickListener(action);
    //     playlistEditorActions.addView(evenCell(button), new LinearLayout.LayoutParams(0, -2, 1f));
    //     return button;
    // }
    /** 2026-12-12: square metal buttons that touch, equal widths, like the Add/Remove/Save row. */
    private ProPlayerViews.ToolButton playlistAction(String icon, int description, View.OnClickListener action) {
        ProPlayerViews.ToolButton button = new ProPlayerViews.ToolButton(ctx, icon, s(description)).flush();
        button.setIconOnly(true);
        button.setAccent(accent);
        button.setOnClickListener(action);
        playlistEditorActions.addView(button, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return button;
    }

    /** 2026-12-12: one equal-width cell with the button centered, so a row of buttons spreads evenly. */
    private FrameLayout evenCell(View button) {
        FrameLayout cell = new FrameLayout(ctx);
        cell.addView(button, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        return cell;
    }

    boolean closePodcastPage() {
        if (ps.subTab != PlayerStore.SUB_PODCASTS) return false;
        // if (!ps.bigView) return podcasts.navigateBack();
        // ps.bigView = false;
        // ps.saveSettings();
        // applyMode();
        // return true;
        // 2026-12-15: Back steps up through the podcast lists, then up to Now Playing; from there it leaves.
        if (ps.bigView) return false;
        if (podcasts.navigateBack()) return true;
        ps.bigView = true;
        ps.saveSettings();
        applyMode();
        return true;
    }

    /**
     * 2026-12-12: Back inside the music player, after open folders and the full-screen list:
     * Now Playing goes back to the list, and another section (Folders, Radio, EQ, Settings) goes
     * back to Playlist. False when already on the Playlist list.
     */
    boolean backWithinPlayer() {
        if (dedicatedPodcasts) return false;
        // if (ps.bigView) {
        //     ps.bigView = false;
        //     ps.saveSettings();
        //     applyMode();
        //     return true;
        // }
        // if (ps.subTab != PlayerStore.SUB_PLAYLIST) {
        //     subTabs.setSelected(PlayerStore.SUB_PLAYLIST);
        //     selectSub(PlayerStore.SUB_PLAYLIST);
        //     return true;
        // }
        // 2026-12-15: one scrolling page; Back on the selector screen goes up to Now Playing.
        if (!ps.bigView) {
            ps.bigView = true;
            ps.saveSettings();
            applyMode();
            return true;
        }
        return false;
    }

    boolean isExpandedListOpen() { return expandedListOpen; }

    boolean isNowPlayingShown() { return nowPlayingShown; }

    void setExpandedListOpen(boolean open) {
        if (open == expandedListOpen) return;
        expandedListOpen = open;
        if (!open) hideKeyboard();
        int visibility = open ? View.GONE : View.VISIBLE;
        // int side = ProTheme.dpi(ctx, open ? 8 : 18);
        // listMode.setPadding(side, ProTheme.dpi(ctx, open ? 6 : 14), side, ProTheme.dpi(ctx, open ? 8 : 26));
        // 2026-12-13: thinner editor sides and bottom ("Margins could be smaller. Sides and bottom.").
        int side = ProTheme.dpi(ctx, open ? 2 : 12);
        listMode.setPadding(side, ProTheme.dpi(ctx, 6), side, ProTheme.dpi(ctx, open ? 2 : 6));
        syncCompactPlayerVisibility();
        // subTabs.setVisibility(visibility);  // 2026-12-14: the mode buttons stay on every screen
        syncExpandedListBar();
        rebuildButtons();
        if (ps.subTab == PlayerStore.SUB_PLAYLIST) {
            syncPlaylistHeader();
            adapter.notifyDataSetChanged();
        }
        // 2026-12-13: the wider Folders list may change which names need sliding.
        if (ps.subTab == PlayerStore.SUB_FOLDERS) list.post(() -> setFolderShift(folderShift));
        syncPlaylistEditorActions();
        c.onExpandedListChanged();
    }

    private void syncExpandedListBar() {
        boolean playlist = ps.subTab == PlayerStore.SUB_PLAYLIST;
        boolean radio = ps.subTab == PlayerStore.SUB_RADIO;
        boolean podcastScreen = ps.subTab == PlayerStore.SUB_PODCASTS;
        expandedListBar.setVisibility(podcastScreen ? View.GONE : View.VISIBLE);
        smallPlaybackSource.setVisibility(expandedListOpen ? View.GONE : View.VISIBLE);
        // expandedListToggle.setVisibility(playlist || radio ? View.VISIBLE : View.GONE);
        // 2026-12-12: in the playlist editor, Done is the matching button in the top row instead.
        // expandedListToggle.setVisibility((playlist && !expandedListOpen) || radio ? View.VISIBLE : View.GONE);
        // 2026-12-13: Folders gets the same full-screen list as the playlist, with the thin margins.
        boolean folderList = ps.subTab == PlayerStore.SUB_FOLDERS;
        expandedListToggle.setVisibility((playlist && !expandedListOpen) || radio || folderList ? View.VISIBLE : View.GONE);
        // 2026-12-13: on Radio with the search showing, Full screen sits beside the search at its own
        // width; everywhere else it takes the whole row.
        boolean besideSearch = radio && !ps.radioFavoritesOnly;
        LinearLayout.LayoutParams tlp = (LinearLayout.LayoutParams) expandedListToggle.getLayoutParams();
        tlp.width = besideSearch ? ViewGroup.LayoutParams.WRAP_CONTENT : 0;
        tlp.weight = besideSearch ? 0f : 1f;
        expandedListToggle.setLayoutParams(tlp);
        playlistEditorActions.setVisibility(expandedListOpen && playlist ? View.VISIBLE : View.GONE);
        int openLabel = R.string.player_expand_list;
        // expandedListToggle.setContentDescription(s(expandedListOpen ? R.string.player_playlist_done
        //         : radio ? R.string.player_open_radio_list : R.string.player_open_playlist_editor));
        expandedListToggle.setContentDescription(s(expandedListOpen ? R.string.player_playlist_done
                : radio ? R.string.player_open_radio_list
                : folderList ? R.string.player_open_folders_list : R.string.player_open_playlist_editor));
        expandedListToggle.setText(expandedListOpen ? R.string.player_playlist_done : openLabel);
        // 2026-12-13: Done in full screen carries two down arrows before the word; Full screen has none.
        if (expandedListOpen) {
            int ip = ProTheme.dpi(ctx, 22);
            android.graphics.drawable.Drawable down = ProIcons.drawable("double_arrow_down", ProTheme.TEXT, ip);
            down.setBounds(0, 0, ip, ip);
            expandedListToggle.setCompoundDrawables(down, null, null, null);
            expandedListToggle.setCompoundDrawablePadding(ProTheme.dpi(ctx, 8));
        } else {
            // 2026-12-13: Full screen carries two up arrows ("Full screen button should have up arrows
            // since it goes up."). Old: expandedListToggle.setCompoundDrawables(null, null, null, null);
            int ip = ProTheme.dpi(ctx, 22);
            android.graphics.drawable.Drawable up = ProIcons.drawable("double_arrow_up", ProTheme.TEXT, ip);
            up.setBounds(0, 0, ip, ip);
            expandedListToggle.setCompoundDrawables(up, null, null, null);
            expandedListToggle.setCompoundDrawablePadding(ProTheme.dpi(ctx, 8));
        }
    }

    private void buildCompactPlaylistStrip() {
        compactPlaylistStrip = new LinearLayout(ctx);
        compactPlaylistStrip.setGravity(Gravity.CENTER_VERTICAL);
        compactPlaylistTitle = ProPages.label(ctx, s(R.string.player_now_nothing), 13f, ProTheme.TEXT, 0f);
        // 2026-12-11: a long title scrolls slowly across the strip instead of ending in "...".
        // compactPlaylistTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        compactPlaylistTitle.setSingleLine(true);
        compactPlaylistTitle.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
        compactPlaylistTitle.setMarqueeRepeatLimit(-1);
        compactPlaylistTitle.setHorizontallyScrolling(true);
        compactPlaylistTitle.setSelected(true);
        // compactPlaylistStrip.addView(compactPlaylistTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        // 2026-12-12: no song title in the corner ("It says Iceblink Luck, a song title in the corner.
        // That sucks. Make it stop."). The title view is kept off screen; the buttons share the width.
        compactPrev = compactButton("skip_previous", R.string.player_prev,
                () -> transport(PlaybackState.ACTION_SKIP_TO_PREVIOUS, engine::previous));
        // 2026-12-13: one play/pause button with a fixed play/pause symbol, lit while playing (owner:
        // "Either make it a hybrid button symbol or make separate buttons"). Old icon: "play_arrow".
        // compactPlay = compactButton("play_pause", R.string.player_play, () -> {
        //     boolean playing = compactPlay.isSelected();
        //     transport(playing ? PlaybackState.ACTION_PAUSE : PlaybackState.ACTION_PLAY, engine::togglePlay);
        // });
        // compactStop = compactButton("stop", R.string.player_stop, () -> transport(PlaybackState.ACTION_STOP, engine::stop));
        // compactNext = compactButton("skip_next", R.string.player_next,
        //         () -> transport(PlaybackState.ACTION_SKIP_TO_NEXT, engine::next));
        // 2026-12-13: separate pause and play buttons in the big player's order: prev, pause, play, next,
        // stop (owner: "Can the playlist buttons be the same play pause setup as the other parts?").
        compactPause = compactButton("pause", R.string.player_pause,
                () -> transport(PlaybackState.ACTION_PAUSE, engine::pause));
        compactPlay = compactButton("play_arrow", R.string.player_play,
                () -> transport(PlaybackState.ACTION_PLAY, this::playPressed));
        compactNext = compactButton("skip_next", R.string.player_next,
                () -> transport(PlaybackState.ACTION_SKIP_TO_NEXT, engine::next));
        compactStop = compactButton("stop", R.string.player_stop, () -> transport(PlaybackState.ACTION_STOP, engine::stop));
        compactNow = compactButton("open_in_full", R.string.player_big_view, () -> {
            ps.bigView = true;
            ps.saveSettings();
            applyMode();
        });
        listMode.addView(compactPlaylistStrip, ProPages.fullWidth(ctx, 2));
    }

    private ProPlayerViews.IconButton compactButton(String icon, int label, Runnable action) {
        ProPlayerViews.IconButton b = new ProPlayerViews.IconButton(ctx, icon, 44, 18, s(label)).flush();
        b.setOnClickListener(v -> action.run());
        // compactPlaylistStrip.addView(b);
        compactPlaylistStrip.addView(evenCell(b), new LinearLayout.LayoutParams(0, -2, 1f));
        return b;
    }

    // private void syncCompactPlaylist(CharSequence title, boolean playing) {
    //     compactPlaylistTitle.setText(title == null || title.length() == 0 ? s(R.string.player_now_nothing) : title);
    //     // Old: compactPlay.setIcon(playing ? "pause" : "play_arrow", s(playing ? R.string.player_pause : R.string.player_play));
    //     compactPlay.setIcon("play_pause", s(playing ? R.string.player_pause : R.string.player_play));
    //     compactPlay.setSelected(playing);
    //     compactPlay.setLit(playing);
    // }
    // 2026-12-13: play lit while playing, pause lit while paused, as in the big player.
    private void syncCompactPlaylist(CharSequence title, boolean playing, boolean paused) {
        compactPlaylistTitle.setText(title == null || title.length() == 0 ? s(R.string.player_now_nothing) : title);
        compactPlay.setLit(playing);
        compactPause.setLit(paused);
    }

    private void syncCompactPlayerVisibility() {
        boolean hide = expandedListOpen || ps.subTab == PlayerStore.SUB_PODCASTS;
        boolean compact = !hide
                && (ps.subTab == PlayerStore.SUB_PLAYLIST || ps.subTab == PlayerStore.SUB_FOLDERS);
        int visibility = hide || compact ? View.GONE : View.VISIBLE;
        // compactPlaylistStrip.setVisibility(compact ? View.VISIBLE : View.GONE);
        // 2026-12-15: the selector screen holds only the selector; the player is one screen up.
        visibility = View.GONE;
        compactPlaylistStrip.setVisibility(View.GONE);
        small.panel.setVisibility(visibility);
        small.transport.setVisibility(visibility);
        small.volumeRow.setVisibility(visibility);
    }

    private void syncPlaylistEditorActions() {
        int count = engine.queue().size();
        boolean hasSelection = selected >= 0 && selected < count;
        playlistPlay.setEnabled(hasSelection);
        playlistMoveUp.setEnabled(hasSelection && selected > 0);
        playlistMoveDown.setEnabled(hasSelection && selected < count - 1);
    }

    private void moveSelected(int offset) {
        int from = selected;
        int to = from + offset;
        if (from < 0 || to < 0 || to >= engine.queue().size()) return;
        selected = to;
        if (!engine.moveTrack(from, to)) selected = from;
        else if (to < list.getFirstVisiblePosition() || to > list.getLastVisiblePosition()) {
            list.smoothScrollToPosition(to);
        }
    }

    private static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    private String s(int id) { return ctx.getString(id); }

    // ---------------------------------------------------------------------------------------------
    // Now-playing block: built twice (list mode and big mode) from the same parts
    // ---------------------------------------------------------------------------------------------

    /** Stable line box, independent of the text currently shown. Includes scaled font padding. */
    private static int oneLineHeight(TextView tv) {
        android.graphics.Paint.FontMetricsInt fm = tv.getPaint().getFontMetricsInt();
        return Math.max(tv.getLineHeight(), fm.bottom - fm.top)
                + tv.getCompoundPaddingTop() + tv.getCompoundPaddingBottom();
    }

    private final class NowViews {
        final boolean isBig;
        final LinearLayout panel;
        final MetalPanelDrawable panelBg;
        final ProPlayerViews.ArtView art;
        final FrameLayout artBox;
        final FrameLayout artSlot;
        /** 2026-12-11: the cover's largest size; it shrinks below this to fit the screen. */
        final TextView title;
        final TextView artist;
        final TextView format;
        final TextView time;
        final TextView timeEnd;
        final ProPlayerViews.IconButton modeBtn;
        final SpectrumBarsView spectrum;
        /** 2026-12-15: Now Playing only, the analyzer with the title, artist and format line laid over it. */
        FrameLayout specBox;
        LinearLayout standardMetadata;
        FrameLayout radioOverlay;
        TextView radioChannel, radioStation, radioArtist, radioTitle;

        // Podcast timing uses the analyzer's existing third line, not an extra row below the seek bar.
        TextView podcastTime;
        LinearLayout timelineTimes;
        final ProPlayerViews.SteelSlider seek;
        final LinearLayout seekBlock;
        final LinearLayout transport;
        final ProPlayerViews.IconButton prev, pause, play, next, stop;
        final LinearLayout volumeRow;
        final ProPages.IconView volIcon;
        /** 2026-12-08: round speaker button (mockups); a tap mutes or restores the player volume. */
        final ProPlayerViews.IconButton volBtn;
        final ProPlayerViews.SteelSlider volume;
        final ProPlayerViews.IconButton shuffle, repeat;
        /** 2026-12-14: podcast speed, shown in place of shuffle and repeat while an episode plays. */
        final ProPlayerViews.IconButton speed;
        final LinearLayout vuRow;
        final MetalPanelDrawable vuPanel;
        final AnalogVuView vuL, vuR;

        private void addRadioOverlay() {
            radioOverlay = new FrameLayout(ctx);
            radioOverlay.setPadding(ProTheme.dpi(ctx, 10), ProTheme.dpi(ctx, 5),
                    ProTheme.dpi(ctx, 10), ProTheme.dpi(ctx, 5));
            specBox.addView(radioOverlay, match());

            LinearLayout corners = new LinearLayout(ctx);
            corners.setOrientation(LinearLayout.HORIZONTAL);
            radioChannel = radioLabel(11f, 0xFFFFFFFF, Gravity.START | Gravity.CENTER_VERTICAL);
            radioStation = radioLabel(11f, 0xFFFFFFFF, Gravity.END | Gravity.CENTER_VERTICAL);
            corners.addView(radioChannel, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, oneLineHeight(radioChannel)));
            corners.addView(radioStation, new LinearLayout.LayoutParams(
                    0, oneLineHeight(radioStation), 1));
            radioOverlay.addView(corners, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

            LinearLayout track = new LinearLayout(ctx);
            track.setGravity(Gravity.CENTER);
            track.setOrientation(LinearLayout.VERTICAL);
            radioArtist = radioLabel(21f, 0xFFFFFFFF, Gravity.CENTER);
            radioTitle = radioLabel(16.5f, 0xFFE0E0E0, Gravity.CENTER);
            track.addView(radioArtist, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, oneLineHeight(radioArtist)));
            track.addView(radioTitle, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, oneLineHeight(radioTitle)));
            FrameLayout.LayoutParams trackParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            trackParams.topMargin = oneLineHeight(radioStation);
            radioOverlay.addView(track, trackParams);
            radioOverlay.setVisibility(View.GONE);
        }

        NowViews(boolean isBig) {
            this.isBig = isBig;
            panel = new LinearLayout(ctx);
            panel.setOrientation(LinearLayout.VERTICAL);
            panelBg = new MetalPanelDrawable(ctx, MetalPanelDrawable.FRAME, 14, accent);
            // panel.setBackground(panelBg);
            // 2026-12-15: Now Playing has one metal frame, the page's own (owner: "Lose the double layer
            // metal thing."); the panel inside it has no frame of its own.
            if (!isBig) panel.setBackground(panelBg);
            int p = ProTheme.dpi(ctx, isBig ? 18 : 14);
            // 2026-12-08: tighter list-view panel. Old: panel.setPadding(p, ProTheme.dpi(ctx, 14), p, ProTheme.dpi(ctx, 12));
            // if (isBig) panel.setPadding(p, ProTheme.dpi(ctx, 14), p, ProTheme.dpi(ctx, 12));
            if (isBig) panel.setPadding(0, 0, 0, 0);
            else panel.setPadding(ProTheme.dpi(ctx, 8), ProTheme.dpi(ctx, 4), ProTheme.dpi(ctx, 8), ProTheme.dpi(ctx, 2));

            art = new ProPlayerViews.ArtView(ctx, isBig ? 18 : 12);
            // 2026-12-08: Old: title = ProPages.label(ctx, "", isBig ? 21f : 17f, accent, 0.02f);
            // 2026-12-13: white. Old: title = ProPages.label(ctx, "", isBig ? 21f : 18f, accent, 0f);
            title = ProPages.label(ctx, "", isBig ? 21f : 18f, 0xFFFFFFFF, 0f);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            // 2026-12-08: bold white artist in the list view, as in the mockups. Old:
            // artist = ProPages.label(ctx, "", isBig ? 15f : 13.5f, ProTheme.TEXT, 0.02f);
            // artist.setTypeface(ProTheme.FACE);
            artist = ProPages.label(ctx, "", isBig ? 15f : 15f, ProTheme.TEXT, 0f);
            if (isBig) artist.setTypeface(ProTheme.FACE);
            artist.setEllipsize(android.text.TextUtils.TruncateAt.END);
            format = ProPages.label(ctx, "", isBig ? 12f : 11.5f, ProTheme.TEXT_DIM, 0.08f);
            format.setTypeface(ProTheme.FACE);
            format.setEllipsize(android.text.TextUtils.TruncateAt.END);
            // 2026-12-08: big accent time at the right in the list view (mockups). Old:
            // time = ProPages.label(ctx, "", isBig ? 12.5f : 13f, ProTheme.TEXT, 0.04f);
            // time.setTypeface(ProTheme.FACE);
            time = ProPages.label(ctx, "", isBig ? 12.5f : 16f, ProTheme.TEXT, isBig ? 0.04f : 0f);
            if (isBig) time.setTypeface(ProTheme.FACE);
            timeEnd = ProPages.label(ctx, "", 12.5f, ProTheme.TEXT_DIM, 0.04f);
            timeEnd.setTypeface(ProTheme.FACE);
            timeEnd.setGravity(Gravity.END);
            // 2026-12-08: smaller in the list view, where it sits on the cover. Old size 38, icon 20.
            modeBtn = new ProPlayerViews.IconButton(ctx, isBig ? "view_list" : "open_in_full", isBig ? 38 : 28, isBig ? 20 : 15,
                    s(isBig ? R.string.player_list_view : R.string.player_big_view));
            modeBtn.setOnClickListener(v -> {
                ps.bigView = !ps.bigView;
                ps.saveSettings();
                applyMode();
            });
            spectrum = new SpectrumBarsView(ctx, isBig);
            spectrum.setOnClickListener(v -> { if (!c.hasAudioPermission()) c.host.requestAudioPermission(); });
            seek = new ProPlayerViews.SteelSlider(ctx, s(R.string.player_seek));
            seek.setListener(new ProPlayerViews.SteelSlider.Listener() {
                @Override public void onSliding(float v) {
                    // 2026-12-12: while following another app, the slider shows and seeks its timeline
                    // ("The line gadget doesn't connect to the timeline in Suno. Could it?" "Yes").
                    if (showingExternalPlayback) {
                        if (externalDurMs > 0) setExternalTimeText(NowViews.this, (long) (v * externalDurMs), externalDurMs);
                        return;
                    }
                    long dur = engine.durationMs();
                    if (dur > 0) setTimeText(NowViews.this, (long) (v * dur), dur);
                }
                @Override public void onSlid(float v) {
                    if (showingExternalPlayback) {
                        if (externalCanSeek && externalDurMs > 0) seekExternal((long) (v * externalDurMs));
                        return;
                    }
                    long dur = engine.durationMs();
                    if (dur > 0) engine.seekTo((long) (v * dur));
                }
            });

            if (isBig) {
                // Title row with the switch at the right, then a big centred cover.
                // 2026-12-15 (owner's mockup f, "That screenshot above is perfect."): no NOW PLAYING title row,
                // and no list-view button; the lists are one scroll down ("All one scrolling screen."). Old:
                // FrameLayout top = new FrameLayout(ctx);
                // top.addView(new ProWidgets.SectionTitle(ctx, s(R.string.player_now_playing), null, 13f, true),
                //         new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                //                 Gravity.CENTER_VERTICAL));
                // top.addView(modeBtn, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                //         ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL));
                // panel.addView(top, ProPages.fullWidth(ctx, 0));
                // The box takes all height remaining above the analyzer. Opening the
                // header takes height from this box, never from the analyzer or controls.
                LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
                alp.topMargin = ProTheme.dpi(ctx, 4);
                artBox = new FrameLayout(ctx);
                art.useRecessedScreen();
                artBox.addView(art, match());
                artSlot = new FrameLayout(ctx) {
                    @Override protected void onMeasure(int widthSpec, int heightSpec) {
                        int limit = Math.min(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
                        if (limit <= ProTheme.dpi(ctx, 10)) limit = 0;
                        int side = Math.round(limit * .90f);
                        ViewGroup.LayoutParams box = artBox.getLayoutParams();
                        box.width = side;
                        box.height = side;
                        if (coverView != null && coverView.getParent() == this) {
                            ViewGroup.LayoutParams expanded = coverView.getLayoutParams();
                            expanded.width = limit;
                            expanded.height = limit;
                        }
                        super.onMeasure(widthSpec, heightSpec);
                    }
                };
                artSlot.addView(artBox, new FrameLayout.LayoutParams(0, 0,
                        Gravity.CENTER));
                panel.addView(artSlot, alp);
                art.setOnClickListener(v -> showCoverView(COVER_MUSIC));
                title.setGravity(Gravity.CENTER);
                artist.setGravity(Gravity.CENTER);
                format.setGravity(Gravity.CENTER);
                // 2026-12-13: title, artist and format in a dark sunken window, not on the metal (owner:
                // "All the title listings."). Old:
                // panel.addView(title, ProPages.fullWidth(ctx, 14));
                // panel.addView(artist, ProPages.fullWidth(ctx, 2));
                // panel.addView(format, ProPages.fullWidth(ctx, 4));
                LinearLayout bigWindow = new LinearLayout(ctx);
                bigWindow.setOrientation(LinearLayout.VERTICAL);
                // 2026-12-14 (mockup): the title, artist and status lie over the bottom of the cover on a
                // dark fade, so they take no height ("overlay the title info onto the image so it doesn't
                // waste height"). Old:
                // bigWindow.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 10, accent));
                // bigWindow.setPadding(ProTheme.dpi(ctx, 12), ProTheme.dpi(ctx, 8), ProTheme.dpi(ctx, 12), ProTheme.dpi(ctx, 8));
                android.graphics.drawable.GradientDrawable fade = new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{0x00000000, 0xA0000000, 0xE6000000});
                float fr = ProTheme.dp(ctx, 13);
                fade.setCornerRadii(new float[]{0, 0, 0, 0, fr, fr, fr, fr});
                // 2026-12-15 (mockup f): the text moved off the cover onto the analyzer, with no fade. Old:
                // bigWindow.setBackground(fade);
                // bigWindow.setPadding(ProTheme.dpi(ctx, 12), ProTheme.dpi(ctx, 40), ProTheme.dpi(ctx, 12), ProTheme.dpi(ctx, 12));
                // for (TextView tv : new TextView[]{title, artist, format}) {
                //     tv.setShadowLayer(ProTheme.dp(ctx, 3), 0, ProTheme.dp(ctx, 1), 0xCC000000);
                // }
                // Leave one artist-sized blank line above and below the three metadata lines.
                android.graphics.Paint.FontMetricsInt blankMetrics = artist.getPaint().getFontMetricsInt();
                int blankLine = Math.max(artist.getLineHeight(), blankMetrics.bottom - blankMetrics.top);
                bigWindow.setPadding(ProTheme.dpi(ctx, 10), blankLine,
                        ProTheme.dpi(ctx, 10), blankLine);
                // 2026-12-15: no black outline around the text (owner saw a mockup without it: "Better."). Old:
                // for (TextView tv : new TextView[]{title, artist, format}) {
                //     tv.setShadowLayer(ProTheme.dp(ctx, 4), 0, ProTheme.dp(ctx, 1), 0xFF000000);
                // }
                for (TextView tv : new TextView[]{title, artist, format}) tv.setShadowLayer(0, 0, 0, 0);
                format.setTextColor(0xFFE0E0E0);
                bigWindow.addView(title, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, oneLineHeight(title)));
                bigWindow.addView(artist, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, oneLineHeight(artist)));
                // 2026-12-15: the format line is back, now with the BPM ("Then you could even put back the info.").
                FrameLayout thirdLine = new FrameLayout(ctx);
                podcastTime = ProPages.label(ctx, "", 13f, 0xFFFFFFFF, 0.02f);
                podcastTime.setTypeface(ProTheme.FACE);
                podcastTime.setGravity(Gravity.CENTER);
                podcastTime.setVisibility(View.GONE);
                int thirdHeight = Math.max(oneLineHeight(format), oneLineHeight(podcastTime));
                thirdLine.addView(format, match());
                thirdLine.addView(podcastTime, match());
                bigWindow.addView(thirdLine, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, thirdHeight));
                // 2026-12-14: no third line (format or "External playback controls") on the cover (owner:
                // "That third line is info no one needs." "Yes"). Old:
                // bigWindow.addView(format, ProPages.fullWidth(ctx, 4));
                // panel.addView(bigWindow, ProPages.fullWidth(ctx, 14));
                int wi = ProTheme.dpi(ctx, 5);  // ArtView's inset
                FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
                wlp.setMargins(wi, 0, wi, wi);
                // artBox.addView(bigWindow, wlp);
                // 2026-12-14 (mockup): the spectrum right under the cover, inside this panel.
                // LinearLayout.LayoutParams bsp = new LinearLayout.LayoutParams(side, ProTheme.dpi(ctx, 56));
                // bsp.gravity = Gravity.CENTER_HORIZONTAL;
                // bsp.topMargin = ProTheme.dpi(ctx, 10);
                // panel.addView(spectrum, bsp);
                // 2026-12-15 (mockup f): a taller analyzer ("Make the analyzer taller."), the same SpectrumBarsView
                // as everywhere, with the title in white centred over it ("visualizer with title centered in white").
                specBox = new FrameLayout(ctx);
                spectrum.setBackground(new ProPlayerViews.RecessedScreen(ctx, 12, true));
                specBox.addView(spectrum, match());
                bigWindow.setGravity(Gravity.CENTER);
                standardMetadata = bigWindow;
                specBox.addView(bigWindow, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
                // The analyzer fits three text rows and one blank line above and below,
                // accounting for the user's font scale and font padding.
                int metadataHeight = bigWindow.getPaddingTop() + bigWindow.getPaddingBottom();
                metadataHeight += oneLineHeight(title) + oneLineHeight(artist) + thirdHeight;
                LinearLayout.LayoutParams bsp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, metadataHeight);
                bsp.gravity = Gravity.CENTER_HORIZONTAL;
                bsp.topMargin = ProTheme.dpi(ctx, 4);
                panel.addView(specBox, bsp);
                addRadioOverlay();

                vuRow = new LinearLayout(ctx);
                vuRow.setOrientation(LinearLayout.HORIZONTAL);
                vuPanel = new MetalPanelDrawable(ctx, MetalPanelDrawable.FRAME, 14, accent);
                vuRow.setBackground(vuPanel);
                int vp = ProTheme.dpi(ctx, 16);
                vuRow.setPadding(vp, ProTheme.dpi(ctx, 14), vp, ProTheme.dpi(ctx, 14));
                vuL = new AnalogVuView(ctx, "L");
                vuR = new AnalogVuView(ctx, "R");
                LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                vl.rightMargin = ProTheme.dpi(ctx, 8);
                LinearLayout.LayoutParams vr = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                vr.leftMargin = ProTheme.dpi(ctx, 8);
                vuRow.addView(vuL, vl);
                vuRow.addView(vuR, vr);

                seekBlock = new LinearLayout(ctx);
                seekBlock.setOrientation(LinearLayout.VERTICAL);
                // 2026-12-14 (mockup): the seek bar sits between the top rivets. Old:
                // seekBlock.addView(seek, ProPages.fullWidth(ctx, 0));
                LinearLayout.LayoutParams skp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ProTheme.dpi(ctx, 32));
                // Keep edge swipes outside the slider view; seeking inside is unchanged.
                skp.leftMargin = ProTheme.dpi(ctx, 16);
                skp.rightMargin = ProTheme.dpi(ctx, 16);
                seekBlock.addView(seek, skp);
                LinearLayout times = new LinearLayout(ctx);
                times.setOrientation(LinearLayout.HORIZONTAL);
                times.setPadding(ProTheme.dpi(ctx, 6), 0, ProTheme.dpi(ctx, 6), 0);
                // Reserve the same height for elapsed, duration, LIVE and empty labels.
                int timeHeight = Math.max(oneLineHeight(time), oneLineHeight(timeEnd));
                time.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                timeEnd.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                times.addView(time, new LinearLayout.LayoutParams(0, timeHeight, 1f));
                times.addView(timeEnd, new LinearLayout.LayoutParams(0, timeHeight, 1f));
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, timeHeight);
                tlp.topMargin = ProTheme.dpi(ctx, -4);
                seekBlock.addView(times, tlp);
                timelineTimes = times;
            } else {
                // Art left; title, artist, format and time right; switch in the corner.
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                // 2026-12-08: smaller cover so the track list has room on a phone (owner's test:
                // "There is no playlist view"; only one row showed). Old: int a = ProTheme.dpi(ctx, 96);
                // 2026-12-08 (mockup pass): 84dp, with the big-view switch as a small button on the
                // cover's corner. Old: int a = ProTheme.dpi(ctx, 64);
                // row.addView(art, new LinearLayout.LayoutParams(a, a));
                int a = ProTheme.dpi(ctx, 76);
                artBox = new FrameLayout(ctx);
                artSlot = artBox;
                artBox.addView(art, new FrameLayout.LayoutParams(a, a));
                artBox.addView(modeBtn, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.BOTTOM));
                art.setOnClickListener(v -> modeBtn.performClick());
                row.addView(artBox, new LinearLayout.LayoutParams(a, a));
                LinearLayout info = new LinearLayout(ctx);
                info.setOrientation(LinearLayout.VERTICAL);
                info.setPadding(ProTheme.dpi(ctx, 12), 0, 0, 0);
                LinearLayout titleRow = new LinearLayout(ctx);
                titleRow.setOrientation(LinearLayout.HORIZONTAL);
                titleRow.setGravity(Gravity.TOP);
                LinearLayout texts = new LinearLayout(ctx);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.addView(title);
                texts.addView(artist);
                titleRow.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                // 2026-12-08: the switch moved onto the cover. Old: titleRow.addView(modeBtn);
                // 2026-12-13: title, artist and format sit in a dark sunken window, not on the metal
                // ("I really don't want text on metal panels."). Old: info.addView(titleRow);
                LinearLayout textWindow = new LinearLayout(ctx);
                textWindow.setOrientation(LinearLayout.VERTICAL);
                textWindow.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 10, accent));
                textWindow.setPadding(ProTheme.dpi(ctx, 10), ProTheme.dpi(ctx, 6), ProTheme.dpi(ctx, 10), ProTheme.dpi(ctx, 6));
                textWindow.addView(titleRow);
                // 2026-12-08: format and time share one line to save height. Old:
                // info.addView(format, ProPages.fullWidth(ctx, 4));
                // info.addView(time, ProPages.fullWidth(ctx, 6));
                LinearLayout fmtTime = new LinearLayout(ctx);
                fmtTime.setOrientation(LinearLayout.HORIZONTAL);
                fmtTime.setGravity(Gravity.CENTER_VERTICAL);
                // 2026-12-08 (mockup pass): format at the left, accent time at the right. Old:
                // fmtTime.addView(time, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                // format.setPadding(ProTheme.dpi(ctx, 10), 0, 0, 0);
                // fmtTime.addView(format, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                fmtTime.addView(format, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                time.setPadding(ProTheme.dpi(ctx, 6), 0, 0, 0);
                fmtTime.addView(time, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                // 2026-12-13: in the sunken window with the title. Old: info.addView(fmtTime, ProPages.fullWidth(ctx, 0));
                textWindow.addView(fmtTime, ProPages.fullWidth(ctx, 0));
                info.addView(textWindow, ProPages.fullWidth(ctx, 0));
                // The segmented level meter under the format line, as in the mockups.
                LinearLayout.LayoutParams spl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ProTheme.dpi(ctx, 30));
                // 2026-12-13: a small gap under the text window. Old: spl.topMargin = ProTheme.dpi(ctx, -4);
                spl.topMargin = ProTheme.dpi(ctx, 6);
                spl.leftMargin = ProTheme.dpi(ctx, -12);
                spl.rightMargin = ProTheme.dpi(ctx, -12);
                info.addView(spectrum, spl);
                row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                panel.addView(row);
                // 2026-12-08: the spectrum strip stays in the big view only, so the list gets its height. Old:
                // LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                //         ProTheme.dpi(ctx, 48));
                // sp.topMargin = ProTheme.dpi(ctx, 10);
                // panel.addView(spectrum, sp);
                // panel.addView(seek, ProPages.fullWidth(ctx, 4));
                // Old: panel.addView(seek, ProPages.fullWidth(ctx, 6));
                panel.addView(seek, ProPages.fullWidth(ctx, 2));
                vuRow = null;
                vuPanel = null;
                vuL = null;
                vuR = null;
                seekBlock = null;
            }

            // Transport: prev, pause, play, next, stop (as in the mockup)
            transport = new LinearLayout(ctx);
            transport.setOrientation(LinearLayout.HORIZONTAL);
            transport.setGravity(Gravity.CENTER);
            // 2026-12-08: smaller list-view buttons. Old: int bs = isBig ? 54 : 48, ps2 = isBig ? 66 : 58;
            int bs = isBig ? 54 : 44, ps2 = isBig ? 66 : 52;
            prev = new ProPlayerViews.IconButton(ctx, isBig ? "fast_rewind" : "skip_previous", bs, 26,
                    s(isBig ? R.string.podcasts_back : R.string.player_prev));
            pause = new ProPlayerViews.IconButton(ctx, "pause", bs, 26, s(R.string.player_pause));
            play = new ProPlayerViews.IconButton(ctx, "play_arrow", ps2, 34, s(R.string.player_play));
            next = new ProPlayerViews.IconButton(ctx, isBig ? "fast_forward" : "skip_next", bs, 26,
                    s(isBig ? R.string.podcasts_forward : R.string.player_next));
            stop = new ProPlayerViews.IconButton(ctx, "stop", bs, 24, s(R.string.player_stop));
            prev.setOnClickListener(v -> {
                if (isBig && ps.subTab != PlayerStore.SUB_WEB
                        && (showingExternalPlayback || !engine.onPodcast())) jumpPlayback(-15000);
                else transport(PlaybackState.ACTION_SKIP_TO_PREVIOUS, engine::previous);
            });
            pause.setOnClickListener(v -> transport(PlaybackState.ACTION_PAUSE, engine::pause));
            play.setOnClickListener(v -> transport(PlaybackState.ACTION_PLAY, ProPlayerPage.this::playPressed));
            next.setOnClickListener(v -> {
                if (isBig && ps.subTab != PlayerStore.SUB_WEB
                        && (showingExternalPlayback || !engine.onPodcast())) jumpPlayback(30000);
                else transport(PlaybackState.ACTION_SKIP_TO_NEXT, engine::next);
            });
            stop.setOnClickListener(v -> transport(PlaybackState.ACTION_STOP, engine::stop));
            // 2026-12-08: five equal glowing square buttons across the panel (owner's mockups). Old:
            // for (View b : new View[]{prev, pause, play, next, stop}) {
            //     LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            //     lp.gravity = Gravity.CENTER_VERTICAL;
            //     FrameLayout cell = new FrameLayout(ctx);
            //     cell.addView(b, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
            //             ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
            //     transport.addView(cell, lp);
            // }
            // 2026-12-14 (mockup): shorter Now Playing buttons ("Reduce the height of the playback buttons"). Old:
            // int th = isBig ? 54 : 42;
            int th = isBig ? ProPlayerViews.TRANSPORT_BUTTON_HEIGHT_DP : 42;
            if (isBig) {
                prev.setTransportLabel(s(R.string.player_rwd));
                pause.setTransportLabel(up(R.string.player_pause));
                play.setTransportLabel(up(R.string.player_play));
                next.setTransportLabel(s(R.string.player_ffw));
                stop.setTransportLabel(up(R.string.player_stop));
            }
            for (ProPlayerViews.IconButton b : new ProPlayerViews.IconButton[]{prev, pause, play, next, stop}) {
                // 2026-12-11: buttons and stacked button rows touch ("No space. Just stick rows of buttons together.").
                b.flush().boxed(60, th);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ProTheme.dpi(ctx, th), 1f);
                // lp.leftMargin = ProTheme.dpi(ctx, 2);
                // lp.rightMargin = ProTheme.dpi(ctx, 2);
                transport.addView(b, lp);
            }

            // Volume, shuffle, repeat
            volumeRow = new LinearLayout(ctx);
            volumeRow.setOrientation(LinearLayout.HORIZONTAL);
            volumeRow.setGravity(Gravity.CENTER_VERTICAL);
            volIcon = new ProPages.IconView(ctx, "volume_up", 22);
            // 2026-12-08: a round speaker button replaces the plain icon (mockups). Old:
            // volumeRow.addView(volIcon, new LinearLayout.LayoutParams(ProTheme.dpi(ctx, 30), ProTheme.dpi(ctx, 30)));
            volBtn = new ProPlayerViews.IconButton(ctx, "volume_up", 40, 22, s(R.string.player_volume)).accentRest();
            volBtn.setOnClickListener(v -> toggleMute(v));
            volumeRow.addView(volBtn);
            volume = new ProPlayerViews.SteelSlider(ctx, s(R.string.player_volume));
            volume.setListener(new ProPlayerViews.SteelSlider.Listener() {
                @Override public void onSliding(float v) { changeVolume(volume, v, false); }
                @Override public void onSlid(float v) { changeVolume(volume, v, true); }
            });
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            vlp.leftMargin = ProTheme.dpi(ctx, 4);
            vlp.rightMargin = ProTheme.dpi(ctx, 10);
            volumeRow.addView(volume, vlp);
            // 2026-12-08: square glowing shuffle and repeat buttons (mockups). Old size 42, icon 22, round.
            // shuffle = new ProPlayerViews.IconButton(ctx, "shuffle", 42, 24, s(R.string.player_shuffle)).boxed(56, 40);
            // repeat = new ProPlayerViews.IconButton(ctx, "repeat", 42, 24, s(R.string.player_repeat_off)).boxed(56, 40);
            shuffle = new ProPlayerViews.IconButton(ctx, "shuffle", 42, 24, s(R.string.player_shuffle)).flush().boxed(56, 40);
            repeat = new ProPlayerViews.IconButton(ctx, "repeat", 42, 24, s(R.string.player_repeat_off)).flush().boxed(56, 40);
            shuffle.setOnClickListener(v -> {
                engine.setShuffle(!engine.queue().shuffle());
                // 2026-12-13: shown just above the button. Old:
                // KokerStatus.show(ctx, s(engine.queue().shuffle() ? R.string.player_shuffle_on : R.string.player_shuffle_off));
                KokerStatus.showAbove(v, s(engine.queue().shuffle() ? R.string.player_shuffle_on : R.string.player_shuffle_off));
            });
            repeat.setOnClickListener(v -> {
                int r = engine.cycleRepeat();
                // 2026-12-13: shown just above the button. Old: KokerStatus.show(ctx, s(repeatLabel(r)));
                KokerStatus.showAbove(v, s(repeatLabel(r)));
            });
            volumeRow.addView(shuffle);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            // rlp.leftMargin = ProTheme.dpi(ctx, 8);
            volumeRow.addView(repeat, rlp);
            // 2026-12-14: one Now Playing for music, radio and podcasts. While an episode plays,
            // prev/next show -15s/+30s (the engine already skips that way) and a speed button
            // takes the place of shuffle and repeat.
            speed = new ProPlayerViews.IconButton(ctx, "graphic_eq", 42, 24, s(R.string.podcasts_speed_default))
                    .flush().boxed(112, 40);
            speed.setOnClickListener(v -> {
                float now = engine.podcastSpeed();
                float[] steps = PlayerEngine.PODCAST_SPEEDS;
                int i = 0;
                while (i < steps.length && steps[i] != now) i++;
                engine.setPodcastSpeed(steps[(i + 1) % steps.length]);
                syncNow();
            });
            speed.setVisibility(View.GONE);
            volumeRow.addView(speed, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    /** 2026-12-14: podcast controls on a Now Playing panel (see NowViews.speed). */
    private void applyPodcastControls(NowViews n, boolean pod) {
        if (n.isBig) {
            // Keep the old timing row for music, radio and external media. Podcasts use the
            // third analyzer line, except while showing a loading or error message there.
            int state = engine.state();
            boolean status = state == PlayerEngine.ERROR || state == PlayerEngine.PREPARING;
            n.timelineTimes.setVisibility(pod ? View.GONE : View.VISIBLE);
            setControlHeight(n.seek, ProTheme.dpi(ctx, pod ? 28 : 32));
            setTopGap(n.artSlot, ProTheme.dpi(ctx, pod ? 2 : 4));
            setTopGap(n.specBox, ProTheme.dpi(ctx, pod ? 2 : 4));
            n.format.setVisibility(pod && !status ? View.GONE : View.VISIBLE);
            n.podcastTime.setVisibility(pod && !status ? View.VISIBLE : View.GONE);
            boolean web = ps.subTab == PlayerStore.SUB_WEB;
            n.prev.setContentDescription(s(pod ? R.string.podcasts_previous_episode : web ? R.string.player_prev : R.string.podcasts_back));
            n.next.setContentDescription(s(pod ? R.string.podcasts_next_episode : web ? R.string.player_next : R.string.podcasts_forward));
        }
        if (!n.isBig) {
            n.prev.setLabel(pod ? s(R.string.player_rwd) : null);
            n.next.setLabel(pod ? s(R.string.player_ffw) : null);
            n.pause.setLabel(pod ? s(R.string.player_pause) : null);
            n.play.setLabel(pod ? s(R.string.player_play) : null);
            n.stop.setLabel(pod ? s(R.string.player_stop) : null);
            n.prev.setIcon(pod ? "fast_rewind" : "skip_previous", s(pod ? R.string.podcasts_previous_episode : R.string.player_prev));
            n.next.setIcon(pod ? "fast_forward" : "skip_next", s(pod ? R.string.podcasts_next_episode : R.string.player_next));
        }
        n.speed.setLabel(pod ? s(R.string.podcasts_speed_short) : null);
        n.shuffle.setVisibility(pod ? View.GONE : View.VISIBLE);
        n.repeat.setVisibility(pod ? View.GONE : View.VISIBLE);
        n.speed.setVisibility(pod ? View.VISIBLE : View.GONE);
        if (pod) {
            String label = speedLabel(engine.podcastSpeed());
            n.speed.setGlyph(label);
            n.speed.setContentDescription(ctx.getString(R.string.podcasts_speed_label, label));
            n.speed.setAccent(accent);
        }
    }

    private static void setControlHeight(View view, int height) {
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp.height != height) {
            lp.height = height;
            view.setLayoutParams(lp);
        }
    }

    private static void setTopGap(View view, int gap) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) view.getLayoutParams();
        if (lp.topMargin != gap) {
            lp.topMargin = gap;
            view.setLayoutParams(lp);
        }
    }

    private static String speedLabel(float v) {
        // Same label as the Podcasts page speed button.
        return (v == Math.round(v) ? String.valueOf(Math.round(v))
                : new java.math.BigDecimal(Float.toString(v)).stripTrailingZeros().toPlainString()) + "\u00d7";
    }

    private static int repeatLabel(int r) {
        if (r == PlayerQueue.REPEAT_ALL) return R.string.player_repeat_all;
        if (r == PlayerQueue.REPEAT_ONE) return R.string.player_repeat_one;
        return R.string.player_repeat_off;
    }

    /** 2026-12-08: the speaker button mutes the player, and a second tap brings the level back. */
    private float volBeforeMute = 0.7f;

    private AudioManager mediaVolumeManager() {
        return ctx.getSystemService(AudioManager.class);
    }

    private void changeVolume(View anchor, float value, boolean finished) {
        if (!showingExternalPlayback) {
            engine.setVolume(value);
            if (finished) engine.saveVolume();
            syncVolume();
            return;
        }
        AudioManager audio = mediaVolumeManager();
        if (audio == null || audio.isVolumeFixed()) return;
        int min = audio.getStreamMinVolume(MEDIA_STREAM);
        int max = audio.getStreamMaxVolume(MEDIA_STREAM);
        int target = min + Math.round(value * (max - min));
        boolean muted = audio.isStreamMute(MEDIA_STREAM);
        if (target != audio.getStreamVolume(MEDIA_STREAM) || (muted && target > min)) {
            audio.setStreamVolume(MEDIA_STREAM, target, 0);
        }
        syncVolume();
        if (finished) KokerStatus.showAbove(anchor, s(R.string.player_media_volume));
    }

    private void toggleMute(View anchor) {
        if (showingExternalPlayback) {
            AudioManager audio = mediaVolumeManager();
            if (audio == null || audio.isVolumeFixed()) return;
            audio.adjustStreamVolume(MEDIA_STREAM, AudioManager.ADJUST_TOGGLE_MUTE, 0);
            syncVolume();
            KokerStatus.showAbove(anchor, s(R.string.player_media_volume));
            return;
        }
        if (ps.volume > 0.001f) {
            volBeforeMute = ps.volume;
            engine.setVolume(0f);
        } else {
            engine.setVolume(volBeforeMute > 0.001f ? volBeforeMute : 0.7f);
        }
        engine.saveVolume();
        syncNow();
    }

    private void playPressed() {
        if (engine.hasTrack()) { engine.play(); return; }
        // Nothing loaded yet: offer the music library.
        if (engine.queue().size() > 0) engine.playIndex(0);
        else addLibrary();
    }

    // ---------------------------------------------------------------------------------------------
    // Table (playlist / folders / radio)
    // ---------------------------------------------------------------------------------------------

    private ProPlayerViews.SteelScrollBar scrollBar;

    private void buildTable() {
        tableBox = new LinearLayout(ctx);
        // 2026-12-08: the table sits beside a steel scroll bar (mockups), so the box is a row and the
        // search, header and list go in a column inside it. Old:
        // tableBox.setOrientation(LinearLayout.VERTICAL);
        tableBox.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout tableCol = new LinearLayout(ctx);
        tableCol.setOrientation(LinearLayout.VERTICAL);
        tableBox.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 12, accent));
        int p = ProTheme.dpi(ctx, 4);
        tableBox.setPadding(p, p, p, p);

        radioSearch = new EditText(ctx);
        radioSearch.setSingleLine(true);
        radioSearch.setHint(R.string.player_radio_search_hint);
        radioSearch.setTextColor(ProTheme.TEXT);
        radioSearch.setHintTextColor(ProTheme.TEXT_MUTED);
        radioSearch.setTextSize(14f);
        radioSearch.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        radioSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        radioSearch.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 10, accent));
        int sp = ProTheme.dpi(ctx, 10);
        radioSearch.setPadding(sp, sp, sp, sp);
        android.graphics.drawable.Drawable si = ProIcons.drawable("search", ProTheme.TEXT_DIM, ProTheme.dpi(ctx, 20));
        si.setBounds(0, 0, ProTheme.dpi(ctx, 20), ProTheme.dpi(ctx, 20));
        radioSearch.setCompoundDrawables(si, null, null, null);
        radioSearch.setCompoundDrawablePadding(ProTheme.dpi(ctx, 8));
        radioSearch.setText(ps.radioQuery);
        radioSearch.setOnEditorActionListener((v, id, ev) -> {
            hideKeyboard();
            ps.radioQuery = radioSearch.getText().toString().trim();
            ps.radioFavoritesOnly = false;
            ps.saveSettings();
            loadRadio();
            return true;
        });
        // LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
        //         ViewGroup.LayoutParams.WRAP_CONTENT);
        // rlp.bottomMargin = ProTheme.dpi(ctx, 4);
        // tableCol.addView(radioSearch, rlp);
        // 2026-12-13: the station search shares the Full screen row, so stations show with the top open
        // ("The full screen button and the search button could share a row."). The search takes the
        // width the Full screen button leaves; the button keeps its full label.
        radioSearch.setMinHeight(ProTheme.dpi(ctx, 44));
        radioSearch.setEllipsize(android.text.TextUtils.TruncateAt.END);
        expandedListBar.addView(radioSearch, 0,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        // 2026-12-13: no Starter Dial label above the stations. Old:
        // radioStarterLabel = ProPages.label(ctx, s(R.string.player_radio_starter), 13f, ProTheme.TEXT, 0.04f);
        // radioStarterLabel.setAccessibilityHeading(true);
        // tableCol.addView(radioStarterLabel, ProPages.fullWidth(ctx, 3));
        folderHeading = ProPages.label(ctx, "", 15f, ProTheme.TEXT, 0f);
        folderHeading.setAccessibilityHeading(true);
        folderHeading.setSingleLine(false);
        folderHeading.setMaxLines(2);
        folderHeading.setEllipsize(android.text.TextUtils.TruncateAt.START);
        tableCol.addView(folderHeading, ProPages.fullWidth(ctx, 3));

        header = new ProPlayerViews.TableHeader(ctx);
        header.setListener(this::onHeader);
        // 2026-12-10: redraw rows while the shared playlist dividers move.
        header.setResizeListener(() -> {
            if (list != null) for (int i = 0; i < list.getChildCount(); i++) list.getChildAt(i).invalidate();
        });
        // 2026-12-11: save the playlist and folder column widths when a divider is let go, and restore them.
        restoreColumnWidths();
        header.setResizeDoneListener(() -> {
            ps.columnOffsets = playlistColumns.playlist.save() + "|" + folderTrackColumns.playlist.save()
                    + "|" + folderColumns.playlist.save();
            ps.saveSettings();
        });
        tableCol.addView(header);

        FrameLayout listHolder = new FrameLayout(ctx);
        // Folder dividers also drag from the table body. A tap or vertical swipe
        // is still dispatched to ListView; only a horizontal drag claims it.
        playlistTextSp = ps.playlistTextSize();
        // 2026-12-12: the track-number column widens with the playlist text size.
        playlistColumns.playlist.setTextScale(playlistTextSp / PlayerStore.PLAYLIST_TEXT_DEFAULT);
        // 2026-12-13: the Folders view shares the playlist text size.
        folderTrackColumns.playlist.setTextScale(playlistTextSp / PlayerStore.PLAYLIST_TEXT_DEFAULT);
        folderColumns.playlist.setTextScale(playlistTextSp / PlayerStore.PLAYLIST_TEXT_DEFAULT);
        list = new ListView(ctx) {
            private final int slop = android.view.ViewConfiguration.get(ctx).getScaledTouchSlop();
            private float originX, originY;
            private boolean possibleResize, resizing;
            // 2026-12-13: a sideways drag in the Folders view slides the names so a long one can be read.
            private boolean possibleShift, shifting;
            private float shiftStart;
            // 2026-12-11: two fingers on the playlist set its text size.
            private boolean pinching;
            // 2026-12-13: the size is followed unrounded through the pinch. Each step's scale factor is
            // tiny, and rounding every step to 0.5 sp threw it away, so pinching did nothing. Old:
            // @Override public boolean onScale(android.view.ScaleGestureDetector g) {
            //     setPlaylistTextSize(playlistTextSp * g.getScaleFactor(), false);
            //     return true;
            // }
            private float pinchSp;
            private final android.view.ScaleGestureDetector pinch = new android.view.ScaleGestureDetector(ctx,
                    new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        @Override public boolean onScaleBegin(android.view.ScaleGestureDetector g) {
                            pinchSp = playlistTextSp;
                            return true;
                        }

                        @Override public boolean onScale(android.view.ScaleGestureDetector g) {
                            pinchSp = PlayerStore.clampText(pinchSp * g.getScaleFactor());
                            setPlaylistTextSize(pinchSp, false);
                            return true;
                        }
                    });

            @Override public boolean dispatchTouchEvent(android.view.MotionEvent event) {
                int action = event.getActionMasked();
                // if (ps.subTab == PlayerStore.SUB_PLAYLIST) {
                // 2026-12-13: pinch sets the text size in the Folders view too.
                if (ps.subTab == PlayerStore.SUB_PLAYLIST || ps.subTab == PlayerStore.SUB_FOLDERS) {
                    pinch.onTouchEvent(event);
                    if (!pinching && event.getPointerCount() > 1 && !resizing) {
                        pinching = true;
                        possibleResize = false;
                        possibleShift = false;
                        shifting = false;
                        android.view.MotionEvent cancel = android.view.MotionEvent.obtain(event);
                        cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
                        try { super.dispatchTouchEvent(cancel); } finally { cancel.recycle(); }
                        requestDisallowInterceptTouchEvent(true);
                    }
                    if (pinching) {
                        if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
                            pinching = false;
                            requestDisallowInterceptTouchEvent(false);
                            setPlaylistTextSize(playlistTextSp, true);
                        }
                        return true;
                    }
                }
                if (action == android.view.MotionEvent.ACTION_DOWN) {
                    originX = event.getX();
                    originY = event.getY();
                    resizing = false;
                    // 2026-12-11: playlist columns drag from the rows too (owner: could never drag one). Old:
                    // possibleResize = ps.subTab == PlayerStore.SUB_FOLDERS && header.canResizeAt(originX);
                    possibleResize = (ps.subTab == PlayerStore.SUB_FOLDERS || ps.subTab == PlayerStore.SUB_PLAYLIST)
                            && header.canResizeAt(originX);
                    possibleShift = ps.subTab == PlayerStore.SUB_FOLDERS && !possibleResize;
                    shifting = false;
                } else if (action == android.view.MotionEvent.ACTION_MOVE && possibleShift && !shifting) {
                    int axis = PlaylistColumnLayout.dragAxis(event.getX() - originX, event.getY() - originY, slop);
                    if (axis > 0 && maxFolderShift() > 0f) {
                        shifting = true;
                        possibleShift = false;
                        shiftStart = folderShift + (event.getX() - originX);
                        android.view.MotionEvent cancel = android.view.MotionEvent.obtain(event);
                        cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
                        try { super.dispatchTouchEvent(cancel); } finally { cancel.recycle(); }
                        requestDisallowInterceptTouchEvent(true);
                    } else if (axis != 0) possibleShift = false;
                } else if (action == android.view.MotionEvent.ACTION_MOVE && possibleResize && !resizing) {
                    int axis = PlaylistColumnLayout.dragAxis(event.getX() - originX, event.getY() - originY, slop);
                    if (axis > 0) {
                        resizing = header.beginResize(originX);
                        possibleResize = false;
                        if (resizing) {
                            android.view.MotionEvent cancel = android.view.MotionEvent.obtain(event);
                            cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
                            try { super.dispatchTouchEvent(cancel); } finally { cancel.recycle(); }
                            requestDisallowInterceptTouchEvent(true);
                        }
                    } else if (axis < 0) possibleResize = false;
                }
                if (shifting) {
                    if (action == android.view.MotionEvent.ACTION_MOVE || action == android.view.MotionEvent.ACTION_UP)
                        setFolderShift(shiftStart - (event.getX() - originX));
                    if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
                        shifting = false;
                        requestDisallowInterceptTouchEvent(false);
                    }
                    return true;
                }
                if (!resizing) return super.dispatchTouchEvent(event);
                if (action == android.view.MotionEvent.ACTION_MOVE || action == android.view.MotionEvent.ACTION_UP)
                    header.resizeTo(event.getX());
                if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
                    header.finishResize();
                    requestDisallowInterceptTouchEvent(false);
                    resizing = false;
                }
                return true;
            }
        };
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setSelector(new android.graphics.drawable.ColorDrawable(0x00000000));
        list.setCacheColorHint(0x00000000);
        // 2026-12-08: the steel scroll bar beside the list replaces the thin system one.
        // Old: list.setVerticalScrollBarEnabled(true);
        list.setVerticalScrollBarEnabled(false);
        list.setFastScrollEnabled(false);
        list.setAdapter(adapter);
        list.setOnItemClickListener(this::onRowClick);
        list.setOnItemLongClickListener((AdapterView<?> parent, View view, int pos, long id) -> {
            selected = pos;
            adapter.notifyDataSetChanged();
            syncPlaylistEditorActions();
            UiStyle.hapticTick(view, ctx);
            // 2026-12-11: holding a radio station shows its full name and place.
            if (ps.subTab == PlayerStore.SUB_RADIO) {
                List<PlayerQueue.Track> st = radioRows();
                if (pos >= 0 && pos < st.size()) {
                    PlayerQueue.Track t = st.get(pos);
                    String where = t.location == null ? "" : t.location.trim();
                    KokerStatus.showLong(ctx, where.isEmpty() ? t.title : t.title + "\n" + where);
                }
            }
            return true;
        });
        listHolder.addView(list, match());
        empty = ProPages.label(ctx, "", 13.5f, ProTheme.TEXT_DIM, 0.02f);
        empty.setSingleLine(false);
        empty.setTypeface(ProTheme.FACE);
        empty.setGravity(Gravity.CENTER);
        int ep = ProTheme.dpi(ctx, 22);
        empty.setPadding(ep, ep, ep, ep);
        empty.setOnClickListener(v -> onEmptyTapped());
        listHolder.addView(empty, match());
        tableCol.addView(listHolder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        tableBox.addView(tableCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        scrollBar = new ProPlayerViews.SteelScrollBar(ctx);
        scrollBar.attach(list);
        LinearLayout.LayoutParams sbl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        sbl.leftMargin = ProTheme.dpi(ctx, 3);
        tableBox.addView(scrollBar, sbl);
    }

    // 2026-12-08: mockup columns with grid lines. Old:
    // private static final ProPlayerViews.Columns COLS_PLAYLIST = new ProPlayerViews.Columns(
    //         new float[]{34, 0, 0, 52}, new float[]{0, 0.56f, 0.44f, 0});
    // private static final ProPlayerViews.Columns COLS_FOLDERS = new ProPlayerViews.Columns(
    //         new float[]{34, 0, 64}, new float[]{0, 1f, 0});
    // private static final ProPlayerViews.Columns COLS_RADIO = new ProPlayerViews.Columns(
    //         new float[]{32, 40, 0, 0, 0}, new float[]{0, 0, 0.48f, 0.28f, 0.24f});
    private final ProPlayerViews.Columns playlistColumns = new ProPlayerViews.Columns(
            new float[]{0, 0, 0, 0}, new float[]{0, 0, 0, 0}).grid(2, 3).resizable();
    private final ProPlayerViews.Columns folderTrackColumns = new ProPlayerViews.Columns(
            new float[]{0, 0, 0, 0}, new float[]{0, 0, 0, 0}).grid(2, 3)
            .resizable(PlaylistColumnLayout.folderTracks());
    private final ProPlayerViews.Columns folderColumns = new ProPlayerViews.Columns(
            new float[]{0, 0, 0}, new float[]{0, 0, 0}).grid(2)
            .resizable(PlaylistColumnLayout.folders());
    /** Star, (no icon), station, location over genre. */
    // 2026-12-13: no radio icon beside the station names ("Don't draw a radio icon next to the station
    // names."); its column is 0 wide, so the station name starts after the star. Old:
    // private static final ProPlayerViews.Columns COLS_RADIO = new ProPlayerViews.Columns(
    //         new float[]{30, 44, 0, 0}, new float[]{0, 0, 0.56f, 0.44f}).grid(1, 3);
    // private static final ProPlayerViews.Columns COLS_RADIO = new ProPlayerViews.Columns(
    //         new float[]{30, 0, 0, 0}, new float[]{0, 0, 0.56f, 0.44f}).grid(1, 3);
    // 2026-12-14: the column is back for station logos (owner: "Use the radio station logos from that
    // free source."). A station with no logo shows an empty square, not a radio icon.
    private static final ProPlayerViews.Columns COLS_RADIO = new ProPlayerViews.Columns(
            new float[]{30, 44, 0, 0}, new float[]{0, 0, 0.56f, 0.44f}).grid(1, 3);

    // 2026-12-14: station logos load off the main thread; the table redraws once a batch arrives.
    private final java.util.Set<String> logoPending = new java.util.HashSet<>();
    private boolean logoRefreshQueued;

    private void requestLogo(final String url) {
        if (RadioDirectory.logoFailed(url) || logoPending.contains(url)) return;
        logoPending.add(url);
        final int px = Math.min(256, ProTheme.dpi(ctx, 64));
        io.execute(() -> {
            RadioDirectory.loadLogo(ctx, url, px);
            main.post(() -> {
                logoPending.remove(url);
                if (logoRefreshQueued) return;
                logoRefreshQueued = true;
                main.postDelayed(() -> { logoRefreshQueued = false; adapter.notifyDataSetChanged(); }, 250);
            });
        });
    }

    // 2026-12-14: finds a logo address for a station that has none, then loads the logo.
    private final java.util.Set<String> lookupPending = new java.util.HashSet<>();

    private void requestLogoLookup(final PlayerQueue.Track t) {
        if (t == null || t.uri == null || !lookupPending.add(t.uri)) return;
        final int px = Math.min(256, ProTheme.dpi(ctx, 64));
        io.execute(() -> {
            String fav = RadioDirectory.findLogoAddress(ctx, t);
            if (!fav.isEmpty()) RadioDirectory.loadLogo(ctx, fav, px);
            main.post(() -> {
                lookupPending.remove(t.uri);
                if (logoRefreshQueued) return;
                logoRefreshQueued = true;
                main.postDelayed(() -> { logoRefreshQueued = false; adapter.notifyDataSetChanged(); }, 250);
            });
        });
    }

    /** 2026-12-11: puts back the column widths saved by the resize-done listener. */
    private void restoreColumnWidths() {
        String[] saved = (ps.columnOffsets == null ? "" : ps.columnOffsets).split("\\|", -1);
        if (saved.length > 0) playlistColumns.playlist.restore(saved[0]);
        if (saved.length > 1) folderTrackColumns.playlist.restore(saved[1]);
        if (saved.length > 2) folderColumns.playlist.restore(saved[2]);
    }

    private void onHeader(int col) {
        // 2026-12-13: Artist in a folder's song table sorts that table.
        if (ps.subTab == PlayerStore.SUB_FOLDERS && openedFolder != null) {
            // if (col == 2) sortFolder(PlayerQueue.SORT_ARTIST);
            if (col == 1) sortFolder(SORT_FILENAME);
            else if (col == 2) sortFolder(PlayerQueue.SORT_ARTIST);
            return;
        }
        if (ps.subTab != PlayerStore.SUB_PLAYLIST) return;
        int key = col == 1 ? PlayerQueue.SORT_TITLE : col == 2 ? PlayerQueue.SORT_ARTIST : PlayerQueue.SORT_NONE;
        if (key != PlayerQueue.SORT_NONE) sortPlaylist(key);
    }

    private void sortPlaylist(int key) {
        boolean desc = ps.sortKey == key && !ps.sortDesc;
        selected = -1;
        engine.sort(key, desc);
        KokerStatus.show(ctx, ctx.getString(R.string.player_sorted,
                s(key == PlayerQueue.SORT_TITLE ? R.string.player_col_title : R.string.player_col_artist)));
    }

    /** 2026-12-13: tap Artist to sort the folder's songs A to Z, tap again for Z to A. */
    private void sortFolder(int key) {
        folderSortDesc = folderSortKey == key && !folderSortDesc;
        folderSortKey = key;
        selected = -1;
        applyFolderSort();
        // header.setSort(2, folderSortDesc);
        header.setSort(key == SORT_FILENAME ? 1 : 2, folderSortDesc);
        adapter.notifyDataSetChanged();
        // KokerStatus.show(ctx, ctx.getString(R.string.player_sorted, s(R.string.player_col_artist)));
        KokerStatus.show(ctx, ctx.getString(R.string.player_sorted,
                s(key == SORT_FILENAME ? R.string.player_col_filename : R.string.player_col_artist)));
    }

    private void applyFolderSort() {
        if (folderSortKey == PlayerQueue.SORT_NONE) return;
        // java.util.Comparator<PlayerQueue.Track> c = PlayerQueue.comparator(folderSortKey);
        java.util.Comparator<PlayerQueue.Track> c = folderSortKey == SORT_FILENAME
                ? (a, b) -> PlayerQueue.sortText(fileLabel(a)).compareTo(PlayerQueue.sortText(fileLabel(b)))
                : PlayerQueue.comparator(folderSortKey);
        java.util.Collections.sort(openedFolderItems(), folderSortDesc ? c.reversed() : c);
    }

    private void onRowClick(AdapterView<?> parent, View view, int pos, long id) {
        selected = pos;
        switch (ps.subTab) {
            case PlayerStore.SUB_PLAYLIST:
                if (!expandedListOpen) {
                    if (pos == engine.queue().currentIndex() && !engine.onRadio() && !engine.onPodcast()) engine.togglePlay();
                    else engine.playIndex(pos);
                }
                syncPlaylistEditorActions();
                break;
            case PlayerStore.SUB_FOLDERS:
                if (openedFolder == null) {
                    openFolder(pos);
                    return;
                }
                List<PlayerQueue.Track> found = openedFolderItems();
                if (pos >= 0 && pos < found.size()) openFolderTrack(found.get(pos));
                break;
            case PlayerStore.SUB_RADIO: {
                List<PlayerQueue.Track> st = radioRows();
                if (pos >= st.size()) return;
                // The star column toggles a favorite; anywhere else plays the station.
                ProPlayerViews.TableRow row = (ProPlayerViews.TableRow) view;
                float[][] l = COLS_RADIO.layout(row.getWidth(), 10 * d, d);
                float x = lastTouchX(view);
                if (x >= 0 && x < l[0][1]) toggleFavorite(st.get(pos));
                else engine.playStation(st, pos);
                break;
            }
            default:
        }
        adapter.notifyDataSetChanged();
    }

    private float lastRowTouchX = -1;

    private float lastTouchX(View row) { return lastRowTouchX; }

    private void onEmptyTapped() {
        if (ps.subTab == PlayerStore.SUB_PLAYLIST) addLibrary();
        else if (ps.subTab == PlayerStore.SUB_FOLDERS) loadFolders(true);
        else if (ps.subTab == PlayerStore.SUB_RADIO && !ps.radioFavoritesOnly) loadRadio();
    }

    private final class Adapter extends BaseAdapter {
        @Override public int getCount() {
            switch (ps.subTab) {
                case PlayerStore.SUB_PLAYLIST: return engine.queue().size();
                // case PlayerStore.SUB_FOLDERS: return openedFolder == null ? folders.size() : openedFolderItems().size();
                case PlayerStore.SUB_FOLDERS: return openedFolder == null ? folderRows.size() : openedFolderItems().size();
                case PlayerStore.SUB_RADIO: return radioRows().size();
                default: return 0;
            }
        }

        @Override public Object getItem(int i) { return i; }

        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int i, View convert, ViewGroup parent) {
            ProPlayerViews.TableRow row;
            if (convert instanceof ProPlayerViews.TableRow) row = (ProPlayerViews.TableRow) convert;
            else {
                row = new ProPlayerViews.TableRow(ctx);
                row.setOnTouchListener((v, e) -> {
                    if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) lastRowTouchX = e.getX();
                    return false;
                });
            }
            row.setAccent(accent);
            // 2026-12-11: playlist text size (pinch or ⋮ > Playlist text size); 14 sp was the compact size. Old:
            // row.setCompactText(ps.subTab == PlayerStore.SUB_PLAYLIST);
            // if (ps.subTab == PlayerStore.SUB_PLAYLIST) {
            // 2026-12-13: the Folders view follows the playlist text size too.
            if (ps.subTab == PlayerStore.SUB_PLAYLIST || ps.subTab == PlayerStore.SUB_FOLDERS) {
                float k = playlistTextSp / PlayerStore.PLAYLIST_TEXT_DEFAULT;
                row.setTextSizes(playlistTextSp, 13f * k, 13f * k, k);
            } else row.setTextSizes(16f, 15.5f, 13f, 1f);
            row.titleShift = ps.subTab == PlayerStore.SUB_FOLDERS ? folderShift : 0f;
            for (int k = 0; k < row.cells.length; k++) row.cells[k] = null;
            // 2026-12-08: second lines and signal bars (radio mockup) are off unless set below.
            for (int k = 0; k < row.sub.length; k++) row.sub[k] = null;
            boolean two = ps.subTab == PlayerStore.SUB_RADIO;
            if (row.twoLine != two) { row.twoLine = two; row.requestLayout(); }
            row.logo = null;  // 2026-12-14
            row.selected = i == selected;
            switch (ps.subTab) {
                case PlayerStore.SUB_PLAYLIST: {
                    PlayerQueue.Track t = engine.queue().get(i);
                    row.cols = playlistColumns;
                    row.align = new int[]{0, 0, 0, 1};
                    row.titleCol = 1;
                    row.logoCol = -1;
                    boolean cur = !engine.onRadio() && !engine.onPodcast() && i == engine.queue().currentIndex();
                    row.playing = cur && engine.hasTrack();
                    row.markCol = -1;
                    row.mark = 0;
                    row.cells[0] = String.valueOf(i + 1);
                    row.cells[1] = t == null ? "" : t.title;
                    String artist = t == null || t.artist.isEmpty() ? "—" : t.artist;
                    row.cells[2] = artist;
                    row.cells[3] =
                            t == null || t.durationMs <= 0 ? "" : PlayerQueue.time(t.durationMs);
                    break;
                }
                case PlayerStore.SUB_FOLDERS: {
                    if (openedFolder != null) {
                        List<PlayerQueue.Track> tracks = openedFolderItems();
                        PlayerQueue.Track t = i < tracks.size() ? tracks.get(i) : null;
                        row.cols = folderTrackColumns;
                        row.align = new int[]{0, 0, 0, 1};
                        row.titleCol = 1;
                        row.logoCol = -1;
                        row.markCol = -1;
                        row.mark = 0;
                        PlayerQueue.Track current = engine.current();
                        row.playing = t != null && current != null && engine.isPlaying() && t.key().equals(current.key());
                        row.cells[0] = String.valueOf(i + 1);
                        row.cells[1] = t == null ? "" : fileLabel(t);
                        row.cells[2] = t == null || t.artist.isEmpty() ? "—" : t.artist;
                        row.cells[3] = t == null || t.durationMs <= 0 ? "" : PlayerQueue.time(t.durationMs);
                        break;
                    }
                    // Map.Entry<String, List<PlayerQueue.Track>> f = folders.get(i);
                    // 2026-12-13: one level of the folder tree; counts include subfolders.
                    FolderRow f = folderRows.get(i);
                    row.cols = folderColumns;
                    row.align = new int[]{0, 0, 1};
                    row.titleCol = 1;
                    row.logoCol = -1;
                    row.playing = false;
                    row.markCol = 0;
                    row.mark = 4;
                    // row.cells[1] = f.getKey();
                    // row.cells[2] = ctx.getResources().getQuantityString(R.plurals.player_tracks, f.getValue().size(),
                    //         f.getValue().size());
                    row.cells[1] = f.here ? s(R.string.player_folder_songs_here) : f.name;
                    row.cells[2] = ctx.getResources().getQuantityString(R.plurals.player_tracks, f.count, f.count);
                    break;
                }
                case PlayerStore.SUB_RADIO: {
                    List<PlayerQueue.Track> st = radioRows();
                    PlayerQueue.Track t = st.get(i);
                    row.cols = COLS_RADIO;
                    row.align = new int[]{0, 0, 0, 0};
                    row.titleCol = 2;
                    row.markCol = 0;
                    row.mark = isSaved(t) ? 3 : 2;
                    // row.logoCol = 1;
                    // row.logoCol = -1; // 2026-12-13: no radio icon
                    row.logoCol = 1;  // 2026-12-14: station logo
                    // row.logo = RadioDirectory.cachedLogo(t.favicon);
                    // if (row.logo == null) requestLogo(t.favicon);
                    // 2026-12-14: stations with no logo address are looked up once in Radio Browser.
                    String fav = RadioDirectory.logoAddress(ctx, t);
                    if (fav == null) { row.logo = null; requestLogoLookup(t); }
                    else {
                        row.logo = RadioDirectory.cachedLogo(fav);
                        if (row.logo == null) requestLogo(fav);
                    }
                    PlayerQueue.Track cur = engine.current();
                    row.playing = engine.onRadio() && cur != null && cur.key().equals(t.key());
                    row.cells[2] = t.title;
                    // 2026-12-08: location over genre in one column, then signal bars (radio mockup). Old:
                    // row.cells[3] = t.genre.isEmpty() ? "—" : t.genre;
                    // row.cells[4] = t.location;
                    row.cells[3] = t.location.isEmpty() ? "—" : t.location;
                    row.sub[3] = t.genre.isEmpty() ? "—" : t.genre;
                    break;
                }
                default:
            }
            row.invalidate();
            return row;
        }
    }

    // =============================================================================================
    // Sub-tabs and buttons
    // =============================================================================================

    private boolean dedicatedPodcasts;
    private int previousMusicTab = PlayerStore.SUB_PLAYLIST;

    void showPodcastDestination(boolean active) {
        if (dedicatedPodcasts == active) return;
        dedicatedPodcasts = active;
        if (active) {
            if (ps.subTab != PlayerStore.SUB_PODCASTS) previousMusicTab = ps.subTab;
            if (expandedListOpen) setExpandedListOpen(false);
            ps.bigView = true;
            selectSub(PlayerStore.SUB_PODCASTS);
        } else {
            subTabs.setSelected(previousMusicTab);
            selectSub(previousMusicTab);
        }
        applyMode();
    }

    /** Mode shortcuts open the player; the list control and swipe open the lower deck. */
    private void onModeButton(int i) {
        if (expandedListOpen) setExpandedListOpen(false);
        if (i == PlayerStore.SUB_PODCASTS) {
            c.openTab(EqStore.PRO_TAB_PODCASTS);
            showNowPlaying();
            return;
        }
        if (dedicatedPodcasts) {
            previousMusicTab = i;
            c.openTab(EqStore.PRO_TAB_PLAYER);
        } else if (i != ps.subTab) {
            selectSub(i);
        } else {
            subTabs.setSelected(i);
        }
        if (i == PlayerStore.SUB_SETTINGS) {
            // Settings is a lower-deck utility, not a player type.
            if (ps.bigView) { ps.bigView = false; ps.saveSettings(); applyMode(); }
        } else {
            showNowPlaying();
        }
    }

    private void selectSub(int i) {
        hideCoverView();  // 2026-12-12
        hideKeyboard();
        ps.subTab = i;
        ps.saveSettings();
        selected = -1;
        applySub();
        syncNow();  // 2026-12-14: Web switches the player at once, not on the next tick
    }

    private void applySub() {
        int sub = ps.subTab;
        list.setVerticalScrollBarEnabled(sub == PlayerStore.SUB_PLAYLIST);
        scrollBar.setVisibility(sub == PlayerStore.SUB_PLAYLIST ? View.GONE : View.VISIBLE);
        boolean table = sub == PlayerStore.SUB_PLAYLIST || sub == PlayerStore.SUB_FOLDERS || sub == PlayerStore.SUB_RADIO;
        // subTabs.setVisibility(dedicatedPodcasts || expandedListOpen ? View.GONE : View.VISIBLE);
        subTabs.setVisibility(View.VISIBLE);  // 2026-12-14: on every player screen
        subTabs.setSelected(sub);
        syncExpandedListBar();
        syncCompactPlayerVisibility();
        podcasts.view().setVisibility(sub == PlayerStore.SUB_PODCASTS ? View.VISIBLE : View.GONE);
        if (sub == PlayerStore.SUB_PODCASTS) podcasts.onShown();
        tableBox.setVisibility(table ? View.VISIBLE : View.GONE);
        settingsBox.setVisibility(sub == PlayerStore.SUB_SETTINGS ? View.VISIBLE : View.GONE);
        webBox.setVisibility(sub == PlayerStore.SUB_WEB ? View.VISIBLE : View.GONE);  // 2026-12-13
        // 2026-12-14: the spectrum strip beside the cover is much taller in Web (owner: "Just make the one
        // at the top a lot bigger."). Other views keep the 30 dp strip.
        ViewGroup.LayoutParams sslp = small.spectrum.getLayoutParams();
        int ssh = ProTheme.dpi(ctx, sub == PlayerStore.SUB_WEB ? 120 : 30);
        if (sslp != null && sslp.height != ssh) {
            sslp.height = ssh;
            small.spectrum.setLayoutParams(sslp);
        }
        radioSearch.setVisibility(sub == PlayerStore.SUB_RADIO && !ps.radioFavoritesOnly ? View.VISIBLE : View.GONE);
        // syncRadioStarterLabel();
        // 2026-12-13: Radio has no Station / Location header bar; the other tables keep theirs.
        header.setVisibility(sub == PlayerStore.SUB_RADIO ? View.GONE : View.VISIBLE);
        // folderHeading.setVisibility(sub == PlayerStore.SUB_FOLDERS && openedFolder != null ? View.VISIBLE : View.GONE);
        // 2026-12-13: the heading names the folder being listed below the top level too.
        folderHeading.setVisibility(sub == PlayerStore.SUB_FOLDERS && (openedFolder != null || !folderPath.isEmpty())
                ? View.VISIBLE : View.GONE);
        folderShift = 0f;
        if (sub == PlayerStore.SUB_PLAYLIST) {
            syncPlaylistHeader();
        } else if (sub == PlayerStore.SUB_FOLDERS) {
            if (openedFolder == null) {
                buildFolderRows();
                folderHeading.setText(folderPath);
                header.set(folderColumns, new String[]{"", s(R.string.player_col_folder), s(R.string.player_col_tracks)},
                        new boolean[]{false, false, false});
            } else {
                folderHeading.setText(openedFolder);
                folderTrackColumns.playlist.setTrackCount(openedFolderItems().size());
                // header.set(folderTrackColumns, new String[]{"#", s(R.string.player_col_filename),
                //         s(R.string.player_col_artist), s(R.string.player_col_dur)},
                //         new boolean[]{false, false, false, false});
                // 2026-12-13: Artist is tappable and sorts the folder's songs.
                header.set(folderTrackColumns, new String[]{"#", s(R.string.player_col_filename),
                        s(R.string.player_col_artist), s(R.string.player_col_dur)},
                        // new boolean[]{false, false, true, false});
                        new boolean[]{false, true, true, false});
                applyFolderSort();
            }
            // header.setSort(-1, false);
            // header.setSort(openedFolder != null && folderSortKey == PlayerQueue.SORT_ARTIST ? 2 : -1, folderSortDesc);
            header.setSort(openedFolder == null ? -1 : folderSortKey == PlayerQueue.SORT_ARTIST ? 2
                    : folderSortKey == SORT_FILENAME ? 1 : -1, folderSortDesc);
            if (library == null) loadFolders(false);
        } else if (sub == PlayerStore.SUB_RADIO) {
            // 2026-12-08: radio mockup header. Old:
            // header.set(COLS_RADIO, new String[]{"", "", up(R.string.player_col_station), up(R.string.player_col_genre),
            //         up(R.string.player_col_location)}, new boolean[]{false, false, false, false, false});
            // Location above genre in each row; the header names the first line only (it fits a phone).
            // 2026-12-13: the header bar is hidden on Radio. Old:
            // header.set(COLS_RADIO, new String[]{"", "", s(R.string.player_col_station),
            //         s(R.string.player_col_location)},
            //         new boolean[]{false, false, false, false});
            // header.setSort(-1, false);
            if (!ps.radioFavoritesOnly && (!radioLoadedOnce || ps.radioQuery.isEmpty())) loadRadio();
        }
        syncHeaderScale();
        rebuildButtons();
        adapter.notifyDataSetChanged();
        syncPlaylistEditorActions();
        updateEmpty();
    }

    private void syncPlaylistHeader() {
        playlistColumns.playlist.setTrackCount(engine.queue().size());
        syncHeaderScale();
        header.set(playlistColumns, new String[]{"#", s(R.string.player_col_title),
                s(R.string.player_col_artist), s(R.string.player_col_dur)},
                new boolean[]{false, true, true, false});
        syncPlaylistSort();
    }

    private void syncPlaylistSort() {
        int col = ps.sortKey == PlayerQueue.SORT_TITLE ? 1
                : ps.sortKey == PlayerQueue.SORT_ARTIST ? 2 : -1;
        header.setSort(col, ps.sortDesc);
    }

    private String up(int id) { return s(id).toUpperCase(Locale.getDefault()); }

    private void rebuildButtons() {
        buttons.removeAllViews();
        toolButtons.clear();
        switch (ps.subTab) {
            case PlayerStore.SUB_PLAYLIST:
                // 2026-12-11: Search is a magnifier icon only, in a narrower button, so it no longer cuts off.
                // if (!expandedListOpen) tool("search", R.string.player_search_music, v -> openPlaylistSearch());
                if (!expandedListOpen) {
                    ProPlayerViews.ToolButton search = tool("search", R.string.player_search_music, v -> openPlaylistSearch());
                    search.setIconOnly(true);
                    ((LinearLayout.LayoutParams) search.getLayoutParams()).weight = 0.7f;
                }
                // 2026-12-08: plain plus as in the mockups. Old: tool("add_circle", R.string.player_add, this::onAdd);
                tool("add", R.string.player_add, this::onAdd);
                tool("remove", R.string.player_remove, this::onRemove);
                tool("save", R.string.player_save, v -> onSave());
                tool("folder_open", R.string.player_load, this::onLoad);
                tool("playlist_add", R.string.player_queue, v -> onQueue());
                break;
            case PlayerStore.SUB_FOLDERS:
                // 2026-12-13: Up one folder replaces Back to folders and shows below the top level. Old:
                // if (openedFolder == null) {
                //     tool("refresh", R.string.player_rescan, v -> loadFolders(true));
                // } else {
                //     tool("folder_open", R.string.player_folders_back, v -> closeOpenFolder());
                //     tool("playlist_add", R.string.player_add_folder, v -> addOpenedFolder());
                // }
                if (openedFolder == null && folderPath.isEmpty()) {
                    tool("refresh", R.string.player_rescan, v -> loadFolders(true));
                } else {
                    tool("arrow_upward", R.string.player_folders_up, v -> closeOpenFolder());
                    if (openedFolder != null) tool("playlist_add", R.string.player_add_folder, v -> addOpenedFolder());
                }
                break;
            case PlayerStore.SUB_RADIO:
                // Old: tool("add_circle", R.string.player_add, v -> editStation(null));
                tool("add", R.string.player_add, v -> editStation(null));
                tool("edit", R.string.player_edit, v -> onEditStation());
                tool("delete", R.string.player_delete, v -> onDeleteStation());
                ProPlayerViews.ToolButton fav = tool("star_fill", R.string.player_favorites, v -> {
                    ps.radioFavoritesOnly = !ps.radioFavoritesOnly;
                    ps.saveSettings();
                    selected = -1;
                    applySub();
                });
                fav.setLit(ps.radioFavoritesOnly);
                tool("refresh", R.string.player_refresh, v -> {
                    if (ps.radioFavoritesOnly) { ps.radioFavoritesOnly = false; ps.saveSettings(); applySub(); }
                    loadRadio();
                });
                break;
            default:
                buttons.setVisibility(View.GONE);
                return;
        }
        buttons.setVisibility(View.VISIBLE);
    }

    private ProPlayerViews.ToolButton tool(String icon, int label, View.OnClickListener l) {
        // 2026-12-11: buttons and stacked button rows touch ("No space. Just stick rows of buttons together.").
        ProPlayerViews.ToolButton b = new ProPlayerViews.ToolButton(ctx, icon, s(label)).flush();
        b.setAccent(accent);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        // int m = ProTheme.dpi(ctx, 3);
        // lp.leftMargin = m;
        // lp.rightMargin = m;
        buttons.addView(b, lp);
        toolButtons.add(b);
        b.setRow(toolButtons);
        return b;
    }

    private void hint(int id) { KokerStatus.show(ctx, s(id)); }

    /** 2026-12-11: sets the playlist text size (12-18 sp); saves it when {@code save}. */
    private void setPlaylistTextSize(float sp, boolean save) {
        float v = Math.round(PlayerStore.clampText(sp) * 2f) / 2f;
        if (save) ps.savePlaylistTextSize(v);
        if (v == playlistTextSp) return;
        playlistTextSp = v;
        // 2026-12-12: the track-number column widens with the text.
        playlistColumns.playlist.setTextScale(v / PlayerStore.PLAYLIST_TEXT_DEFAULT);
        // 2026-12-13: the Folders view shares the playlist text size.
        folderTrackColumns.playlist.setTextScale(v / PlayerStore.PLAYLIST_TEXT_DEFAULT);
        folderColumns.playlist.setTextScale(v / PlayerStore.PLAYLIST_TEXT_DEFAULT);
        // if (header != null) header.invalidate();
        // 2026-12-13: the header shrinks with the text.
        syncHeaderScale();
        // if (ps.subTab == PlayerStore.SUB_PLAYLIST) adapter.notifyDataSetChanged();
        if (ps.subTab == PlayerStore.SUB_PLAYLIST || ps.subTab == PlayerStore.SUB_FOLDERS) {
            if (ps.subTab == PlayerStore.SUB_FOLDERS) setFolderShift(folderShift);
            adapter.notifyDataSetChanged();
        }
    }

    /** 2026-12-13: playlist and Folders headers follow the playlist text size; radio keeps the usual header. */
    private void syncHeaderScale() {
        if (header == null) return;
        // header.setScale(ps.subTab == PlayerStore.SUB_PLAYLIST ? playlistTextSp / PlayerStore.PLAYLIST_TEXT_DEFAULT : 1f);
        boolean scaled = ps.subTab == PlayerStore.SUB_PLAYLIST || ps.subTab == PlayerStore.SUB_FOLDERS;
        header.setScale(scaled ? playlistTextSp / PlayerStore.PLAYLIST_TEXT_DEFAULT : 1f);
        header.invalidate();
    }

    /** 2026-12-11: ⋮ > Playlist text size. */
    void showPlaylistTextSize() {
        final int min = Math.round(PlayerStore.PLAYLIST_TEXT_MIN), max = Math.round(PlayerStore.PLAYLIST_TEXT_MAX);
        String[] names = new String[max - min + 1];
        int checked = -1;
        for (int i = 0; i < names.length; i++) {
            int sp = min + i;
            names[i] = sp == Math.round(PlayerStore.PLAYLIST_TEXT_DEFAULT)
                    ? ctx.getString(R.string.player_text_size_default, sp) : String.valueOf(sp);
            if (Math.round(playlistTextSp) == sp) checked = i;
        }
        new AlertDialog.Builder(c.act)
                .setTitle(R.string.player_text_size)
                .setSingleChoiceItems(names, checked, (dd, which) -> {
                    setPlaylistTextSize(min + which, true);
                    dd.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ---------------------------------------------------------------------------------------------
    // Playlist actions
    // ---------------------------------------------------------------------------------------------

    private void onAdd(View anchor) {
        PopupMenu pm = new PopupMenu(ctx, anchor, Gravity.START);
        pm.getMenu().add(0, 1, 0, R.string.player_add_library);
        pm.getMenu().add(0, 2, 1, R.string.player_add_files);
        pm.setOnMenuItemClickListener(it -> {
            if (it.getItemId() == 1) addLibrary();
            else c.host.pickAudioFiles();
            return true;
        });
        pm.show();
    }

    private void addLibrary() {
        if (!PlayerLibrary.hasPermission(ctx)) {
            askAfterPermission = ASK_ADD_LIBRARY;
            c.host.requestMusicPermission();
            return;
        }
        scanLibrary(() -> {
            if (library == null || library.isEmpty()) { hint(R.string.player_library_empty); return; }
            int n = engine.addTracks(library);
            KokerStatus.show(ctx, ctx.getResources().getQuantityString(R.plurals.player_added, n, n));
            if (ps.subTab != PlayerStore.SUB_PLAYLIST) { subTabs.setSelected(PlayerStore.SUB_PLAYLIST); selectSub(PlayerStore.SUB_PLAYLIST); }
        });
    }

    private void onRemove(View anchor) {
        if (engine.queue().size() == 0) return;
        PopupMenu pm = new PopupMenu(ctx, anchor, Gravity.START);
        if (selected >= 0 && selected < engine.queue().size()) pm.getMenu().add(0, 1, 0, R.string.player_remove_selected);
        pm.getMenu().add(0, 2, 1, R.string.player_clear);
        pm.setOnMenuItemClickListener(it -> {
            if (it.getItemId() == 1) {
                int index = selected;
                if (engine.queue().get(index) == null) return true;
                selected = Math.min(index, engine.queue().size() - 2);
                engine.removeAt(index);
            } else {
                new AlertDialog.Builder(c.act)
                        .setTitle(R.string.player_clear_confirm)
                        .setPositiveButton(R.string.player_clear, (dd, w) -> {
                            selected = -1;
                            engine.clearPlaylist();
                        })
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            }
            return true;
        });
        pm.show();
    }

    private void onSave() {
        if (engine.queue().size() == 0) { hint(R.string.player_nothing_to_save); return; }
        final EditText name = dialogField(s(R.string.player_save_hint), "");
        new AlertDialog.Builder(c.act)
                .setTitle(R.string.player_save_title)
                .setView(pad(name))
                .setPositiveButton(R.string.player_save, (dd, w) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) return;
                    ps.saveNamed(n, engine.queue().items());
                    KokerStatus.show(ctx, ctx.getString(R.string.player_saved, n));
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void onLoad(View anchor) {
        final Map<String, List<PlayerQueue.Track>> all = ps.loadSaved();
        if (all.isEmpty()) { hint(R.string.player_load_none); return; }
        final String[] names = all.keySet().toArray(new String[0]);
        new AlertDialog.Builder(c.act)
                .setTitle(R.string.player_load_title)
                .setItems(names, (dd, which) -> {
                    selected = -1;
                    // engine.setPlaylist(all.get(names[which]), 0, false);
                    // 2026-12-12: opening a playlist picks no track ("should not pre-load the first song").
                    engine.setPlaylist(all.get(names[which]), -1, false);
                    KokerStatus.show(ctx, ctx.getString(R.string.player_loaded, names[which]));
                })
                .setNeutralButton(R.string.player_load_delete, (dd, w) -> {
                    new AlertDialog.Builder(c.act)
                            .setTitle(R.string.player_load_delete)
                            .setItems(names, (d2, which) -> {
                                ps.deleteNamed(names[which]);
                                KokerStatus.show(ctx, ctx.getString(R.string.player_deleted, names[which]));
                            })
                            .setNegativeButton(android.R.string.cancel, null)
                            .show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void onQueue() {
        PlayerQueue q = engine.queue();
        if (selected < 0 || selected >= q.size()) { hint(R.string.player_select_first); return; }
        PlayerQueue.Track t = q.get(selected);
        if (selected == q.currentIndex()) return;
        selected = engine.playNext(selected);
        adapter.notifyDataSetChanged();
        syncPlaylistEditorActions();
        KokerStatus.show(ctx, ctx.getString(R.string.player_queued, t.title));
    }

    // ---------------------------------------------------------------------------------------------
    // Folders
    // ---------------------------------------------------------------------------------------------

    private void openPlaylistSearch() {
        if (playlistSearchDialog != null) return;
        playlistSearchDialog = new PlaylistSearchDialog(c.act, accent, io,
                () -> engine.queue().items(), (track, play) -> {
                    if (engine.queue().indexOfKey(track.key()) < 0)
                        engine.addTracks(java.util.Collections.singletonList(track));
                    int index = engine.queue().indexOfKey(track.key());
                    if (index < 0) return;
                    selected = index;
                    if (play) {
                        externalPlayback = false;
                        preferLocalPlayback = true;
                        engine.playIndex(index);
                    }
                    adapter.notifyDataSetChanged();
                    syncPlaylistEditorActions();
                    list.setSelection(index);
                }, () -> {
                    askAfterPermission = ASK_PLAYLIST_SEARCH;
                    c.host.requestMusicPermission();
                }, () -> playlistSearchDialog = null);
        playlistSearchDialog.show();
        if (PlayerLibrary.hasPermission(ctx)) refreshPlaylistSearchLibrary();
    }

    private void refreshPlaylistSearchLibrary() {
        scanLibrary(() -> {
            if (playlistSearchDialog != null) playlistSearchDialog.setLibrary(library);
        });
    }

    private void loadFolders(boolean rescan) {
        if (!PlayerLibrary.hasPermission(ctx)) {
            if (rescan) {
                askAfterPermission = ASK_FOLDERS;
                c.host.requestMusicPermission();
            }
            updateEmpty();
            return;
        }
        if (rescan) library = null;
        scanLibrary(() -> {
            if (rescan && library != null) {
                KokerStatus.show(ctx, ctx.getResources().getQuantityString(R.plurals.player_scan_done,
                        library.size(), library.size()));
            }
        });
    }

    private void scanLibrary(Runnable then) {
        if (library != null) { if (then != null) then.run(); return; }
        if (then != null) libraryScanCallbacks.add(then);
        if (scanning) return;
        scanning = true;
        updateEmpty();
        io.execute(() -> {
            List<PlayerQueue.Track> all = PlayerLibrary.scan(ctx);
            Map<String, List<PlayerQueue.Track>> byF = PlayerLibrary.byFolder(all);
            main.post(() -> {
                scanning = false;
                library = all;
                folders = new ArrayList<>(byF.entrySet());
                if (openedFolder != null) folderTrackColumns.playlist.setTrackCount(openedFolderItems().size());
                // 2026-12-13: a rescan can remove the folder being listed; then show the top level.
                if (!folderPath.isEmpty() && openedFolder == null && !folderExists(folderPath)) folderPath = "";
                if (ps.subTab == PlayerStore.SUB_FOLDERS) applySub();
                adapter.notifyDataSetChanged();
                updateEmpty();
                List<Runnable> callbacks = new ArrayList<>(libraryScanCallbacks);
                libraryScanCallbacks.clear();
                for (Runnable callback : callbacks) callback.run();
            });
        });
    }

    // private void openFolder(int position) {
    //     if (position < 0 || position >= folders.size()) return;
    //     openedFolder = folders.get(position).getKey();
    //     selected = -1;
    //     applySub();
    //     list.setSelection(0);
    // }
    //
    // boolean closeOpenFolder() {
    //     if (ps.subTab != PlayerStore.SUB_FOLDERS || openedFolder == null) return false;
    //     openedFolder = null;
    //     selected = -1;
    //     applySub();
    //     list.setSelection(0);
    //     return true;
    // }

    /**
     * 2026-12-13: a folder with subfolders opens one level down; a folder with only songs, or the
     * "Songs in this folder" row, opens its song table.
     */
    private void openFolder(int position) {
        if (position < 0 || position >= folderRows.size()) return;
        FolderRow row = folderRows.get(position);
        if (!row.here && hasSubfolders(row.key)) folderPath = row.key;
        else openedFolder = row.key;
        selected = -1;
        applySub();
        list.setSelection(0);
    }

    /** 2026-12-13: Up one folder (button and Back): song table to its folder list, then one level up. */
    boolean closeOpenFolder() {
        if (ps.subTab != PlayerStore.SUB_FOLDERS) return false;
        if (ps.bigView) return false;  // 2026-12-15: only while the folder list is on screen
        String from;
        if (openedFolder != null) {
            // A song table always opens from the list it goes back to.
            from = openedFolder;
            openedFolder = null;
        } else if (!folderPath.isEmpty()) {
            from = folderPath;
            folderPath = parentFolder(folderPath);
        } else return false;
        selected = -1;
        applySub();
        // Keep the folder just left in view.
        for (int i = 0; i < folderRows.size(); i++) {
            if (!folderRows.get(i).here && folderRows.get(i).key.equalsIgnoreCase(from)) { list.setSelection(i); return true; }
        }
        list.setSelection(0);
        return true;
    }

    /** 2026-12-13: "Music/Suno/Album" to "Music/Suno"; a top-level folder to "". */
    private static String parentFolder(String key) {
        int slash = key.lastIndexOf('/');
        return slash < 0 ? "" : key.substring(0, slash);
    }

    private static boolean isInside(String key, String parent) {
        return parent.isEmpty() || key.length() > parent.length() && key.charAt(parent.length()) == '/'
                && key.regionMatches(true, 0, parent, 0, parent.length());
    }

    private boolean hasSubfolders(String key) {
        for (Map.Entry<String, List<PlayerQueue.Track>> f : folders)
            if (!f.getKey().equalsIgnoreCase(key) && isInside(f.getKey(), key)) return true;
        return false;
    }

    private boolean folderExists(String key) {
        for (Map.Entry<String, List<PlayerQueue.Track>> f : folders)
            if (f.getKey().equalsIgnoreCase(key) || isInside(f.getKey(), key)) return true;
        return false;
    }

    /** 2026-12-13: the subfolders of {@link #folderPath}, A to Z, with song counts that include their subfolders. */
    private void buildFolderRows() {
        folderRows.clear();
        java.util.TreeMap<String, String> names = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        java.util.TreeMap<String, Integer> counts = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        int here = 0;
        String hereKey = folderPath;
        int start = folderPath.isEmpty() ? 0 : folderPath.length() + 1;
        for (Map.Entry<String, List<PlayerQueue.Track>> f : folders) {
            String key = f.getKey();
            int n = f.getValue().size();
            if (!folderPath.isEmpty() && key.equalsIgnoreCase(folderPath)) { here += n; hereKey = key; continue; }
            if (!isInside(key, folderPath)) continue;
            int slash = key.indexOf('/', start);
            String child = slash < 0 ? key.substring(start) : key.substring(start, slash);
            String childKey = slash < 0 ? key : key.substring(0, slash);
            if (!names.containsKey(child)) names.put(child, childKey);
            Integer old = counts.get(child);
            counts.put(child, (old == null ? 0 : old) + n);
        }
        if (here > 0) folderRows.add(new FolderRow("", hereKey, here, true));
        for (Map.Entry<String, String> e : names.entrySet())
            folderRows.add(new FolderRow(e.getKey(), e.getValue(), counts.get(e.getKey()), false));
    }

    /** 2026-12-13: widest overflow (px) of a name in the Folders view's name column; 0 when all fit. */
    private float maxFolderShift() {
        if (ps.subTab != PlayerStore.SUB_FOLDERS || list == null || list.getWidth() <= 0) return 0f;
        ProPlayerViews.Columns cols = openedFolder == null ? folderColumns : folderTrackColumns;
        float[][] l = cols.layout(list.getWidth(), cols.padding(d), d);
        float avail = l[1][1] - 8 * d;
        android.text.TextPaint p = new android.text.TextPaint(
                ProTheme.textPaint(ctx, playlistTextSp, ProTheme.TEXT, ProTheme.FACE_MEDIUM, 0f));
        p.setFakeBoldText(true);
        p.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
                playlistTextSp, ctx.getResources().getDisplayMetrics()));
        float max = 0f;
        if (openedFolder == null) {
            for (FolderRow r : folderRows)
                max = Math.max(max, p.measureText(r.here ? s(R.string.player_folder_songs_here) : r.name) - avail);
        } else {
            for (PlayerQueue.Track t : openedFolderItems()) max = Math.max(max, p.measureText(fileLabel(t)) - avail);
        }
        return Math.max(0f, max);
    }

    private void setFolderShift(float px) {
        float v = Math.max(0f, Math.min(px, maxFolderShift()));
        if (v == folderShift) return;
        folderShift = v;
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            if (child instanceof ProPlayerViews.TableRow) {
                ((ProPlayerViews.TableRow) child).titleShift = v;
                child.invalidate();
            }
        }
    }

    private List<PlayerQueue.Track> openedFolderItems() {
        for (Map.Entry<String, List<PlayerQueue.Track>> folder : folders)
            if (folder.getKey().equals(openedFolder)) return folder.getValue();
        return java.util.Collections.emptyList();
    }

    private String fileLabel(PlayerQueue.Track track) {
        return track.fileName.isEmpty() ? track.title : track.fileName;
    }

    private void openFolderTrack(PlayerQueue.Track track) {
        // 2026-12-13: a tap plays the song, no pop-up ("Folders view has a stupid pop-up to ask if you
        // want to play the song instead of just playing the song"). The old pop-up stays below as openFolderTrackOld.
        // useFolderTrack(track, true);
        // 2026-12-13: plays through the open folder in the order shown, leaving the playlist alone
        // (owner: "I ended up with a random track instead if the next one in the list in folder view." /
        // "It just jumped to another folder for no reason"). useFolderTrack added it to the playlist,
        // so Next followed the playlist instead.
        List<PlayerQueue.Track> tracks = openedFolderItems();
        int index = tracks.indexOf(track);
        if (index < 0) { useFolderTrack(track, true); return; }
        externalPlayback = false;
        preferLocalPlayback = true;
        engine.playFolder(tracks, index);
    }

    @SuppressWarnings("unused")
    private void openFolderTrackOld(PlayerQueue.Track track) {
        AlertDialog.Builder actions = new AlertDialog.Builder(c.act)
                .setTitle(fileLabel(track))
                .setMessage(track.artist.isEmpty() ? track.title : track.title + " · " + track.artist)
                .setPositiveButton(R.string.player_play, (d, w) -> useFolderTrack(track, true))
                .setNegativeButton(android.R.string.cancel, null);
        if (engine.queue().indexOfKey(track.key()) < 0)
            actions.setNeutralButton(R.string.player_search_add, (d, w) -> useFolderTrack(track, false));
        actions.show();
    }

    private void useFolderTrack(PlayerQueue.Track track, boolean play) {
        if (engine.queue().indexOfKey(track.key()) < 0)
            engine.addTracks(java.util.Collections.singletonList(track));
        int index = engine.queue().indexOfKey(track.key());
        if (play && index >= 0) {
            externalPlayback = false;
            preferLocalPlayback = true;
            engine.playIndex(index);
        }
    }

    private void addOpenedFolder() {
        List<PlayerQueue.Track> tracks = openedFolderItems();
        if (tracks.isEmpty()) return;
        int n = engine.addTracks(new ArrayList<>(tracks));
        KokerStatus.show(ctx, ctx.getResources().getQuantityString(R.plurals.player_added, n, n));
    }

    // ---------------------------------------------------------------------------------------------
    // Radio
    // ---------------------------------------------------------------------------------------------

    private List<PlayerQueue.Track> radioRows() {
        return ps.radioFavoritesOnly ? saved : (ps.radioQuery.isEmpty() ? popularBrowse : directory);
    }

    private boolean isSaved(PlayerQueue.Track t) {
        for (PlayerQueue.Track s : saved) if (s.key().equals(t.key())) return true;
        return false;
    }

    private void toggleFavorite(PlayerQueue.Track t) {
        for (int i = 0; i < saved.size(); i++) {
            if (saved.get(i).key().equals(t.key())) {
                saved.remove(i);
                ps.saveStations(saved);
                if (ps.radioFavoritesOnly) selected = -1;
                adapter.notifyDataSetChanged();
                updateEmpty();
                return;
            }
        }
        saved.add(t.copy());
        ps.saveStations(saved);
        KokerStatus.show(ctx, ctx.getString(R.string.player_fav_added, t.title));
        adapter.notifyDataSetChanged();
    }

    // 2026-12-13: Starter Dial label removed. Old:
    // private void syncRadioStarterLabel() {
    //     radioStarterLabel.setVisibility(ps.subTab == PlayerStore.SUB_RADIO && !ps.radioFavoritesOnly
    //             && ps.radioQuery.isEmpty() ? View.VISIBLE : View.GONE);
    // }

    private void showPopular(List<PlayerQueue.Track> rows) {
        List<PlayerQueue.Track> merged = new ArrayList<>(starterStations);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (PlayerQueue.Track t : starterStations) seen.add(t.uri);
        for (PlayerQueue.Track t : rows) if (seen.add(t.uri)) merged.add(t);
        popularBrowse = merged;
        if (ps.subTab == PlayerStore.SUB_RADIO && !ps.radioFavoritesOnly && ps.radioQuery.isEmpty()) {
            selected = -1;
            adapter.notifyDataSetChanged();
            updateEmpty();
        }
    }

    private void loadPopular() {
        long now = System.currentTimeMillis();
        if (popularLoading || (popularAttemptAt > 0 && now - popularAttemptAt < 10 * 60_000L)) return;
        popularLoading = true;
        popularAttemptAt = now;
        io.execute(() -> {
            List<PlayerQueue.Track> cached = RadioDirectory.cachedPopular(ctx);
            if (!cached.isEmpty()) main.post(() -> showPopular(cached));
            List<PlayerQueue.Track> fresh = RadioDirectory.refreshPopular(ctx, cached);
            main.post(() -> {
                popularLoading = false;
                if (fresh != cached) showPopular(fresh);
            });
            RadioDirectory.prefetchPopular(ctx, fresh);
        });
    }

    private void loadRadio() {
        if (radioLoading && ps.radioQuery.equals(radioPendingQuery)) return;
        int request = ++radioRequest;
        // syncRadioStarterLabel();
        if (ps.radioQuery.isEmpty()) {
            radioLoading = false;
            radioError = null;
            selected = -1;
            adapter.notifyDataSetChanged();
            updateEmpty();
            loadPopular();
            return;
        }
        radioLoading = true;
        radioError = null;
        directory = new ArrayList<>();
        updateEmpty();
        final String q = ps.radioQuery;
        radioPendingQuery = q;
        io.execute(() -> {
            List<PlayerQueue.Track> res = null;
            String err = null;
            try {
                res = RadioDirectory.search(ctx, q, 120);
            } catch (Exception e) {
                err = s(R.string.player_radio_error);
            }
            final List<PlayerQueue.Track> fr = res;
            final String fe = err;
            main.post(() -> {
                if (request != radioRequest) return;
                radioLoading = false;
                radioLoadedOnce = true;
                radioError = fe;
                if (fr != null) directory = fr;
                if (ps.subTab == PlayerStore.SUB_RADIO) selected = -1;
                adapter.notifyDataSetChanged();
                updateEmpty();
            });
        });
    }

    private PlayerQueue.Track selectedStation() {
        List<PlayerQueue.Track> st = radioRows();
        return selected >= 0 && selected < st.size() ? st.get(selected) : null;
    }

    private void onEditStation() {
        PlayerQueue.Track t = selectedStation();
        if (t == null) { hint(R.string.player_select_station); return; }
        editStation(t);
    }

    private void onDeleteStation() {
        PlayerQueue.Track t = selectedStation();
        if (t == null) { hint(R.string.player_select_station); return; }
        if (!isSaved(t)) { hint(R.string.player_delete_only_saved); return; }
        new AlertDialog.Builder(c.act)
                .setTitle(ctx.getString(R.string.player_delete_station, t.title))
                .setPositiveButton(R.string.player_delete, (dd, w) -> {
                    for (int i = 0; i < saved.size(); i++) {
                        if (saved.get(i).key().equals(t.key())) { saved.remove(i); break; }
                    }
                    ps.saveStations(saved);
                    selected = -1;
                    adapter.notifyDataSetChanged();
                    updateEmpty();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** Add (t == null) or edit a station. Edited or added stations are kept in favorites. */
    private void editStation(final PlayerQueue.Track t) {
        LinearLayout box = new LinearLayout(c.act);
        box.setOrientation(LinearLayout.VERTICAL);
        final EditText name = dialogField(s(R.string.player_station_name), t == null ? "" : t.title);
        final EditText url = dialogField(s(R.string.player_station_url), t == null ? "" : t.uri);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        final EditText genre = dialogField(s(R.string.player_station_genre), t == null ? "" : t.genre);
        box.addView(name);
        box.addView(url);
        box.addView(genre);
        // A directory station's stream address comes from the directory; only hand-added ones edit it.
        if (t != null && !t.stationUuid.isEmpty()) url.setEnabled(false);
        new AlertDialog.Builder(c.act)
                .setTitle(t == null ? R.string.player_station_add_title : R.string.player_station_edit_title)
                .setView(pad(box))
                .setPositiveButton(R.string.player_save, (dd, w) -> {
                    String n = name.getText().toString().trim();
                    String u = url.getText().toString().trim();
                    String g = genre.getText().toString().trim();
                    String lu = u.toLowerCase(Locale.ROOT);
                    if (n.isEmpty() || !(lu.startsWith("http://") || lu.startsWith("https://")) || Uri.parse(u).getHost() == null) {
                        hint(R.string.player_station_bad);
                        return;
                    }
                    PlayerQueue.Track nt = t == null ? new PlayerQueue.Track() : t.copy();
                    nt.radio = true;
                    nt.title = n;
                    if (t == null || t.stationUuid.isEmpty()) nt.uri = u;
                    nt.genre = g;
                    nt.artist = g;
                    int at = -1;
                    if (t != null) {
                        for (int i = 0; i < saved.size(); i++) if (saved.get(i).key().equals(t.key())) { at = i; break; }
                    }
                    if (at >= 0) saved.set(at, nt); else saved.add(nt);
                    ps.saveStations(saved);
                    if (t == null) {
                        ps.radioFavoritesOnly = true;
                        ps.saveSettings();
                        applySub();
                    }
                    adapter.notifyDataSetChanged();
                    updateEmpty();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private EditText dialogField(String hint, String value) {
        EditText e = new EditText(c.act);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setText(value);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        return e;
    }

    private View pad(View v) {
        FrameLayout f = new FrameLayout(c.act);
        int p = ProTheme.dpi(ctx, 20);
        f.setPadding(p, ProTheme.dpi(ctx, 8), p, 0);
        f.addView(v);
        return f;
    }

    // ---------------------------------------------------------------------------------------------
    // Empty states
    // ---------------------------------------------------------------------------------------------

    private void updateEmpty() {
        String msg = null;
        switch (ps.subTab) {
            case PlayerStore.SUB_PLAYLIST:
                if (engine.queue().size() == 0) msg = s(R.string.player_empty_playlist);
                break;
            case PlayerStore.SUB_FOLDERS:
                if (!PlayerLibrary.hasPermission(ctx)) msg = s(R.string.player_no_permission);
                else if (scanning) msg = s(R.string.player_scanning);
                else if (openedFolder != null && openedFolderItems().isEmpty()) msg = s(R.string.player_library_empty);
                else if (folders.isEmpty()) msg = s(R.string.player_empty_folders);
                // 2026-12-13: a folder listed below the top level with nothing left in it.
                else if (openedFolder == null && folderRows.isEmpty()) msg = s(R.string.player_library_empty);
                break;
            case PlayerStore.SUB_RADIO:
                if (ps.radioFavoritesOnly) { if (saved.isEmpty()) msg = s(R.string.player_fav_empty); }
                else if (ps.radioQuery.isEmpty()) break;
                else if (radioLoading) msg = s(R.string.player_radio_loading);
                else if (radioError != null && directory.isEmpty()) msg = radioError;
                else if (directory.isEmpty()) msg = s(R.string.player_radio_empty);
                break;
            default:
        }
        empty.setText(msg == null ? "" : msg);
        empty.setVisibility(msg == null ? View.GONE : View.VISIBLE);
        list.setVisibility(msg == null ? View.VISIBLE : View.INVISIBLE);
    }

    // =============================================================================================
    // Settings sub-tab
    // =============================================================================================

    /** 2026-12-14: Android's notification access screen, where this app is allowed to see other players. */
    private void openMediaAccessSettings() {
        try {
            c.act.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (RuntimeException e) {
            KokerLog.w("Player", "Notification access settings unavailable", e);
        }
    }

    private String appLabel(String pkg) {
        try {
            android.content.pm.PackageManager pm = ctx.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Throwable t) {
            return pkg;
        }
    }

    private View buildSettingsBox() {
        // 2026-12-14: clips its own window (see ProWidgets.ClipScrollView). Old: ScrollView sv = new ScrollView(ctx);
        ScrollView sv = new ProWidgets.ClipScrollView(ctx);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        setPanel = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 14, accent, 3);
        col.setBackground(setPanel);
        int p = ProTheme.dpi(ctx, 14);
        col.setPadding(p, ProTheme.dpi(ctx, 8), p, p);
        col.addView(new ProWidgets.SectionTitle(ctx, up(R.string.player_sub_settings), null, 12f, true), ProPages.fullWidth(ctx, 0));
        setAccent = ProWidgets.metalButton(ctx, null, s(R.string.pro_menu_accent), accent, 14f, 12);
        // 2026-12-13: wheel drawn in code (metal bezel, rainbow ring, accent center). Old:
        // setAccent.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_accent_wheel, 0, 0, 0);
        // setAccent.setCompoundDrawablePadding(ProTheme.dpi(ctx, 10));
        ProWidgets.addAccentWheel(setAccent, accent);
        setAccent.setMinHeight(ProTheme.dpi(ctx, 44));
        setAccent.setOnClickListener(v -> c.showAccentPicker());
        col.addView(setAccent, ProPages.fullWidth(ctx, 6));
        setResume = switchRow(col, R.string.player_set_resume, (v, on) -> { ps.resume = on; ps.saveSettings(); });
        setUnplug = switchRow(col, R.string.player_set_unplug, (v, on) -> { ps.pauseOnUnplug = on; ps.saveSettings(); });
        setOnlineCover = switchRow(col, R.string.player_online_cover, (v, on) -> engine.setOnlineCoverArt(on));
        // 2026-12-11: online cover lookup left off. No cover source found whose terms allow a paid app
        // (Cover Art Archive images belong to the labels; Deezer's API terms are non-commercial only).
        // 2026-12-12: switch shown again (owner: "use MusicBrainz for $0 up until we actually make money"). Old:
        // ((View) setOnlineCover.getParent()).setVisibility(View.GONE);
        TextView coverNotice = ProPages.label(ctx, s(R.string.player_online_cover_notice), 12f, ProTheme.TEXT_DIM, 0f);
        coverNotice.setSingleLine(false);
        col.addView(coverNotice, ProPages.fullWidth(ctx, 8));
        coverStatusView = ProPages.label(ctx, "", 12f, ProTheme.TEXT, 0f);
        coverStatusView.setSingleLine(false);
        coverStatusView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        col.addView(coverStatusView, ProPages.fullWidth(ctx, 6));
        coverRetry = ProWidgets.metalButton(ctx, "refresh", s(R.string.cover_retry), accent, 12f, 8);
        coverRetry.setOnClickListener(v -> engine.refreshCover());
        col.addView(coverRetry, ProPages.fullWidth(ctx, 6));
        syncCoverStatus();
        setRescan = ProWidgets.metalButton(ctx, "refresh", s(R.string.player_set_rescan), accent, 11.5f, 12);
        setRescan.setOnClickListener(v -> loadFolders(true));
        col.addView(setRescan, ProPages.fullWidth(ctx, 12));
        TextView credit = ProPages.label(ctx, s(R.string.player_radio_credit), 11.5f, ProTheme.TEXT_MUTED, 0.02f);
        credit.setSingleLine(false);
        credit.setTypeface(ProTheme.FACE);
        col.addView(credit, ProPages.fullWidth(ctx, 12));
        sv.addView(col);
        return sv;
    }

    private SteelSwitchView switchRow(LinearLayout col, int label, SteelSwitchView.Listener l) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = ProPages.label(ctx, s(label), 14f, ProTheme.TEXT, 0.02f);
        t.setSingleLine(false);
        t.setTypeface(ProTheme.FACE);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        SteelSwitchView sw = new SteelSwitchView(ctx);
        sw.setContentDescription(s(label));
        sw.setListener(l);
        row.addView(sw, new LinearLayout.LayoutParams(ProTheme.dpi(ctx, 62), ProTheme.dpi(ctx, 32)));
        col.addView(row, ProPages.fullWidth(ctx, 10));
        return sw;
    }

    // =============================================================================================
    // Sync
    // =============================================================================================

    // =============================================================================================
    // The expanded cover uses the full player width above the anchored analyzer.
    // =============================================================================================
    private static final int COVER_NONE = 0, COVER_MUSIC = 1;
    private ImageView coverView;
    private int coverShown = COVER_NONE;

    private void buildCoverView() {
        coverView = new ImageView(ctx);
        coverView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        coverView.setVisibility(View.INVISIBLE);
        coverView.setOnClickListener(v -> hideCoverView());
        coverView.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            if (coverShown != COVER_NONE && width > 0 && width != oldRight - oldLeft) {
                resampleCover(coverShown, width);
            }
        });
        big.artSlot.addView(coverView, new FrameLayout.LayoutParams(
                0, 0, Gravity.CENTER));
    }

    private android.graphics.Bitmap coverBitmap(int which) {
        if (which == COVER_MUSIC) return big.art.bitmap();
        return null;
    }

    private android.graphics.drawable.Drawable coverFor(int which) {
        android.graphics.Bitmap b = coverBitmap(which);
        return b == null ? null : new android.graphics.drawable.BitmapDrawable(ctx.getResources(), b);
    }

    private void showCoverView(int which) {
        android.graphics.drawable.Drawable d = coverFor(which);
        if (which != COVER_MUSIC || d == null || coverView.getWidth() <= 0) {
            hideCoverView();
            return;
        }
        coverShown = which;
        big.art.setVisibility(View.INVISIBLE);
        coverView.setImageDrawable(d);
        coverView.setVisibility(View.VISIBLE);
        setExpandedArtworkLayout(true);
        c.setExpandedCoverHeader(true);
        resampleCover(which, coverView.getWidth());
    }

    private void setExpandedArtworkLayout(boolean expanded) {
        // Transfer the page's horizontal padding to the analyzer, leaving its real position
        // and width unchanged. Only the artwork receives the reclaimed space.
        int side = ProTheme.dpi(ctx, 12);
        int top = ProTheme.dpi(ctx, 6);
        LinearLayout.LayoutParams analyzer = (LinearLayout.LayoutParams) big.specBox.getLayoutParams();
        analyzer.leftMargin = expanded ? side : 0;
        analyzer.rightMargin = expanded ? side : 0;
        big.specBox.setLayoutParams(analyzer);
        bigCol.setPadding(expanded ? 0 : side, expanded ? 0 : top,
                expanded ? 0 : side, bigCol.getPaddingBottom());
        bigCol.invalidate();
    }

    /** 2026-12-15: the cover the full-size view shows, before resampling. */
    private android.graphics.Bitmap coverSource;
    private int coverResampleGen;

    /**
     * 2026-12-15: a small cover is redrawn at the panel's width with Lanczos resampling, so it stays
     * clean when blown up ("option to resample and blow up clean"). Shown as soon as it is ready.
     */
    private void resampleCover(int which, int w) {
        final android.graphics.Bitmap src = coverBitmap(which);
        coverSource = src;
        final int gen = ++coverResampleGen;
        if (src == null || src.getWidth() <= 0 || src.getHeight() <= 0) return;
        int longest = Math.max(src.getWidth(), src.getHeight());
        if (longest >= w) return;
        float scale = (float) w / longest;
        final int tw = Math.max(1, Math.round(src.getWidth() * scale));
        final int th = Math.max(1, Math.round(src.getHeight() * scale));
        io.execute(() -> {
            android.graphics.Bitmap big2;
            try { big2 = CoverResample.lanczos(src, tw, th); } catch (Throwable t) { big2 = null; }
            final android.graphics.Bitmap done = big2;
            main.post(() -> {
                if (done == null || gen != coverResampleGen || coverShown != which || coverSource != src) return;
                coverView.setImageDrawable(new android.graphics.drawable.BitmapDrawable(ctx.getResources(), done));
            });
        });
    }

    boolean closeExpandedCover() {
        if (coverShown == COVER_NONE) return false;
        hideCoverView();
        return true;
    }

    private void hideCoverView() {
        if (coverView == null || coverShown == COVER_NONE) return;
        coverShown = COVER_NONE;
        setExpandedArtworkLayout(false);
        c.setExpandedCoverHeader(false);
        big.art.setVisibility(View.VISIBLE);
        coverSource = null;  // 2026-12-15
        coverView.setVisibility(View.INVISIBLE);
        coverView.setImageDrawable(null);
    }

    /** Keep the shown cover current when the track or episode changes. */
    private void refreshCoverView() {
        if (coverShown == COVER_NONE) return;
        // if (coverView.getDrawable() instanceof android.graphics.drawable.BitmapDrawable
        //         && ((android.graphics.drawable.BitmapDrawable) coverView.getDrawable()).getBitmap() == coverBitmap(coverShown)) return;
        if (coverSource != null && coverSource == coverBitmap(coverShown)) return;  // 2026-12-15: the resampled copy stays
        android.graphics.drawable.Drawable d = coverFor(coverShown);
        if (d == null) { hideCoverView(); return; }
        coverView.setImageDrawable(d);
        resampleCover(coverShown, coverView.getWidth());
    }

    /**
     * 2026-12-14: the mode buttons sit right under the player controls in both views: the list view
     * (their old place) and Now Playing (under its pinned controls), so Now Playing can always be left.
     */
    private void placeModeButtons() {
        // ViewGroup want = ps.bigView ? bigBottom : listMode;
        ViewGroup want = bigBottom;  // 2026-12-15: always under the controls on the Now Playing screen
        if (subTabs.getParent() == want) return;
        if (subTabs.getParent() != null) ((ViewGroup) subTabs.getParent()).removeView(subTabs);
        if (want == listMode) listMode.addView(subTabs, Math.min(subTabsListIndex, listMode.getChildCount()),
                ProPages.fullWidth(ctx, 0));
        else bigBottom.addView(subTabs, ProPages.fullWidth(ctx, 0));
    }

    /**
     * 2026-12-15: tapping Player opens Now Playing, never the selector (owner: "When player is selected it has
     * to start with the player UI, not the selection of tracks or episodes.").
     */
    void showNowPlaying() {
        if (!ps.bigView) { ps.bigView = true; ps.saveSettings(); }
        hideCoverView();
        pager.setScreen(0, false);
        placeModeButtons();
        syncNow();
    }

    private void applyMode() {
        hideCoverView();  // 2026-12-12
        // listMode.setVisibility(ps.bigView ? View.GONE : View.VISIBLE);
        // bigMode.setVisibility(ps.bigView ? View.VISIBLE : View.GONE);
        // 2026-12-15: both screens stay on one page; this slides to the one asked for.
        pager.setScreen(ps.bigView ? 0 : 1, pager.getHeight() > 0 && root.isShown());
        placeModeButtons();  // 2026-12-14
        if (ps.bigView) hideKeyboard();
        syncNow();
    }

    /** Store or accent changed (called with every app refresh). */
    void sync(EqStore.Settings s, int accent, boolean active, String permHint) {
        this.accent = accent;
        podcasts.syncAccent(accent);
        ProWidgets.tintButton(smallPlaybackSource, accent, 0.4f);
        ProWidgets.tintButton(bigPlaybackSource, accent, 0.4f);
        ProPages.tintFrame(listMode, accent);
        ProPages.tintFrame(bigCol, accent);
        subTabs.setAccent(accent);
        ProWidgets.tintButton(expandedListToggle, accent, 0.4f);
        playlistPlay.setAccent(accent);
        // for (ProPlayerViews.IconButton b : new ProPlayerViews.IconButton[]{
        //         playlistSearchButton, compactPrev, compactPlay, compactStop, compactNext, compactNow}) b.setAccent(accent);
        // for (ProPlayerViews.IconButton b : new ProPlayerViews.IconButton[]{
        //         compactPrev, compactPlay, compactStop, compactNext, compactNow}) b.setAccent(accent);
        for (ProPlayerViews.IconButton b : new ProPlayerViews.IconButton[]{
                compactPrev, compactPause, compactPlay, compactNext, compactStop, compactNow}) b.setAccent(accent);
        playlistSearchButton.setAccent(accent);
        playlistDone.setAccent(accent);
        playlistMoveUp.setAccent(accent);
        playlistMoveDown.setAccent(accent);
        header.setAccent(accent);
        if (scrollBar != null) scrollBar.setAccent(accent);
        if (tableBox.getBackground() instanceof MetalPanelDrawable) ((MetalPanelDrawable) tableBox.getBackground()).setAccent(accent);
        if (radioSearch.getBackground() instanceof MetalPanelDrawable) ((MetalPanelDrawable) radioSearch.getBackground()).setAccent(accent);
        boolean compactTools = expandedListOpen
                && ctx.getResources().getConfiguration().screenHeightDp < 500;
        for (ProPlayerViews.ToolButton b : toolButtons) {
            b.setAccent(accent);
            b.setCompact(compactTools);
        }
        for (NowViews n : new NowViews[]{small, big}) {
            // Theme updates apply even when Now Playing follows an external session.
            n.seek.setAccent(accent);
            n.volume.setAccent(accent);
            n.spectrum.setAccent(accent);
            n.spectrum.setActive(active);
            n.spectrum.setHint(permHint);
        }
        setPanel.setAccent(accent);
        webDeck.setAccent(accent);
        setResume.setAccent(accent);
        setUnplug.setAccent(accent);
        setOnlineCover.setAccent(accent);
        if (setResume.isChecked() != ps.resume) setResume.setChecked(ps.resume, false);
        if (setUnplug.isChecked() != ps.pauseOnUnplug) setUnplug.setChecked(ps.pauseOnUnplug, false);
        if (setOnlineCover.isChecked() != ps.onlineCoverArt) setOnlineCover.setChecked(ps.onlineCoverArt, false);
        ProWidgets.tintButton(setRescan, accent, 0f);
        ProWidgets.tintButton(setAccent, accent, 0.4f);
        ProWidgets.tintAccentWheel(setAccent, accent);
        syncNow();
        adapter.notifyDataSetChanged();
    }

    private void syncCoverStatus() {
        if (coverStatusView == null || coverRetry == null) return;
        int status = engine.coverStatus();
        if (status != 0) {
            CharSequence label = s(status);
            if (!android.text.TextUtils.equals(label, coverStatusView.getText()))
                coverStatusView.setText(label);
        }
        coverRetry.setVisibility(status == R.string.cover_service_error ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onPlayerChanged() {
        syncCoverStatus();
        syncNow();
        adapter.notifyDataSetChanged();
        updateEmpty();
        syncPlaylistEditorActions();
        if (ps.subTab == PlayerStore.SUB_PLAYLIST) {
            playlistColumns.playlist.setTrackCount(engine.queue().size());
            syncPlaylistSort();
        }
        main.removeCallbacks(ticker);
        if (visible) main.post(ticker);
    }

    private TextView radioLabel(float size, int color, int gravity) {
        TextView label = ProPages.label(ctx, "", size, color, 0f);
        label.setTypeface(ProTheme.FACE);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setGravity(gravity);
        return label;
    }

    private void setRadioAnalyzer(NowViews n, PlayerQueue.Track t, int state) {
        if (n.radioOverlay == null) return;
        boolean radio = t != null && t.radio;
        n.standardMetadata.setVisibility(radio ? View.INVISIBLE : View.VISIBLE);
        n.radioOverlay.setVisibility(radio ? View.VISIBLE : View.GONE);
        if (!radio) return;
        RadioNowPlaying now = engine.radioMetadata();
        String dial = RadioNowPlaying.channel(t.title);
        n.radioChannel.setText(dial);
        n.radioStation.setText(!dial.isEmpty() && t.title.endsWith(" " + dial)
                ? t.title.substring(0, t.title.length() - dial.length() - 1).trim() : t.title);
        String artist = now == null ? "" : now.artist;
        String title = now == null ? "" : now.title;
        if (!artist.isEmpty()) {
            n.radioArtist.setText(artist);
            n.radioTitle.setText(title);
        } else {
            n.radioArtist.setText(title.isEmpty() ? t.title : title);
            n.radioTitle.setText(state == PlayerEngine.ERROR ? engine.error()
                    : state == PlayerEngine.PREPARING ? s(R.string.player_connecting) : "");
        }
    }

    private void syncNow() {
        if (small == null) return;
        if (engine.consumeExternalHandoff()) preferLocalPlayback = false;
        int st = engine.state();
        // MediaController external = externalPlayback || (!preferLocalPlayback
        //         && st != PlayerEngine.PLAYING && st != PlayerEngine.PREPARING)
        //         ? KokerMediaListenerService.getActiveController(ctx, true) : null;
        // if (!externalPlayback && external != null) {
        // 2026-12-12: automatic source. The built-in player wins while it plays; otherwise another
        // app that is playing is shown and controlled, and stays shown while it is only paused.
        boolean localActive = st == PlayerEngine.PLAYING || st == PlayerEngine.PREPARING;
        // MediaController external = localActive ? null : KokerMediaListenerService.getActiveController(ctx, true);
        // 2026-12-13: Web mode shows another app even while the built-in player plays, and takes it in
        // any state it reports (playing, paused, stopped or none).
        boolean web = ps.subTab == PlayerStore.SUB_WEB;
        MediaController external = web ? KokerMediaListenerService.getExternalController(ctx)
                : localActive ? null : KokerMediaListenerService.getActiveController(ctx, true);
        if (web) {
            webDeck.setPlaybackSource(external == null ? null : appLabel(external.getPackageName()),
                    KokerMediaListenerService.hasMediaAccess(ctx));
        }
        if (external != null && !web) {
            int externalState = PlaybackState.STATE_NONE;
            try {
                PlaybackState state = external.getPlaybackState();
                if (state != null) externalState = state.getState();
            } catch (RuntimeException e) {
                KokerLog.w("Player", "External media session unavailable", e);
            }
            // if (externalState != PlaybackState.STATE_PLAYING
            //         && !(showingExternalPlayback && externalState == PlaybackState.STATE_PAUSED)) {
            if (externalState != PlaybackState.STATE_PLAYING && externalState != PlaybackState.STATE_BUFFERING
                    && !(showingExternalPlayback && externalState == PlaybackState.STATE_PAUSED)) {
                KokerMediaListenerService.release(external);
                external = null;
            }
        }
        // boolean showExternal = externalPlayback || external != null;
        // boolean showExternal = external != null;
        // 2026-12-14: in Web mode the player never shows the built-in track ("I have the web button on and
        // it still says BBC World News."). With no other app to show, it says so.
        boolean showExternal = external != null || web;
        if (showingExternalPlayback != showExternal) {
            showingExternalPlayback = showExternal;
            int label = showExternal ? R.string.player_control_local : R.string.player_control_external;
            smallPlaybackSource.setText(showExternal ? R.string.player_source_local_short : R.string.player_source_browser_short);
            bigPlaybackSource.setText(label);
        }
        engine.setRadioMetadataVisible(visible && nowPlayingShown && !showExternal);
        if (showExternal) {
            // 2026-12-14: free the built-in player's session so the EQ and spectrum follow the other app.
            if (external != null) engine.releaseForExternal();
            syncExternalPlayback(external);
            return;
        }
        PlayerQueue.Track t = engine.current();
        // syncCompactPlaylist(t == null ? null : t.title, st == PlayerEngine.PLAYING);
        syncCompactPlaylist(t == null ? null : t.title,
                st == PlayerEngine.PLAYING || st == PlayerEngine.PREPARING, st == PlayerEngine.PAUSED);
        for (NowViews n : new NowViews[]{small, big}) {
            n.panelBg.setAccent(accent);
            n.art.setAccent(accent);
            n.art.setArt(engine.art(), t != null && t.radio);
            setRadioAnalyzer(n, t, st);
            if (n == big && coverShown == COVER_MUSIC) refreshCoverView();  // 2026-12-12
            if (t == null) {
                n.title.setText(R.string.player_now_nothing);
                n.artist.setText(engine.queue().size() == 0 ? s(R.string.player_tap_add) : "");
                n.format.setText("");
                tempoActive = false;  // 2026-12-15
            } else {
                n.title.setText(t.title.isEmpty() ? "—" : t.title);
                String sub = t.radio ? join(t.genre, t.location) : join(t.artist, t.album);
                n.artist.setText(sub);
                String f = engine.formatLine();
                // 2026-12-15: the format line also shows the BPM when a steady beat is known.
                tempoTrack(t.key(), t);
                tempoBase = f;
                tempoExternal = false;
                if (st == PlayerEngine.ERROR && engine.error() != null) { f = engine.error(); tempoTrack = null; }
                else if (st == PlayerEngine.PREPARING) { f = s(t.radio ? R.string.player_connecting : R.string.player_loading); tempoTrack = null; }
                else f = withTempo(f);
                n.format.setText(f);
            }
            // 2026-12-13: white song title (owner: "Just make the song title white."). Old:
            // n.title.setTextColor(ProTheme.lighten(accent, 0.15f));
            n.title.setTextColor(0xFFFFFFFF);
            // 2026-12-08: accent time in the list view (mockups).
            if (!n.isBig) n.time.setTextColor(ProTheme.lighten(accent, 0.15f));
            n.format.setTextColor(st == PlayerEngine.ERROR ? ProTheme.lighten(accent, 0.35f) : ProTheme.TEXT_DIM);
            n.modeBtn.setAccent(accent);
            for (ProPlayerViews.IconButton b : new ProPlayerViews.IconButton[]{n.prev, n.pause, n.play, n.next, n.stop, n.shuffle, n.repeat}) {
                b.setAccent(accent);
            }
            for (View control : new View[]{n.prev, n.pause, n.play, n.next, n.stop, n.shuffle, n.repeat,
                    n.volume, n.volBtn}) control.setEnabled(true);
            if (engine.onPodcast()) {
                n.prev.setEnabled(engine.canStepEpisode(-1));
                n.next.setEnabled(engine.canStepEpisode(1));
            } else if (n.isBig) {
                boolean canJump = t != null && !t.radio && engine.durationMs() > 0;
                n.prev.setEnabled(canJump);
                n.next.setEnabled(canJump);
            }
            n.play.setLit(st == PlayerEngine.PLAYING || st == PlayerEngine.PREPARING);
            n.pause.setLit(st == PlayerEngine.PAUSED);
            applyPodcastControls(n, engine.onPodcast());  // 2026-12-14
            n.shuffle.setLit(engine.queue().shuffle());
            int r = engine.queue().repeat();
            n.repeat.setIcon(r == PlayerQueue.REPEAT_ONE ? "repeat_one" : "repeat", s(repeatLabel(r)));
            n.repeat.setLit(r != PlayerQueue.REPEAT_OFF);
            n.seek.setLive(t != null && t.radio);
            n.seek.setEnabled(t == null || !t.radio);
            if (n.vuPanel != null) {
                n.vuPanel.setAccent(accent);
                n.vuL.setAccent(accent);
                n.vuR.setAccent(accent);
            }
        }
        syncVolume();
        updateTime();
    }

    /** Tape-deck jumps stay within the active track; non-seekable live stations do not jump. */
    private void jumpPlayback(long offsetMs) {
        if (!showingExternalPlayback) {
            long duration = engine.durationMs();
            if (duration > 0) engine.seekTo(Math.max(0L, Math.min(duration, engine.positionMs() + offsetMs)));
            return;
        }
        if (!externalCanSeek) return;
        MediaController controller = ps.subTab == PlayerStore.SUB_WEB
                ? KokerMediaListenerService.getExternalController(ctx)
                : KokerMediaListenerService.getActiveController(ctx, true);
        try {
            if (controller == null) return;
            PlaybackState state = controller.getPlaybackState();
            MediaMetadata metadata = controller.getMetadata();
            if (state == null || metadata == null || (state.getActions() & PlaybackState.ACTION_SEEK_TO) == 0) return;
            long duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION);
            long position = externalPosition(state, duration);
            if (position < 0 || duration <= 0) return;
            controller.getTransportControls().seekTo(Math.max(0L, Math.min(duration, position + offsetMs)));
            main.postDelayed(this::syncNow, 300);
        } catch (RuntimeException e) {
            KokerLog.w("Player", "External media session unavailable", e);
        } finally {
            KokerMediaListenerService.release(controller);
        }
    }

    private static long externalPosition(PlaybackState state, long duration) {
        if (state == null || state.getPosition() == PlaybackState.PLAYBACK_POSITION_UNKNOWN) return -1L;
        long position = state.getPosition();
        if (state.getState() == PlaybackState.STATE_PLAYING) {
            long since = android.os.SystemClock.elapsedRealtime() - state.getLastPositionUpdateTime();
            float speed = state.getPlaybackSpeed() > 0f ? state.getPlaybackSpeed() : 1f;
            if (since > 0) position += (long) (since * speed);
        }
        if (duration > 0) position = Math.min(position, duration);
        return Math.max(0L, position);
    }

    private void transport(long action, Runnable local) {
        boolean webTrackStep = ps.subTab == PlayerStore.SUB_WEB
                && (action == PlaybackState.ACTION_SKIP_TO_PREVIOUS || action == PlaybackState.ACTION_SKIP_TO_NEXT);
        if (!showingExternalPlayback && !webTrackStep) {
            local.run();
            return;
        }
        // MediaController controller = KokerMediaListenerService.getActiveController(ctx, true);
        // 2026-12-14: the same session the panel shows; in Web mode that may be paused or stopped
        // ("Web player does not appear to be able to control playback any more.").
        MediaController controller = ps.subTab == PlayerStore.SUB_WEB
                ? KokerMediaListenerService.getExternalController(ctx)
                : KokerMediaListenerService.getActiveController(ctx, true);
        try {
            // Stop must also silence any local player left running behind this panel.
            if (action == PlaybackState.ACTION_STOP) local.run();
            if (controller == null) return;
            PlaybackState state = controller.getPlaybackState();
            if (state == null) return;
            long available = state.getActions();
            if (action == PlaybackState.ACTION_STOP && (available & action) == 0
                    && (available & (PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE)) != 0
                    && (state.getState() == PlaybackState.STATE_PLAYING
                        || state.getState() == PlaybackState.STATE_BUFFERING)) {
                controller.getTransportControls().pause();
                return;
            }
            // if ((available & action) == 0) return;
            // 2026-12-14: a browser (Chrome for Suno) may list only Play/Pause as one action, or list
            // none; play and pause are always sent. Skips still need the site to offer them.
            boolean playPause = action == PlaybackState.ACTION_PLAY || action == PlaybackState.ACTION_PAUSE;
            if (!playPause && (available & action) == 0) return;
            MediaController.TransportControls controls = controller.getTransportControls();
            if (action == PlaybackState.ACTION_PLAY) controls.play();
            else if (action == PlaybackState.ACTION_PAUSE) controls.pause();
            else if (action == PlaybackState.ACTION_SKIP_TO_NEXT) controls.skipToNext();
            else if (action == PlaybackState.ACTION_SKIP_TO_PREVIOUS) controls.skipToPrevious();
            else if (action == PlaybackState.ACTION_STOP) controls.stop();
        } catch (RuntimeException e) {
            KokerLog.w("Player", "External media session unavailable", e);
        } finally {
            KokerMediaListenerService.release(controller);
        }
    }

    boolean controlsExternalPlayback() { return externalPlayback || showingExternalPlayback; }

    private void syncExternalPlayback(MediaController controller) {
        try {
            MediaMetadata metadata = controller == null ? null : controller.getMetadata();
            PlaybackState state = controller == null ? null : controller.getPlaybackState();
            long actions = state == null ? 0 : state.getActions();
            CharSequence title = metadata == null ? null : metadata.getDescription().getTitle();
            CharSequence artist = metadata == null ? null : metadata.getDescription().getSubtitle();
            Bitmap art = metadata == null ? null : metadata.getDescription().getIconBitmap();
            // 2026-12-12: the other app's position and length, when it reports them.
            long dur = metadata == null ? 0 : metadata.getLong(MediaMetadata.METADATA_KEY_DURATION);
            long pos = externalPosition(state, dur);
            boolean timeline = dur > 0 && pos >= 0;
            externalDurMs = timeline ? dur : 0;
            externalCanSeek = timeline && (actions & PlaybackState.ACTION_SEEK_TO) != 0;
            // syncCompactPlaylist(title, state != null && state.getState() == PlaybackState.STATE_PLAYING);
            syncCompactPlaylist(title, state != null && state.getState() == PlaybackState.STATE_PLAYING,
                    state != null && state.getState() == PlaybackState.STATE_PAUSED);
            for (NowViews n : new NowViews[]{small, big}) {
                n.panelBg.setAccent(accent);
                n.art.setAccent(accent);
                n.art.setArt(art, false);
                setRadioAnalyzer(n, null, PlayerEngine.IDLE);
                applyPodcastControls(n, false);  // 2026-12-14: another app's controls are music-style
                if (n == big && coverShown == COVER_MUSIC) refreshCoverView();  // 2026-12-12
                n.title.setText(title == null ? s(R.string.player_external_waiting) : title);
                // 2026-12-13: white song title. Old: n.title.setTextColor(ProTheme.lighten(accent, 0.15f));
                n.title.setTextColor(0xFFFFFFFF);
                n.artist.setText(artist);
                // n.format.setText(R.string.player_external_controls);
                // 2026-12-15: the line shows the live BPM while a steady beat is heard.
                tempoTrack("ext:" + controller_key(controller, title), null);
                tempoBase = s(R.string.player_external_controls);
                tempoExternal = true;
                n.format.setText(withTempo(tempoBase));
                // n.time.setText("");
                // n.timeEnd.setText("");
                // n.seek.setLive(false);
                // n.seek.setEnabled(false);
                // n.seek.setValue(0f);
                n.seek.setLive(false);
                if (timeline) {
                    n.seek.setEnabled(externalCanSeek);
                    if (!n.seek.isDragging()) {
                        setExternalTimeText(n, pos, dur);
                        n.seek.setValue(pos / (float) dur);
                    }
                } else {
                    setTimeLabel(n.time, "");
                    setTimeLabel(n.timeEnd, "");
                    n.seek.setEnabled(false);
                    n.seek.setValue(0f);
                }
                boolean useTrackSkip = !n.isBig || ps.subTab == PlayerStore.SUB_WEB;
                n.prev.setEnabled(useTrackSkip ? (actions & PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0 : externalCanSeek);
                n.next.setEnabled(useTrackSkip ? (actions & PlaybackState.ACTION_SKIP_TO_NEXT) != 0 : externalCanSeek);
                // n.play.setEnabled((actions & PlaybackState.ACTION_PLAY) != 0);
                // n.pause.setEnabled((actions & PlaybackState.ACTION_PAUSE) != 0);
                // 2026-12-14: play and pause work whenever another app is shown (see transport()).
                n.play.setEnabled(controller != null);
                n.pause.setEnabled(controller != null);
                boolean externalCanPause = state != null
                        && (state.getState() == PlaybackState.STATE_PLAYING
                            || state.getState() == PlaybackState.STATE_BUFFERING)
                        && (actions & (PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE)) != 0;
                n.stop.setEnabled((actions & PlaybackState.ACTION_STOP) != 0 || externalCanPause
                        || engine.state() == PlayerEngine.PLAYING || engine.state() == PlayerEngine.PREPARING);
                n.play.setLit(state != null && state.getState() == PlaybackState.STATE_PLAYING);
                n.pause.setLit(state != null && state.getState() == PlaybackState.STATE_PAUSED);
                n.shuffle.setEnabled(false);
                n.repeat.setEnabled(false);
                for (ProPlayerViews.IconButton button : new ProPlayerViews.IconButton[]{
                        n.modeBtn, n.prev, n.next, n.play, n.pause, n.stop, n.shuffle, n.repeat, n.volBtn}) {
                    button.setAccent(accent);
                }
            }
            syncVolume();
        } catch (RuntimeException e) {
            KokerLog.w("Player", "External media session unavailable", e);
        } finally {
            KokerMediaListenerService.release(controller);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 2026-12-15: BPM on the format line (owner: "Could we integrate beat detection? Like it could
    // list the bpm for any track?" ... "Implement as needed."). Own music files are scanned once and
    // kept; radio, podcasts and other apps use the live estimate, shown only while a steady beat is
    // heard, so talk shows none.
    // ---------------------------------------------------------------------------------------------

    private String tempoKey;
    /** The own music file being shown, or null when the live estimate applies or nothing does. */
    private PlayerQueue.Track tempoTrack;
    private String tempoBase = "";
    private boolean tempoExternal;
    private boolean tempoActive;

    private void tempoTrack(String key, PlayerQueue.Track t) {
        tempoActive = true;
        tempoTrack = t != null && !t.radio && t.podcastId.isEmpty() ? t : null;
        if (key == null || key.equals(tempoKey)) return;
        tempoKey = key;
        LiveTempo.get().reset();
    }

    private static String controller_key(MediaController c, CharSequence title) {
        String pkg = c == null ? "" : c.getPackageName();
        return pkg + "|" + (title == null ? "" : title);
    }

    private String withTempo(String base) {
        float bpm;
        PlayerQueue.Track t = tempoTrack;
        if (t != null) {
            bpm = FileTempo.cached(ctx, t.uri);
            if (bpm < 0f) {
                final String uri = t.uri;
                FileTempo.request(ctx, uri, (u, b) -> main.post(() -> {
                    if (tempoTrack != null && u.equals(tempoTrack.uri)) updateTempoLine();
                }));
            }
        } else {
            bpm = LiveTempo.get().bpm();
        }
        if (bpm <= 0f) return base;
        String label = TempoDetector.label(bpm);
        if (tempoExternal) return label;
        return join(base, label);
    }

    private void updateTempoLine() {
        if (!tempoActive || big == null || small == null) return;
        int st = engine.state();
        if (!tempoExternal && (st == PlayerEngine.ERROR || st == PlayerEngine.PREPARING || engine.current() == null)) return;
        if (!tempoExternal && tempoTrack == null && engine.current() != null) {
            tempoBase = engine.formatLine();
        }
        String f = withTempo(tempoBase);
        for (NowViews n : new NowViews[]{small, big}) {
            if (!f.contentEquals(n.format.getText())) n.format.setText(f);
        }
    }

    private static String join(String a, String b) {
        boolean ea = a == null || a.isEmpty(), eb = b == null || b.isEmpty();
        if (ea && eb) return "";
        if (ea) return b;
        if (eb) return a;
        return a + "  •  " + b;
    }

    private void syncVolume() {
        boolean external = showingExternalPlayback;
        boolean available = true;
        float level = ps.volume;
        if (external) {
            AudioManager audio = mediaVolumeManager();
            available = audio != null && !audio.isVolumeFixed();
            if (available) {
                int min = audio.getStreamMinVolume(MEDIA_STREAM);
                int max = audio.getStreamMaxVolume(MEDIA_STREAM);
                available = max > min;
                level = !available || audio.isStreamMute(MEDIA_STREAM) ? 0f
                        : (audio.getStreamVolume(MEDIA_STREAM) - min) / (float) (max - min);
            }
        }
        final boolean active = level > 0.001f;
        final String label = s(external ? R.string.player_media_volume : R.string.player_volume);
        final String buttonLabel = external
                ? s(active ? R.string.player_media_mute : R.string.player_media_unmute) : label;
        for (NowViews n : new NowViews[]{small, big}) {
            if (n == null) continue;
            n.volume.setVisibility(available ? View.VISIBLE : View.INVISIBLE);
            n.volBtn.setVisibility(available ? View.VISIBLE : View.INVISIBLE);
            n.volume.setEnabled(available);
            n.volBtn.setEnabled(available);
            n.volume.setValue(level);
            n.volume.setValueLabel(label);
            if (!buttonLabel.equals(n.volBtn.getContentDescription())) {
                n.volBtn.setContentDescription(buttonLabel);
                n.volBtn.setTooltipText(buttonLabel);
            }
            n.volIcon.setColor(active ? ProTheme.lighten(accent, 0.1f) : ProTheme.TEXT_MUTED);
            n.volBtn.setAccent(accent);
            n.volBtn.setLit(false);
            n.volBtn.setAlpha(active ? 1f : 0.5f);
        }
    }

    private void updateTime() {
        if (small == null) return;
        long pos = engine.positionMs();
        long dur = engine.durationMs();
        for (NowViews n : new NowViews[]{small, big}) {
            setTimeText(n, pos, dur);
            if (dur > 0) n.seek.setValue(pos / (float) dur);
            else n.seek.setValue(0f);
        }
    }

    private static void setTimeLabel(TextView view, String value) {
        if (!value.contentEquals(view.getText())) view.setText(value);
    }

    /** 2026-12-12: time labels for another app's track. */
    private void setExternalTimeText(NowViews n, long pos, long dur) {
        if (n.isBig) {
            setTimeLabel(n.time, PlayerQueue.time(pos));
            setTimeLabel(n.timeEnd, PlayerQueue.time(dur));
        } else {
            setTimeLabel(n.time, PlayerQueue.time(pos) + " / " + PlayerQueue.time(dur));
        }
    }

    /** 2026-12-12: moves the other app's playback to {@code ms}. */
    private void seekExternal(long ms) {
        MediaController controller = KokerMediaListenerService.getActiveController(ctx, true);
        try {
            if (controller != null) controller.getTransportControls().seekTo(ms);
        } catch (RuntimeException e) {
            KokerLog.w("Player", "External media session unavailable", e);
        } finally {
            KokerMediaListenerService.release(controller);
        }
        main.postDelayed(this::syncNow, 300);
    }

    private void setTimeText(NowViews n, long pos, long dur) {
        PlayerQueue.Track t = engine.current();
        if (t == null) {
            setTimeLabel(n.time, "");
            setTimeLabel(n.timeEnd, "");
            if (n.isBig) setTimeLabel(n.podcastTime, "");
            return;
        }
        if (n.isBig && engine.onPodcast()) {
            setTimeLabel(n.podcastTime, PlayerQueue.time(pos) + " / "
                    + (dur > 0 ? PlayerQueue.time(dur) : "--:--"));
        }
        if (dur < 0) {
            // n.time.setText(PlayerQueue.time(pos) + (n.isBig ? "" : "  •  " + s(R.string.player_live)));
            // n.timeEnd.setText(s(R.string.player_live));
            // 2026-12-14: LIVE only while the stream is actually playing ("it said the radio was LIVE.
            // IT WAS NOT ON."). A loaded station that is stopped or paused shows no LIVE.
            boolean live = engine.isPlaying();
            setTimeLabel(n.time, PlayerQueue.time(pos) + (n.isBig || !live ? "" : "  •  " + s(R.string.player_live)));
            setTimeLabel(n.timeEnd, live ? s(R.string.player_live) : "");
            return;
        }
        if (n.isBig) {
            setTimeLabel(n.time, PlayerQueue.time(pos));
            setTimeLabel(n.timeEnd, dur > 0 ? PlayerQueue.time(dur) : "");
        } else {
            setTimeLabel(n.time, PlayerQueue.time(pos) + " / " + (dur > 0 ? PlayerQueue.time(dur) : "--:--"));
        }
    }

    // =============================================================================================
    // Visibility, audio frames, results from the activity
    // =============================================================================================

    void setVisible(boolean on) {
        visible = on;
        main.removeCallbacks(ticker);
        if (on) {
            syncNow();
            main.post(ticker);
        } else {
            closeExpandedCover();
            engine.setRadioMetadataVisible(false);
            hideKeyboard();
        }
    }

    void onAudioFrame(float[] bars, float l, float r) {
        // if (ps.bigView) {
        //     big.spectrum.setBars(bars);
        //     if (big.vuL != null) { big.vuL.setLevel(l); big.vuR.setLevel(r); }
        // } else {
        //     small.spectrum.setBars(bars);
        // }
        // 2026-12-15: the Now Playing analyzer is the only one; it runs while the page slides too.
        big.spectrum.setBars(bars);
        if (big.vuL != null) { big.vuL.setLevel(l); big.vuR.setLevel(r); }
    }

    /** Offer the local library only when the user opens the playlist's lower deck. */
    private void autoLoadLibraryOnce() {
        if (autoLoadTried) return;
        autoLoadTried = true;
        if (engine.queue().size() == 0) addLibrary();
    }

    void onMusicPermission(boolean granted) {
        int ask = askAfterPermission;
        askAfterPermission = ASK_NONE;
        if (!granted) {
            if (playlistSearchDialog != null) playlistSearchDialog.setLibrary(null);
            updateEmpty();
            hint(R.string.player_permission_denied);
            return;
        }
        if (ask == ASK_PLAYLIST_SEARCH) refreshPlaylistSearchLibrary();
        else if (ask == ASK_ADD_LIBRARY) addLibrary();
        else loadFolders(ask == ASK_FOLDERS);
    }

    void onAudioPicked(final List<Uri> uris) {
        if (uris == null || uris.isEmpty()) return;
        io.execute(() -> {
            final List<PlayerQueue.Track> got = new ArrayList<>();
            for (Uri u : uris) got.add(PlayerLibrary.fromDocument(ctx, u));
            main.post(() -> {
                int n = engine.addTracks(got);
                KokerStatus.show(ctx, ctx.getResources().getQuantityString(R.plurals.player_added, n, n));
                if (ps.subTab != PlayerStore.SUB_PLAYLIST) { subTabs.setSelected(PlayerStore.SUB_PLAYLIST); selectSub(PlayerStore.SUB_PLAYLIST); }
            });
        });
    }

    void hideKeyboard() {
        if (radioSearch == null) return;
        InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(radioSearch.getWindowToken(), 0);
        radioSearch.clearFocus();
    }

    private void openButterchurn() {
        if (butterchurn != null) return;
        if (externalPlayback || !engine.isPlaying() || engine.onPodcast() || engine.onRadio()) {
            hint(R.string.viz_local_only);
            return;
        }
        if (!c.hasAudioPermission()) {
            c.host.requestAudioPermission();
            return;
        }
        butterchurn = new ButterchurnDialog(c.act, c.engine, accent, () -> butterchurn = null);
        butterchurn.show();
    }

    void destroy() {
        if (butterchurn != null) butterchurn.dismiss();
        if (playlistSearchDialog != null) playlistSearchDialog.dismiss();
        podcasts.destroy();
        engine.removeListener(this);
        libraryScanCallbacks.clear();
        main.removeCallbacksAndMessages(null);
        io.shutdownNow();
    }
}
