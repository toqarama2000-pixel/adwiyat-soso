package com.voltsoso.adwiyat;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** التنبيه اللي بيغطي الشاشة ع وقت الدوا */
public class AlertActivity extends Activity {

    private int period = Periods.MORNING;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.activity_alert);

        period = getIntent().getIntExtra(AlarmScheduler.EXTRA_PERIOD, Periods.MORNING);
        if (period < 0 || period >= Periods.COUNT) period = Periods.MORNING;

        list = findViewById(R.id.alert_list);

        TextView title = findViewById(R.id.alert_title);
        TextView time  = findViewById(R.id.alert_time);
        title.setText("وقت دوا " + Periods.name(period));
        time.setText("الساعة " + Store.timeLabel(Store.times(this)[period]));

        Button done = findViewById(R.id.alert_done);
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlarmReceiver.cancel(AlertActivity.this, period);
                Intent open = new Intent(AlertActivity.this, MainActivity.class);
                open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(open);
                finish();
            }
        });

        Button snooze = findViewById(R.id.alert_snooze);
        snooze.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlarmReceiver.cancel(AlertActivity.this, period);
                AlarmScheduler.snooze(AlertActivity.this, period, 10);
                Toast.makeText(AlertActivity.this, "رح أذكّرك بعد ١٠ دقايق", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        list.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        List<Med> meds = Meds.forPeriod(period);

        for (final Med med : meds) {
            View row = inflater.inflate(R.layout.row_dose, list, false);
            ImageView circle = row.findViewById(R.id.dose_circle);
            TextView  name   = row.findViewById(R.id.dose_name);
            TextView  sub    = row.findViewById(R.id.dose_sub);
            row.findViewById(R.id.dose_undo).setVisibility(View.GONE);

            name.setText(med.name);
            boolean taken = Store.isTaken(this, med.key());

            if (taken) {
                row.setBackgroundResource(R.drawable.bg_row_taken);
                circle.setBackgroundResource(R.drawable.circle_taken);
                circle.setImageAlpha(255);
                sub.setText("أخذتِها");
                sub.setTextColor(getResources().getColor(R.color.green, null));
            } else {
                row.setBackgroundResource(med.highlight
                        ? R.drawable.bg_row_highlight : R.drawable.bg_row_pending);
                circle.setBackgroundResource(R.drawable.circle_empty);
                circle.setImageAlpha(0);
                sub.setText(med.subtitle());
                sub.setTextColor(getResources().getColor(
                        med.highlight ? R.color.amber_ink : R.color.ink, null));
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Store.setTaken(AlertActivity.this, med.key(), true);
                        MedsWidget.refreshAll(AlertActivity.this);
                        Toast.makeText(AlertActivity.this,
                                Cheers.line() + "  ✓ " + med.name, Toast.LENGTH_SHORT).show();
                        render();
                    }
                });
            }
            list.addView(row);
        }
    }
}
