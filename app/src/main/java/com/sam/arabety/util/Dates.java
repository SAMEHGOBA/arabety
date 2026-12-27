package com.sam.arabety.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Dates {

    public static final String[] MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };

    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static Date parse(String iso) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso);
        } catch (Exception e) {
            return null;
        }
    }

    public static long daysFromToday(String iso) {
        Date d = parse(iso);
        if (d == null) return 0;
        Calendar a = Calendar.getInstance();
        a.set(Calendar.HOUR_OF_DAY, 0);
        a.set(Calendar.MINUTE, 0);
        a.set(Calendar.SECOND, 0);
        a.set(Calendar.MILLISECOND, 0);
        Calendar b = Calendar.getInstance();
        b.setTime(d);
        b.set(Calendar.HOUR_OF_DAY, 0);
        b.set(Calendar.MINUTE, 0);
        b.set(Calendar.SECOND, 0);
        b.set(Calendar.MILLISECOND, 0);
        return Math.round((b.getTimeInMillis() - a.getTimeInMillis()) / 86400000.0);
    }

    public static String fmt(String iso) {
        Date d = parse(iso);
        if (d == null) return iso == null ? "" : iso;
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        return c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR);
    }

    public static String addMonths(String iso, int months) {
        Date d = parse(iso);
        if (d == null) d = new Date();
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        c.add(Calendar.MONTH, months);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    public static String addDays(String iso, int days) {
        Date d = parse(iso);
        if (d == null) d = new Date();
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        c.add(Calendar.DAY_OF_MONTH, days);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    public static String monthKey(String iso) {
        return iso != null && iso.length() >= 7 ? iso.substring(0, 7) : "";
    }

    public static String thisMonthKey() {
        return today().substring(0, 7);
    }

    public static String monthLabel(String ym) {
        try {
            int y = Integer.parseInt(ym.substring(0, 4));
            int m = Integer.parseInt(ym.substring(5, 7));
            return MONTHS[m - 1] + " " + y;
        } catch (Exception e) {
            return ym;
        }
    }

    public static String shiftMonth(String ym, int delta) {
        try {
            int y = Integer.parseInt(ym.substring(0, 4));
            int m = Integer.parseInt(ym.substring(5, 7)) - 1;
            Calendar c = Calendar.getInstance();
            c.set(y, m, 1);
            c.add(Calendar.MONTH, delta);
            return new SimpleDateFormat("yyyy-MM", Locale.US).format(c.getTime());
        } catch (Exception e) {
            return thisMonthKey();
        }
    }

    public static String relative(String iso) {
        long d = daysFromToday(iso);
        if (d == 0) return "النهاردة";
        if (d == 1) return "بكرة";
        if (d == -1) return "امبارح";
        if (d > 0) return "بعد " + d + " يوم";
        return "فات " + (-d) + " يوم";
    }
}
