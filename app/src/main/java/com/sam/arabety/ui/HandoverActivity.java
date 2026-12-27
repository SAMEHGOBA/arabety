package com.sam.arabety.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Pdf;
import com.sam.arabety.util.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class HandoverActivity extends BaseActivity {

    private ActivityResultLauncher<String> saver;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        saver = registerForActivityResult(new ActivityResultContracts.CreateDocument("application/pdf"), uri -> {
            if (uri != null) {
                try {
                    OutputStream os = getContentResolver().openOutputStream(uri, "wt");
                    write(os, null);
                    os.close();
                    Ui.toast(this, "اتحفظ النموذج");
                } catch (Exception e) {
                    Ui.toast(this, "الحفظ فشل: " + e.getMessage());
                }
            }
        });
        init("نموذج استلام وتسليم العربية");
        build();
    }

    @Override
    protected void build() {
        final Db db = Db.get(this);
        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        box.addView(Ui.tv(this, "ورقة استلام وتسليم", 16, true));
        box.addView(Ui.label(this, "نموذج جاهز للطباعة فيه قراءة العداد ومستوى الوقود وحالة العربية، بيحمي الطرفين لو العربية شغالة مع سائق أو مستعارة."));

        MaterialButton fill = Ui.button(this, "املأ النموذج وابعته", true);
        fill.setOnClickListener(v -> FormDialog.show(this, "بيانات التسليم", FormDialog.list(
                FormDialog.F.date("date", "التاريخ", Dates.today()),
                FormDialog.F.text("driver", "اسم اللي هيستلم", ""),
                FormDialog.F.num("odo", "قراءة العداد (كم)", String.valueOf((int) db.odometerEstimate())),
                FormDialog.F.choice("fuel", "مستوى الوقود", "نص", "فاضي", "ربع", "نص", "ثلاثة أرباع", "فوق التنك"),
                FormDialog.F.text("notes", "ملاحظات على حالة العربية", "")
        ), val -> {
            try {
                File out = new File(getCacheDir(), "handover.pdf");
                FileOutputStream fos = new FileOutputStream(out);
                write(fos, val);
                fos.close();
                share(out);
            } catch (Exception e) {
                Ui.toast(this, "مش قادر أعمل الملف: " + e.getMessage());
            }
        }));
        box.addView(fill);

        MaterialButton save = Ui.button(this, "احفظ النموذج PDF", false);
        save.setOnClickListener(v -> saver.launch("arabety-handover-" + Dates.today() + ".pdf"));
        box.addView(save);

        box.addView(Ui.label(this, "البنود اللي في النموذج: التاريخ، اسم المستلم، قراءة العداد، مستوى الوقود، حالة العربية والكفرات والزجاج، الإيصالات، والتوقيعات."));
        card.addView(box);
        add(card);
    }

    private void write(OutputStream os, Map<String, String> v) throws Exception {
        Db db = Db.get(this);
        String car = db.s1("SELECT name FROM car LIMIT 1");
        String date = v != null ? v.get("date") : Dates.today();
        String driver = v != null ? v.get("driver") : "";
        String odo = v != null ? v.get("odo") : String.valueOf((int) db.odometerEstimate());
        String fuel = v != null ? v.get("fuel") : "";
        String notes = v != null ? v.get("notes") : "";

        List<String> lines = new ArrayList<>();
        lines.add("العربية: " + (car == null ? "—" : car));
        lines.add("التاريخ: " + Dates.fmt(date));
        lines.add("المستلم: " + (driver == null ? "" : driver));
        lines.add("قراءة العداد: " + odo + " كم");
        lines.add("مستوى الوقود: " + (fuel == null ? "" : fuel));
        lines.add(" ");
        lines.add("حالة العربية وقت التسليم:");
        lines.add("☐ الكفرات والاستبن والضغط");
        lines.add("☐ الزيت وسائل التبريد");
        lines.add("☐ الأضواء والإشارات");
        lines.add("☐ المكيف");
        lines.add("☐ المساحات وماء الغسيل");
        lines.add("☐ الاستمارة والتأمين مع العربية");
        lines.add("☐ رخصة القيادة سارية");
        lines.add("☐ صور للعربية من الأربع جهات");
        lines.add("☐ إيصالات الصيانة الأخيرة");
        lines.add(" ");
        lines.add("ملاحظات: " + (notes == null ? "" : notes));
        lines.add(" ");
        lines.add("توقيع المسلّم: ..................................");
        lines.add("توقيع المستلم: ..................................");
        lines.add(" ");
        lines.add("اتولد من تطبيق عربيتي — " + Dates.fmt(Dates.today()) + " — العملة " + Prefs.currency());
        Pdf.write(os, "استلام وتسليم عربية", lines);
    }

    private void share(File f) {
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".files", f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/pdf");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "ابعت النموذج"));
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أفتح المشاركة");
        }
    }
}
