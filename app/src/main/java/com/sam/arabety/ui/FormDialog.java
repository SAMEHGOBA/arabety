package com.sam.arabety.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputLayout;
import com.sam.arabety.util.Dates;
import com.sam.arabety.util.Ui;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FormDialog {

    public static final int T_TEXT = 0, T_NUM = 1, T_DEC = 2, T_DATE = 3, T_CHOICE = 4, T_SWITCH = 5, T_PHOTO = 6;

    public static class F {
        public String key, label, value = "", hint;
        public int type;
        public String[] options;
        public boolean required;

        public F(String key, String label, String value, int type) {
            this.key = key;
            this.label = label;
            this.value = value == null ? "" : value;
            this.type = type;
        }

        public F req() {
            required = true;
            return this;
        }

        public static F text(String k, String l, String v) {
            return new F(k, l, v, T_TEXT);
        }

        public static F num(String k, String l, String v) {
            return new F(k, l, v, T_NUM);
        }

        public static F dec(String k, String l, String v) {
            return new F(k, l, v, T_DEC);
        }

        public static F date(String k, String l, String v) {
            return new F(k, l, v, T_DATE);
        }

        public static F choice(String k, String l, String v, String... opts) {
            F f = new F(k, l, v, T_CHOICE);
            f.options = opts;
            return f;
        }

        public static F sw(String k, String l, boolean on) {
            return new F(k, l, on ? "1" : "0", T_SWITCH);
        }

        public static F photo(String k, String l, String v) {
            return new F(k, l, v, T_PHOTO);
        }
    }

    public interface Cb {
        void onSave(Map<String, String> v);
    }

    public static void show(final BaseActivity a, String title, List<F> fields, final Cb cb) {
        final Context c = a;
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(c, 20), Ui.dp(c, 8), Ui.dp(c, 20), Ui.dp(c, 4));

        final Map<String, String> vals = new HashMap<>();
        final Map<String, EditText> editors = new HashMap<>();

        for (final F f : fields) {
            vals.put(f.key, f.value == null ? "" : f.value);
            switch (f.type) {
                case T_SWITCH: {
                    LinearLayout row = Ui.row(c);
                    TextView t = Ui.tv(c, f.label, 14, false);
                    row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    SwitchMaterial sw = new SwitchMaterial(c);
                    sw.setChecked("1".equals(f.value));
                    sw.setOnCheckedChangeListener((b, checked) -> vals.put(f.key, checked ? "1" : "0"));
                    row.addView(sw);
                    row.setPadding(0, Ui.dp(c, 10), 0, Ui.dp(c, 6));
                    box.addView(row);
                    break;
                }
                case T_CHOICE: {
                    TextInputLayout til = new TextInputLayout(c, null,
                            com.google.android.material.R.attr.textInputOutlinedStyle);
                    til.setHint(f.label);
                    final EditText et = new EditText(c);
                    et.setFocusable(false);
                    et.setClickable(true);
                    et.setText(f.value);
                    til.addView(et);
                    final String[] opts = f.options == null ? new String[]{"—"} : f.options;
                    et.setOnClickListener(v -> new MaterialAlertDialogBuilder(c)
                            .setTitle(f.label)
                            .setItems(opts, (d, w) -> {
                                vals.put(f.key, opts[w]);
                                et.setText(opts[w]);
                            })
                            .show());
                    box.addView(til);
                    break;
                }
                case T_DATE: {
                    TextInputLayout til = new TextInputLayout(c, null,
                            com.google.android.material.R.attr.textInputOutlinedStyle);
                    til.setHint(f.label);
                    final EditText et = new EditText(c);
                    et.setFocusable(false);
                    et.setClickable(true);
                    et.setText(Dates.fmt(f.value));
                    til.addView(et);
                    et.setOnClickListener(v -> {
                        Calendar cal = Calendar.getInstance();
                        Date d = Dates.parse(vals.get(f.key));
                        if (d != null) cal.setTime(d);
                        new DatePickerDialog(c, (dp, y, m, dd) -> {
                            String iso = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, dd);
                            vals.put(f.key, iso);
                            et.setText(Dates.fmt(iso));
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)).show();
                    });
                    box.addView(til);
                    break;
                }
                case T_PHOTO: {
                    LinearLayout row = Ui.row(c);
                    final TextView t = Ui.tv(c, f.value.isEmpty() ? "مفيش صورة" : "فيه صورة مرفقة", 13, false);
                    t.setTextColor(Ui.onSurfaceVariant(c));
                    row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    MaterialButton b = Ui.button(c, "اختار صورة", false);
                    b.setOnClickListener(v -> a.pickImage(path -> {
                        vals.put(f.key, path);
                        t.setText("فيه صورة مرفقة");
                    }));
                    row.addView(b);
                    row.setPadding(0, Ui.dp(c, 10), 0, Ui.dp(c, 6));
                    box.addView(row);
                    break;
                }
                default: {
                    TextInputLayout til = new TextInputLayout(c, null,
                            com.google.android.material.R.attr.textInputOutlinedStyle);
                    til.setHint(f.label);
                    EditText et = new EditText(c);
                    if (f.type == T_NUM) et.setInputType(InputType.TYPE_CLASS_NUMBER);
                    else if (f.type == T_DEC)
                        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                    else et.setInputType(InputType.TYPE_CLASS_TEXT);
                    et.setText(f.value);
                    til.addView(et);
                    editors.put(f.key, et);
                    box.addView(til);
                    break;
                }
            }
        }

        ScrollView sv = new ScrollView(c);
        sv.addView(box, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        final AlertDialog dlg = new MaterialAlertDialogBuilder(c)
                .setTitle(title)
                .setView(sv)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .create();
        dlg.setOnShowListener(x -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            for (F f : fields) {
                EditText et = editors.get(f.key);
                if (et != null) vals.put(f.key, et.getText().toString());
            }
            for (F f : fields) {
                if (f.required && vals.get(f.key) != null && vals.get(f.key).trim().isEmpty()) {
                    Ui.toast(c, "اكتب " + f.label);
                    return;
                }
            }
            dlg.dismiss();
            cb.onSave(vals);
        }));
        dlg.show();
    }

    public static List<F> list(F... f) {
        List<F> l = new ArrayList<>();
        for (F x : f) l.add(x);
        return l;
    }
}
