package com.voltsoso.adwiyat;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.util.Calendar;

/** بتحط التنبيهات الأربعة ع أوقاتها، وبتعيد حطها كل يوم */
public final class AlarmScheduler {

    public static final String EXTRA_PERIOD = "period";
    private static final int REQUEST_BASE   = 100;
    private static final int SNOOZE_BASE    = 200;

    private AlarmScheduler() { }

    public static void scheduleAll(Context context) {
        for (int p = 0; p < Periods.COUNT; p++) {
            schedule(context, p);
        }
    }

    public static void schedule(Context context, int period) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) return;

        long when = nextTrigger(context, period);
        PendingIntent pending = pendingFor(context, period, REQUEST_BASE + period, "alarm");

        try {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
        } catch (SecurityException e) {
            // إذا النظام ما سمح بتنبيه بالثانية المضبوطة، بنحط تنبيه تقريبي
            manager.setWindow(AlarmManager.RTC_WAKEUP, when, 10 * 60 * 1000L, pending);
        }
    }

    public static void snooze(Context context, int period, int minutes) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) return;

        long when = System.currentTimeMillis() + minutes * 60 * 1000L;
        PendingIntent pending = pendingFor(context, period, SNOOZE_BASE + period, "snooze");

        try {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
        } catch (SecurityException e) {
            manager.setWindow(AlarmManager.RTC_WAKEUP, when, 5 * 60 * 1000L, pending);
        }
    }

    private static PendingIntent pendingFor(Context context, int period, int requestCode, String tag) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra(EXTRA_PERIOD, period);
        intent.setData(Uri.parse("adwiyat://" + tag + "/" + period));
        return PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static long nextTrigger(Context context, int period) {
        int minutes = Store.times(context)[period];
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, minutes / 60);
        cal.set(Calendar.MINUTE, minutes % 60);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return cal.getTimeInMillis();
    }
}
