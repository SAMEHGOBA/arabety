package com.sam.arabety.ui;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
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

public class FuelPricesActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("أسعار البنزين");
        build();
    }

    @Override
    protected void build() {
        final Db db = Db.get(this);
        final String cur = Prefs.currency();

        MaterialCardView note = Ui.card(this);
        LinearLayout nb = Ui.inner(this, 16);
        nb.addView(Ui.tv(this, "أسعار محفوظة جوه التطبيق", 16, true));
        nb.addView(Ui.label(this, "التطبيق مش متصل بمصدر رسمي، فالسعر اللي تحت هو آخر سعر محفوظ بتاريخه. لو السعر اتغير في المحطة، عدّله هنا بإيدك."));
        MaterialButton open = Ui.button(this, "افتح صفحة الأسعار على النت", false);
        open.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://sayartiplus.com/fuel-prices/egypt/")));
            } catch (Exception e) {
                Ui.toast(this, "مفيش متصفح على الجهاز");
            }
        });
        nb.addView(open);
        note.addView(nb);
        add(note);

        add(Ui.h2(this, "الأسعار"));

        MaterialCardView list = Ui.card(this);
        LinearLayout lb = Ui.inner(this, 6);
        Cursor c = db.q("SELECT id, kind, price, effective, updated FROM price ORDER BY id");
        while (c.moveToNext()) {
            final int id = c.getInt(0);
            String kind = c.getString(1);
            double price = c.getDouble(2);
            String eff = c.getString(3);
            String upd = c.getString(4);
            lb.addView(Rows.row(this, kind, "ساري من " + Dates.fmt(eff) + " · آخر تعديل " + Dates.fmt(upd),
                    Fmt.num(price, 2) + " " + cur, Ui.onSurface(this), v -> edit(id, kind, price, eff), null));
        }
        c.close();
        list.addView(lb);
        add(list);

        add(Ui.label(this, "الأسعار دي منقولة من صفحة سيارتي+ (مصدرها وزارة البترول) بتاريخ ٢٨ أكتوبر ٢٠٢٦، وسارية من ١٠ مارس ٢٠٢٦."));
    }

    private void edit(final int id, String kind, double price, String eff) {
        final Db db = Db.get(this);
        FormDialog.show(this, kind, FormDialog.list(
                FormDialog.F.dec("price", "السعر", String.valueOf(price)).req(),
                FormDialog.F.date("eff", "ساري من", eff)
        ), v -> {
            ContentValues cv = new ContentValues();
            cv.put("price", Fmt.parse(v.get("price"), price));
            cv.put("effective", v.get("eff"));
            cv.put("updated", Dates.today());
            db.update("price", cv, "id=?", id);
            Data.changed(this);
            Ui.toast(this, "اتعدّل السعر");
        });
    }
}
