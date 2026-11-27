package com.voltsoso.adwiyat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;

import java.util.List;

/** بتشتغل ع وقت كل جرعة: تنبيه بصوت بيغطي الشاشة */
public class AlarmReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "soso_doses";
    private static final int NOTIF_BASE   = 500;

    @Override
    public void onReceive(Context context, Intent intent) {
        int period = intent.getIntExtra(AlarmScheduler.EXTRA_PERIOD, Periods.MORNING);
        if (period < 0 || period >= Periods.COUNT) period = Periods.MORNING;

        ensureChannel(context);
        notifyDose(context, period);

        // تنبيه بكرا ع نفس الوقت
        AlarmScheduler.schedule(context, period);
        MedsWidget.refreshAll(context);
    }

    static void ensureChannel(Context context) {
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel),
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.notif_channel));
        channel.enableVibration(true);
        channel.setVibrationPattern(new long[]{ 0, 500, 300, 500, 300, 500 });
        channel.setBypassDnd(true);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

        Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (sound == null) sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        channel.setSound(sound, attrs);

        manager.createNotificationChannel(channel);
    }

    private void notifyDose(Context context, int period) {
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        List<Med> meds = Meds.forPeriod(period);
        int done = Store.takenInPeriod(context, period);
        if (meds.isEmpty()) return;

        Intent full = new Intent(context, AlertActivity.class);
        full.putExtra(AlarmScheduler.EXTRA_PERIOD, period);
        full.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent fullPending = PendingIntent.getActivity(context, 300 + period, full,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        StringBuilder names = new StringBuilder();
        for (Med med : meds) {
            if (Store.isTaken(context, med.key())) continue;
            if (names.length() > 0) names.append("، ");
            names.append(med.name);
        }
        if (names.length() == 0) names.append("كلهم مأخودين");

        Notification notification = new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_check)
                .setContentTitle("وقت دوا " + Periods.name(period))
                .setContentText(names.toString())
                .setStyle(new Notification.BigTextStyle().bigText(
                        names + "\n(" + done + " من " + meds.size() + " مأخودين)"))
                .setCategory(Notification.CATEGORY_ALARM)
                .setPriority(Notification.PRIORITY_MAX)
                .setAutoCancel(true)
                .setOngoing(false)
                .setContentIntent(fullPending)
                .setFullScreenIntent(fullPending, true)
                .build();

        manager.notify(NOTIF_BASE + period, notification);
    }

    static void cancel(Context context, int period) {
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(NOTIF_BASE + period);
    }
}
