package com.aion.app;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.ArrayList;

/*
 * Projet : Aion
 * Fichier : Alarm.java
 * Description : Room entity: one alarm stored in the SQLite database
 * Responsable(s) :
 * - Mainida Yassmine
 */

// ========== DATABASE : ENTITY (Room) ==========
@Entity(tableName = "alarms")
public class Alarm {
    // Value codes
    //   alertType   : 0 ringtone, 1 notification, 2 both
    //   repeatType  : 0 never, 1 every N days, 2 weekly, 3 monthly, 4 yearly
    //   notifOffset : 0 at alarm time, 1 10 min, 2 1 h, 3 1 day, 4 1 week before
    public static final int ALERT_RING = 0;
    public static final int ALERT_NOTIF = 1;
    public static final int ALERT_BOTH = 2;

    @PrimaryKey(autoGenerate = true)
    public int id;

    public int hour = 7;
    public int minute = 0;
    public String label = "";
    public ArrayList<Long> dates = new ArrayList<>();
    public int repeatType = 0;
    public int repeatInterval = 1;
    public long endDate = 0;
    public int alertType = ALERT_RING;
    public int notifOffset = 0;
    public boolean enabled = true;

    public Alarm copy() {
        Alarm a = new Alarm();
        a.id = id;
        a.hour = hour;
        a.minute = minute;
        a.label = label;
        a.dates = new ArrayList<>(dates);
        a.repeatType = repeatType;
        a.repeatInterval = repeatInterval;
        a.endDate = endDate;
        a.alertType = alertType;
        a.notifOffset = notifOffset;
        a.enabled = enabled;
        return a;
    }
}
