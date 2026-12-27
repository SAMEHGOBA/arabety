package com.sam.arabety.ui;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Fmt;
import com.sam.arabety.util.Pdf;
import com.sam.arabety.util.Ui;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportsActivity extends BaseActivity {

    private String month = Dates.thisMonthKey();
    private ActivityResultLauncher<String> csvSaver;
    private ActivityResultLauncher<String> pdfSaver;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        csvSaver = registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
            if (uri != null) writeCsv(uri);
        });
        pdfSaver = registerForActivityResult(new ActivityResultContracts.CreateDocument("application/pdf"), uri -> {
            if (uri != null) writePdf(uri);
        });
        init("التقارير");
        build();
    }

    @Override
    protected void build() {
        final Db db = Db.get(this);
        final String cur = Prefs.currency();

        LinearLayout nav = Ui.row(this);
        MaterialButton prev = Ui.button(this, "‹", false);
        prev.setOnClickListener(v -> {
            month = Dates.shiftMonth(month, -1);
            content.removeAllViews();
            build();
        });
        MaterialButton next = Ui.button(this, "›", false);
        next.setOnClickListener(v -> {
            month = Dates.shiftMonth(month, 1);
            content.removeAllViews();
            build();
        });
        nav.addView(prev);
        nav.addView(Ui.tv(this, Dates.monthLabel(month), 18, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nav.addView(next);
        nav.setPadding(0, 0, 0, Ui.dp(this, 8));
        add(nav);

        double fuel = db.d1("SELECT COALESCE(SUM(total),0) FROM fillup WHERE substr(date,1,7)=?", month);
        double serv = db.d1("SELECT COALESCE(SUM(cost),0) FROM service WHERE substr(date,1,7)=?", month);
        double exp = db.d1("SELECT COALESCE(SUM(amount),0) FROM expense WHERE substr(date,1,7)=?", month);
        double total = fuel + serv + exp;
        double maxOdo = db.d1("SELECT MAX(odometer) FROM fillup WHERE substr(date,1,7)=?", month);
        double minOdo = db.d1("SELECT MIN(odometer) FROM fillup WHERE substr(date,1,7)=?", month);
        double km = maxOdo > minOdo ? maxOdo - minOdo : 0;

        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        box.addView(Ui.tv(this, "إجمالي الشهر", 14, false));
        box.addView(Ui.tv(this, Fmt.moneyShort(total, cur), 26, true));
        box.addView(Ui.kv(this, "بنزين", Fmt.moneyShort(fuel, cur)));
        box.addView(Ui.kv(this, "صيانة", Fmt.moneyShort(serv, cur)));
        box.addView(Ui.kv(this, "مصاريف", Fmt.moneyShort(exp, cur)));
        if (km > 0) {
            box.addView(Ui.kv(this, "مسافة الشهر", Fmt.num(km, 0) + " كم"));
            box.addView(Ui.kv(this, "تكلفة الكيلو", Fmt.num(total / km, 2) + " " + cur));
            box.addView(Ui.kv(this, "تكلفة اليوم", Fmt.num(total / 30, 1) + " " + cur));
        }
        card.addView(box);
        add(card);

        add(Ui.h2(this, "مصروف كل بند"));

        Map<String, Double> byCat = new LinkedHashMap<>();
        if (fuel > 0) byCat.put("بنزين", fuel);
        Cursor c = db.q("SELECT category, SUM(cost) FROM service WHERE substr(date,1,7)=? GROUP BY category ORDER BY SUM(cost) DESC", month);
        while (c.moveToNext()) byCat.put(c.getString(0), c.getDouble(1));
        c.close();
        c = db.q("SELECT category, SUM(amount) FROM expense WHERE substr(date,1,7)=? GROUP BY category ORDER BY SUM(amount) DESC", month);
        while (c.moveToNext()) {
            String k = c.getString(0);
            byCat.put(k, byCat.containsKey(k) ? byCat.get(k) + c.getDouble(1) : c.getDouble(1));
        }
        c.close();

        MaterialCardView catCard = Ui.card(this);
        LinearLayout cb = Ui.inner(this, 16);
        if (byCat.isEmpty()) {
            cb.addView(Rows.empty(this, "مفيش مصاريف مسجلة الشهر ده."));
        } else {
            for (Map.Entry<String, Double> e : byCat.entrySet()) {
                double pct = total > 0 ? e.getValue() / total : 0;
                LinearLayout row = Ui.row(this);
                row.addView(Ui.tv(this, e.getKey(), 14, false),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(Ui.tv(this, Fmt.moneyShort(e.getValue(), cur) + " · " + Math.round(pct * 100) + "%", 13, true));
                cb.addView(row);
                View bar = new View(this);
                bar.setBackgroundColor(Ui.primary(this));
                LinearLayout holder = new LinearLayout(this);
                holder.setBackgroundColor(Ui.color(this, com.google.android.material.R.attr.colorSurfaceVariant));
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, Ui.dp(this, 6), (float) Math.max(0.02, pct));
                holder.addView(bar, blp);
                LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
                hlp.topMargin = Ui.dp(this, 2);
                hlp.bottomMargin = Ui.dp(this, 10);
                cb.addView(holder, hlp);
            }
        }
        catCard.addView(cb);
        add(catCard);

        add(Ui.h2(this, "تكلفة الملكية"));
        MaterialCardView own = Ui.card(this);
        LinearLayout ob = Ui.inner(this, 16);
        double purchase = db.d1("SELECT COALESCE(purchase_price,0) FROM car LIMIT 1");
        double sale = db.d1("SELECT COALESCE(sale_price,0) FROM car LIMIT 1");
        double allFuel = db.d1("SELECT COALESCE(SUM(total),0) FROM fillup");
        double allServ = db.d1("SELECT COALESCE(SUM(cost),0) FROM service");
        double allExp = db.d1("SELECT COALESCE(SUM(amount),0) FROM expense");
        ob.addView(Ui.kv(this, "سعر الشراء", purchase > 0 ? Fmt.moneyShort(purchase, cur) : "مش مسجل"));
        ob.addView(Ui.kv(this, "كل المصاريف من الأول", Fmt.moneyShort(allFuel + allServ + allExp, cur)));
        if (sale > 0) {
            ob.addView(Ui.kv(this, "سعر البيع", Fmt.moneyShort(sale, cur)));
            ob.addView(Ui.tv(this, "صافي التكلفة: " + Fmt.moneyShort(purchase + allFuel + allServ + allExp - sale, cur), 15, true));
        } else {
            ob.addView(Ui.label(this, "لو بعت العربية، سجّل سعر البيع في بيانات العربية ونحسب لك صافي تكلفة الملكية."));
        }
        own.addView(ob);
        add(own);

        add(Ui.h2(this, "طلّع تقرير"));
        LinearLayout btns = Ui.row(this);
        MaterialButton csv = Ui.button(this, "تصدير CSV", true);
        csv.setOnClickListener(v -> csvSaver.launch("arabety-data-" + Dates.today() + ".csv"));
        MaterialButton pdf = Ui.button(this, "سجل الصيانة PDF", true);
        pdf.setOnClickListener(v -> pdfSaver.launch("arabety-maintenance-" + Dates.today() + ".pdf"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(Ui.dp(this, 8));
        btns.addView(csv, lp);
        btns.addView(pdf, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        add(btns);
        add(Ui.label(this, "CSV بيفتح في Excel أو Google Sheets، وفيه كل التعبئات والصيانات والمصاريف."));
    }

    private void writeCsv(Uri uri) {
        try {
            com.sam.arabety.util.CsvIO.write(this, uri);
            Ui.toast(this, "اتصدّر CSV");
        } catch (Exception e) {
            Ui.toast(this, "التصدير فشل: " + e.getMessage());
        }
    }

    private void writePdf(Uri uri) {
        try {
            Db db = Db.get(this);
            String cur = Prefs.currency();
            List<String> lines = new ArrayList<>();
            String car = db.s1("SELECT name FROM car LIMIT 1");
            lines.add("العربية: " + (car == null ? "—" : car));
            lines.add("التاريخ: " + Dates.fmt(Dates.today()));
            lines.add(" ");
            lines.add("سجل الصيانة");
            Cursor c = db.q("SELECT date, odometer, category, cost, notes FROM service ORDER BY date");
            while (c.moveToNext()) {
                lines.add("• " + Dates.fmt(c.getString(0)) + " — " + c.getString(2)
                        + " — " + Fmt.num(c.getDouble(1), 0) + " كم — "
                        + Fmt.moneyShort(c.getDouble(3), cur)
                        + (c.getString(4) == null || c.getString(4).isEmpty() ? "" : " — " + c.getString(4)));
            }
            c.close();
            lines.add(" ");
            lines.add("سجل التعبئات");
            c = db.q("SELECT date, odometer, liters, total FROM fillup ORDER BY date");
            while (c.moveToNext()) {
                lines.add("• " + Dates.fmt(c.getString(0)) + " — " + Fmt.num(c.getDouble(1), 0) + " كم — "
                        + Fmt.num(c.getDouble(2), 1) + " لتر — " + Fmt.moneyShort(c.getDouble(3), cur));
            }
            c.close();
            OutputStream os = getContentResolver().openOutputStream(uri, "wt");
            Pdf.write(os, "عربيتي — سجل الصيانة", lines);
            os.close();
            Ui.toast(this, "اتعمل ملف PDF");
        } catch (Exception e) {
            Ui.toast(this, "ملف PDF فشل: " + e.getMessage());
        }
    }
}
