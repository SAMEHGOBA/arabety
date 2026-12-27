package com.sam.arabety.ui;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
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

public class FineActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("المخالفات");
        build();
        addFab("مخالفة جديدة", v -> form());
    }

    @Override
    protected void build() {
        final Db db = Db.get(this);
        String cur = Prefs.currency();

        MaterialCardView info = Ui.card(this);
        LinearLayout ib = Ui.inner(this, 16);
        ib.addView(Ui.tv(this, "بنفكّرك قبل ما الخصم يخلص", 16, true));
        ib.addView(Ui.label(this, "التطبيق مش بيستعلم عن المخالفات ومش بيسددها. انت بتسجّلها، واحنا بنفكّرك، وبنفتحلك البوابة الرسمية لو حبيت."));
        MaterialButton portal = Ui.button(this, "افتح بوابة المخالفات", false);
        portal.setOnClickListener(v -> {
            String url = "مصر".equals(Prefs.get("country", "مصر"))
                    ? "https://www.digital.gov.eg" : "https://www.absher.sa";
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e) {
                Ui.toast(this, "مفيش متصفح على الجهاز");
            }
        });
        ib.addView(portal);
        info.addView(ib);
        add(info);

        add(Ui.h2(this, "المخالفات المسجلة"));

        MaterialCardView list = Ui.card(this);
        LinearLayout lb = Ui.inner(this, 6);
        Cursor c = db.q("SELECT id, date, amount, discount_deadline, paid, notes FROM fine ORDER BY paid ASC, date DESC");
        int n = 0;
        while (c.moveToNext()) {
            n++;
            final int id = c.getInt(0);
            String date = c.getString(1);
            double amount = c.getDouble(2);
            String deadline = c.getString(3);
            final int paid = c.getInt(4);
            String chip = paid == 1 ? "مدفوعة" : (deadline == null || deadline.isEmpty() ? "" :
                    (Dates.daysFromToday(deadline) >= 0 ? "الخصم فاضل " + Dates.daysFromToday(deadline) + " يوم" : "الخصم خلص"));
            int color = paid == 1 ? 0xFF1B7F4B : (deadline != null && !deadline.isEmpty() && Dates.daysFromToday(deadline) <= 3
                    ? Ui.color(this, com.google.android.material.R.attr.colorError) : 0xFFB26A00);
            String sub = Dates.fmt(date) + (deadline == null || deadline.isEmpty() ? "" : " · آخر موعد للخصم " + Dates.fmt(deadline));
            lb.addView(Rows.row(this, "مخالفة", sub, Fmt.moneyShort(amount, cur), color, v ->
                    new MaterialAlertDialogBuilder(this).setTitle("المخالفة")
                            .setItems(new String[]{paid == 1 ? "علّمها كغير مدفوعة" : "علّمها كمدفوعة", "احذف"}, (d, w) -> {
                                if (w == 0) {
                                    ContentValues cv = new ContentValues();
                                    cv.put("paid", paid == 1 ? 0 : 1);
                                    db.update("fine", cv, "id=?", id);
                                    Data.changed(this);
                                } else {
                                    db.delete("fine", "id=?", id);
                                    Data.changed(this);
                                }
                            }).show(), null));
        }
        c.close();
        if (n == 0) lb.addView(Rows.empty(this, "مفيش مخالفات مسجلة."));
        list.addView(lb);
        add(list);
    }

    private void form() {
        final Db db = Db.get(this);
        FormDialog.show(this, "مخالفة جديدة", FormDialog.list(
                FormDialog.F.date("date", "تاريخ المخالفة", Dates.today()),
                FormDialog.F.dec("amount", "المبلغ", "").req(),
                FormDialog.F.date("deadline", "آخر موعد للخصم (اختياري)", Dates.addDays(Dates.today(), 30)),
                FormDialog.F.text("notes", "ملاحظات", ""),
                FormDialog.F.photo("photo", "صورة المخالفة", "")
        ), v -> {
            ContentValues cv = new ContentValues();
            cv.put("date", v.get("date"));
            cv.put("amount", Fmt.parse(v.get("amount"), 0));
            cv.put("discount_deadline", v.get("deadline"));
            cv.put("notes", v.get("notes"));
            cv.put("photo", v.get("photo"));
            cv.put("paid", 0);
            db.insert("fine", cv);
            Data.changed(this);
            Ui.toast(this, "اتسجلت المخالفة");
        });
    }
}
