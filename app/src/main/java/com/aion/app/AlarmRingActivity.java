package com.aion.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

/*
 * Projet : Aion
 * Fichier : AlarmRingActivity.java
 * Description : Full-screen ring screen (Stop / Snooze), shown over the lock screen
 * Responsable(s) :
 * - Khatib Salma
 */
public class AlarmRingActivity extends AppCompatActivity {
    private static final String TAG = "AionLifecycle";

    private TextView tvTime;
    private TextView tvLabel;

    private int alarmId;
    private String label = "";
    private int hour;
    private int minute;

    private final BroadcastReceiver finishReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            finish();
        }
    };

    // ========== NAVIGATION (Intent) ==========
    public static Intent intent(Context ctx, int id, String label, int hour, int minute) {
        return new Intent(ctx, AlarmRingActivity.class)
                .putExtra(AlarmRingService.EXTRA_ALARM_ID, id)
                .putExtra(AlarmRingService.EXTRA_LABEL, label == null ? "" : label)
                .putExtra(AlarmRingService.EXTRA_HOUR, hour)
                .putExtra(AlarmRingService.EXTRA_MINUTE, minute)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    // ========== LIFECYCLE (logged in Logcat, tag AionLifecycle) ==========
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");

        // ========== ANDROID API : show over the lock screen, wake the screen ==========
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        // ========== INTERFACE GRAPHIQUE ==========
        setContentView(R.layout.activity_alarm_ring);
        tvTime = findViewById(R.id.tvRingTime);
        tvLabel = findViewById(R.id.tvRingLabel);
        bind(getIntent());

        findViewById(R.id.btnStop).setOnClickListener(v -> {
            startService(new Intent(this, AlarmRingService.class).setAction(AlarmRingService.ACTION_STOP));
            finish();
        });

        findViewById(R.id.btnSnooze).setOnClickListener(v -> {
            startService(AlarmRingService.ringIntent(this, alarmId, label, hour, minute)
                    .setAction(AlarmRingService.ACTION_SNOOZE));
            Toast.makeText(this, getString(R.string.ring_snoozed,
                    SettingsActivity.snoozeMinutes(this)), Toast.LENGTH_SHORT).show();
            finish();
        });

        // Closes this screen when the ringing is stopped from elsewhere (notification, auto-stop)
        ContextCompat.registerReceiver(this, finishReceiver,
                new IntentFilter(AlarmRingService.ACTION_FINISHED), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        bind(intent);
    }

    private void bind(Intent intent) {
        alarmId = intent.getIntExtra(AlarmRingService.EXTRA_ALARM_ID, 0);
        String l = intent.getStringExtra(AlarmRingService.EXTRA_LABEL);
        label = l == null ? "" : l;
        hour = intent.getIntExtra(AlarmRingService.EXTRA_HOUR, 0);
        minute = intent.getIntExtra(AlarmRingService.EXTRA_MINUTE, 0);
        tvTime.setText(AlarmUtils.formatTime(this, hour, minute));
        tvLabel.setText(label.isEmpty() ? getString(R.string.ring_title) : label);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
    }

    @Override
    protected void onPause() {
        Log.d(TAG, "onPause");
        super.onPause();
    }

    @Override
    protected void onStop() {
        Log.d(TAG, "onStop");
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Log.d(TAG, "onDestroy");
        try {
            unregisterReceiver(finishReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        super.onDestroy();
    }
}
