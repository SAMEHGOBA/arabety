package com.sam.arabety.ui;

import android.content.ContentValues;
import android.content.Context;

import com.sam.arabety.data.Db;
import com.sam.arabety.util.Dates;

public class DemoData {

    public static void create(Context c) {
        Db db = Db.get(c);
        if (db.hasCar()) return;
        String today = Dates.today();

        ContentValues car = new ContentValues();
        car.put("name", "عربية تجريبية");
        car.put("make", "تويوتا");
        car.put("model", "كورولا");
        car.put("year", 2019);
        car.put("plate", "أ ب ج 123");
        car.put("fuel_type", "بنزين");
        car.put("odometer", 84200);
        car.put("odometer_date", today);
        car.put("currency", "ج.م");
        car.put("purchase_price", 450000);
        car.put("daily_km", 60);
        db.insert("car", car);

        addFill(db, Dates.addDays(today, -42), 83350, 38.5, 22.25, 1, "بنزين 92");
        addFill(db, Dates.addDays(today, -30), 83870, 20.0, 22.25, 0, "بنزين 92");
        addFill(db, Dates.addDays(today, -21), 84120, 35.0, 22.25, 1, "بنزين 92");
        addFill(db, Dates.addDays(today, -5), 84510, 33.0, 24.00, 1, "بنزين 95");

        ContentValues s = new ContentValues();
        s.put("date", Dates.addDays(today, -35));
        s.put("odometer", 83400);
        s.put("category", "زيت وفلتر");
        s.put("cost", 1450);
        s.put("notes", "زيت 5000 كم");
        s.put("next_km", 88400);
        s.put("next_date", Dates.addMonths(today, 5));
        db.insert("service", s);

        ContentValues e = new ContentValues();
        e.put("date", Dates.addDays(today, -12));
        e.put("category", "تأمين");
        e.put("amount", 3200);
        e.put("notes", "تأمين سنوي");
        db.insert("expense", e);

        ContentValues e2 = new ContentValues();
        e2.put("date", Dates.addDays(today, -3));
        e2.put("category", "غسيل");
        e2.put("amount", 60);
        db.insert("expense", e2);

        addReminder(db, "تجديد الاستمارة", Dates.addDays(today, 45));
        addReminder(db, "تأمين العربية", Dates.addDays(today, -3));
        addReminder(db, "الفحص الدوري", Dates.addDays(today, 9));

        ContentValues inst = new ContentValues();
        inst.put("monthly", 3200);
        inst.put("remaining", 38400);
        inst.put("due_day", 5);
        inst.put("active", 1);
        db.insert("installment", inst);

        ContentValues f = new ContentValues();
        f.put("date", Dates.addDays(today, -10));
        f.put("amount", 300);
        f.put("discount_deadline", Dates.addDays(today, 10));
        f.put("paid", 0);
        db.insert("fine", f);
    }

    private static void addFill(Db db, String date, int odo, double liters, double ppl, int full, String kind) {
        ContentValues cv = new ContentValues();
        cv.put("date", date);
        cv.put("odometer", odo);
        cv.put("liters", liters);
        cv.put("ppl", ppl);
        cv.put("total", Math.round(liters * ppl * 100) / 100.0);
        cv.put("full_tank", full);
        cv.put("fuel_kind", kind);
        db.insert("fillup", cv);
    }

    private static void addReminder(Db db, String title, String due) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("due_date", due);
        cv.put("done", 0);
        db.insert("reminder", cv);
    }
}
