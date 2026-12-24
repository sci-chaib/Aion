package com.aion.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.List;

/*
 * Projet : Aion
 * Fichier : AlarmScheduler.java
 * Description : Schedules and cancels system alarms with AlarmManager (next occurrence only)
 * Responsable(s) :
 * - Chaib Mohamed
 */
public class AlarmScheduler {
    public static final String ACTION_RING = "com.aion.app.action.RING";
    public static final String ACTION_NOTIFY = "com.aion.app.action.NOTIFY";
    public static final String EXTRA_SNOOZE = "snooze";

    private static final int KIND_RING = 1;
    private static final int KIND_NOTIFY = 2;
    private static final int KIND_SNOOZE = 3;

    private static final long MIN = 60_000L;
    private static final long[] OFFSETS = {0, 10 * MIN, 60 * MIN, 24 * 60 * MIN, 7 * 24 * 60 * MIN};

    private AlarmScheduler() {
    }

    public static long offsetMillis(int index) {
        return OFFSETS[Math.max(0, Math.min(index, OFFSETS.length - 1))];
    }

    private static AlarmManager manager(Context ctx) {
        return (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    }

    private static PendingIntent pending(Context ctx, int alarmId, int kind, int flags, Intent extras) {
        String action = kind == KIND_NOTIFY ? ACTION_NOTIFY : ACTION_RING;
        Intent intent = new Intent(ctx, AlarmReceiver.class).setAction(action);
        intent.putExtra(AlarmRingService.EXTRA_ALARM_ID, alarmId);
        if (kind == KIND_SNOOZE) intent.putExtra(EXTRA_SNOOZE, true);
        if (extras != null) intent.putExtras(extras);
        return PendingIntent.getBroadcast(ctx, alarmId * 10 + kind, intent,
                flags | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent showIntent(Context ctx) {
        return PendingIntent.getActivity(ctx, 0, new Intent(ctx, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ========== ANDROID API : AlarmManager (scheduling) ==========
    public static boolean scheduleNext(Context ctx, Alarm a) {
        cancel(ctx, a.id);
        if (!a.enabled) return false;

        AlarmManager am = manager(ctx);
        long now = System.currentTimeMillis();
        boolean any = false;

        if (a.alertType != Alarm.ALERT_NOTIF) {
            long t = AlarmUtils.nextOccurrence(a, now);
            if (t > 0) {
                // setAlarmClock: exact, works in Doze mode, needs no extra permission
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(t, showIntent(ctx)),
                        pending(ctx, a.id, KIND_RING, PendingIntent.FLAG_UPDATE_CURRENT, null));
                any = true;
            }
        }
        if (a.alertType != Alarm.ALERT_RING) {
            long offset = offsetMillis(a.notifOffset);
            long occurrence = AlarmUtils.nextOccurrence(a, now + offset);
            if (occurrence > 0) {
                setReminder(am, occurrence - offset,
                        pending(ctx, a.id, KIND_NOTIFY, PendingIntent.FLAG_UPDATE_CURRENT, null));
                any = true;
            }
        }
        return any;
    }

    private static void setReminder(AlarmManager am, long at, PendingIntent pi) {
        boolean canExact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        try {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                return;
            }
        } catch (SecurityException ignored) {
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }

    public static void snooze(Context ctx, int alarmId, String label, int hour, int minute, int minutes) {
        Intent extras = new Intent()
                .putExtra(AlarmRingService.EXTRA_LABEL, label)
                .putExtra(AlarmRingService.EXTRA_HOUR, hour)
                .putExtra(AlarmRingService.EXTRA_MINUTE, minute);
        long at = System.currentTimeMillis() + minutes * MIN;
        manager(ctx).setAlarmClock(new AlarmManager.AlarmClockInfo(at, showIntent(ctx)),
                pending(ctx, alarmId, KIND_SNOOZE, PendingIntent.FLAG_UPDATE_CURRENT, extras));
    }

    public static void cancel(Context ctx, int alarmId) {
        AlarmManager am = manager(ctx);
        for (int kind = KIND_RING; kind <= KIND_SNOOZE; kind++) {
            PendingIntent pi = pending(ctx, alarmId, kind, PendingIntent.FLAG_NO_CREATE, null);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }
    }

    // ========== RESCHEDULING AFTER A RESTART ==========
    public static void scheduleAll(Context ctx) {
        List<Alarm> all = AppDatabase.getInstance(ctx).alarmDao().getAll();
        for (Alarm a : all) {
            if (a.enabled) scheduleNext(ctx, a);
        }
    }
}
