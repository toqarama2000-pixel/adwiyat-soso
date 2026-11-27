package com.voltsoso.adwiyat;

import java.util.Calendar;

/** التحية حسب الوقت */
public final class Greet {

    private Greet() { }

    public static String line() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h >= 4 && h < 11)  return "صباح الخير سوسو";
        if (h >= 11 && h < 15) return "نهارك سعيد سوسو";
        if (h >= 15 && h < 22) return "مسا الخير سوسو";
        return "تصبحي ع خير سوسو";
    }
}
