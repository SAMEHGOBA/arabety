package com.sam.arabety.ui;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.sam.arabety.backup.Backup;
import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Data;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Fmt;
import com.sam.arabety.util.Ui;

import java.io.InputStream;
import java.io.OutputStream;

public class SettingsActivity extends BaseActivity implements Backup.StatusListener {

    private ActivityResultLauncher<String> pickBackupFile;
    private ActivityResultLauncher<String[]> openBackupFile;
    private ActivityResultLauncher<String> csvSaver;
    private ActivityResultLauncher<String[]> csvOpener;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pickBackupFile = registerForActivityResult(new ActivityResultContracts.CreateDocument("application/zip"), uri -> {
            if (uri != null) {
                Backup.setTarget(this, uri);
                Ui.toast(this, "تمام، النسخة هترفع لوحدها على الملف ده");
                rebuild();
            }
        });
        openBackupFile = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri != null) confirmRestore(uri);
        });
        csvSaver = registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
            if (uri != null) exportCsv(uri);
        });
        csvOpener = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri != null) importCsv(uri);
        });
        init("الإعدادات");
        build();
        Backup.addListener(this);
    }

    @Override
    protected void onDestroy() {
        Backup.removeListener(this);
        super.onDestroy();
    }

    @Override
    public void onBackupStatus() {
        rebuild();
    }

    private void rebuild() {
        if (content != null) {
            content.removeAllViews();
            build();
        }
    }

    @Override
    protected void build() {
        final Db db = Db.get(this);

        MaterialCardView car = Ui.card(this);
        LinearLayout cb = Ui.inner(this, 16);
        cb.addView(Ui.tv(this, "العربية", 16, true));
        String name = db.s1("SELECT name FROM car LIMIT 1");
        cb.addView(Ui.label(this, name == null ? "مفيش عربية مسجلة" : name));
        MaterialButton editCar = Ui.button(this, "تعديل بيانات العربية", false);
        editCar.setOnClickListener(v -> open(CarEditActivity.class));
        cb.addView(editCar);
        car.addView(cb);
        add(car);

        MaterialCardView backup = Ui.card(this);
        LinearLayout bb = Ui.inner(this, 16);
        bb.addView(Ui.tv(this, "النسخة الاحتياطية", 16, true));

        boolean configured = Backup.configured(this);
        if (configured) {
            bb.addView(Ui.kv(this, "الملف", Backup.targetName(this)));
            bb.addView(Ui.kv(this, "آخر رفع", Backup.lastAt(this).isEmpty() ? "لسه" : Backup.lastAt(this)));
            boolean ok = Backup.lastOk(this);
            TextView status = Ui.tv(this, ok ? "✔ الرفع شغال" : "✖ الرفع التلقائي واقف", 14, true);
            status.setTextColor(ok ? 0xFF1B7F4B : Ui.color(this, com.google.android.material.R.attr.colorError));
            bb.addView(status);
            if (!ok && !Backup.lastError(this).isEmpty()) {
                TextView err = Ui.tv(this, Backup.lastError(this), 13, false);
                err.setTextColor(Ui.color(this, com.google.android.material.R.attr.colorError));
                bb.addView(err);
            }
        } else {
            bb.addView(Ui.label(this, "مش متظبطة. اختار ملف النسخة مرة واحدة، وبعدها كل تعديل بيترفع لوحده — من غير ما تفتكر تعمل نسخة."));
        }
        String localAt = Prefs.get("backup_local_at", "");
        bb.addView(Ui.kv(this, "نسخة على الموبايل", localAt.isEmpty() ? "لسه" : localAt));

        MaterialButton choose = Ui.button(this, configured ? "اختار ملف تاني" : "اختار ملف النسخة", true);
        choose.setOnClickListener(v -> pickBackupFile.launch("arabety-backup.zip"));
        bb.addView(choose, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout row = Ui.row(this);
        MaterialButton now = Ui.button(this, "ارفع دلوقتي", false);
        now.setOnClickListener(v -> {
            if (!Backup.configured(this)) {
                Ui.toast(this, "اختار ملف النسخة الأول");
                return;
            }
            Backup.runNow(this);
            Ui.toast(this, "بجرب الرفع...");
        });
        MaterialButton restore = Ui.button(this, "استعادة من ملف", false);
        restore.setOnClickListener(v -> openBackupFile.launch(new String[]{"application/zip", "application/octet-stream", "*/*"}));
        row.addView(now, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(restore, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bb.addView(row);

        if (configured) {
            MaterialButton unlink = Ui.button(this, "شيل الربط بملف النسخة", false);
            unlink.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                    .setTitle("تشيل الربط؟")
                    .setMessage("الرفع التلقائي هيقف، والنسخة المحلية على الموبايل تفضل زي ما هي.")
                    .setPositiveButton("شيل", (d, w) -> {
                        Backup.clearTarget(this);
                        rebuild();
                    })
                    .setNegativeButton("لا", null).show());
            bb.addView(unlink);
        }
        bb.addView(Ui.label(this, "النسخة فيها كل حاجة: العربية والتعبئات والصيانة والمصاريف والمواعيد والإعدادات وصور المستندات. بتترفع بعد كل تعديل (لو عدلت كتير بسرعة بتتجمع في رفعة واحدة)، ولو النت قطع بتترفع أول ما يرجع."));
        backup.addView(bb);
        add(backup);

        MaterialCardView data = Ui.card(this);
        LinearLayout dbx = Ui.inner(this, 16);
        dbx.addView(Ui.tv(this, "بياناتك", 16, true));
        LinearLayout row2 = Ui.row(this);
        MaterialButton csv = Ui.button(this, "تصدير CSV", false);
        csv.setOnClickListener(v -> csvSaver.launch("arabety-data-" + Dates.today() + ".csv"));
        MaterialButton imp = Ui.button(this, "استيراد CSV", false);
        imp.setOnClickListener(v -> csvOpener.launch(new String[]{"text/csv", "text/comma-separated-values", "text/plain", "*/*"}));
        row2.addView(csv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row2.addView(imp, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        dbx.addView(row2);
        MaterialButton wipe = Ui.button(this, "امسح كل البيانات", false);
        wipe.setTextColor(Ui.color(this, com.google.android.material.R.attr.colorError));
        wipe.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("تمسح كل حاجة؟")
                .setMessage("هتتشال العربية وكل السجلات والصور من الموبايل. لو فيه نسخة احتياطية تقدر ترجعها بعدين.")
                .setPositiveButton("امسح", (d, w) -> {
                    for (String t : Db.TABLES) {
                        if (!"price".equals(t) && !"setting".equals(t)) db.delete(t, null);
                    }
                    Data.changed(this);
                    Ui.toast(this, "اتمسحت البيانات");
                    rebuild();
                })
                .setNegativeButton("لا", null).show());
        dbx.addView(wipe);
        data.addView(dbx);
        add(data);

        MaterialCardView prefs = Ui.card(this);
        LinearLayout pb = Ui.inner(this, 16);
        pb.addView(Ui.tv(this, "الإعدادات", 16, true));

        pb.addView(Ui.kv(this, "العملة", Prefs.currency()));
        MaterialButton cur = Ui.button(this, "تغيير العملة", false);
        cur.setOnClickListener(v -> FormDialog.show(this, "العملة", FormDialog.list(
                FormDialog.F.choice("c", "العملة", Prefs.currency(), "ج.م", "ر.س", "د.إ", "د.ك")
        ), v1 -> {
            Prefs.set("currency", v1.get("c"));
            rebuild();
        }));
        pb.addView(cur);

        pb.addView(Ui.kv(this, "البلد", Prefs.get("country", "مصر")));
        MaterialButton country = Ui.button(this, "تغيير البلد", false);
        country.setOnClickListener(v -> FormDialog.show(this, "البلد", FormDialog.list(
                FormDialog.F.choice("c", "البلد", Prefs.get("country", "مصر"), "مصر", "السعودية")
        ), v1 -> {
            Prefs.set("country", v1.get("c"));
            rebuild();
        }));
        pb.addView(country);

        final int mode = Prefs.getInt("theme_mode", 0);
        pb.addView(Ui.kv(this, "الوضع", mode == 1 ? "فاتح" : mode == 2 ? "غامق" : "حسب النظام"));
        MaterialButton theme = Ui.button(this, "تغيير الوضع", false);
        theme.setOnClickListener(v -> FormDialog.show(this, "الوضع", FormDialog.list(
                FormDialog.F.choice("m", "الوضع", mode == 1 ? "فاتح" : mode == 2 ? "غامق" : "حسب النظام",
                        "حسب النظام", "فاتح", "غامق")
        ), v1 -> {
            String m = v1.get("m");
            int nm = "فاتح".equals(m) ? 1 : "غامق".equals(m) ? 2 : 0;
            Prefs.set("theme_mode", String.valueOf(nm));
            AppCompatDelegate.setDefaultNightMode(nm == 1 ? AppCompatDelegate.MODE_NIGHT_NO
                    : nm == 2 ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
            rebuild();
        }));
        pb.addView(theme);

        boolean notif = Prefs.getBool("notifications", true);
        pb.addView(Ui.kv(this, "الإشعارات", notif ? "شغالة" : "مقفولة"));
        MaterialButton nbtn = Ui.button(this, notif ? "اقفل الإشعارات" : "شغّل الإشعارات", false);
        nbtn.setOnClickListener(v -> {
            Prefs.setBool("notifications", !Prefs.getBool("notifications", true));
            rebuild();
        });
        pb.addView(nbtn);

        prefs.addView(pb);
        add(prefs);

        MaterialCardView crashCard = Ui.card(this);
        LinearLayout crb = Ui.inner(this, 16);
        crb.addView(Ui.tv(this, "لو التطبيق وقع", 16, true));
        final java.io.File crashFile = com.sam.arabety.util.Crash.latest(this);
        crb.addView(Ui.label(this, crashFile == null
                ? "مفيش مشاكل مسجلة."
                : "فيه تقرير مشكلة محفوظ. ابعته عشان نعرف السبب بالظبط."));
        if (crashFile != null) {
            MaterialButton send = Ui.button(this, "ابعت تقرير المشكلة", true);
            send.setOnClickListener(v -> {
                try {
                    android.net.Uri u = androidx.core.content.FileProvider.getUriForFile(
                            this, getPackageName() + ".files", crashFile);
                    android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(android.content.Intent.EXTRA_STREAM, u);
                    i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(android.content.Intent.createChooser(i, "ابعت التقرير"));
                } catch (Exception e) {
                    Ui.toast(this, "مش قادر أفتح المشاركة");
                }
            });
            crb.addView(send);
        }
        crashCard.addView(crb);
        add(crashCard);

        updatesCard();

        MaterialCardView about = Ui.card(this);
        LinearLayout ab = Ui.inner(this, 16);
        ab.addView(Ui.tv(this, "عن التطبيق", 16, true));
        ab.addView(Ui.label(this, "عربيتي — تطبيق مستقل لمتابعة مصاريف العربية وصيانتها ومواعيدها. مش تابع لأي جهة حكومية، ومش متصل بأي نظام رسمي. انت اللي بتكتب البيانات، والتطبيق بيحسب ويفكّرك."));
        ab.addView(Ui.label(this, "الإصدار 1.0"));
        about.addView(ab);
        add(about);
    }

    private void confirmRestore(final Uri uri) {
        String name = Backup.displayName(this, uri);
        new MaterialAlertDialogBuilder(this)
                .setTitle("تستعيد النسخة؟")
                .setMessage("الملف: " + name
                        + "\n\nالاستعادة هتستبدل كل البيانات اللي في التطبيق دلوقتي باللي في الملف — العربية والتعبئات والصيانة والمصاريف والمواعيد والصور."
                        + "\n\nقبل ما أستبدل، بحفظ نسخة من بياناتك الحالية على الموبايل، فلو النتيجة مش عاجبتك تقدر ترجع للنسخة القديمة."
                        + "\n\nمتابع؟")
                .setPositiveButton("استعيد", (d, w) -> restore(uri))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void restore(final Uri uri) {
        Ui.toast(this, "بسترجع النسخة...");
        final android.content.Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Backup.Result r = Backup.restore(app, uri);
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        Ui.toast(SettingsActivity.this, r.message);
                        if (r.ok) {
                            Prefs.reload();
                            rebuild();
                        }
                    }
                });
            }
        }).start();
    }

    private void exportCsv(Uri uri) {
        try {
            com.sam.arabety.util.CsvIO.write(this, uri);
            Ui.toast(this, "اتصدّر CSV");
        } catch (Exception ex) {
            Ui.toast(this, "التصدير فشل: " + ex.getMessage());
        }
    }

    private void importCsv(Uri uri) {
        try {
            com.sam.arabety.util.CsvIO.ImportResult r = com.sam.arabety.util.CsvIO.importFrom(this, uri);
            if (!r.ok()) {
                Ui.toast(this, r.error);
                return;
            }
            Data.changed(this);
            String msg = "اتضاف " + r.added + " سجل";
            if (r.skipped > 0) msg += " · اتجاهل " + r.skipped + " صف مش مفهوم";
            Ui.toast(this, msg);
        } catch (Exception ex) {
            Ui.toast(this, "الاستيراد فشل: " + ex.getMessage());
        }
    }

    private void updatesCard() {
        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        box.addView(Ui.tv(this, "تحديثات التطبيق", 16, true));
        box.addView(Ui.kv(this, "الإصدار الحالي", com.sam.arabety.util.Update.currentName(this)));
        String last = com.sam.arabety.util.Update.lastCheck(this);
        box.addView(Ui.kv(this, "آخر مرة دورت", last.isEmpty() ? "لسه" : last));
        if (com.sam.arabety.util.Update.hasNewer(this)) {
            box.addView(Ui.tv(this, "فيه إصدار جديد " + Prefs.get("update_tag", ""), 14, true));
        }
        MaterialButton check = Ui.button(this, "دوّر على تحديث", true);
        check.setOnClickListener(v -> {
            Ui.toast(this, "بدور...");
            com.sam.arabety.util.Update.check(this, (ok, code, tag, url, msg) -> runOnUiThread(() -> {
                if (!ok) {
                    Ui.toast(this, msg);
                } else if (com.sam.arabety.util.Update.hasNewer(this)) {
                    Ui.toast(this, "فيه إصدار جديد " + tag);
                } else {
                    Ui.toast(this, "عندك آخر إصدار");
                }
                rebuild();
            }));
        });
        box.addView(check);
        box.addView(Ui.label(this, "التحديث بيتنزل من صفحة الإصدارات الرسمية، وده الاستخدام الوحيد للإنترنت في التطبيق."));
        card.addView(box);
        add(card);
    }

}
