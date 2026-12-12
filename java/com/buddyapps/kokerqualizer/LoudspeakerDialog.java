package com.buddyapps.kokerqualizer;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 2026-12-11: push-to-talk loudspeaker (experiment), opened from the ⋮ menu. The microphone is
 * live only while the button is held and stops the moment it is let go.
 */
final class LoudspeakerDialog {
    static final int REQ_MIC = 104;
    private static final String PREFS = "loudspeaker_prefs";

    private LoudspeakerDialog() {}

    static void show(Activity act, int accent) {
        final LoudspeakerEngine eng = LoudspeakerEngine.get(act);
        int pad = ProTheme.dpi(act, 18);
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, pad / 2);

        TextView note = new TextView(act);
        note.setText(R.string.loudspeaker_note);
        note.setTextSize(14f);
        box.addView(note);

        CheckBox fb = new CheckBox(act);
        fb.setText(R.string.loudspeaker_feedback);
        fb.setChecked(eng.feedbackReduction());
        fb.setOnCheckedChangeListener((v, on) -> eng.setFeedbackReduction(on));
        LinearLayout.LayoutParams fbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fbLp.topMargin = pad / 2;
        box.addView(fb, fbLp);

        final TextView hold = UiStyle.makePill(act, act.getString(R.string.loudspeaker_hold), false, accent);
        hold.setTextSize(20f);
        hold.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams holdLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ProTheme.dpi(act, 120));
        holdLp.topMargin = pad;
        box.addView(hold, holdLp);

        eng.setListener((live, error) -> {
            hold.setText(live ? R.string.loudspeaker_live : R.string.loudspeaker_hold);
            UiStyle.stylePill(act, hold, live, accent);
            if (error != null) {
                KokerStatus.showLong(act, act.getString(R.string.loudspeaker_failed, error));
            }
        });

        hold.setOnTouchListener((v, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (!micAllowed(act)) {
                        askMic(act);
                        return true;
                    }
                    v.setPressed(true);
                    eng.start();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    eng.stop();
                    return true;
                default:
                    return true;
            }
        });

        AlertDialog d = new AlertDialog.Builder(act)
                .setTitle(R.string.loudspeaker_title)
                .setView(box)
                .setNegativeButton(R.string.loudspeaker_close, null)
                .create();
        d.setOnDismissListener(x -> {
            eng.stop();
            eng.setListener(null);
        });
        d.show();
    }

    private static boolean micAllowed(Activity act) {
        return act.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    /** First use: the system prompt. After a permanent no, point to Settings instead. */
    private static void askMic(Activity act) {
        SharedPreferences p = act.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean asked = p.getBoolean("mic_asked", false);
        if (asked && !act.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
            KokerStatus.showLong(act, R.string.loudspeaker_mic_settings);
            return;
        }
        p.edit().putBoolean("mic_asked", true).apply();
        act.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
    }
}
