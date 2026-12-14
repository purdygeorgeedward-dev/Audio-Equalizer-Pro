package com.buddyapps.kokerqualizer;

import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class EqTileService extends TileService {

    public static void requestRefresh(Context ctx) {
        try {
            requestListeningState(ctx, new ComponentName(ctx, EqTileService.class));
        } catch (Throwable ignored) {}
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        syncTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        EqStore store = EqStore.get(this);
        store.updateSettings(s -> s.eqEnabled = !s.eqEnabled);
        EqService.startOrRefresh(this);
        syncTile();
    }

    private void syncTile() {
        Tile tile = getQsTile();
        if (tile == null) return;
        EqStore store = EqStore.get(this);
        boolean on = store.getSettings().eqEnabled;
        EqStore.EqPreset p = store.getActivePreset();
        tile.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        // 2026-12-08 renamed to Audio Equalizer Pro; old: tile.setLabel("Kokerqualizer");
        // 2026-12-14 renamed to Audio Everything Pro; old: tile.setLabel("Audio Equalizer Pro");
        tile.setLabel("Audio Everything Pro");
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(on ? (p != null ? p.name : "Active") : "Off");
        }
        tile.updateTile();
    }
}
