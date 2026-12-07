package com.buddyapps.kokerqualizer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.IBinder;

/**
 * Keeps the music player alive in the background and shows its media notification
 * (2026-12-07). Foreground only while music plays; paused, the notification can be swiped away.
 */
public class PlayerService extends Service implements PlayerEngine.Listener {

    static final String CHANNEL_ID = "player_playback";
    private static final int NOTIF_ID = 4107;
    static final String ACTION_UPDATE = "com.buddyapps.kokerqualizer.player.UPDATE";
    static final String ACTION_PLAY_PAUSE = "com.buddyapps.kokerqualizer.player.PLAY_PAUSE";
    static final String ACTION_NEXT = "com.buddyapps.kokerqualizer.player.NEXT";
    static final String ACTION_PREV = "com.buddyapps.kokerqualizer.player.PREV";
    static final String ACTION_STOP = "com.buddyapps.kokerqualizer.player.STOP";

    private static boolean running;
    private PlayerEngine engine;
    private boolean foreground;

    /** Start or refresh the service; while playing it runs in the foreground. */
    static void update(Context ctx, boolean playing) {
        // A running service follows the engine through its listener; only a start is needed here.
        if (running || !playing) return;
        Context app = ctx.getApplicationContext();
        Intent i = new Intent(app, PlayerService.class).setAction(ACTION_UPDATE);
        try {
            app.startForegroundService(i);
        } catch (Throwable ignored) {
            // Android refuses background starts in some states; the next tap in the app retries.
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        engine = PlayerEngine.get(this);
        engine.addListener(this);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                    getString(R.string.player_channel_name), NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String a = intent == null ? null : intent.getAction();
        if (ACTION_PLAY_PAUSE.equals(a)) engine.togglePlay();
        else if (ACTION_NEXT.equals(a)) engine.next();
        else if (ACTION_PREV.equals(a)) engine.previous();
        else if (ACTION_STOP.equals(a)) engine.stop();
        refresh();
        return START_NOT_STICKY;
    }

    @Override
    public void onPlayerChanged() { refresh(); }

    private void refresh() {
        int st = engine.state();
        boolean active = st == PlayerEngine.PLAYING || st == PlayerEngine.PREPARING;
        if (!engine.hasTrack() || (st == PlayerEngine.IDLE && !active)) {
            stopForegroundCompat(true);
            stopSelf();
            return;
        }
        Notification n = build();
        if (active) {
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
                } else {
                    startForeground(NOTIF_ID, n);
                }
                foreground = true;
            } catch (Throwable ignored) {}
        } else {
            stopForegroundCompat(false);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) try { nm.notify(NOTIF_ID, n); } catch (Throwable ignored) {}
        }
    }

    @SuppressWarnings("deprecation")
    private void stopForegroundCompat(boolean remove) {
        if (foreground) {
            if (Build.VERSION.SDK_INT >= 24) stopForeground(remove ? STOP_FOREGROUND_REMOVE : STOP_FOREGROUND_DETACH);
            else stopForeground(remove);
            foreground = false;
        } else if (remove) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIF_ID);
        }
    }

    private Notification build() {
        PlayerQueue.Track t = engine.current();
        int accent = ProTheme.accent(this);
        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_OPEN_PLAYER, true);
        PendingIntent openPi = PendingIntent.getActivity(this, 40, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        boolean playing = engine.state() == PlayerEngine.PLAYING || engine.state() == PlayerEngine.PREPARING;
        Notification.Builder b = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tile)
                .setContentTitle(t == null ? "" : t.title)
                .setContentText(t == null ? "" : (t.radio ? t.genre : t.artist))
                .setContentIntent(openPi)
                .setDeleteIntent(pi(ACTION_STOP, 44))
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setColor(accent)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(playing)
                .addAction(action("skip_previous", getString(R.string.player_prev), pi(ACTION_PREV, 41)))
                .addAction(action(playing ? "pause" : "play_arrow",
                        getString(playing ? R.string.player_pause : R.string.player_play), pi(ACTION_PLAY_PAUSE, 42)))
                .addAction(action("skip_next", getString(R.string.player_next), pi(ACTION_NEXT, 43)))
                .addAction(action("stop", getString(R.string.player_stop), pi(ACTION_STOP, 44)))
                .setStyle(new Notification.MediaStyle()
                        .setMediaSession(engine.session().getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2));
        if (engine.art() != null) b.setLargeIcon(engine.art());
        return b.build();
    }

    private PendingIntent pi(String action, int code) {
        Intent i = new Intent(this, PlayerService.class).setAction(action);
        return PendingIntent.getService(this, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification.Action action(String icon, String label, PendingIntent pi) {
        int px = Math.round(getResources().getDisplayMetrics().density * 24);
        Bitmap bm = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        ProIcons.draw(new Canvas(bm), icon, px / 2f, px / 2f, px, 0xFFFFFFFF);
        return new Notification.Action.Builder(Icon.createWithBitmap(bm), label, pi).build();
    }

    @Override
    public void onDestroy() {
        running = false;
        if (engine != null) engine.removeListener(this);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
