package com.buddyapps.kokerqualizer;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.media.AudioManager;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** The three Pro pages. Each one builds once and then only syncs from the store. */
final class ProPages {
    private ProPages() {}

    static LinearLayout.LayoutParams fullWidth(Context ctx, float topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = ProTheme.dpi(ctx, topDp);
        return lp;
    }

    /** Page column inside the brushed-metal frame. */
    static LinearLayout column(Context ctx) {
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.FRAME, 16,
                EqStore.DEFAULT_UI_ACCENT, 2));
        int side = ProTheme.dpi(ctx, 12);
        col.setPadding(side, ProTheme.dpi(ctx, 6), side, ProTheme.dpi(ctx, 6));
        return col;
    }

    static void tintFrame(View col, int accent) {
        if (col != null && col.getBackground() instanceof MetalPanelDrawable) {
            ((MetalPanelDrawable) col.getBackground()).setAccent(accent);
        }
    }

    static TextView label(Context ctx, String text, float sp, int color, float spacing) {
        TextView t = new TextView(ctx);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(ProTheme.FACE_MEDIUM);
        t.setLetterSpacing(spacing);
        t.setSingleLine(true);
        return t;
    }

    // =============================================================================================
    // VOLUME
    // =============================================================================================
    static final class VolumePage {
        private final ProUiController c;
        private final Context ctx;
        private AnalogVuView vuL;
        private AnalogVuView vuR;
        private MetalPanelDrawable vuPanel;
        private VolumeKnobView knob;
        private TextView readout;
        private SteelSwitchView boost;
        private MetalPanelDrawable boostPanel;
        private SpectrumBarsView spectrum;
        private BalanceSliderView balance;
        private TextView balanceValue;
        private ProWidgets.SectionTitle balanceTitle;
        private TextView boostSub;
        private IconView bolt;
        private final AudioManager am;
        private LinearLayout root;
        private TextView boostDb;

        VolumePage(ProUiController c) {
            this.c = c;
            this.ctx = c.act;
            am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        }

        View build() {
            LinearLayout col = column(ctx);
            root = col;
            col.setPadding(col.getPaddingLeft(), ProTheme.dpi(ctx, 6),
                    col.getPaddingRight(), ProTheme.dpi(ctx, 10));

            // VU meters in a framed, screwed panel
            LinearLayout vuRow = new LinearLayout(ctx);
            vuRow.setOrientation(LinearLayout.HORIZONTAL);
            vuPanel = new MetalPanelDrawable(ctx, MetalPanelDrawable.FRAME, 14, EqStore.DEFAULT_UI_ACCENT);
            vuRow.setBackground(vuPanel);
            int p = ProTheme.dpi(ctx, 8);
            vuRow.setPadding(p, ProTheme.dpi(ctx, 6), p, ProTheme.dpi(ctx, 6));
            vuL = new AnalogVuView(ctx, "L");
            vuR = new AnalogVuView(ctx, "R");
            LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            vl.rightMargin = ProTheme.dpi(ctx, 8);
            LinearLayout.LayoutParams vr = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            vr.leftMargin = ProTheme.dpi(ctx, 8);
            vuRow.addView(vuL, vl);
            vuRow.addView(vuR, vr);
            // Keep the meters, but place them below the spectrum so they don't push it off screen.

            // Volume knob
            knob = new VolumeKnobView(ctx);
            knob.setListener(new VolumeKnobView.Listener() {
                @Override public void onKnobChanging(float v) { setSystemVolume(v, false); }
                @Override public void onKnobChanged(float v) { setSystemVolume(v, true); }
            });
            col.addView(knob, fullWidth(ctx, 0));
            startVolumeWatch(); // 2026-12-08: follow the volume keys
            col.addView(new ProWidgets.SectionTitle(ctx, ctx.getString(R.string.pro_volume), null, 12f, false),
                    fullWidth(ctx, 0));
            readout = label(ctx, "0%", 28f, ProTheme.TEXT, 0.02f);
            readout.setTypeface(ProTheme.FACE);
            readout.setGravity(Gravity.CENTER);
            col.addView(readout, fullWidth(ctx, -6));

            // Volume boost
            LinearLayout boostRow = new LinearLayout(ctx);
            boostRow.setOrientation(LinearLayout.HORIZONTAL);
            boostRow.setGravity(Gravity.CENTER_VERTICAL);
            // boostPanel = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 14, EqStore.DEFAULT_UI_ACCENT, 3);
            // 2026-12-13: way more glow (owner): the lit Boost panel gets the soft halo used on buttons.
            boostPanel = new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 14, EqStore.DEFAULT_UI_ACCENT, 3)
                    .haloOnly(true).haloDp(16f).haloBoost(1f);
            boostRow.setBackground(boostPanel);
            boostRow.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { ProWidgets.unclipParents(v); }
                @Override public void onViewDetachedFromWindow(View v) { }
            });
            int bp = ProTheme.dpi(ctx, 14);
            boostRow.setPadding(ProTheme.dpi(ctx, 16), ProTheme.dpi(ctx, 6), bp, ProTheme.dpi(ctx, 6));
            bolt = new IconView(ctx, "bolt", 26);
            boostRow.addView(bolt, new LinearLayout.LayoutParams(ProTheme.dpi(ctx, 30), ProTheme.dpi(ctx, 30)));
            boostSub = label(ctx, ctx.getString(R.string.pro_volume_boost), 14f, ProTheme.TEXT, 0.14f);
            boostSub.setPadding(ProTheme.dpi(ctx, 12), 0, 0, 0);
            boostSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
            boostRow.addView(boostSub, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            boost = new SteelSwitchView(ctx);
            boost.setContentDescription(ctx.getString(R.string.pro_volume_boost));
            boost.setListener((v, on) -> {
                c.store.updateSettings(s -> s.volumeBoost = on);
                EqService.startOrRefresh(ctx);
                if (on) KokerStatus.show(ctx, R.string.pro_boost_on_note);
                c.host.refreshAllUi(false);
            });
            boostRow.addView(boost, new LinearLayout.LayoutParams(ProTheme.dpi(ctx, 62), ProTheme.dpi(ctx, 32)));
            boostDb = label(ctx, String.format(Locale.US, "+%.0f dB", EqStore.VOLUME_BOOST_DB), 13f, ProTheme.TEXT_DIM, 0.02f);
            boostDb.setTypeface(ProTheme.FACE);
            boostDb.setPadding(ProTheme.dpi(ctx, 12), 0, 0, 0);
            boostRow.addView(boostDb);
            // Slightly more space above and below Boost so the VU meters start lower.
            col.addView(boostRow, fullWidth(ctx, 9));

            // Spectrum
            spectrum = new SpectrumBarsView(ctx);
            spectrum.setOnClickListener(v -> {
                if (!c.hasAudioPermission()) c.host.requestAudioPermission();
            });
            col.addView(spectrum, fullWidth(ctx, 9));
            col.addView(vuRow, fullWidth(ctx, 8));

            // Balance
            balanceTitle = new ProWidgets.SectionTitle(ctx, ctx.getString(R.string.pro_balance), null, 15f, false);
            col.addView(balanceTitle, fullWidth(ctx, 14));
            balance = new BalanceSliderView(ctx);
            balance.setListener(new BalanceSliderView.Listener() {
                @Override public void onBalanceChanging(float v) {
                    if (c.dragStep(p1 -> p1.balance = v) != null) balanceValue.setText(BalanceSliderView.label(v));
                }
                @Override public void onBalanceChanged(float v) { c.dragFinished(); }
            });
            col.addView(balance, fullWidth(ctx, 2));
            balanceValue = label(ctx, "0", 13f, ProTheme.TEXT_DIM, 0.1f);
            balanceValue.setGravity(Gravity.CENTER);
            col.addView(balanceValue, fullWidth(ctx, 0));
            return col;
        }

        // 2026-12-08: the knob changed nothing on the owner's phone (1.0.0-beta test). The volume was set
        // with no flags, so the phone could refuse or clamp it without a word (for example the
        // hearing-safety limit, which needs the system volume panel to confirm), and the knob then
        // showed the value it asked for, not the real volume. Old version:
        // private void setSystemVolume(float v, boolean snap) {
        //     if (am == null) return;
        //     int max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        //     int idx = Math.round(v * max);
        //     try {
        //         if (am.getStreamVolume(AudioManager.STREAM_MUSIC) != idx) {
        //             am.setStreamVolume(AudioManager.STREAM_MUSIC, idx, 0);
        //         }
        //     } catch (SecurityException se) {
        //         // Do Not Disturb can refuse volume changes; the next sync puts the knob back.
        //         KokerStatus.show(ctx, R.string.pro_volume_refused);
        //     }
        //     readout.setText(pctText(Math.round(v * 100f)));
        //     if (snap) {
        //         knob.setValue(idx / (float) max);
        //         readout.setText(pctText(Math.round(idx * 100f / max)));
        //     }
        // }
        // /**
        //  * Sets media volume from the knob. While turning it sets the volume quietly at each step;
        //  * on release it sets it again with the system volume panel shown, so a hearing-safety
        //  * prompt can appear and the user sees the change. It then reads the real volume back and
        //  * puts the knob there, and says so when the phone kept a different level.
        //  */
        // private void setSystemVolume(float v, boolean snap) {
        //     if (am == null) return;
        //     int max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        //     int idx = Math.round(v * max);
        //     try {
        //         if (snap) {
        //             am.setStreamVolume(AudioManager.STREAM_MUSIC, idx, AudioManager.FLAG_SHOW_UI);
        //         } else if (am.getStreamVolume(AudioManager.STREAM_MUSIC) != idx) {
        //             am.setStreamVolume(AudioManager.STREAM_MUSIC, idx, 0);
        //         }
        //     } catch (SecurityException se) {
        //         // Do Not Disturb can refuse volume changes.
        //         KokerStatus.show(ctx, R.string.pro_volume_refused);
        //     }
        //     readout.setText(pctText(Math.round(v * 100f)));
        //     if (snap) {
        //         int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
        //         knob.setValue(cur / (float) max);
        //         readout.setText(pctText(Math.round(cur * 100f / max)));
        //         if (cur != idx) {
        //             KokerStatus.show(ctx, ctx.getString(R.string.pro_volume_limited, Math.round(cur * 100f / max)));
        //         }
        //     }
        // }
        // 2026-12-08 (second fix): the owner does not want the phone's volume panel, so the version
        // above (016a369, FLAG_SHOW_UI on release) is retired. The knob now sets media volume
        // silently, reads back the step the phone really kept, and makes up any difference with
        // in-app gain (EqEngine.setVolumeTrimDb), so what you hear follows the knob even when the
        // phone refuses or caps a silent change.
        private int lastKeptIdx = -1;     // step the phone kept after the knob's own last change
        private float knobTarget = -1f;   // knob position while the in-app trim is in use, else -1

        private void setSystemVolume(float v, boolean snap) {
            if (am == null) return;
            int max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            int idx = Math.round(v * max);
            try {
                if (am.getStreamVolume(AudioManager.STREAM_MUSIC) != idx) {
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, idx, 0);
                }
            } catch (SecurityException se) {
                // Do Not Disturb can refuse it; the in-app trim below covers the difference.
                // KokerStatus.show(ctx, R.string.pro_volume_refused);
            }
            applyKnobTrim(v, idx, am.getStreamVolume(AudioManager.STREAM_MUSIC), max);
            readout.setText(pctText(Math.round(v * 100f)));
            if (snap) {
                // The phone can apply or undo a change a moment later, so check once more.
                knob.postDelayed(() -> recheckKnob(v), 400);
            }
        }

        private void applyKnobTrim(float v, int idx, int kept, int max) {
            lastKeptIdx = kept;
            float trim = EqStore.knobTrimDb(idx, kept, max);
            knobTarget = trim != 0f ? v : -1f;
            EqEngine.get(ctx).setVolumeTrimDb(trim);
        }

        private void recheckKnob(float v) {
            if (am == null || knob == null || knob.isDragging()) return;
            int max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            applyKnobTrim(v, Math.round(v * max), am.getStreamVolume(AudioManager.STREAM_MUSIC), max);
        }

        // 2026-12-08: keep the knob on the real media volume when it changes outside the app, for
        // example with the phone's volume keys. Volume changes are written to system settings, so
        // watching them is enough; no hidden broadcast is needed.
        private android.database.ContentObserver volumeObserver;

        void startVolumeWatch() {
            if (volumeObserver != null || am == null) return;
            volumeObserver = new android.database.ContentObserver(new android.os.Handler(android.os.Looper.getMainLooper())) {
                @Override public void onChange(boolean selfChange) { syncKnobFromSystem(); }
            };
            try {
                ctx.getContentResolver().registerContentObserver(
                        android.provider.Settings.System.CONTENT_URI, true, volumeObserver);
            } catch (Throwable t) {
                volumeObserver = null;
            }
        }

        void stopVolumeWatch() {
            if (volumeObserver == null) return;
            try { ctx.getContentResolver().unregisterContentObserver(volumeObserver); } catch (Throwable ignored) {}
            volumeObserver = null;
        }

        // 2026-12-08: old version, which always moved the knob to the phone's step and so undid the
        // in-app trim the moment our own change was written:
        // private void syncKnobFromSystem() {
        //     if (am == null || knob == null || knob.isDragging()) return;
        //     int max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        //     int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
        //     knob.setValue(cur / (float) max);
        //     readout.setText(pctText(Math.round(cur * 100f / max)));
        // }
        /** Puts the knob on the level you hear; returns that level in percent, or -1. */
        private int syncKnobFromSystem() {
            if (am == null || knob == null || knob.isDragging()) return -1;
            int max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            if (knobTarget >= 0f && cur == lastKeptIdx) {
                // Nothing changed outside the knob: keep the knob where the user put it.
                int pct = Math.round(knobTarget * 100f);
                knob.setValue(knobTarget);
                readout.setText(pctText(pct));
                return pct;
            }
            if (knobTarget >= 0f) {
                // Volume keys or another app changed the volume: follow it and drop the trim.
                knobTarget = -1f;
                EqEngine.get(ctx).setVolumeTrimDb(0f);
            }
            lastKeptIdx = cur;
            int pct = Math.round(cur * 100f / max);
            knob.setValue(cur / (float) max);
            readout.setText(pctText(pct));
            return pct;
        }

        private String pctText(int pct) {
            return String.format(Locale.US, "%d%%", pct);
        }

        void sync(EqStore.Settings s, EqStore.EqPreset p, int accent, boolean active, String permHint) {
            vuPanel.setAccent(accent);
            vuL.setAccent(accent);
            vuR.setAccent(accent);
            knob.setAccent(accent);
            knob.setLit(true);
            boostPanel.setAccent(accent);
            // boostPanel.glow(s.volumeBoost ? 0.8f : 0f);
            boostPanel.glow(s.volumeBoost ? 1f : 0f);
            boost.setAccent(accent);
            bolt.setColor(s.volumeBoost ? ProTheme.lighten(accent, 0.25f) : ProTheme.TEXT_DIM);
            if (boost.isChecked() != s.volumeBoost) boost.setChecked(s.volumeBoost, false);
            spectrum.setAccent(accent);
            spectrum.setActive(active);
            spectrum.setHint(permHint);
            balance.setAccent(accent);
            balance.setValue(p.balance);
            balanceValue.setText(BalanceSliderView.label(p.balance));
            // 2026-12-08: shared with the volume-key watch so the in-app trim is respected. Old lines:
            // if (am != null && !knob.isDragging()) {
            //     int max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            //     int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            //     knob.setValue(cur / (float) max);
            //     readout.setText(pctText(Math.round(cur * 100f / max)));
            //     readout.setContentDescription(ctx.getString(R.string.pro_volume_readout, Math.round(cur * 100f / max)));
            // }
            int shownPct = syncKnobFromSystem();
            if (shownPct >= 0) readout.setContentDescription(ctx.getString(R.string.pro_volume_readout, shownPct));
            readout.setTextColor(ProTheme.TEXT);
            boostDb.setTextColor(s.volumeBoost ? ProTheme.lighten(accent, 0.3f) : ProTheme.TEXT_DIM);
            tintFrame(root, accent);
        }

        void onAudioFrame(float[] bars, float l, float r) {
            spectrum.setBars(bars);
            vuL.setLevel(l);
            vuR.setLevel(r);
        }
    }

    // =============================================================================================
    // EQUALIZER
    // =============================================================================================
    static final class EqPage {
        private final ProUiController c;
        private final Context ctx;
        private TextView presetBtn;
        private TextView saveBtn;
        private TextView resetBtn;
        private android.widget.Switch linkedToggle;
        /** 2026-12-12: "Link" button at the right end of the preset row (replaces the Linked Bands switch). */
        private TextView linkBtn;
        private boolean linkedOn;
        private int linkAccent = EqStore.DEFAULT_UI_ACCENT;
        private final LinkedBandDrag linkedDrag = new LinkedBandDrag();
        private EqCurveGraphView curve;
        private EqSliderBankView sliders;
        private ProWidgets.ToggleCard bassCard;
        private ProWidgets.ToggleCard trebleCard;
        private ProWidgets.ToggleCard compCard;
        private ProWidgets.ToggleCard limCard;
        private SpectrumBarsView spectrum;
        private TextView presetLabel;
        private LinearLayout root;
        // 2026-12-11: landscape two-pane layout (graph left, sliders and controls right).
        private LinearLayout cardsRow;
        private Boolean arrangedLand;

        EqPage(ProUiController c) {
            this.c = c;
            this.ctx = c.act;
        }

        View build() {
            LinearLayout col = column(ctx);
            root = col;

            // Preset dropdown, Save, Reset
            LinearLayout top = new LinearLayout(ctx);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            presetLabel = label(ctx, ctx.getString(R.string.pro_preset_short), 12.5f, ProTheme.TEXT_DIM, 0.04f);
            // 2026-12-12: "Preset" label off the row to make room for the Link button. Old:
            // top.addView(presetLabel);
            // 2026-12-13: smaller preset name ("Also make that font smaller."). Old: 14f.
            // presetBtn = ProWidgets.metalButton(ctx, null, "", EqStore.DEFAULT_UI_ACCENT, 14f, 10);
            presetBtn = ProWidgets.metalButton(ctx, null, "", EqStore.DEFAULT_UI_ACCENT, 12.5f, 10);
            presetBtn.setAllCaps(false);
            presetBtn.setLetterSpacing(0.04f);
            presetBtn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            presetBtn.setEllipsize(android.text.TextUtils.TruncateAt.END);
            android.graphics.drawable.Drawable arrow = ProIcons.drawable("arrow_drop_down", ProTheme.TEXT, ProTheme.dpi(ctx, 24));
            arrow.setBounds(0, 0, ProTheme.dpi(ctx, 24), ProTheme.dpi(ctx, 24));
            presetBtn.setCompoundDrawables(null, null, arrow, null);
            presetBtn.setOnClickListener(this::showPresetMenu);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            // 2026-12-14: a sliver between every button in the row ("They all need a tiny sliver of space
            // between them."); the preset button gives up width to the Link button.
            int sliver = ProTheme.dpi(ctx, 3);
            // 2026-12-12: the gap was there to clear the "Preset" label, now gone. Old:
            // plp.leftMargin = ProTheme.dpi(ctx, 8);
            top.addView(presetBtn, plp);
            saveBtn = compact(ProWidgets.metalButton(ctx, "save", ctx.getString(R.string.pro_save), EqStore.DEFAULT_UI_ACCENT, 11.5f, 10));
            saveBtn.setOnClickListener(v -> {
                EqStore.EqPreset p = c.store.getActivePreset();
                if (p != null) DrawerPanels.showSaveAsDialog(ctx, c.store, p, c.host.dialogHost());
            });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            // 2026-12-11: buttons in a row touch ("No space. Just stick rows of buttons together."). Old:
            // slp.leftMargin = ProTheme.dpi(ctx, 8);
            slp.leftMargin = sliver;  // 2026-12-14
            top.addView(saveBtn, slp);
            resetBtn = compact(ProWidgets.metalButton(ctx, "restart_alt", ctx.getString(R.string.pro_reset), EqStore.DEFAULT_UI_ACCENT, 11.5f, 10));
            resetBtn.setOnClickListener(v -> {
                if (c.resetPreset()) {
                    KokerStatus.show(ctx, R.string.pro_reset_done);
                }
            });
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            // rlp.leftMargin = ProTheme.dpi(ctx, 8);
            rlp.leftMargin = sliver;  // 2026-12-14
            top.addView(resetBtn, rlp);
            // 2026-12-12: Linked Bands is a "Link" button at the right end of the preset row ("Just remove the
            // word preset from the left and add a button on the right marked link"). Own row removed:
            // // 2026-12-12: Linked Bands back on its own full-width row under the preset row, as before
            // // 5d292f8 (Dec 11). The preset-row version below is commented out.
            // // // 2026-12-11: Linked Bands moved onto the preset row as a small toggle; the row scrolls sideways
            // // // when it doesn't fit, and the full-width Linked Bands row under it is gone.
            // // // col.addView(top, fullWidth(ctx, 6));
            // // presetBtn.setMinWidth(ProTheme.dpi(ctx, 110));
            // col.addView(top, fullWidth(ctx, 6));

            // linkedToggle = new android.widget.Switch(ctx);
            // linkedToggle.setText(R.string.pro_linked_bands);
            // linkedToggle.setTextColor(ProTheme.TEXT);
            // // linkedToggle.setTextSize(12f);
            // // linkedToggle.setSwitchPadding(ProTheme.dpi(ctx, 4));
            // linkedToggle.setMinHeight(ProTheme.dpi(ctx, 48));
            // linkedToggle.setOnClickListener(v -> {
            //     linkedDrag.finish();
            //     c.store.updateSettings(s -> s.linkedBands = linkedToggle.isChecked());
            // });
            // col.addView(linkedToggle, fullWidth(ctx, 2));
            // // LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
            // //         ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            // // llp.leftMargin = ProTheme.dpi(ctx, 8);
            // // top.addView(linkedToggle, llp);
            // // android.widget.HorizontalScrollView topScroll = new android.widget.HorizontalScrollView(ctx);
            // // topScroll.setFillViewport(true);
            // // topScroll.setHorizontalScrollBarEnabled(false);
            // // topScroll.addView(top, new ViewGroup.LayoutParams(
            // //         ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            // // col.addView(topScroll, fullWidth(ctx, 6));

            // 2026-12-12: the word "Link" sits above the button so it adds no width ("the word link can
            // go above the button so it doesn't add to the width"). Old: label on the button.
            // linkBtn = compact(ProWidgets.metalButton(ctx, null, ctx.getString(R.string.pro_link), EqStore.DEFAULT_UI_ACCENT, 11.5f, 10));
            // linkBtn = compact(ProWidgets.metalButton(ctx, null, "", EqStore.DEFAULT_UI_ACCENT, 11.5f, 10));
            // linkBtn.setMinWidth(ProTheme.dpi(ctx, 40));
            // 2026-12-12: little round metal button; a halo of accent light shows around it while on
            // ("Like a little round metal button. When you tap it and it's on, it's it lights up").
            // 26 dp metal disc with 5 dp kept clear on every side so the halo is not clipped.
            linkBtn = new TextView(ctx);
            // 2026-12-13: spun-steel face like the knobs, soft halo while on ("Make the link button in
            // the EQ metal, not black."). Old: brushed panel disc with 5 dp kept clear, which read as black.
            // linkBtn.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 13,
            //         EqStore.DEFAULT_UI_ACCENT, 5));
            linkBtn.setBackground(new ProWidgets.SteelButtonDrawable(ctx, EqStore.DEFAULT_UI_ACCENT));
            linkBtn.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { ProWidgets.unclipParents(v); }
                @Override public void onViewDetachedFromWindow(View v) { }
            });
            linkBtn.setClickable(true);
            linkBtn.setFocusable(true);
            // 2026-12-13: the steel disc fills the button now. Old: 36 dp with a 26 dp disc.
            // int linkSize = ProTheme.dpi(ctx, 36);
            // 2026-12-13: smaller ("please make the link button smaller"). Old: 30 dp.
            // int linkSize = ProTheme.dpi(ctx, 30);
            int linkSize = ProTheme.dpi(ctx, 22);
            linkBtn.setContentDescription(ctx.getString(R.string.pro_linked_bands));
            linkBtn.setOnClickListener(v -> {
                linkedDrag.finish();
                linkedOn = !linkedOn;
                styleLink();
                final boolean on = linkedOn;
                c.store.updateSettings(st -> st.linkedBands = on);
            });
            // top.addView(linkBtn, new LinearLayout.LayoutParams(
            //         ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout linkCol = new LinearLayout(ctx);
            linkCol.setOrientation(LinearLayout.VERTICAL);
            linkCol.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView linkWord = label(ctx, ctx.getString(R.string.pro_link), 10f, ProTheme.TEXT_DIM, 0.04f);
            linkWord.setGravity(Gravity.CENTER);
            linkCol.addView(linkWord, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            // linkCol.addView(linkBtn, new LinearLayout.LayoutParams(
            //         ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            linkCol.addView(linkBtn, new LinearLayout.LayoutParams(linkSize, linkSize));
            // top.addView(linkCol, new LinearLayout.LayoutParams(
            //         ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            // Keep Link compact so the weighted preset selector can show more of its name.
            // Let the column grow for a wider localized label or font scale.
            linkCol.setMinimumWidth(ProTheme.dpi(ctx, 36));
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            llp.leftMargin = sliver;
            top.addView(linkCol, llp);
            col.addView(top, fullWidth(ctx, 6));

            // Curve graph
            curve = new EqCurveGraphView(ctx);
            curve.setListener(new EqCurveGraphView.Listener() {
                @Override public void onCurveBandChanging(int band, float db) { bandChanging(band, db, true); }
                @Override public void onCurveBandFinished(int band) { finishBandDrag(); }
            });
            // 2026-12-11: placed by arrange(), portrait or landscape. Old: col.addView(curve, fullWidth(ctx, 14));

            // Slider bank
            sliders = new EqSliderBankView(ctx);
            sliders.setListener(new EqSliderBankView.Listener() {
                @Override public void onSliderChanging(int band, float db) { bandChanging(band, db, true); }
                @Override public void onSliderFinished(int band) { finishBandDrag(); }
                @Override public void onSliderReset(int band) {
                    linkedDrag.finish();
                    bandChanging(band, 0f, false);
                    finishBandDrag();
                }
            });
            // col.addView(sliders, fullWidth(ctx, 14));

            // Toggle cards
            LinearLayout cards = new LinearLayout(ctx);
            cards.setOrientation(LinearLayout.HORIZONTAL);
            bassCard = new ProWidgets.ToggleCard(ctx, "album", ctx.getString(R.string.pro_bass));
            trebleCard = new ProWidgets.ToggleCard(ctx, "treble_clef", ctx.getString(R.string.pro_treble));
            compCard = new ProWidgets.ToggleCard(ctx, "graphic_eq", ctx.getString(R.string.pro_compressor));
            limCard = new ProWidgets.ToggleCard(ctx, "verified_user", ctx.getString(R.string.pro_limiter));
            ProWidgets.ToggleCard[] all = {bassCard, trebleCard, compCard, limCard};
            for (int i = 0; i < all.length; i++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (i > 0) lp.leftMargin = ProTheme.dpi(ctx, 8);
                cards.addView(all[i], lp);
            }
            // col.addView(cards, fullWidth(ctx, 16));
            cardsRow = cards;

            bassCard.toggle.setListener((v, on) -> c.clickEdit(p -> {
                p.bassTiltOn = on;
                if (on && Math.abs(p.bassTiltDb) <= 0.05f) p.bassTiltDb = 3f;
            }));
            trebleCard.toggle.setListener((v, on) -> c.clickEdit(p -> {
                p.trebleTiltOn = on;
                if (on && Math.abs(p.trebleTiltDb) <= 0.05f) p.trebleTiltDb = 3f;
            }));
            compCard.toggle.setListener((v, on) -> c.clickEdit(p -> {
                p.compressorOn = on;
                if (on && p.punchMbc <= 2f) p.punchMbc = 25f;
            }));
            limCard.toggle.setListener((v, on) -> c.clickEdit(p -> {
                p.limiterOn = on;
                if (on && p.limiter <= 2f) p.limiter = 65f;
            }));

            bassCard.getValueView().setOnClickListener(v -> {
                EqStore.EqPreset p = c.store.getActivePreset();
                if (p == null) return;
                c.showValueDialog(ctx.getString(R.string.pro_bass), -6f, 6f, 0.5f, p.bassTiltDb, true,
                        val -> c.clickEdit(q -> { q.bassTiltDb = val; q.bassTiltOn = true; }));
            });
            trebleCard.getValueView().setOnClickListener(v -> {
                EqStore.EqPreset p = c.store.getActivePreset();
                if (p == null) return;
                c.showValueDialog(ctx.getString(R.string.pro_treble), -6f, 6f, 0.5f, p.trebleTiltDb, true,
                        val -> c.clickEdit(q -> { q.trebleTiltDb = val; q.trebleTiltOn = true; }));
            });
            compCard.getValueView().setOnClickListener(v -> {
                EqStore.EqPreset p = c.store.getActivePreset();
                if (p == null) return;
                c.showValueDialog(ctx.getString(R.string.pro_compressor), 0f, 100f, 1f, p.punchMbc, false,
                        val -> c.clickEdit(q -> { q.punchMbc = val; q.compressorOn = val > 0f; }));
            });
            limCard.getValueView().setOnClickListener(v -> c.clickEdit(q -> {
                q.limiterCeilingMode = EqStore.nextLimiterCeilingMode(q.limiterCeilingMode);
                q.limiterOn = true;
            }));
            for (ProWidgets.ToggleCard tc : all) {
                tc.getValueView().setContentDescription(ctx.getString(R.string.pro_card_value_hint));
            }

            spectrum = new SpectrumBarsView(ctx);
            spectrum.setOnClickListener(v -> {
                if (!c.hasAudioPermission()) c.host.requestAudioPermission();
            });
            // col.addView(spectrum, fullWidth(ctx, 16));
            arrange(isLandscape());
            return col;
        }

        private boolean isLandscape() {
            return ctx.getResources().getConfiguration().orientation
                    == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        }

        /** 2026-12-11: portrait keeps the old single column; landscape puts the graph (and spectrum)
         *  on the left and the sliders and effect cards on the right. */
        private void arrange(boolean land) {
            if (arrangedLand != null && arrangedLand == land) return;
            arrangedLand = land;
            View[] parts = {curve, sliders, cardsRow, spectrum};
            for (View v : parts) {
                if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
            }
            // 2026-12-12: keep the preset row and the Linked Bands row; the old loop kept only the
            // preset row and so removed Linked Bands.
            // for (int i = root.getChildCount() - 1; i >= 1; i--) root.removeViewAt(i);
            int keep = root.indexOfChild(linkedToggle) + 1;
            if (keep < 1) keep = 1;
            for (int i = root.getChildCount() - 1; i >= keep; i--) root.removeViewAt(i);
            if (!land) {
                root.addView(curve, fullWidth(ctx, 14));
                root.addView(sliders, sliderRowWithScrollGutter(14));
                root.addView(cardsRow, fullWidth(ctx, 16));
                root.addView(spectrum, fullWidth(ctx, 16));
                return;
            }
            LinearLayout panes = new LinearLayout(ctx);
            panes.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout left = new LinearLayout(ctx);
            left.setOrientation(LinearLayout.VERTICAL);
            left.addView(curve, fullWidth(ctx, 0));
            left.addView(spectrum, fullWidth(ctx, 10));
            LinearLayout right = new LinearLayout(ctx);
            right.setOrientation(LinearLayout.VERTICAL);
            right.addView(sliders, sliderRowWithScrollGutter(0));
            right.addView(cardsRow, fullWidth(ctx, 10));
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            rlp.leftMargin = ProTheme.dpi(ctx, 12);
            panes.addView(left, llp);
            panes.addView(right, rlp);
            root.addView(panes, fullWidth(ctx, 10));
        }
        /** Leave a right-edge lane outside the slider view so vertical swipes scroll the page. */
        private LinearLayout.LayoutParams sliderRowWithScrollGutter(int topDp) {
            LinearLayout.LayoutParams row = fullWidth(ctx, topDp);
            row.rightMargin = ProTheme.dpi(ctx, 16);
            return row;
        }

        /** 2026-12-12: Link button, styled like Save and Reset. No separate on/off look yet. */
        private void styleLink() {
            if (linkBtn == null) return;
            linkBtn.setSelected(linkedOn);
            // ProWidgets.tintButton(linkBtn, linkAccent, 0f);
            // 2026-12-12: halo on while linked, off when not.
            ProWidgets.tintButton(linkBtn, linkAccent, linkedOn ? 1f : 0f);
        }

        private TextView compact(TextView b) {
            // 2026-12-13: icons sit closer to the labels so the preset name has more room ("Scoot the
            // icons in the other buttons closer to the labels"). Old: 10 dp sides, 6 dp icon gap.
            // int px = ProTheme.dpi(ctx, 10), py = ProTheme.dpi(ctx, 9);
            int px = ProTheme.dpi(ctx, 8), py = ProTheme.dpi(ctx, 9);
            b.setPadding(px, py, px, py);
            // b.setCompoundDrawablePadding(ProTheme.dpi(ctx, 6));
            b.setCompoundDrawablePadding(ProTheme.dpi(ctx, 2));
            b.setLetterSpacing(0.1f);
            return b;
        }

        private void finishBandDrag() {
            linkedDrag.finish();
            c.dragFinished();
        }

        private void bandChanging(int band, float db, boolean drag) {
            if (band < 0 || band >= 10) return;
            // boolean linked = drag && linkedToggle.isChecked();
            boolean linked = drag && linkedOn; // 2026-12-12
            EqStore.EqPreset p = c.dragStep(q -> {
                if (linked) q.bands10 = linkedDrag.move(q, q.bands10, band, 1, db, EqStore.MAX_GAIN_DB);
                else q.bands10[band] = db;
                q.bands15 = EqStore.resample10To15(q.bands10);
            });
            if (p != null) {
                curve.setBands(p.bands10);
                sliders.setBands(p.bands10);
            }
        }

        private void showPresetMenu(View anchor) {
            PopupMenu pm = new PopupMenu(ctx, anchor, Gravity.START);
            Menu m = pm.getMenu();
            final List<EqStore.EqPreset> list = c.store.getPresets();
            EqStore.EqPreset active = c.store.getActivePreset();
            for (int i = 0; i < list.size(); i++) {
                EqStore.EqPreset item = list.get(i);
                m.add(0, i, i, (item.favorite ? "★ " : "") + item.name)
                        .setCheckable(true)
                        .setChecked(active != null && active.id.equals(item.id));
            }
            m.setGroupCheckable(0, true, true);
            pm.setOnMenuItemClickListener(mi -> {
                int idx = mi.getItemId();
                if (idx >= 0 && idx < list.size()) c.pickPreset(list.get(idx));
                return true;
            });
            pm.show();
        }

        void sync(EqStore.Settings s, EqStore.EqPreset p, int accent, boolean active, String permHint) {
            arrange(isLandscape());
            presetBtn.setText(p.name);
            presetBtn.setContentDescription(ctx.getString(R.string.pro_preset) + " " + p.name);
            ProWidgets.tintButton(presetBtn, accent, 0f);
            ProWidgets.tintButton(saveBtn, accent, 0f);
            ProWidgets.tintButton(resetBtn, accent, 0f);
            // linkedToggle.setChecked(s.linkedBands);
            linkedOn = s.linkedBands; // 2026-12-12
            linkAccent = accent;
            styleLink();
            curve.setAccent(accent);
            curve.setLit(active);
            curve.setBands(EqStore.normalized10(p));
            sliders.setAccent(accent);
            sliders.setLit(active);
            sliders.setBands(EqStore.normalized10(p));

            String off = ctx.getString(R.string.pro_off);
            String unavailable = ctx.getString(R.string.pro_effect_unavailable);
            boolean bassOn = p.bassTiltOn && Math.abs(p.bassTiltDb) > 0.05f;
            boolean trebleOn = p.trebleTiltOn && Math.abs(p.trebleTiltDb) > 0.05f;
            boolean compOn = p.compressorOn && p.punchMbc > 2f;
            boolean limOn = p.limiterOn && p.limiter > 2f;
            boolean compAvailable = !active || c.engine.isMultibandCompressorActive();
            boolean limAvailable = !active || c.engine.isDynamicsProcessingActive();
            boolean compByMode = p.nightWhisper || p.analogWarmth || s.highwayBoost;
            boolean limByMode = p.nightWhisper || s.volumeBoost || c.engine.getVolumeTrimDb() > 0.5f;

            syncCard(bassCard, accent, bassOn, true,
                    bassOn ? String.format(Locale.US, "%+.1f dB", p.bassTiltDb) : off);
            syncCard(trebleCard, accent, trebleOn, true,
                    trebleOn ? String.format(Locale.US, "%+.1f dB", p.trebleTiltDb) : off);
            syncCard(compCard, accent, compOn, compAvailable,
                    !compAvailable ? unavailable
                            : compOn ? String.format(Locale.US, "%d%%", Math.round(p.punchMbc))
                            : compByMode ? ctx.getString(R.string.pro_compressor_by_mode) : off);
            syncCard(limCard, accent, limOn, limAvailable,
                    !limAvailable ? unavailable
                            : limOn ? String.format(Locale.US, "%.1f dB", EqStore.limiterCeilingDb(p.limiterCeilingMode))
                            : limByMode ? ctx.getString(R.string.pro_limiter_protection) : off);

            spectrum.setAccent(accent);
            spectrum.setActive(active);
            spectrum.setHint(permHint);
            tintFrame(root, accent);
        }

        private static void syncCard(ProWidgets.ToggleCard card, int accent, boolean on,
                                     boolean available, String value) {
            card.setAccent(accent, on && available);
            card.toggle.setEnabled(available);
            card.getValueView().setEnabled(available);
            boolean checked = on && available;
            if (card.toggle.isChecked() != checked) card.toggle.setChecked(checked, false);
            card.setValueText(value);
        }

        void onAudioFrame(float[] bars) {
            spectrum.setBars(bars);
        }
    }

    // =============================================================================================
    // PRESETS
    // =============================================================================================
    static final class PresetsPage {
        private final ProUiController c;
        private final Context ctx;
        private EditText search;
        private TextView filterBtn;
        private TextView sortBtn;
        private LinearLayout genreGrid;
        private LinearLayout userList;
        private TextView addBtn;
        private ProWidgets.SectionTitle libTitle;
        private ProWidgets.SectionTitle userTitle;
        private TextView emptyGenres;
        private String lastSignature = "";
        private LinearLayout root;
        private boolean showBuiltIns = false;

        PresetsPage(ProUiController c) {
            this.c = c;
            this.ctx = c.act;
        }

        View build() {
            LinearLayout col = column(ctx);
            root = col;
            libTitle = new ProWidgets.SectionTitle(ctx, ctx.getString(R.string.pro_preset_library),
                    ctx.getString(R.string.pro_preset_library_sub), 20f, false);
            col.addView(libTitle, fullWidth(ctx, 2));

            LinearLayout tools = new LinearLayout(ctx);
            tools.setOrientation(LinearLayout.HORIZONTAL);
            tools.setGravity(Gravity.CENTER_VERTICAL);
            search = new EditText(ctx);
            search.setSingleLine(true);
            search.setHint(R.string.pro_search_hint);
            search.setTextColor(ProTheme.TEXT);
            search.setHintTextColor(ProTheme.TEXT_MUTED);
            search.setTextSize(15f);
            search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            search.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.SUNKEN, 10, EqStore.DEFAULT_UI_ACCENT));
            int sp = ProTheme.dpi(ctx, 12);
            search.setPadding(sp, sp, sp, sp);
            android.graphics.drawable.Drawable si = ProIcons.drawable("search", ProTheme.TEXT_DIM, ProTheme.dpi(ctx, 22));
            si.setBounds(0, 0, ProTheme.dpi(ctx, 22), ProTheme.dpi(ctx, 22));
            search.setCompoundDrawables(si, null, null, null);
            search.setCompoundDrawablePadding(ProTheme.dpi(ctx, 10));
            search.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int d) {}
                @Override public void afterTextChanged(Editable e) { c.resyncPresets(); }
            });
            search.setOnEditorActionListener((v, actionId, ev) -> {
                hideKeyboard();
                return true;
            });
            tools.addView(search, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            filterBtn = ProWidgets.metalButton(ctx, "filter_alt", "", EqStore.DEFAULT_UI_ACCENT, 12f, 10);
            filterBtn.setOnClickListener(v -> {
                c.store.updateSettings(s -> s.presetFavOnly = !s.presetFavOnly);
                c.host.refreshAllUi(false);
            });
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            // 2026-12-11: buttons in a row touch ("No space. Just stick rows of buttons together."). Old:
            // flp.leftMargin = ProTheme.dpi(ctx, 8);
            tools.addView(filterBtn, flp);

            sortBtn = ProWidgets.metalButton(ctx, "swap_vert", "", EqStore.DEFAULT_UI_ACCENT, 12.5f, 10);
            sortBtn.setOnClickListener(v -> {
                c.store.updateSettings(s -> s.presetSort = (s.presetSort + 1) % 3);
                c.host.refreshAllUi(false);
            });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            // slp.leftMargin = ProTheme.dpi(ctx, 8);
            tools.addView(sortBtn, slp);
            col.addView(tools, fullWidth(ctx, 12));

            genreGrid = new LinearLayout(ctx);
            genreGrid.setOrientation(LinearLayout.VERTICAL);
            col.addView(genreGrid, fullWidth(ctx, 10));
            emptyGenres = label(ctx, ctx.getString(R.string.pro_no_match), 14f, ProTheme.TEXT_DIM, 0.02f);
            emptyGenres.setGravity(Gravity.CENTER);
            emptyGenres.setVisibility(View.GONE);
            col.addView(emptyGenres, fullWidth(ctx, 6));

            userTitle = new ProWidgets.SectionTitle(ctx, ctx.getString(R.string.pro_user_presets), null, 15f, true);
            col.addView(userTitle, fullWidth(ctx, 18));
            userList = new LinearLayout(ctx);
            userList.setOrientation(LinearLayout.VERTICAL);
            col.addView(userList, fullWidth(ctx, 6));

            addBtn = ProWidgets.metalButton(ctx, "add_circle", ctx.getString(R.string.pro_add_preset), EqStore.DEFAULT_UI_ACCENT, 15f, 14);
            addBtn.setOnClickListener(v -> {
                EqStore.EqPreset p = c.store.getActivePreset();
                if (p != null) DrawerPanels.showSaveAsDialog(ctx, c.store, p, c.host.dialogHost());
            });
            addBtn.setBackground(new MetalPanelDrawable(ctx, MetalPanelDrawable.RAISED, 26, EqStore.DEFAULT_UI_ACCENT, 4));
            addBtn.setPadding(ProTheme.dpi(ctx, 34), ProTheme.dpi(ctx, 17), ProTheme.dpi(ctx, 38), ProTheme.dpi(ctx, 17));
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alp.gravity = Gravity.CENTER_HORIZONTAL;
            alp.topMargin = ProTheme.dpi(ctx, 16);
            col.addView(addBtn, alp);
            return col;
        }

        void hideKeyboard() {
            if (search == null) return;
            InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
            search.clearFocus();
        }

        void sync(EqStore.Settings s, EqStore.EqPreset active, int accent) {
            String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            List<EqStore.EqPreset> all = c.store.getPresets();
            StringBuilder sig = new StringBuilder();
            sig.append(accent).append('|').append(showBuiltIns).append('|').append(q).append('|').append(s.presetSort).append('|')
                    .append(s.presetFavOnly).append('|').append(active.id);
            for (EqStore.EqPreset p : all) {
                sig.append('|').append(p.id).append(':').append(p.name).append(':').append(p.favorite)
                        .append(':').append(p.builtIn).append(':').append(java.util.Arrays.hashCode(p.bands10));
            }
            ProWidgets.tintButton(filterBtn, accent, s.presetFavOnly ? 0.9f : 0f);
            ProWidgets.tintButton(sortBtn, accent, 0f);
            ProWidgets.tintButton(addBtn, accent, 0.55f);
            filterBtn.setContentDescription(ctx.getString(s.presetFavOnly
                    ? R.string.pro_filter_fav_on : R.string.pro_filter_fav_off));
            String sortLabel = s.presetSort == EqStore.SORT_AZ ? "A-Z"
                    : s.presetSort == EqStore.SORT_ZA ? "Z-A" : ctx.getString(R.string.pro_sort_default);
            sortBtn.setText(sortLabel);
            sortBtn.setContentDescription(ctx.getString(R.string.pro_sort_desc, sortLabel));
            ((MetalPanelDrawable) search.getBackground()).setAccent(accent);
            libTitle.setAccent(accent);
            userTitle.setAccent(accent);
            tintFrame(root, accent);
            String signature = sig.toString();
            if (signature.equals(lastSignature)) return;
            lastSignature = signature;

            List<EqStore.EqPreset> genres = new ArrayList<>();
            List<EqStore.EqPreset> others = new ArrayList<>();
            for (EqStore.EqPreset p : all) {
                if (!q.isEmpty() && !p.name.toLowerCase(Locale.ROOT).contains(q)) continue;
                if (s.presetFavOnly && !p.favorite) continue;
                if (EqStore.isGenrePreset(p.id)) genres.add(p); else others.add(p);
            }
            sortList(genres, s.presetSort);
            sortList(others, s.presetSort);
            if (s.presetSort == EqStore.SORT_DEFAULT) {
                // favorites first, stable otherwise
                List<EqStore.EqPreset> fav = new ArrayList<>();
                List<EqStore.EqPreset> rest = new ArrayList<>();
                for (EqStore.EqPreset p : others) (p.favorite ? fav : rest).add(p);
                others.clear();
                others.addAll(fav);
                others.addAll(rest);
            }

            buildGenreGrid(genres, active, accent);
            emptyGenres.setVisibility(genres.isEmpty() && others.isEmpty() ? View.VISIBLE : View.GONE);
            buildUserList(others, active, accent);
        }

        private static void sortList(List<EqStore.EqPreset> list, int mode) {
            if (mode == EqStore.SORT_AZ) {
                Collections.sort(list, (a, b) -> a.name.compareToIgnoreCase(b.name));
            } else if (mode == EqStore.SORT_ZA) {
                Collections.sort(list, (a, b) -> b.name.compareToIgnoreCase(a.name));
            }
        }

        private void buildGenreGrid(List<EqStore.EqPreset> genres, EqStore.EqPreset active, int accent) {
            genreGrid.removeAllViews();
            LinearLayout row = null;
            ProWidgets.GenreCard.Listener l = new ProWidgets.GenreCard.Listener() {
                @Override public void onPick(EqStore.EqPreset p) { c.pickPreset(p); }
                @Override public void onStar(EqStore.EqPreset p) { c.toggleFavorite(p); }
                @Override public void onLong(EqStore.EqPreset p, View anchor) { showRowMenu(p, anchor); }
            };
            // 2026-12-11: one title size for the whole grid.
            List<String> names = new ArrayList<>();
            for (EqStore.EqPreset g : genres) names.add(g.name);
            for (int i = 0; i < genres.size(); i++) {
                if (i % 2 == 0) {
                    row = new LinearLayout(ctx);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    // 2026-12-12: preset cards touch (owner: "The preset buttons don't need space between them."). Old:
                    // genreGrid.addView(row, fullWidth(ctx, i == 0 ? 0 : 4));
                    genreGrid.addView(row, fullWidth(ctx, 0));
                }
                EqStore.EqPreset p = genres.get(i);
                ProWidgets.GenreCard card = new ProWidgets.GenreCard(ctx);
                Bitmap art = ProIcons.optionalArt(ctx, p.id);
                card.bind(p, genreIcon(p.id), art, p.id.equals(active.id), accent);
                card.setListener(l);
                card.setTitleGroup(names);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                // 2026-12-12: no gap between the two cards in a row. Old:
                // if (i % 2 == 1) lp.leftMargin = ProTheme.dpi(ctx, 4);
                row.addView(card, lp);
            }
            if (genres.size() % 2 == 1 && row != null) {
                row.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
            }
        }

        private void buildUserList(List<EqStore.EqPreset> all, EqStore.EqPreset active, int accent) {
            userList.removeAllViews();
            // The heading promises user presets and favourites; the original built-ins fold away
            // behind one row (they are also in the Equalizer tab's preset list).
            List<EqStore.EqPreset> list = new ArrayList<>();
            int hidden = 0;
            for (EqStore.EqPreset p : all) {
                if (!p.builtIn || p.favorite || p.id.equals(active.id) || showBuiltIns) list.add(p);
                else hidden++;
            }
            ProWidgets.PresetRow.Listener l = new ProWidgets.PresetRow.Listener() {
                @Override public void onPick(EqStore.EqPreset p) { c.pickPreset(p); }
                @Override public void onStar(EqStore.EqPreset p) { c.toggleFavorite(p); }
                @Override public void onMore(EqStore.EqPreset p, View anchor) { showRowMenu(p, anchor); }
            };
            for (int i = 0; i < list.size(); i++) {
                EqStore.EqPreset p = list.get(i);
                ProWidgets.PresetRow row = new ProWidgets.PresetRow(ctx);
                row.bind(p, subtitle(p), p.id.equals(active.id), accent);
                row.setListener(l);
                // 2026-12-12: preset rows touch. Old:
                // userList.addView(row, fullWidth(ctx, i == 0 ? 0 : 4));
                userList.addView(row, fullWidth(ctx, 0));
            }
            if (hidden > 0 || showBuiltIns) {
                TextView more = label(ctx, showBuiltIns ? ctx.getString(R.string.pro_hide_builtins)
                        : ctx.getString(R.string.pro_show_builtins, hidden), 13.5f, ProTheme.lighten(accent, 0.25f), 0.04f);
                more.setGravity(Gravity.CENTER);
                int pv = ProTheme.dpi(ctx, 12);
                more.setPadding(0, pv, 0, pv);
                more.setOnClickListener(v -> {
                    showBuiltIns = !showBuiltIns;
                    c.resyncPresets();
                });
                userList.addView(more, fullWidth(ctx, 2));
            }
        }

        private String subtitle(EqStore.EqPreset p) {
            if (p.notes != null && !p.notes.trim().isEmpty()) return p.notes.trim();
            if (p.tags != null && !p.tags.trim().isEmpty()) return p.tags.trim();
            return ctx.getString(p.builtIn ? R.string.pro_sub_builtin : R.string.pro_sub_custom);
        }

        private static final int R_RENAME = 1, R_DUP = 2, R_COLOR = 3, R_DELETE = 4;

        private void showRowMenu(EqStore.EqPreset p, View anchor) {
            PopupMenu pm = new PopupMenu(ctx, anchor, Gravity.END);
            Menu m = pm.getMenu();
            m.add(0, R_RENAME, 0, R.string.pro_row_rename);
            m.add(0, R_DUP, 1, R.string.pro_row_duplicate);
            m.add(0, R_COLOR, 2, R.string.pro_row_color);
            if (c.store.getPresets().size() > 1) m.add(0, R_DELETE, 3, R.string.pro_row_delete);
            pm.setOnMenuItemClickListener(mi -> {
                switch (mi.getItemId()) {
                    case R_RENAME:
                        DrawerPanels.showRenameDialog(ctx, c.store, p, c.host.dialogHost());
                        return true;
                    case R_DUP: {
                        EqStore.EqPreset dup = p.copy("usr_" + UUID.randomUUID().toString().substring(0, 8),
                                ctx.getString(R.string.pro_copy_name, p.name), false);
                        c.store.addOrUpdatePreset(dup);
                        c.pickPreset(dup);
                        return true;
                    }
                    case R_COLOR:
                        DrawerPanels.showColorPicker(ctx, c.store, p, c.host.dialogHost());
                        return true;
                    case R_DELETE:
                        new AlertDialog.Builder(ctx)
                                .setTitle(ctx.getString(R.string.pro_delete_title, p.name))
                                .setMessage(p.builtIn ? R.string.pro_delete_builtin_msg : R.string.pro_delete_msg)
                                .setPositiveButton(R.string.pro_row_delete, (d, w) -> {
                                    if (c.store.deletePreset(p.id)) {
                                        EqService.startOrRefresh(ctx);
                                        c.host.refreshAllUi(true);
                                    }
                                })
                                .setNegativeButton(R.string.dialog_cancel, null)
                                .show();
                        return true;
                    default:
                        return false;
                }
            });
            pm.show();
        }

        static String genreIcon(String id) {
            if (id == null) return "music_note";
            switch (id) {
                case "genre_rock": return "electric_guitar";
                case "genre_pop": return "music_note";
                case "genre_jazz": return "sax";
                case "genre_classical": return "grand_piano";
                case "genre_electronic": return "piano";
                case "genre_hiphop": return "album";
                case "genre_acoustic": return "guitar";
                case "genre_vocal": return "mic";
                case "genre_podcast": return "podcasts";
                case "genre_cinema": return "movie";
                case "genre_bassboost": return "speaker";
                case "genre_gothic": return "dark_mode";  // 2026-12-13
                default: return "music_note";
            }
        }
    }

    // =============================================================================================
    // Plain icon view
    // =============================================================================================
    static final class IconView extends View {
        private final String name;
        private final float sizeDp;
        private int color = ProTheme.TEXT;

        IconView(Context ctx, String name, float sizeDp) {
            super(ctx);
            this.name = name;
            this.sizeDp = sizeDp;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void setColor(int c) { color = c; invalidate(); }

        @Override
        protected void onDraw(Canvas c) {
            ProIcons.draw(c, name, getWidth() / 2f, getHeight() / 2f, ProTheme.dp(getContext(), sizeDp), color);
        }
    }

}
