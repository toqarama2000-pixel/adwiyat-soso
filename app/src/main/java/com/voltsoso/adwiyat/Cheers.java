package com.voltsoso.adwiyat;

import java.util.Random;

/** جمل التشجيع — بالشفاء سوسو الحلوة هي الأساس */
public final class Cheers {

    private static final String[] LINES = {
        "بالشفاء سوسو الحلوة",
        "بالشفاء سوسو الحلوة",
        "بالشفاء سوسو الحلوة",
        "الله يعطيكِ العافية سوسو",
        "عاش سوسو",
        "برافو عليكِ سوسو"
    };

    private static final Random RND = new Random();

    private Cheers() { }

    public static String line() {
        return LINES[RND.nextInt(LINES.length)];
    }
}
