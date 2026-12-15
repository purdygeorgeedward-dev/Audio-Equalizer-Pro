package com.buddyapps.kokerqualizer;

import android.app.Activity;
import android.content.Intent;

/**
 * All-or-nothing gate (2026-12-13, owner: "I think it's all or nothing. $1.99 per month (which is
 * cheap) or $19.99 per year. That includes a lot of stuff all in one app.").
 *
 * Every feature needs the subscription. While {@link ProSubscription#hasAccess()} is false, the
 * screen is covered by the subscription screen in its locked form (no Close; Back or Close app
 * leaves), the equalizer service is stopped and the built-in player stops. When Play reports an
 * active subscription the cover goes away by itself. hasAccess() fails open, so nothing locks while
 * Play can't answer or before the product exists in the Play Console.
 */
final class ProPaywall implements ProSubscription.Listener {
    private final Activity act;
    private final ProSubscription sub;
    private SubscriptionDialog cover;

    private ProPaywall(Activity act) {
        this.act = act;
        this.sub = ProSubscription.get(act);
    }

    /** Starts listening; call {@link #check()} from onResume and {@link #detach()} from onDestroy. */
    static ProPaywall attach(Activity act) {
        ProPaywall p = new ProPaywall(act);
        p.sub.addListener(p);
        return p;
    }

    @Override
    public void onSubscriptionChanged() {
        act.runOnUiThread(this::check);
    }

    /** Covers or uncovers the screen to match the subscription. Main thread. */
    void check() {
        if (act.isFinishing() || act.isDestroyed()) return;
        if (sub.hasAccess()) {
            if (cover != null) {
                cover.dismiss();
                cover = null;
            }
            return;
        }
        if (cover == null || !cover.isShowing()) {
            stopEverything();
            cover = SubscriptionDialog.showLocked(act);
        }
    }

    void detach() {
        sub.removeListener(this);
        if (cover != null) cover.dismiss();
        cover = null;
    }

    private void stopEverything() {
        PlayerEngine player = PlayerEngine.peek();
        if (player != null) player.shutdown();
        // 2026-12-15: stopping before the service went foreground crashed the app on update.
        // Old: try { act.stopService(new Intent(act, EqService.class)); } catch (Throwable ignored) {}
        EqService.stopSafely(act);
    }
}
