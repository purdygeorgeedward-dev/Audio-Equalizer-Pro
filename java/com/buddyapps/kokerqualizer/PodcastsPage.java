package com.buddyapps.kokerqualizer;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Handler;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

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
    private int request;
    private boolean destroyed;
    private int accent;
    private final LinearLayout root;
    private final ArrayAdapter<String> adapter;
    private final TextView heading, empty, position, showsButton, addButton, options, back, play, forward;

    PodcastsPage(Context ctx, PlayerEngine engine, Executor io, Handler main, int accent,
                 java.util.function.Consumer<PlayerQueue.Track> playEpisode) {
        this.ctx = ctx;
        this.engine = engine;
        store = engine.store();
        this.io = io;
        this.main = main;
        this.accent = accent;
        shows = store.loadPodcastSubscriptions();

        root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        heading = ProPages.label(ctx, "", 17f, ProTheme.TEXT, 0f);
        heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heading.setAccessibilityHeading(true);
        root.addView(heading, ProPages.fullWidth(ctx, 2));

        LinearLayout toolbar = new LinearLayout(ctx);
        showsButton = button(toolbar, R.string.podcasts_shows, v -> showSubscriptions());
        addButton = button(toolbar, R.string.podcasts_add, v -> addFeed());
        options = button(toolbar, R.string.podcasts_options, this::feedOptions);
        root.addView(toolbar, ProPages.fullWidth(ctx, 4));

        ListView list = new ListView(ctx);
        adapter = new ArrayAdapter<String>(ctx, android.R.layout.simple_list_item_1, rows) {
            @Override public View getView(int index, View convertView, ViewGroup parent) {
                TextView row = (TextView) super.getView(index, convertView, parent);
                row.setTextColor(ProTheme.TEXT);
                row.setTextSize(14f);
                row.setMaxLines(3);
                row.setEllipsize(android.text.TextUtils.TruncateAt.END);
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, row, index, id) -> {
            if (selectedFeed == null) openFeed(addresses.get(index));
            else playEpisode.accept(episodes.get(index));
        });
        empty = ProPages.label(ctx, "", 14f, ProTheme.TEXT_DIM, 0f);
        empty.setSingleLine(false);
        empty.setGravity(Gravity.CENTER);
        root.addView(empty, ProPages.fullWidth(ctx, 10));
        list.setEmptyView(empty);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        position = ProPages.label(ctx, "", 13f, ProTheme.TEXT_DIM, 0f);
        position.setEllipsize(android.text.TextUtils.TruncateAt.END);
        root.addView(position, ProPages.fullWidth(ctx, 2));
        LinearLayout transport = new LinearLayout(ctx);
        back = button(transport, R.string.podcasts_back, v -> engine.previous());
        play = button(transport, R.string.player_play, v -> engine.togglePlay());
        forward = button(transport, R.string.podcasts_forward, v -> engine.next());
        root.addView(transport, ProPages.fullWidth(ctx, 4));

        showSubscriptions();
        syncPlayback();
    }

    View view() { return root; }

    private TextView button(LinearLayout row, int label, View.OnClickListener action) {
        TextView button = ProWidgets.metalButton(ctx, null, ctx.getString(label), accent, 12f, 8);
        button.setMinHeight(ProTheme.dpi(ctx, 44));
        button.setOnClickListener(action);
        row.addView(button, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return button;
    }

    void syncAccent(int accent) {
        this.accent = accent;
        for (TextView button : new TextView[]{showsButton, addButton, options, back, play, forward}) {
            ProWidgets.tintButton(button, accent, 0.25f);
        }
    }

    void syncPlayback() {
        boolean hasEpisode = engine.onPodcast();
        position.setText(hasEpisode ? ctx.getString(R.string.podcasts_position, engine.current().title,
                PlayerQueue.time(engine.positionMs()), PlayerQueue.time(engine.durationMs())) : "");
        if (hasEpisode && engine.state() == PlayerEngine.ERROR) position.setText(engine.error());
        position.setVisibility(hasEpisode ? View.VISIBLE : View.GONE);
        back.setVisibility(hasEpisode ? View.VISIBLE : View.GONE);
        play.setVisibility(hasEpisode ? View.VISIBLE : View.GONE);
        forward.setVisibility(hasEpisode ? View.VISIBLE : View.GONE);
        play.setText(engine.isPlaying() ? R.string.player_pause : R.string.player_play);
    }

    private void showSubscriptions() {
        request++;
        selectedFeed = null;
        addresses.clear();
        addresses.addAll(shows.keySet());
        rows.clear();
        rows.addAll(shows.values());
        heading.setText(R.string.podcasts_title);
        empty.setText(R.string.podcasts_empty);
        showsButton.setVisibility(View.GONE);
        options.setVisibility(View.GONE);
        adapter.notifyDataSetChanged();
    }

    private void openFeed(String address) {
        selectedFeed = address;
        showsButton.setVisibility(View.VISIBLE);
        options.setVisibility(shows.containsKey(address) ? View.VISIBLE : View.GONE);
        heading.setText(shows.containsKey(address) ? shows.get(address) : ctx.getString(R.string.podcasts_title));
        empty.setText(R.string.player_loading);
        rows.clear();
        episodes = new ArrayList<>();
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
                    return;
                }
                shows.put(address, feed.title);
                store.savePodcastSubscriptions(shows);
                options.setVisibility(View.VISIBLE);
                heading.setText(feed.title);
                episodes = feed.episodes;
                for (PlayerQueue.Track episode : episodes) {
                    long saved = store.podcastPosition(episode.podcastId);
                    rows.add(saved == 0 ? episode.title : ctx.getString(R.string.podcasts_resume_row,
                            episode.title, PlayerQueue.time(saved)));
                }
                adapter.notifyDataSetChanged();
            });
        });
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
                    if (!address.isEmpty()) openFeed(address);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void feedOptions(View anchor) {
        String address = selectedFeed;
        if (address == null) return;
        PopupMenu menu = new PopupMenu(ctx, anchor);
        menu.getMenu().add(0, 1, 0, R.string.player_refresh);
        if (shows.containsKey(address)) menu.getMenu().add(0, 2, 1, R.string.podcasts_unsubscribe);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) openFeed(address);
            else {
                shows.remove(address);
                store.savePodcastSubscriptions(shows);
                showSubscriptions();
            }
            return true;
        });
        menu.show();
    }

    void destroy() {
        destroyed = true;
        request++;
    }
}
