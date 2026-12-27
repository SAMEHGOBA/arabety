package com.sam.arabety.util;

import android.content.Context;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Writes the stack trace of any crash to a file the user can send.
 * Installed first thing in App.onCreate so even a first-screen crash leaves evidence.
 */
public class Crash {

    private static File dir(Context c) {
        File d = new File(c.getFilesDir(), "crash");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static void install(final Context c) {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                save(c, e);
            } catch (Throwable ignored) {
            }
            if (prev != null) prev.uncaughtException(t, e);
        });
    }

    private static void save(Context c, Throwable e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        sw.write("عربيتي — تقرير مشكلة\n");
        sw.write("الوقت: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()) + "\n");
        try {
            sw.write("الإصدار: " + c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName + "\n");
        } catch (Exception ignored) {
        }
        sw.write("أندرويد: " + android.os.Build.VERSION.SDK_INT + " · " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + "\n\n");
        e.printStackTrace(pw);
        pw.flush();

        File d = dir(c);
        File f = new File(d, "crash-" + System.currentTimeMillis() + ".txt");
        try {
            java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
            fos.write(sw.toString().getBytes("UTF-8"));
            fos.close();
        } catch (Exception ignored) {
        }
        prune(d);
    }

    private static void prune(File d) {
        File[] files = d.listFiles();
        if (files == null || files.length <= 5) return;
        java.util.Arrays.sort(files, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
        for (int i = 0; i < files.length - 5; i++) files[i].delete();
    }

    public static File latest(Context c) {
        File[] files = dir(c).listFiles();
        if (files == null || files.length == 0) return null;
        File best = files[0];
        for (File f : files) if (f.lastModified() > best.lastModified()) best = f;
        return best;
    }
}
