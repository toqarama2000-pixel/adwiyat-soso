package com.voltsoso.adwiyat;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;

/** شاشة تغيير أوقات الدوا */
public class TimesActivity extends Activity {

    private LinearLayout container;
    private TextView note;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_times);

        container = findViewById(R.id.times_container);
        note      = findViewById(R.id.times_note);

        Button back = findViewById(R.id.times_back);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        render();
    }

    private void render() {
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        int[] times = Store.times(this);

        for (int p = 0; p < Periods.COUNT; p++) {
            final int period = p;
            View row = inflater.inflate(R.layout.row_time, container, false);
            TextView name  = row.findViewById(R.id.time_name);
            TextView value = row.findViewById(R.id.time_value);

            name.setText("دوا " + Periods.name(p));
            value.setText(Store.timeLabel(times[p]));

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pickTime(period);
                }
            });
            container.addView(row);
        }

        note.setText("وقت دوا " + Periods.name(Periods.MORNING)
                + " هو كمان وقت تجديد اليوم — الساعة "
                + Store.timeLabel(times[Periods.MORNING])
                + " الصندوقات ترجع فاضية لحالها.");
    }

    private void pickTime(final int period) {
        int current = Store.times(this)[period];
        TimePickerDialog dialog = new TimePickerDialog(this,
                new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hour, int minute) {
                        Store.setTime(TimesActivity.this, period, hour * 60 + minute);
                        AlarmScheduler.scheduleAll(TimesActivity.this);
                        MedsWidget.refreshAll(TimesActivity.this);
                        render();
                    }
                },
                current / 60, current % 60, false);
        dialog.show();
    }
}
