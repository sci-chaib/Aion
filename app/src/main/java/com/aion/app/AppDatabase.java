package com.aion.app;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

/*
 * Projet : Aion
 * Fichier : AppDatabase.java
 * Description : Room database of the app (singleton)
 * Responsable(s) :
 * - Mainida Yassmine
 */
@Database(entities = {Alarm.class}, version = 1, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {
    // ========== DATABASE : ROOM SETUP (singleton) ==========
    private static volatile AppDatabase instance;

    public abstract AlarmDao alarmDao();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "aion.db").build();
                }
            }
        }
        return instance;
    }
}
