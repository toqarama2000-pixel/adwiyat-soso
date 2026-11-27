package com.voltsoso.adwiyat;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;
import android.widget.Toast;

/** ويدجت الشاشة الرئيسية — بتعرض أدوية الوقت الحالي */
public class MedsWidget extends AppWidgetProvider {

    public static final String ACTION_TOGGLE  = "com.voltsoso.adwiyat.TOGGLE";
    public static final String ACTION_REFRESH = "com.voltsoso.adwiyat.REFRESH";
    public static final String EXTRA_KEY      = "dose_key";
    public static final String EXTRA_TAKEN    = "dose_taken";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            render(context, manager, id);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();

        if (ACTION_TOGGLE.equals(action)) {
            String key = intent.getStringExtra(EXTRA_KEY);
            boolean wasTaken = intent.getBooleanExtra(EXTRA_TAKEN, false);
            Med med = Meds.byKey(key);

            if (med != null) {
                if (wasTaken) {
                    // التراجع لازمه تأكيد — بنفتح التطبيق
                    Intent open = new Intent(context, MainActivity.class);
                    open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    open.putExtra(MainActivity.EXTRA_CONFIRM_UNDO, key);
                    context.startActivity(open);
                } else {
                    Store.setTaken(context, key, true);
                    String msg = Cheers.line() + "  ✓ " + med.name;
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show();
                    refreshAll(context);
                }
            }
            return;
        }

        if (ACTION_REFRESH.equals(action)) {
            refreshAll(context);
            return;
        }

        super.onReceive(context, intent);
    }

    /** بتحدّث كل نسخ الويدجت ع الشاشة */
    public static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName name = new ComponentName(context, MedsWidget.class);
        int[] ids = manager.getAppWidgetIds(name);
        if (ids == null) return;
        manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list);
        for (int id : ids) {
            render(context, manager, id);
        }
    }

    private static void render(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_meds);

        int period = Store.currentPeriod(context);
        int total  = Meds.forPeriod(period).size();
        int done   = Store.takenInPeriod(context, period);

        views.setTextViewText(R.id.widget_title, "دوا " + Periods.name(period));
        views.setTextViewText(R.id.widget_count, done + " من " + total);
        views.setInt(R.id.widget_count, "setBackgroundResource",
                done >= total && total > 0 ? R.drawable.pill_green : R.drawable.pill_grey);
        views.setTextColor(R.id.widget_count, context.getResources().getColor(
                done >= total && total > 0 ? R.color.green : R.color.muted, null));
        views.setProgressBar(R.id.widget_progress, 100,
                total == 0 ? 0 : Math.round(done * 100f / total), false);

        // القائمة
        Intent adapter = new Intent(context, WidgetService.class);
        adapter.setData(Uri.parse("adwiyat://widget/" + widgetId));
        views.setRemoteAdapter(R.id.widget_list, adapter);
        views.setEmptyView(R.id.widget_list, R.id.widget_empty);

        // كبسة ع أي دوا
        Intent toggle = new Intent(context, MedsWidget.class);
        toggle.setAction(ACTION_TOGGLE);
        toggle.setData(Uri.parse("adwiyat://toggle/" + widgetId));
        PendingIntent template = PendingIntent.getBroadcast(context, 0, toggle,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
        views.setPendingIntentTemplate(R.id.widget_list, template);

        // كبسة ع العنوان بتفتح التطبيق
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPending = PendingIntent.getActivity(context, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_header, openPending);

        manager.updateAppWidget(widgetId, views);
    }
}
