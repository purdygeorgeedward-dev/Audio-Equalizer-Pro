package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 2026-12-15: crash logger (owner: "Should I add a crash logger?" "Yes. Definitely a must."). Android's
 * crash dialog shows no error text, so when the app crashes, the error is written to a file in the app's
 * own files folder (not the cache, so clearing the cache doesn't lose it) and shown on the next launch by
 * {@link CrashReportActivity}. Nothing leaves the phone. Installed as early as possible, from
 * {@link AepApplication#attachBaseContext}, so it also catches crashes in services, receivers and startup.
 */
final class CrashLog {
    private static final String FILE = "last-crash.txt";
    private static final int MAX_CHARS = 30_000;
    private static boolean installed;

    private CrashLog() {}

    static synchronized void install(Context ctx) {
        if (installed) return;
        installed = true;
        final Context app = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try { write(app, thread, error); } catch (Throwable ignored) { /* never block the crash itself */ }
            if (previous != null) previous.uncaughtException(thread, error);
            else { android.os.Process.killProcess(android.os.Process.myPid()); System.exit(10); }
        });
    }

    private static File file(Context ctx) { return new File(ctx.getFilesDir(), FILE); }

    /** The saved crash report, or null if there is none. */
    static String read(Context ctx) {
        File f = file(ctx);
        if (!f.isFile()) return null;
        try {
            byte[] b = java.nio.file.Files.readAllBytes(f.toPath());
            return new String(b, StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return null;
        }
    }

    static boolean has(Context ctx) { return file(ctx).isFile(); }

    static void clear(Context ctx) { file(ctx).delete(); }

    private static void write(Context ctx, Thread thread, Throwable error) throws Exception {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        String version = "?";
        long code = 0;
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            version = pi.versionName;
            code = Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
        } catch (Throwable ignored) { }
        pw.println("Audio Everything Pro " + version + " (code " + code + ")");
        pw.println("Time: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(new Date()));
        pw.println("Phone: " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE
                + " (SDK " + Build.VERSION.SDK_INT + ")");
        pw.println("Thread: " + (thread != null ? thread.getName() : "?"));
        pw.println();
        error.printStackTrace(pw);
        pw.flush();
        String text = sw.toString();
        if (text.length() > MAX_CHARS) text = text.substring(0, MAX_CHARS) + "\n...";
        File tmp = new File(ctx.getFilesDir(), FILE + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        if (!tmp.renameTo(file(ctx))) tmp.delete();
    }
}
