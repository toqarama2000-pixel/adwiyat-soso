package com.voltsoso.adwiyat;

import java.util.ArrayList;
import java.util.List;

/** أدوية سوسو — ١٤ جرعة باليوم */
public final class Meds {

    private static final Med[] ALL = {
        // الصباح
        new Med("m01", "كونكور",   "حبة",     "",     Periods.MORNING, false),
        new Med("m02", "اليراكس",  "حبة",     "",     Periods.MORNING, false),
        new Med("m03", "تبرلكسان", "حبة",     "",     Periods.MORNING, false),
        new Med("m04", "لازيكس",   "حبة",     "",     Periods.MORNING, false),
        new Med("m05", "بوزنتين",  "نص حبة",  "",     Periods.MORNING, false),
        new Med("m06", "أنسولين",  "عيار 16", "إبرة", Periods.MORNING, true),
        new Med("m07", "فاسيترال", "حبة",     "",     Periods.MORNING, false),

        // الضهر
        new Med("n01", "زيراتلو",  "حبة",     "",     Periods.NOON, false),
        new Med("n02", "أنسولين",  "عيار 20", "إبرة", Periods.NOON, true),

        // المغرب
        new Med("e01", "دافون",    "حبة",     "",     Periods.EVENING, false),
        new Med("e02", "موممنت",   "نص حبة",  "",     Periods.EVENING, false),
        new Med("e03", "لازيكس",   "نص حبة",  "",     Periods.EVENING, false),

        // العشاء
        new Med("g01", "أنسولين",  "عيار 10", "إبرة", Periods.NIGHT, true),
        new Med("g02", "فاسيترال", "حبة",     "",     Periods.NIGHT, false)
    };

    private Meds() { }

    public static Med[] all() {
        return ALL;
    }

    public static int total() {
        return ALL.length;
    }

    public static List<Med> forPeriod(int period) {
        List<Med> out = new ArrayList<Med>();
        for (Med m : ALL) {
            if (m.period == period) out.add(m);
        }
        return out;
    }

    public static Med byKey(String key) {
        if (key == null) return null;
        for (Med m : ALL) {
            if (m.key().equals(key)) return m;
        }
        return null;
    }
}
