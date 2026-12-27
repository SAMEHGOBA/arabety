package com.sam.arabety.backup;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;

import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Data;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class Backup {

    public static final int SCHEMA = 1;
    private static final String FILE_NAME = "arabety-backup.zip";
    private static final Object LOCK = new Object();
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Runnable pending;
    private static boolean running;

    public interface StatusListener {
        void onBackupStatus();
    }

    private static final List<StatusListener> listeners = new ArrayList<>();

    public static void addListener(StatusListener l) {
        if (!listeners.contains(l)) listeners.add(l);
    }

    public static void removeListener(StatusListener l) {
        listeners.remove(l);
    }

    private static void notifyStatus() {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                for (StatusListener l : new ArrayList<>(listeners)) {
                    try {
                        l.onBackupStatus();
                    } catch (Exception ignored) {
                    }
                }
            }
        });
    }

    public static File localFile(Context c) {
        File d = new File(c.getFilesDir(), "backup");
        if (!d.exists()) d.mkdirs();
        return new File(d, FILE_NAME);
    }

    public static String targetUri(Context c) {
        return Prefs.get("backup_uri", "");
    }

    public static String targetName(Context c) {
        return Prefs.get("backup_uri_name", "");
    }

    public static boolean configured(Context c) {
        return !targetUri(c).isEmpty();
    }

    public static boolean hasPermission(Context c, Uri uri) {
        try {
            for (android.content.UriPermission p : c.getContentResolver().getPersistedUriPermissions()) {
                if (p.getUri().equals(uri)) return p.isWritePermission();
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static String displayName(Context c, Uri uri) {
        try {
            Cursor cur = c.getContentResolver().query(uri, null, null, null, null);
            if (cur != null && cur.moveToFirst()) {
                int i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) return cur.getString(i);
            }
            if (cur != null) cur.close();
        } catch (Exception ignored) {
        }
        String s = uri.getLastPathSegment();
        return s == null ? "ملف النسخة" : s;
    }

    public static void setTarget(Context c, Uri uri) {
        try {
            c.getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Exception e) {
            try {
                c.getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {
            }
        }
        Prefs.set("backup_uri", uri.toString());
        Prefs.set("backup_uri_name", displayName(c, uri));
        Prefs.set("backup_configured_at", now());
        Prefs.setBool("backup_pending", true);
        runNow(c);
    }

    public static void clearTarget(Context c) {
        String u = targetUri(c);
        if (!u.isEmpty()) {
            try {
                c.getContentResolver().releasePersistableUriPermission(Uri.parse(u),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {
            }
        }
        Prefs.set("backup_uri", "");
        Prefs.set("backup_uri_name", "");
        Prefs.setBool("backup_pending", false);
        notifyStatus();
    }

    public static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
    }

    public static boolean lastOk(Context c) {
        return Prefs.getBool("backup_last_ok", false);
    }

    public static String lastAt(Context c) {
        return Prefs.get("backup_last_at", "");
    }

    public static String lastError(Context c) {
        return Prefs.get("backup_last_error", "");
    }

    public static boolean pending(Context c) {
        return Prefs.getBool("backup_pending", false);
    }

    public static void request(Context c) {
        final Context app = c.getApplicationContext();
        if (pending != null) MAIN.removeCallbacks(pending);
        pending = new Runnable() {
            @Override
            public void run() {
                runNow(app);
            }
        };
        MAIN.postDelayed(pending, 4000);
    }

    public static void runNow(Context c) {
        final Context app = c.getApplicationContext();
        if (pending != null) {
            MAIN.removeCallbacks(pending);
            pending = null;
        }
        synchronized (LOCK) {
            if (running) {
                Prefs.setBool("backup_pending", true);
                return;
            }
            running = true;
        }
        EXEC.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    doWork(app);
                } catch (Throwable t) {
                    Prefs.set("backup_last_at", now());
                    Prefs.setBool("backup_last_ok", false);
                    Prefs.set("backup_last_error", describe(t));
                    Prefs.setBool("backup_pending", true);
                } finally {
                    synchronized (LOCK) {
                        running = false;
                    }
                    notifyStatus();
                }
            }
        });
    }

    public static void onAppStart(Context c) {
        if (!configured(c)) return;
        Uri uri = Uri.parse(targetUri(c));
        if (!hasPermission(c, uri)) {
            Prefs.setBool("backup_last_ok", false);
            Prefs.set("backup_last_error", "الصلاحية على ملف النسخة اتلغت، والرفع التلقائي واقف. اختار ملف النسخة من جديد.");
            Prefs.setBool("backup_pending", true);
            return;
        }
        if (pending(c) || lastAt(c).isEmpty()) runNow(c);
    }

    private static String describe(Throwable t) {
        if (t instanceof SecurityException)
            return "مفيش صلاحية على ملف النسخة. اختار ملف النسخة من جديد.";
        if (t instanceof java.io.FileNotFoundException)
            return "ملف النسخة مش موجود أو اتقفل. اختار ملف تاني.";
        String m = t.getMessage();
        return "الرفع فشل: " + (m == null ? t.getClass().getSimpleName() : m);
    }

    private static void doWork(Context c) {
        Db db = Db.get(c);
        boolean empty;
        try {
            empty = !db.hasCar() && db.d1("SELECT COUNT(*) FROM fillup") == 0
                    && db.d1("SELECT COUNT(*) FROM expense") == 0;
        } catch (Exception e) {
            empty = true;
        }
        if (empty && lastAt(c).isEmpty()) {
            return;
        }

        File tmp = new File(c.getCacheDir(), "backup-build.zip");
        boolean ok = true;
        String error = "";
        long size = 0;
        try {
            buildZip(c, tmp);
            size = tmp.length();
            copyFile(tmp, localFile(c));
            Prefs.set("backup_local_at", now());
        } catch (Throwable t) {
            ok = false;
            error = "النسخة المحلية فشلت: " + describe(t);
        }

        String uriStr = targetUri(c);
        if (ok && !uriStr.isEmpty()) {
            Uri uri = Uri.parse(uriStr);
            if (!hasPermission(c, uri)) {
                ok = false;
                error = "الصلاحية على ملف النسخة اتلغت، والرفع التلقائي واقف. اختار ملف النسخة من جديد.";
            } else {
                OutputStream os = null;
                try {
                    ContentResolver cr = c.getContentResolver();
                    os = cr.openOutputStream(uri, "wt");
                    if (os == null) throw new IOException("مش قادر أفتح ملف النسخة للكتابة");
                    copyFile(tmp, os);
                    os.flush();
                } catch (Throwable t) {
                    ok = false;
                    error = describe(t);
                } finally {
                    try {
                        if (os != null) os.close();
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        Prefs.set("backup_last_at", now());
        Prefs.setBool("backup_last_ok", ok);
        Prefs.set("backup_last_error", error);
        Prefs.set("backup_last_size", String.valueOf(size));
        Prefs.setBool("backup_pending", !ok);
        notifyStatus();
    }

    public static void buildZip(Context c, File out) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "arabety");
        root.put("schema", SCHEMA);
        root.put("created_at", now());
        root.put("version", versionName(c));

        JSONObject tables = new JSONObject();
        Db db = Db.get(c);
        for (String t : Db.TABLES) {
            JSONArray arr = new JSONArray();
            Cursor cur = db.all(t, null);
            String[] cols = cur.getColumnNames();
            while (cur.moveToNext()) {
                JSONObject o = new JSONObject();
                for (int i = 0; i < cols.length; i++) {
                    switch (cur.getType(i)) {
                        case Cursor.FIELD_TYPE_NULL:
                            o.put(cols[i], JSONObject.NULL);
                            break;
                        case Cursor.FIELD_TYPE_INTEGER:
                            o.put(cols[i], cur.getLong(i));
                            break;
                        case Cursor.FIELD_TYPE_FLOAT:
                            o.put(cols[i], cur.getDouble(i));
                            break;
                        default:
                            o.put(cols[i], cur.getString(i));
                    }
                }
                arr.put(o);
            }
            cur.close();
            tables.put(t, arr);
        }
        root.put("tables", tables);

        ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(out)));
        try {
            zos.putNextEntry(new ZipEntry("backup.json"));
            zos.write(root.toString().getBytes("UTF-8"));
            zos.closeEntry();

            File media = new File(c.getFilesDir(), "media");
            File[] files = media.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (!f.isFile()) continue;
                    zos.putNextEntry(new ZipEntry("files/media/" + f.getName()));
                    copyFile(f, zos);
                    zos.closeEntry();
                }
            }
        } finally {
            zos.close();
        }
    }

    public static class Result {
        public final boolean ok;
        public final String message;

        Result(boolean ok, String message) {
            this.ok = ok;
            this.message = message;
        }
    }

    public static Result restore(Context c, Uri uri) {
        try {
            JSONObject root = null;
            Map<String, byte[]> files = new HashMap<>();
            InputStream in = c.getContentResolver().openInputStream(uri);
            if (in == null) return new Result(false, "مش قادر أفتح الملف");
            ZipInputStream zis = new ZipInputStream(new BufferedInputStream(in));
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                if ("backup.json".equals(e.getName())) {
                    root = new JSONObject(new String(readAll(zis), "UTF-8"));
                } else if (e.getName().startsWith("files/")) {
                    files.put(e.getName().substring("files/".length()), readAll(zis));
                }
                zis.closeEntry();
            }
            zis.close();

            if (root == null) return new Result(false, "الملف ده مش نسخة احتياطية من عربيتي");
            int schema = root.optInt("schema", 0);
            if (schema > SCHEMA)
                return new Result(false, "الملف ده من إصدار أحدث من التطبيق (نسخة " + schema + "). حدّث التطبيق الأول ثم حاول تاني.");
            if (schema < 1) return new Result(false, "الملف مش مقروء أو ناقص.");
            if (schema < SCHEMA && !migrate(root, schema))
                return new Result(false, "مش قادر أترجم بيانات النسخة القديمة دي.");

            JSONObject tables = root.optJSONObject("tables");
            if (tables == null) return new Result(false, "الملف ناقص، مفيش بيانات جواه.");

            try {
                File parent = localFile(c).getParentFile();
                if (parent != null) buildZip(c, new File(parent, "before-restore.zip"));
            } catch (Exception ignored) {
            }

            Map<String, String> keep = new HashMap<>();
            for (String k : new String[]{"backup_uri", "backup_uri_name", "backup_configured_at"})
                keep.put(k, Prefs.get(k, ""));

            SQLiteDatabase w = Db.get(c).getWritableDatabase();
            int rows = 0;
            w.beginTransaction();
            try {
                for (String t : Db.TABLES) {
                    w.delete(t, null, null);
                    JSONArray arr = tables.optJSONArray(t);
                    if (arr == null) continue;
                    Set<String> cols = columnsOf(w, t);
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.getJSONObject(i);
                        if ("setting".equals(t) && o.optString("k", "").startsWith("backup_")) continue;
                        ContentValues cv = new ContentValues();
                        Iterator<String> it = o.keys();
                        while (it.hasNext()) {
                            String k = it.next();
                            if (!cols.contains(k)) continue;
                            Object v = o.get(k);
                            if (v == null || v == JSONObject.NULL) cv.putNull(k);
                            else if (v instanceof Integer || v instanceof Long) cv.put(k, ((Number) v).longValue());
                            else if (v instanceof Double || v instanceof Float) cv.put(k, ((Number) v).doubleValue());
                            else if (v instanceof Boolean) cv.put(k, ((Boolean) v) ? 1 : 0);
                            else cv.put(k, String.valueOf(v));
                        }
                        w.insert(t, null, cv);
                        rows++;
                    }
                }
                for (Map.Entry<String, String> en : keep.entrySet()) {
                    if (en.getValue() == null || en.getValue().isEmpty()) continue;
                    ContentValues cv = new ContentValues();
                    cv.put("k", en.getKey());
                    cv.put("v", en.getValue());
                    w.insertWithOnConflict("setting", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                }
                w.setTransactionSuccessful();
            } finally {
                w.endTransaction();
            }

            File media = new File(c.getFilesDir(), "media");
            if (!media.exists()) media.mkdirs();
            for (Map.Entry<String, byte[]> en : files.entrySet()) {
                File f = new File(c.getFilesDir(), en.getKey());
                File parent = f.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                FileOutputStream fos = new FileOutputStream(f);
                try {
                    fos.write(en.getValue());
                } finally {
                    fos.close();
                }
            }

            Prefs.reload();
            Data.changed(c);
            return new Result(true, "اترجعت " + rows + " سجل" + (files.isEmpty() ? "" : " و" + files.size() + " ملف"));
        } catch (Throwable t) {
            return new Result(false, "الاستعادة فشلت: " + describe(t));
        }
    }

    private static boolean migrate(JSONObject root, int from) {
        return from == SCHEMA;
    }

    private static Set<String> columnsOf(SQLiteDatabase db, String table) {
        Set<String> cols = new HashSet<>();
        Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null);
        while (c.moveToNext()) cols.add(c.getString(1));
        c.close();
        return cols;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return out.toByteArray();
    }

    private static void copyFile(File f, File to) throws IOException {
        FileInputStream in = new FileInputStream(f);
        FileOutputStream out = new FileOutputStream(to);
        try {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } finally {
            in.close();
            out.close();
        }
    }

    private static void copyFile(File f, OutputStream out) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } finally {
            in.close();
        }
    }

    private static String versionName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }
}
