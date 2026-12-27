package com.sam.arabety.ui;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.sam.arabety.data.Db;
import com.sam.arabety.util.Fmt;
import com.sam.arabety.util.Maint;
import com.sam.arabety.util.Ui;

public class ScheduleActivity extends BaseActivity {

    private int odo;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("جدول الصيانة");
        odo = (int) Db.get(this).odometerEstimate();
        build();
    }

    @Override
    protected void build() {
        final Db db = Db.get(this);

        MaterialCardView head = Ui.card(this);
        LinearLayout hb = Ui.inner(this, 16);
        hb.addView(Ui.tv(this, "إيه المستحق عند عدادي؟", 16, true));
        hb.addView(Ui.kv(this, "العداد الحالي", Fmt.num(odo, 0) + " كم"));
        MaterialButton b = Ui.button(this, "غيّر قراءة العداد", false);
        b.setOnClickListener(v -> FormDialog.show(this, "قراءة العداد", FormDialog.list(
                FormDialog.F.num("odo", "قراءة العداد (كم)", String.valueOf(odo))
        ), v1 -> {
            odo = Fmt.parseInt(v1.get("odo"), odo);
            content.removeAllViews();
            build();
        }));
        hb.addView(b);
        head.addView(hb);
        add(head);

        add(Ui.h2(this, "المستحق"));

        MaterialCardView due = Ui.card(this);
        LinearLayout db2 = Ui.inner(this, 6);
        for (String cat : Maint.CATS) {
            int[] iv = Maint.interval(cat);
            if (iv[0] == 0 && iv[1] == 0) continue;
            Cursor c = db.q("SELECT odometer, date FROM service WHERE category=? ORDER BY date DESC LIMIT 1", cat);
            String status;
            int color;
            if (c.moveToFirst()) {
                int lastOdo = c.getInt(0);
                int next = iv[0] > 0 ? lastOdo + iv[0] : 0;
                if (next > 0) {
                    int left = next - odo;
                    if (left <= 0) {
                        status = "مستحق دلوقتي (فات " + Fmt.num(-left, 0) + " كم)";
                        color = Ui.color(this, com.google.android.material.R.attr.colorError);
                    } else if (left <= 1000) {
                        status = "قريب: فاضل " + Fmt.num(left, 0) + " كم";
                        color = 0xFFB26A00;
                    } else {
                        status = "بخير: عند " + Fmt.num(next, 0) + " كم";
                        color = 0xFF1B7F4B;
                    }
                } else {
                    status = "الفترة: " + Maint.intervalText(cat);
                    color = Ui.onSurfaceVariant(this);
                }
            } else {
                status = "معنديش سجل — الفترة المعتادة " + Maint.intervalText(cat);
                color = Ui.onSurfaceVariant(this);
            }
            c.close();
            db2.addView(Rows.row(this, cat, status, "", color, null, null));
        }
        due.addView(db2);
        add(due);

        add(Ui.h2(this, "الفترات المعتادة في الحر والغبار"));
        MaterialCardView table = Ui.card(this);
        LinearLayout tb = Ui.inner(this, 16);
        for (String cat : Maint.CATS) {
            tb.addView(Ui.kv(this, cat, Maint.intervalText(cat)));
        }
        table.addView(tb);
        add(table);
        add(Ui.label(this, "دي فترات معتادة مش إلزامية. دليل العربية بتاعك هو المرجع الأول."));
    }
}
