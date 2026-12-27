package com.sam.arabety.ui;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.core.content.FileProvider;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.sam.arabety.data.Db;
import com.sam.arabety.util.Data;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Ui;

import java.io.File;

public class DocActivity extends BaseActivity {

    private static final String[] KINDS = {
            "استمارة / رخصة العربية", "رخصة القيادة", "التأمين", "صور العربية", "إيصال", "أخرى"
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("المستندات وصور العربية");
        build();
        addFab("ضيف صورة", v -> form());
    }

    @Override
    protected void build() {
        final Db db = Db.get(this);

        add(Ui.label(this, "صور المستندات وصور العربية بتتحفظ جوه التطبيق وتفتحها في أي وقت من غير إنترنت، وبتروح مع النسخة الاحتياطية."));

        MaterialCardView list = Ui.card(this);
        LinearLayout lb = Ui.inner(this, 12);
        Cursor c = db.q("SELECT id, kind, title, file, date FROM doc ORDER BY date DESC, id DESC");
        int n = 0;
        while (c.moveToNext()) {
            n++;
            final int id = c.getInt(0);
            String kind = c.getString(1);
            String title = c.getString(2);
            final String file = c.getString(3);
            String date = c.getString(4);
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            ImageView iv = new ImageView(this);
            iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 64)));
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            final File f = new File(getFilesDir(), file);
            if (f.exists()) {
                iv.setImageURI(Uri.fromFile(f));
            } else {
                iv.setImageResource(com.sam.arabety.R.drawable.ic_stat);
            }
            row.addView(iv);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(Ui.dp(this, 12), 0, 0, 0);
            col.addView(Ui.tv(this, title == null || title.isEmpty() ? kind : title, 15, true));
            col.addView(Ui.label(this, kind + " · " + Dates.fmt(date)));
            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.setOnClickListener(v -> openImage(f));
            row.setOnLongClickListener(v -> {
                new MaterialAlertDialogBuilder(this).setTitle("تحذف الصورة؟")
                        .setPositiveButton("احذف", (d, w) -> {
                            db.delete("doc", "id=?", id);
                            Data.changed(this);
                        }).setNegativeButton("لا", null).show();
                return true;
            });
            lb.addView(row);
        }
        c.close();
        if (n == 0) lb.addView(Rows.empty(this, "مفيش صور لسه. ضيف صورة الاستمارة أو التأمين أو عربيتك."));
        list.addView(lb);
        add(list);
    }

    private void openImage(File f) {
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".files", f);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "image/*");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أفتح الصورة");
        }
    }

    private void form() {
        final Db db = Db.get(this);
        FormDialog.show(this, "صورة جديدة", FormDialog.list(
                FormDialog.F.choice("kind", "النوع", KINDS[0], KINDS),
                FormDialog.F.text("title", "اسم المستند (اختياري)", ""),
                FormDialog.F.date("date", "التاريخ", Dates.today()),
                FormDialog.F.photo("photo", "الصورة", "").req(),
                FormDialog.F.text("notes", "ملاحظات", "")
        ), v -> {
            ContentValues cv = new ContentValues();
            cv.put("kind", v.get("kind"));
            cv.put("title", v.get("title"));
            cv.put("file", v.get("photo"));
            cv.put("date", v.get("date"));
            cv.put("notes", v.get("notes"));
            db.insert("doc", cv);
            Data.changed(this);
            Ui.toast(this, "اتحفظت الصورة");
        });
    }
}
