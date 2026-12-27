package com.sam.arabety.notify;

import android.content.Context;
import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Fmt;

public class ReminderWorker extends Worker {

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        try {
            reminders(c);
            fines(c);
            installment(c);
        } catch (Exception ignored) {
        }
        return Result.success();
    }

    private void reminders(Context c) {
        Cursor cur = Db.get(c).q("SELECT id, title, due_date FROM reminder WHERE done = 0");
        while (cur.moveToNext()) {
            String title = cur.getString(1);
            String due = cur.getString(2);
            if (due == null || due.isEmpty()) continue;
            long d = Dates.daysFromToday(due);
            if (d == 30) Notifications.show(c, 1000 + cur.getInt(0), title, "فاضل 30 يوم على " + Dates.fmt(due));
            else if (d == 7) Notifications.show(c, 1000 + cur.getInt(0), title, "فاضل أسبوع على " + Dates.fmt(due));
            else if (d == 3) Notifications.show(c, 1000 + cur.getInt(0), title, "فاضل 3 أيام على " + Dates.fmt(due));
            else if (d == 1) Notifications.show(c, 1000 + cur.getInt(0), title, "بكرة آخر يوم: " + Dates.fmt(due));
            else if (d == 0) Notifications.show(c, 1000 + cur.getInt(0), title, "النهاردة آخر يوم: " + Dates.fmt(due));
            else if (d < 0) Notifications.show(c, 1000 + cur.getInt(0), title, "فات " + (-d) + " يوم على " + Dates.fmt(due));
        }
        cur.close();
    }

    private void fines(Context c) {
        Cursor cur = Db.get(c).q("SELECT id, amount, discount_deadline FROM fine WHERE paid = 0 AND discount_deadline IS NOT NULL");
        while (cur.moveToNext()) {
            long d = Dates.daysFromToday(cur.getString(2));
            if (d >= 0 && d <= 3) {
                Notifications.show(c, 2000 + cur.getInt(0), "خصم المخالفة قرب يخلص",
                        "فاضل " + d + " يوم على آخر موعد للخصم، المخالفة " + Fmt.moneyShort(cur.getDouble(1), Prefs.currency()));
            }
        }
        cur.close();
    }

    private void installment(Context c) {
        Cursor cur = Db.get(c).q("SELECT id, monthly, due_day FROM installment WHERE active = 1");
        while (cur.moveToNext()) {
            int dueDay = cur.getInt(2);
            java.util.Calendar cal = java.util.Calendar.getInstance();
            if (cal.get(java.util.Calendar.DAY_OF_MONTH) == dueDay) {
                Notifications.show(c, 3000 + cur.getInt(0), "معاد القسط",
                        "النهاردة معاد قسط العربية: " + Fmt.moneyShort(cur.getDouble(1), Prefs.currency()));
            }
        }
        cur.close();
    }
}
