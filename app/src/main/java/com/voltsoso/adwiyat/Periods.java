package com.voltsoso.adwiyat;

/** الفترات الأربعة: الصباح، الضهر، المغرب، العشاء */
public final class Periods {

    public static final int MORNING = 0;
    public static final int NOON    = 1;
    public static final int EVENING = 2;
    public static final int NIGHT   = 3;
    public static final int COUNT   = 4;

    public static final String[] KEYS  = { "morning", "noon", "evening", "night" };
    public static final String[] NAMES = { "الصباح", "الضهر", "المغرب", "العشاء" };

    /** الأوقات الافتراضية بالدقائق من نص الليل */
    public static final int[] DEFAULT_MINUTES = { 7 * 60, 12 * 60, 17 * 60, 18 * 60 + 30 };

    private Periods() { }

    public static String name(int period) {
        if (period < 0 || period >= COUNT) return "";
        return NAMES[period];
    }

    public static String key(int period) {
        if (period < 0 || period >= COUNT) return "";
        return KEYS[period];
    }
}
