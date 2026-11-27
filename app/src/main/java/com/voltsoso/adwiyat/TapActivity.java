package com.voltsoso.adwiyat;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.OvershootInterpolator;
import android.view.animation.RotateAnimation;
import android.view.animation.ScaleAnimation;
import android.widget.TextView;

/** بتطلع فوق الشاشة الرئيسية لما تكبس ع دوا من الويدجت */
public class TapActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        String key = getIntent().getStringExtra(MedsWidget.EXTRA_KEY);
        boolean wasTaken = getIntent().getBooleanExtra(MedsWidget.EXTRA_TAKEN, false);
        Med med = Meds.byKey(key);

        if (med == null) {
            finish();
            return;
        }

        // التراجع لازمه تأكيد — بنفتح التطبيق
        if (wasTaken || Store.isTaken(this, key)) {
            Intent open = new Intent(this, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            open.putExtra(MainActivity.EXTRA_CONFIRM_UNDO, key);
            startActivity(open);
            finish();
            return;
        }

        Store.setTaken(this, key, true);
        MedsWidget.refreshAll(this);

        setContentView(R.layout.activity_tap);
        boolean allDone = Store.takenToday(this) >= Meds.total();

        TextView text = findViewById(R.id.tap_text);
        TextView sub  = findViewById(R.id.tap_sub);
        text.setText(allDone
                ? getString(R.string.all_done) + "\nبالشفاء سوسو الحلوة"
                : Cheers.line());
        sub.setText("أخذتِ " + med.name + " ✓");

        animateCard(allDone);

        findViewById(R.id.tap_root).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!isFinishing() && !isDestroyed()) finish();
            }
        }, allDone ? 4200L : 2600L);
    }

    /** الكرت بيكبر، والإيدين بتزقّف */
    private void animateCard(boolean allDone) {
        View card = findViewById(R.id.tap_card);
        ScaleAnimation grow = new ScaleAnimation(
                0.55f, 1f, 0.55f, 1f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        grow.setDuration(380);
        grow.setInterpolator(new OvershootInterpolator(2.2f));
        card.startAnimation(grow);

        TextView clap = findViewById(R.id.tap_clap);
        RotateAnimation shake = new RotateAnimation(
                -14f, 14f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        shake.setDuration(230);
        shake.setRepeatCount(allDone ? 13 : 7);
        shake.setRepeatMode(Animation.REVERSE);
        shake.setStartOffset(180);
        clap.startAnimation(shake);
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, android.R.anim.fade_out);
    }
}
