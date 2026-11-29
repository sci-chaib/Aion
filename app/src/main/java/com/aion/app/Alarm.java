package com.aion.app;

import java.util.ArrayList;

/*
 * Projet : Aion
 * Fichier : Alarm.java
 * Description : Modèle de données d'une alarme (données fictives pour le TP1)
 * Responsable(s) :
 * - Chaib Mohamed
 */
public class Alarm {
    public static final int ALERT_RING = 0;
    public static final int ALERT_NOTIF = 1;
    public static final int ALERT_BOTH = 2;

    public int id;                       // 0 = pas encore enregistrée
    public int hour = 7;
    public int minute = 0;
    public String label = "";
    public ArrayList<Long> dates = new ArrayList<>();   // début de chaque jour choisi
    public int repeatType = 0;           // 0 jamais, 1 tous les N jours, 2 semaine, 3 mois, 4 an
    public int repeatInterval = 1;       // N pour "tous les N jours"
    public long endDate = 0;             // 0 = pas de date de fin
    public int alertType = ALERT_RING;
    public int notifOffset = 0;          // 0 à l'heure, 1 10 min, 2 1 h, 3 1 jour, 4 1 semaine
    public boolean enabled = true;

    /** Copie pour modifier sans toucher l'original tant que l'utilisateur n'a pas enregistré. */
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
