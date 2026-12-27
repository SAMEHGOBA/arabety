package com.sam.arabety.ui;

import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Data;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Fmt;
import com.sam.arabety.util.Ui;

public class InstallmentActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("أقساط العربية");
        build();
    }

    @Override
    protected void build() {
        final Db db = Db.get(this);
        final String cur = Prefs.currency();

        Cursor c = db.q("SELECT id, monthly, remaining, due_day, active FROM installment ORDER BY id DESC LIMIT 1");
        if (!c.moveToFirst()) {
            c.close();
            MaterialCardView card = Ui.card(this);
            LinearLayout box = Ui.inner(this, 18);
            box.addView(Ui.tv(this, "💳", 32, false));
            box.addView(Ui.tv(this, "مفيش أقساط مسجلة", 18, true));
            box.addView(Ui.label(this, "لو العربية عليها قسط، سجّل القسط الشهري والمبلغ المتبقي ويوم الاستحقاق، وهنقولك فاضل كام قسط وآخر قسط في شهر كام."));
            MaterialButton b = Ui.button(this, "ضيف الأقساط", true);
            b.setOnClickListener(v -> form());
            box.addView(b);
            card.addView(box);
            add(card);
            return;
        }
        final int id = c.getInt(0);
        final double monthly = c.getDouble(1);
        final double remaining = c.getDouble(2);
        final int dueDay = c.getInt(3);
        final int active = c.getInt(4);
        c.close();

        int count = monthly > 0 ? (int) Math.ceil(remaining / monthly) : 0;
        String lastMonth = monthly > 0 ? Dates.monthLabel(Dates.shiftMonth(Dates.thisMonthKey(), Math.max(0, count - 1))) : "—";

        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 18);
        box.addView(Ui.tv(this, "القسط الشهري", 14, false));
        box.addView(Ui.tv(this, Fmt.moneyShort(monthly, cur), 26, true));
        box.addView(Ui.kv(this, "المتبقي", Fmt.moneyShort(remaining, cur)));
        box.addView(Ui.kv(this, "فاضل", count + " قسط"));
        box.addView(Ui.kv(this, "آخر قسط في", lastMonth));
        box.addView(Ui.kv(this, "يوم الاستحقاق", "يوم " + dueDay + " من كل شهر"));

        if (active == 1 && remaining > 0) {
            MaterialButton paid = Ui.button(this, "دفعت القسط", true);
            paid.setOnClickListener(v -> {
                double amount = Math.min(monthly, remaining);
                ContentValues cv = new ContentValues();
                cv.put("date", Dates.today());
                cv.put("amount", amount);
                db.insert("installment_payment", cv);

                ContentValues ex = new ContentValues();
                ex.put("date", Dates.today());
                ex.put("category", "أقساط");
                ex.put("amount", amount);
                ex.put("notes", "قسط العربية");
                db.insert("expense", ex);

                double left = remaining - amount;
                ContentValues upd = new ContentValues();
                upd.put("remaining", left);
                if (left <= 0) upd.put("active", 0);
                db.update("installment", upd, "id=?", id);

                Data.changed(this);
                Ui.toast(this, left <= 0 ? "مبروك، خلصت الأقساط" : "اتسجل القسط، فاضل " + Fmt.moneyShort(left, cur));
            });
            box.addView(paid);
        } else if (remaining <= 0) {
            box.addView(Ui.tv(this, "🎉 الأقساط خلصت", 16, true));
        }
        MaterialButton edit = Ui.button(this, "تعديل بيانات الأقساط", false);
        edit.setOnClickListener(v -> form());
        box.addView(edit);
        card.addView(box);
        add(card);

        add(Ui.h2(this, "الأقساط اللي دفعت"));

        MaterialCardView list = Ui.card(this);
        LinearLayout lb = Ui.inner(this, 6);
        Cursor p = db.q("SELECT id, date, amount FROM installment_payment ORDER BY date DESC, id DESC");
        int n = 0;
        double total = 0;
        while (p.moveToNext()) {
            n++;
            total += p.getDouble(2);
            lb.addView(Rows.row(this, "قسط", Dates.fmt(p.getString(1)),
                    Fmt.moneyShort(p.getDouble(2), cur), Ui.onSurface(this), null, null));
        }
        p.close();
        if (n == 0) lb.addView(Rows.empty(this, "لسه مفيش أقساط مدفوعة مسجلة."));
        else lb.addView(Ui.kv(this, "إجمالي اللي دفعته", Fmt.moneyShort(total, cur)));
        list.addView(lb);
        add(list);
    }

    private void form() {
        final Db db = Db.get(this);
        double monthly = 0, remaining = 0;
        int dueDay = 5;
        Cursor c = db.q("SELECT monthly, remaining, due_day FROM installment ORDER BY id DESC LIMIT 1");
        if (c.moveToFirst()) {
            monthly = c.getDouble(0);
            remaining = c.getDouble(1);
            dueDay = c.getInt(2);
        }
        c.close();
        FormDialog.show(this, "بيانات الأقساط", FormDialog.list(
                FormDialog.F.dec("monthly", "القسط الشهري", monthly > 0 ? String.valueOf(monthly) : "").req(),
                FormDialog.F.dec("remaining", "المبلغ المتبقي", remaining > 0 ? String.valueOf(remaining) : "").req(),
                FormDialog.F.num("day", "يوم الاستحقاق في الشهر (1-28)", String.valueOf(dueDay))
        ), v -> {
            ContentValues cv = new ContentValues();
            cv.put("monthly", Fmt.parse(v.get("monthly"), 0));
            cv.put("remaining", Fmt.parse(v.get("remaining"), 0));
            int day = Fmt.parseInt(v.get("day"), 5);
            cv.put("due_day", Math.max(1, Math.min(28, day)));
            cv.put("active", 1);
            Cursor x = db.q("SELECT id FROM installment LIMIT 1");
            if (x.moveToFirst()) {
                db.update("installment", cv, "id=?", x.getInt(0));
            } else {
                db.insert("installment", cv);
            }
            x.close();
            Data.changed(this);
            Ui.toast(this, "اتحفظت بيانات الأقساط");
        });
    }
}
