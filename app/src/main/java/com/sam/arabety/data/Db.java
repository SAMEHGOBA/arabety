package com.sam.arabety.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class Db extends SQLiteOpenHelper {

    public static final String NAME = "arabety.db";
    public static final int VERSION = 1;

    public static final String[] TABLES = {
            "car", "reminder", "fillup", "service", "expense",
            "installment", "installment_payment", "fine", "doc", "price", "setting"
    };

    private static Db inst;

    public static synchronized Db get(Context c) {
        if (inst == null) inst = new Db(c.getApplicationContext());
        return inst;
    }

    private Db(Context c) {
        super(c, NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE car(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, make TEXT, model TEXT, year INTEGER, plate TEXT, fuel_type TEXT, odometer INTEGER, odometer_date TEXT, currency TEXT, purchase_price REAL, sale_price REAL, daily_km REAL)");
        db.execSQL("CREATE TABLE reminder(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, kind TEXT, due_date TEXT, due_km INTEGER, done INTEGER DEFAULT 0, notes TEXT)");
        db.execSQL("CREATE TABLE fillup(id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, odometer INTEGER, liters REAL, ppl REAL, total REAL, full_tank INTEGER, fuel_kind TEXT, station TEXT, notes TEXT, photo TEXT)");
        db.execSQL("CREATE TABLE service(id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, odometer INTEGER, category TEXT, cost REAL, notes TEXT, next_km INTEGER, next_date TEXT, photo TEXT)");
        db.execSQL("CREATE TABLE expense(id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, category TEXT, amount REAL, vat REAL, discount REAL, odometer INTEGER, notes TEXT, photo TEXT)");
        db.execSQL("CREATE TABLE installment(id INTEGER PRIMARY KEY AUTOINCREMENT, monthly REAL, remaining REAL, due_day INTEGER, active INTEGER DEFAULT 1, note TEXT)");
        db.execSQL("CREATE TABLE installment_payment(id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, amount REAL)");
        db.execSQL("CREATE TABLE fine(id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, amount REAL, discount_deadline TEXT, paid INTEGER DEFAULT 0, notes TEXT, photo TEXT)");
        db.execSQL("CREATE TABLE doc(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT, title TEXT, file TEXT, date TEXT, notes TEXT)");
        db.execSQL("CREATE TABLE price(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT, price REAL, effective TEXT, updated TEXT)");
        db.execSQL("CREATE TABLE setting(k TEXT PRIMARY KEY, v TEXT)");

        db.execSQL("INSERT INTO price(kind, price, effective, updated) VALUES('بنزين 80', 20.75, '2026-03-10', '2026-10-28')");
        db.execSQL("INSERT INTO price(kind, price, effective, updated) VALUES('بنزين 92', 22.25, '2026-03-10', '2026-10-28')");
        db.execSQL("INSERT INTO price(kind, price, effective, updated) VALUES('بنزين 95', 24.00, '2026-03-10', '2026-10-28')");
        db.execSQL("INSERT INTO price(kind, price, effective, updated) VALUES('سولار', 20.50, '2026-03-10', '2026-10-28')");
        db.execSQL("INSERT INTO price(kind, price, effective, updated) VALUES('غاز طبيعي', 13.00, '2026-03-10', '2026-10-28')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // schema v1 is the first release; future versions migrate here
    }

    private static String[] args(Object... a) {
        if (a == null || a.length == 0) return null;
        String[] out = new String[a.length];
        for (int i = 0; i < a.length; i++) out[i] = a[i] == null ? null : String.valueOf(a[i]);
        return out;
    }

    public Cursor q(String sql, Object... a) {
        return getReadableDatabase().rawQuery(sql, args(a));
    }

    public Cursor all(String table, String orderBy) {
        return getReadableDatabase().rawQuery("SELECT * FROM " + table
                + (orderBy == null ? "" : " ORDER BY " + orderBy), null);
    }

    public long insert(String table, ContentValues cv) {
        return getWritableDatabase().insert(table, null, cv);
    }

    public int update(String table, ContentValues cv, String where, Object... a) {
        return getWritableDatabase().update(table, cv, where, args(a));
    }

    public int delete(String table, String where, Object... a) {
        return getWritableDatabase().delete(table, where, args(a));
    }

    public double d1(String sql, Object... a) {
        Cursor c = q(sql, a);
        double v = 0;
        if (c.moveToFirst() && !c.isNull(0)) v = c.getDouble(0);
        c.close();
        return v;
    }

    public String s1(String sql, Object... a) {
        Cursor c = q(sql, a);
        String v = null;
        if (c.moveToFirst() && !c.isNull(0)) v = c.getString(0);
        c.close();
        return v;
    }

    public void setSetting(String k, String v) {
        ContentValues cv = new ContentValues();
        cv.put("k", k);
        cv.put("v", v);
        getWritableDatabase().insertWithOnConflict("setting", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public boolean hasCar() {
        Cursor c = q("SELECT COUNT(*) FROM car");
        boolean has = c.moveToFirst() && c.getInt(0) > 0;
        c.close();
        return has;
    }

    public Cursor car() {
        return q("SELECT * FROM car ORDER BY id LIMIT 1");
    }

    public double odometerEstimate() {
        Cursor c = car();
        double odo = 0;
        if (c.moveToFirst()) {
            odo = c.isNull(c.getColumnIndexOrThrow("odometer")) ? 0 : c.getDouble(c.getColumnIndexOrThrow("odometer"));
            String d = c.getString(c.getColumnIndexOrThrow("odometer_date"));
            double daily = c.isNull(c.getColumnIndexOrThrow("daily_km")) ? 0 : c.getDouble(c.getColumnIndexOrThrow("daily_km"));
            if (d != null && daily > 0) {
                long days = com.sam.arabety.util.Dates.daysFromToday(d);
                if (days < 0) odo += daily * (-days);
            }
        }
        c.close();
        return odo;
    }
}
