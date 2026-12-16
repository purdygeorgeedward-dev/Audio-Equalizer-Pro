package com.buddyapps.kokerqualizer;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

/**
 * The Pro shell from the three mockups: header, VOLUME / EQUALIZER / PRESETS tabs and their pages.
 *
 * <p>It sits on top of the original Kokerqualizer screen, which stays reachable as "Advanced
 * controls" from the overflow menu, so no feature was removed. Every edit here goes through the
 * same store, undo and service calls the original deck uses, so the two screens never disagree.
 */
class ProUiController {

    /** What the shell needs from the activity. */
    interface Host {
        void refreshAllUi(boolean animate);
        void showLockedToast();
        void pushUndo(EqStore.EqPreset p);
        void beginDrag(EqStore.EqPreset p);
        /** Ends a drag: pushes the snapshot, saves the preset and refreshes the service. */
        void commitDrag();
        void clearUndo();
        void resetMorphPadBase();
        boolean canUndo();
        boolean canRedo();
        void undo();
        void redo();
        void openSettings();
        void openDrawer();
        void setAdvancedShown(boolean shown);
        void requestAudioPermission();
        DrawerPanels.Host dialogHost();
        // 2026-12-07: music player tab
        /** Ask for read access to the music library; answer comes back via onMusicPermission. */
        void requestMusicPermission();
        /** Open the system file picker for audio; answer comes back via onAudioPicked. */
        void pickAudioFiles();
    }

    final Activity act;
    final EqStore store;
    final EqEngine engine;
    final Host host;

    private LinearLayout shell;
    private ProWidgets.Header header;
    private ProWidgets.TabBar tabs;
    private ProWidgets.CollapseBar collapseBar;  // 2026-12-11
    // 2026-12-07: four pages (PLAYER added). The player page is not in a ScrollView: its list scrolls.
    // private final View[] pageViews = new View[3];
    // private final ScrollView[] pageScrolls = new ScrollView[3];
    private final View[] pageViews = new View[4];
    private final ScrollView[] pageScrolls = new ScrollView[4];
    private ProPlayerPage playerPage;
    private LinearLayout miniStrip;
    private MetalPanelDrawable miniBg;
    // 2026-12-13: art slot removed from the mini strip (owner: "It's too small for art.").
    // private ProPlayerViews.ArtView miniArt;
    // private TextView miniText;
    // 2026-12-13: LED display replaced by white text in a dark window. Old: private LedMarqueeView miniText;
    private TextView miniText;
    private ProPlayerViews.IconButton miniPlay;
    private ProPlayerViews.IconButton miniNext;
    private ProPages.VolumePage volumePage;
    private ProPages.EqPage eqPage;
    private ProPages.PresetsPage presetsPage;
    private ShellBackground shellBg;
    private int lastAccent = 0;

    ProUiController(Activity act, EqStore store, EqEngine engine, Host host) {
        this.act = act;
        this.store = store;
        this.engine = engine;
        this.host = host;
    }

    // ---------------------------------------------------------------------------------------------
    // Build
    // ---------------------------------------------------------------------------------------------

    View build() {
        shell = new LinearLayout(act);
        shell.setOrientation(LinearLayout.VERTICAL);
        shellBg = new ShellBackground();
        shell.setBackground(shellBg);
        // Tapping through to the legacy screen underneath must never happen.
        shell.setClickable(true);

        header = new ProWidgets.Header(act);
        header.setListener(new ProWidgets.Header.Listener() {
            @Override public void onGear(View anchor) { host.openSettings(); }
            @Override public void onMore(View anchor) { showOverflow(anchor); }
        });
        shell.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        tabs = new ProWidgets.TabBar(act);
        tabs.setListener(this::selectTab);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int side = ProTheme.dpi(act, 10);
        tlp.leftMargin = side;
        tlp.rightMargin = side;
        shell.addView(tabs, tlp);
        // 2026-12-11: fold the header and tab row away; the bar stays at the top to bring them back.
        collapseBar = new ProWidgets.CollapseBar(act);
        collapseBar.setOnClickListener(v -> {
            // 2026-12-11: portrait and landscape keep their own folded state; landscape starts folded.
            // store.updateSettings(x -> x.proTopCollapsed = !x.proTopCollapsed);
            boolean land = isLandscape();
            store.updateSettings(x -> {
                if (land) x.proTopCollapsedLand = !x.proTopCollapsedLand;
                else x.proTopCollapsed = !x.proTopCollapsed;
            });
            syncPlayerChrome();
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = side;
        clp.rightMargin = side;
        shell.addView(collapseBar, clp);
        buildMiniStrip(side);

        FrameLayout pages = new FrameLayout(act);
        volumePage = new ProPages.VolumePage(this);
        eqPage = new ProPages.EqPage(this);
        presetsPage = new ProPages.PresetsPage(this);
        pageViews[0] = volumePage.build();
        pageViews[1] = eqPage.build();
        pageViews[2] = presetsPage.build();
        for (int i = 0; i < 3; i++) {
            ScrollView sv = new ScrollView(act);
            sv.setVerticalScrollBarEnabled(false);
            sv.setFillViewport(true);
            // sv.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            // 2026-12-14: no end-of-page stretch (owner: the EQ profiles page "briefly blinks out when you
            // thumbscroll it up"). The page stops at its end.
            sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
            sv.addView(pageViews[i]);
            pageScrolls[i] = sv;
            pages.addView(sv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        playerPage = new ProPlayerPage(this);
        pageViews[EqStore.PRO_TAB_PLAYER] = playerPage.build();
        pages.addView(pageViews[EqStore.PRO_TAB_PLAYER], new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        shell.addView(pages, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Own inset handling: the root listener returns the insets unconsumed, so they reach here.
        final int baseTop = ProTheme.dpi(act, 2);
        shell.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom, left, right;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = sys.top; bottom = sys.bottom; left = sys.left; right = sys.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            v.setPadding(left, baseTop + top, right, bottom);
            return insets;
        });

        int tab = store.getSettings().proTab;
        tabs.setSelected(tab);
        showTab(tab);
        return shell;
    }

    View getView() { return shell; }

    boolean isShown() { return shell != null && shell.getVisibility() == View.VISIBLE; }

    void setShown(boolean shown) {
        if (shell == null) return;
        shell.setVisibility(shown ? View.VISIBLE : View.GONE);
        if (shown) shell.requestApplyInsets();
    }

    int currentTab() { return tabs != null ? tabs.getSelectedTab() : EqStore.PRO_TAB_VOLUME; }

    /** 2026-12-12: tabs visited before the current one, newest last, so Back can return to them. */
    private final java.util.ArrayDeque<Integer> tabHistory = new java.util.ArrayDeque<>();
    private boolean goingBack;

    private void selectTab(int index) {
        // 2026-12-12: remember the tab being left, for Back.
        int from = store.getSettings().proTab;
        if (!goingBack && from != index) {
            tabHistory.remove(index);
            tabHistory.addLast(from);
            while (tabHistory.size() > 8) tabHistory.removeFirst();
        }
        store.updateSettings(s -> s.proTab = index);
        showTab(index);
        // 2026-12-15: coming to Player from another tab always opens Now Playing (owner: "When player is
        // selected it has to start with the player UI, not the selection of tracks or episodes.").
        if (index == EqStore.PRO_TAB_PLAYER && from != index && playerPage != null) playerPage.showNowPlaying();
        host.refreshAllUi(false);
    }

    private void showTab(int index) {
        for (int i = 0; i < 3; i++) {
            if (pageScrolls[i] != null) pageScrolls[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        if (index != EqStore.PRO_TAB_PRESETS) presetsPage.hideKeyboard();
        // 2026-12-08: slim header on the PLAYER tab so the track list has room.
        boolean podcasts = index == EqStore.PRO_TAB_PODCASTS;
        boolean player = index == EqStore.PRO_TAB_PLAYER || podcasts;
        // if (header != null) header.setCompact(player);
        // 2026-12-12: same two-line title on every tab so the header never changes height ("No inconsistency.").
        if (header != null) header.setCompact(false);
        // 2026-12-07: player tab
        if (pageViews[EqStore.PRO_TAB_PLAYER] != null) {
            if (player) playerPage.showPodcastDestination(podcasts);
            pageViews[EqStore.PRO_TAB_PLAYER].setVisibility(player ? View.VISIBLE : View.GONE);
            playerPage.setVisible(player && isShown());
        }
        syncPlayerChrome();
        syncMiniStrip();
    }

    /** Switch to a tab from inside a page (the player's "Open equalizer", the mini strip). */
    void openTab(int index) {
        if (tabs == null) return;
        tabs.setSelected(index);
        selectTab(index);
    }

    /** Notification tap or the mini strip: show the PLAYER tab. */
    void openPlayer() {
        setShown(true);
        openTab(EqStore.PRO_TAB_PLAYER);
    }

    private boolean isLandscape() {
        return act.getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
    }

    private void syncPlayerChrome() {
        boolean editor = currentTab() == EqStore.PRO_TAB_PLAYER && playerPage.isExpandedListOpen();
        // 2026-12-11: the top can also be folded away by the user (saved in settings). Old:
        // header.setVisibility(editor ? View.GONE : View.VISIBLE);
        // tabs.setVisibility(editor ? View.GONE : View.VISIBLE);
        // boolean folded = store.getSettings().proTopCollapsed;
        boolean folded = isLandscape() ? store.getSettings().proTopCollapsedLand : store.getSettings().proTopCollapsed;
        header.setVisibility(editor || folded ? View.GONE : View.VISIBLE);
        tabs.setVisibility(editor || folded ? View.GONE : View.VISIBLE);
        if (collapseBar != null) {
            collapseBar.setCollapsed(folded);
            collapseBar.setVisibility(editor ? View.GONE : View.VISIBLE);
        }
    }

    void onExpandedListChanged() {
        syncPlayerChrome();
        host.refreshAllUi(false);
    }

    // 2026-12-12: Back steps through the app's screens and tabs and never leaves the app
    // (owner: "The back button should not leave the app. It should change modes or screens."). Old:
    // boolean closePlayerNavigation() {
    //     if (!isShown()) return false;
    //     if (currentTab() == EqStore.PRO_TAB_PODCASTS) {
    //         if (!playerPage.closePodcastPage()) openTab(EqStore.PRO_TAB_PLAYER);
    //         return true;
    //     }
    //     if (currentTab() != EqStore.PRO_TAB_PLAYER) return false;
    //     if (playerPage.closePodcastPage() || playerPage.closeOpenFolder()) return true;
    //     if (!playerPage.isExpandedListOpen()) return false;
    //     playerPage.setExpandedListOpen(false);
    //     return true;
    // }
    boolean closePlayerNavigation() {
        if (!isShown()) return false;
        int tab = currentTab();
        if (tab == EqStore.PRO_TAB_PODCASTS) {
            if (playerPage.closePodcastPage()) return true;
            if (!backToPreviousTab()) backTo(EqStore.PRO_TAB_PLAYER);
            return true;
        }
        if (tab == EqStore.PRO_TAB_PLAYER) {
            if (playerPage.closePodcastPage() || playerPage.closeOpenFolder()) return true;
            if (playerPage.isExpandedListOpen()) {
                playerPage.setExpandedListOpen(false);
                return true;
            }
            if (playerPage.backWithinPlayer()) return true;
        }
        return backToPreviousTab();
    }

    /** 2026-12-12: opens the tab visited before this one; false when there is none. */
    private boolean backToPreviousTab() {
        int tab = currentTab();
        while (!tabHistory.isEmpty()) {
            int prev = tabHistory.removeLast();
            if (prev != tab) {
                backTo(prev);
                return true;
            }
        }
        return false;
    }

    private void backTo(int tab) {
        goingBack = true;
        try { openTab(tab); } finally { goingBack = false; }
    }

    /** True when the visible Pro page shows live audio (spectrum or VU meters). */
    boolean wantsVisualizer() {
        int tab = currentTab();
        if (!isShown() || tab == EqStore.PRO_TAB_PRESETS) return false;
        if (tab == EqStore.PRO_TAB_PODCASTS) {
            return playerPage != null && playerPage.isNowPlayingShown();
        }
        return tab != EqStore.PRO_TAB_PLAYER || !playerPage.isExpandedListOpen();
    }

    // ---------------------------------------------------------------------------------------------
    // Sync
    // ---------------------------------------------------------------------------------------------

    void sync(EqStore.Settings s, EqStore.EqPreset p, boolean active) {
        if (shell == null) return;
        int accent = s.uiAccent;
        if (accent != lastAccent) {
            lastAccent = accent;
            shellBg.invalidateSelf();
            tabs.setAccent(accent);
            header.setAccent(accent);
            if (collapseBar != null) collapseBar.setAccent(accent);
        }
        if (tabs.getSelectedTab() != s.proTab) {
            tabs.setSelected(s.proTab);
            showTab(s.proTab);
        }
        header.setStatus(headerStatus(s));
        String permHint = hasAudioPermission() ? null : act.getString(R.string.pro_spectrum_permission_hint);
        volumePage.sync(s, p, accent, active, permHint);
        eqPage.sync(s, p, accent, active, permHint);
        presetsPage.sync(s, p, accent);
        playerPage.sync(s, accent, active, permHint);
        syncMiniStrip();
        // 2026-12-11: after a rotation, show the folded or unfolded top for the new orientation.
        syncPlayerChrome();
    }

    /** Search typing: rebuild only the preset lists, not the whole screen. */
    void resyncPresets() {
        EqStore.EqPreset p = store.getActivePreset();
        if (p == null || presetsPage == null) return;
        EqStore.Settings s = store.getSettings();
        presetsPage.sync(s, p, s.uiAccent);
    }

    /** Engine status changed: update only the header line. */
    void refreshStatus() {
        if (header != null) header.setStatus(headerStatus(store.getSettings()));
    }

    private String headerStatus(EqStore.Settings s) {
        if (!s.eqEnabled) return act.getString(R.string.pro_status_eq_off);
        if (engine.isAbFlatCompare()) return act.getString(R.string.pro_status_bypass);
        if (!engine.isEngineActive()) {
            String t = engine.getStatusText();
            return (t == null || t.trim().isEmpty()) ? null : t;
        }
        return null;
    }

    /** Called on the visualizer thread. */
    void onAudioFrame(float[] bars, float vuL, float vuR) {
        if (!wantsVisualizer()) return;
        int tab = currentTab();
        if (tab == EqStore.PRO_TAB_VOLUME) volumePage.onAudioFrame(bars, vuL, vuR);
        else if (tab == EqStore.PRO_TAB_EQ) eqPage.onAudioFrame(bars);
        else if (tab == EqStore.PRO_TAB_PLAYER || tab == EqStore.PRO_TAB_PODCASTS) {
            playerPage.onAudioFrame(bars, vuL, vuR);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Player (2026-12-07)
    // ---------------------------------------------------------------------------------------------

    void onMusicPermission(boolean granted) { if (playerPage != null) playerPage.onMusicPermission(granted); }

    void onAudioPicked(java.util.List<android.net.Uri> uris) { if (playerPage != null) playerPage.onAudioPicked(uris); }

    /** The player changed track or state: keep the mini strip current. */
    void onPlayerChanged() { syncMiniStrip(); }

    // 2026-12-08: also stop the Volume page's volume watch.
    // void destroy() { if (playerPage != null) playerPage.destroy(); }
    void destroy() {
        if (playerPage != null) playerPage.destroy();
        if (volumePage != null) volumePage.stopVolumeWatch();
    }

    /** The small now-playing strip shown under the tabs on the other three tabs while music is loaded. */
    private void buildMiniStrip(int side) {
        miniStrip = new LinearLayout(act);
        miniStrip.setOrientation(LinearLayout.HORIZONTAL);
        miniStrip.setGravity(Gravity.CENTER_VERTICAL);
        miniBg = new MetalPanelDrawable(act, MetalPanelDrawable.RAISED, 12, store.getSettings().uiAccent);
        miniStrip.setBackground(miniBg);
        int p = ProTheme.dpi(act, 6);
        miniStrip.setPadding(p, p, p, p);
        miniStrip.setContentDescription(act.getString(R.string.player_mini_open));
        miniStrip.setOnClickListener(v -> openTab(EqStore.PRO_TAB_PLAYER));
        // 2026-12-13: art slot removed; the LED display takes its room (owner: "It's too small for art.").
        // miniArt = new ProPlayerViews.ArtView(act, 8);
        // int a = ProTheme.dpi(act, 38);
        // miniStrip.addView(miniArt, new LinearLayout.LayoutParams(a, a));
        // miniText = ProPages.label(act, "", 13.5f, ProTheme.TEXT, 0.02f);
        // miniText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        // miniText.setPadding(ProTheme.dpi(act, 10), 0, ProTheme.dpi(act, 6), 0);
        // miniStrip.addView(miniText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        // 2026-12-13: the title is a scrolling LED dot display, not text on the metal (owner: "NO
        // TITLES EMBEDDED IN METAL. It's not realistic." / "How about a scrolling LED dots display
        // for titles. Going right to left?").
        // miniText = new LedMarqueeView(act);
        // miniText.setAccent(store.getSettings().uiAccent);
        // 2026-12-13: white text in a dark sunken window instead of the LED dots (owner: "We should have
        // done that instead of the LEDs." / "Yes." / "All the title listings.").
        FrameLayout miniWindow = new FrameLayout(act);
        miniWindow.setBackground(new MetalPanelDrawable(act, MetalPanelDrawable.SUNKEN, 8, store.getSettings().uiAccent));
        miniWindow.setPadding(ProTheme.dpi(act, 10), 0, ProTheme.dpi(act, 10), 0);
        miniText = ProPages.label(act, "", 14f, 0xFFFFFFFF, 0f);
        miniText.setSingleLine(true);
        miniText.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
        miniText.setMarqueeRepeatLimit(-1);
        miniText.setHorizontallyScrolling(true);
        miniText.setSelected(true);
        miniWindow.addView(miniText, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ProTheme.dpi(act, 38), 1f);
        // tlp.leftMargin = ProTheme.dpi(act, 8);
        tlp.leftMargin = ProTheme.dpi(act, 2);
        tlp.rightMargin = ProTheme.dpi(act, 8);
        // miniStrip.addView(miniText, tlp);
        miniStrip.addView(miniWindow, tlp);
        // 2026-12-11: the two buttons touch ("No space. Just stick rows of buttons together."). Old:
        // miniPlay = new ProPlayerViews.IconButton(act, "play_arrow", 38, 22, act.getString(R.string.player_play));
        // miniNext = new ProPlayerViews.IconButton(act, "skip_next", 38, 20, act.getString(R.string.player_next));
        // 2026-12-14: one play/pause symbol (owner: "Make that play button a play/pause." "(symbol)"). Old:
        // miniPlay = new ProPlayerViews.IconButton(act, "play_arrow", 38, 22, act.getString(R.string.player_play)).flush();
        miniPlay = new ProPlayerViews.IconButton(act, "play_pause", 38, 22, act.getString(R.string.player_play)).flush();
        miniNext = new ProPlayerViews.IconButton(act, "skip_next", 38, 20, act.getString(R.string.player_next)).flush();
        miniPlay.setOnClickListener(v -> PlayerEngine.get(act).togglePlay());
        miniNext.setOnClickListener(v -> PlayerEngine.get(act).next());
        miniStrip.addView(miniPlay);
        // 2026-12-13: Next was taken off ("Can we have just a play/pause button there instead of
        // both?") and put back ("It's a play/pause and a next track button. My bad. Those are good.").
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        // nlp.leftMargin = ProTheme.dpi(act, 6);
        miniStrip.addView(miniNext, nlp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = side + ProTheme.dpi(act, 4);
        lp.rightMargin = side + ProTheme.dpi(act, 4);
        lp.topMargin = ProTheme.dpi(act, 2);
        lp.bottomMargin = ProTheme.dpi(act, 2);
        miniStrip.setVisibility(View.GONE);
        shell.addView(miniStrip, lp);
    }

    private void syncMiniStrip() {
        if (miniStrip == null || tabs == null) return;
        PlayerEngine pe = PlayerEngine.peek();
        int state = pe == null ? PlayerEngine.IDLE : pe.state();
        boolean localSession = state == PlayerEngine.PLAYING || state == PlayerEngine.PAUSED
                || state == PlayerEngine.PREPARING;
        boolean show = localSession && pe.hasTrack() && currentTab() != EqStore.PRO_TAB_PLAYER
                && currentTab() != EqStore.PRO_TAB_PODCASTS && !playerPage.controlsExternalPlayback();
        if (show && state == PlayerEngine.PAUSED) {
            String playingPackage = KokerMediaListenerService.getActivePlayingPackage(act);
            show = playingPackage == null || act.getPackageName().equals(playingPackage);
        }
        miniStrip.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        int accent = store.getSettings().uiAccent;
        PlayerQueue.Track t = pe.current();
        miniBg.setAccent(accent);
        // miniArt.setAccent(accent);
        // miniArt.setArt(pe.art(), t != null && t.radio);
        String title = t == null ? "" : t.title;
        String who = t == null ? "" : (t.radio ? t.genre : t.artist);
        // miniText.setAccent(accent);
        miniText.setText(who == null || who.isEmpty() ? title : title + "  —  " + who);
        boolean playing = pe.isPlaying() || pe.state() == PlayerEngine.PREPARING;
        // 2026-12-14: the symbol stays play/pause; only the spoken label changes. Old:
        // miniPlay.setIcon(playing ? "pause" : "play_arrow",
        //         act.getString(playing ? R.string.player_pause : R.string.player_play));
        miniPlay.setIcon("play_pause", act.getString(playing ? R.string.player_pause : R.string.player_play));
        miniPlay.setAccent(accent);
        miniPlay.setLit(playing);
        miniNext.setAccent(accent);
    }

    boolean hasAudioPermission() {
        return act.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    // ---------------------------------------------------------------------------------------------
    // Shared edit helpers (same order the deck uses)
    // ---------------------------------------------------------------------------------------------

    interface Edit { void apply(EqStore.EqPreset p); }

    /** One-shot change: undo point, edit the working sound, update the service, redraw. */
    boolean clickEdit(Edit e) {
        EqStore.EqPreset p = store.getActivePreset();
        if (p == null) return false;
        if (store.getSettings().presetLocked) {
            host.showLockedToast();
            host.refreshAllUi(false);
            return false;
        }
        host.pushUndo(p);
        e.apply(p);
        host.resetMorphPadBase();
        if (!store.updateWorkingPreset(p)) return false;
        engine.applyCurrent();
        EqService.startOrRefresh(act);
        host.refreshAllUi(true);
        return true;
    }

    boolean resetPreset() {
        EqStore.EqPreset previous = store.getActivePreset();
        if (previous == null) return false;
        if (store.getSettings().presetLocked) {
            host.showLockedToast();
            return false;
        }
        host.pushUndo(previous);
        if (!store.resetActivePreset()) return false;
        host.resetMorphPadBase();
        engine.applySelectedPreset();
        EqService.startOrRefresh(act);
        host.refreshAllUi(true);
        return true;
    }

    /** Live step of a drag. Returns the preset, or null when locked. */
    EqStore.EqPreset dragStep(Edit e) {
        EqStore.EqPreset p = store.getActivePreset();
        if (p == null) return null;
        if (store.getSettings().presetLocked) {
            host.showLockedToast();
            return null;
        }
        host.beginDrag(p);
        e.apply(p);
        engine.applyCurrent();
        return p;
    }

    void dragFinished() {
        host.commitDrag();
        host.refreshAllUi(false);
    }

    void pickPreset(EqStore.EqPreset item) {
        EqStore.EqPreset cur = store.getActivePreset();
        if (cur != null && cur.id.equals(item.id)) return;
        host.clearUndo();
        host.resetMorphPadBase();
        store.setActivePreset(item.id);
        engine.applySelectedPreset();
        EqService.startOrRefresh(act);
        host.refreshAllUi(true);
    }

    void toggleFavorite(EqStore.EqPreset item) {
        item.favorite = !item.favorite;
        if (!store.addOrUpdatePreset(item)) host.showLockedToast();
        host.refreshAllUi(false);
    }

    void togglePower() {
        store.updateSettings(s -> s.eqEnabled = !s.eqEnabled);
        engine.triggerSmoothRamp();
        EqService.startOrRefresh(act);
        host.refreshAllUi(false);
    }

    // ---------------------------------------------------------------------------------------------
    // Menus and dialogs
    // ---------------------------------------------------------------------------------------------

    private static final int M_POWER = 1, M_UNDO = 2, M_REDO = 3, M_AB = 4, M_ACCENT = 5,
            M_ADVANCED = 6, M_TOOLS = 7;
    /** 2026-12-08: Licenses and credits. */
    private static final int M_LICENSES = 8;
    /** 2026-12-11: playlist text size. */
    private static final int M_TEXT_SIZE = 9;
    /** 2026-12-11: push-to-talk loudspeaker (experiment). */
    private static final int M_LOUDSPEAKER = 10;
    /** 2026-12-13: Google Play subscription. */
    private static final int M_SUBSCRIPTION = 11;
    private static final int M_NOISE_ALIGNMENT = 12;

    private void showOverflow(View anchor) {
        PopupMenu pm = new PopupMenu(act, anchor, Gravity.END);
        Menu m = pm.getMenu();
        EqStore.Settings s = store.getSettings();
        m.add(0, M_POWER, 0, s.eqEnabled ? R.string.pro_menu_eq_off : R.string.pro_menu_eq_on);
        m.add(0, M_UNDO, 1, R.string.pro_menu_undo).setEnabled(host.canUndo());
        m.add(0, M_REDO, 2, R.string.pro_menu_redo).setEnabled(host.canRedo());
        m.add(0, M_AB, 3, R.string.pro_menu_ab);
        m.add(0, M_ACCENT, 4, R.string.pro_menu_accent);
        m.add(0, M_ADVANCED, 5, R.string.pro_menu_advanced);
        m.add(0, M_TOOLS, 6, R.string.pro_menu_tools);
        // 2026-12-11: Playlist text size sits above Licenses and credits. Old:
        // m.add(0, M_LICENSES, 7, R.string.pro_menu_licenses);
        m.add(0, M_TEXT_SIZE, 7, R.string.player_text_size);
        // 2026-12-11: Loudspeaker (test) above Licenses and credits. Old:
        // m.add(0, M_LICENSES, 8, R.string.pro_menu_licenses);
        m.add(0, M_LOUDSPEAKER, 8, R.string.loudspeaker_title);
        // 2026-12-13: Subscription above Licenses and credits. Old:
        // m.add(0, M_LICENSES, 9, R.string.pro_menu_licenses);
        m.add(0, M_NOISE_ALIGNMENT, 9, R.string.noise_experiment_title);
        m.add(0, M_SUBSCRIPTION, 10, R.string.pro_menu_subscription);
        m.add(0, M_LICENSES, 11, R.string.pro_menu_licenses);
        pm.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case M_POWER: togglePower(); return true;
                case M_UNDO: host.undo(); return true;
                case M_REDO: host.redo(); return true;
                case M_AB:
                    engine.cycleCompareMode();
                    EqService.startOrRefresh(act);
                    host.refreshAllUi(false);
                    return true;
                case M_ACCENT: showAccentPicker(); return true;
                case M_ADVANCED: host.setAdvancedShown(true); return true;
                case M_TOOLS: host.openDrawer(); return true;
                case M_LICENSES: LicensesDialog.show(act); return true;
                case M_SUBSCRIPTION: SubscriptionDialog.show(act); return true;
                case M_TEXT_SIZE: playerPage.showPlaylistTextSize(); return true;
                case M_LOUDSPEAKER: LoudspeakerDialog.show(act, store.getSettings().uiAccent); return true;
                case M_NOISE_ALIGNMENT: NoiseAlignmentDialog.show(act, store.getSettings().uiAccent, host::requestAudioPermission); return true;
                default: return false;
            }
        });
        pm.show();
    }

    void showAccentPicker() {
        final AlertDialog[] dlg = new AlertDialog[1];
        LinearLayout grid = new LinearLayout(act);
        grid.setOrientation(LinearLayout.VERTICAL);
        int pad = ProTheme.dpi(act, 18);
        grid.setPadding(pad, pad, pad, pad / 2);
        int cur = store.getSettings().uiAccent;
        LinearLayout row = null;
        final GradientDrawable[] rings = new GradientDrawable[ProTheme.ACCENTS.length];
        for (int i = 0; i < ProTheme.ACCENTS.length; i++) {
            if (i % 5 == 0) {
                row = new LinearLayout(act);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER);
                grid.addView(row);
            }
            final int color = ProTheme.ACCENTS[i];
            View sw = new View(act);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(color);
            gd.setStroke(ProTheme.dpi(act, color == cur ? 3 : 1), color == cur ? 0xFFFFFFFF : 0x55FFFFFF);
            sw.setBackground(gd);
            rings[i] = gd;
            sw.setContentDescription(ProTheme.ACCENT_NAMES[i]);
            sw.setOnClickListener(v -> {
                UiStyle.hapticTick(v, act);
                store.updateSettings(st -> st.uiAccent = color);
                host.refreshAllUi(false);
                if (dlg[0] != null) dlg[0].dismiss();
            });
            int size = ProTheme.dpi(act, 40);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            int m = ProTheme.dpi(act, 7);
            lp.setMargins(m, m, m, m);
            row.addView(sw, lp);
        }

        // Hue slider under the swatches (2026-12-06). Saturation and brightness are fixed
        // (HueSliderView.SAT / VAL), so any hue glows like the mockups. The preview dot and
        // label follow the finger; the accent is saved when the finger lifts.
        LinearLayout hueHead = new LinearLayout(act);
        hueHead.setOrientation(LinearLayout.HORIZONTAL);
        hueHead.setGravity(Gravity.CENTER_VERTICAL);
        hueHead.setPadding(ProTheme.dpi(act, 7), ProTheme.dpi(act, 14), ProTheme.dpi(act, 7), 0);
        final View hueDot = new View(act);
        final GradientDrawable hueDotBg = new GradientDrawable();
        hueDotBg.setShape(GradientDrawable.OVAL);
        hueDotBg.setColor(cur);
        hueDotBg.setStroke(ProTheme.dpi(act, 1), 0x55FFFFFF);
        hueDot.setBackground(hueDotBg);
        int dot = ProTheme.dpi(act, 22);
        hueHead.addView(hueDot, new LinearLayout.LayoutParams(dot, dot));
        final TextView hueLabel = new TextView(act);
        hueLabel.setTextSize(15f);
        hueLabel.setTextColor(0xFFE0E0E0);
        hueLabel.setPadding(ProTheme.dpi(act, 10), 0, 0, 0);
        hueHead.addView(hueLabel);
        grid.addView(hueHead);

        // 2026-12-14: hue, saturation and brightness sliders (owner said yes to "saturation and brightness
        // sliders"). The three share one color; moving one redraws the other two bars. The accent is saved
        // when the finger lifts. Old hue-only slider:
        // final HueSliderView hue = new HueSliderView(act);
        // hue.setHue(HueSliderView.hueOf(cur));
        // hueLabel.setText(act.getString(R.string.pro_accent_hue, Math.round(hue.getHue())));
        // hue.setListener(new HueSliderView.Listener() {
        //     @Override public void onHueChanging(float h, int color) {
        //         hueDotBg.setColor(color);
        //         hueLabel.setText(act.getString(R.string.pro_accent_hue, Math.round(h)));
        //     }
        //     @Override public void onHueChosen(float h, int color) {
        //         onHueChanging(h, color);
        //         UiStyle.hapticTick(hue, act);
        //         store.updateSettings(st -> st.uiAccent = color);
        //         host.refreshAllUi(false);
        //         // The white ring moves off the old swatch (on to one only if the hue lands on it exactly).
        //         for (int i = 0; i < rings.length; i++) {
        //             boolean on = ProTheme.ACCENTS[i] == color;
        //             rings[i].setStroke(ProTheme.dpi(act, on ? 3 : 1), on ? 0xFFFFFFFF : 0x55FFFFFF);
        //         }
        //     }
        // });
        // LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
        //         ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        // hlp.topMargin = ProTheme.dpi(act, 4);
        // grid.addView(hue, hlp);
        final float[] hsv = new float[3];
        android.graphics.Color.colorToHSV(cur, hsv);
        hsv[1] = Math.max(HueSliderView.MIN_SAT, hsv[1]);
        hsv[2] = Math.max(HueSliderView.MIN_VAL, hsv[2]);
        final HueSliderView hue = new HueSliderView(act);
        final HueSliderView satSlider = new HueSliderView(act).mode(HueSliderView.MODE_SAT);
        final HueSliderView valSlider = new HueSliderView(act).mode(HueSliderView.MODE_VAL);
        final HueSliderView[] all = {hue, satSlider, valSlider};
        final TextView satLabel = new TextView(act);
        final TextView valLabel = new TextView(act);
        final Runnable relabel = () -> {
            hueLabel.setText(act.getString(R.string.pro_accent_hue, Math.round(hsv[0])));
            satLabel.setText(act.getString(R.string.pro_accent_saturation, Math.round(hsv[1] * 100)));
            valLabel.setText(act.getString(R.string.pro_accent_brightness, Math.round(hsv[2] * 100)));
        };
        for (HueSliderView v : all) v.setColorParts(hsv[0], hsv[1], hsv[2]);
        relabel.run();
        for (int k = 0; k < all.length; k++) {
            final int part = k;
            final HueSliderView me = all[k];
            me.setListener(new HueSliderView.Listener() {
                @Override public void onHueChanging(float value, int color) {
                    hsv[part] = value;
                    for (HueSliderView other : all) if (other != me) other.setColorParts(hsv[0], hsv[1], hsv[2]);
                    hueDotBg.setColor(color);
                    relabel.run();
                }
                @Override public void onHueChosen(float value, int color) {
                    onHueChanging(value, color);
                    UiStyle.hapticTick(me, act);
                    store.updateSettings(st -> st.uiAccent = color);
                    host.refreshAllUi(false);
                    // The white ring moves off the old swatch (on to one only if the color matches exactly).
                    for (int i = 0; i < rings.length; i++) {
                        boolean on = ProTheme.ACCENTS[i] == color;
                        rings[i].setStroke(ProTheme.dpi(act, on ? 3 : 1), on ? 0xFFFFFFFF : 0x55FFFFFF);
                    }
                }
            });
        }
        // Swatch taps close the dialog, so they need no slider update.
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = ProTheme.dpi(act, 4);
        grid.addView(hue, hlp);
        for (TextView l : new TextView[]{satLabel, valLabel}) {
            l.setTextSize(15f);
            l.setTextColor(0xFFE0E0E0);
            l.setPadding(ProTheme.dpi(act, 7), ProTheme.dpi(act, 8), ProTheme.dpi(act, 7), 0);
        }
        grid.addView(satLabel);
        grid.addView(satSlider, new LinearLayout.LayoutParams(hlp));
        grid.addView(valLabel);
        grid.addView(valSlider, new LinearLayout.LayoutParams(hlp));

        dlg[0] = new AlertDialog.Builder(act)
                .setTitle(R.string.pro_menu_accent)
                .setView(grid)
                // .setNegativeButton(R.string.dialog_cancel, null)
                // "Cancel" read wrong once the hue slider saves on release; the button only closes.
                .setNegativeButton(R.string.pro_dialog_done, null)
                .show();
    }

    interface FloatSink { void accept(float v); }

    /** Small dialog with a slider, used by the Bass, Treble and Compressor card values. */
    void showValueDialog(String title, float min, float max, float step, float current,
                         final boolean dbUnits, final FloatSink sink) {
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = ProTheme.dpi(act, 20);
        box.setPadding(pad, pad / 2, pad, 0);
        final TextView val = new TextView(act);
        val.setTextSize(22f);
        val.setGravity(Gravity.CENTER);
        val.setTextColor(ProTheme.lighten(store.getSettings().uiAccent, 0.3f));
        box.addView(val);
        final SeekBar sb = new SeekBar(act);
        final int steps = Math.round((max - min) / step);
        sb.setMax(steps);
        sb.setProgress(Math.round((Math.max(min, Math.min(max, current)) - min) / step));
        final float[] out = new float[]{current};
        SeekBar.OnSeekBarChangeListener l = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int prog, boolean fromUser) {
                out[0] = min + prog * step;
                val.setText(dbUnits ? String.format(Locale.US, "%+.1f dB", out[0])
                        : String.format(Locale.US, "%d%%", Math.round(out[0])));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        };
        sb.setOnSeekBarChangeListener(l);
        l.onProgressChanged(sb, sb.getProgress(), false);
        box.addView(sb);
        new AlertDialog.Builder(act)
                .setTitle(title)
                .setView(box)
                .setPositiveButton(R.string.pro_dialog_set, (d, w) -> sink.accept(out[0]))
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    // ---------------------------------------------------------------------------------------------
    // Background: near-black with a faint brushed grain, as in the mockups
    // ---------------------------------------------------------------------------------------------

    private static final class ShellBackground extends Drawable {
        private final Paint grain = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        ShellBackground() {
            grain.setShader(ProTheme.brushedShader());
            grain.setAlpha(70);
        }

        @Override
        public void draw(Canvas c) {
            c.drawColor(ProTheme.BG);
            c.drawRect(getBounds(), grain);
        }

        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter cf) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
