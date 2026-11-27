package com.voltsoso.adwiyat;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.RotateAnimation;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** الشاشة اللي بتفتح لما تكبس ع أيقونة التطبيق */
public class MainActivity extends Activity {

    public static final String EXTRA_CONFIRM_UNDO = "confirm_undo";

    private static final Locale AR = new Locale("ar");

    private LinearLayout container;
    private LinearLayout week;
    private TextView greet;
    private TextView today;
    private TextView summary;
    private TextView hint;
    private ProgressBar summaryProgress;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);

        container       = findViewById(R.id.container);
        week            = findViewById(R.id.week);
        greet           = findViewById(R.id.greet);
        today           = findViewById(R.id.today);
        summary         = findViewById(R.id.summary);
        hint            = findViewById(R.id.hint);
        summaryProgress = findViewById(R.id.summary_progress);

        ImageButton gear = findViewById(R.id.gear);
        gear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TimesActivity.class));
            }
        });

        askNotificationPermission();
        AlarmScheduler.scheduleAll(this);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();

        Intent intent = getIntent();
        if (intent != null) {
            String key = intent.getStringExtra(EXTRA_CONFIRM_UNDO);
            if (key != null) {
                intent.removeExtra(EXTRA_CONFIRM_UNDO);
                Med med = Meds.byKey(key);
                if (med != null && Store.isTaken(this, key)) askUndo(med);
            }
        }
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{ Manifest.permission.POST_NOTIFICATIONS }, 11);
            }
        }
    }

    // ---------------- الرسم ----------------

    private void render() {
        greet.setText(Greet.line());
        today.setText(arabicDate());

        int total = Meds.total();
        int done  = Store.takenToday(this);

        if (done >= total) {
            summary.setText(getString(R.string.all_done));
            summary.setTextColor(getResources().getColor(R.color.green, null));
        } else {
            summary.setText("أخذتِ " + done + " من " + total);
            summary.setTextColor(getResources().getColor(R.color.ink, null));
        }
        summaryProgress.setProgress(total == 0 ? 0 : Math.round(done * 100f / total));

        int[] times = Store.times(this);
        hint.setText("الصندوقات ترجع فاضية بكرا الساعة " + Store.timeLabel(times[Periods.MORNING]));

        buildList();
        buildWeek();
    }

    private void buildList() {
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        int current = Store.currentPeriod(this);

        for (int p = 0; p < Periods.COUNT; p++) {
            List<Med> meds = Meds.forPeriod(p);
            if (meds.isEmpty()) continue;

            View head = inflater.inflate(R.layout.row_period, container, false);
            TextView name  = head.findViewById(R.id.period_name);
            TextView count = head.findViewById(R.id.period_count);
            TextView now   = head.findViewById(R.id.period_now);

            int done = Store.takenInPeriod(this, p);
            name.setText(Periods.name(p));
            count.setText(done + " من " + meds.size());
            if (done >= meds.size()) {
                count.setBackgroundResource(R.drawable.pill_green);
                count.setTextColor(getResources().getColor(R.color.green, null));
            }
            now.setVisibility(p == current ? View.VISIBLE : View.GONE);
            container.addView(head);

            for (Med med : meds) {
                container.addView(buildDoseRow(inflater, med));
            }
        }
    }

    private View buildDoseRow(LayoutInflater inflater, final Med med) {
        View row = inflater.inflate(R.layout.row_dose, container, false);

        ImageView circle = row.findViewById(R.id.dose_circle);
        TextView  name   = row.findViewById(R.id.dose_name);
        TextView  sub    = row.findViewById(R.id.dose_sub);
        TextView  undo   = row.findViewById(R.id.dose_undo);

        boolean taken = Store.isTaken(this, med.key());
        name.setText(med.name);

        if (taken) {
            row.setBackgroundResource(R.drawable.bg_row_taken);
            circle.setBackgroundResource(R.drawable.circle_taken);
            circle.setImageAlpha(255);
            long at = Store.takenAt(this, med.key());
            sub.setText("أخذتِها الساعة " + clock(at));
            sub.setTextColor(getResources().getColor(R.color.green, null));
            undo.setVisibility(View.VISIBLE);
            undo.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    askUndo(med);
                }
            });
        } else {
            row.setBackgroundResource(med.highlight
                    ? R.drawable.bg_row_highlight : R.drawable.bg_row_pending);
            circle.setBackgroundResource(R.drawable.circle_empty);
            circle.setImageAlpha(0);
            sub.setText(med.subtitle());
            sub.setTextColor(getResources().getColor(
                    med.highlight ? R.color.amber_ink : R.color.ink, null));
            undo.setVisibility(View.GONE);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    take(med);
                }
            });
        }
        return row;
    }

    private void buildWeek() {
        week.removeAllViews();
        List<String> keys = Store.lastSevenDayKeys(this);
        int total = Meds.total();

        Calendar cal = Store.dayCalendar(this);
        cal.add(Calendar.DAY_OF_YEAR, -6);
        SimpleDateFormat shortDay = new SimpleDateFormat("EEE", AR);

        for (int i = 0; i < keys.size(); i++) {
            int done = Store.takenOnDay(this, keys.get(i));

            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams cellParams =
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cellParams.setMarginEnd(dp(5));
            cell.setLayoutParams(cellParams);

            TextView box = new TextView(this);
            box.setText(String.valueOf(done));
            box.setGravity(Gravity.CENTER);
            box.setTextSize(15f);
            box.setHeight(dp(44));
            if (done == 0) {
                box.setBackgroundResource(R.drawable.pill_grey);
                box.setTextColor(getResources().getColor(R.color.muted, null));
            } else if (done >= total) {
                box.setBackgroundResource(R.drawable.circle_taken);
                box.setTextColor(getResources().getColor(R.color.white, null));
            } else {
                box.setBackgroundResource(R.drawable.pill_amber);
                box.setTextColor(getResources().getColor(R.color.amber_ink, null));
            }
            cell.addView(box);

            TextView label = new TextView(this);
            label.setText(shortDay.format(cal.getTime()));
            label.setGravity(Gravity.CENTER);
            label.setTextSize(13f);
            label.setTextColor(getResources().getColor(R.color.muted, null));
            cell.addView(label);

            week.addView(cell);
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
    }

    // ---------------- الأفعال ----------------

    private void take(Med med) {
        Store.setTaken(this, med.key(), true);
        MedsWidget.refreshAll(this);
        render();
        showCheer(med);
    }

    private void askUndo(final Med med) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_ask, null);
        dialog.setContentView(view);

        TextView text = view.findViewById(R.id.ask_text);
        String dose = med.dose == null || med.dose.length() == 0 ? "" : " (" + med.dose + ")";
        text.setText("متأكدة إنك ما أخذتِ " + med.name + dose + "؟");

        Button yes = view.findViewById(R.id.ask_yes);
        Button no  = view.findViewById(R.id.ask_no);

        yes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Store.setTaken(MainActivity.this, med.key(), false);
                MedsWidget.refreshAll(MainActivity.this);
                dialog.dismiss();
                render();
            }
        });
        no.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    private void showCheer(Med med) {
        boolean allDone = Store.takenToday(this) >= Meds.total();

        final Dialog dialog = new Dialog(this, R.style.CheerDialog);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_cheer, null);
        dialog.setContentView(view);

        TextView text = view.findViewById(R.id.cheer_text);
        TextView sub  = view.findViewById(R.id.cheer_sub);
        text.setText(allDone
                ? getString(R.string.all_done) + "\nبالشفاء سوسو الحلوة"
                : Cheers.line());
        sub.setText("أخذتِ " + med.name);

        view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        TextView clap = view.findViewById(R.id.cheer_icon);
        RotateAnimation shake = new RotateAnimation(
                -14f, 14f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        shake.setDuration(230);
        shake.setRepeatCount(allDone ? 13 : 7);
        shake.setRepeatMode(Animation.REVERSE);
        clap.startAnimation(shake);

        dialog.show();

        final long wait = allDone ? 4200L : 2600L;
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if (dialog.isShowing() && !isFinishing() && !isDestroyed()) dialog.dismiss();
            }
        }, wait);
    }

    // ---------------- مساعدات ----------------

    private String arabicDate() {
        try {
            SimpleDateFormat fmt = new SimpleDateFormat("EEEE d MMMM", AR);
            return fmt.format(Store.dayCalendar(this).getTime());
        } catch (Exception e) {
            return "";
        }
    }

    private String clock(long millis) {
        try {
            return new SimpleDateFormat("h:mm", AR).format(new Date(millis));
        } catch (Exception e) {
            return "";
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
