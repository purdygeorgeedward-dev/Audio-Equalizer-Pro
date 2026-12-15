package com.buddyapps.kokerqualizer;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 2026-12-15: shows the error saved by {@link CrashLog} on the launch after a crash. Built from plain
 * Android views only, with nothing from the rest of the app, so it still opens when the app's own
 * start-up is what crashes. Copy puts the whole report on the clipboard; Open app removes the report
 * and starts the app.
 */
public class CrashReportActivity extends Activity {
    private static final int ORANGE = 0xFFFF931F;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String text = CrashLog.read(this);
        if (text == null) { openApp(); return; }
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B0B0B);
        root.setPadding(pad, pad * 2, pad, pad);
        root.setFitsSystemWindows(true);

        TextView title = new TextView(this);
        title.setText(R.string.crash_report_title);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView note = new TextView(this);
        note.setText(R.string.crash_report_note);
        note.setTextColor(0xFFDDDDDD);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        note.setPadding(0, pad / 2, 0, pad / 2);
        root.addView(note);

        TextView body = new TextView(this);
        body.setText(text);
        body.setTextColor(0xFFFFFFFF);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextIsSelectable(true);
        body.setPadding(pad / 2, pad / 2, pad / 2, pad / 2);
        // Lines wrap (no sideways scrolling) so one screenshot shows each line whole.
        ScrollView scroll = new ScrollView(this);
        GradientDrawable box = new GradientDrawable();
        box.setColor(0xFF1A1A1A);
        box.setStroke((int) (1 * d), 0xFF444444);
        scroll.setBackground(box);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, pad, 0, 0);
        Button copy = button(getString(R.string.crash_report_copy), d);
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Audio Everything Pro crash", text));
            // The app's tests allow toasts only through KokerStatus; this screen uses no app classes, so the button says it.
            copy.setText(R.string.crash_report_copied);
        });
        Button open = button(getString(R.string.crash_report_open), d);
        open.setOnClickListener(v -> { CrashLog.clear(this); openApp(); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (52 * d), 1f);
        lp.setMargins((int) (4 * d), 0, (int) (4 * d), 0);
        row.addView(copy, lp);
        row.addView(open, new LinearLayout.LayoutParams(lp));
        root.addView(row);
        setContentView(root);
    }

    private Button button(String label, float d) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        b.setTextColor(0xFF000000);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ORANGE);
        bg.setCornerRadius(6 * d);
        b.setBackground(bg);
        return b;
    }

    private void openApp() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
