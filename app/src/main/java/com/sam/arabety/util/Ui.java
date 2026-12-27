package com.sam.arabety.util;

import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

public class Ui {

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static int color(Context c, int attr) {
        TypedValue tv = new TypedValue();
        if (c.getTheme().resolveAttribute(attr, tv, true)) {
            if (tv.resourceId != 0) return ContextCompat.getColor(c, tv.resourceId);
            return tv.data;
        }
        return Color.GRAY;
    }

    public static int onSurface(Context c) {
        return color(c, com.google.android.material.R.attr.colorOnSurface);
    }

    public static int onSurfaceVariant(Context c) {
        return color(c, com.google.android.material.R.attr.colorOnSurfaceVariant);
    }

    public static int primary(Context c) {
        return color(c, com.google.android.material.R.attr.colorPrimary);
    }

    public static TextView tv(Context c, String text, float sp, boolean bold) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(onSurface(c));
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setLineSpacing(dp(c, 2), 1f);
        return t;
    }

    public static TextView label(Context c, String text) {
        TextView t = tv(c, text, 12, false);
        t.setTextColor(onSurfaceVariant(c));
        return t;
    }

    public static TextView h2(Context c, String text) {
        TextView t = tv(c, text, 16, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 14);
        lp.bottomMargin = dp(c, 6);
        t.setLayoutParams(lp);
        return t;
    }

    public static MaterialCardView card(Context c) {
        MaterialCardView v = new MaterialCardView(c);
        v.setRadius(dp(c, 20));
        v.setCardElevation(0);
        v.setCardBackgroundColor(MaterialColors.getColor(v, com.google.android.material.R.attr.colorSurfaceContainerHigh, 0xFFEEF3F1));
        v.setStrokeWidth(0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, 12);
        v.setLayoutParams(lp);
        return v;
    }

    public static LinearLayout inner(Context c, int padDp) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, padDp), dp(c, padDp), dp(c, padDp), dp(c, padDp));
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static MaterialButton button(Context c, String text, boolean filled) {
        MaterialButton b = new MaterialButton(c, null,
                filled ? com.google.android.material.R.attr.materialButtonStyle
                        : com.google.android.material.R.attr.borderlessButtonStyle);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setCornerRadius(dp(c, 14));
        return b;
    }

    public static View tile(Context c, String emoji, String title, String sub, View.OnClickListener click) {
        MaterialCardView card = card(c);
        card.setClickable(true);
        card.setFocusable(true);
        LinearLayout box = inner(c, 14);
        TextView e = tv(c, emoji, 22, false);
        TextView t = tv(c, title, 14, true);
        t.setPadding(0, dp(c, 6), 0, 0);
        box.addView(e);
        box.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = label(c, sub);
            s.setPadding(0, dp(c, 2), 0, 0);
            box.addView(s);
        }
        card.addView(box);
        card.setOnClickListener(click);
        return card;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(color(c, com.google.android.material.R.attr.colorOutlineVariant));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1));
        lp.topMargin = dp(c, 8);
        lp.bottomMargin = dp(c, 8);
        v.setLayoutParams(lp);
        v.setAlpha(0.4f);
        return v;
    }

    public static void toast(Context c, String msg) {
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    public static TextView kv(Context c, String k, String v) {
        TextView t = tv(c, k + ": " + v, 14, false);
        t.setPadding(0, dp(c, 3), 0, dp(c, 3));
        return t;
    }
}
