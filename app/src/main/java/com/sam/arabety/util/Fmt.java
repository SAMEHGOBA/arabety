package com.sam.arabety.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class Fmt {

    private static final DecimalFormatSymbols SYM = new DecimalFormatSymbols(Locale.US);

    public static String num(double v, int decimals) {
        StringBuilder p = new StringBuilder("#,##0");
        if (decimals > 0) {
            p.append('.');
            for (int i = 0; i < decimals; i++) p.append('0');
        }
        return new DecimalFormat(p.toString(), SYM).format(v);
    }

    public static String money(double v, String currency) {
        return num(v, 2) + " " + currency;
    }

    public static String moneyShort(double v, String currency) {
        double r = Math.round(v * 100) / 100.0;
        if (r == Math.floor(r)) return num(r, 0) + " " + currency;
        return num(r, 2) + " " + currency;
    }

    public static String normalize(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + (ch - '\u0660')));
            else if (ch >= '\u06F0' && ch <= '\u06F9') b.append((char) ('0' + (ch - '\u06F0')));
            else if (ch == ',' || ch == '\u066C' || ch == ' ') continue;
            else b.append(ch);
        }
        return b.toString().trim();
    }

    public static double parse(String s, double def) {
        String n = normalize(s);
        if (n.isEmpty()) return def;
        try {
            return Double.parseDouble(n);
        } catch (Exception e) {
            return def;
        }
    }

    public static int parseInt(String s, int def) {
        return (int) parse(s, def);
    }
}
