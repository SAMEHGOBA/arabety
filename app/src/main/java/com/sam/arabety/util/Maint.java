package com.sam.arabety.util;

public class Maint {

    public static final String[] CATS = {
            "زيت وفلتر", "فلتر هواء", "فلتر مكيف", "صيانة مكيف", "فحص بطارية", "تغيير بطارية",
            "تدوير كفرات", "تغيير كفرات", "فحص فرامل", "زيت فرامل", "سائل تبريد",
            "بواجي", "زيت فتيس", "مساحات", "دورة غاز", "غسيل", "أخرى"
    };

    /** km interval, months interval (0 = not used) */
    public static int[] interval(String cat) {
        switch (cat) {
            case "زيت وفلتر": return new int[]{5000, 6};
            case "فلتر هواء": return new int[]{10000, 12};
            case "فلتر مكيف": return new int[]{10000, 6};
            case "صيانة مكيف": return new int[]{0, 12};
            case "فحص بطارية": return new int[]{0, 6};
            case "تغيير بطارية": return new int[]{0, 24};
            case "تدوير كفرات": return new int[]{10000, 0};
            case "تغيير كفرات": return new int[]{40000, 48};
            case "فحص فرامل": return new int[]{20000, 0};
            case "زيت فرامل": return new int[]{0, 24};
            case "سائل تبريد": return new int[]{40000, 24};
            case "بواجي": return new int[]{40000, 0};
            case "زيت فتيس": return new int[]{60000, 0};
            case "مساحات": return new int[]{0, 12};
            case "دورة غاز": return new int[]{10000, 6};
            default: return new int[]{0, 0};
        }
    }

    public static String intervalText(String cat) {
        int[] i = interval(cat);
        if (i[0] > 0 && i[1] > 0) return Fmt.num(i[0], 0) + " كم أو " + i[1] + " شهر";
        if (i[0] > 0) return Fmt.num(i[0], 0) + " كم";
        if (i[1] > 0) return i[1] + " شهر";
        return "حسب الحالة";
    }
}
