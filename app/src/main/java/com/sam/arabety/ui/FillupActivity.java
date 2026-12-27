package com.sam.arabety.ui;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Data;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Fmt;
import com.sam.arabety.util.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class FillupActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("سجل الوقود");
        build();
        addFab("تعبئة جديدة", v -> form());
        if (getIntent().getBooleanExtra("add", false)) content.post(() -> form());
    }

    @Override
    protected void build() {
        Db db = Db.get(this);
        String cur = Prefs.currency();

        MaterialCardView stat = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        box.addView(Ui.tv(this, "الاستهلاك", 16, true));

        double[] seg = segments(db);
        double avg = seg[0] > 0 ? seg[1] / seg[0] * 100 : 0;
        double last = seg[3] > 0 ? seg[2] / seg[3] * 100 : 0;

        box.addView(Ui.tv(this, avg > 0 ? Fmt.num(avg, 1) + " لتر/100 كم" : "لسه مفيش بيانات كفاية", 24, true));
        if (avg > 0) box.addView(Ui.kv(this, "يعني", Fmt.num(100 / avg, 1) + " كم لكل لتر"));
        if (last > 0) box.addView(Ui.kv(this, "آخر مرة", Fmt.num(last, 1) + " لتر/100 كم"));

        double month = db.d1("SELECT COALESCE(SUM(total),0) FROM fillup WHERE substr(date,1,7)=?", Dates.thisMonthKey());
        double monthLiters = db.d1("SELECT COALESCE(SUM(liters),0) FROM fillup WHERE substr(date,1,7)=?", Dates.thisMonthKey());
        box.addView(Ui.kv(this, "بنزين " + Dates.monthLabel(Dates.thisMonthKey()), Fmt.moneyShort(month, cur)));
        if (monthLiters > 0) box.addView(Ui.kv(this, "لترات الشهر", Fmt.num(monthLiters, 1) + " لتر"));
        if (seg[0] > 0) {
            double fuelCost = db.d1("SELECT COALESCE(SUM(total),0) FROM fillup");
            double km = db.d1("SELECT MAX(odometer) FROM fillup") - db.d1("SELECT MIN(odometer) FROM fillup");
            if (km > 0) box.addView(Ui.kv(this, "تكلفة كيلو البنزين", Fmt.num(fuelCost / km, 2) + " " + cur));
        }
        if (avg == 0) {
            box.addView(Rows.empty(this, "عشان نحسب الاستهلاك بدقة: سجّل تعبئتين «تانك كامل» على الأقل، وقراءة العداد مع كل تعبئة."));
        }
        stat.addView(box);
        add(stat);

        add(Ui.h2(this, "التعبئات"));

        MaterialCardView list = Ui.card(this);
        LinearLayout lb = Ui.inner(this, 6);
        Cursor c = db.q("SELECT id, date, odometer, liters, ppl, total, full_tank, fuel_kind FROM fillup ORDER BY date DESC, id DESC");
        int n = 0;
        while (c.moveToNext()) {
            n++;
            final int id = c.getInt(0);
            String date = c.getString(1);
            int odo = c.getInt(2);
            double liters = c.getDouble(3);
            double total = c.getDouble(5);
            int full = c.getInt(6);
            String kind = c.getString(7);
            String sub = Dates.fmt(date) + " · " + Fmt.num(liters, 1) + " لتر" + (full == 1 ? " · تانك كامل" : " · جزئي")
                    + (kind == null || kind.isEmpty() ? "" : " · " + kind);
            lb.addView(Rows.row(this, Fmt.num(odo, 0) + " كم", sub, Fmt.moneyShort(total, cur),
                    Ui.onSurface(this), null, v -> {
                confirmDelete(id);
                return true;
            }));
        }
        c.close();
        if (n == 0) lb.addView(Rows.empty(this, "مفيش تعبئات مسجلة لسه."));
        list.addView(lb);
        add(list);
    }

    /** returns {km, liters, lastKm, lastLiters} */
    private double[] segments(Db db) {
        List<double[]> rows = new ArrayList<>();
        Cursor c = db.q("SELECT odometer, liters, full_tank FROM fillup ORDER BY odometer ASC, id ASC");
        while (c.moveToNext()) rows.add(new double[]{c.getDouble(0), c.getDouble(1), c.getDouble(2)});
        c.close();
        double km = 0, liters = 0, lastKm = 0, lastLiters = 0;
        int prevFull = -1;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[2] != 1) continue;
            if (prevFull >= 0) {
                double segKm = rows.get(i)[0] - rows.get(prevFull)[0];
                double segL = 0;
                for (int j = prevFull + 1; j <= i; j++) segL += rows.get(j)[1];
                if (segKm > 0 && segL > 0) {
                    km += segKm;
                    liters += segL;
                    lastKm = segKm;
                    lastLiters = segL;
                }
            }
            prevFull = i;
        }
        return new double[]{km, liters, lastKm, lastLiters};
    }

    private void confirmDelete(final int id) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("تحذف التعبئة؟")
                .setMessage("هتتشال من السجل ومن الحسابات.")
                .setPositiveButton("احذف", (d, w) -> {
                    Db.get(this).delete("fillup", "id=?", id);
                    Data.changed(this);
                })
                .setNegativeButton("لا", null)
                .show();
    }

    private void form() {
        final Db db = Db.get(this);
        int odo = (int) db.odometerEstimate();
        List<String> kinds = new ArrayList<>();
        kinds.add("بنزين 80");
        kinds.add("بنزين 92");
        kinds.add("بنزين 95");
        kinds.add("سولار");
        kinds.add("غاز طبيعي");

        FormDialog.show(this, "تعبئة جديدة", FormDialog.list(
                FormDialog.F.date("date", "التاريخ", Dates.today()),
                FormDialog.F.num("odo", "قراءة العداد (كم)", String.valueOf(odo)).req(),
                FormDialog.F.choice("kind", "النوع", "بنزين 92", kinds.toArray(new String[0])),
                FormDialog.F.dec("liters", "عدد اللترات", ""),
                FormDialog.F.dec("ppl", "سعر اللتر", ""),
                FormDialog.F.dec("total", "المبلغ الإجمالي", ""),
                FormDialog.F.sw("full", "تانك كامل", true),
                FormDialog.F.text("station", "المحطة (اختياري)", ""),
                FormDialog.F.text("notes", "ملاحظات", ""),
                FormDialog.F.photo("photo", "صورة الإيصال", "")
        ), v -> {
            double liters = Fmt.parse(v.get("liters"), 0);
            double ppl = Fmt.parse(v.get("ppl"), 0);
            double total = Fmt.parse(v.get("total"), 0);
            if (liters > 0 && ppl > 0 && total <= 0) total = Math.round(liters * ppl * 100) / 100.0;
            else if (liters > 0 && total > 0 && ppl <= 0) ppl = Math.round(total / liters * 1000) / 1000.0;
            else if (ppl > 0 && total > 0 && liters <= 0) liters = Math.round(total / ppl * 100) / 100.0;
            if (liters <= 0 || total <= 0) {
                Ui.toast(this, "اكتب اتنين على الأقل: اللترات أو سعر اللتر أو المبلغ");
                return;
            }
            ContentValues cv = new ContentValues();
            cv.put("date", v.get("date"));
            cv.put("odometer", Fmt.parse(v.get("odo"), 0));
            cv.put("liters", liters);
            cv.put("ppl", ppl);
            cv.put("total", total);
            cv.put("full_tank", "1".equals(v.get("full")) ? 1 : 0);
            cv.put("fuel_kind", v.get("kind"));
            cv.put("station", v.get("station"));
            cv.put("notes", v.get("notes"));
            cv.put("photo", v.get("photo"));
            db.insert("fillup", cv);
            double o = Fmt.parse(v.get("odo"), 0);
            ContentValues car = new ContentValues();
            car.put("odometer", o);
            car.put("odometer_date", v.get("date"));
            db.update("car", car, null);
            Data.changed(this);
            Ui.toast(this, "اتسجلت التعبئة");
        });
    }
}
