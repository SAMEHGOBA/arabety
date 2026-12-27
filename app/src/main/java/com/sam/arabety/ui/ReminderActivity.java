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

public class ReminderActivity extends BaseActivity {

    private static final String[] KINDS = {
            "استمارة / رخصة العربية", "الفحص الدوري", "تأمين", "رخصة القيادة", "صيانة", "أخرى"
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("المواعيد والتذكيرات");
        build();
        addFab("موعد جديد", v -> form());
    }

    @Override
    protected void build() {
        final Db db = Db.get(this);

        MaterialCardView info = Ui.card(this);
        LinearLayout ib = Ui.inner(this, 16);
        ib.addView(Ui.tv(this, "بنفكّرك قبل كل موعد", 16, true));
        ib.addView(Ui.label(this, "٣٠ يوم و٧ أيام ويوم قبل التاريخ، وقبل موعد الكيلومتر لو أقرب. التنبيه بيوصلك على الموبايل."));
        ib.addView(Ui.label(this, "انت اللي بتكتب التواريخ، والتطبيق مش متصل بأي جهة حكومية."));
        MaterialButton portal = Ui.button(this, "افتح بوابة التجديد", false);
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

        add(Ui.h2(this, "المواعيد الجاية"));

        MaterialCardView list = Ui.card(this);
        LinearLayout lb = Ui.inner(this, 6);
        Cursor c = db.q("SELECT id, title, due_date, due_km, done FROM reminder ORDER BY done ASC, due_date ASC");
        int n = 0;
        while (c.moveToNext()) {
            n++;
            final int id = c.getInt(0);
            String title = c.getString(1);
            String due = c.getString(2);
            int km = c.getInt(3);
            int done = c.getInt(4);
            String sub;
            int color;
            String chip;
            if (done == 1) {
                sub = "خلص";
                chip = "تم";
                color = 0xFF1B7F4B;
            } else if (due == null || due.isEmpty()) {
                sub = km > 0 ? "عند " + Fmt.num(km, 0) + " كم" : "مفيش تاريخ";
                chip = "";
                color = Ui.onSurfaceVariant(this);
            } else {
                long d = Dates.daysFromToday(due);
                sub = Dates.fmt(due) + (km > 0 ? " · أو " + Fmt.num(km, 0) + " كم" : "");
                chip = d < 0 ? "متأخر " + (-d) + " يوم" : (d == 0 ? "النهاردة" : "بعد " + d + " يوم");
                color = d < 0 ? Ui.color(this, com.google.android.material.R.attr.colorError)
                        : d <= 30 ? 0xFFB26A00 : 0xFF1B7F4B;
            }
            lb.addView(Rows.row(this, title, sub, chip, color, v -> {
                new MaterialAlertDialogBuilder(this).setTitle(title)
                        .setItems(new String[]{"علّمه كإنه خلص", "عدّل", "احذف"}, (d, w) -> {
                            if (w == 0) {
                                ContentValues cv = new ContentValues();
                                cv.put("done", 1);
                                db.update("reminder", cv, "id=?", id);
                                Data.changed(this);
                            } else if (w == 1) {
                                edit(id);
                            } else {
                                db.delete("reminder", "id=?", id);
                                Data.changed(this);
                            }
                        }).show();
            }, null));
        }
        c.close();
        if (n == 0) lb.addView(Rows.empty(this, "مفيش مواعيد. ضيف رخصة العربية والتأمين والفحص."));
        list.addView(lb);
        add(list);
    }

    private void edit(int id) {
        Db db = Db.get(this);
        Cursor c = db.q("SELECT title, kind, due_date, due_km, notes FROM reminder WHERE id=?", id);
        if (!c.moveToFirst()) {
            c.close();
            return;
        }
        String title = c.getString(0);
        String kind = c.getString(1);
        String due = c.getString(2);
        int km = c.getInt(3);
        String notes = c.getString(4);
        c.close();
        showForm(id, title, kind, due, km, notes);
    }

    private void form() {
        showForm(0, "", KINDS[0], Dates.today(), 0, "");
    }

    private void showForm(final int id, String title, String kind, String due, int km, String notes) {
        final Db db = Db.get(this);
        FormDialog.show(this, id == 0 ? "موعد جديد" : "تعديل الموعد", FormDialog.list(
                FormDialog.F.text("title", "اسم الموعد", title).req(),
                FormDialog.F.choice("kind", "النوع", kind == null ? KINDS[0] : kind, KINDS),
                FormDialog.F.date("due", "التاريخ", due == null || due.isEmpty() ? Dates.today() : due),
                FormDialog.F.num("km", "أو عند قراءة عداد (اختياري)", km > 0 ? String.valueOf(km) : ""),
                FormDialog.F.text("notes", "ملاحظات", notes == null ? "" : notes)
        ), v -> {
            ContentValues cv = new ContentValues();
            cv.put("title", v.get("title"));
            cv.put("kind", v.get("kind"));
            cv.put("due_date", v.get("due"));
            cv.put("due_km", Fmt.parseInt(v.get("km"), 0));
            cv.put("notes", v.get("notes"));
            if (id == 0) {
                cv.put("done", 0);
                db.insert("reminder", cv);
            } else {
                db.update("reminder", cv, "id=?", id);
            }
            Data.changed(this);
            Ui.toast(this, "اتحفظ الموعد");
        });
    }
}
