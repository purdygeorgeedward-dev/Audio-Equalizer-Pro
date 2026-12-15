package com.buddyapps.kokerqualizer;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.SystemClock;

/**
 * Exported receiver for platform-protected broadcasts only: boot and the Bluetooth
 * ACL/A2DP stack. The audio-effect session actions are handled by EqService's runtime
 * receiver instead, so no app can reach this component to drive session attach/detach or
 * to inject arbitrary extras (audit P1-1).
 */
public class BluetoothAndBootReceiver extends BroadcastReceiver {
    /**
     * Audit P1-1: the ACL and A2DP callbacks for one connection arrive as separate broadcasts, and a
     * hostile app that can reach these protected actions could otherwise start the service in a loop.
     * The same (action, address) inside this window is treated as one event.
     */
    private static final long DEDUPE_WINDOW_MS = 4000L;
    private static final Object DEDUPE_LOCK = new Object();
    private static String lastForwardKey = null;
    private static long lastForwardAt = 0L;

    private static boolean isDuplicate(String key) {
        long now = SystemClock.elapsedRealtime();
        synchronized (DEDUPE_LOCK) {
            if (key.equals(lastForwardKey) && now - lastForwardAt < DEDUPE_WINDOW_MS) return true;
            lastForwardKey = key;
            lastForwardAt = now;
            return false;
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        EqStore store = EqStore.get(context);

        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            if (store.getSettings().startOnBoot) {
                // Fix 2026-12-07 (bug 3): apps targeting Android 15+ may not start a mediaPlayback
                // foreground service from BOOT_COMPLETED (ForegroundServiceStartNotAllowedException),
                // so EqService's startForeground failed and the service stopped itself. On Android
                // 15+ the boot path now posts a one-tap "turn the EQ on" notification instead; the
                // tap opens the app, which starts the engine from the foreground as usual.
                // EqService.startOrRefresh(context);
                if (Build.VERSION.SDK_INT >= 35) {
                    postBootStartPrompt(context);
                } else {
                    EqService.startOrRefresh(context);
                }
            }
            return;
        }

        if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
            BluetoothDevice dev = EqService.extractBtDevice(intent);
            if (dev != null) forwardBt(context, EqService.ACTION_BT_CONNECTED, dev);
        } else if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) {
            BluetoothDevice dev = EqService.extractBtDevice(intent);
            if (dev != null) forwardBt(context, EqService.ACTION_BT_DISCONNECTED, dev);
        } else if (BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED.equals(action)) {
            int state = intent.getIntExtra(BluetoothA2dp.EXTRA_STATE, -1);
            BluetoothDevice dev = EqService.extractBtDevice(intent);
            if (dev != null) {
                if (state == BluetoothA2dp.STATE_CONNECTED) {
                    forwardBt(context, EqService.ACTION_BT_CONNECTED, dev);
                } else if (state == BluetoothA2dp.STATE_DISCONNECTED) {
                    forwardBt(context, EqService.ACTION_BT_DISCONNECTED, dev);
                }
            }
        }
    }

    /**
     * Bug 3 fix: shown at boot on Android 15+, where the engine can't start itself. Uses the
     * service's own channel and notification id, so the service notification replaces it once the
     * engine is running.
     */
    private static void postBootStartPrompt(Context context) {
        try {
            if (Build.VERSION.SDK_INT >= 33
                    && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    EqService.CHANNEL_ID,
                    context.getString(R.string.channel_name),
                    NotificationManager.IMPORTANCE_LOW);
            ch.setDescription(context.getString(R.string.channel_description));
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);

            Intent open = new Intent(context, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent openPi = PendingIntent.getActivity(context, 7, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification n = new Notification.Builder(context, EqService.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_tile)
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText("Tap to turn the equalizer on")
                    .setContentIntent(openPi)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .build();
            nm.notify(EqService.NOTIF_ID, n);
        } catch (Throwable t) {
            KokerLog.w("KokerBootReceiver", "Boot start prompt failed", t);
        }
    }

    private void forwardBt(Context context, String serviceAction, BluetoothDevice dev) {
        // getAddress() and getName() both require BLUETOOTH_CONNECT on Android 12+;
        // the user can revoke it while a paired-device broadcast is in flight.
        final String address;
        final String name;
        try {
            address = dev.getAddress();
            name = dev.getName();
        } catch (SecurityException ignored) {
            return;
        }
        if (address == null || address.isEmpty()) return;
        if (isDuplicate(serviceAction + "|" + address)) return;

        EqStore store = EqStore.get(context);
        EqStore.BtDeviceRule rule = store.findBtRule(address);
        if (rule == null || !rule.autoStart) return;

        Intent svc = new Intent(context, EqService.class);
        svc.setAction(serviceAction);
        svc.putExtra(EqService.EXTRA_BT_ADDRESS, address);
        if (name != null) svc.putExtra(EqService.EXTRA_BT_NAME, name);

        try {
            // 2026-12-15: counted start (see EqService.stopSafely). Old: context.startForegroundService(svc);
            EqService.startForegroundCounted(context, svc);
        } catch (Throwable t) {
            // Android 14+ background FGS restriction fallback: apply rule directly without crashing
            if (EqService.ACTION_BT_CONNECTED.equals(serviceAction)) {
                EqService.applyBtRuleDirect(context, rule, true);
            } else {
                String phoneId = store.getSettings().phonePresetId;
                if (phoneId != null && store.findPreset(phoneId) != null) {
                    store.updateSettings(s -> s.activePresetId = phoneId);
                    EqEngine.get(context).setAbFlatCompare(false);
                    EqEngine.get(context).applyCurrent();
                    KokerWidgetProvider.updateAll(context);
                    KokerMiniWidgetProvider.updateAll(context);
                    EqTileService.requestRefresh(context);
                }
            }
        }
    }
}
