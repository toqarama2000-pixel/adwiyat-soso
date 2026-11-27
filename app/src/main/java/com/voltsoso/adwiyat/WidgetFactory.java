package com.voltsoso.adwiyat;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

/** بتعبّي صفوف الويدجت — دوا دوا */
public class WidgetFactory implements RemoteViewsService.RemoteViewsFactory {

    private final Context context;
    private final List<Med> rows = new ArrayList<Med>();
    private final List<Boolean> taken = new ArrayList<Boolean>();

    public WidgetFactory(Context context) {
        this.context = context;
    }

    @Override
    public void onCreate() {
        reload();
    }

    @Override
    public void onDataSetChanged() {
        reload();
    }

    private void reload() {
        rows.clear();
        taken.clear();
        int period = Store.currentPeriod(context);
        for (Med m : Meds.forPeriod(period)) {
            rows.add(m);
            taken.add(Store.isTaken(context, m.key()));
        }
    }

    @Override
    public void onDestroy() {
        rows.clear();
        taken.clear();
    }

    @Override
    public int getCount() {
        return rows.size();
    }

    @Override
    public RemoteViews getViewAt(int position) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_row);
        if (position < 0 || position >= rows.size()) return row;

        Med med = rows.get(position);
        boolean isTaken = taken.get(position);

        row.setTextViewText(R.id.row_name, med.name);
        row.setTextViewText(R.id.row_dose, med.subtitle());

        if (isTaken) {
            row.setInt(R.id.row_root, "setBackgroundResource", R.drawable.bg_row_taken);
            row.setInt(R.id.row_circle, "setBackgroundResource", R.drawable.circle_taken);
            row.setViewVisibility(R.id.row_circle, android.view.View.VISIBLE);
            row.setInt(R.id.row_circle, "setImageAlpha", 255);
            row.setTextColor(R.id.row_name, context.getResources().getColor(R.color.green, null));
            row.setTextColor(R.id.row_dose, context.getResources().getColor(R.color.green, null));
        } else {
            int bg = med.highlight ? R.drawable.bg_row_highlight : R.drawable.bg_row_pending;
            row.setInt(R.id.row_root, "setBackgroundResource", bg);
            row.setInt(R.id.row_circle, "setBackgroundResource", R.drawable.circle_empty);
            row.setInt(R.id.row_circle, "setImageAlpha", 0);
            row.setTextColor(R.id.row_name, context.getResources().getColor(R.color.ink, null));
            int doseColor = med.highlight ? R.color.amber_ink : R.color.muted;
            row.setTextColor(R.id.row_dose, context.getResources().getColor(doseColor, null));
        }

        Intent fill = new Intent();
        fill.putExtra(MedsWidget.EXTRA_KEY, med.key());
        fill.putExtra(MedsWidget.EXTRA_TAKEN, isTaken);
        row.setOnClickFillInIntent(R.id.row_root, fill);

        return row;
    }

    @Override
    public RemoteViews getLoadingView() {
        return null;
    }

    @Override
    public int getViewTypeCount() {
        return 1;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public boolean hasStableIds() {
        return false;
    }
}
