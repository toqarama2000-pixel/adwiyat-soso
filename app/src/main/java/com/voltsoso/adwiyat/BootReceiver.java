package com.voltsoso.adwiyat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** بعد ما يطفي التلفون ويولّع، التنبيهات بترجع لحالها */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        AlarmReceiver.ensureChannel(context);
        AlarmScheduler.scheduleAll(context);
        MedsWidget.refreshAll(context);
    }
}
