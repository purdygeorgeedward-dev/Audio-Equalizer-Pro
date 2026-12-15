package com.buddyapps.kokerqualizer;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Google Play subscription (2026-12-13).
 *
 * Owner: "$1.99 per month, $19.99 per year." / "Look into how to set up subscriptions. Set it up in
 * the app." One Play subscription product with two auto-renewing base plans:
 *
 *   product  {@link #PRODUCT_ID}    "audio_eq_pro"
 *   plans    {@link #PLAN_MONTHLY}  "monthly"  ($1.99 every month)
 *            {@link #PLAN_YEARLY}   "yearly"   ($19.99 every year)
 *
 * The prices live in the Play Console; the app shows whatever Play reports, in the buyer's currency.
 * Built on Google Play Billing Library 9.2.1 (developer.android.com/google/play/billing/integrate and
 * .../subscriptions, read 2026-12-13):
 *   - pending purchases enabled for one-time products (required since 8.0), automatic reconnection;
 *   - product details asked for on connect, never kept across app runs;
 *   - purchases asked for on connect and each time the app comes back to the screen ({@link #refresh});
 *   - a PURCHASED subscription that isn't suspended counts as active (grace period included, account
 *     hold and pause excluded) and is acknowledged at once (Play refunds it after 3 days otherwise);
 *   - the subscription only uses each plan's base offer (no trials or discounts unless the owner adds
 *     them and asks for them here).
 *
 * 2026-12-13: all or nothing (owner): {@link ProPaywall} covers the app and EqService won't run
 * while {@link #hasAccess()} is false.
 * 2026-12-13 old: Nothing is locked yet: which features need the subscription is the owner's call
 * (asked 2026-12-13). {@link #hasAccess()} is the one check to use when that's decided. Like Krimble's paywall, it fails
 * open: when Play can't answer (no Play Store, no connection, or the product not set up in the Play
 * Console yet) nothing is locked. The last answer Play gave is kept, so an offline start keeps it.
 */
final class ProSubscription implements PurchasesUpdatedListener {
    static final String PRODUCT_ID = "audio_eq_pro";
    static final String PLAN_MONTHLY = "monthly";
    static final String PLAN_YEARLY = "yearly";

    /** Not connected to Play yet. */
    static final int STATE_CHECKING = 0;
    /** Play billing can't be used on this phone (no Play Store, signed out, or blocked). */
    static final int STATE_UNAVAILABLE = 1;
    /** Play answered: no active subscription. */
    static final int STATE_NOT_SUBSCRIBED = 2;
    /** Play answered: a purchase is waiting for payment (cash, bank transfer). */
    static final int STATE_PENDING = 3;
    /** Play answered: active subscription. */
    static final int STATE_SUBSCRIBED = 4;

    interface Listener { void onSubscriptionChanged(); }

    private static final String TAG = "Subscription";
    private static final String PREFS = "pro_subscription";
    // 2026-12-15: renamed so a "locked" value saved by older builds is ignored (it was saved as
    // "subscribed" only, even when the app was open because Play had no product).
    // Old: private static final String KEY_ACTIVE = "active";
    private static final String KEY_ACTIVE = "access_ok";
    private static final String KEY_CHECKED_AT = "checked_at";

    private static ProSubscription sInstance;

    private final Context app;
    private final SharedPreferences prefs;
    private final BillingClient client;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    private volatile int state = STATE_CHECKING;
    private volatile ProductDetails details;
    private volatile Purchase activePurchase;
    private volatile String lastError = "";
    private boolean connecting;

    static synchronized ProSubscription get(Context ctx) {
        if (sInstance == null) sInstance = new ProSubscription(ctx.getApplicationContext());
        return sInstance;
    }

    private ProSubscription(Context app) {
        this.app = app;
        this.prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.client = BillingClient.newBuilder(app)
                .setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .enableAutoServiceReconnection()
                .build();
    }

    void addListener(Listener l) { if (l != null && !listeners.contains(l)) listeners.add(l); }

    void removeListener(Listener l) { listeners.remove(l); }

    int state() { return state; }

    /** Last message from Play when something failed, for the subscription screen; "" when none. */
    String lastError() { return lastError; }

    /** True when Play says there's an active subscription. */
    boolean isSubscribed() { return state == STATE_SUBSCRIBED; }

    /**
     * True when subscriber features may be used: subscribed, or Play can't give an answer that would
     * let the person subscribe (fails open, see the class comment). Before the first answer of this
     * run, the last answer Play gave is used.
     */
    boolean hasAccess() {
        switch (state) {
            case STATE_SUBSCRIBED: return true;
            case STATE_NOT_SUBSCRIBED:
            case STATE_PENDING: return details == null;
            case STATE_CHECKING: return prefs.getBoolean(KEY_ACTIVE, true);
            default: return true;
        }
    }

    /** Product details from Play, or null when Play hasn't sent them (not set up, or offline). */
    ProductDetails details() { return details; }

    /** The base-plan offer for {@code planId}, or null. */
    ProductDetails.SubscriptionOfferDetails offerFor(String planId) {
        ProductDetails d = details;
        if (d == null || d.getSubscriptionOfferDetails() == null) return null;
        for (ProductDetails.SubscriptionOfferDetails o : d.getSubscriptionOfferDetails()) {
            if (planId.equals(o.getBasePlanId()) && o.getOfferId() == null) return o;
        }
        return null;
    }

    /** Play's formatted price for the plan's renewing phase ("$1.99"), or null. */
    String priceFor(String planId) {
        ProductDetails.SubscriptionOfferDetails o = offerFor(planId);
        if (o == null) return null;
        List<ProductDetails.PricingPhase> phases = o.getPricingPhases().getPricingPhaseList();
        if (phases == null || phases.isEmpty()) return null;
        String p = phases.get(phases.size() - 1).getFormattedPrice();
        return p == null || p.trim().isEmpty() ? null : p.trim();
    }

    /** Connect to Play if not connected; then ask for the product and the purchases. */
    void start() {
        if (client.isReady()) {
            refresh();
            return;
        }
        if (connecting) return;
        connecting = true;
        try {
            client.startConnection(new BillingClientStateListener() {
                @Override
                public void onBillingSetupFinished(BillingResult result) {
                    main.post(() -> {
                        connecting = false;
                        if (result.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                            queryDetails();
                            queryPurchases(null);
                        } else {
                            lastError = message(result);
                            KokerLog.w(TAG, "billing setup " + result.getResponseCode() + " " + result.getDebugMessage());
                            setState(STATE_UNAVAILABLE);
                        }
                    });
                }

                @Override
                public void onBillingServiceDisconnected() {
                    // enableAutoServiceReconnection() reconnects on the next call.
                    main.post(() -> connecting = false);
                }
            });
        } catch (RuntimeException e) {
            connecting = false;
            KokerLog.w(TAG, "billing start failed: " + e);
            setState(STATE_UNAVAILABLE);
        }
    }

    /** Ask Play again (called when the app comes back to the screen). */
    void refresh() {
        if (!client.isReady()) {
            start();
            return;
        }
        if (details == null) queryDetails();
        queryPurchases(null);
    }

    /** "Restore purchases": ask Play for this account's subscription now; {@code done} runs on the main thread. */
    void restore(Runnable done) {
        if (!client.isReady()) {
            start();
            if (done != null) main.post(done);
            return;
        }
        queryPurchases(done);
    }

    /**
     * Opens Play's purchase sheet for a plan. Returns false (and sets {@link #lastError()}) when it
     * can't be opened. Must be called on the main thread.
     */
    boolean subscribe(Activity act, String planId) {
        ProductDetails d = details;
        ProductDetails.SubscriptionOfferDetails offer = offerFor(planId);
        if (act == null || d == null || offer == null) {
            lastError = app.getString(R.string.sub_error_not_ready);
            start();
            return false;
        }
        BillingFlowParams params = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                                .setProductDetails(d)
                                .setOfferToken(offer.getOfferToken())
                                .build()))
                .build();
        BillingResult r = client.launchBillingFlow(act, params);
        if (r.getResponseCode() != BillingClient.BillingResponseCode.OK) {
            lastError = message(r);
            KokerLog.w(TAG, "launchBillingFlow " + r.getResponseCode() + " " + r.getDebugMessage());
            notifyChanged();
            return false;
        }
        return true;
    }

    /** Play's page for this subscription, where it can be cancelled, paused or restarted. */
    void openManage(Activity act) {
        String url = "https://play.google.com/store/account/subscriptions?sku=" + Uri.encode(PRODUCT_ID)
                + "&package=" + Uri.encode(app.getPackageName());
        try {
            act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            KokerLog.w(TAG, "no app to open the Play subscriptions page: " + e);
            KokerStatus.show(act, R.string.sub_error_no_store);
        }
    }

    @Override
    public void onPurchasesUpdated(BillingResult result, List<Purchase> purchases) {
        main.post(() -> {
            int code = result.getResponseCode();
            if (code == BillingClient.BillingResponseCode.OK && purchases != null) {
                lastError = "";
                apply(purchases);
            } else if (code == BillingClient.BillingResponseCode.USER_CANCELED) {
                lastError = "";
                notifyChanged();
            } else if (code == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
                lastError = "";
                queryPurchases(null);
            } else {
                lastError = message(result);
                KokerLog.w(TAG, "purchase update " + code + " " + result.getDebugMessage());
                notifyChanged();
            }
        });
    }

    private void queryDetails() {
        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(Collections.singletonList(
                        QueryProductDetailsParams.Product.newBuilder()
                                .setProductId(PRODUCT_ID)
                                .setProductType(BillingClient.ProductType.SUBS)
                                .build()))
                .build();
        client.queryProductDetailsAsync(params, (result, list) -> main.post(() -> {
            ProductDetails found = null;
            if (result.getResponseCode() == BillingClient.BillingResponseCode.OK && list != null) {
                for (ProductDetails pd : list.getProductDetailsList()) {
                    if (PRODUCT_ID.equals(pd.getProductId())) found = pd;
                }
                if (found == null) KokerLog.w(TAG, "Play has no product " + PRODUCT_ID + " (set it up in the Play Console)");
            } else {
                KokerLog.w(TAG, "product details " + result.getResponseCode() + " " + result.getDebugMessage());
            }
            details = found;
            saveAccess(); // 2026-12-15: product details change whether the app is open
            notifyChanged();
        }));
    }

    private void queryPurchases(Runnable done) {
        QueryPurchasesParams params = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build();
        client.queryPurchasesAsync(params, (result, purchases) -> main.post(() -> {
            if (result.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                apply(purchases != null ? purchases : new ArrayList<>());
            } else {
                lastError = message(result);
                KokerLog.w(TAG, "purchases " + result.getResponseCode() + " " + result.getDebugMessage());
                if (state == STATE_CHECKING) setState(STATE_UNAVAILABLE);
                else notifyChanged();
            }
            if (done != null) done.run();
        }));
    }

    /** Works out the state from Play's purchase list; acknowledges new purchases. Main thread. */
    private void apply(List<Purchase> purchases) {
        Purchase active = null;
        boolean pending = false;
        for (Purchase p : purchases) {
            if (!isOurs(p)) continue;
            if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED && !p.isSuspended()) {
                active = p;
                if (!p.isAcknowledged()) acknowledge(p);
            } else if (p.getPurchaseState() == Purchase.PurchaseState.PENDING) {
                pending = true;
            }
        }
        activePurchase = active;
        int s = active != null ? STATE_SUBSCRIBED : pending ? STATE_PENDING : STATE_NOT_SUBSCRIBED;
        // 2026-12-15: save the real access result, not just "subscribed".
        // Old: prefs.edit().putBoolean(KEY_ACTIVE, s == STATE_SUBSCRIBED)
        // Old:         .putLong(KEY_CHECKED_AT, System.currentTimeMillis()).apply();
        prefs.edit().putLong(KEY_CHECKED_AT, System.currentTimeMillis()).apply();
        setState(s);
        saveAccess();
    }

    /** Saves whether the app was open after Play's answer, for the next launch's check period. */
    private void saveAccess() {
        if (state == STATE_SUBSCRIBED || state == STATE_NOT_SUBSCRIBED || state == STATE_PENDING) {
            prefs.edit().putBoolean(KEY_ACTIVE, hasAccess()).apply();
        }
    }

    private static boolean isOurs(Purchase p) {
        List<Purchase.Product> products = p.getProductsList();
        if (products == null) return false;
        for (Purchase.Product pr : products) {
            if (PRODUCT_ID.equals(pr.getProductId())) return true;
        }
        return false;
    }

    private void acknowledge(Purchase p) {
        AcknowledgePurchaseParams params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(p.getPurchaseToken())
                .build();
        client.acknowledgePurchase(params, r -> {
            if (r.getResponseCode() != BillingClient.BillingResponseCode.OK) {
                // Tried again on the next refresh: queryPurchasesAsync still lists it unacknowledged.
                KokerLog.w(TAG, "acknowledge " + r.getResponseCode() + " " + r.getDebugMessage());
            }
        });
    }

    private void setState(int s) {
        state = s;
        notifyChanged();
    }

    private void notifyChanged() {
        for (Listener l : listeners) l.onSubscriptionChanged();
    }

    private String message(BillingResult r) {
        switch (r.getResponseCode()) {
            case BillingClient.BillingResponseCode.BILLING_UNAVAILABLE:
                return app.getString(R.string.sub_error_unavailable);
            case BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE:
            case BillingClient.BillingResponseCode.NETWORK_ERROR:
                return app.getString(R.string.sub_error_network);
            case BillingClient.BillingResponseCode.ITEM_UNAVAILABLE:
                return app.getString(R.string.sub_error_not_ready);
            default:
                return app.getString(R.string.sub_error_generic, r.getResponseCode());
        }
    }
}
