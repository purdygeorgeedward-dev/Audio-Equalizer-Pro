package com.buddyapps.kokerqualizer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Licenses and credits screen (2026-12-08).
 *
 * Shows the app's NOTICE (credits: Kokerqualizer by StallionNz, Material Symbols, Radio Browser,
 * Butterchurn (MIT, added to NOTICE 2026-12-11),
 * Google Play Billing Library and its dependencies (added to NOTICE 2026-12-13),
 * preset provenance) followed by the full Apache License 2.0, as section 4 of that licence asks
 * for redistributed copies. The texts are res/raw copies of the repository's NOTICE and LICENSE;
 * CI checks that the copies match.
 */
final class LicensesDialog {
    private LicensesDialog() {}

    static void show(Activity act) {
        if (act == null || act.isFinishing()) return;
        int accent = ProTheme.accent(act);
        int pad = ProTheme.dpi(act, 18);

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad / 2, pad, pad);

        TextView about = new TextView(act);
        about.setText(act.getString(R.string.licenses_intro, versionName(act)));
        about.setTextColor(ProTheme.TEXT);
        about.setTextSize(14f);
        about.setPadding(0, 0, 0, pad / 2);
        col.addView(about);

        col.addView(heading(act, act.getString(R.string.licenses_credits), accent));
        col.addView(body(act, readRaw(act, R.raw.notice)));
        col.addView(heading(act, act.getString(R.string.licenses_apache), accent));
        col.addView(body(act, readRaw(act, R.raw.license_apache)));

        ScrollView sv = new ScrollView(act);
        sv.addView(col, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(act, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.licenses_title)
                .setView(sv)
                .setPositiveButton(R.string.licenses_close, null)
                .show();
    }

    private static TextView heading(Activity act, String text, int accent) {
        TextView t = new TextView(act);
        t.setText(text);
        t.setTextColor(accent);
        t.setTextSize(15f);
        t.setTypeface(ProTheme.FACE_MEDIUM);
        t.setPadding(0, ProTheme.dpi(act, 14), 0, ProTheme.dpi(act, 6));
        return t;
    }

    private static TextView body(Activity act, String text) {
        TextView t = new TextView(act);
        t.setText(text);
        t.setTextColor(ProTheme.TEXT_DIM);
        t.setTextSize(11.5f);
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextIsSelectable(true);
        return t;
    }

    private static String versionName(Activity act) {
        try {
            PackageInfo info = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
            return info.versionName != null ? info.versionName : "";
        } catch (Exception e) {
            return "";
        }
    }

    static String readRaw(Activity act, int id) {
        StringBuilder sb = new StringBuilder();
        try (InputStream in = act.getResources().openRawResource(id);
             BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        } catch (Exception e) {
            KokerLog.w("Licenses", "could not read a bundled licence text: " + e);
        }
        return sb.toString();
    }
}
