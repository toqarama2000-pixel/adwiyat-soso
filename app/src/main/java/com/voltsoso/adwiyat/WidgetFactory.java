package com.voltsoso.adwiyat;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

/**
 * بتعبّي صفوف الويدجت: كل الـ١٤ جرعة، مقسومة بفواصل حسب الوقت،
 * عشان تقدر تطلع وتنزل بينهم كلهم.
 */
public class WidgetFactory implements RemoteViewsService.RemoteViewsFactory {

    /** صف واحد: يا فاصل وقت، يا دوا */
    private static final class Item {
        final boolean header;
        final int period;
        final Med med;
        final boolean taken;

        Item(int period) {
            this.header = true;
            this.period = period;
            this.med = null;
            this.taken = false;
        }

        Item(Med med, boolean taken) {
            this.header = false;
            this.period = med.period;
            this.med = med;
            this.taken = taken;
        }
    }

    private final Context context;
    private final List<Item> items = new ArrayList<Item>();

    public WidgetFactory(Context context) {
        this.context = context;
    }

    /** وين يبدا كل وقت بالقائمة — عشان الويدجت تنزل ع وقت هلأ */
    static int startIndexOf(int period) {
        int index = 0;
        for (int p = 0; p < Periods.COUNT; p++) {
            if (p == period) return index;
            index += 1 + Meds.forPeriod(p).size();
        }
        return 0;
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
        items.clear();
        for (int p = 0; p < Periods.COUNT; p++) {
            List<Med> meds = Meds.forPeriod(p);
            if (meds.isEmpty()) continue;
            items.add(new Item(p));
            for (Med med : meds) {
                items.add(new Item(med, Store.isTaken(context, med.key())));
            }
        }
    }

    @Override
    public void onDestroy() {
        items.clear();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public RemoteViews getViewAt(int position) {
        if (position < 0 || position >= items.size()) {
            return new RemoteViews(context.getPackageName(), R.layout.widget_head);
        }
        Item item = items.get(position);
        return item.header ? headerView(item) : doseView(item);
    }

    private RemoteViews headerView(Item item) {
        RemoteViews view = new RemoteViews(context.getPackageName(), R.layout.widget_head);
        int total = Meds.forPeriod(item.period).size();
        int done  = Store.takenInPeriod(context, item.period);

        boolean isNow = item.period == Store.currentPeriod(context);
        view.setTextViewText(R.id.head_name, Periods.name(item.period) + (isNow ? "  ●" : ""));
        view.setTextViewText(R.id.head_count, done + " من " + total);

        int color = isNow ? R.color.amber_ink : R.color.muted;
        view.setTextColor(R.id.head_name, context.getResources().getColor(color, null));
        view.setTextColor(R.id.head_count, context.getResources().getColor(
                done >= total ? R.color.green : color, null));
        return view;
    }

    private RemoteViews doseView(Item item) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_row);
        Med med = item.med;

        row.setTextViewText(R.id.row_name, med.name);
        row.setTextViewText(R.id.row_dose, med.subtitle());

        if (item.taken) {
            row.setInt(R.id.row_root, "setBackgroundResource", R.drawable.bg_row_taken);
            row.setInt(R.id.row_circle, "setBackgroundResource", R.drawable.circle_taken);
            row.setInt(R.id.row_circle, "setImageAlpha", 255);
            row.setTextColor(R.id.row_name, context.getResources().getColor(R.color.green, null));
            row.setTextColor(R.id.row_dose, context.getResources().getColor(R.color.green, null));
        } else {
            row.setInt(R.id.row_root, "setBackgroundResource",
                    med.highlight ? R.drawable.bg_row_highlight : R.drawable.bg_row_pending);
            row.setInt(R.id.row_circle, "setBackgroundResource", R.drawable.circle_empty);
            row.setInt(R.id.row_circle, "setImageAlpha", 0);
            row.setTextColor(R.id.row_name, context.getResources().getColor(R.color.ink, null));
            row.setTextColor(R.id.row_dose, context.getResources().getColor(
                    med.highlight ? R.color.amber_ink : R.color.muted, null));
        }

        Intent fill = new Intent();
        fill.putExtra(MedsWidget.EXTRA_KEY, med.key());
        fill.putExtra(MedsWidget.EXTRA_TAKEN, item.taken);
        row.setOnClickFillInIntent(R.id.row_root, fill);
        return row;
    }

    @Override
    public RemoteViews getLoadingView() {
        return null;
    }

    @Override
    public int getViewTypeCount() {
        return 2;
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
