package com.aion.app;

import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

/*
 * Projet : Aion
 * Fichier : AlarmRingActivity.java
 * Description : Écran plein écran de sonnerie (Arrêter / Reporter). Redéfinit les méthodes
 *               du cycle de vie (onStart, onResume, onPause, onStop, onDestroy) avec des logs.
 * Responsable(s) :
 * - Khatib Salma
 */
public class AlarmRingActivity extends AppCompatActivity {

    public static final String EXTRA_ALARM_ID = "alarmId";
    private static final String TAG = "AionLifecycle";

    private TextView tvLifecycle;
    private final StringBuilder events = new StringBuilder();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Affichage même téléphone verrouillé + écran allumé
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.activity_alarm_ring);
        tvLifecycle = findViewById(R.id.tvLifecycle);
        logEvent("onCreate");

        TextView tvTime = findViewById(R.id.tvRingTime);
        TextView tvLabel = findViewById(R.id.tvRingLabel);

        int alarmId = getIntent().getIntExtra(EXTRA_ALARM_ID, 0);
        final Alarm alarm = FakeData.getById(alarmId);
        if (alarm != null) {
            tvTime.setText(FakeData.formatTime(this, alarm.hour, alarm.minute));
            tvLabel.setText(alarm.label);
        } else {
            Calendar now = Calendar.getInstance();
            tvTime.setText(FakeData.formatTime(this,
                    now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE)));
            tvLabel.setText(R.string.ring_test_label);
        }

        findViewById(R.id.btnStop).setOnClickListener(v -> finish());

        findViewById(R.id.btnSnooze).setOnClickListener(v -> {
            int minutes = SettingsActivity.snoozeMinutes(this);
            Toast.makeText(this, getString(R.string.ring_snoozed, minutes), Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    // ---------- Cycle de vie ----------

    @Override
    protected void onStart() {
        super.onStart();
        logEvent("onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        logEvent("onResume");
    }

    @Override
    protected void onPause() {
        logEvent("onPause");
        super.onPause();
    }

    @Override
    protected void onStop() {
        logEvent("onStop");
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Log.d(TAG, "onDestroy");
        super.onDestroy();
    }

    private void logEvent(String name) {
        Log.d(TAG, name);
        if (events.length() > 0) events.append(" → ");
        events.append(name);
        if (tvLifecycle != null) tvLifecycle.setText(events.toString());
    }
}
