package com.buddyapps.kokerqualizer;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.concurrent.atomic.AtomicBoolean;

final class ButterchurnDialog {
    private static final String PAGE = "file:///android_asset/butterchurn/index.html";
    private static final int[] LABELS = {
            R.string.viz_aurora, R.string.viz_ember, R.string.viz_orbit
    };
    private final EqEngine eq;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicBoolean queued = new AtomicBoolean();
    private final Dialog dialog;
    private final Runnable onClose;
    private final WebView canvas;
    private final TextView name;
    private volatile boolean open;
    private volatile boolean ready;
    private boolean destroyed;
    private int preset;

    ButterchurnDialog(Activity activity, EqEngine eq, int accent, Runnable onClose) {
        this.eq = eq;
        this.onClose = onClose;
        dialog = new Dialog(activity, android.R.style.Theme_Material_NoActionBar);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        // This dialog has its own window, separate from the player's inset-aware activity.
        // Reserve space for the status bar, camera cutout and navigation on all rotations.
        Window window = dialog.getWindow();
        if (window != null && Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
        }
        root.setPadding(ProTheme.dpi(activity, 8), 0, ProTheme.dpi(activity, 8), 0);
        UiStyle.applyEdgeToEdgeInsets(root, root, ProTheme.dpi(activity, 4), root, 0);
        LinearLayout controls = new LinearLayout(activity);
        controls.setGravity(android.view.Gravity.CENTER_VERTICAL);
        root.addView(controls, ProPages.fullWidth(activity, 0));
        TextView prev = ProWidgets.metalButton(activity, null, activity.getString(R.string.viz_previous), accent, 12, 8);
        prev.setOnClickListener(v -> select(preset - 1));
        prev.setMinHeight(ProTheme.dpi(activity, 48));
        controls.addView(prev);
        name = ProPages.label(activity, activity.getString(LABELS[0]), 14, ProTheme.TEXT, 0);
        name.setGravity(android.view.Gravity.CENTER);
        name.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        controls.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView next = ProWidgets.metalButton(activity, null, activity.getString(R.string.viz_next), accent, 12, 8);
        next.setOnClickListener(v -> select(preset + 1));
        next.setMinHeight(ProTheme.dpi(activity, 48));
        controls.addView(next);
        TextView close = ProWidgets.metalButton(activity, null, activity.getString(android.R.string.cancel), accent, 12, 8);
        close.setText(R.string.viz_close);
        close.setOnClickListener(v -> dismiss());
        close.setMinHeight(ProTheme.dpi(activity, 48));
        controls.addView(close);

        canvas = new WebView(activity) {
            @Override protected void onWindowVisibilityChanged(int visibility) {
                super.onWindowVisibilityChanged(visibility);
                if (ready) {
                    if (visibility == View.VISIBLE) onResume(); else onPause();
                    evaluateJavascript("window.setRunning && window.setRunning(" + (visibility == View.VISIBLE) + ")", null);
                }
            }
        };
        canvas.setBackgroundColor(Color.BLACK);
        canvas.getSettings().setJavaScriptEnabled(true);
        // Android keeps android_asset available even when arbitrary file access is disabled.
        canvas.getSettings().setAllowFileAccess(false);
        canvas.getSettings().setAllowContentAccess(false);
        canvas.getSettings().setBlockNetworkLoads(true);
        canvas.getSettings().setMediaPlaybackRequiresUserGesture(true);
        canvas.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }

            @Override public void onPageFinished(WebView view, String url) {
                if (!open || !PAGE.equals(url)) return;
                ready = true;
                select(preset);
            }

            @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                dismiss();
                return true;
            }
        });
        root.addView(canvas, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        dialog.setContentView(root);
        dialog.setOnDismissListener(d -> dispose());
    }

    void show() {
        open = true;
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            window.getDecorView().requestApplyInsets();
        }
        // Draw from the existing playback observer, not another player or audio route.
        eq.setRawWaveformListener(this::offer);
        canvas.loadUrl(PAGE);
    }

    void dismiss() {
        if (dialog.isShowing()) dialog.dismiss();
        dispose();
    }

    private void select(int selected) {
        preset = Math.floorMod(selected, LABELS.length);
        name.setText(LABELS[preset]);
        if (ready) canvas.evaluateJavascript("window.setPreset && window.setPreset(" + preset + ")", null);
    }

    private void offer(byte[] samples) {
        if (!open || !ready || samples == null || samples.length == 0
                || !queued.compareAndSet(false, true)) return;
        final String encoded = Base64.encodeToString(samples, 0, Math.min(1024, samples.length), Base64.NO_WRAP);
        main.post(() -> {
            queued.set(false);
            if (open && ready && canvas.getWindowVisibility() == View.VISIBLE) {
                canvas.evaluateJavascript("window.audioFrame && window.audioFrame('" + encoded + "')", null);
            }
        });
    }

    private void dispose() {
        if (destroyed) return;
        destroyed = true;
        open = false;
        ready = false;
        eq.setRawWaveformListener(null);
        main.removeCallbacksAndMessages(null);
        if (canvas.getParent() instanceof ViewGroup) ((ViewGroup) canvas.getParent()).removeView(canvas);
        canvas.destroy();
        onClose.run();
    }
}
