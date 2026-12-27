package com.sam.arabety.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.sam.arabety.backup.Backup;
import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Data;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Fmt;
import com.sam.arabety.util.Ui;

public class MainActivity extends BaseActivity implements Backup.StatusListener {

    private boolean asked;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("عربيتي");
        build();
        Backup.addListener(this);
        askNotifications();
        checkUpdate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (content != null) {
            content.removeAllViews();
            build();
        }
    }

    @Override
    protected void onDestroy() {
        Backup.removeListener(this);
        super.onDestroy();
    }

    @Override
    public void onBackupStatus() {
        if (content != null) {
            content.removeAllViews();
            build();
        }
    }

    private void askNotifications() {
        if (asked) return;
        asked = true;
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 11);
        }
    }

    @Override
    protected void build() {
        Db db = Db.get(this);
        if (!db.hasCar()) {
            emptyState();
            return;
        }
        updateCard();
        carCard(db);
        backupBanner();
        remindersCard(db);
        monthCard(db);
        quickActions();
        tiles();
        backupFooter();
    }

    private void checkUpdate() {
        if (!com.sam.arabety.util.Update.due(this)) return;
        com.sam.arabety.util.Update.check(this, (ok, code, tag, url, msg) -> runOnUiThread(() -> {
            if (ok && com.sam.arabety.util.Update.hasNewer(MainActivity.this) && content != null) {
                content.removeAllViews();
                build();
            }
        }));
    }

    private void updateCard() {
        if (!com.sam.arabety.util.Update.hasNewer(this)) return;
        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        box.addView(Ui.tv(this, "فيه إصدار جديد " + Prefs.get("update_tag", ""), 15, true));
        box.addView(Ui.label(this, "الإصدار اللي عندك " + com.sam.arabety.util.Update.currentName(this)
                + "، والجديد فيه تحسينات وإصلاحات."));
        MaterialButton b = Ui.button(this, "نزّل الإصدار الجديد", true);
        b.setOnClickListener(v -> downloadUpdate());
        box.addView(b);
        card.addView(box);
        add(card);
    }

    private void downloadUpdate() {
        final androidx.appcompat.app.AlertDialog dlg = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("بنزّل الإصدار الجديد")
                .setMessage("بستنى التنزيل يخلص، وبعدها هتأكد إن الملف مطابق للبصمة المنشورة قبل ما أفتح التثبيت.")
                .setCancelable(false)
                .setNegativeButton("إلغاء", null)
                .create();
        dlg.show();
        com.sam.arabety.util.Update.download(this, (file, message) -> runOnUiThread(() -> {
            try {
                if (dlg.isShowing()) dlg.dismiss();
            } catch (Exception ignored) {
            }
            if (file == null) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                        .setTitle("التحديث مكمّلش")
                        .setMessage(message)
                        .setPositiveButton("تمام", null)
                        .setNeutralButton("افتح صفحة الإصدار", (d, w) -> {
                            try {
                                startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(Prefs.get("update_url", ""))));
                            } catch (Exception e) {
                                Ui.toast(this, "مش قادر أفتح الصفحة");
                            }
                        })
                        .show();
                return;
            }
            try {
                android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(
                        this, getPackageName() + ".files", file);
                android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW);
                i.setDataAndType(uri, "application/vnd.android.package-archive");
                i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
                Ui.toast(this, "الملف نزل واتأكد، بس مش قادر أفتح المثبّت");
            }
        }));
    }

    private void emptyState() {
        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 18);
        box.addView(Ui.tv(this, "🚗", 40, false));
        TextView h = Ui.tv(this, "عربيتك في جيبك", 22, true);
        h.setPadding(0, Ui.dp(this, 8), 0, 0);
        box.addView(h);
        TextView p = Ui.tv(this,
                "سجّل البنزين والصيانة والمصاريف، والتطبيق يحسب لك استهلاك البنزين وتكلفة الكيلو، ويفكّرك بمواعيد الرخصة والتأمين والفحص. من غير حساب ومن غير إنترنت.",
                14, false);
        p.setTextColor(Ui.onSurfaceVariant(this));
        p.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 14));
        box.addView(p);

        MaterialButton add = Ui.button(this, "ضيف عربيتك", true);
        add.setOnClickListener(v -> open(CarEditActivity.class));
        box.addView(add, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        MaterialButton demo = Ui.button(this, "جرّب بسيارة تجريبية الأول", false);
        demo.setOnClickListener(v -> {
            DemoData.create(this);
            Ui.toast(this, "عملنا لك سيارة تجريبية ببيانات — امسحها من الإعدادات في أي وقت");
            Data.changed(this);
            content.removeAllViews();
            build();
        });
        box.addView(demo, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(box);
        add(card);

        MaterialCardView what = Ui.card(this);
        LinearLayout b2 = Ui.inner(this, 18);
        b2.addView(Ui.tv(this, "إيه اللي هتلاقيه جوه", 16, true));
        String[] lines = {
                "⛽ سجل الوقود — تعبئة في ٣ لمسات واستهلاك من تانك كامل لتانك كامل",
                "🛠️ سجل الصيانة — زيت وكفرات وفرامل بمواعيد الكيلومتر",
                "⏰ تذكير قبل كل موعد بـ ٣٠ و٧ ويوم",
                "💸 المصاريف والأقساط والمخالفات والتقارير"
        };
        for (String s : lines) {
            TextView t = Ui.tv(this, s, 13, false);
            t.setTextColor(Ui.onSurfaceVariant(this));
            t.setPadding(0, Ui.dp(this, 6), 0, 0);
            b2.addView(t);
        }
        what.addView(b2);
        add(what);
    }

    private void carCard(Db db) {
        Cursor c = db.car();
        if (!c.moveToFirst()) {
            c.close();
            return;
        }
        final String name = c.getString(c.getColumnIndexOrThrow("name"));
        String make = c.getString(c.getColumnIndexOrThrow("make"));
        String model = c.getString(c.getColumnIndexOrThrow("model"));
        String plate = c.getString(c.getColumnIndexOrThrow("plate"));
        int year = c.getInt(c.getColumnIndexOrThrow("year"));
        String fuel = c.getString(c.getColumnIndexOrThrow("fuel_type"));
        double odo = db.odometerEstimate();
        c.close();

        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 18);

        LinearLayout top = Ui.row(this);
        TextView title = Ui.tv(this, name == null || name.isEmpty() ? "عربيتي" : name, 18, true);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        MaterialButton edit = Ui.button(this, "تعديل", false);
        edit.setOnClickListener(v -> open(CarEditActivity.class));
        top.addView(edit);
        box.addView(top);

        StringBuilder sub = new StringBuilder();
        if (make != null && !make.isEmpty()) sub.append(make).append(" ");
        if (model != null && !model.isEmpty()) sub.append(model).append(" ");
        if (year > 0) sub.append(year);
        if (plate != null && !plate.isEmpty()) sub.append(" · ").append(plate);
        if (fuel != null && !fuel.isEmpty()) sub.append(" · ").append(fuel);
        if (sub.length() > 0) {
            TextView s = Ui.tv(this, sub.toString().trim(), 12, false);
            s.setTextColor(Ui.onSurfaceVariant(this));
            box.addView(s);
        }

        TextView odoLabel = Ui.tv(this, "العداد", 12, false);
        odoLabel.setTextColor(Ui.onSurfaceVariant(this));
        odoLabel.setPadding(0, Ui.dp(this, 14), 0, 0);
        box.addView(odoLabel);
        box.addView(Ui.tv(this, Fmt.num(odo, 0) + " كم", 26, true));

        LinearLayout btns = Ui.row(this);
        MaterialButton upd = Ui.button(this, "حدّث العداد", true);
        upd.setOnClickListener(v -> updateOdometer());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(Ui.dp(this, 8));
        btns.addView(upd, lp);
        MaterialButton addFuel = Ui.button(this, "⛽ تعبئة", false);
        addFuel.setOnClickListener(v -> startActivity(new android.content.Intent(this, FillupActivity.class)
                .putExtra("add", true)));
        btns.addView(addFuel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btns.setPadding(0, Ui.dp(this, 12), 0, 0);
        box.addView(btns);

        card.addView(box);
        add(card);
    }

    private void updateOdometer() {
        final Db db = Db.get(this);
        Cursor c = db.car();
        String cur = "";
        if (c.moveToFirst()) cur = String.valueOf((int) c.getDouble(c.getColumnIndexOrThrow("odometer")));
        c.close();
        FormDialog.show(this, "قراءة العداد", FormDialog.list(
                FormDialog.F.num("odo", "قراءة العداد الحالية (كم)", cur).req()
        ), v -> {
            android.content.ContentValues cv = new android.content.ContentValues();
            cv.put("odometer", Fmt.parse(v.get("odo"), 0));
            cv.put("odometer_date", Dates.today());
            db.update("car", cv, null);
            Data.changed(this);
            Ui.toast(this, "اتحدث العداد");
        });
    }

    private void backupBanner() {
        boolean configured = Backup.configured(this);
        boolean ok = Backup.lastOk(this);
        if (configured && ok) return;

        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        TextView t;
        String msg;
        if (!configured) {
            t = Ui.tv(this, "النسخة الاحتياطية مش متظبطة", 15, true);
            msg = "بياناتك محفوظة على الموبايل. لو عايز نسخة على Google Drive تترفع لوحدها بعد كل تعديل، اختار ملف النسخة مرة واحدة.";
        } else {
            t = Ui.tv(this, "الرفع التلقائي واقف", 15, true);
            t.setTextColor(Ui.color(this, com.google.android.material.R.attr.colorError));
            msg = Backup.lastError(this).isEmpty()
                    ? "آخر محاولة رفع ماعجبتش. افتح الإعدادات وشوف السبب."
                    : Backup.lastError(this);
        }
        box.addView(t);
        TextView p = Ui.tv(this, msg, 13, false);
        p.setTextColor(Ui.onSurfaceVariant(this));
        p.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        box.addView(p);
        MaterialButton b = Ui.button(this, "افتح الإعدادات", true);
        b.setOnClickListener(v -> open(SettingsActivity.class));
        box.addView(b);
        card.addView(box);
        add(card);
    }

    private void backupFooter() {
        if (!Backup.configured(this) || !Backup.lastOk(this)) return;
        TextView t = Ui.tv(this, "☁️ آخر رفع للنسخة: " + Backup.lastAt(this), 12, false);
        t.setTextColor(Ui.onSurfaceVariant(this));
        t.setPadding(0, Ui.dp(this, 4), 0, 0);
        add(t);
    }

    private void remindersCard(Db db) {
        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        LinearLayout head = Ui.row(this);
        head.addView(Ui.tv(this, "المواعيد القادمة", 16, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        MaterialButton all = Ui.button(this, "كل المواعيد", false);
        all.setOnClickListener(v -> open(ReminderActivity.class));
        head.addView(all);
        box.addView(head);

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            TextView warn = Ui.tv(this, "الإشعارات مقفولة — التذكير مش هيوصلك", 13, true);
            warn.setTextColor(Ui.color(this, com.google.android.material.R.attr.colorError));
            box.addView(warn);
            MaterialButton open = Ui.button(this, "افتح إعدادات الإشعارات", false);
            open.setOnClickListener(v -> {
                try {
                    android.content.Intent i = new android.content.Intent(
                            android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                    startActivity(i);
                } catch (Exception e) {
                    Ui.toast(this, "مش قادر أفتح الإعدادات");
                }
            });
            box.addView(open);
        }

        Cursor cur = db.q("SELECT id, title, due_date FROM reminder WHERE done = 0 AND due_date IS NOT NULL AND due_date <> '' ORDER BY due_date ASC LIMIT 3");
        int n = 0;
        while (cur.moveToNext()) {
            n++;
            String title = cur.getString(1);
            String due = cur.getString(2);
            long d = Dates.daysFromToday(due);
            String chip = d < 0 ? "متأخر " + (-d) + " يوم" : (d == 0 ? "النهاردة" : "بعد " + d + " يوم");
            int col = d < 0 ? Ui.color(this, com.google.android.material.R.attr.colorError)
                    : d <= 30 ? 0xFFB26A00 : 0xFF1B7F4B;
            box.addView(Rows.row(this, title, Dates.fmt(due), chip, col, v -> open(ReminderActivity.class), null));
        }
        cur.close();
        if (n == 0) {
            box.addView(Rows.empty(this, "مفيش مواعيد مسجلة. ضيف رخصة العربية والتأمين والفحص."));
            MaterialButton add = Ui.button(this, "ضيف موعد", true);
            add.setOnClickListener(v -> open(ReminderActivity.class));
            box.addView(add);
        }
        card.addView(box);
        add(card);
    }

    private void monthCard(Db db) {
        String m = Dates.thisMonthKey();
        double fuel = db.d1("SELECT COALESCE(SUM(total),0) FROM fillup WHERE substr(date,1,7)=?", m);
        double serv = db.d1("SELECT COALESCE(SUM(cost),0) FROM service WHERE substr(date,1,7)=?", m);
        double exp = db.d1("SELECT COALESCE(SUM(amount),0) FROM expense WHERE substr(date,1,7)=?", m);
        double total = fuel + serv + exp;
        String cur = Prefs.currency();

        double km = kmThisMonth(db, m);
        double perKm = km > 0 ? total / km : 0;

        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        box.addView(Ui.tv(this, "مصروف " + Dates.monthLabel(m), 16, true));
        TextView big = Ui.tv(this, Fmt.moneyShort(total, cur), 26, true);
        big.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        box.addView(big);
        box.addView(Ui.kv(this, "⛽ بنزين", Fmt.moneyShort(fuel, cur)));
        box.addView(Ui.kv(this, "🛠️ صيانة", Fmt.moneyShort(serv, cur)));
        box.addView(Ui.kv(this, "💸 مصاريف", Fmt.moneyShort(exp, cur)));
        if (km > 0) {
            box.addView(Ui.kv(this, "🚦 مشيت الشهر ده", Fmt.num(km, 0) + " كم"));
            box.addView(Ui.kv(this, "📐 تكلفة الكيلو", perKm > 0 ? Fmt.num(perKm, 2) + " " + cur : "—"));
        } else {
            box.addView(Rows.empty(this, "سجّل تعبئة أو قراءة عداد عشان نحسب تكلفة الكيلو."));
        }
        card.addView(box);
        add(card);
    }

    private double kmThisMonth(Db db, String month) {
        double max = db.d1("SELECT MAX(odometer) FROM fillup WHERE substr(date,1,7)=?", month);
        double min = db.d1("SELECT MIN(odometer) FROM fillup WHERE substr(date,1,7)=?", month);
        if (max > 0 && min > 0 && max > min) return max - min;
        return 0;
    }

    private void quickActions() {
        LinearLayout row = Ui.row(this);
        MaterialButton fuel = Ui.button(this, "⛽ بنزين", true);
        fuel.setOnClickListener(v -> startActivity(new android.content.Intent(this, FillupActivity.class).putExtra("add", true)));
        MaterialButton serv = Ui.button(this, "🛠️ صيانة", true);
        serv.setOnClickListener(v -> startActivity(new android.content.Intent(this, ServiceActivity.class).putExtra("add", true)));
        MaterialButton exp = Ui.button(this, "💸 مصروف", true);
        exp.setOnClickListener(v -> startActivity(new android.content.Intent(this, ExpenseActivity.class).putExtra("add", true)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(Ui.dp(this, 6));
        row.addView(fuel, lp);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.setMarginEnd(Ui.dp(this, 6));
        row.addView(serv, lp2);
        row.addView(exp, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.setPadding(0, 0, 0, Ui.dp(this, 12));
        add(row);
    }

    private void tiles() {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        Object[][] items = {
                {"⛽", "الوقود", FillupActivity.class},
                {"🛠️", "الصيانة", ServiceActivity.class},
                {"💸", "المصاريف", ExpenseActivity.class},
                {"⏰", "المواعيد", ReminderActivity.class},
                {"💳", "الأقساط", InstallmentActivity.class},
                {"⚠️", "المخالفات", FineActivity.class},
                {"📄", "المستندات", DocActivity.class},
                {"📊", "التقارير", ReportsActivity.class},
                {"🧮", "الحاسبات", CalculatorActivity.class},
                {"📅", "جدول الصيانة", ScheduleActivity.class},
                {"🏷️", "أسعار البنزين", FuelPricesActivity.class},
                {"📝", "نموذج استلام وتسليم", HandoverActivity.class},
                {"⚙️", "الإعدادات", SettingsActivity.class},
        };
        int w = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 44);
        for (Object[] it : items) {
            View tile = Ui.tile(this, (String) it[0], (String) it[1], null,
                    v -> open((Class<?>) it[2]));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = w / 2;
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            lp.setMargins(0, 0, Ui.dp(this, 8), Ui.dp(this, 8));
            grid.addView(tile, lp);
        }
        add(grid);
    }
}
