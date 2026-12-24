package com.aion.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/*
 * Projet : Aion
 * Fichier : AlarmUtils.java
 * Description : Helpers: repeat rules, next ring computation, date and time formatting
 * Responsable(s) :
 * - Chaib Mohamed
 */
public class AlarmUtils {
    private AlarmUtils() {
    }

    // ========== DATES AND REPEAT RULES ==========
    public static long dayStart(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private static boolean sameField(long a, long b, int field) {
        Calendar x = Calendar.getInstance();
        Calendar y = Calendar.getInstance();
        x.setTimeInMillis(a);
        y.setTimeInMillis(b);
        return x.get(field) == y.get(field);
    }

    public static boolean occursOn(Alarm a, long day) {
        for (long d : a.dates) {
            if (day < d) continue;
            if (a.repeatType == 0) {
                if (day == d) return true;
                continue;
            }
            if (a.endDate > 0 && day > a.endDate) continue;
            long diff = Math.round((day - d) / 86400000.0);
            switch (a.repeatType) {
                case 1:
                    if (diff % Math.max(1, a.repeatInterval) == 0) return true;
                    break;
                case 2:
                    if (diff % 7 == 0) return true;
                    break;
                case 3:
                    if (sameField(d, day, Calendar.DAY_OF_MONTH)) return true;
                    break;
                case 4:
                    if (sameField(d, day, Calendar.DAY_OF_MONTH)
                            && sameField(d, day, Calendar.MONTH)) return true;
                    break;
                default:
                    break;
            }
        }
        return false;
    }

    public static ArrayList<Alarm> getForDay(List<Alarm> all, long day) {
        ArrayList<Alarm> result = new ArrayList<>();
        for (Alarm a : all) {
            if (occursOn(a, day)) result.add(a);
        }
        Collections.sort(result, (x, y) ->
                Integer.compare(x.hour * 60 + x.minute, y.hour * 60 + y.minute));
        return result;
    }

    public static boolean hasAlarmOn(List<Alarm> all, long day) {
        for (Alarm a : all) {
            if (a.enabled && occursOn(a, day)) return true;
        }
        return false;
    }

    // ========== NEXT RING COMPUTATION ==========
    public static long nextOccurrence(Alarm a, long after) {
        long startDay = dayStart(after);
        Calendar c = Calendar.getInstance();
        for (int i = 0; i < 1100; i++) {
            c.setTimeInMillis(startDay);
            c.add(Calendar.DAY_OF_MONTH, i);
            long day = c.getTimeInMillis();
            if (!occursOn(a, day)) continue;
            c.set(Calendar.HOUR_OF_DAY, a.hour);
            c.set(Calendar.MINUTE, a.minute);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            long t = c.getTimeInMillis();
            if (t > after) return t;
        }
        return -1;
    }

    // ========== TEXT FORMATTING (dates, times, durations) ==========
    public static String formatDate(long millis, String pattern) {
        return new SimpleDateFormat(pattern, Locale.ENGLISH).format(new Date(millis));
    }

    public static String datesSummary(Alarm a) {
        if (a.dates.isEmpty()) return "";
        ArrayList<Long> sorted = new ArrayList<>(a.dates);
        Collections.sort(sorted);
        String s = formatDate(sorted.get(0), "EEE d MMM");
        if (sorted.size() > 1) s += " +" + (sorted.size() - 1);
        return s;
    }

    public static boolean is24h(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(SettingsActivity.PREFS, Context.MODE_PRIVATE);
        return p.getBoolean(SettingsActivity.KEY_FORMAT_24, true);
    }

    public static String formatTime(Context ctx, int hour, int minute) {
        if (is24h(ctx)) {
            return String.format(Locale.ENGLISH, "%02d:%02d", hour, minute);
        }
        int h12 = hour % 12 == 0 ? 12 : hour % 12;
        return String.format(Locale.ENGLISH, "%d:%02d %s", h12, minute, hour < 12 ? "AM" : "PM");
    }

    public static String nextRingText(Context ctx, Alarm a) {
        if (!a.enabled) return ctx.getString(R.string.next_disabled);
        long now = System.currentTimeMillis();
        long t = nextOccurrence(a, now);
        if (t < 0) return ctx.getString(R.string.next_none);
        long days = Math.round((dayStart(t) - dayStart(now)) / 86400000.0);
        String when;
        if (days == 0) when = ctx.getString(R.string.next_today);
        else if (days == 1) when = ctx.getString(R.string.next_tomorrow);
        else when = formatDate(t, "EEE d MMM");
        return ctx.getString(R.string.next_format, when, formatTime(ctx, a.hour, a.minute));
    }

    public static String formatDuration(Context ctx, long millis) {
        long totalMin = Math.max(0, (millis + 59_999L) / 60_000L);
        if (totalMin == 0) return ctx.getString(R.string.dur_less_than_minute);
        long d = totalMin / 1440;
        long h = (totalMin % 1440) / 60;
        long m = totalMin % 60;
        StringBuilder sb = new StringBuilder();
        if (d > 0) sb.append(ctx.getString(R.string.dur_days, d)).append(' ');
        if (h > 0) sb.append(ctx.getString(R.string.dur_hours, h)).append(' ');
        if (m > 0) sb.append(ctx.getString(R.string.dur_minutes, m));
        return sb.toString().trim();
    }
}
