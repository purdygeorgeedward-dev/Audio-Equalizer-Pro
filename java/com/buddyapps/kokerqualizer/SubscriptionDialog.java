package com.buddyapps.kokerqualizer;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Subscription screen (2026-12-13), ⋮ > Subscription.
 *
 * Shows whether this Google account has the subscription, the two plans with the prices Play
 * reports (monthly $1.99, yearly $19.99 as set in the Play Console), a metal Subscribe button for
 * each, Restore purchases, and Manage subscription (Play's own page, where it can be cancelled;
 * Play asks apps to link it from settings). The renewal note under the plans is the disclosure Play
 * expects next to a subscribe button. See {@link ProSubscription}.
 *
 * 2026-12-13: locked form ({@link #showLocked}) for the all-or-nothing gate in {@link ProPaywall}:
 * own title and line, can't be closed; Close app or Back leaves the app.
 */
final class SubscriptionDialog implements ProSubscription.Listener {
    private final Activity act;
    private final ProSubscription sub;
    private final int accent;
    private final AlertDialog dialog;
    private final boolean locked;
    private final TextView status, error, monthlyPrice, yearlyPrice;
    private final TextView monthlyBuy, yearlyBuy, restore, manage;

    static void show(Activity act) {
        if (act == null || act.isFinishing()) return;
        // 2026-12-13 old: new SubscriptionDialog(act).open();
        new SubscriptionDialog(act, false).open();
    }

    /** Locked form: covers the app until Play reports a subscription (2026-12-13). */
    static SubscriptionDialog showLocked(Activity act) {
        SubscriptionDialog d = new SubscriptionDialog(act, true);
        d.open();
        return d;
    }

    boolean isShowing() { return dialog.isShowing(); }

    void dismiss() { if (dialog.isShowing()) dialog.dismiss(); }

    // 2026-12-13 old: private SubscriptionDialog(Activity act) {
    private SubscriptionDialog(Activity act, boolean locked) {
        this.act = act;
        this.locked = locked;
        this.sub = ProSubscription.get(act);
        this.accent = ProTheme.accent(act);
        int pad = ProTheme.dpi(act, 18);

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad / 2, pad, pad);

        if (locked) {
            TextView intro = ProPages.label(act, act.getString(R.string.sub_locked_note), 14f, ProTheme.TEXT, 0);
            intro.setSingleLine(false);
            col.addView(intro, ProPages.fullWidth(act, 0));
        }

        status = ProPages.label(act, "", 15f, ProTheme.TEXT, 0);
        status.setSingleLine(false);
        status.setTypeface(ProTheme.FACE_MEDIUM);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        // 2026-12-13 old: col.addView(status, ProPages.fullWidth(act, 0));
        col.addView(status, ProPages.fullWidth(act, locked ? 10 : 0));

        monthlyPrice = planLabel();
        monthlyBuy = ProWidgets.metalButton(act, null, act.getString(R.string.sub_subscribe), accent, 12, 8);
        monthlyBuy.setOnClickListener(v -> buy(ProSubscription.PLAN_MONTHLY));
        col.addView(planRow(R.string.sub_plan_monthly, monthlyPrice, monthlyBuy), ProPages.fullWidth(act, 14));

        yearlyPrice = planLabel();
        yearlyBuy = ProWidgets.metalButton(act, null, act.getString(R.string.sub_subscribe), accent, 12, 8);
        yearlyBuy.setOnClickListener(v -> buy(ProSubscription.PLAN_YEARLY));
        col.addView(planRow(R.string.sub_plan_yearly, yearlyPrice, yearlyBuy), ProPages.fullWidth(act, 8));

        TextView note = ProPages.label(act, act.getString(R.string.sub_renew_note), 12f, ProTheme.TEXT_DIM, 0);
        note.setSingleLine(false);
        col.addView(note, ProPages.fullWidth(act, 12));

        error = ProPages.label(act, "", 12.5f, accent, 0);
        error.setSingleLine(false);
        error.setVisibility(View.GONE);
        col.addView(error, ProPages.fullWidth(act, 8));

        LinearLayout actions = new LinearLayout(act);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        restore = ProWidgets.metalButton(act, null, act.getString(R.string.sub_restore), accent, 11, 8);
        restore.setOnClickListener(v -> doRestore());
        manage = ProWidgets.metalButton(act, null, act.getString(R.string.sub_manage), accent, 11, 8);
        manage.setOnClickListener(v -> sub.openManage(act));
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        actions.addView(restore, half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half2.leftMargin = ProTheme.dpi(act, 8);
        actions.addView(manage, half2);
        col.addView(actions, ProPages.fullWidth(act, 16));

        ScrollView sv = new ScrollView(act);
        sv.addView(col, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 2026-12-13 old (no locked form):
        // dialog = new AlertDialog.Builder(act, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        //         .setTitle(R.string.sub_title)
        //         .setView(sv)
        //         .setPositiveButton(R.string.sub_close, null)
        //         .create();
        AlertDialog.Builder b = new AlertDialog.Builder(act, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(locked ? R.string.sub_locked_title : R.string.sub_title)
                .setView(sv);
        if (locked) {
            b.setNegativeButton(R.string.sub_close_app, (d, w) -> act.finish());
            b.setCancelable(false);
            b.setOnKeyListener((d, keyCode, ev) -> {
                if (keyCode == android.view.KeyEvent.KEYCODE_BACK
                        && ev.getAction() == android.view.KeyEvent.ACTION_UP) {
                    act.finish();
                    return true;
                }
                return false;
            });
        } else {
            b.setPositiveButton(R.string.sub_close, null);
        }
        dialog = b.create();
        if (locked) dialog.setCanceledOnTouchOutside(false);
        dialog.setOnDismissListener(d -> sub.removeListener(this));
    }

    private void open() {
        sub.addListener(this);
        sync();
        dialog.show();
        sub.refresh();
    }

    @Override
    public void onSubscriptionChanged() {
        if (dialog.isShowing()) sync();
    }

    private TextView planLabel() {
        TextView t = ProPages.label(act, "", 13f, ProTheme.TEXT_DIM, 0);
        t.setSingleLine(false);
        return t;
    }

    private View planRow(int nameRes, TextView price, TextView buy) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int p = ProTheme.dpi(act, 10);
        row.setPadding(p, p, p, p);
        row.setBackground(new MetalPanelDrawable(act, MetalPanelDrawable.SUNKEN, 10, accent));

        LinearLayout text = new LinearLayout(act);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView name = ProPages.label(act, act.getString(nameRes), 15f, ProTheme.TEXT, 0);
        name.setTypeface(ProTheme.FACE_MEDIUM);
        text.addView(name);
        text.addView(price);
        row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(buy, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private void buy(String plan) {
        if (!sub.subscribe(act, plan)) sync();
    }

    private void doRestore() {
        restore.setEnabled(false);
        sub.restore(() -> {
            restore.setEnabled(true);
            if (!dialog.isShowing()) return;
            sync();
            KokerStatus.show(act, sub.isSubscribed() ? R.string.sub_restored : R.string.sub_restore_none);
        });
    }

    private void sync() {
        int s = sub.state();
        boolean subscribed = s == ProSubscription.STATE_SUBSCRIBED;
        switch (s) {
            case ProSubscription.STATE_SUBSCRIBED: status.setText(R.string.sub_status_active); break;
            case ProSubscription.STATE_PENDING: status.setText(R.string.sub_status_pending); break;
            case ProSubscription.STATE_NOT_SUBSCRIBED: status.setText(R.string.sub_status_none); break;
            case ProSubscription.STATE_UNAVAILABLE: status.setText(R.string.sub_status_unavailable); break;
            default: status.setText(R.string.sub_status_checking); break;
        }
        status.setTextColor(subscribed ? accent : ProTheme.TEXT);

        String m = sub.priceFor(ProSubscription.PLAN_MONTHLY);
        String y = sub.priceFor(ProSubscription.PLAN_YEARLY);
        monthlyPrice.setText(m != null ? act.getString(R.string.sub_price_month, m) : act.getString(R.string.sub_price_unknown));
        yearlyPrice.setText(y != null ? act.getString(R.string.sub_price_year, y) : act.getString(R.string.sub_price_unknown));

        // Subscribed: Play's own page changes or cancels the plan, so the Subscribe buttons go.
        boolean canBuy = !subscribed && s != ProSubscription.STATE_PENDING;
        monthlyBuy.setVisibility(canBuy && m != null ? View.VISIBLE : View.GONE);
        yearlyBuy.setVisibility(canBuy && y != null ? View.VISIBLE : View.GONE);

        String err = sub.lastError();
        error.setText(err);
        error.setVisibility(err.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
