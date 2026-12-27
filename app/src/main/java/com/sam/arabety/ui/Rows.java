package com.sam.arabety.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sam.arabety.util.Ui;

public class Rows {

    public static View row(Context c, String title, String sub, String amount, int amountColor,
                           View.OnClickListener click, View.OnLongClickListener longClick) {
        LinearLayout row = Ui.row(c);
        row.setPadding(Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 12), Ui.dp(c, 10));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.tv(c, title, 15, true);
        col.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = Ui.tv(c, sub, 12, false);
            s.setTextColor(Ui.onSurfaceVariant(c));
            s.setPadding(0, Ui.dp(c, 2), 0, 0);
            col.addView(s);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (amount != null && !amount.isEmpty()) {
            TextView a = Ui.tv(c, amount, 14, true);
            a.setGravity(Gravity.CENTER_VERTICAL);
            a.setTextColor(amountColor);
            row.addView(a);
        }
        if (click != null) row.setOnClickListener(click);
        if (longClick != null) {
            row.setOnLongClickListener(longClick);
            row.setLongClickable(true);
        }
        LinearLayout wrap = new LinearLayout(c);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrap;
    }

    public static View empty(Context c, String text) {
        TextView t = Ui.tv(c, text, 13, false);
        t.setTextColor(Ui.onSurfaceVariant(c));
        t.setPadding(Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 12), Ui.dp(c, 10));
        return t;
    }
}
