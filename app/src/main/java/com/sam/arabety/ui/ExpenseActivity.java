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
import com.sam.arabety.util.Ui;

public class ExpenseActivity extends BaseActivity {

    public static final String[] CATS = {
            "تأمين", "ترخيص ورسوم", "مواقف", "غسيل", "مخالفات", "أقساط",
            "قطع غيار", "كاوتش", "زيوت وسوائل", "أخرى"
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("المصاريف");
        build();
        addFab("مصروف جديد", v -> form());
        if (getIntent().getBooleanExtra("add", false)) content.post(() -> form());
    }

    @Override
    protected void build() {
        Db db = Db.get(this);
        String cur = Prefs.currency();

        MaterialCardView head = Ui.card(this);
        LinearLayout hb = Ui.inner(this, 16);
        double month = db.d1("SELECT COALESCE(SUM(amount),0) FROM expense WHERE substr(date,1,7)=?", Dates.thisMonthKey());
        hb.addView(Ui.tv(this, "مصاريف " + Dates.monthLabel(Dates.thisMonthKey()), 16, true));
        hb.addView(Ui.tv(this, Fmt.moneyShort(month, cur), 24, true));
        head.addView(hb);
        add(head);

        add(Ui.h2(this, "السجل"));

        MaterialCardView list = Ui.card(this);
        LinearLayout lb = Ui.inner(this, 6);
        Cursor c = db.q("SELECT id, date, category, amount, notes, vat, discount FROM expense ORDER BY date DESC, id DESC");
        int n = 0;
        while (c.moveToNext()) {
            n++;
            final int id = c.getInt(0);
            String date = c.getString(1);
            String cat = c.getString(2);
            double amount = c.getDouble(3);
            String notes = c.getString(4);
            String sub = Dates.fmt(date) + (notes == null || notes.isEmpty() ? "" : " · " + notes);
            lb.addView(Rows.row(this, cat, sub, Fmt.moneyShort(amount, cur), Ui.onSurface(this), null, v -> {
                new MaterialAlertDialogBuilder(this).setTitle("تحذف " + cat + "؟")
                        .setPositiveButton("احذف", (d, w) -> {
                            Db.get(this).delete("expense", "id=?", id);
                            Data.changed(this);
                        }).setNegativeButton("لا", null).show();
                return true;
            }));
        }
        c.close();
        if (n == 0) lb.addView(Rows.empty(this, "مفيش مصاريف مسجلة."));
        list.addView(lb);
        add(list);
    }

    private void form() {
        final Db db = Db.get(this);
        FormDialog.show(this, "مصروف جديد", FormDialog.list(
                FormDialog.F.date("date", "التاريخ", Dates.today()),
                FormDialog.F.choice("cat", "النوع", "تأمين", CATS),
                FormDialog.F.dec("amount", "المبلغ", "").req(),
                FormDialog.F.dec("vat", "ضريبة (اختياري)", ""),
                FormDialog.F.dec("discount", "خصم (اختياري)", ""),
                FormDialog.F.text("notes", "ملاحظات", ""),
                FormDialog.F.photo("photo", "صورة الفاتورة", "")
        ), v -> {
            ContentValues cv = new ContentValues();
            cv.put("date", v.get("date"));
            cv.put("category", v.get("cat"));
            cv.put("amount", Fmt.parse(v.get("amount"), 0));
            cv.put("vat", Fmt.parse(v.get("vat"), 0));
            cv.put("discount", Fmt.parse(v.get("discount"), 0));
            cv.put("notes", v.get("notes"));
            cv.put("photo", v.get("photo"));
            db.insert("expense", cv);
            Data.changed(this);
            Ui.toast(this, "اتسجل المصروف");
        });
    }
}
