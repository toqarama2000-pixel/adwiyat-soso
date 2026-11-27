package com.voltsoso.adwiyat;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;

/** ويدجت الشاشة الرئيسية */
public class MedsWidget extends AppWidgetProvider {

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
        if (ACTION_REFRESH.equals(intent.getAction())) {
            refreshAll(context);
            return;
        }
        super.onReceive(context, intent);
    }

    public static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, MedsWidget.class));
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
        boolean full = total > 0 && done >= total;

        views.setTextViewText(R.id.widget_greet, Greet.line());
        views.setTextViewText(R.id.widget_title, "دوا " + Periods.name(period));
        views.setTextViewText(R.id.widget_count, done + " من " + total);
        views.setInt(R.id.widget_count, "setBackgroundResource",
                full ? R.drawable.pill_green : R.drawable.pill_grey);
        views.setTextColor(R.id.widget_count, context.getResources().getColor(
                full ? R.color.green : R.color.muted, null));
        views.setProgressBar(R.id.widget_progress, 100,
                total == 0 ? 0 : Math.round(done * 100f / total), false);

        Intent adapter = new Intent(context, WidgetService.class);
        adapter.setData(Uri.parse("adwiyat://widget/" + widgetId));
        views.setRemoteAdapter(R.id.widget_list, adapter);
        views.setEmptyView(R.id.widget_list, R.id.widget_empty);

        // تنزل ع أدوية الوقت الحالي بس لما يتغيّر الوقت — مش كل مرة
        if (Store.lastScrollPeriod(context) != period) {
            views.setScrollPosition(R.id.widget_list, WidgetFactory.startIndexOf(period));
            Store.setLastScrollPeriod(context, period);
        }

        // كبسة ع أي دوا بتفتح شاشة الزقفة
        Intent tap = new Intent(context, TapActivity.class);
        tap.setData(Uri.parse("adwiyat://tap/" + widgetId));
        PendingIntent template = PendingIntent.getActivity(context, 0, tap,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
        views.setPendingIntentTemplate(R.id.widget_list, template);

        // كبسة ع العنوان بتفتح التطبيق
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.widget_header, PendingIntent.getActivity(
                context, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        manager.updateAppWidget(widgetId, views);
    }
}
