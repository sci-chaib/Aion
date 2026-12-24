package com.aion.app;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.ServiceCompat;

/*
 * Projet : Aion
 * Fichier : AlarmRingService.java
 * Description : Foreground service that plays the ringtone, vibrates, and handles Stop / Snooze
 * Responsable(s) :
 * - Chaib Mohamed
 */
public class AlarmRingService extends Service {
    public static final String ACTION_RING = "com.aion.app.service.RING";
    public static final String ACTION_STOP = "com.aion.app.service.STOP";
    public static final String ACTION_SNOOZE = "com.aion.app.service.SNOOZE";
    public static final String ACTION_FINISHED = "com.aion.app.RING_FINISHED";

    public static final String EXTRA_ALARM_ID = "alarmId";
    public static final String EXTRA_LABEL = "label";
    public static final String EXTRA_HOUR = "hour";
    public static final String EXTRA_MINUTE = "minute";

    private static final long MAX_RING_MS = 2 * 60_000L;

    // ========== ANDROID API : FOREGROUND SERVICE ==========
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoStop = this::stopRinging;
    private MediaPlayer player;
    private Vibrator vibrator;

    public static Intent ringIntent(Context ctx, int id, String label, int hour, int minute) {
        return new Intent(ctx, AlarmRingService.class)
                .setAction(ACTION_RING)
                .putExtra(EXTRA_ALARM_ID, id)
                .putExtra(EXTRA_LABEL, label == null ? "" : label)
                .putExtra(EXTRA_HOUR, hour)
                .putExtra(EXTRA_MINUTE, minute);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String action = intent.getAction();
        int id = intent.getIntExtra(EXTRA_ALARM_ID, 0);
        String label = intent.getStringExtra(EXTRA_LABEL);
        int hour = intent.getIntExtra(EXTRA_HOUR, 0);
        int minute = intent.getIntExtra(EXTRA_MINUTE, 0);

        if (ACTION_STOP.equals(action)) {
            stopRinging();
            return START_NOT_STICKY;
        }
        if (ACTION_SNOOZE.equals(action)) {
            AlarmScheduler.snooze(this, id, label == null ? "" : label, hour, minute,
                    SettingsActivity.snoozeMinutes(this));
            stopRinging();
            return START_NOT_STICKY;
        }

        // The foreground notification must be shown first, then sound and vibration start
        Notification notification = NotificationHelper.buildRing(this, id, label, hour, minute, true);
        int type = Build.VERSION.SDK_INT >= 29 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK : 0;
        ServiceCompat.startForeground(this, NotificationHelper.RING_NOTIFICATION_ID, notification, type);

        startSound();
        startVibration();
        handler.removeCallbacks(autoStop);
        handler.postDelayed(autoStop, MAX_RING_MS);
        return START_NOT_STICKY;
    }

    // ========== SOUND (MediaPlayer on the alarm stream) ==========
    private void startSound() {
        releasePlayer();
        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS, Context.MODE_PRIVATE);
        String saved = prefs.getString(SettingsActivity.KEY_RINGTONE_URI, "");
        Uri uri = saved.isEmpty() ? defaultUri() : Uri.parse(saved);
        play(uri, true);
    }

    private Uri defaultUri() {
        Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        return uri;
    }

    private void play(Uri uri, boolean allowFallback) {
        try {
            MediaPlayer mp = new MediaPlayer();
            player = mp;
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            mp.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            mp.setDataSource(this, uri);
            mp.setLooping(true);
            mp.setOnPreparedListener(MediaPlayer::start);
            mp.setOnErrorListener((m, what, extra) -> {
                releasePlayer();
                if (allowFallback) play(defaultUri(), false);
                return true;
            });
            mp.prepareAsync();
        } catch (Exception e) {
            releasePlayer();
            if (allowFallback) play(defaultUri(), false);
        }
    }

    private void releasePlayer() {
        if (player != null) {
            try {
                player.stop();
            } catch (IllegalStateException ignored) {
            }
            player.release();
            player = null;
        }
    }

    // ========== VIBRATION ==========
    private void startVibration() {
        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(SettingsActivity.KEY_VIBRATION, true)) return;

        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            vibrator = vm == null ? null : vm.getDefaultVibrator();
        } else {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        }
        if (vibrator == null || !vibrator.hasVibrator()) return;

        long[] pattern = {0, 700, 500};
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0),
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build());
        } else {
            vibrator.vibrate(pattern, 0);
        }
    }

    // ========== STOP AND CLEAN UP ==========
    private void stopRinging() {
        handler.removeCallbacks(autoStop);
        releasePlayer();
        if (vibrator != null) vibrator.cancel();
        sendBroadcast(new Intent(ACTION_FINISHED).setPackage(getPackageName()));
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        NotificationManagerCompat.from(this).cancel(NotificationHelper.RING_NOTIFICATION_ID);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(autoStop);
        releasePlayer();
        if (vibrator != null) vibrator.cancel();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
