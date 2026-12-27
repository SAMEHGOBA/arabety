package com.sam.arabety.data;

import android.content.Context;
import android.database.Cursor;

import java.util.HashMap;
import java.util.Map;

public class Prefs {

    private static final Map<String, String> cache = new HashMap<>();
    private static Context ctx;

    public static void init(Context c) {
        ctx = c.getApplicationContext();
        reload();
    }

    public static void reload() {
        cache.clear();
        if (ctx == null) return;
        try {
            Cursor cur = Db.get(ctx).q("SELECT k, v FROM setting");
            while (cur.moveToNext()) {
                cache.put(cur.getString(0), cur.getString(1));
            }
            cur.close();
        } catch (Exception ignored) {
        }
    }

    public static String get(String k, String def) {
        String v = cache.get(k);
        return v == null ? def : v;
    }

    public static int getInt(String k, int def) {
        try {
            return Integer.parseInt(get(k, String.valueOf(def)).trim());
        } catch (Exception e) {
            return def;
        }
    }

    public static boolean getBool(String k, boolean def) {
        return "1".equals(get(k, def ? "1" : "0"));
    }

    public static void set(String k, String v) {
        cache.put(k, v);
        if (ctx != null) Db.get(ctx).setSetting(k, v);
    }

    public static void setBool(String k, boolean v) {
        set(k, v ? "1" : "0");
    }

    public static String currency() {
        return get("currency", "ج.م");
    }
}
