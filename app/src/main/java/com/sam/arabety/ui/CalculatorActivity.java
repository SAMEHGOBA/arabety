package com.sam.arabety.ui;

import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputLayout;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.util.Fmt;
import com.sam.arabety.util.Ui;

import java.util.ArrayList;
import java.util.List;

public class CalculatorActivity extends BaseActivity {

    private interface Calc {
        String run(double[] v);
    }

    private static class Field {
        String hint;
        String def;

        Field(String h, String d) {
            hint = h;
            def = d;
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        init("الحاسبات");
        build();
    }

    @Override
    protected void build() {
        final String cur = Prefs.currency();

        card("استهلاك البنزين", new Field[]{
                new Field("المسافة (كم)", "500"),
                new Field("اللترات", "40"),
                new Field("سعر اللتر (اختياري)", "")
        }, v -> {
            if (v[0] <= 0 || v[1] <= 0) return "اكتب المسافة واللترات";
            double per100 = v[1] / v[0] * 100;
            String s = Fmt.num(per100, 1) + " لتر لكل 100 كم · " + Fmt.num(100 / per100, 1) + " كم لكل لتر";
            if (v[2] > 0) s += "\nتكلفة 100 كم: " + Fmt.moneyShort(per100 * v[2], cur);
            return s;
        });

        card("تكلفة الكيلو", new Field[]{
                new Field("مصاريف الشهر (بنزين + صيانة + غيرها)", "3000"),
                new Field("الكيلومترات في الشهر", "6000")
        }, v -> {
            if (v[1] <= 0) return "اكتب عدد الكيلومترات";
            double perKm = v[0] / v[1];
            return "تكلفة الكيلو: " + Fmt.num(perKm, 2) + " " + cur
                    + "\nتكلفة 100 كم: " + Fmt.moneyShort(perKm * 100, cur);
        });

        card("أقساط العربية", new Field[]{
                new Field("سعر العربية", "600000"),
                new Field("المقدم", "100000"),
                new Field("نسبة الربح السنوية %", "15"),
                new Field("عدد السنوات", "5")
        }, v -> {
            if (v[3] <= 0) return "اكتب عدد السنوات";
            double financed = v[0] - v[1];
            double total = financed * (1 + (v[2] / 100.0) * v[3]);
            double monthly = total / (v[3] * 12);
            return "القسط الشهري: " + Fmt.moneyShort(monthly, cur)
                    + "\nإجمالي اللي هتدفعه: " + Fmt.moneyShort(total, cur)
                    + "\nالزيادة عن سعر العربية: " + Fmt.moneyShort(total - financed, cur);
        });

        card("الغاز الطبيعي: يستاهل؟", new Field[]{
                new Field("تكلفة التحويل", "30000"),
                new Field("التوفير الشهري في البنزين", "2500")
        }, v -> {
            if (v[1] <= 0) return "اكتب التوفير الشهري";
            double months = v[0] / v[1];
            return "التحويل بيرجع فلوسه بعد " + Fmt.num(months, 0) + " شهر تقريبًا"
                    + "\nيعني حوالي " + Fmt.num(months / 12, 1) + " سنة";
        });

        card("أكسب ولا لأ؟ (عربية شغالة مع سائق)", new Field[]{
                new Field("الإيجار الشهري اللي بتاخده", "4500"),
                new Field("مصاريف العربية في الشهر", "3000")
        }, v -> {
            double net = v[0] - v[1];
            return (net >= 0 ? "الصافي ليك: " : "خسران: ") + Fmt.moneyShort(Math.abs(net), cur) + " في الشهر"
                    + "\nفي السنة: " + Fmt.moneyShort(Math.abs(net) * 12, cur)
                    + (net >= 0 ? "" : "\nراجع الإيجار أو المصاريف");
        });

        add(Ui.label(this, "الحسابات كلها بتتم على الموبايل، ومفيش أرقام بتطلع منه."));
    }

    private void card(String title, final Field[] fields, final Calc calc) {
        MaterialCardView card = Ui.card(this);
        LinearLayout box = Ui.inner(this, 16);
        box.addView(Ui.tv(this, title, 16, true));

        final List<EditText> edits = new ArrayList<>();
        for (Field f : fields) {
            TextInputLayout til = new TextInputLayout(this, null,
                    com.google.android.material.R.attr.textInputOutlinedStyle);
            til.setHint(f.hint);
            EditText et = new EditText(this);
            et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            et.setText(f.def);
            til.addView(et);
            edits.add(et);
            box.addView(til);
        }

        final TextView result = Ui.tv(this, "", 15, true);
        result.setPadding(0, Ui.dp(this, 10), 0, 0);

        MaterialButton b = Ui.button(this, "احسب", true);
        b.setOnClickListener(v -> {
            double[] vals = new double[edits.size()];
            for (int i = 0; i < edits.size(); i++) {
                vals[i] = Fmt.parse(edits.get(i).getText().toString(), 0);
            }
            result.setText(calc.run(vals));
        });
        box.addView(b, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(result);
        card.addView(box);
        add(card);
    }
}
