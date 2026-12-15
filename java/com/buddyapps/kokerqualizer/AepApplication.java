package com.buddyapps.kokerqualizer;

import android.app.Application;
import android.content.Context;

/**
 * 2026-12-15: the app's Application class. Its only job is to install {@link CrashLog} before anything
 * else in the app runs (activities, services, receivers, library start-up providers).
 */
public class AepApplication extends Application {
    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        CrashLog.install(this);
    }
}
