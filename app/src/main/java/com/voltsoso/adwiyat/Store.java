package com.voltsoso.adwiyat;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * كل البيانات محفوظة ع التلفون لحاله — ولا إشي بينبعت ع الإنترنت.
 * اليوم بيبدا ع وقت دوا الصباح، فقبل هاد الوقت بنحسبه لسا يوم إمبارح.
 */
public final class Store {

    private static final String PREFS     = "soso";
    private static final String KEY_LOG   = "log";
    private static final String KEY_TIMES = "times";
    private static final String KEY_SCROLL = "scroll_period";
    private static final int    KEEP_DAYS = 40;

    private Store() { }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------------- الأوقات ----------------

    public static int[] times(Context c) {
        int[] out = new int[Periods.COUNT];
        System.arraycopy(Periods.DEFAULT_MINUTES, 0, out, 0, Periods.COUNT);
        String raw = prefs(c).getString(KEY_TIMES, null);
        if (raw == null) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < Periods.COUNT && i < arr.length(); i++) {
                int v = arr.optInt(i, out[i]);
                if (v >= 0 && v < 24 * 60) out[i] = v;
            }
        } catch (Exception ignored) { }
        return out;
    }

    public static void setTime(Context c, int period, int minutes) {
        if (period < 0 || period >= Periods.COUNT) return;
        int[] t = times(c);
        t[period] = minutes;
        JSONArray arr = new JSONArray();
        for (int v : t) arr.put(v);
        prefs(c).edit().putString(KEY_TIMES, arr.toString()).apply();
    }

    /** آخر وقت نزّلنا الويدجت عنده — عشان ما نلخبطها وهي بتسحب */
    public static int lastScrollPeriod(Context c) {
        return prefs(c).getInt(KEY_SCROLL, -1);
    }

    public static void setLastScrollPeriod(Context c, int period) {
        prefs(c).edit().putInt(KEY_SCROLL, period).apply();
    }

    public static String timeLabel(int minutes) {
        int h = minutes / 60;
        int m = minutes % 60;
        String suffix = h < 12 ? "ص" : "م";
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        return String.format(Locale.US, "%d:%02d", h12, m) + " " + suffix;
    }

    // ---------------- اليوم ----------------

    /** بداية اليوم = وقت دوا الصباح */
    public static int dayStartMinutes(Context c) {
        return times(c)[Periods.MORNING];
    }

    public static String dayKey(Context c) {
        return dayKey(c, Calendar.getInstance());
    }

    public static String dayKey(Context c, Calendar when) {
        Calendar cal = (Calendar) when.clone();
        int mins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        if (mins < dayStartMinutes(c)) {
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return String.format(Locale.US, "%04d-%02d-%02d",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }

    /** التاريخ المعروض فوق بالشاشة */
    public static Calendar dayCalendar(Context c) {
        Calendar cal = Calendar.getInstance();
        int mins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        if (mins < dayStartMinutes(c)) cal.add(Calendar.DAY_OF_YEAR, -1);
        return cal;
    }

    /** أي فترة إحنا فيها هلأ */
    public static int currentPeriod(Context c) {
        int[] t = times(c);
        int start = t[Periods.MORNING];
        Calendar cal = Calendar.getInstance();
        int now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        int rel = mod1440(now - start);
        int best = Periods.MORNING;
        int bestRel = -1;
        for (int i = 0; i < Periods.COUNT; i++) {
            int relI = mod1440(t[i] - start);
            if (relI <= rel && relI >= bestRel) {
                bestRel = relI;
                best = i;
            }
        }
        return best;
    }

    private static int mod1440(int v) {
        return ((v % 1440) + 1440) % 1440;
    }

    // ---------------- السجل ----------------

    private static JSONObject log(Context c) {
        try {
            String raw = prefs(c).getString(KEY_LOG, null);
            if (raw == null) return new JSONObject();
            return new JSONObject(raw);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void saveLog(Context c, JSONObject obj) {
        prefs(c).edit().putString(KEY_LOG, obj.toString()).apply();
    }

    private static JSONObject day(Context c, String dayKey) {
        JSONObject all = log(c);
        JSONObject d = all.optJSONObject(dayKey);
        return d == null ? new JSONObject() : d;
    }

    public static boolean isTaken(Context c, String doseKey) {
        return day(c, dayKey(c)).optLong(doseKey, 0L) > 0L;
    }

    public static long takenAt(Context c, String doseKey) {
        return day(c, dayKey(c)).optLong(doseKey, 0L);
    }

    public static void setTaken(Context c, String doseKey, boolean taken) {
        String dk = dayKey(c);
        JSONObject all = log(c);
        JSONObject d = all.optJSONObject(dk);
        if (d == null) d = new JSONObject();
        try {
            if (taken) {
                d.put(doseKey, System.currentTimeMillis());
            } else {
                d.remove(doseKey);
            }
            all.put(dk, d);
        } catch (Exception ignored) { }
        prune(all);
        saveLog(c, all);
    }

    /** بنخلي آخر ٤٠ يوم بس عشان الملف ما يكبر */
    private static void prune(JSONObject all) {
        if (all.length() <= KEEP_DAYS) return;
        List<String> keys = new ArrayList<String>();
        for (Iterator<String> it = all.keys(); it.hasNext(); ) keys.add(it.next());
        Collections.sort(keys);
        int extra = keys.size() - KEEP_DAYS;
        for (int i = 0; i < extra; i++) all.remove(keys.get(i));
    }

    public static int takenInPeriod(Context c, int period) {
        JSONObject d = day(c, dayKey(c));
        int n = 0;
        for (Med m : Meds.forPeriod(period)) {
            if (d.optLong(m.key(), 0L) > 0L) n++;
        }
        return n;
    }

    public static int takenToday(Context c) {
        JSONObject d = day(c, dayKey(c));
        int n = 0;
        for (Med m : Meds.all()) {
            if (d.optLong(m.key(), 0L) > 0L) n++;
        }
        return n;
    }

    public static int takenOnDay(Context c, String dayKey) {
        JSONObject d = day(c, dayKey);
        int n = 0;
        for (Med m : Meds.all()) {
            if (d.optLong(m.key(), 0L) > 0L) n++;
        }
        return n;
    }

    /** مفاتيح آخر ٧ أيام، من الأقدم للأحدث */
    public static List<String> lastSevenDayKeys(Context c) {
        List<String> out = new ArrayList<String>();
        Calendar cal = dayCalendar(c);
        cal.add(Calendar.DAY_OF_YEAR, -6);
        for (int i = 0; i < 7; i++) {
            out.add(String.format(Locale.US, "%04d-%02d-%02d",
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH)));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }
}
