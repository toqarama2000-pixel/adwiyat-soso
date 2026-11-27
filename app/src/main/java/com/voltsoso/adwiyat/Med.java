package com.voltsoso.adwiyat;

/** جرعة وحدة: اسم الدوا + الجرعة + الوقت */
public final class Med {

    public final String id;
    public final String name;
    public final String dose;
    public final String note;
    public final int period;
    public final boolean highlight;

    public Med(String id, String name, String dose, String note, int period, boolean highlight) {
        this.id = id;
        this.name = name;
        this.dose = dose;
        this.note = note;
        this.period = period;
        this.highlight = highlight;
    }

    /** المفتاح اللي بينحفظ فيه السجل */
    public String key() {
        return id + "|" + Periods.key(period);
    }

    /** السطر الصغير تحت الاسم */
    public String subtitle() {
        if (note == null || note.length() == 0) return dose;
        return dose + " · " + note;
    }
}
