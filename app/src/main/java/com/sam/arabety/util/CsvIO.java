package com.sam.arabety.util;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.sam.arabety.data.Db;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;

/** the one place this app writes and reads CSV, used by both reports and settings */
public class CsvIO {

    public static String build(Context c) {
        Db db = Db.get(c);
        StringBuilder sb = new StringBuilder();
        sb.append('\ufeff');
        sb.append("النوع,التاريخ,البند,المبلغ,العداد,اللترات,ملاحظات\n");
        Cursor cur = db.q("SELECT date, fuel_kind, total, odometer, liters, notes FROM fillup ORDER BY date");
        while (cur.moveToNext()) {
            sb.append("تعبئة,").append(esc(cur.getString(0))).append(',').append(esc(cur.getString(1))).append(',')
                    .append(cur.getDouble(2)).append(',').append(cur.getDouble(3)).append(',')
                    .append(cur.getDouble(4)).append(',').append(esc(cur.getString(5))).append('\n');
        }
        cur.close();
        cur = db.q("SELECT date, category, cost, odometer, notes FROM service ORDER BY date");
        while (cur.moveToNext()) {
            sb.append("صيانة,").append(esc(cur.getString(0))).append(',').append(esc(cur.getString(1))).append(',')
                    .append(cur.getDouble(2)).append(',').append(cur.getDouble(3)).append(",,")
                    .append(esc(cur.getString(4))).append('\n');
        }
        cur.close();
        cur = db.q("SELECT date, category, amount, odometer, notes FROM expense ORDER BY date");
        while (cur.moveToNext()) {
            sb.append("مصروف,").append(esc(cur.getString(0))).append(',').append(esc(cur.getString(1))).append(',')
                    .append(cur.getDouble(2)).append(',').append(cur.getDouble(3)).append(",,")
                    .append(esc(cur.getString(4))).append('\n');
        }
        cur.close();
        return sb.toString();
    }

    public static void write(Context c, Uri uri) throws Exception {
        OutputStream os = c.getContentResolver().openOutputStream(uri, "wt");
        os.write(build(c).getBytes("UTF-8"));
        os.close();
    }

    public static class ImportResult {
        public int added;
        public int skipped;
        public String error;
        public boolean ok() {
            return error == null;
        }
    }

    private static final String[] HEADER = {"النوع", "التاريخ", "البند", "المبلغ", "العداد", "اللترات", "ملاحظات"};

    /**
     * Reads the whole file and validates it before writing anything:
     * the header must be ours, the type must be one we know, the date must parse.
     * Unknown rows are counted and skipped, never guessed into an expense.
     * Nothing is deleted or overwritten here.
     */
    public static ImportResult importFrom(Context c, Uri uri) throws Exception {
        ImportResult res = new ImportResult();
        InputStream in = c.getContentResolver().openInputStream(uri);
        if (in == null) {
            res.error = "مش قادر أفتح الملف";
            return res;
        }
        java.util.List<String> lines = new java.util.ArrayList<>();
        BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        String line;
        while ((line = br.readLine()) != null) lines.add(line);
        br.close();
        if (lines.isEmpty()) {
            res.error = "الملف فاضي";
            return res;
        }
        String head = lines.get(0).replace("\ufeff", "").trim();
        String[] cols = head.split(",");
        boolean headerOk = cols.length >= 3;
        for (int i = 0; i < Math.min(cols.length, HEADER.length); i++) {
            if (!cols[i].replace("\"", "").trim().equals(HEADER[i])) {
                headerOk = false;
                break;
            }
        }
        if (!headerOk) {
            res.error = "الملف مش بصيغة تصدير عربيتي — العناوين مختلفة، فمفيش حاجة اتضافت.";
            return res;
        }

        java.util.List<ContentValues> rows = new java.util.ArrayList<>();
        for (int li = 1; li < lines.size(); li++) {
            String raw = lines.get(li);
            if (raw.trim().isEmpty()) continue;
            String[] p = raw.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
            if (p.length < 3) {
                res.skipped++;
                continue;
            }
            String type = p[0].replace("\"", "").trim();
            String date = p[1].replace("\"", "").trim();
            String cat = p[2].replace("\"", "").trim();
            boolean fuel = type.equals("تعبئة") || type.equalsIgnoreCase("fuel");
            boolean service = type.equals("صيانة") || type.equalsIgnoreCase("service");
            boolean expense = type.equals("مصروف") || type.equalsIgnoreCase("expense");
            if (!fuel && !service && !expense) {
                res.skipped++;
                continue;
            }
            if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) {
                res.skipped++;
                continue;
            }
            double amount = p.length > 3 ? Fmt.parse(p[3], 0) : 0;
            double odo = p.length > 4 ? Fmt.parse(p[4], 0) : 0;
            double liters = p.length > 5 ? Fmt.parse(p[5], 0) : 0;
            String notes = p.length > 6 ? p[6].replace("\"", "").trim() : "";
            ContentValues cv = new ContentValues();
            cv.put("date", date);
            if (fuel) {
                cv.put("odometer", odo);
                cv.put("liters", liters);
                cv.put("total", amount);
                cv.put("full_tank", 1);
                cv.put("fuel_kind", cat);
                cv.put("notes", notes);
                rows.add(cvFor("fillup", cv));
            } else if (service) {
                cv.put("odometer", odo);
                cv.put("category", cat);
                cv.put("cost", amount);
                cv.put("notes", notes);
                rows.add(cvFor("service", cv));
            } else {
                cv.put("category", cat.isEmpty() ? "أخرى" : cat);
                cv.put("amount", amount);
                cv.put("notes", notes);
                rows.add(cvFor("expense", cv));
            }
        }
        if (rows.isEmpty()) {
            res.error = "مفيش صفوف مفهومة في الملف، فمفيش حاجة اتضافت.";
            return res;
        }
        Db db = Db.get(c);
        android.database.sqlite.SQLiteDatabase w = db.getWritableDatabase();
        w.beginTransaction();
        try {
            for (ContentValues cv : rows) {
                String table = cv.getAsString("__table");
                cv.remove("__table");
                w.insert(table, null, cv);
            }
            w.setTransactionSuccessful();
        } finally {
            w.endTransaction();
        }
        res.added = rows.size();
        return res;
    }

    private static ContentValues cvFor(String table, ContentValues cv) {
        ContentValues copy = new ContentValues(cv);
        copy.put("__table", table);
        return copy;
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.contains(",") || s.contains("\"") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
