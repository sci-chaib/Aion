package com.aion.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

/*
 * Projet : Aion
 * Fichier : NotificationHelper.java
 * Description : Notification channels and notifications (ringing, backup, reminder)
 * Responsable(s) :
 * - Khatib Salma
 */
public class NotificationHelper {
    public static final String CH_RING = "aion_ring";
    public static final String CH_RING_FALLBACK = "aion_ring_fallback";
    public static final String CH_REMINDER = "aion_reminder";
    public static final int RING_NOTIFICATION_ID = 1001;

    private NotificationHelper() {
    }

    // ========== ANDROID API : NOTIFICATION CHANNELS ==========
    public static void createChannels(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);

        NotificationChannel ring = new NotificationChannel(CH_RING,
                ctx.getString(R.string.channel_ring), NotificationManager.IMPORTANCE_HIGH);
        ring.setSound(null, null);
        ring.enableVibration(false);
        ring.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ring);

        NotificationChannel fallback = new NotificationChannel(CH_RING_FALLBACK,
                ctx.getString(R.string.channel_ring_fallback), NotificationManager.IMPORTANCE_HIGH);
        fallback.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        fallback.enableVibration(true);
        fallback.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(fallback);

        NotificationChannel reminder = new NotificationChannel(CH_REMINDER,
                ctx.getString(R.string.channel_reminder), NotificationManager.IMPORTANCE_HIGH);
        nm.createNotificationChannel(reminder);
    }

    // ========== ANDROID API : NOTIFICATIONS (ringing, backup, reminder) ==========
    public static Notification buildRing(Context ctx, int id, String label, int hour, int minute,
                                         boolean ongoing) {
        createChannels(ctx);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        PendingIntent open = PendingIntent.getActivity(ctx, id,
                AlarmRingActivity.intent(ctx, id, label, hour, minute), flags);
        PendingIntent stop = PendingIntent.getService(ctx, 1,
                new Intent(ctx, AlarmRingService.class).setAction(AlarmRingService.ACTION_STOP), flags);
        PendingIntent snooze = PendingIntent.getService(ctx, 2,
                AlarmRingService.ringIntent(ctx, id, label, hour, minute)
                        .setAction(AlarmRingService.ACTION_SNOOZE), flags);

        return new NotificationCompat.Builder(ctx, ongoing ? CH_RING : CH_RING_FALLBACK)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(label == null || label.isEmpty() ? ctx.getString(R.string.ring_title) : label)
                .setContentText(AlarmUtils.formatTime(ctx, hour, minute))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(ongoing)
                .setAutoCancel(!ongoing)
                .setContentIntent(open)
                .setFullScreenIntent(open, true)
                .addAction(0, ctx.getString(R.string.ring_snooze), snooze)
                .addAction(0, ctx.getString(R.string.ring_stop), stop)
                .build();
    }

    public static void showRingFallback(Context ctx, int id, String label, int hour, int minute) {
        if (!canNotify(ctx)) return;
        try {
            NotificationManagerCompat.from(ctx).notify(RING_NOTIFICATION_ID,
                    buildRing(ctx, id, label, hour, minute, false));
        } catch (SecurityException ignored) {
        }
    }

    public static void showReminder(Context ctx, Alarm a) {
        createChannels(ctx);
        if (!canNotify(ctx)) return;

        Intent edit = new Intent(ctx, AlarmEditActivity.class)
                .putExtra(AlarmEditActivity.EXTRA_MODE, AlarmEditActivity.MODE_EDIT)
                .putExtra(AlarmEditActivity.EXTRA_ALARM_ID, a.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent open = PendingIntent.getActivity(ctx, a.id, edit,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String[] when = ctx.getResources().getStringArray(R.array.notif_when);
        String text = when[Math.max(0, Math.min(a.notifOffset, when.length - 1))]
                + " · " + AlarmUtils.formatTime(ctx, a.hour, a.minute);

        Notification n = new NotificationCompat.Builder(ctx, CH_REMINDER)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(a.label == null || a.label.isEmpty() ? ctx.getString(R.string.ring_title) : a.label)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build();
        try {
            NotificationManagerCompat.from(ctx).notify(2000 + a.id, n);
        } catch (SecurityException ignored) {
        }
    }

    private static boolean canNotify(Context ctx) {
        return Build.VERSION.SDK_INT < 33
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }
}
