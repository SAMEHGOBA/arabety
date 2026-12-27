package com.sam.arabety.ui;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Data;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Fmt;
import com.sam.arabety.util.Maint;
import com.sam.arabety.util.Ui;

public class ServiceActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("سجل الصيانة");
        build();
        addFab("صيانة جديدة", v -> form());
        if (getIntent().getBooleanExtra("add", false)) content.post(() -> form());
    }

    @Override
    protected void build() {
        Db db = Db.get(this);
        String cur = Prefs.currency();

        MaterialCardView head = Ui.card(this);
        LinearLayout hb = Ui.inner(this, 16);
        double year = db.d1("SELECT COALESCE(SUM(cost),0) FROM service WHERE substr(date,1,4)=?", Dates.today().substring(0, 4));
        hb.addView(Ui.tv(this, "صيانة السنة دي", 16, true));
        hb.addView(Ui.tv(this, Fmt.moneyShort(year, cur), 24, true));
        head.addView(hb);
        add(head);

        add(Ui.h2(this, "اللي اتعمل"));

        MaterialCardView list = Ui.card(this);
        LinearLayout lb = Ui.inner(this, 6);
        Cursor c = db.q("SELECT id, date, odometer, category, cost, notes, next_km FROM service ORDER BY date DESC, id DESC");
        int n = 0;
        while (c.moveToNext()) {
            n++;
            final int id = c.getInt(0);
            String date = c.getString(1);
            int odo = c.getInt(2);
            String cat = c.getString(3);
            double cost = c.getDouble(4);
            String notes = c.getString(5);
            int nextKm = c.getInt(6);
            String sub = Dates.fmt(date) + " · " + Fmt.num(odo, 0) + " كم"
                    + (nextKm > 0 ? " · الجاي عند " + Fmt.num(nextKm, 0) : "")
                    + (notes == null || notes.isEmpty() ? "" : " · " + notes);
            lb.addView(Rows.row(this, cat, sub, Fmt.moneyShort(cost, cur), Ui.onSurface(this), null, v -> {
                new MaterialAlertDialogBuilder(this).setTitle("تحذف " + cat + "؟")
                        .setPositiveButton("احذف", (d, w) -> {
                            Db.get(this).delete("service", "id=?", id);
                            Data.changed(this);
                        }).setNegativeButton("لا", null).show();
                return true;
            }));
        }
        c.close();
        if (n == 0) lb.addView(Rows.empty(this, "مفيش صيانات مسجلة. سجّل أول صيانة وهنفكّرك باللي جاي."));
        list.addView(lb);
        add(list);

        add(Ui.h2(this, "فترات الصيانة في الأجواء الحارة"));
        MaterialCardView t = Ui.card(this);
        LinearLayout tb = Ui.inner(this, 16);
        for (String cat : new String[]{"زيت وفلتر", "فلتر هواء", "فلتر مكيف", "تغيير كفرات", "فحص فرامل", "تغيير بطارية"}) {
            tb.addView(Ui.kv(this, cat, Maint.intervalText(cat)));
        }
        t.addView(tb);
        add(t);
    }

    private void form() {
        final Db db = Db.get(this);
        int odo = (int) db.odometerEstimate();
        FormDialog.show(this, "صيانة جديدة", FormDialog.list(
                FormDialog.F.date("date", "التاريخ", Dates.today()),
                FormDialog.F.num("odo", "قراءة العداد (كم)", String.valueOf(odo)).req(),
                FormDialog.F.choice("cat", "نوع الصيانة", "زيت وفلتر", Maint.CATS),
                FormDialog.F.dec("cost", "التكلفة", ""),
                FormDialog.F.text("notes", "ملاحظات", ""),
                FormDialog.F.photo("photo", "صورة الفاتورة", ""),
                FormDialog.F.sw("remind", "فكّرني بالموعد الجاي", true)
        ), v -> {
            String cat = v.get("cat");
            double o = Fmt.parse(v.get("odo"), 0);
            ContentValues cv = new ContentValues();
            cv.put("date", v.get("date"));
            cv.put("odometer", o);
            cv.put("category", cat);
            cv.put("cost", Fmt.parse(v.get("cost"), 0));
            cv.put("notes", v.get("notes"));
            cv.put("photo", v.get("photo"));

            int[] iv = Maint.interval(cat);
            String nextDate = null;
            int nextKm = 0;
            if ("1".equals(v.get("remind"))) {
                if (iv[0] > 0) {
                    nextKm = (int) (o + iv[0]);
                    cv.put("next_km", nextKm);
                }
                if (iv[1] > 0) {
                    nextDate = Dates.addMonths(v.get("date"), iv[1]);
                    cv.put("next_date", nextDate);
                }
                ContentValues rem = new ContentValues();
                rem.put("title", cat + " — الجاي");
                rem.put("kind", "صيانة");
                rem.put("due_date", nextDate);
                rem.put("due_km", nextKm > 0 ? nextKm : null);
                rem.put("done", 0);
                db.insert("reminder", rem);
            }
            db.insert("service", cv);

            ContentValues car = new ContentValues();
            car.put("odometer", o);
            car.put("odometer_date", v.get("date"));
            db.update("car", car, null);

            Data.changed(this);
            Ui.toast(this, "اتسجلت الصيانة");
        });
    }
}
