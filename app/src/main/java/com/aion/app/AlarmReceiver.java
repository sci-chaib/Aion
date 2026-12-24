package com.aion.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.content.ContextCompat;

/*
 * Projet : Aion
 * Fichier : AlarmReceiver.java
 * Description : BroadcastReceiver fired by AlarmManager: starts the ringing or shows the reminder, then schedules the next occurrence
 * Responsable(s) :
 * - Chaib Mohamed
 */
public class AlarmReceiver extends BroadcastReceiver {
    // ========== ANDROID API : BroadcastReceiver (alarm trigger) ==========
    @Override
    public void onReceive(Context context, Intent intent) {
        final Context app = context.getApplicationContext();
        final String action = intent.getAction();
        final int alarmId = intent.getIntExtra(AlarmRingService.EXTRA_ALARM_ID, 0);

        if (AlarmScheduler.ACTION_RING.equals(action)
                && intent.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE, false)) {
            startRinging(app, alarmId,
                    intent.getStringExtra(AlarmRingService.EXTRA_LABEL),
                    intent.getIntExtra(AlarmRingService.EXTRA_HOUR, 0),
                    intent.getIntExtra(AlarmRingService.EXTRA_MINUTE, 0));
            return;
        }

        // ========== ASYNCHRONOUS PROCESSING : database work off the main thread ==========
        final PendingResult result = goAsync();
        AlarmRepository.IO.execute(() -> {
            try {
                AlarmDao dao = AppDatabase.getInstance(app).alarmDao();
                Alarm alarm = dao.getById(alarmId);
                if (alarm == null || !alarm.enabled) return;

                boolean hasMore = AlarmScheduler.scheduleNext(app, alarm);
                if (!hasMore) {
                    alarm.enabled = false;
                    dao.update(alarm);
                }

                if (AlarmScheduler.ACTION_RING.equals(action)) {
                    startRinging(app, alarm.id, alarm.label, alarm.hour, alarm.minute);
                } else if (AlarmScheduler.ACTION_NOTIFY.equals(action)) {
                    NotificationHelper.showReminder(app, alarm);
                }
            } finally {
                result.finish();
            }
        });
    }

    private void startRinging(Context app, int id, String label, int hour, int minute) {
        String safeLabel = label == null ? "" : label;
        try {
            ContextCompat.startForegroundService(app,
                    AlarmRingService.ringIntent(app, id, safeLabel, hour, minute));
        } catch (Exception e) {
            // The system refused to start the service: fall back to a full-screen notification
            NotificationHelper.showRingFallback(app, id, safeLabel, hour, minute);
        }
    }
}
