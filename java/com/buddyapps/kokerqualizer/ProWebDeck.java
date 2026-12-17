package com.buddyapps.kokerqualizer;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** The Web selector, not a player or an embedded browser. */
final class ProWebDeck {
    private static final int[] GROUPS = {
        R.string.web_deck_starters, R.string.web_deck_music, R.string.web_deck_radio,
        R.string.web_deck_podcasts, R.string.web_deck_movies, R.string.web_deck_free_video,
        R.string.web_deck_creators, R.string.web_deck_sports, R.string.web_deck_international,
        R.string.web_deck_specialty
    };

    private final Activity activity;
    private final LinearLayout view;
    private final TextView back;
    private final TextView status;
    private final TextView access;
    private final ListView list;
    private final Rows rows = new Rows();
    private int accent;

    ProWebDeck(Activity activity, int accent, Runnable showPlayer, Runnable openMediaAccess) {
        this.activity = activity;
        this.accent = accent;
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
        search.setHint(activity.getString(R.string.web_deck_search, WebDeckSites.ALL.size()));
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setMinHeight(dp(48));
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

        list = new ListView(activity);
        list.setDivider(null);
        list.setItemsCanFocus(false);
        list.setAdapter(rows);
        list.setOnItemClickListener((parent, row, position, id) -> {
            Object item = rows.getItem(position);
            if (item instanceof WebDeckSites.Site) open(((WebDeckSites.Site) item).url);
        });
        view.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        // Do not focus the search box or open its keyboard just by entering this lower deck.
        view.setFocusableInTouchMode(true);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                rows.setSites(WebDeckSites.search(s.toString()));
                list.setSelection(0);
            }
            @Override public void afterTextChanged(Editable e) {}
        });
        rows.setSites(WebDeckSites.ALL);
    }

    View view() { return view; }

    void setAccent(int color) {
        if (accent == color) return;
        accent = color;
        ProPages.tintFrame(view, color);
        ProWidgets.tintButton(back, color, 0);
        ProWidgets.tintButton(access, color, 0);
        rows.notifyDataSetChanged();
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
            Toast.makeText(activity, R.string.web_deck_no_browser, Toast.LENGTH_SHORT).show();
        }
    }

    private final class Rows extends BaseAdapter {
        private final List<Object> entries = new ArrayList<>();

        void setSites(List<WebDeckSites.Site> sites) {
            entries.clear();
            int previous = -1;
            for (WebDeckSites.Site site : sites) {
                if (site.group != previous) {
                    entries.add(GROUPS[site.group]);
                    previous = site.group;
                }
                entries.add(site);
            }
            if (sites.isEmpty()) entries.add(R.string.web_deck_no_matches);
            notifyDataSetChanged();
        }

        @Override public int getCount() { return entries.size(); }
        @Override public Object getItem(int position) { return entries.get(position); }
        @Override public long getItemId(int position) { return position; }
        @Override public boolean areAllItemsEnabled() { return false; }
        @Override public boolean isEnabled(int position) { return getItem(position) instanceof WebDeckSites.Site; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int position) { return isEnabled(position) ? 1 : 0; }

        @Override public View getView(int position, View recycled, ViewGroup parent) {
            Object item = getItem(position);
            if (item instanceof Integer) {
                TextView heading = recycled instanceof TextView ? (TextView) recycled
                        : ProPages.label(activity, "", 14f, accent, 0.03f);
                heading.setText((Integer) item);
                heading.setTextColor(accent);
                heading.setPadding(dp(10), dp(13), dp(10), dp(5));
                heading.setAccessibilityHeading(true);
                return heading;
            }
            WebDeckSites.Site site = (WebDeckSites.Site) item;
            SiteRow row = recycled instanceof SiteRow ? (SiteRow) recycled : new SiteRow(activity);
            row.name.setText(site.name);
            row.host.setText(Uri.parse(site.url).getHost());
            return row;
        }
    }

    private final class SiteRow extends LinearLayout {
        final TextView name;
        final TextView host;

        SiteRow(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setPadding(dp(12), dp(6), dp(12), dp(6));
            setMinimumHeight(dp(48));
            setGravity(android.view.Gravity.CENTER_VERTICAL);
            name = ProPages.label(context, "", 16f, ProTheme.TEXT, 0);
            name.setSingleLine(false);
            host = ProPages.label(context, "", 12f, ProTheme.TEXT_DIM, 0);
            host.setSingleLine(false);
            addView(name, ProPages.fullWidth(context, 0));
            addView(host, ProPages.fullWidth(context, 0));
        }
    }
}
