package com.sam.arabety.ui;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Data;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Fmt;
import com.sam.arabety.util.Ui;

import java.util.Map;

public class CarEditActivity extends BaseActivity {

    private boolean opened;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init(Db.get(this).hasCar() ? "تعديل العربية" : "ضيف عربيتك");
        build();
    }

    @Override
    protected void build() {
        Db db = Db.get(this);
        if (!db.hasCar()) {
            MaterialCardView card = Ui.card(this);
            LinearLayout box = Ui.inner(this, 16);
            box.addView(Ui.tv(this, "بيانات العربية", 16, true));
            box.addView(Ui.label(this, "الماركة والموديل وقراءة العداد، وتقدر تعدّلها في أي وقت."));
            MaterialButton b = Ui.button(this, "افتح الاستمارة", true);
            b.setOnClickListener(v -> form());
            box.addView(b);
            card.addView(box);
            add(card);
            if (!opened) {
                opened = true;
                form();
            }
            return;
        }

        Cursor c = db.car();
        if (!c.moveToFirst()) {
            c.close();
            return;
        }
        final String name = c.getString(c.getColumnIndexOrThrow("name"));
        final String make = c.getString(c.getColumnIndexOrThrow("make"));
        final String model = c.getString(c.getColumnIndexOrThrow("model"));
        final int year = c.getInt(c.getColumnIndexOrThrow("year"));
        final String plate = c.getString(c.getColumnIndexOrThrow("plate"));
        final String fuel = c.getString(c.getColumnIndexOrThrow("fuel_type"));
        final double odo = c.getDouble(c.getColumnIndexOrThrow("odometer"));
        final double daily = c.getDouble(c.getColumnIndexOrThrow("daily_km"));
        c.close();

        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        box.addView(Ui.tv(this, "بيانات العربية", 16, true));
        box.addView(Ui.kv(this, "الاسم", name == null ? "" : name));
        box.addView(Ui.kv(this, "الماركة", (make == null ? "" : make) + " " + (model == null ? "" : model)));
        box.addView(Ui.kv(this, "سنة الصنع", year > 0 ? String.valueOf(year) : "—"));
        box.addView(Ui.kv(this, "اللوحة", plate == null || plate.isEmpty() ? "—" : plate));
        box.addView(Ui.kv(this, "الوقود", fuel == null ? "بنزين" : fuel));
        box.addView(Ui.kv(this, "العداد", Fmt.num(odo, 0) + " كم"));
        box.addView(Ui.kv(this, "متوسط المشي", daily > 0 ? Fmt.num(daily, 0) + " كم/يوم" : "—"));
        MaterialButton b = Ui.button(this, "عدّل البيانات", true);
        b.setOnClickListener(v -> form());
        box.addView(b);
        card.addView(box);
        add(card);
    }

    private void form() {
        final Db db = Db.get(this);
        String name = "عربيتي", make = "", model = "", year = "", plate = "", fuel = "بنزين",
                odo = "", daily = "50", purchase = "";
        Cursor c = db.car();
        if (c.moveToFirst()) {
            name = c.getString(c.getColumnIndexOrThrow("name"));
            make = c.getString(c.getColumnIndexOrThrow("make"));
            model = c.getString(c.getColumnIndexOrThrow("model"));
            year = String.valueOf(c.getInt(c.getColumnIndexOrThrow("year")));
            plate = c.getString(c.getColumnIndexOrThrow("plate"));
            fuel = c.getString(c.getColumnIndexOrThrow("fuel_type"));
            odo = String.valueOf((int) c.getDouble(c.getColumnIndexOrThrow("odometer")));
            daily = String.valueOf((int) c.getDouble(c.getColumnIndexOrThrow("daily_km")));
            purchase = String.valueOf((int) c.getDouble(c.getColumnIndexOrThrow("purchase_price")));
        }
        c.close();
        if (name == null) name = "عربيتي";
        if (fuel == null) fuel = "بنزين";

        FormDialog.show(this, "بيانات العربية", FormDialog.list(
                FormDialog.F.text("name", "اسم العربية (زي ما تحب تناديها)", name).req(),
                FormDialog.F.text("make", "الماركة (تويوتا، هيونداي...)", make),
                FormDialog.F.text("model", "الموديل (كورولا، إلنترا...)", model),
                FormDialog.F.num("year", "سنة الصنع", year),
                FormDialog.F.text("plate", "رقم اللوحة (اختياري)", plate),
                FormDialog.F.choice("fuel", "نوع الوقود", fuel, "بنزين", "بنزين وغاز طبيعي"),
                FormDialog.F.num("odo", "قراءة العداد دلوقتي (كم)", odo).req(),
                FormDialog.F.num("daily", "بتتمشى كام كيلو في اليوم تقريبًا", daily),
                FormDialog.F.num("purchase", "سعر شراء العربية (اختياري)", purchase),
                FormDialog.F.choice("currency", "العملة", Prefs.currency(), "ج.م", "ر.س", "د.إ", "د.ك")
        ), v -> {
            ContentValues cv = new ContentValues();
            cv.put("name", v.get("name"));
            cv.put("make", v.get("make"));
            cv.put("model", v.get("model"));
            cv.put("year", Fmt.parseInt(v.get("year"), 0));
            cv.put("plate", v.get("plate"));
            cv.put("fuel_type", v.get("fuel"));
            cv.put("odometer", Fmt.parse(v.get("odo"), 0));
            cv.put("odometer_date", Dates.today());
            cv.put("currency", v.get("currency"));
            cv.put("purchase_price", Fmt.parse(v.get("purchase"), 0));
            cv.put("daily_km", Fmt.parse(v.get("daily"), 0));
            Prefs.set("currency", v.get("currency"));
            if (db.hasCar()) db.update("car", cv, null);
            else db.insert("car", cv);
            Data.changed(this);
            Ui.toast(this, "اتحفظت بيانات العربية");
            finish();
        });
    }
}
