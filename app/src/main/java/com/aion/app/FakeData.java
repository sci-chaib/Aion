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
 * Fichier : FakeData.java
 * Description : Données fictives en mémoire + calculs (occurrences, prochaine sonnerie).
 *               Sera remplacé par la base Room dans les prochains TP.
 * Responsable(s) :
 * - Chaib Mohamed
 */
public class FakeData {

    private static final ArrayList<Alarm> ALARMS = new ArrayList<>();
    private static int nextId = 1;

    static {
        long today = dayStart(System.currentTimeMillis());
        long tomorrow = addDays(today, 1);
        ALARMS.add(make(7, 0, "Wake up", today, 1, 1, Alarm.ALERT_RING, 0, true));
        ALARMS.add(make(9, 30, "Project meeting", tomorrow, 0, 1, Alarm.ALERT_NOTIF, 2, true));
        ALARMS.add(make(13, 0, "Medication", today, 2, 1, Alarm.ALERT_BOTH, 1, true));
        ALARMS.add(make(22, 30, "Bedtime", today, 1, 2, Alarm.ALERT_RING, 0, false));
    }

    private static Alarm make(int h, int m, String label, long date, int repeatType, int interval,
                              int alertType, int notifOffset, boolean enabled) {
        Alarm a = new Alarm();
        a.id = nextId++;
        a.hour = h;
        a.minute = m;
        a.label = label;
        a.dates.add(date);
        a.repeatType = repeatType;
        a.repeatInterval = interval;
        a.alertType = alertType;
        a.notifOffset = notifOffset;
        a.enabled = enabled;
        return a;
    }

    // ---------- CRUD ----------

    /** Retourne une copie triée par heure de la liste des alarmes. */
    public static ArrayList<Alarm> getAll() {
        ArrayList<Alarm> copy = new ArrayList<>(ALARMS);
        sortByTime(copy);
        return copy;
    }

    public static Alarm getById(int id) {
        for (Alarm a : ALARMS) {
            if (a.id == id) return a;
        }
        return null;
    }

    /** Ajoute (id == 0) ou remplace l'alarme. Retourne son identifiant. */
    public static int save(Alarm alarm) {
        if (alarm.id == 0) {
            alarm.id = nextId++;
            ALARMS.add(alarm);
        } else {
            for (int i = 0; i < ALARMS.size(); i++) {
                if (ALARMS.get(i).id == alarm.id) {
                    ALARMS.set(i, alarm);
                    return alarm.id;
                }
            }
            ALARMS.add(alarm);
        }
        return alarm.id;
    }

    public static void delete(int id) {
        for (int i = 0; i < ALARMS.size(); i++) {
            if (ALARMS.get(i).id == id) {
                ALARMS.remove(i);
                return;
            }
        }
    }

    // ---------- Dates et occurrences ----------

    public static long dayStart(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long addDays(long dayStart, int days) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(dayStart);
        c.add(Calendar.DAY_OF_MONTH, days);
        return c.getTimeInMillis();
    }

    private static boolean sameField(long a, long b, int field) {
        Calendar x = Calendar.getInstance();
        Calendar y = Calendar.getInstance();
        x.setTimeInMillis(a);
        y.setTimeInMillis(b);
        return x.get(field) == y.get(field);
    }

    /** Vrai si l'alarme sonne ce jour-là (en tenant compte de la répétition). */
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

    /** Alarmes (activées ou non) qui sonnent ce jour-là, triées par heure. */
    public static ArrayList<Alarm> getForDay(long day) {
        ArrayList<Alarm> result = new ArrayList<>();
        for (Alarm a : ALARMS) {
            if (occursOn(a, day)) result.add(a);
        }
        sortByTime(result);
        return result;
    }

    /** Vrai s'il y a au moins une alarme ACTIVÉE ce jour-là. */
    public static boolean hasAlarmOn(long day) {
        for (Alarm a : ALARMS) {
            if (a.enabled && occursOn(a, day)) return true;
        }
        return false;
    }

    private static void sortByTime(List<Alarm> list) {
        Collections.sort(list, (x, y) ->
                Integer.compare(x.hour * 60 + x.minute, y.hour * 60 + y.minute));
    }

    // ---------- Textes ----------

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

    /** Ex. « Demain, 07:00 ». */
    public static String nextRingText(Context ctx, Alarm a) {
        if (!a.enabled) return ctx.getString(R.string.next_disabled);
        long now = System.currentTimeMillis();
        long today = dayStart(now);
        Calendar c = Calendar.getInstance();
        for (int i = 0; i < 400; i++) {
            c.setTimeInMillis(today);
            c.add(Calendar.DAY_OF_MONTH, i);
            long day = c.getTimeInMillis();
            if (!occursOn(a, day)) continue;
            c.set(Calendar.HOUR_OF_DAY, a.hour);
            c.set(Calendar.MINUTE, a.minute);
            if (c.getTimeInMillis() <= now) continue;
            String when;
            if (i == 0) when = ctx.getString(R.string.next_today);
            else if (i == 1) when = ctx.getString(R.string.next_tomorrow);
            else when = formatDate(day, "EEE d MMM");
            return ctx.getString(R.string.next_format, when, formatTime(ctx, a.hour, a.minute));
        }
        return ctx.getString(R.string.next_none);
    }
}
