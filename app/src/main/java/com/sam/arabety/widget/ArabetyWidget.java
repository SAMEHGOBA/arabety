package com.sam.arabety.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Build;
import android.widget.RemoteViews;

import com.sam.arabety.R;
import com.sam.arabety.data.Db;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.ui.MainActivity;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Fmt;

public class ArabetyWidget extends AppWidgetProvider {

    public static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        ComponentName cn = new ComponentName(c, ArabetyWidget.class);
        int[] ids = m.getAppWidgetIds(cn);
        if (ids != null && ids.length > 0) {
            for (int id : ids) {
                m.updateAppWidget(id, build(c));
            }
        }
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            manager.updateAppWidget(id, build(c));
        }
    }

    private static RemoteViews build(Context c) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget);
        String line1 = "مفيش مواعيد مسجلة";
        String line2 = "افتح عربيتي وضيف مواعيدك";
        try {
            Db db = Db.get(c);
            Cursor cur = db.q("SELECT title, due_date FROM reminder WHERE done = 0 AND due_date IS NOT NULL AND due_date <> '' ORDER BY due_date ASC LIMIT 1");
            if (cur.moveToFirst()) {
                String title = cur.getString(0);
                String due = cur.getString(1);
                line1 = title;
                line2 = Dates.relative(due) + " · " + Dates.fmt(due);
            }
            cur.close();
            double month = db.d1("SELECT COALESCE(SUM(amount),0) FROM expense WHERE substr(date,1,7)=?", Dates.thisMonthKey())
                    + db.d1("SELECT COALESCE(SUM(cost),0) FROM service WHERE substr(date,1,7)=?", Dates.thisMonthKey())
                    + db.d1("SELECT COALESCE(SUM(total),0) FROM fillup WHERE substr(date,1,7)=?", Dates.thisMonthKey());
            if (month > 0) {
                line2 = line2 + " · " + Fmt.moneyShort(month, Prefs.currency()) + " الشهر ده";
            }
        } catch (Exception ignored) {
        }
        rv.setTextViewText(R.id.w_line1, line1);
        rv.setTextViewText(R.id.w_line2, line2);

        Intent i = new Intent(c, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, 0, i,
                Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        rv.setOnClickPendingIntent(R.id.w_title, pi);
        rv.setOnClickPendingIntent(R.id.w_line1, pi);
        rv.setOnClickPendingIntent(R.id.w_line2, pi);
        return rv;
    }
}
