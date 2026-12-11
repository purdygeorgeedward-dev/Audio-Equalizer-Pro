package com.buddyapps.kokerqualizer;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/** Search and play/add local audio without replacing the current queue. */
final class PlaylistSearchDialog {
    interface Choice { void choose(PlayerQueue.Track track, boolean play); }
    private final Activity act;
    private final Executor io;
    private final Supplier<List<PlayerQueue.Track>> queue;
    private final Choice choice;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AlertDialog dialog;
    private final EditText field;
    private final TextView status, permission;
    private final ArrayAdapter<String> adapter;
    private List<PlayerQueue.Track> library;
    private List<PlayerQueue.Track> results = new ArrayList<>();
    private volatile int generation;

    PlaylistSearchDialog(Activity act, int accent, Executor io,
                         Supplier<List<PlayerQueue.Track>> queue,
                         Choice choice, Runnable requestPermission, Runnable onClose) {
        this.act = act;
        this.io = io;
        this.queue = queue;
        this.choice = choice;
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        int p = ProTheme.dpi(act, 16);
        col.setPadding(p, 0, p, p);
        field = new EditText(act);
        field.setSingleLine(true);
        field.setHint(R.string.player_search_music_hint);
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        col.addView(field, ProPages.fullWidth(act, 2));
        permission = ProWidgets.metalButton(act, null, act.getString(R.string.player_search_enable_music), accent, 12, 8);
        permission.setOnClickListener(v -> requestPermission.run());
        col.addView(permission, ProPages.fullWidth(act, 4));
        status = ProPages.label(act, "", 13f, ProTheme.TEXT_DIM, 0);
        status.setSingleLine(false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        col.addView(status, ProPages.fullWidth(act, 3));

        ListView list = new ListView(act);
        adapter = new ArrayAdapter<>(act, android.R.layout.simple_list_item_1);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, at, id) -> {
            if (at < results.size()) select(results.get(at));
        });
        int height = Math.max(120, Math.min(350, act.getResources().getConfiguration().screenHeightDp / 2));
        col.addView(list, new LinearLayout.LayoutParams(-1, ProTheme.dpi(act, height)));
        dialog = new AlertDialog.Builder(act).setTitle(R.string.player_search_music).setView(col)
                .setNegativeButton(android.R.string.cancel, null).create();
        dialog.setOnDismissListener(d -> {
            generation++;
            main.removeCallbacksAndMessages(null);
            onClose.run();
        });
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refresh(); }
            @Override public void afterTextChanged(Editable e) {}
        });
        field.setOnEditorActionListener((v, id, event) -> {
            if (id != android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) return false;
            android.view.inputmethod.InputMethodManager keyboard =
                    (android.view.inputmethod.InputMethodManager) act.getSystemService(Activity.INPUT_METHOD_SERVICE);
            if (keyboard != null) keyboard.hideSoftInputFromWindow(field.getWindowToken(), 0);
            return true;
        });
    }

    void show() {
        dialog.show();
        field.requestFocus();
        if (dialog.getWindow() != null) dialog.getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        refresh();
    }

    void dismiss() { dialog.dismiss(); }

    void setLibrary(List<PlayerQueue.Track> tracks) {
        library = tracks;
        refresh();
    }

    private void refresh() {
        int request = ++generation;
        main.removeCallbacksAndMessages(null);
        boolean canRead = PlayerLibrary.hasPermission(act);
        permission.setVisibility(canRead ? View.GONE : View.VISIBLE);
        String q = field.getText().toString().trim();
        results = new ArrayList<>();
        adapter.clear();
        status.setText(q.isEmpty() ? R.string.player_search_start : R.string.player_loading);
        if (q.isEmpty()) return;
        final List<PlayerQueue.Track> queued = new ArrayList<>(queue.get());
        final List<PlayerQueue.Track> recorded = canRead ? library : null;
        main.postDelayed(() -> io.execute(() -> {
            if (generation != request) return;
            List<PlayerQueue.Track> found = PlaylistSearch.find(q, queued, recorded);
            main.post(() -> {
                if (!dialog.isShowing() || generation != request) return;
                results = found;
                for (PlayerQueue.Track t : found)
                    adapter.add(t.artist.isEmpty() ? label(t) : label(t) + " · " + t.artist);
                if (found.isEmpty()) status.setText(recorded == null && canRead
                        ? R.string.player_scanning : R.string.player_search_empty);
                else if (found.size() == PlaylistSearch.LIMIT) status.setText(R.string.player_search_limited);
                else status.setText("");
            });
        }), 100);
    }

    private String label(PlayerQueue.Track t) { return t.title.isEmpty() ? t.fileName : t.title; }

    private void select(PlayerQueue.Track t) {
        for (PlayerQueue.Track item : queue.get()) if (item.key().equals(t.key())) {
            dismiss();
            choice.choose(t, true);
            return;
        }
        new AlertDialog.Builder(act).setTitle(label(t))
                .setPositiveButton(R.string.player_play, (d, w) -> { dismiss(); choice.choose(t, true); })
                .setNeutralButton(R.string.player_search_add, (d, w) -> { dismiss(); choice.choose(t, false); })
                .setNegativeButton(android.R.string.cancel, null).show();
    }
}
