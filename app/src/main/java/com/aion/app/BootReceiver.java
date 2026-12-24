package com.aion.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/*
 * Projet : Aion
 * Fichier : BootReceiver.java
 * Description : Reschedules all alarms after a reboot, an app update or a time change
 * Responsable(s) :
 * - Chaib Mohamed
 */
public class BootReceiver extends BroadcastReceiver {
    // ========== ANDROID API : BroadcastReceiver (reboot, update, time change) ==========
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        final Context app = context.getApplicationContext();
        final PendingResult result = goAsync();
        AlarmRepository.IO.execute(() -> {
            try {
                AlarmScheduler.scheduleAll(app);
            } finally {
                result.finish();
            }
        });
    }
}
